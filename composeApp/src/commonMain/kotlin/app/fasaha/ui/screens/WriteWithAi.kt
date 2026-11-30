package app.fasaha.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.fasaha.ai.ScriptLength
import app.fasaha.ai.Styles
import app.fasaha.ai.WriteStyle
import app.fasaha.data.Repository
import app.fasaha.ui.AccentButton
import app.fasaha.ui.FCard
import app.fasaha.ui.Pill
import app.fasaha.ui.theme.LocalColors
import app.fasaha.ui.uiStyle

/** The Write with AI panel: topic, style, length, then Write (streamed into the text box below). */
@Composable
internal fun WriteWithAi(
    repo: Repository,
    writing: Boolean,
    onStart: (topic: String, style: WriteStyle) -> Unit,
    onStop: () -> Unit,
) {
    val c = LocalColors.current
    var topic by remember { mutableStateOf("") }
    var styles by remember { mutableStateOf(Styles.all()) }
    var style by remember { mutableStateOf(styles.first()) }
    var length by remember { mutableStateOf(style.length) }
    var editing by remember { mutableStateOf<WriteStyle?>(null) }

    FCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                topic,
                { topic = it },
                label = { Text("What should it be about?") },
                placeholder = { Text("The history of the internet") },
                colors = fieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )
            Text("Style", style = uiStyle(13, FontWeight.Bold, c.muted))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                styles.forEach { s ->
                    Pill(s.name, style.name == s.name) {
                        style = s
                        length = s.length
                    }
                }
                Pill("+ Your own") { editing = WriteStyle("", "", length = length) }
            }
            Text(style.tone, style = uiStyle(13, color = c.muted))
            if (!style.builtIn) {
                Row {
                    TextButton(onClick = { editing = style }) { Text("Edit style", color = c.accent) }
                    TextButton(onClick = {
                        Styles.delete(style.name)
                        styles = Styles.all()
                        style = styles.first()
                    }) { Text("Delete style", color = c.muted) }
                }
            }
            Text("Length", style = uiStyle(13, FontWeight.Bold, c.muted))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ScriptLength.entries.forEach { l -> Pill("${l.label} · ${"%,d".format(l.words)}", length == l) { length = l } }
            }
            if (!repo.words.hasKey()) {
                Text("Add your AI key in Settings to write with AI.", style = uiStyle(13, color = c.muted))
            }
            if (writing) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator(Modifier.size(20.dp), color = c.accent, strokeWidth = 2.dp)
                    Text("Writing…", style = uiStyle(14, color = c.text), modifier = Modifier.weight(1f))
                    TextButton(onClick = onStop) { Text("Stop", color = c.accent) }
                }
            } else {
                AccentButton(
                    "Write",
                    enabled = topic.isNotBlank() && repo.words.hasKey(),
                    modifier = Modifier.fillMaxWidth(),
                ) { onStart(topic, style.copy(length = length)) }
            }
        }
    }

    editing?.let { e ->
        StyleDialog(e, onDismiss = { editing = null }) { saved ->
            Styles.save(saved)
            styles = Styles.all()
            style = styles.first { it.name == saved.name }
            length = saved.length
            editing = null
        }
    }
}

@Composable
private fun StyleDialog(
    start: WriteStyle,
    onDismiss: () -> Unit,
    onSave: (WriteStyle) -> Unit,
) {
    val c = LocalColors.current
    var name by remember { mutableStateOf(start.name) }
    var tone by remember { mutableStateOf(start.tone) }
    var level by remember { mutableStateOf(start.level) }
    var length by remember { mutableStateOf(start.length) }
    var chapters by remember { mutableStateOf(start.chapters) }
    val taken = start.name != name.trim() && Styles.all().any { it.name.equals(name.trim(), ignoreCase = true) && it.builtIn }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.screen,
        title = { Text(if (start.name.isEmpty()) "Your own style" else "Edit style", color = c.text) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true, colors = fieldColors())
                OutlinedTextField(
                    tone,
                    { tone = it },
                    label = { Text("Tone") },
                    placeholder = { Text("A witty historian telling stories at dinner") },
                    colors = fieldColors(),
                )
                Text("Level", style = uiStyle(13, FontWeight.Bold, c.muted))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("B1", "B2", "B2-C1", "C1", "C2").forEach { l -> Pill(l, level == l) { level = l } }
                }
                Text("Length and chapters", style = uiStyle(13, FontWeight.Bold, c.muted))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ScriptLength.entries.forEach { l -> Pill(l.label, length == l) { length = l } }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    (3..8).forEach { n -> Pill("$n", chapters == n) { chapters = n } }
                }
                if (taken) Text("A built-in style already has this name.", style = uiStyle(12, color = c.muted))
            }
        },
        confirmButton = {
            val ok = name.isNotBlank() && tone.isNotBlank() && !taken
            TextButton(
                enabled = ok,
                onClick = { onSave(WriteStyle(name.trim(), tone.trim(), level, length, chapters)) },
            ) { Text("Save", color = if (ok) c.accent else c.muted.copy(alpha = 0.5f)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = c.muted) } },
    )
}
