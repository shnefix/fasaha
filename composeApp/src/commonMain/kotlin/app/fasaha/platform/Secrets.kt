package app.fasaha.platform

/** The AI key. Android encrypts it with a Keystore key; desktop keeps it in a file only you can read. */
expect object Secrets {
    fun apiKey(): String?

    fun setApiKey(key: String?)
}

/** Reads text aloud with the platform voice (Android text-to-speech). */
expect object Speech {
    val available: Boolean

    fun speak(text: String)
}

/** Redraws the home-screen widgets (Android); nothing elsewhere. */
expect fun refreshWidgets()
