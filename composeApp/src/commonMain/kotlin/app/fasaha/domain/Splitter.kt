package app.fasaha.domain

/** One chapter after splitting: its title and the cleaned reading text (paragraphs split by a blank line). */
data class SplitChapter(
    val title: String,
    val body: String,
)

data class SplitResult(
    /** A title found in the text's header (the first heading or line), or null. */
    val suggestedTitle: String?,
    val chapters: List<SplitChapter>,
)

/**
 * Splits a script into chapters and cleans it for reading.
 *
 * Markers, tried in this order (the first kind found wins):
 * 1. `CHAPTER n: NAME` lines and `CONCLUSION`
 * 2. Markdown `#` and `##` headings
 * 3. `----` or `====` separator lines
 *
 * With none of them, the text is cut into parts of about [WORDS_PER_PART] words at paragraph ends.
 * Bracketed cues such as `[NARRATOR]` are removed, and the header block before the first chapter
 * is dropped when it's short (its first line becomes the suggested title).
 */
object Splitter {
    const val WORDS_PER_PART = 1500
    private const val MIN_INTRO_WORDS = 40

    private val chapterLine =
        Regex("""^\W*(chapter\s+(\d+|[ivxlc]+|[a-z]+)\b.*|conclusion\b.*|epilogue\b.*|prologue\b.*)$""", RegexOption.IGNORE_CASE)
    private val headingLine = Regex("""^(#{1,2})\s+(.+?)\s*#*$""")
    private val separatorLine = Regex("""^\s*(-{4,}|={4,}|\*{3,}|_{4,})\s*$""")
    private val cue = Regex("""\[[^\]\n]{1,60}]""")
    private val titleLine = Regex("""^\W*title\s*:\s*(.+)$""", RegexOption.IGNORE_CASE)

    fun split(raw: String): SplitResult {
        val lines = raw.replace("\r\n", "\n").replace('\r', '\n').lines()

        val chapterIdx = lines.indices.filter { isChapterMarker(lines[it]) }
        val headingIdx = lines.indices.filter { headingLine.matches(lines[it].trim()) }
        val sepIdx = lines.indices.filter { separatorLine.matches(lines[it]) }

        return when {
            chapterIdx.isNotEmpty() -> byMarkers(lines, chapterIdx, titled = true)
            headingIdx.size >= 2 -> byHeadings(lines, headingIdx)
            sepIdx.isNotEmpty() -> byMarkers(lines, sepIdx, titled = false)
            else -> bySize(lines)
        }
    }

    private fun isChapterMarker(line: String): Boolean {
        val t = line.trim().trim('*', '_', '#', ' ')
        if (t.isEmpty() || t.length > 90) return false
        return chapterLine.matches(t)
    }

    private fun byMarkers(
        lines: List<String>,
        idx: List<Int>,
        titled: Boolean,
    ): SplitResult {
        val header = lines.subList(0, idx.first())
        val (suggested, intro) = header(header)
        val out = mutableListOf<SplitChapter>()
        if (titled) {
            intro?.let { out += SplitChapter("Introduction", it) }
        } else {
            // With separators, the text before the first one is a real part (minus a title line).
            val firstPart = if (suggested != null) clean(header).substringAfter("\n\n", "") else clean(header)
            if (firstPart.isNotBlank()) out += SplitChapter("Part 1", firstPart)
        }
        idx.forEachIndexed { n, start ->
            val end = idx.getOrNull(n + 1) ?: lines.size
            val bodyLines = lines.subList(start + 1, end)
            val title = if (titled) chapterTitle(lines[start]) else "Part ${out.size + 1}"
            val body = clean(bodyLines)
            if (body.isNotBlank()) out += SplitChapter(title, body)
        }
        if (!titled) out.forEachIndexed { i, c -> out[i] = c.copy(title = "Part ${i + 1}") }
        return SplitResult(suggested, out.ifEmpty { listOf(SplitChapter("Part 1", clean(lines))) })
    }

    private fun byHeadings(
        lines: List<String>,
        idx: List<Int>,
    ): SplitResult {
        // A single top `#` heading followed by `##` headings is the script's title, not a chapter.
        val levels = idx.map { headingLine.matchEntire(lines[it].trim())!!.groupValues[1].length }
        var marks = idx
        var suggested: String? = null
        if (levels.count { it == 1 } == 1 && levels.first() == 1 && levels.drop(1).any { it == 2 }) {
            suggested = headingLine.matchEntire(lines[idx.first()].trim())!!.groupValues[2].let(::stripInline)
            marks = idx.drop(1)
        }
        val res = byMarkersWithTitles(lines, marks, suggested, idx.first())
        return res
    }

    private fun byMarkersWithTitles(
        lines: List<String>,
        marks: List<Int>,
        knownTitle: String?,
        firstHeading: Int,
    ): SplitResult {
        val headerEnd = marks.first()
        val headerLines = lines.subList(0, headerEnd).filterIndexed { i, _ -> !(knownTitle != null && i == firstHeading) }
        val (suggested, intro) = header(headerLines)
        val out = mutableListOf<SplitChapter>()
        intro?.let { out += SplitChapter("Introduction", it) }
        marks.forEachIndexed { n, start ->
            val end = marks.getOrNull(n + 1) ?: lines.size
            val title = stripInline(headingLine.matchEntire(lines[start].trim())!!.groupValues[2])
            val body = clean(lines.subList(start + 1, end))
            if (body.isNotBlank()) out += SplitChapter(title, body)
        }
        return SplitResult(knownTitle ?: suggested, out)
    }

    private fun bySize(lines: List<String>): SplitResult {
        val (suggested, _) = header(emptyList())
        val paragraphs = clean(lines).split("\n\n").filter { it.isNotBlank() }
        val parts = mutableListOf<MutableList<String>>(mutableListOf())
        var words = 0
        for (p in paragraphs) {
            val w = wordCount(p)
            if (words > 0 && words + w > WORDS_PER_PART) {
                parts += mutableListOf<String>()
                words = 0
            }
            parts.last() += p
            words += w
        }
        val chapters =
            parts.filter { it.isNotEmpty() }.mapIndexed { i, ps ->
                SplitChapter(if (parts.size == 1) "Full text" else "Part ${i + 1}", ps.joinToString("\n\n"))
            }
        return SplitResult(suggested, chapters.ifEmpty { listOf(SplitChapter("Full text", "")) })
    }

    /** The header block: a title (first heading, `Title:` line, or short first line) and an intro when it is long enough. */
    private fun header(lines: List<String>): Pair<String?, String?> {
        val nonBlank = lines.map { it.trim() }.filter { it.isNotEmpty() && !separatorLine.matches(it) }
        if (nonBlank.isEmpty()) return null to null
        val first = nonBlank.first()
        val title =
            titleLine.matchEntire(first)?.groupValues?.get(1)
                ?: headingLine.matchEntire(first)?.groupValues?.get(2)
                ?: first.takeIf { it.length <= 80 && !it.endsWith('.') }
        val rest = if (title != null) nonBlank.drop(1) else nonBlank
        val intro = clean(rest).takeIf { wordCount(it) >= MIN_INTRO_WORDS }
        return title?.let { stripInline(cue.replace(it, "")).trim().trim('"', '“', '”').ifBlank { null } } to intro
    }

    private fun chapterTitle(line: String): String {
        val t = stripInline(line.trim().trim('#', ' ')).trim()
        // "CHAPTER 1: THE DREAM" -> "Chapter 1: The Dream"
        return if (t == t.uppercase()) titleCase(t) else t
    }

    private val smallWords = setOf("a", "an", "and", "the", "of", "in", "on", "to", "for", "at", "by", "or", "with", "from")

    private fun titleCase(s: String): String =
        s
            .lowercase()
            .split(' ')
            .mapIndexed { i, w ->
                val prev =
                    s
                        .lowercase()
                        .split(' ')
                        .getOrNull(i - 1)
                        .orEmpty()
                if (i > 0 &&
                    w in smallWords &&
                    !prev.endsWith(':')
                ) {
                    w
                } else {
                    w.replaceFirstChar { if (it.isLetter()) it.uppercaseChar() else it }
                }
            }.joinToString(" ")
            .replace(Regex("""\b(Ii|Iii|Iv|Vi|Vii|Viii|Ix|Xi|Xii)\b""")) { it.value.uppercase() }

    /** Removes cues, markdown marks and line wrapping; paragraphs end up separated by one blank line. */
    fun clean(lines: List<String>): String {
        val paragraphs = mutableListOf<String>()
        val current = StringBuilder()

        fun flush() {
            val p = current.toString().replace(Regex("""\s+"""), " ").trim()
            if (p.isNotEmpty()) paragraphs += p
            current.clear()
        }
        for (rawLine in lines) {
            val line = rawLine.trim()
            if (line.isEmpty() || separatorLine.matches(line)) {
                flush()
                continue
            }
            val noCue = cue.replace(line, "").trim()
            // A line that was only a cue ("[MUSIC SWELLS]") goes away completely.
            if (noCue.isEmpty() || noCue.trim('(', ')', ' ').isEmpty()) continue
            val text = stripInline(noCue.removePrefix(">").trim().replace(Regex("""^#{1,6}\s+"""), ""))
            // Headings and list items inside a chapter become their own paragraphs.
            if (rawLine.trimStart().startsWith("#") || Regex("""^([-*]|\d+\.)\s""").containsMatchIn(line)) {
                flush()
                current.append(text.replace(Regex("""^([-*]|\d+\.)\s+"""), ""))
                flush()
            } else {
                if (current.isNotEmpty()) current.append(' ')
                current.append(text)
            }
        }
        flush()
        return paragraphs.joinToString("\n\n")
    }

    fun clean(text: String): String = clean(text.lines())

    private fun stripInline(s: String): String =
        s
            .replace(Regex("""\*\*(.+?)\*\*"""), "$1")
            .replace(Regex("""__(.+?)__"""), "$1")
            .replace(Regex("""(?<![\w*])\*(?!\s)(.+?)(?<!\s)\*(?![\w*])"""), "$1")
            .replace(Regex("""`([^`]+)`"""), "$1")

    fun wordCount(s: String): Int = s.split(Regex("""\s+""")).count { it.isNotBlank() }
}
