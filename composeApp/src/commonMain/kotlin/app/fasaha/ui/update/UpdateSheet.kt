package app.fasaha.ui.update

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.fasaha.data.localDay
import app.fasaha.platform.AppUpdate
import app.fasaha.platform.nowMillis
import app.fasaha.ui.AccentButton
import app.fasaha.ui.ProgressLine
import app.fasaha.ui.SheetShape
import app.fasaha.ui.headingStyle
import app.fasaha.ui.theme.LocalColors
import app.fasaha.ui.uiStyle
import kotlinx.datetime.LocalDate

/** The update offer as a bottom sheet: ready, downloading (with progress) or failed. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdateSheetHost() {
    val update by UpdateCenter.offer.collectAsState()
    val visible by UpdateCenter.visible.collectAsState()
    val phase by UpdateCenter.phase.collectAsState()
    val u = update ?: return
    if (!visible) return
    val c = LocalColors.current
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = { if (phase is UpdateCenter.Phase.Downloading) UpdateCenter.hide() else UpdateCenter.later() },
        sheetState = sheet,
        containerColor = c.sheet,
        contentColor = c.onSheet,
        shape = SheetShape,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 20.dp)
                .navigationBarsPadding(),
        ) {
            when (val p = phase) {
                UpdateCenter.Phase.Ready -> Ready(u) { UpdateCenter.start(::nowMillis) }
                is UpdateCenter.Phase.Downloading -> Downloading(u, p, now = nowMillis())
                is UpdateCenter.Phase.Failed -> Failed(p) { UpdateCenter.start(::nowMillis) }
            }
        }
    }
}

@Composable
private fun Header(
    title: String,
    subtitle: String,
    danger: Boolean = false,
) {
    val c = LocalColors.current
    val tint = if (danger) Color(0xFFE0574A) else c.accent
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(tint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(if (danger) Icons.Rounded.ErrorOutline else Icons.Rounded.Download, null, tint = tint, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, style = headingStyle(22).copy(color = c.onSheet))
            Text(subtitle, style = uiStyle(14, color = c.onSheet.copy(alpha = 0.7f)))
        }
    }
}

@Composable
private fun Chip(text: String) {
    val c = LocalColors.current
    Text(
        text,
        style = uiStyle(12, FontWeight.Medium, c.onSheet.copy(alpha = 0.8f)),
        modifier =
            Modifier
                .clip(CircleShape)
                .background(c.onSheet.copy(alpha = 0.08f))
                .padding(horizontal = 10.dp, vertical = 5.dp),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Ready(
    u: AppUpdate,
    onUpdate: () -> Unit,
) {
    val c = LocalColors.current
    var all by remember { mutableStateOf(false) }
    Header("Update available", if (u.fromVersion.isNotEmpty()) "${u.fromVersion} → ${u.versionName}" else u.versionName)
    Spacer(Modifier.height(14.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (u.sizeBytes > 0) Chip(megabytes(u.sizeBytes))
        releasedLabel(u.publishedOn)?.let { Chip(it) }
        Chip("Your stories stay safe")
    }
    if (u.changes.isNotEmpty()) {
        Spacer(Modifier.height(16.dp))
        Text("What's new", style = uiStyle(13, FontWeight.Bold, c.onSheet.copy(alpha = 0.7f)))
        Spacer(Modifier.height(6.dp))
        val shown = if (all) u.changes else u.changes.take(SHOWN)
        shown.forEach { line ->
            Row(Modifier.padding(vertical = 3.dp)) {
                Box(
                    Modifier
                        .padding(top = 8.dp)
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(c.accent),
                )
                Spacer(Modifier.width(10.dp))
                Text(line, style = uiStyle(14, color = c.onSheet))
            }
        }
        if (!all && u.changes.size > SHOWN) {
            Text(
                "+${u.changes.size - SHOWN} more · See all",
                style = uiStyle(13, FontWeight.Medium, c.accent),
                modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable { all = true }.padding(vertical = 6.dp),
            )
        }
    }
    Spacer(Modifier.height(18.dp))
    AccentButton(
        if (u.sizeBytes > 0) "Update now · ${megabytes(u.sizeBytes)}" else "Update now",
        Modifier.fillMaxWidth(),
        onClick = onUpdate,
    )
    Spacer(Modifier.height(4.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        TextLink("Later", c.onSheet.copy(alpha = 0.75f)) { UpdateCenter.later() }
        TextLink("Skip this version", c.onSheet.copy(alpha = 0.5f)) { UpdateCenter.skip() }
    }
}

@Composable
private fun Downloading(
    u: AppUpdate,
    p: UpdateCenter.Phase.Downloading,
    now: Long,
) {
    val c = LocalColors.current
    val dim = c.onSheet.copy(alpha = 0.6f)
    Text("Downloading ${u.versionName}", style = headingStyle(22).copy(color = c.onSheet))
    Text("You can keep reading", style = uiStyle(14, color = c.onSheet.copy(alpha = 0.7f)))
    Spacer(Modifier.height(16.dp))
    val fraction = if (p.total > 0) (p.done.toFloat() / p.total).coerceIn(0f, 1f) else 0f
    ProgressLine(fraction, c.onSheet.copy(alpha = 0.12f), c.accent, Modifier.fillMaxWidth())
    Spacer(Modifier.height(6.dp))
    Row(Modifier.fillMaxWidth()) {
        Text(
            if (p.total > 0) "${megabytes(p.done)} of ${megabytes(p.total)}" else megabytes(p.done),
            style = uiStyle(12, color = dim),
            modifier = Modifier.weight(1f),
        )
        val left = secondsLeft(p, now)
        Text("${(fraction * 100).toInt()}%" + (left?.let { " · about $it s left" } ?: ""), style = uiStyle(12, color = dim))
    }
    Spacer(Modifier.height(18.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AccentButton("Hide", Modifier.weight(1f)) { UpdateCenter.hide() }
        AccentButton("Cancel", Modifier.weight(1f)) { UpdateCenter.cancel() }
    }
    Spacer(Modifier.height(10.dp))
    Text(
        "Android will ask you to confirm the install",
        style = uiStyle(12, color = dim).copy(textAlign = TextAlign.Center),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun Failed(
    p: UpdateCenter.Phase.Failed,
    onRetry: () -> Unit,
) {
    val c = LocalColors.current
    Header(
        "Download stopped",
        if (p.done > 0 && p.total > 0) "Got ${megabytes(p.done)} of ${megabytes(p.total)}" else "Nothing downloaded yet",
        danger = true,
    )
    Spacer(Modifier.height(14.dp))
    Text(p.message, style = uiStyle(14, color = c.onSheet))
    if (p.done > 0) {
        Text("Fasaha will pick up where it stopped.", style = uiStyle(13, color = c.onSheet.copy(alpha = 0.7f)))
    }
    Spacer(Modifier.height(18.dp))
    AccentButton("Try again", Modifier.fillMaxWidth(), onClick = onRetry)
    Spacer(Modifier.height(4.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
        TextLink("Later", c.onSheet.copy(alpha = 0.75f)) { UpdateCenter.later() }
    }
}

@Composable
private fun TextLink(
    text: String,
    color: Color,
    onClick: () -> Unit,
) {
    Text(
        text,
        style = uiStyle(14, FontWeight.Medium, color),
        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick).padding(horizontal = 6.dp, vertical = 12.dp),
    )
}

private const val SHOWN = 3

/** Seconds left at the speed since this download (or resume) started; null until it is measurable. */
private fun secondsLeft(
    p: UpdateCenter.Phase.Downloading,
    now: Long,
): Long? {
    val got = p.done - p.startedFrom
    val ms = now - p.startedAt
    if (got <= 0 || ms < 800 || p.total <= 0) return null
    return ((p.total - p.done) * ms / got / 1000).coerceAtLeast(1)
}

/** "Released today" / "Released yesterday" / "Released 3 days ago" / "Released 2026-11-30". */
internal fun releasedLabel(
    isoDate: String,
    today: Long = localDay(),
): String? {
    val d = runCatching { LocalDate.parse(isoDate) }.getOrNull() ?: return null
    val days = today - d.toEpochDays()
    return when {
        days <= 0 -> "Released today"
        days == 1L -> "Released yesterday"
        days < 30 -> "Released $days days ago"
        else -> "Released $isoDate"
    }
}
