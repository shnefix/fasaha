package app.fasaha.ai

import app.fasaha.platform.Secrets

/** The AI tasks for the saved key, made once per key and shared by everything that asks. */
class AiAccess(
    private val factory: (String) -> AiTasks,
) {
    private var cached: Pair<String, AiTasks>? = null

    @kotlin.jvm.Synchronized
    fun tasks(): AiTasks {
        val key = Secrets.apiKey() ?: throw AiException("Add your AI key in Settings to use this.")
        cached?.let { (k, t) -> if (k == key) return t }
        return factory(key).also { cached = key to it }
    }

    /** Checks [key] before it is saved. */
    suspend fun check(key: String) = factory(key.trim()).checkKey()
}
