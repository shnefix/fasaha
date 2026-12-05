package app.fasaha.platform

import java.io.File
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermissions

actual object Secrets {
    private val file get() = File(appDataDir(), "ai-key")

    @Volatile private var cached: String? = null

    @Volatile private var loaded = false

    actual fun apiKey(): String? {
        if (!loaded) {
            cached = read()
            loaded = true
        }
        return cached
    }

    private fun read(): String? =
        file
            .takeIf { it.exists() }
            ?.readText()
            ?.trim()
            ?.ifBlank { null } ?: System.getenv("ANTHROPIC_API_KEY")

    actual fun setApiKey(key: String?) {
        cached = key?.trim()?.ifBlank { null } ?: System.getenv("ANTHROPIC_API_KEY")
        loaded = true
        if (key.isNullOrBlank()) {
            file.delete()
            return
        }
        file.writeText(key.trim())
        runCatching { Files.setPosixFilePermissions(file.toPath(), PosixFilePermissions.fromString("rw-------")) }
    }
}

actual fun refreshWidgets() {}
