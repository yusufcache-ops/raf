package com.lexi.raf

import java.util.Locale

/** Bayt sayısını Türkçe okunur boyuta çevirir: 1536 -> "1,5 KB". */
fun sizeText(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val units = listOf("KB", "MB", "GB", "TB")
    var v = bytes / 1024.0
    var i = 0
    while (v >= 1024 && i < units.lastIndex) { v /= 1024; i++ }
    val s = if (v >= 100) String.format(Locale.ROOT, "%.0f", v) else String.format(Locale.ROOT, "%.1f", v).removeSuffix(".0")
    return s.replace('.', ',') + " " + units[i]
}
