package app.fasaha.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.fasaha.Nav
import app.fasaha.Screen
import app.fasaha.ui.theme.LocalColors
import app.fasaha.ui.theme.LocalFonts
import kotlinx.coroutines.flow.Flow

val CardShape = RoundedCornerShape(24.dp)
val SheetShape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)

@Composable
fun headingStyle(size: Int = 26) =
    TextStyle(
        fontFamily = LocalFonts.current.heading,
        fontWeight = LocalFonts.current.headingWeight,
        fontSize = size.sp,
        color = LocalColors.current.text,
        lineHeight = (size * 1.12f).sp,
        letterSpacing = (-0.02 * size).sp,
    )

@Composable
fun uiStyle(
    size: Int = 15,
    weight: FontWeight = FontWeight.Normal,
    color: Color = LocalColors.current.text,
) = TextStyle(fontFamily = LocalFonts.current.ui, fontSize = size.sp, fontWeight = weight, color = color)

/** A theme card: filled with [fill], or (OLED) outlined. */
@Composable
fun FCard(
    modifier: Modifier = Modifier,
    fill: Color = LocalColors.current.card2,
    outline: Color? = LocalColors.current.card2Outline,
    shape: Shape = CardShape,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    var m = modifier.clip(shape).background(fill)
    if (outline != null) m = m.border(1.dp, outline, shape)
    if (onClick != null) m = m.clickable(onClick = onClick)
    Box(m, content = content)
}

@Composable
fun Pill(
    text: String,
    selected: Boolean = false,
    modifier: Modifier = Modifier,
    dot: Color? = null,
    onClick: () -> Unit,
) {
    val c = LocalColors.current
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) c.accent else Color.Transparent,
        border = if (selected) null else BorderStroke(1.dp, c.lines),
        modifier = modifier.defaultMinSize(minHeight = 36.dp),
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (dot != null) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(dot))
                Spacer(Modifier.width(7.dp))
            }
            Text(text, style = uiStyle(13, FontWeight.Medium, if (selected) c.onAccent else c.text), maxLines = 1)
        }
    }
}

@Composable
fun AccentButton(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val c = LocalColors.current
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = if (enabled) c.accent else c.lines,
        modifier = modifier.defaultMinSize(minHeight = 48.dp),
    ) {
        Box(Modifier.padding(horizontal = 22.dp, vertical = 14.dp), contentAlignment = Alignment.Center) {
            Text(text, style = uiStyle(15, FontWeight.Bold, if (enabled) c.onAccent else c.muted))
        }
    }
}

@Composable
fun TopBar(
    title: String,
    onBack: () -> Unit,
    actions: @Composable () -> Unit = {},
) {
    Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = LocalColors.current.text) }
        Text(title, style = uiStyle(16, FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        actions()
    }
}

/** The pill-shaped bottom nav: Library, Highlights, Words. */
@Composable
fun BottomNav(
    nav: Nav,
    modifier: Modifier = Modifier,
) {
    val c = LocalColors.current
    val items =
        listOf(
            Triple(Screen.Library, "Library", Icons.Rounded.AutoStories),
            Triple(Screen.Highlights, "Highlights", Icons.Rounded.FormatQuote),
            Triple(Screen.Words, "Words", Icons.Rounded.Translate),
            Triple(Screen.Settings, "Settings", Icons.Rounded.Settings),
        )
    Row(
        modifier
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .clip(CircleShape)
            .background(c.card2)
            .let { if (c.card2Outline != null) it.border(1.dp, c.card2Outline, CircleShape) else it }
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        items.forEach { (screen, label, icon) ->
            val on = nav.current == screen
            val w by animateFloatAsState(if (on) 1.7f else 1f, tween(280, easing = FastOutSlowInEasing), label = "tab")
            NavItem(label, icon, on, Modifier.weight(w)) { nav.tab(screen) }
        }
    }
}

@Composable
private fun NavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val c = LocalColors.current
    val spec = tween<Color>(240)
    val bg by animateColorAsState(if (selected) c.accent else c.accent.copy(alpha = 0f), spec, label = "tabBg")
    val ink by animateColorAsState(if (selected) c.onAccent else c.muted, spec, label = "tabInk")
    Row(
        modifier
            .clip(CircleShape)
            .background(bg)
            .clickable(onClick = onClick)
            .height(48.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, label, tint = ink, modifier = Modifier.size(20.dp))
        AnimatedVisibility(
            selected,
            enter = fadeIn(tween(200, delayMillis = 80)) + expandHorizontally(tween(260)),
            exit = fadeOut(tween(100)) + shrinkHorizontally(tween(220)),
        ) {
            Row {
                Spacer(Modifier.width(6.dp))
                Text(label, style = uiStyle(13, FontWeight.Bold, ink), maxLines = 1)
            }
        }
    }
}

@Composable
fun ColorTile(
    color: Color,
    size: Dp = 44.dp,
    letter: String = "",
) {
    Box(Modifier.size(size).clip(RoundedCornerShape(14.dp)).background(color), contentAlignment = Alignment.Center) {
        val ink = if (color.luminance() > 0.4f) Color(0xFF0B0B0B) else Color.White
        Text(letter, style = uiStyle(18, FontWeight.Bold, ink.copy(alpha = 0.85f)))
    }
}

@Composable
fun ProgressLine(
    fraction: Float,
    track: Color,
    fill: Color,
    modifier: Modifier = Modifier,
) {
    Box(modifier.height(4.dp).clip(CircleShape).background(track)) {
        Box(
            Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(4.dp)
                .clip(CircleShape)
                .background(fill),
        )
    }
}

/** A small flat round button for header actions (no shadow). */
@Composable
fun RoundIconButton(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    filled: Boolean = true,
    onClick: () -> Unit,
) {
    val c = LocalColors.current
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (filled) c.accent else Color.Transparent,
        border = if (filled) null else BorderStroke(1.dp, c.lines),
        modifier = modifier.size(44.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, label, tint = if (filled) c.onAccent else c.text, modifier = Modifier.size(22.dp))
        }
    }
}

/** A screen title row: the big heading and optional actions on the right. */
@Composable
fun ScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    actions: @Composable () -> Unit = {},
) {
    Row(modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = headingStyle(30), modifier = Modifier.weight(1f))
        actions()
    }
}

/** A friendly empty state: an icon in a soft circle, a short title, one line of help, and an optional action. */
@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    text: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: () -> Unit = {},
) {
    val c = LocalColors.current
    Column(
        modifier.fillMaxWidth().padding(vertical = 40.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(72.dp).clip(CircleShape).background(c.accent.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = c.accent, modifier = Modifier.size(32.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text(title, style = headingStyle(20), textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(text, style = uiStyle(14, color = c.muted).copy(textAlign = TextAlign.Center))
        if (action != null) {
            Spacer(Modifier.height(18.dp))
            AccentButton(action, onClick = onAction)
        }
    }
}

/**
 * Collects the flow [make] builds, building it again only when [keys] change. A flow made inline
 * (`repo.scripts().collectAsState()`) is a new one on every redraw, which restarts its query each time.
 */
@Composable
fun <T> rememberFlowState(
    initial: T,
    vararg keys: Any?,
    make: () -> Flow<T>,
): State<T> {
    val flow = remember(*keys) { make() }
    return flow.collectAsState(initial)
}
