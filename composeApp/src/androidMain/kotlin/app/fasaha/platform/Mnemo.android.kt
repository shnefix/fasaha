package app.fasaha.platform

import android.net.Uri
import android.os.Bundle

/**
 * Talks to Mnemo's `InboxProvider` through `ContentResolver.call`. The release Mnemo
 * (`app.mnemo`) is preferred; the test build (`app.mnemo.debug`) is used when it's the only one.
 */
private object AndroidMnemo : MnemoLink {
    private val packages = listOf("app.mnemo", "app.mnemo.debug")

    private fun authority(): String? =
        packages
            .firstOrNull { pkg ->
                val granted =
                    appContext.checkSelfPermission("$pkg.permission.INBOX") == android.content.pm.PackageManager.PERMISSION_GRANTED
                granted && appContext.packageManager.resolveContentProvider("$pkg.inbox", 0) != null
            }?.let { "$it.inbox" }

    private fun call(
        method: String,
        extras: Bundle,
    ): Bundle {
        val auth = authority() ?: throw IllegalStateException("Mnemo isn't installed, or it's an old version without the inbox.")
        return appContext.contentResolver.call(Uri.parse("content://$auth"), method, null, extras)
            ?: throw IllegalStateException("Mnemo didn't answer.")
    }

    override fun available(): Boolean = authority() != null

    override fun add(card: MnemoCard): MnemoAdded {
        val b =
            call(
                "add",
                Bundle().apply {
                    putString("app", "Fasaha")
                    putString("word", card.word)
                    putString("lemma", card.lemma)
                    putString("meaning", card.meaning)
                    putString("ipa", card.ipa)
                    putString("example", card.example)
                    putString("sentence", card.sentence)
                    putString("topic", card.topic)
                    putString("level", card.level)
                },
            )
        return MnemoAdded(b.getLong("noteId"), b.getBoolean("duplicate"))
    }

    override fun status(noteIds: LongArray): IntArray =
        call("status", Bundle().apply { putLongArray("ids", noteIds) }).getIntArray("states") ?: IntArray(noteIds.size) { -1 }

    override fun renameTopic(
        from: String,
        to: String,
    ): Boolean =
        runCatching {
            call(
                "renameTopic",
                Bundle().apply {
                    putString("app", "Fasaha")
                    putString("from", from)
                    putString("to", to)
                },
            ).getBoolean("renamed")
        }.getOrDefault(false)
}

actual fun mnemoLink(): MnemoLink = AndroidMnemo
