package app.fasaha.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.fasaha.listen.Listener
import app.fasaha.listen.NarratorVoice
import app.fasaha.listen.SleepTimer
import app.fasaha.platform.nowMillis
import app.fasaha.ui.theme.LocalColors
import app.fasaha.ui.uiStyle

/** Reading speeds, with a word for each so the choice is easy. */
private val speeds =
    listOf(
        0.6f to "Very slow",
        0.75f to "Slow",
        0.9f to "A little slow",
        1f to "Normal",
        1.1f to "A little fast",
        1.25f to "Fast",
        1.5f to "Very fast",
        2f to "Fastest",
    )

private fun speedText(r: Float) = (if (r % 1f == 0f) r.toInt().toString() else r.toString()) + "×"

/** The in-app player while listening: previous, play/pause, next, speed, sleep timer, close. */
@Composable
internal fun MiniPlayer(
    listener: Listener,
    modifier: Modifier = Modifier,
) {
    val c = LocalColors.current
    val s by listener.state.collectAsState()
    var picking by remember { mutableStateOf<String?>(null) }
    val shape = RoundedCornerShape(28.dp)
    Column(
        modifier
            .padding(16.dp)
            .widthIn(max = 520.dp)
            .fillMaxWidth()
            .clip(shape)
            .background(c.card2)
            .let { if (c.card2Outline != null) it.border(1.dp, c.card2Outline, shape) else it }
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(
            s.chapterTitle +
                when (val t = s.sleep) {
                    SleepTimer.Off -> ""
                    SleepTimer.EndOfChapter -> "  ·  sleep at the end of the chapter"
                    is SleepTimer.Until -> "  ·  sleep in ${((t.atMillis - nowMillis()) / 60_000L + 1)} min"
                },
            style = uiStyle(12, FontWeight.Bold, c.muted),
            maxLines = 1,
            modifier = Modifier.padding(start = 8.dp, top = 4.dp),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(modifier = Modifier.size(42.dp), onClick = listener::previous) {
                Icon(Icons.Rounded.SkipPrevious, "Previous sentence", tint = c.text)
            }
            IconButton(modifier = Modifier.size(42.dp), onClick = listener::toggle) {
                Icon(if (s.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (s.playing) "Pause" else "Play", tint = c.accent)
            }
            IconButton(
                modifier = Modifier.size(42.dp),
                onClick = listener::next,
            ) { Icon(Icons.Rounded.SkipNext, "Next sentence", tint = c.text) }
            TextButton(
                onClick = { picking = "speed" },
                modifier = Modifier.weight(1f),
                contentPadding =
                    androidx.compose.foundation.layout
                        .PaddingValues(horizontal = 2.dp),
            ) { Text(speedText(s.rate), color = c.text, maxLines = 1, softWrap = false) }
            IconButton(modifier = Modifier.size(42.dp), onClick = {
                picking = "voice"
            }) { Icon(Icons.Rounded.RecordVoiceOver, "Narrator", tint = c.text) }
            IconButton(modifier = Modifier.size(42.dp), onClick = {
                listener.sleep(
                    when (val t = s.sleep) {
                        SleepTimer.Off -> 10
                        is SleepTimer.Until -> {
                            val left = ((t.atMillis - nowMillis()) / 60_000L).toInt()
                            if (left < 10) {
                                20
                            } else if (left < 20) {
                                30
                            } else {
                                -1
                            }
                        }
                        SleepTimer.EndOfChapter -> 0
                    },
                )
            }) {
                Icon(Icons.Rounded.Bedtime, "Sleep timer", tint = if (s.sleep == SleepTimer.Off) c.muted else c.accent)
            }
            IconButton(
                modifier = Modifier.size(42.dp),
                onClick = listener::close,
            ) { Icon(Icons.Rounded.Close, "Stop listening", tint = c.muted) }
        }
    }

    when (picking) {
        "speed" ->
            Picker("Reading speed", onDismiss = { picking = null }) {
                speeds.forEach { (r, name) ->
                    Choice("${speedText(r)}   $name", selected = s.rate == r) {
                        listener.setRate(r)
                        picking = null
                    }
                }
            }
        "voice" -> {
            var voices by remember { mutableStateOf<List<NarratorVoice>?>(null) }
            var chosen by remember { mutableStateOf(listener.voice()) }
            LaunchedEffect(Unit) { listener.voices { voices = it } }
            Picker("Narrator", onDismiss = { picking = null }) {
                Text("Tap a voice to hear it.", style = uiStyle(13, color = c.muted), modifier = Modifier.padding(bottom = 6.dp))
                Choice("System default", selected = chosen == null) {
                    chosen = null
                    listener.setVoice(null)
                }
                when (val v = voices) {
                    null -> Text("Loading voices…", style = uiStyle(14, color = c.muted))
                    else ->
                        v.forEach { voice ->
                            Choice(voice.label, selected = chosen == voice.name) {
                                chosen = voice.name
                                listener.setVoice(voice.name)
                            }
                        }
                }
            }
        }
    }
}

@Composable
private fun Picker(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) { content() } },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } },
    )
}

@Composable
private fun Choice(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Text(text, style = uiStyle(15, color = LocalColors.current.text))
    }
}
