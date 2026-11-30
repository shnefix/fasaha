package app.fasaha.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.awt.FileDialog
import java.awt.Frame
import java.io.File

actual fun appDataDir(): String {
    (System.getProperty("fasaha.dataDir") ?: System.getenv("FASAHA_DATA_DIR"))?.let { return File(it).apply { mkdirs() }.absolutePath }
    val home = System.getProperty("user.home")
    val base = System.getenv("XDG_DATA_HOME") ?: "$home/.local/share"
    return File(base, "Fasaha").apply { mkdirs() }.absolutePath
}

actual fun readAppFile(name: String): String? = File(appDataDir(), name).takeIf { it.exists() }?.readText()

actual fun writeAppFile(
    name: String,
    text: String,
) {
    File(appDataDir(), name).writeText(text)
}

@Composable
actual fun rememberTextFilePicker(onPicked: (PickedFile?) -> Unit): () -> Unit =
    remember(onPicked) {
        {
            val dialog = FileDialog(null as Frame?, "Import a script", FileDialog.LOAD)
            dialog.setFilenameFilter { _, n -> n.endsWith(".txt") || n.endsWith(".md") }
            dialog.isVisible = true
            val file = dialog.files.firstOrNull()
            onPicked(file?.let { PickedFile(it.name, it.readText()) })
        }
    }
