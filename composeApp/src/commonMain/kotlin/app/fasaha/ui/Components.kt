package app.fasaha.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.fasaha.Nav
import app.fasaha.Screen
import app.fasaha.ui.theme.LocalColors
import app.fasaha.ui.theme.LocalFonts

val CardShape = RoundedCornerShape(24.dp)
val SheetShape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)

@Composable
fun headingStyle(size: Int = 26) =
    TextStyle(
        fontFamily = LocalFonts.current.heading,
        fontWeight = FontWeight.Bold,
        fontSize = size.sp,
        color = LocalColors.current.text,
        lineHeight =
            (
                size *
                    1.15f
            ).sp,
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
    content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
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
        modifier = modifier.defaultMinSize(minHeight = 40.dp),
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            if (dot != null) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(dot))
                Spacer(Modifier.width(8.dp))
            }
            Text(text, style = uiStyle(14, FontWeight.Medium, if (selected) c.onAccent else c.text), maxLines = 1)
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
            NavItem(label, icon, nav.current == screen, Modifier.weight(if (nav.current == screen) 1.7f else 1f)) { nav.tab(screen) }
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
    Row(
        modifier
            .clip(CircleShape)
            .background(if (selected) c.accent else Color.Transparent)
            .clickable(onClick = onClick)
            .height(48.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = if (selected) c.onAccent else c.muted, modifier = Modifier.size(20.dp))
        if (selected) {
            Spacer(Modifier.width(6.dp))
            Text(label, style = uiStyle(13, FontWeight.Bold, c.onAccent))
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
        Text(letter, style = uiStyle(18, FontWeight.Bold, Color(0xFF06222B)))
    }
}

@Composable
fun ProgressLine(
    fraction: Float,
    track: Color,
    fill: Color,
    modifier: Modifier = Modifier,
) {
    Box(modifier.height(6.dp).clip(CircleShape).background(track)) {
        Box(
            Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(6.dp)
                .clip(CircleShape)
                .background(fill),
        )
    }
}
