package com.lexi.raf.data

import com.hierynomus.msdtyp.AccessMask
import com.hierynomus.mserref.NtStatus
import com.hierynomus.msfscc.FileAttributes
import com.hierynomus.mssmb2.SMB2CreateDisposition
import com.hierynomus.mssmb2.SMB2ShareAccess
import com.hierynomus.mssmb2.SMBApiException
import com.hierynomus.protocol.commons.EnumWithValue
import com.hierynomus.security.bc.BCSecurityProvider
import com.hierynomus.smbj.SMBClient
import com.hierynomus.smbj.SmbConfig
import com.hierynomus.smbj.auth.AuthenticationContext
import com.hierynomus.smbj.connection.Connection
import com.hierynomus.smbj.share.DiskShare
import com.rapid7.client.dcerpc.mssrvs.ServerService
import com.rapid7.client.dcerpc.transport.SMBTransportFactories
import org.apache.commons.net.ftp.FTP
import org.apache.commons.net.ftp.FTPClient
import org.apache.commons.net.ftp.FTPReply
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.EnumSet
import java.util.concurrent.TimeUnit

class NetAuthException : IOException("Kullanıcı adı ya da şifre yanlış")

/** Bağlantıyı açar. Ağ işlemi yapar: arka plan iş parçacığında çağrılmalı. */
fun openFs(c: NetConn): RemoteFs = when (c.type) {
    NetType.FTP -> FtpFs(c)
    NetType.SMB -> SmbFs(c)
}

/** Hatanın kullanıcıya gösterilecek hali. */
fun netError(e: Throwable): String = when {
    e is NetAuthException -> e.message!!
    // Paylaşım listesi kütüphanesi hata bildirirken Android'de bulunmayan bir sınıfa (java.rmi) başvuruyor
    e is LinkageError -> "Sunucu beklenmeyen bir yanıt verdi; paylaşım adını elle yazmayı dene"
    e is UnknownHostException -> "Sunucu bulunamadı: adresi kontrol et"
    e is ConnectException || e is NoRouteToHostException || e is SocketTimeoutException -> "Sunucuya ulaşılamadı: aynı ağda mısın, sunucu açık mı?"
    e is SMBApiException && e.status == NtStatus.STATUS_LOGON_FAILURE -> "Kullanıcı adı ya da şifre yanlış"
    e is SMBApiException && e.status == NtStatus.STATUS_ACCESS_DENIED -> "Erişim reddedildi"
    e is SMBApiException && e.status == NtStatus.STATUS_BAD_NETWORK_NAME -> "Paylaşım bulunamadı: adını kontrol et"
    e.cause != null && e.cause !== e && (e.cause is ConnectException || e.cause is SocketTimeoutException || e.cause is UnknownHostException || e.cause is NoRouteToHostException) -> netError(e.cause!!)
    else -> e.message?.takeIf { it.isNotBlank() }?.take(140) ?: "Bağlantı hatası"
}

class FtpFs(c: NetConn) : RemoteFs {
    private val ftp = FTPClient()
    override val home: String

    init {
        ftp.controlEncoding = "UTF-8"
        ftp.connectTimeout = 8000
        ftp.defaultTimeout = 20000
        ftp.connect(c.host, c.port)
        home = try {
            if (!FTPReply.isPositiveCompletion(ftp.replyCode)) throw IOException("Sunucu bağlantıyı reddetti")
            if (!ftp.login(c.user.ifBlank { "anonymous" }, c.pass)) throw NetAuthException()
            ftp.enterLocalPassiveMode()
            ftp.setFileType(FTP.BINARY_FILE_TYPE)
            (ftp.printWorkingDirectory() ?: "/").trim('/')
        } catch (e: Exception) {
            runCatching { ftp.disconnect() }
            throw e
        }
    }

    private fun abs(path: String) = "/$path"
    private fun fail(what: String): Nothing = throw IOException(ftp.replyString?.trim()?.takeIf { it.isNotBlank() } ?: what)

    @Synchronized override fun list(path: String): List<RemoteEntry> {
        if (!ftp.changeWorkingDirectory(abs(path))) fail("Klasör açılamadı")
        return (ftp.listFiles() ?: emptyArray()).filterNotNull()
            .filter { it.name != "." && it.name != ".." && !it.name.isNullOrBlank() }
            .map { RemoteEntry(it.name, it.isDirectory, it.size.coerceAtLeast(0), it.timestamp?.timeInMillis ?: 0L) }
    }

    @Synchronized override fun mkdir(path: String) { ftp.makeDirectory(abs(path)) }

    @Synchronized override fun read(path: String, block: (InputStream) -> Unit) {
        val s = ftp.retrieveFileStream(abs(path)) ?: fail("Dosya okunamadı")
        s.use(block)
        if (!ftp.completePendingCommand()) fail("Aktarım tamamlanamadı")
    }

    @Synchronized override fun write(path: String, block: (OutputStream) -> Unit) {
        val s = ftp.storeFileStream(abs(path)) ?: fail("Dosya yazılamadı")
        s.use(block)
        if (!ftp.completePendingCommand()) fail("Aktarım tamamlanamadı")
    }

    @Synchronized override fun delete(path: String, isDir: Boolean) {
        if (isDir) {
            list(path).forEach { delete(joinPath(path, it.name), it.isDir) }
            ftp.changeWorkingDirectory("/")
            if (!ftp.removeDirectory(abs(path))) fail("Klasör silinemedi")
        } else if (!ftp.deleteFile(abs(path))) fail("Dosya silinemedi")
    }

    @Synchronized override fun rename(from: String, to: String) {
        if (!ftp.rename(abs(from), abs(to))) fail("Yeniden adlandırılamadı")
    }

    @Synchronized override fun close() {
        runCatching { if (ftp.isConnected) ftp.logout() }
        runCatching { ftp.disconnect() }
    }
}

private fun smbClient() = SMBClient(
    SmbConfig.builder()
        .withTimeout(15, TimeUnit.SECONDS).withSoTimeout(20, TimeUnit.SECONDS)
        .withSecurityProvider(BCSecurityProvider()) // Android'de NTLM için gereken MD4 yalnızca BouncyCastle'da var
        .build()
)

/** "ALAN\kullanıcı" yazılabilir; kullanıcı boşsa misafir girişi. */
private fun smbAuth(c: NetConn): AuthenticationContext {
    val domain = c.user.substringBefore('\\', "")
    val user = c.user.substringAfter('\\')
    return if (user.isBlank()) AuthenticationContext.guest() else AuthenticationContext(user, c.pass.toCharArray(), domain)
}

/** Sunucudaki klasör paylaşımlarının adları (yazıcılar ve IPC hariç); gizli yönetim paylaşımları ($) sonda. */
fun listShares(c: NetConn): List<String> {
    val client = smbClient()
    try {
        client.connect(c.host, c.port).use { conn ->
            val session = conn.authenticate(smbAuth(c))
            return ServerService(SMBTransportFactories.SRVSVC.getTransport(session)).shares1
                .filter { (it.type and 0x3) == 0 }
                .map { it.netName }
                .sortedWith(compareBy<String> { it.endsWith("$") }.thenBy { it.lowercase() })
        }
    } finally {
        runCatching { client.close() }
    }
}

class SmbFs(c: NetConn) : RemoteFs {
    private val client = smbClient()
    private val conn: Connection = client.connect(c.host, c.port)
    private lateinit var share: DiskShare
    override val home: String = ""

    init {
        try {
            share = conn.authenticate(smbAuth(c)).connectShare(c.share.trim().trim('/', '\\')) as? DiskShare ?: throw IOException("Bu paylaşım bir klasör değil")
        } catch (e: Exception) {
            runCatching { conn.close() }
            runCatching { client.close() }
            throw e
        }
    }

    private fun win(path: String) = path.replace('/', '\\')

    override fun list(path: String): List<RemoteEntry> = share.list(win(path))
        .filter { it.fileName != "." && it.fileName != ".." }
        .map {
            val dir = EnumWithValue.EnumUtils.isSet(it.fileAttributes, FileAttributes.FILE_ATTRIBUTE_DIRECTORY)
            RemoteEntry(it.fileName, dir, if (dir) 0L else it.endOfFile, it.lastWriteTime.toEpochMillis())
        }

    override fun mkdir(path: String) { if (!share.folderExists(win(path))) share.mkdir(win(path)) }

    override fun read(path: String, block: (InputStream) -> Unit) {
        share.openFile(win(path), EnumSet.of(AccessMask.GENERIC_READ), null, SMB2ShareAccess.ALL, SMB2CreateDisposition.FILE_OPEN, null).use { f ->
            f.inputStream.use(block)
        }
    }

    override fun write(path: String, block: (OutputStream) -> Unit) {
        share.openFile(win(path), EnumSet.of(AccessMask.GENERIC_WRITE), null, SMB2ShareAccess.ALL, SMB2CreateDisposition.FILE_CREATE, null).use { f ->
            f.outputStream.use(block)
        }
    }

    override fun delete(path: String, isDir: Boolean) {
        if (isDir) share.rmdir(win(path), true) else share.rm(win(path))
    }

    override fun rename(from: String, to: String) {
        share.open(win(from), EnumSet.of(AccessMask.DELETE, AccessMask.GENERIC_WRITE), null, SMB2ShareAccess.ALL, SMB2CreateDisposition.FILE_OPEN, null).use { it.rename(win(to)) }
    }

    override fun random(path: String): RandomSource {
        val f = share.openFile(win(path), EnumSet.of(AccessMask.GENERIC_READ), null, SMB2ShareAccess.ALL, SMB2CreateDisposition.FILE_OPEN, null)
        val length = f.fileInformation.standardInformation.endOfFile
        return object : RandomSource {
            override val size = length
            override fun readAt(pos: Long, buf: ByteArray, off: Int, len: Int): Int = if (pos >= length) -1 else f.read(buf, pos, off, len)
            override fun close() { runCatching { f.close() } }
        }
    }

    override fun close() {
        runCatching { share.close() }
        runCatching { conn.close() }
        runCatching { client.close() }
    }
}
