package app.fasaha.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.fasaha.Nav
import app.fasaha.Screen
import app.fasaha.data.Repository
import app.fasaha.data.Sync
import app.fasaha.data.TOPIC_COLORS
import app.fasaha.db.Topic
import app.fasaha.platform.Updater
import app.fasaha.ui.AccentButton
import app.fasaha.ui.ColorTile
import app.fasaha.ui.FCard
import app.fasaha.ui.Pill
import app.fasaha.ui.ScreenHeader
import app.fasaha.ui.theme.LocalColors
import app.fasaha.ui.theme.ThemeState
import app.fasaha.ui.uiStyle
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    repo: Repository,
    nav: Nav,
    theme: ThemeState,
) {
    val c = LocalColors.current
    val scope = rememberCoroutineScope()
    val topics by repo.topics().collectAsState(emptyList())
    var editing by remember { mutableStateOf<Topic?>(null) }
    var deleting by remember { mutableStateOf<Topic?>(null) }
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
            item { ReadingCard(repo) { nav.go(Screen.Stats) } }
            item { Section("Scripts") }
            item { AccentButton("Add a script", Modifier.fillMaxWidth()) { nav.go(Screen.Add) } }
            item { Section("Topics") }
            items(topics, key = { it.id }) { t ->
                FCard(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(start = 14.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        ColorTile(Color(t.color), 28.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(t.name, style = uiStyle(15), modifier = Modifier.weight(1f))
                        IconButton(onClick = { editing = t }) { Icon(Icons.Rounded.Edit, "Rename ${t.name}", tint = c.muted) }
                        IconButton(onClick = { deleting = t }) { Icon(Icons.Rounded.Delete, "Delete ${t.name}", tint = c.muted) }
                    }
                }
            }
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
                        androidx.compose.ui.text.input
                            .PasswordVisualTransformation(),
                    colors = fieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AccentButton("Save key", enabled = key.isNotBlank()) {
                        app.fasaha.platform.Secrets
                            .setApiKey(key)
                        key = ""
                        hasKey = true
                        repo.words.requestScan()
                    }
                    if (hasKey) {
                        Pill("Remove key") {
                            app.fasaha.platform.Secrets
                                .setApiKey(null)
                            hasKey = false
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Chapter summaries", style = uiStyle(15), modifier = Modifier.weight(1f))
                    androidx.compose.material3.Switch(
                        summaries,
                        {
                            summaries = it
                            repo.words.summariesOn = it
                        },
                        colors =
                            androidx.compose.material3.SwitchDefaults.colors(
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
                            val u = Updater.check()
                            nav.update = u
                            updateStatus = if (u == null) "You have the latest version." else "${u.versionName} is ready."
                        }
                    }
                    nav.update?.let { u ->
                        Spacer(Modifier.height(8.dp))
                        AccentButton("Install ${u.versionName}") {
                            scope.launch { Updater.install(u).onFailure { updateStatus = it.message } }
                        }
                    }
                } else {
                    Text("Updates are offered only in the installed phone app.", style = uiStyle(14, color = c.muted))
                }
                updateStatus?.let { Text(it, style = uiStyle(14, color = c.text), modifier = Modifier.padding(top = 8.dp)) }
            }
        }
    }

    editing?.let { t ->
        var name by remember(t.id) { mutableStateOf(t.name) }
        var color by remember(t.id) { mutableStateOf(t.color) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text("Edit topic") },
            text = {
                Column {
                    OutlinedTextField(name, { name = it }, singleLine = true, colors = fieldColors())
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TOPIC_COLORS.forEach { col ->
                            val on = col == color
                            Box(
                                Modifier
                                    .size(32.dp)
                                    .clip(androidx.compose.foundation.shape.CircleShape)
                                    .border(
                                        if (on) 2.dp else 0.dp,
                                        if (on) c.text else Color.Transparent,
                                        androidx.compose.foundation.shape.CircleShape,
                                    ).padding(if (on) 5.dp else 0.dp)
                                    .clip(androidx.compose.foundation.shape.CircleShape)
                                    .background(Color(col))
                                    .clickable { color = col },
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(enabled = name.isNotBlank(), onClick = {
                    scope.launch { repo.updateTopic(t.id, name, color) }
                    editing = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel") } },
        )
    }
    deleting?.let { t ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete “${t.name}”?") },
            text = { Text("Every script in this topic, with its highlights, is deleted too. This can't be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch { repo.deleteTopic(t.id) }
                    deleting = null
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun Section(title: String) {
    Text(title, style = uiStyle(13, FontWeight.Bold, LocalColors.current.muted), modifier = Modifier.padding(top = 12.dp))
}

/** Your streak and minutes this week; tap for the full stats. */
@Composable
private fun ReadingCard(
    repo: Repository,
    onOpen: () -> Unit,
) {
    val c = LocalColors.current
    val changes by repo.learn.changes.collectAsState()
    var stats by remember { mutableStateOf<app.fasaha.data.ReadingStats?>(null) }
    LaunchedEffect(changes) { stats = repo.learn.stats() }
    val s = stats ?: return
    FCard(Modifier.fillMaxWidth(), onClick = onOpen) {
        Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Reading stats", style = uiStyle(13, FontWeight.Bold, c.muted))
                Text(
                    "${s.streak}-day streak · ${s.minutesThisWeek} min this week",
                    style = uiStyle(15, FontWeight.Bold),
                )
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = c.muted)
        }
    }
}

/** Save everything to a JSON file, or restore from one (after a warning). */
@Composable
private fun BackupItem(repo: Repository) {
    val c = LocalColors.current
    val scope = rememberCoroutineScope()
    var msg by remember { mutableStateOf<String?>(null) }
    var picked by remember { mutableStateOf<app.fasaha.platform.PickedFile?>(null) }
    val save = app.fasaha.platform.rememberFileSaver { ok -> msg = if (ok) "Backup saved." else null }
    val open = app.fasaha.platform.rememberTextFilePicker { f -> picked = f }
    Text(
        "Scripts, topics, highlights, words, practice and reading stats, in one file. Your AI key isn't included.",
        style = uiStyle(14, color = c.muted),
    )
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AccentButton("Save a backup") {
            scope.launch {
                val text = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { repo.backup.export() }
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
                                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { repo.backup.restore(f.text) }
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
