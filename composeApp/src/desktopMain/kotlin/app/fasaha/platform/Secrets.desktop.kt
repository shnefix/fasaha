package app.fasaha.platform

import java.io.File
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermissions

actual object Secrets {
    private val file get() = File(appDataDir(), "ai-key")

    actual fun apiKey(): String? =
        file
            .takeIf { it.exists() }
            ?.readText()
            ?.trim()
            ?.ifBlank { null } ?: System.getenv("ANTHROPIC_API_KEY")

    actual fun setApiKey(key: String?) {
        if (key.isNullOrBlank()) {
            file.delete()
            return
        }
        file.writeText(key.trim())
        runCatching { Files.setPosixFilePermissions(file.toPath(), PosixFilePermissions.fromString("rw-------")) }
    }
}

actual object Speech {
    actual val available: Boolean = true

    actual fun speak(text: String) {
        // spd-say or espeak, when one is installed.
        runCatching { ProcessBuilder("spd-say", "-l", "en", text).start() }
            .recoverCatching { ProcessBuilder("espeak", text).start() }
    }
}

actual fun refreshWidgets() {}
