package dev.brahmkshatriya.echo.extension

/**
 * Pure-Kotlin Apple Music style TTML parser: one p element per line, optional span syllables,
 * begin/end/dur in "12.3s", "1234ms", "00:00:12.345" or SMPTE.
 * Tolerant: a malformed document yields no lines instead of an exception.
 */
internal object Ttml {

    private val P_TAG = Regex("""<(?:[A-Za-z0-9_-]+:)?p\b([^>]*)>([\s\S]*?)</(?:[A-Za-z0-9_-]+:)?p>""", RegexOption.IGNORE_CASE)
    private val SPAN_TAG = Regex("""<(?:[A-Za-z0-9_-]+:)?span\b([^>]*)>([\s\S]*?)</(?:[A-Za-z0-9_-]+:)?span>""", RegexOption.IGNORE_CASE)
    private val ATTR_RE = Regex("""([A-Za-z0-9_:-]+)\s*=\s*(?:"([^"]*)"|'([^']*)')""")
    private val BR_TAG = Regex("""<(?:[A-Za-z0-9_-]+:)?br\s*/?>""", RegexOption.IGNORE_CASE)
    private val ANY_TAG = Regex("""<[^>]+>""")

    fun parse(xml: String, fallbackEndMs: Long = 0L): List<Line> {
        if (!xml.contains("<p", ignoreCase = true)) return emptyList()
        val lines = mutableListOf<Line>()
        for (match in P_TAG.findAll(xml)) {
            val attrs = parseAttrs(match.groupValues[1])
            val body = match.groupValues[2]
            val start = time(attrs, "begin") ?: continue
            var end = time(attrs, "end") ?: time(attrs, "dur")?.let { start + it } ?: -1L
            val text = cleanText(body)
            if (text.isEmpty()) continue
            val words = wordSpans(body)
            if (end < 0) end = words.lastOrNull()?.endMs ?: start
            lines += Line(start, maxOf(end, start + 1), text, words)
        }
        lines.sortBy { it.startMs }
        return lines.mapIndexed { index, line ->
            if (line.endMs <= line.startMs) {
                val next = lines.getOrNull(index + 1)?.startMs
                line.copy(endMs = maxOf(line.startMs + 1, next ?: fallbackEndMs.takeIf { it > line.startMs } ?: (line.startMs + 5_000)))
            } else {
                line
            }
        }
    }

    private fun wordSpans(body: String): List<Word> {
        val matches = SPAN_TAG.findAll(body).toList()
        val words = mutableListOf<Word>()
        for (i in matches.indices) {
            val match = matches[i]
            val attrs = parseAttrs(match.groupValues[1])
            val start = time(attrs, "begin") ?: continue
            val end = time(attrs, "end") ?: time(attrs, "dur")?.let { start + it } ?: start
            val inner = match.groupValues[2]
            val text = cleanText(inner)
            if (text.isEmpty()) continue
            val nextStart = matches.getOrNull(i + 1)?.range?.first
            val gapHasSpace = nextStart != null &&
                nextStart > match.range.last + 1 &&
                body.substring(match.range.last + 1, nextStart).any { it.isWhitespace() }
            val hasTrailingSpace = (nextStart != null && inner.lastOrNull()?.isWhitespace() == true) || gapHasSpace
            words += Word(start, maxOf(end, start + 1), text, if (hasTrailingSpace) " " else "")
        }
        return words.sortedBy { it.startMs }
    }

    private fun parseAttrs(raw: String): Map<String, String> {
        val out = LinkedHashMap<String, String>()
        for (m in ATTR_RE.findAll(raw)) {
            val name = m.groupValues[1]
            val value = m.groupValues[2].ifEmpty { m.groupValues[3] }
            out[name] = value
            val local = name.substringAfter(':')
            if (local != name && local !in out) out[local] = value
        }
        return out
    }

    private fun time(attrs: Map<String, String>, name: String): Long? {
        val raw = attrs[name] ?: attrs["tts:$name"] ?: attrs["tt:$name"] ?: return null
        return if (raw.isBlank()) null else parseTime(raw)
    }

    fun parseTime(raw: String): Long? {
        val value = raw.trim()
        if (value.isEmpty() || value == "indefinite") return null
        if (value.endsWith("ms")) return value.dropLast(2).toDoubleOrNull()?.toLong()
        if (value.endsWith("s")) return value.dropLast(1).toDoubleOrNull()?.let { (it * 1000).toLong() }
        if (value.endsWith("m")) return value.dropLast(1).toDoubleOrNull()?.let { (it * 60_000).toLong() }
        if (value.endsWith("h")) return value.dropLast(1).toDoubleOrNull()?.let { (it * 3_600_000).toLong() }
        val parts = value.split(":")
        return when (parts.size) {
            2 -> {
                val minutes = parts[0].toLongOrNull() ?: return null
                val seconds = parts[1].toDoubleOrNull() ?: return null
                minutes * 60_000 + (seconds * 1000).toLong()
            }
            3 -> {
                val hours = parts[0].toLongOrNull() ?: return null
                val minutes = parts[1].toLongOrNull() ?: return null
                val seconds = parts[2].toDoubleOrNull() ?: return null
                hours * 3_600_000 + minutes * 60_000 + (seconds * 1000).toLong()
            }
            4 -> {
                val hours = parts[0].toLongOrNull() ?: return null
                val minutes = parts[1].toLongOrNull() ?: return null
                val seconds = parts[2].toLongOrNull() ?: return null
                val frames = parts[3].toDoubleOrNull() ?: return null
                hours * 3_600_000 + minutes * 60_000 + seconds * 1_000 + (frames * 1000 / 30).toLong()
            }
            else -> null
        }
    }

    private fun cleanText(raw: String): String {
        val withBreaks = BR_TAG.replace(raw, "\n")
        val stripped = decodeEntities(ANY_TAG.replace(withBreaks, ""))
        val collapsed = StringBuilder(stripped.length)
        var pendingSpace = false
        for (char in stripped) {
            if (char.isWhitespace()) {
                pendingSpace = true
            } else {
                if (pendingSpace && collapsed.isNotEmpty()) collapsed.append(' ')
                pendingSpace = false
                collapsed.append(char)
            }
        }
        return collapsed.toString().trim()
    }
}
