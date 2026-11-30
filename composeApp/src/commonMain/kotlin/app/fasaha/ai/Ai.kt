package app.fasaha.ai

/** Model ids from docs/TECH.md. */
object Models {
    const val FAST = "claude-haiku-5-5"
    const val WRITER = "claude-sonnet-5-5"
}

/** A failed AI call, with a message that can be shown as is. [offline] calls are queued and retried. */
class AiException(
    message: String,
    val offline: Boolean = false,
) : Exception(message)

/** One text-in, text-out call to Claude. Tests use a fake. */
fun interface Ai {
    suspend fun ask(
        model: String,
        system: String,
        user: String,
        maxTokens: Long,
    ): String

    /** Like [ask], but hands each piece of text to [onText] as it arrives (for long writing). */
    suspend fun stream(
        model: String,
        system: String,
        user: String,
        maxTokens: Long,
        onText: (String) -> Unit,
    ): String = ask(model, system, user, maxTokens).also(onText)
}

/** The real client for [apiKey] (Claude API, official SDK). */
expect fun createAi(apiKey: String): Ai
