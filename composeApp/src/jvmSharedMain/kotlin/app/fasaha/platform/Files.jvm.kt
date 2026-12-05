package app.fasaha.platform

import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/** Writes [text] to a temporary file, flushes it to disk, then swaps it in for [file] in one step. */
internal fun writeFileAtomically(
    file: File,
    text: String,
) {
    val tmp = File(file.parentFile, "${file.name}.tmp")
    FileOutputStream(tmp).use { out ->
        out.write(text.encodeToByteArray())
        out.fd.sync()
    }
    try {
        Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
    } catch (e: java.nio.file.AtomicMoveNotSupportedException) {
        Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING)
    }
}
