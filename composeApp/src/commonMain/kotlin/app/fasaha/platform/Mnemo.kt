package app.fasaha.platform

/** One saved word, as it goes to Mnemo. */
data class MnemoCard(
    val word: String,
    val lemma: String,
    val meaning: String,
    val ipa: String,
    val example: String,
    /** The original sentence, with the word in **bold**. */
    val sentence: String,
    val topic: String,
    /** b2, c1, c2 or mine. */
    val level: String,
)

/** What Mnemo answered: the note id, and whether that word was already there. */
data class MnemoAdded(
    val noteId: Long,
    val duplicate: Boolean,
)

/** The link to Mnemo's inbox on the same phone (see "Link with Mnemo" in TECH.md). */
interface MnemoLink {
    /** True when a Mnemo that has the inbox is installed and lets us in. */
    fun available(): Boolean

    fun add(card: MnemoCard): MnemoAdded

    /** Each note's state in Mnemo: -1 gone, 0 new, 1 learning, 2 learned (mature). */
    fun status(noteIds: LongArray): IntArray

    /** Renames a topic's sub-deck in Mnemo; false when there was nothing to rename. */
    fun renameTopic(
        from: String,
        to: String,
    ): Boolean
}

/** [MnemoLink.available], false when asking fails. */
fun MnemoLink.isAvailable(): Boolean = runCatching { available() }.getOrDefault(false)

/** No Mnemo here (desktop, tests). */
object NoMnemo : MnemoLink {
    override fun available() = false

    override fun add(card: MnemoCard): MnemoAdded = throw IllegalStateException("Mnemo isn't installed on this device.")

    override fun status(noteIds: LongArray): IntArray = IntArray(noteIds.size) { -1 }

    override fun renameTopic(
        from: String,
        to: String,
    ) = false
}

expect fun mnemoLink(): MnemoLink
