package app.fasaha.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.fasaha.ai.PracticeFeedback
import app.fasaha.data.Repository
import app.fasaha.db.RecentSaved
import app.fasaha.ui.AccentButton
import app.fasaha.ui.SheetShape
import app.fasaha.ui.headingStyle
import app.fasaha.ui.theme.LocalColors
import app.fasaha.ui.uiStyle
import kotlinx.coroutines.launch

/** Write with your words: a sentence with each of 3 recently saved words, gently corrected by the AI. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PracticeSheet(
    repo: Repository,
    onClose: () -> Unit,
) {
    val c = LocalColors.current
    var words by remember { mutableStateOf<List<RecentSaved>>(emptyList()) }
    LaunchedEffect(Unit) { words = repo.learn.practiceWords() }
    ModalBottomSheet(
        onDismissRequest = onClose,
        containerColor = c.screen,
        shape = SheetShape,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 28.dp).verticalScroll(rememberScrollState())) {
            Text("Write with your words", style = headingStyle(22))
            Text(
                "Write one sentence with each word. You'll get a short note and a better version.",
                style = uiStyle(14, color = c.muted),
            )
            words.forEach { w ->
                Spacer(Modifier.height(20.dp))
                PracticeItem(repo, w)
            }
            Spacer(Modifier.height(20.dp))
            AccentButton("Done", Modifier.fillMaxWidth(), onClick = onClose)
        }
    }
}

@Composable
private fun PracticeItem(
    repo: Repository,
    w: RecentSaved,
) {
    val c = LocalColors.current
    val scope = rememberCoroutineScope()
    var text by remember(w.lemma) { mutableStateOf("") }
    var busy by remember(w.lemma) { mutableStateOf(false) }
    var result by remember(w.lemma) { mutableStateOf<PracticeFeedback?>(null) }
    var error by remember(w.lemma) { mutableStateOf<String?>(null) }
    Column {
        Text(if (w.kind == "phrase") w.surface else w.lemma, style = headingStyle(20))
        w.meaning?.let { Text(it, style = uiStyle(13, color = c.muted)) }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            text,
            { text = it },
            placeholder = { Text("Your sentence") },
            modifier = Modifier.fillMaxWidth(),
            enabled = !busy,
        )
        Spacer(Modifier.height(8.dp))
        val r = result
        if (r == null) {
            AccentButton(if (busy) "Checking…" else "Check", enabled = text.isNotBlank() && !busy) {
                busy = true
                error = null
                scope.launch {
                    runCatching { repo.learn.checkPractice(w.lemma, w.meaning.orEmpty(), text) }
                        .onSuccess { result = it }
                        .onFailure { error = it.message ?: "Couldn't check it. Try again." }
                    busy = false
                }
            }
        } else {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background((if (r.correct) c.success else c.card3).copy(alpha = 0.14f))
                    .padding(14.dp),
            ) {
                Text(if (r.correct) "Well used" else "Almost", style = uiStyle(13, FontWeight.Bold, if (r.correct) c.success else c.card3))
                Text(r.feedback, style = uiStyle(14))
                if (r.better.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text("“${r.better}”", style = uiStyle(14, color = c.muted))
                }
            }
        }
        error?.let { Text(it, style = uiStyle(13, color = c.muted), modifier = Modifier.padding(top = 4.dp)) }
    }
}
