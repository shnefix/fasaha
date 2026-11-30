package app.fasaha

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import app.fasaha.db.AllScripts
import app.fasaha.ui.theme.FasahaColors
import app.fasaha.ui.theme.ThemeState
import app.fasaha.ui.theme.colorsFor
import app.fasaha.ui.theme.drawIllustration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

private val SMALL = DpSize(110.dp, 110.dp)
private val MEDIUM = DpSize(250.dp, 110.dp)

/** The theme's illustration painted into a bitmap (widgets can't run Compose drawing code). */
internal fun illustration(
    colors: FasahaColors,
    w: Int,
    h: Int,
): Bitmap {
    val img = ImageBitmap(w, h)
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(img), Size(w.toFloat(), h.toFloat())) { drawIllustration(colors.id) }
    return img.asAndroidBitmap()
}

private fun openIntent(
    ctx: Context,
    scriptId: Long? = null,
    add: Boolean = false,
    stats: Boolean = false,
) = Intent(ctx, MainActivity::class.java)
    .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    .apply {
        scriptId?.let { putExtra(MainActivity.EXTRA_SCRIPT, it) }
        if (add) putExtra(MainActivity.EXTRA_ADD, true)
        if (stats) putExtra(MainActivity.EXTRA_STATS, true)
        // A distinct data URI keeps the pending intents of different tiles apart.
        data =
            android.net.Uri.parse(
                "fasaha://open/${scriptId ?: if (add) {
                    "add"
                } else if (stats) {
                    "stats"
                } else {
                    "home"
                }}",
            )
    }

private fun cp(c: androidx.compose.ui.graphics.Color) = ColorProvider(c)

private suspend fun scripts(ctx: Context): List<AllScripts> = withContext(Dispatchers.IO) { RepoHolder.get(ctx).scripts().first() }

/** Continue reading: the current script on the theme's picture, its chapter and progress. */
class ContinueWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Responsive(setOf(SMALL, MEDIUM))

    override suspend fun provideGlance(
        context: Context,
        id: GlanceId,
    ) {
        val all = scripts(context)
        val s = all.firstOrNull { it.opened_at != null } ?: all.firstOrNull()
        val colors = colorsFor(ThemeState.fromPrefs().id)
        val art = illustration(colors, 500, 240)
        provideContent { ContinueContent(context, s, colors, art) }
    }
}

@Composable
private fun ContinueContent(
    ctx: Context,
    s: AllScripts?,
    c: FasahaColors,
    art: Bitmap,
) {
    val wide = LocalSize.current.width >= MEDIUM.width
    val onCard = if (c.card1Outline != null) c.text else c.onCard1
    Box(
        GlanceModifier
            .fillMaxSize()
            .cornerRadius(26.dp)
            .background(c.card1)
            .clickable(actionStartActivity(openIntent(ctx, s?.id))),
    ) {
        Image(ImageProvider(art), null, GlanceModifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Column(GlanceModifier.fillMaxSize().padding(14.dp), verticalAlignment = Alignment.Bottom) {
            if (s == null) {
                Text("Add a script to start", style = TextStyle(color = cp(onCard), fontSize = 14.sp, fontWeight = FontWeight.Bold))
            } else {
                Text(
                    "Chapter ${s.last_chapter + 1} of ${s.chapters}",
                    style = TextStyle(color = cp(onCard.copy(alpha = 0.85f)), fontSize = 12.sp),
                )
                Text(
                    s.title,
                    style = TextStyle(color = cp(onCard), fontSize = if (wide) 18.sp else 14.sp, fontWeight = FontWeight.Bold),
                    maxLines = 2,
                )
                Spacer(GlanceModifier.height(8.dp))
                Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Progress(if (s.chapters == 0L) 0f else (s.last_chapter + 1f) / s.chapters, onCard, if (wide) 150 else 80)
                    if (wide) {
                        Spacer(GlanceModifier.defaultWeight())
                        Box(
                            GlanceModifier.cornerRadius(20.dp).background(c.accent).padding(horizontal = 16.dp, vertical = 8.dp),
                        ) { Text("Read", style = TextStyle(color = cp(c.onAccent), fontWeight = FontWeight.Bold, fontSize = 13.sp)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Progress(
    fraction: Float,
    color: androidx.compose.ui.graphics.Color,
    widthDp: Int,
) {
    val fill = (widthDp * fraction.coerceIn(0f, 1f)).toInt().coerceAtLeast(4)
    Box(
        GlanceModifier
            .width(widthDp.dp)
            .height(5.dp)
            .cornerRadius(3.dp)
            .background(color.copy(alpha = 0.25f)),
    ) {
        Box(
            GlanceModifier
                .width(fill.dp)
                .height(5.dp)
                .cornerRadius(3.dp)
                .background(color),
        ) {}
    }
}

/** Library shelf: the last scripts as colour tiles with progress; the small size has a + tile. */
class ShelfWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Responsive(setOf(SMALL, MEDIUM))

    override suspend fun provideGlance(
        context: Context,
        id: GlanceId,
    ) {
        val all = scripts(context)
        val colors = colorsFor(ThemeState.fromPrefs().id)
        provideContent { ShelfContent(context, all, colors) }
    }
}

@Composable
private fun ShelfContent(
    ctx: Context,
    all: List<AllScripts>,
    c: FasahaColors,
) {
    val wide = LocalSize.current.width >= MEDIUM.width
    val shown = all.take(if (wide) 4 else 3)
    Column(
        GlanceModifier
            .fillMaxSize()
            .cornerRadius(26.dp)
            .background(c.screen)
            .padding(12.dp),
    ) {
        Text("Fasaha", style = TextStyle(color = cp(c.text), fontWeight = FontWeight.Bold, fontSize = 14.sp))
        Spacer(GlanceModifier.height(8.dp))
        Row(GlanceModifier.fillMaxWidth()) {
            shown.forEach { s ->
                Column(
                    GlanceModifier.defaultWeight().padding(end = 6.dp).clickable(actionStartActivity(openIntent(ctx, s.id))),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        GlanceModifier
                            .size(
                                if (wide) 46.dp else 30.dp,
                            ).cornerRadius(12.dp)
                            .background(
                                androidx.compose.ui.graphics
                                    .Color(s.topic_color),
                            ),
                        contentAlignment = Alignment.Center,
                    ) { Text(s.title.take(1), style = TextStyle(color = cp(c.background), fontWeight = FontWeight.Bold)) }
                    if (wide) {
                        Text(s.title, style = TextStyle(color = cp(c.text), fontSize = 11.sp), maxLines = 1)
                    }
                    Spacer(GlanceModifier.height(4.dp))
                    Progress(
                        if (s.opened_at == null ||
                            s.chapters == 0L
                        ) {
                            0f
                        } else {
                            (s.last_chapter + 1f) / s.chapters
                        },
                        c.accent,
                        if (wide) 46 else 30,
                    )
                }
            }
            if (!wide) {
                Box(
                    GlanceModifier
                        .size(
                            30.dp,
                        ).cornerRadius(12.dp)
                        .background(c.card2)
                        .clickable(actionStartActivity(openIntent(ctx, add = true))),
                    contentAlignment = Alignment.Center,
                ) { Text("+", style = TextStyle(color = cp(c.accent), fontWeight = FontWeight.Bold, fontSize = 18.sp)) }
            }
        }
    }
}

/** Reading streak: days in a row; the medium size adds minutes per day this week as bars. */
class StreakWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Responsive(setOf(SMALL, MEDIUM))

    override suspend fun provideGlance(
        context: Context,
        id: GlanceId,
    ) {
        val stats = withContext(Dispatchers.IO) { RepoHolder.get(context).learn.stats() }
        val colors = colorsFor(ThemeState.fromPrefs().id)
        provideContent { StreakContent(context, stats, colors) }
    }
}

@Composable
private fun StreakContent(
    ctx: Context,
    s: app.fasaha.data.ReadingStats,
    c: FasahaColors,
) {
    val wide = LocalSize.current.width >= MEDIUM.width
    val today = app.fasaha.data.localDay()
    Row(
        GlanceModifier
            .fillMaxSize()
            .cornerRadius(26.dp)
            .background(c.screen)
            .padding(14.dp)
            .clickable(actionStartActivity(openIntent(ctx, stats = true))),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(GlanceModifier.defaultWeight()) {
            Text("Streak", style = TextStyle(color = cp(c.muted), fontSize = 12.sp))
            Text("${s.streak}", style = TextStyle(color = cp(c.card3), fontSize = 40.sp, fontWeight = FontWeight.Bold))
            Text(
                if (s.streak == 1) "day in a row" else "days in a row",
                style = TextStyle(color = cp(c.text), fontSize = 12.sp),
            )
        }
        if (wide) {
            val max = (s.week.maxOrNull() ?: 0).coerceAtLeast(10)
            Row(verticalAlignment = Alignment.Bottom) {
                s.week.forEachIndexed { i, m ->
                    Column(GlanceModifier.padding(horizontal = 3.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            GlanceModifier
                                .width(12.dp)
                                .height((6 + 54 * m / max).dp)
                                .cornerRadius(6.dp)
                                .background(if (i == s.week.lastIndex) c.accent else c.lines),
                        ) {}
                        Spacer(GlanceModifier.height(4.dp))
                        Text(
                            app.fasaha.ui.screens
                                .dayLetter(today - (s.week.lastIndex - i)),
                            style = TextStyle(color = cp(c.muted), fontSize = 10.sp),
                        )
                    }
                }
            }
        }
    }
}

/** Listening player: play/pause and back 10 seconds; the medium size adds the chapter and sentence. */
class ListenWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Responsive(setOf(SMALL, MEDIUM))

    override suspend fun provideGlance(
        context: Context,
        id: GlanceId,
    ) {
        val repo = RepoHolder.get(context)
        val state = repo.listener.state.value
        val cont = if (state.active) null else scripts(context).let { all -> all.firstOrNull { it.opened_at != null } ?: all.firstOrNull() }
        val colors = colorsFor(ThemeState.fromPrefs().id)
        val art = illustration(colors, 160, 160)
        provideContent { ListenContent(context, state, cont, colors, art) }
    }
}

private fun serviceAction(
    ctx: Context,
    a: String,
) = androidx.glance.appwidget.action
    .actionStartService(Intent(ctx, ListenService::class.java).setAction(a))

@Composable
private fun ListenContent(
    ctx: Context,
    s: app.fasaha.listen.ListenState,
    cont: AllScripts?,
    c: FasahaColors,
    art: Bitmap,
) {
    val wide = LocalSize.current.width >= MEDIUM.width
    Column(
        GlanceModifier
            .fillMaxSize()
            .cornerRadius(26.dp)
            .background(c.screen)
            .padding(12.dp),
    ) {
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Image(ImageProvider(art), null, GlanceModifier.size(40.dp).cornerRadius(12.dp), contentScale = ContentScale.Crop)
            Spacer(GlanceModifier.width(10.dp))
            Column(GlanceModifier.defaultWeight()) {
                Text(
                    if (s.active) s.chapterTitle else (cont?.title ?: "Listen"),
                    style = TextStyle(color = cp(c.text), fontSize = 13.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1,
                )
                Text(
                    if (s.active) s.scriptTitle else "Tap play to open and listen",
                    style = TextStyle(color = cp(c.muted), fontSize = 11.sp),
                    maxLines = 1,
                )
            }
        }
        if (wide && s.active && s.sentenceText.isNotBlank()) {
            Spacer(GlanceModifier.height(6.dp))
            Text(s.sentenceText, style = TextStyle(color = cp(c.text), fontSize = 12.sp), maxLines = 2)
        }
        Spacer(GlanceModifier.defaultWeight())
        Row(
            GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (s.active) {
                Box(
                    GlanceModifier
                        .size(
                            40.dp,
                        ).cornerRadius(20.dp)
                        .background(c.card2)
                        .clickable(serviceAction(ctx, ListenService.ACTION_BACK)),
                    contentAlignment = Alignment.Center,
                ) { Text("−10s", style = TextStyle(color = cp(c.text), fontSize = 11.sp, fontWeight = FontWeight.Bold)) }
                Spacer(GlanceModifier.width(12.dp))
            }
            Box(
                GlanceModifier
                    .size(48.dp)
                    .cornerRadius(24.dp)
                    .background(c.accent)
                    .clickable(
                        if (s.active) serviceAction(ctx, ListenService.ACTION_TOGGLE) else actionStartActivity(openIntent(ctx, cont?.id)),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (s.active && s.playing) "❚❚" else "▶",
                    style = TextStyle(color = cp(c.onAccent), fontSize = 16.sp, fontWeight = FontWeight.Bold),
                )
            }
            if (s.active && wide) {
                Spacer(GlanceModifier.width(12.dp))
                Box(
                    GlanceModifier
                        .size(
                            40.dp,
                        ).cornerRadius(20.dp)
                        .background(c.card2)
                        .clickable(serviceAction(ctx, ListenService.ACTION_NEXT)),
                    contentAlignment = Alignment.Center,
                ) { Text("▶▶", style = TextStyle(color = cp(c.text), fontSize = 11.sp, fontWeight = FontWeight.Bold)) }
            }
        }
    }
}

class StreakWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = StreakWidget()
}

class ListenWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ListenWidget()
}

class ContinueWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ContinueWidget()
}

class ShelfWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ShelfWidget()
}

/** Redraws only the listening widget (on play, pause and each new sentence). */
suspend fun updateListenWidget(ctx: Context) {
    runCatching { ListenWidget().updateAll(ctx) }
}

/** Redraws every widget (after reading, a library change, a theme change or an app update). */
suspend fun updateWidgets(ctx: Context) {
    runCatching {
        ContinueWidget().updateAll(ctx)
        ShelfWidget().updateAll(ctx)
        StreakWidget().updateAll(ctx)
        ListenWidget().updateAll(ctx)
    }
}
