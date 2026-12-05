package app.fasaha.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.fasaha.Nav
import app.fasaha.Screen
import app.fasaha.data.Catalog
import app.fasaha.data.CatalogEntry
import app.fasaha.data.CatalogState
import app.fasaha.data.Repository
import app.fasaha.data.TOPIC_COLORS
import app.fasaha.ui.AccentButton
import app.fasaha.ui.EmptyState
import app.fasaha.ui.FCard
import app.fasaha.ui.TopBar
import app.fasaha.ui.headingStyle
import app.fasaha.ui.theme.LocalColors
import app.fasaha.ui.uiStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.decodeToImageBitmap

/**
 * The story catalog: stories downloaded from GitHub ([Catalog]), by topic, each with Download,
 * Update (a newer version is out) or Installed (tap to read it).
 */
@Composable
fun GetStoriesScreen(
    repo: Repository,
    nav: Nav,
) {
    val c = LocalColors.current
    val scope = rememberCoroutineScope()
    val index by CatalogState.index.collectAsState()
    var error by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf<String?>(null) }
    // Bumped after an install so the buttons re-read the installed versions.
    var installs by remember { mutableIntStateOf(0) }
    val installed by produceState(emptyMap<String, Int>(), installs, repo.scripts().collectAsState(null).value) {
        value = repo.catalog.installed()
    }

    LaunchedEffect(Unit) {
        error = false
        if (!CatalogState.refresh()) error = CatalogState.index.value == null
    }

    val entries = index?.stories.orEmpty()
    val updates = CatalogState.updates(installed)

    fun get(list: List<CatalogEntry>) {
        if (busy != null || list.isEmpty()) return
        val had = list.count { installed.containsKey(it.id) }
        scope.launch {
            var done = 0
            var failed: String? = null
            for ((i, e) in list.withIndex()) {
                busy = e.id
                status = if (list.size > 1) "Updating ${i + 1} of ${list.size}…" else "Downloading ${e.name}…"
                runCatching { withContext(Dispatchers.Default) { repo.catalog.download(e) } }
                    .onSuccess { done++ }
                    .onFailure { failed = it.message }
                installs++
            }
            busy = null
            status =
                when {
                    failed != null -> "Download failed: $failed. Check your connection and try again."
                    list.size == 1 && had == 1 -> "${list[0].name} is updated."
                    list.size == 1 -> "${list[0].name} is on your shelf."
                    else -> "$done stories updated."
                }
        }
    }

    Column(Modifier.fillMaxSize()) {
        TopBar("Get stories", onBack = { nav.back() })
        when {
            index == null && error ->
                EmptyState(
                    Icons.Rounded.CloudOff,
                    "Can't reach the story list",
                    "Check your internet connection and try again.",
                    action = "Try again",
                ) {
                    scope.launch {
                        error = false
                        error = !CatalogState.refresh()
                    }
                }
            index == null -> Text("Loading…", style = uiStyle(14, color = c.muted), modifier = Modifier.padding(20.dp))
            else ->
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 104.dp),
                    modifier = Modifier.fillMaxSize().widthIn(max = 720.dp).align(Alignment.CenterHorizontally),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 40.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    val full: androidx.compose.foundation.lazy.grid.LazyGridItemSpanScope.() -> GridItemSpan = { GridItemSpan(maxLineSpan) }
                    item(span = full) {
                        Text(
                            "New stories and new versions arrive here without an app update. Your highlights stay when a story is updated.",
                            style = uiStyle(14, color = c.muted),
                        )
                    }
                    if (updates.isNotEmpty()) {
                        item(span = full) {
                            FCard(Modifier.fillMaxWidth(), fill = c.card1, outline = c.card1Outline) {
                                Column(Modifier.padding(18.dp)) {
                                    val n = updates.size
                                    Text(
                                        if (n == 1) "1 story has a new version" else "$n stories have new versions",
                                        style = headingStyle(19).copy(color = c.onCard1),
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    AccentButton("Update all", enabled = busy == null) { get(updates) }
                                }
                            }
                        }
                    }
                    status?.let { s -> item(span = full) { Text(s, style = uiStyle(14, FontWeight.Medium, c.text)) } }
                    entries.groupBy { it.topic }.forEach { (topic, list) ->
                        item(span = full, key = "topic-$topic") {
                            Text(
                                topic.uppercase(),
                                style = uiStyle(12, FontWeight.Bold, c.muted).copy(letterSpacing = 1.sp),
                                modifier = Modifier.padding(top = 10.dp),
                            )
                        }
                        items(list, key = { it.id }) { e ->
                            val have = installed[e.id]
                            val action =
                                when {
                                    busy == e.id -> Action.Working
                                    have == null -> Action.Download
                                    have < e.version -> Action.Update
                                    else -> Action.Installed
                                }
                            StoryTile(e, action, enabled = busy == null) {
                                if (action == Action.Installed) {
                                    scope.launch { repo.catalog.scriptId(e.id)?.let { nav.go(Screen.Reader(it)) } }
                                } else {
                                    get(listOf(e))
                                }
                            }
                        }
                    }
                }
        }
    }
}

private enum class Action(
    val label: String,
) {
    Download("Download"),
    Update("Update"),
    Installed("Read"),
    Working("…"),
}

/** One story: its cover, title, length, and Download / Update / Read. */
@OptIn(ExperimentalResourceApi::class)
@Composable
private fun StoryTile(
    e: CatalogEntry,
    action: Action,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val c = LocalColors.current
    val cover by produceState<ImageBitmap?>(null, e.id, e.image) {
        value = withContext(Dispatchers.Default) { CatalogState.cover(e)?.let { runCatching { it.decodeToImageBitmap() }.getOrNull() } }
    }
    Column(Modifier.clickable(enabled = enabled && action != Action.Working, onClick = onClick)) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(0.72f)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(TOPIC_COLORS[(e.topic.hashCode() and 0xffff) % TOPIC_COLORS.size])),
        ) {
            val img = cover
            if (img != null) {
                Image(img, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Text(
                    e.name,
                    style = headingStyle(14).copy(color = Color(0xFF14161A)),
                    maxLines = 5,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.align(Alignment.BottomStart).padding(10.dp),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(e.name, style = uiStyle(13, FontWeight.Bold), maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text("${e.chapters} chapters · ${e.minutes} min", style = uiStyle(12, color = c.muted))
        Spacer(Modifier.height(6.dp))
        val filled = action == Action.Download || action == Action.Update
        Text(
            action.label,
            style = uiStyle(13, FontWeight.Bold, if (filled) c.onAccent else c.text).copy(textAlign = TextAlign.Center),
            maxLines = 1,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .then(if (filled) Modifier.background(c.accent) else Modifier.border(1.dp, c.lines, CircleShape))
                    .padding(vertical = 6.dp),
        )
    }
}
