package app.fasaha.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.fasaha.listen.Listener
import app.fasaha.listen.SleepTimer
import app.fasaha.platform.nowMillis
import app.fasaha.ui.theme.LocalColors
import app.fasaha.ui.uiStyle

private val speeds = listOf(0.8f, 1f, 1.2f, 1.5f)

/** The in-app player while listening: previous, play/pause, next, speed, sleep timer, close. */
@Composable
internal fun MiniPlayer(
    listener: Listener,
    modifier: Modifier = Modifier,
) {
    val c = LocalColors.current
    val s by listener.state.collectAsState()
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
            IconButton(onClick = listener::previous) { Icon(Icons.Rounded.SkipPrevious, "Previous sentence", tint = c.text) }
            IconButton(onClick = listener::toggle) {
                Icon(if (s.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (s.playing) "Pause" else "Play", tint = c.accent)
            }
            IconButton(onClick = listener::next) { Icon(Icons.Rounded.SkipNext, "Next sentence", tint = c.text) }
            TextButton(onClick = {
                val i = speeds.indexOf(s.rate)
                listener.setRate(speeds[(i + 1) % speeds.size])
            }) { Text("${s.rate}×", color = c.text) }
            TextButton(onClick = {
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
            }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.Bedtime, "Sleep timer", tint = if (s.sleep == SleepTimer.Off) c.muted else c.accent)
            }
            IconButton(onClick = listener::close) { Icon(Icons.Rounded.Close, "Stop listening", tint = c.muted) }
        }
    }
}
