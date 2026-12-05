package app.fasaha.platform

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import java.io.File

/** Set by MainActivity before anything else runs. */
lateinit var appContext: Context

actual fun appDataDir(): String = appContext.filesDir.absolutePath

actual fun readAppFile(name: String): String? = File(appDataDir(), name).takeIf { it.exists() }?.readText()

actual fun writeAppFile(
    name: String,
    text: String,
) {
    writeFileAtomically(File(appDataDir(), name), text)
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
    return { launcher.launch(arrayOf("text/plain", "text/markdown", "text/*", "application/json", "application/octet-stream")) }
}

@Composable
actual fun rememberFileSaver(onDone: (Boolean) -> Unit): (name: String, text: String) -> Unit {
    var pending by remember { mutableStateOf("") }
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
            if (uri == null) {
                onDone(false)
            } else {
                val ok =
                    runCatching {
                        appContext.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(pending.encodeToByteArray()) }
                    }.isSuccess
                pending = ""
                onDone(ok)
            }
        }
    return { name, text ->
        pending = text
        launcher.launch(name)
    }
}
