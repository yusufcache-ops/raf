package com.lexi.raf.data

import org.w3c.dom.Element
import org.w3c.dom.Node
import java.io.File
import java.io.IOException
import java.util.Locale
import java.util.zip.ZipFile
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Office belgelerinin (Word, Excel, PowerPoint ve OpenDocument) metnini, başlıklarını ve tablolarını okur.
 * Biçimlendirme, resim ve formüller gösterilmez: amaç belgeyi uygulamadan çıkmadan okuyabilmek.
 */
object Office {
    val exts = setOf("docx", "xlsx", "pptx", "odt", "ods", "odp")

    sealed class Block {
        data class Heading(val text: String, val level: Int) : Block()
        data class Para(val text: String, val bold: Boolean = false) : Block()
        data class Table(val title: String?, val rows: List<List<String>>, val cut: Boolean = false) : Block()
        data class Slide(val number: Int, val title: String, val lines: List<String>) : Block()
    }

    private const val MAX_ROWS = 300
    private const val MAX_COLS = 30
    private const val MAX_XML = 30L * 1024 * 1024

    private fun parse(z: ZipFile, name: String): Element? {
        val e = z.getEntry(name) ?: return null
        if (e.size > MAX_XML) throw IOException("Belge çok büyük")
        val f = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
            // Dış kaynak yüklemeyi kapat (güvenlik)
            runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
            isExpandEntityReferences = false
        }
        return z.getInputStream(e).use { f.newDocumentBuilder().parse(it).documentElement }
    }

    private fun Node.kids(): List<Node> = (0 until childNodes.length).map { childNodes.item(it) }
    private fun Node.els(local: String? = null): List<Element> = kids().filterIsInstance<Element>().filter { local == null || it.localName == local }
    private fun Element.attr(local: String): String? =
        (0 until attributes.length).map { attributes.item(it) }.firstOrNull { it.localName == local }?.nodeValue
    private fun Element.all(local: String): List<Element> {
        val l = getElementsByTagNameNS("*", local)
        return (0 until l.length).map { l.item(it) as Element }
    }

    fun read(f: File): List<Block> = ZipFile(f).use { z ->
        val out = when (f.extension.lowercase(Locale.ROOT)) {
            "docx" -> docx(z)
            "xlsx" -> xlsx(z)
            "pptx" -> pptx(z)
            "odt" -> odf(z, sheets = false, slides = false)
            "ods" -> odf(z, sheets = true, slides = false)
            "odp" -> odf(z, sheets = false, slides = true)
            else -> throw IOException("Bu belge türü desteklenmiyor")
        }
        if (out.isEmpty()) listOf(Block.Para("Belgede okunabilir metin yok.")) else out
    }

    // ---- Word ----

    private fun wText(p: Element): String {
        val sb = StringBuilder()
        fun walk(n: Node) {
            if (n is Element) when (n.localName) {
                "t" -> sb.append(n.textContent)
                "tab" -> sb.append('\t')
                "br", "cr" -> sb.append('\n')
                "del", "instrText" -> return // silinmiş metin ve alan kodları gösterilmez
                else -> n.kids().forEach(::walk)
            }
        }
        walk(p)
        return sb.toString()
    }

    private fun docx(z: ZipFile): List<Block> {
        val body = parse(z, "word/document.xml")?.els("body")?.firstOrNull() ?: throw IOException("Word belgesi okunamadı")
        val out = ArrayList<Block>()
        fun para(p: Element) {
            val text = wText(p)
            if (text.isBlank()) return
            val style = p.els("pPr").firstOrNull()?.els("pStyle")?.firstOrNull()?.attr("val").orEmpty()
            val outline = p.els("pPr").firstOrNull()?.els("outlineLvl")?.firstOrNull()?.attr("val")?.toIntOrNull()
            val level = when {
                style.equals("Title", true) || style.equals("KonuBal", true) -> 1
                Regex("(?i)(heading|başlık|baslik|balk)\\s*(\\d)").find(style) != null -> Regex("\\d").find(style)!!.value.toInt().coerceIn(1, 4)
                outline != null -> (outline + 1).coerceIn(1, 4)
                else -> 0
            }
            val runs = p.all("r").filter { wText(it).isNotBlank() }
            val bold = runs.isNotEmpty() && runs.all { r -> r.els("rPr").firstOrNull()?.els("b")?.firstOrNull()?.let { it.attr("val") != "0" && it.attr("val") != "false" } == true }
            out += if (level > 0) Block.Heading(text.trim(), level) else Block.Para(text.trimEnd(), bold)
        }
        fun table(t: Element) {
            val rows = t.els("tr").take(MAX_ROWS).map { tr -> tr.els("tc").take(MAX_COLS).map { tc -> tc.els("p").joinToString("\n") { wText(it) }.trim() } }
            if (rows.any { r -> r.any { it.isNotEmpty() } }) out += Block.Table(null, rows, t.els("tr").size > MAX_ROWS)
        }
        for (n in body.els()) when (n.localName) {
            "p" -> para(n)
            "tbl" -> table(n)
            "sdt" -> n.all("p").forEach(::para)
        }
        return out
    }

    // ---- Excel ----

    /** "C12" -> 2 (sütun sırası, sıfırdan) */
    fun colIndex(ref: String): Int {
        var n = 0
        for (ch in ref) { if (!ch.isLetter()) break; n = n * 26 + (ch.uppercaseChar() - 'A' + 1) }
        return n - 1
    }

    private fun xlsx(z: ZipFile): List<Block> {
        val shared = parse(z, "xl/sharedStrings.xml")?.els("si")?.map { si -> si.all("t").joinToString("") { it.textContent } }.orEmpty()
        val wb = parse(z, "xl/workbook.xml") ?: throw IOException("Excel belgesi okunamadı")
        val rels = parse(z, "xl/_rels/workbook.xml.rels")?.els("Relationship")?.associate { it.getAttribute("Id") to it.getAttribute("Target") }.orEmpty()
        val sheets = wb.all("sheet").map { s ->
            val rid = s.attr("id") ?: ""
            val target = rels[rid]?.let { t -> if (t.startsWith("/")) t.removePrefix("/") else "xl/" + t.removePrefix("./") } ?: ""
            s.getAttribute("name") to target
        }
        val out = ArrayList<Block>()
        for ((name, path) in sheets) {
            val root = runCatching { parse(z, path) }.getOrNull() ?: continue
            val grid = ArrayList<List<String>>()
            val rows = root.all("row")
            for (row in rows.take(MAX_ROWS)) {
                val cells = HashMap<Int, String>()
                row.els("c").forEachIndexed { i, c ->
                    val col = c.getAttribute("r").takeIf { it.isNotEmpty() }?.let(::colIndex) ?: i
                    if (col !in 0 until MAX_COLS) return@forEachIndexed
                    val v = c.els("v").firstOrNull()?.textContent
                    cells[col] = when (c.getAttribute("t")) {
                        "s" -> v?.toIntOrNull()?.let { shared.getOrNull(it) } ?: ""
                        "inlineStr" -> c.all("t").joinToString("") { it.textContent }
                        "b" -> if (v == "1") "DOĞRU" else "YANLIŞ"
                        else -> v?.let(::number) ?: ""
                    }
                }
                if (cells.isEmpty()) continue
                val width = cells.keys.max() + 1
                grid += (0 until width).map { cells[it] ?: "" }
            }
            val w = grid.maxOfOrNull { it.size } ?: 0
            out += Block.Table(name, grid.map { it + List(w - it.size) { "" } }, rows.size > MAX_ROWS)
        }
        return out
    }

    /** Excel sayıları: "3.5000000000000004" gibi kayan nokta kalıntılarını sadeleştirir, ondalık virgül kullanır. */
    fun number(v: String): String {
        val d = v.toDoubleOrNull() ?: return v
        if (d == Math.rint(d) && kotlin.math.abs(d) < 1e15) return d.toLong().toString()
        return "%.10f".format(Locale.ROOT, d).trimEnd('0').trimEnd('.').replace('.', ',')
    }

    // ---- PowerPoint ----

    private fun pptx(z: ZipFile): List<Block> {
        val names = z.entries().asSequence().map { it.name }
            .mapNotNull { n -> Regex("^ppt/slides/slide(\\d+)\\.xml$").find(n)?.let { it.groupValues[1].toInt() to n } }
            .sortedBy { it.first }.toList()
        return names.mapIndexed { i, (_, path) ->
            val root = parse(z, path) ?: return@mapIndexed Block.Slide(i + 1, "", emptyList())
            // Başlık yer tutucusu varsa başlık odur; yoksa ilk paragraf
            var title = ""
            val lines = ArrayList<String>()
            for (sp in root.all("sp")) {
                val isTitle = sp.all("ph").any { it.getAttribute("type") in setOf("title", "ctrTitle") }
                val paras = sp.all("p").map { p -> p.all("t").joinToString("") { it.textContent } }.filter { it.isNotBlank() }
                if (isTitle && title.isEmpty()) title = paras.joinToString(" ") else lines += paras
            }
            root.all("tbl").forEach { t -> t.all("tr").forEach { tr -> lines += tr.all("tc").joinToString(" · ") { tc -> tc.all("t").joinToString("") { it.textContent } } } }
            if (title.isEmpty() && lines.isNotEmpty()) title = lines.removeAt(0)
            Block.Slide(i + 1, title, lines)
        }
    }

    // ---- OpenDocument ----

    private fun odText(n: Node): String {
        val sb = StringBuilder()
        fun walk(x: Node) {
            when {
                x.nodeType == Node.TEXT_NODE -> sb.append(x.nodeValue)
                x is Element -> when (x.localName) {
                    "s" -> sb.append(" ".repeat(x.attr("c")?.toIntOrNull() ?: 1))
                    "tab" -> sb.append('\t')
                    "line-break" -> sb.append('\n')
                    "note", "annotation" -> {}
                    else -> x.kids().forEach(::walk)
                }
            }
        }
        walk(n)
        return sb.toString()
    }

    private fun odTable(t: Element): Block.Table {
        val rows = ArrayList<List<String>>()
        for (tr in t.all("table-row").take(MAX_ROWS)) {
            val cells = ArrayList<String>()
            for (tc in tr.els().filter { it.localName == "table-cell" || it.localName == "covered-table-cell" }) {
                val rep = (tc.attr("number-columns-repeated")?.toIntOrNull() ?: 1).coerceAtMost(MAX_COLS)
                val text = tc.els("p").joinToString("\n") { odText(it) }
                repeat(rep) { if (cells.size < MAX_COLS) cells += text }
            }
            rows += cells
        }
        // Sondaki boş satır ve sütunları at (hesap tablolarında binlerce tekrar eden boş hücre olur)
        val trimmedRows = rows.dropLastWhile { r -> r.all { it.isBlank() } }
        val w = trimmedRows.maxOfOrNull { r -> r.indexOfLast { it.isNotBlank() } + 1 } ?: 0
        return Block.Table(t.attr("name"), trimmedRows.map { r -> (0 until w).map { r.getOrElse(it) { "" } } }, t.all("table-row").size > MAX_ROWS)
    }

    private fun odf(z: ZipFile, sheets: Boolean, slides: Boolean): List<Block> {
        val body = parse(z, "content.xml")?.all("body")?.firstOrNull() ?: throw IOException("Belge okunamadı")
        val out = ArrayList<Block>()
        when {
            sheets -> body.all("table").forEach { out += odTable(it) }
            slides -> body.all("page").forEachIndexed { i, page ->
                val lines = page.all("p").map { odText(it) }.filter { it.isNotBlank() }.toMutableList()
                out += Block.Slide(i + 1, if (lines.isEmpty()) "" else lines.removeAt(0), lines)
            }
            else -> {
                val text = body.els("text").firstOrNull() ?: body
                fun walk(n: Element) {
                    for (c in n.els()) when (c.localName) {
                        "h" -> odText(c).takeIf { it.isNotBlank() }?.let { out += Block.Heading(it.trim(), (c.attr("outline-level")?.toIntOrNull() ?: 1).coerceIn(1, 4)) }
                        "p" -> odText(c).takeIf { it.isNotBlank() }?.let { out += Block.Para(it.trimEnd()) }
                        "table" -> out += odTable(c)
                        "list", "list-item", "section", "list-header" -> walk(c)
                    }
                }
                walk(text)
            }
        }
        return out
    }
}
