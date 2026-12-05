package app.fasaha.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.fasaha.Nav
import app.fasaha.Screen
import app.fasaha.data.Repository
import app.fasaha.data.TOPIC_COLORS
import app.fasaha.db.AllScripts
import app.fasaha.db.Topic
import app.fasaha.platform.Prefs
import app.fasaha.ui.AccentButton
import app.fasaha.ui.ColorTile
import app.fasaha.ui.FCard
import app.fasaha.ui.Pill
import app.fasaha.ui.RoundIconButton
import app.fasaha.ui.TopBar
import app.fasaha.ui.rememberFlowState
import app.fasaha.ui.theme.LocalColors
import app.fasaha.ui.uiStyle
import kotlinx.coroutines.launch

/**
 * Where stories are added and organised: what the home page shows and in what order, the topics,
 * and moving or deleting each story. The home page itself stays plain.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ManageScreen(
    repo: Repository,
    nav: Nav,
) {
    val c = LocalColors.current
    val scope = rememberCoroutineScope()
    val topics by rememberFlowState(emptyList()) { repo.topics() }
    val scripts by rememberFlowState(emptyList()) { repo.scripts() }
    var order by remember { mutableStateOf(Prefs.get(Prefs.HOME_ORDER) ?: "recent") }
    var homeTopic by remember { mutableStateOf(Prefs.get(Prefs.HOME_TOPIC)?.toLongOrNull()) }
    var addingTopic by remember { mutableStateOf(false) }
    var deletingTopic by remember { mutableStateOf<Topic?>(null) }
    var editingTopic by remember { mutableStateOf<Topic?>(null) }
    var deleting by remember { mutableStateOf<AllScripts?>(null) }

    fun setOrder(v: String) {
        order = v
        Prefs.set(Prefs.HOME_ORDER, v)
    }

    fun setHomeTopic(id: Long?) {
        homeTopic = id
        Prefs.set(Prefs.HOME_TOPIC, id?.toString() ?: "")
    }

    Column(Modifier.fillMaxSize()) {
        TopBar("Manage stories", onBack = { nav.back() }) {
            IconButton(onClick = { nav.go(Screen.Search) }) { Icon(Icons.Rounded.Search, "Search", tint = c.text) }
        }
        LazyColumn(
            Modifier.fillMaxSize().widthIn(max = 720.dp).align(Alignment.CenterHorizontally),
            contentPadding =
                PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AccentButton("Get stories", Modifier.weight(1f)) { nav.go(Screen.GetStories) }
                    AccentButton("Add your own", Modifier.weight(1f)) { nav.go(Screen.Add) }
                }
            }

            item { Label("Home page order") }
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill("Recently read", selected = order == "recent") { setOrder("recent") }
                    Pill("A to Z", selected = order == "az") { setOrder("az") }
                    Pill("By topic", selected = order == "topic") { setOrder("topic") }
                }
            }

            item { Label("Show on the home page") }
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill("Every topic", selected = homeTopic == null) { setHomeTopic(null) }
                    topics.forEach { t ->
                        Pill(t.name, selected = homeTopic == t.id, dot = Color(t.color)) { setHomeTopic(t.id) }
                    }
                }
            }

            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) { Label("Topics") }
                    RoundIconButton(Icons.Rounded.Add, "New topic", filled = false) { addingTopic = true }
                }
            }
            items(topics, key = { "t${it.id}" }) { t ->
                val inTopic = scripts.filter { it.topic_id == t.id }
                FCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ColorTile(Color(t.color), letter = t.name.take(1))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(t.name, style = uiStyle(16, FontWeight.Bold))
                                Text(
                                    if (inTopic.size == 1) "1 story" else "${inTopic.size} stories",
                                    style = uiStyle(13, color = c.muted),
                                )
                            }
                            TextButton(onClick = { editingTopic = t }) { Text("Edit", color = c.muted) }
                            TextButton(onClick = { deletingTopic = t }) { Text("Delete", color = c.muted) }
                        }
                        inTopic.forEach { s ->
                            StoryRow(s, topics, onOpen = { nav.go(Screen.Reader(s.id)) }, onMove = { to ->
                                scope.launch { repo.moveScript(s.id, to) }
                            }, onDelete = { deleting = s })
                        }
                    }
                }
            }
        }
    }

    if (addingTopic) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { addingTopic = false },
            title = { Text("New topic") },
            text = { OutlinedTextField(name, { name = it }, singleLine = true, placeholder = { Text("Space, Business…") }) },
            confirmButton = {
                TextButton(enabled = name.isNotBlank(), onClick = {
                    scope.launch { repo.addTopic(name) }
                    addingTopic = false
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { addingTopic = false }) { Text("Cancel") } },
        )
    }
    editingTopic?.let { t ->
        var name by remember(t.id) { mutableStateOf(t.name) }
        var color by remember(t.id) { mutableStateOf(t.color) }
        AlertDialog(
            onDismissRequest = { editingTopic = null },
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
                                    .clip(CircleShape)
                                    .border(
                                        if (on) 2.dp else 0.dp,
                                        if (on) c.text else Color.Transparent,
                                        CircleShape,
                                    ).padding(if (on) 5.dp else 0.dp)
                                    .clip(CircleShape)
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
                    editingTopic = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingTopic = null }) { Text("Cancel") } },
        )
    }
    deletingTopic?.let { t ->
        AlertDialog(
            onDismissRequest = { deletingTopic = null },
            title = { Text("Delete “${t.name}”?") },
            text = {
                Text(
                    "Every story in this topic, with its highlights, is deleted too. Move stories out first to keep them. This can't be undone.",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch { repo.deleteTopic(t.id) }
                    if (homeTopic == t.id) setHomeTopic(null)
                    deletingTopic = null
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deletingTopic = null }) { Text("Cancel") } },
        )
    }
    deleting?.let { s ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete “${s.title}”?") },
            text = { Text("Its chapters and highlights are deleted too. This can't be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch { repo.deleteScript(s.id) }
                    deleting = null
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun Label(text: String) {
    Text(text, style = uiStyle(13, FontWeight.Bold, LocalColors.current.muted), modifier = Modifier.padding(top = 10.dp))
}

/** One story inside its topic card, with a menu to move it to another topic or delete it. */
@Composable
private fun StoryRow(
    s: AllScripts,
    topics: List<Topic>,
    onOpen: () -> Unit,
    onMove: (Long) -> Unit,
    onDelete: () -> Unit,
) {
    val c = LocalColors.current
    var menu by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = onOpen, modifier = Modifier.weight(1f)) {
            Text(
                s.title,
                style = uiStyle(15, color = c.text),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Box {
            IconButton(onClick = { menu = true }) { Icon(Icons.Rounded.MoreVert, "More", tint = c.muted) }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                topics.filter { it.id != s.topic_id }.forEach { t ->
                    DropdownMenuItem(text = { Text("Move to ${t.name}") }, onClick = {
                        menu = false
                        onMove(t.id)
                    })
                }
                DropdownMenuItem(text = { Text("Delete") }, onClick = {
                    menu = false
                    onDelete()
                })
            }
        }
    }
}
