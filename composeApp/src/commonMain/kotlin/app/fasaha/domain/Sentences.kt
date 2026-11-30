package app.fasaha.domain

/** Sentence boundaries inside a chapter body (paragraphs are separated by a blank line). */
object Sentences {
    private fun isEnd(c: Char) = c == '.' || c == '!' || c == '?' || c == '…'

    private fun isCloser(c: Char) = c == '"' || c == '”' || c == '’' || c == '\'' || c == ')'

    /** Every sentence of [body], in order (for Listen). */
    fun all(body: String): List<IntRange> {
        val out = mutableListOf<IntRange>()
        var i = 0
        while (i < body.length) {
            if (body[i].isWhitespace()) {
                i++
                continue
            }
            val r = at(body, i)
            if (r.isEmpty() || r.last < i) {
                i++
                continue
            }
            out += r
            i = r.last + 1
        }
        return out
    }

    /** The sentence containing [offset], as `start until end` (end exclusive, without trailing space). */
    fun at(
        body: String,
        offset: Int,
    ): IntRange {
        if (body.isEmpty()) return IntRange.EMPTY
        val o = offset.coerceIn(0, body.length - 1)
        var s = o
        while (s > 0) {
            val p = body[s - 1]
            if (p == '\n') break
            if (p.isWhitespace() && s >= 2 && (isEnd(body[s - 2]) || (isCloser(body[s - 2]) && s >= 3 && isEnd(body[s - 3])))) break
            s--
        }
        while (s < body.length && body[s].isWhitespace()) s++
        var e = o
        while (e < body.length) {
            val ch = body[e]
            if (ch == '\n') break
            if (isEnd(ch)) {
                e++
                while (e < body.length && (isEnd(body[e]) || isCloser(body[e]))) e++
                if (e >= body.length || body[e].isWhitespace()) break
                continue
            }
            e++
        }
        while (e > s && body[e - 1].isWhitespace()) e--
        return s until e
    }

    /** [range] grown by one sentence after it (or unchanged at the end of the body). */
    fun extendForward(
        body: String,
        range: IntRange,
    ): IntRange {
        var n = range.last + 1
        while (n < body.length && body[n].isWhitespace()) n++
        if (n >= body.length) return range
        return range.first..at(body, n).last
    }

    /** [range] grown by one sentence before it. */
    fun extendBackward(
        body: String,
        range: IntRange,
    ): IntRange {
        var p = range.first - 1
        while (p >= 0 && body[p].isWhitespace()) p--
        if (p < 0) return range
        return at(body, p).first..range.last
    }

    /** [range] shrunk by its last sentence, if it has more than one. */
    fun shrinkForward(
        body: String,
        range: IntRange,
    ): IntRange {
        val last = at(body, range.last)
        if (last.first <= range.first) return range
        var e = last.first
        while (e > range.first && body[e - 1].isWhitespace()) e--
        return range.first until e
    }
}
