package com.linxi.mandu.data.archive

/** 条目名归一化：统一 '/'，去掉前导 "./" 与 "/"，压缩连续斜杠。 */
internal fun normalizeEntryName(raw: String): String {
    var s = raw.replace('\\', '/').trim()
    while (s.startsWith("./")) s = s.substring(2)
    while (s.startsWith("/")) s = s.substring(1)
    while (s.contains("//")) s = s.replace("//", "/")
    return s
}
