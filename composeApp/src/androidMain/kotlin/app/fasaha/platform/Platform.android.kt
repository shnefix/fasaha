package app.fasaha.platform

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import java.io.File

/** Set by MainActivity before anything else runs. */
lateinit var appContext: Context

actual fun appDataDir(): String = appContext.filesDir.absolutePath

actual fun readAppFile(name: String): String? = File(appDataDir(), name).takeIf { it.exists() }?.readText()

actual fun writeAppFile(
    name: String,
    text: String,
) {
    File(appDataDir(), name).writeText(text)
}

@Composable
actual fun rememberTextFilePicker(onPicked: (PickedFile?) -> Unit): () -> Unit {
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            if (uri == null) {
                onPicked(null)
            } else {
                val ctx = appContext
                val name =
                    ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                        if (c.moveToFirst()) c.getString(0) else null
                    } ?: "script.txt"
                val text = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() }
                onPicked(text?.let { PickedFile(name, it) })
            }
        }
    return { launcher.launch(arrayOf("text/plain", "text/markdown", "text/*", "application/octet-stream")) }
}
