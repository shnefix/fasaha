package app.fasaha.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.fasaha.ai.QuickCheck
import app.fasaha.data.Repository
import app.fasaha.db.Chapter
import app.fasaha.ui.AccentButton
import app.fasaha.ui.SheetShape
import app.fasaha.ui.headingStyle
import app.fasaha.ui.theme.LocalColors
import app.fasaha.ui.uiStyle
import kotlinx.coroutines.delay

/** The optional check after a chapter: 3 questions on its ideas, then a match game for its words. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun QuickCheckSheet(
    repo: Repository,
    chapter: Chapter,
    onClose: () -> Unit,
) {
    val c = LocalColors.current
    var check by remember { mutableStateOf<QuickCheck?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var tries by remember { mutableIntStateOf(0) }
    LaunchedEffect(tries) {
        error = null
        runCatching { repo.learn.quickCheck(chapter.id, chapter.title, chapter.body) }
            .onSuccess { check = it }
            .onFailure { error = it.message ?: "The check could not be made." }
    }
    // Steps: 0..questions-1, then the match game, then the result.
    var step by remember { mutableIntStateOf(0) }
    var right by remember { mutableIntStateOf(0) }

    ModalBottomSheet(onDismissRequest = onClose, containerColor = c.screen, shape = SheetShape) {
        Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 28.dp)) {
            Row {
                Text("Quick check", style = headingStyle(20), modifier = Modifier.weight(1f))
                TextButton(onClick = onClose) { Text("Skip", color = c.muted) }
            }
            val q = check
            when {
                error != null -> {
                    Text(error!!, style = uiStyle(14, color = c.muted), modifier = Modifier.padding(vertical = 12.dp))
                    AccentButton("Try again") { tries++ }
                }
                q == null ->
                    Text(
                        "Making 3 questions about this chapter…",
                        style = uiStyle(14, color = c.muted),
                        modifier = Modifier.padding(vertical = 16.dp),
                    )
                else -> {
                    val total = q.questions.size
                    AnimatedContent(step, transitionSpec = { fadeIn(tween(200)).togetherWith(fadeOut(tween(120))) }, label = "check") { s ->
                        when {
                            s < total ->
                                Question(q, s) { ok ->
                                    if (ok) right++
                                    step++
                                }
                            s == total && q.pairs.size >= 2 -> Match(q) { step++ }
                            else ->
                                Column(Modifier.padding(vertical = 12.dp)) {
                                    Text(
                                        if (total == 0) "All matched." else "$right of $total right.",
                                        style = headingStyle(26).copy(color = c.card3),
                                    )
                                    Text(
                                        if (right ==
                                            total
                                        ) {
                                            "You followed this chapter well."
                                        } else {
                                            "Worth a quick look back at this chapter."
                                        },
                                        style = uiStyle(14, color = c.muted),
                                    )
                                    Spacer(Modifier.height(16.dp))
                                    AccentButton("Done", Modifier.fillMaxWidth(), onClick = onClose)
                                }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Question(
    q: QuickCheck,
    i: Int,
    onNext: (correct: Boolean) -> Unit,
) {
    val c = LocalColors.current
    val item = q.questions[i]
    var picked by remember(i) { mutableStateOf<Int?>(null) }
    Column {
        Text("Question ${i + 1} of ${q.questions.size}", style = uiStyle(12, FontWeight.Bold, c.muted))
        Spacer(Modifier.height(6.dp))
        Text(item.question, style = uiStyle(17, FontWeight.Bold))
        Spacer(Modifier.height(14.dp))
        item.options.forEachIndexed { k, opt ->
            val state =
                when {
                    picked == null -> 0
                    k == item.answer -> 1
                    k == picked -> 2
                    else -> 3
                }
            Option(opt, state) { if (picked == null) picked = k }
            Spacer(Modifier.height(8.dp))
        }
        if (picked != null) {
            Spacer(Modifier.height(6.dp))
            AccentButton("Next", Modifier.fillMaxWidth()) { onNext(picked == item.answer) }
        }
    }
}

/** One answer row. [state]: 0 open, 1 right answer, 2 your wrong pick, 3 other. */
@Composable
private fun Option(
    text: String,
    state: Int,
    onClick: () -> Unit,
) {
    val c = LocalColors.current
    val shape = RoundedCornerShape(16.dp)
    val fill =
        when (state) {
            1 -> c.success.copy(alpha = 0.22f)
            2 -> c.lines.copy(alpha = 0.5f)
            else -> Color.Transparent
        }
    Box(
        Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(shape)
            .background(fill)
            .border(1.dp, if (state == 1) c.success else c.lines, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(
            text,
            style = uiStyle(15, if (state == 1) FontWeight.Bold else FontWeight.Normal, if (state == 3 || state == 2) c.muted else c.text),
        )
    }
}

/** Tap a word, then its meaning. Matched pairs turn green; a wrong pair shakes off. */
@Composable
private fun Match(
    q: QuickCheck,
    onDone: () -> Unit,
) {
    val c = LocalColors.current
    val pairs = q.pairs
    val meanings = remember(q) { pairs.indices.shuffled() }
    val matched = remember(q) { mutableStateListOf<Int>() }
    var word by remember { mutableStateOf<Int?>(null) }
    var wrong by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(wrong) {
        if (wrong != null) {
            delay(500)
            wrong = null
            word = null
        }
    }
    LaunchedEffect(matched.size) {
        if (matched.size == pairs.size) {
            delay(500)
            onDone()
        }
    }
    Column {
        Text("Match the words", style = uiStyle(12, FontWeight.Bold, c.muted))
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                pairs.forEachIndexed { i, p ->
                    Chip(p.word, done = i in matched, on = word == i, bad = false) { if (i !in matched) word = i }
                }
            }
            Column(Modifier.weight(1.4f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                meanings.forEach { i ->
                    Chip(pairs[i].meaning, done = i in matched, on = false, bad = wrong == i) {
                        val w = word ?: return@Chip
                        if (i in matched) return@Chip
                        if (w == i) {
                            matched += i
                            word = null
                        } else {
                            wrong = i
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Chip(
    text: String,
    done: Boolean,
    on: Boolean,
    bad: Boolean,
    onClick: () -> Unit,
) {
    val c = LocalColors.current
    val shape = RoundedCornerShape(14.dp)
    val border =
        when {
            done -> c.success
            on -> c.accent
            bad -> c.card3
            else -> c.lines
        }
    Box(
        Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(shape)
            .background(
                if (done) {
                    c.success.copy(alpha = 0.18f)
                } else if (on) {
                    c.accent.copy(alpha = 0.15f)
                } else {
                    Color.Transparent
                },
            ).border(if (on || bad) 2.dp else 1.dp, border, shape)
            .clickable(enabled = !done, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(text, style = uiStyle(14, if (on) FontWeight.Bold else FontWeight.Normal, if (done) c.muted else c.text))
    }
}
