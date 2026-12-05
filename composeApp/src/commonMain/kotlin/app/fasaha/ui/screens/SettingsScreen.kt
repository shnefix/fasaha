package app.fasaha.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import app.fasaha.Nav
import app.fasaha.ai.AiException
import app.fasaha.data.Repository
import app.fasaha.data.Sync
import app.fasaha.platform.PickedFile
import app.fasaha.platform.Secrets
import app.fasaha.platform.Updater
import app.fasaha.platform.rememberFileSaver
import app.fasaha.platform.rememberTextFilePicker
import app.fasaha.ui.AccentButton
import app.fasaha.ui.Pill
import app.fasaha.ui.ScreenHeader
import app.fasaha.ui.theme.LocalColors
import app.fasaha.ui.theme.ThemeState
import app.fasaha.ui.uiStyle
import app.fasaha.ui.update.UpdateCenter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SettingsScreen(
    repo: Repository,
    nav: Nav,
    theme: ThemeState,
) {
    val c = LocalColors.current
    val scope = rememberCoroutineScope()
    var updateStatus by remember { mutableStateOf<String?>(null) }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize().widthIn(max = 720.dp).align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { ScreenHeader("Settings") }
            item { Section("Theme") }
            item { ThemePicker(theme) }
            item { Section("AI") }
            item {
                var key by remember { mutableStateOf("") }
                var hasKey by remember { mutableStateOf(repo.words.hasKey()) }
                var summaries by remember { mutableStateOf(repo.words.summariesOn) }
                Text(
                    if (hasKey) {
                        "Your Claude API key is saved (encrypted on the phone)."
                    } else {
                        "Hard words, explanations and summaries need a Claude API key."
                    },
                    style = uiStyle(14, color = c.muted),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    key,
                    { key = it },
                    singleLine = true,
                    label = { Text(if (hasKey) "Replace the key" else "API key") },
                    visualTransformation =
                        PasswordVisualTransformation(),
                    colors = fieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                var checking by remember { mutableStateOf(false) }
                var keyMsg by remember { mutableStateOf<String?>(null) }
                var confirmRemove by remember { mutableStateOf(false) }

                fun save() {
                    Secrets.setApiKey(key)
                    key = ""
                    hasKey = true
                    repo.words.requestScan()
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AccentButton(if (checking) "Checking…" else "Save key", enabled = key.isNotBlank() && !checking) {
                        // Try the key first, so a mistyped one is caught now and not later in the background.
                        checking = true
                        keyMsg = null
                        scope.launch {
                            runCatching { repo.words.checkKey(key) }
                                .onSuccess {
                                    save()
                                    keyMsg = "The key works and is saved."
                                }.onFailure { e ->
                                    if (e is AiException && e.offline) {
                                        save()
                                        keyMsg = "Saved. It couldn't be checked offline: it will be tried when you're online."
                                    } else {
                                        keyMsg = e.message ?: "The key didn't work."
                                    }
                                }
                            checking = false
                        }
                    }
                    if (hasKey) Pill("Remove key") { confirmRemove = true }
                }
                keyMsg?.let { Text(it, style = uiStyle(13, color = c.text), modifier = Modifier.padding(top = 6.dp)) }
                if (confirmRemove) {
                    AlertDialog(
                        onDismissRequest = { confirmRemove = false },
                        title = { Text("Remove the AI key?") },
                        text = { Text("Hard words, explanations and summaries stop until you add a key again.") },
                        confirmButton = {
                            TextButton(onClick = {
                                Secrets.setApiKey(null)
                                hasKey = false
                                keyMsg = null
                                confirmRemove = false
                            }) { Text("Remove") }
                        },
                        dismissButton = { TextButton(onClick = { confirmRemove = false }) { Text("Cancel") } },
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Chapter summaries", style = uiStyle(15), modifier = Modifier.weight(1f))
                    Switch(
                        summaries,
                        {
                            summaries = it
                            repo.words.summariesOn = it
                        },
                        colors =
                            SwitchDefaults.colors(
                                checkedTrackColor = c.accent,
                                checkedThumbColor = c.onAccent,
                            ),
                    )
                }
                Text("Words you know are listed on the Words screen, where you can undo them.", style = uiStyle(13, color = c.muted))
            }
            item { Section("Sync") }
            item { SyncItem(repo) }
            item { Section("Backup") }
            item { BackupItem(repo) }
            item { Section("Updates") }
            item {
                Text("Version ${Updater.currentVersionName()}", style = uiStyle(14, color = c.muted))
                Spacer(Modifier.height(8.dp))
                if (Updater.supported) {
                    AccentButton("Check for updates") {
                        updateStatus = "Checking…"
                        scope.launch {
                            updateStatus =
                                Updater.check().fold(
                                    onSuccess = { u ->
                                        if (u == null) {
                                            "You have the latest version."
                                        } else {
                                            UpdateCenter.show(u, manual = true)
                                            null
                                        }
                                    },
                                    onFailure = { "Couldn't check: no connection to GitHub. Try again when you're online." },
                                )
                        }
                    }
                } else {
                    Text("Updates are offered only in the installed phone app.", style = uiStyle(14, color = c.muted))
                }
                updateStatus?.let { Text(it, style = uiStyle(14, color = c.text), modifier = Modifier.padding(top = 8.dp)) }
            }
        }
    }
}

@Composable
private fun Section(title: String) {
    Text(title, style = uiStyle(13, FontWeight.Bold, LocalColors.current.muted), modifier = Modifier.padding(top = 12.dp))
}

/** Save everything to a JSON file, or restore from one (after a warning). */
@Composable
private fun BackupItem(repo: Repository) {
    val c = LocalColors.current
    val scope = rememberCoroutineScope()
    var msg by remember { mutableStateOf<String?>(null) }
    var picked by remember { mutableStateOf<PickedFile?>(null) }
    val save = rememberFileSaver { ok -> msg = if (ok) "Backup saved." else null }
    val open = rememberTextFilePicker { f -> picked = f }
    Text(
        "Scripts, topics, highlights, words, practice and reading stats, in one file. Your AI key isn't included.",
        style = uiStyle(14, color = c.muted),
    )
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AccentButton("Save a backup") {
            scope.launch {
                val text = withContext(Dispatchers.Default) { repo.backup.export() }
                save("fasaha-backup-${app.fasaha.data.localDay()}.json", text)
            }
        }
        Pill("Restore") { open() }
    }
    msg?.let { Text(it, style = uiStyle(14), modifier = Modifier.padding(top = 8.dp)) }
    picked?.let { f ->
        AlertDialog(
            onDismissRequest = { picked = null },
            title = { Text("Restore “${f.name}”?") },
            text = { Text("Everything in the app now is replaced by this backup. Save a backup first if you want to keep it.") },
            confirmButton = {
                TextButton(onClick = {
                    picked = null
                    scope.launch {
                        msg =
                            runCatching {
                                withContext(Dispatchers.Default) { repo.backup.restore(f.text) }
                            }.fold(
                                { r -> "Restored ${r.scripts} scripts, ${r.highlights} highlights and ${r.words} words." },
                                { it.message ?: "The backup could not be restored." },
                            )
                        repo.words.requestScan()
                    }
                }) { Text("Restore") }
            },
            dismissButton = { TextButton(onClick = { picked = null }) { Text("Cancel") } },
        )
    }
}

/** Sign in with Google to keep the library, words and reading place the same on every phone. */
@Composable
private fun SyncItem(repo: Repository) {
    val c = LocalColors.current
    val scope = rememberCoroutineScope()
    val sync = repo.sync
    val status by sync.status.collectAsState()
    var email by remember { mutableStateOf(sync.email()) }
    var error by remember { mutableStateOf<String?>(null) }
    if (!sync.supported) {
        Text(
            "Sync isn't set up in this version of the app.",
            style = uiStyle(14, color = c.muted),
        )
        return
    }
    if (email == null) {
        Text(
            "Sign in with Google to keep your scripts, highlights, words and reading place the same on every phone.",
            style = uiStyle(14, color = c.muted),
        )
        Spacer(Modifier.height(8.dp))
        AccentButton("Sign in with Google") {
            error = null
            scope.launch {
                sync.signIn().onSuccess { email = it }.onFailure { error = it.message ?: "Sign-in didn't work." }
            }
        }
    } else {
        Text("Signed in as $email", style = uiStyle(15, FontWeight.Bold))
        Text(
            when (val s = status) {
                Sync.Status.Syncing -> "Syncing…"
                is Sync.Status.Done -> "Up to date"
                is Sync.Status.Failed -> "Last sync failed: ${s.message}"
                Sync.Status.Off -> "Syncs when you open and leave the app."
            },
            style = uiStyle(13, color = if (status is Sync.Status.Failed) c.card3 else c.muted),
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AccentButton("Sync now", enabled = status != Sync.Status.Syncing) { scope.launch { sync.sync() } }
            Pill("Sign out") {
                scope.launch {
                    sync.signOut()
                    email = null
                }
            }
        }
    }
    error?.let { Text(it, style = uiStyle(13, color = c.muted), modifier = Modifier.padding(top = 6.dp)) }
}
