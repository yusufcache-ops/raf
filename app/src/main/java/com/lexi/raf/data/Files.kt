package com.lexi.raf.data

import android.content.Context
import android.os.Environment
import android.os.StatFs
import android.os.storage.StorageManager
import com.lexi.raf.sizeText
import java.io.File
import java.text.Collator
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

val TR: Locale = Locale.forLanguageTag("tr-TR")

enum class Sort(val label: String, val sub: String) {
    NAME("Ad", "A → Z"), DATE("Tarih", "Yeniden eskiye"), SIZE("Boyut", "Büyükten küçüğe");

    /** Yön oku: ↑ artan (A→Z, eskiden yeniye, küçükten büyüğe), ↓ azalan. */
    fun arrow(rev: Boolean): String = if ((this == NAME) != rev) "↑" else "↓"
    fun subFor(rev: Boolean): String = if (!rev) sub else when (this) { NAME -> "Z → A"; DATE -> "Eskiden yeniye"; SIZE -> "Küçükten büyüğe" }
}

/** Klasör listesindeki bir öğe. */
data class Entry(
    val file: File,
    val name: String,
    val isDir: Boolean,
    val size: Long,
    val modified: Long,
    val childCount: Int,
) {
    val ext: String get() = if (isDir) "" else extOf(name)
}

/** Etiketler: sabit beş renk; sıra numarası kimliktir. */
val TAG_NAMES = listOf("Önemli", "İş", "Kişisel", "Fatura", "Sonra")

/** Kullanıcının etiketi: [color] etiket renk paletindeki sıra. */
data class Tag(val id: Int, val name: String, val color: Int)

enum class PreviewKind { IMAGE, TEXT, VIDEO, AUDIO, PDF, OFFICE }

private val imageExt = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "heif")
private val textExt = setOf("txt", "md", "log", "json", "xml", "csv", "ini", "conf", "cfg", "kt", "java", "py", "js", "html", "css", "sh", "yml", "yaml", "srt", "gradle", "properties")
private val videoExt = setOf("mp4", "mkv", "webm", "3gp", "mov", "m4v")
private val audioExt = setOf("mp3", "m4a", "wav", "ogg", "flac", "aac", "opus")

/** Uygulama içinde önizlenebilen tür; önizlenemiyorsa null. */
fun previewKind(name: String): PreviewKind? = when (name.substringAfterLast('.', "").lowercase(Locale.ROOT)) {
    in imageExt -> PreviewKind.IMAGE
    in textExt -> PreviewKind.TEXT
    in videoExt -> PreviewKind.VIDEO
    in audioExt -> PreviewKind.AUDIO
    "pdf" -> PreviewKind.PDF
    in Office.exts -> PreviewKind.OFFICE
    else -> null
}

/** Tek bir dosya ya da klasör için liste öğesi. */
fun entryOf(f: File, showHidden: Boolean): Entry {
    // Tek stat çağrısıyla tür, boyut ve tarih (isDirectory + length + lastModified üç ayrı çağrıydı)
    val at = try { java.nio.file.Files.readAttributes(f.toPath(), java.nio.file.attribute.BasicFileAttributes::class.java) } catch (_: Exception) { null }
    val dir = at?.isDirectory ?: f.isDirectory
    val kids = if (dir) f.list()?.count { showHidden || !it.startsWith(".") } ?: 0 else 0
    return Entry(f, f.name, dir, if (dir) 0L else at?.size() ?: f.length(), at?.lastModifiedTime()?.toMillis() ?: f.lastModified(), kids)
}

/** Uzantı rozeti: "Sözleşme.pdf" -> "PDF"; uzantısız dosya -> "DOSYA". */
fun extOf(name: String): String {
    val dot = name.lastIndexOf('.')
    if (dot <= 0 || dot == name.length - 1) return "DOSYA"
    return name.substring(dot + 1).uppercase(TR).take(4)
}

private val dateFmt = SimpleDateFormat("d MMM yyyy", TR)
fun dateText(ms: Long): String = synchronized(dateFmt) { dateFmt.format(Date(ms)) }

fun Entry.meta(): String = if (isDir) (if (childCount < 0) dateText(modified) else "$childCount öğe") else "${sizeText(size)} · ${dateText(modified)}"
fun Entry.gridMeta(): String = if (isDir) "$childCount öğe" else sizeText(size)

/** Klasör içeriği: klasörler önce, sonra seçilen sıralama. Okunamazsa null. */
fun listDir(dir: File, showHidden: Boolean, sort: Sort, rev: Boolean = false): List<Entry>? {
    val files = dir.listFiles() ?: return null
    val coll = Collator.getInstance(TR).apply { strength = Collator.PRIMARY }
    // Büyük klasörlerde öğeler birkaç iş parçacığında okunur (her öğe bir stat, klasörse bir de içerik sayımı)
    val shown = files.filter { showHidden || !it.name.startsWith(".") }
    val entries: List<Entry> = if (shown.size < 64) shown.map { entryOf(it, showHidden) }
        else shown.parallelStream().map { entryOf(it, showHidden) }.collect(java.util.stream.Collectors.toList())
    return sortEntries(entries, sort, coll, rev)
}

fun sortEntries(entries: List<Entry>, sort: Sort, coll: Collator = Collator.getInstance(TR).apply { strength = Collator.PRIMARY }, rev: Boolean = false): List<Entry> {
    // Ad karşılaştırması için sıralama anahtarları bir kez üretilir (her karşılaştırmada Collator çalıştırmak yavaş)
    val keys = java.util.IdentityHashMap<Entry, java.text.CollationKey>(entries.size)
    for (e in entries) keys[e] = coll.getCollationKey(e.name)
    val byName = Comparator<Entry> { a, b -> keys.getValue(a).compareTo(keys.getValue(b)) }
    val inner = when (sort) {
        Sort.NAME -> byName
        Sort.DATE -> compareByDescending<Entry> { it.modified }.then(byName)
        Sort.SIZE -> compareByDescending<Entry> { if (it.isDir) it.childCount.toLong() else it.size }.then(byName)
    }
    return entries.sortedWith(compareBy<Entry> { !it.isDir }.then(if (rev) inner.reversed() else inner))
}

/** Depolama birimi (dahili, SD kart, USB). */
data class Volume(val name: String, val root: File, val total: Long, val free: Long, val removable: Boolean) {
    val used get() = total - free
}

fun volumes(ctx: Context): List<Volume> {
    val sm = ctx.getSystemService(StorageManager::class.java)
    val out = ArrayList<Volume>()
    for (v in sm.storageVolumes) {
        val dir = v.directory ?: continue
        if (v.state != Environment.MEDIA_MOUNTED && v.state != Environment.MEDIA_MOUNTED_READ_ONLY) continue
        val st = try { StatFs(dir.path) } catch (_: Exception) { continue }
        val name = when {
            v.isPrimary -> "Dahili depolama"
            else -> v.getDescription(ctx).ifBlank { "Harici depolama" }
        }
        out += Volume(name, dir, st.totalBytes, st.availableBytes, v.isRemovable)
    }
    if (out.isEmpty()) {
        val dir = Environment.getExternalStorageDirectory()
        val st = StatFs(dir.path)
        out += Volume("Dahili depolama", dir, st.totalBytes, st.availableBytes, false)
    }
    return out
}

/** Gezinme çubuğundaki yol parçaları: birim kökünden başlayarak. */
data class Crumb(val label: String, val dir: File)

fun crumbs(dir: File, vols: List<Volume>): List<Crumb> {
    val vol = vols.firstOrNull { dir.path == it.root.path || dir.path.startsWith(it.root.path + "/") }
        ?: return listOf(Crumb(dir.name.ifBlank { "/" }, dir))
    val short = if (vol.removable) vol.name else "Dahili"
    val out = arrayListOf(Crumb(short, vol.root))
    var cur = vol.root
    dir.path.removePrefix(vol.root.path).split('/').filter { it.isNotEmpty() }.forEach {
        cur = File(cur, it); out += Crumb(it, cur)
    }
    return out
}
