package com.dado.prezzicarburante.data.map

internal enum class NoticeGroup { Styles, Engine, Android }

internal enum class MapNoticeFile(val group: NoticeGroup, val path: String) {
    Credits(NoticeGroup.Styles, "NOTICE.txt"),
    OpenFreeMap(NoticeGroup.Styles, "licenses/openfreemap-styles.txt"),
    Liberty(NoticeGroup.Styles, "licenses/liberty.txt"),
    Dark(NoticeGroup.Styles, "licenses/dark.txt"),
    MapLibre(NoticeGroup.Engine, "licenses/maplibre-android.txt"),
    FreeType(NoticeGroup.Engine, "licenses/freetype-credit.txt"),
    HarfBuzz(NoticeGroup.Engine, "licenses/harfbuzz.txt"),
    Native(NoticeGroup.Engine, "licenses/native-additional.txt"),
    Gestures(NoticeGroup.Android, "licenses/gestures.txt"),
    JavaUtilities(NoticeGroup.Android, "licenses/maplibre-java.txt"),
    AndroidComponents(NoticeGroup.Android, "licenses/android-components.txt"),
    Apache(NoticeGroup.Android, "licenses/apache-2.0.txt"),
}

internal data class NoticeSpan(val text: String, val url: String? = null)

internal sealed interface NoticeBlock {
    data class Heading(val text: String, val level: Int) : NoticeBlock
    data class Paragraph(val spans: List<NoticeSpan>, val quote: Boolean, val bullet: Boolean) : NoticeBlock
    data object Rule : NoticeBlock
}

// Only the syntax in the four original style and data notices. Unrecognised text stays visible.
private val definition = Regex("""^\[([^]]+)]:\s+(https://\S+)$""", RegexOption.MULTILINE)
private val heading = Regex("""(#{1,4}) (.+)""")
private val link = Regex(
    """\[([^]]+)](?:\(<(https://[^>]+)>\)|\((https://[^)\s]+)\)|\[([^]]+)])|https://[^\s)]+(?<![.,])""",
)

private fun noticeSpans(text: String, references: Map<String, String>): List<NoticeSpan> = buildList {
    var start = 0
    for (match in link.findAll(text)) {
        if (match.range.first > start) add(NoticeSpan(text.substring(start, match.range.first)))
        val (label, enclosed, inline, reference) = match.destructured
        val url = when {
            reference.isNotEmpty() -> references[reference]
            enclosed.isNotEmpty() -> enclosed
            inline.isNotEmpty() -> inline
            else -> match.value
        }
        if (url == null) add(NoticeSpan(match.value)) else add(NoticeSpan(label.ifEmpty { url }, url))
        start = match.range.last + 1
    }
    if (start < text.length) add(NoticeSpan(text.substring(start)))
}

// Keep the legal text verbatim, including visible Markdown labels and destinations.
// Split on blank lines so long licences can be displayed a paragraph at a time.
private val legalUrl = Regex("""https://[^\s\[\]()<>"`]+(?<![.,])""")

private fun legalParagraph(text: String): NoticeBlock.Paragraph {
    val spans = buildList {
        var start = 0
        for (match in legalUrl.findAll(text)) {
            if (start < match.range.first) add(NoticeSpan(text.substring(start, match.range.first)))
            add(NoticeSpan(match.value, match.value))
            start = match.range.last + 1
        }
        if (start < text.length) add(NoticeSpan(text.substring(start)))
    }
    return NoticeBlock.Paragraph(spans, quote = false, bullet = false)
}

internal fun MapNoticeFile.formatNotice(source: String): List<NoticeBlock> {
    val text = source.replace("\r\n", "\n")
    if (group != NoticeGroup.Styles) return text.split("\n\n").map(::legalParagraph)
    val references = definition.findAll(text).associate { it.groupValues[1] to it.groupValues[2] }
    val sections = text.split(Regex("""\n{2,}"""))
    return buildList {
        for ((index, section) in sections.withIndex()) {
            val block = section.trim()
            if (block.isEmpty() || definition.matches(block)) continue
            if (block == "---") {
                add(NoticeBlock.Rule)
                continue
            }
            val title = heading.matchEntire(block)
            if (title != null) {
                val (prefix, name) = title.destructured
                add(NoticeBlock.Heading(name.removeSurrounding("**"), prefix.length))
                continue
            }
            // The project notice is plain text. Preserve its separate attribution and URL lines.
            val credits = this@formatNotice == MapNoticeFile.Credits
            val lines = block.lines().toMutableList()
            if (credits && !lines.first().startsWith("https://")) {
                add(NoticeBlock.Heading(lines.removeAt(0), if (index == 0) 1 else 2))
            }
            val quote = block.startsWith("> ")
            val paragraph = StringBuilder()
            var bullet = false
            fun flush() {
                if (paragraph.isEmpty()) return
                add(NoticeBlock.Paragraph(noticeSpans(paragraph.toString(), references), quote, bullet))
                paragraph.clear()
            }
            for (line in lines) {
                val content = line.trim().removePrefix("> ")
                val item = content.startsWith("* ")
                if (item) flush()
                if (paragraph.isEmpty()) bullet = item
                else paragraph.append(if (credits || content.startsWith("[© ")) '\n' else ' ')
                paragraph.append(content.removePrefix("* "))
            }
            flush()
        }
    }
}
