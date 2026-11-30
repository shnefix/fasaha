package app.fasaha.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.fasaha.platform.Prefs
import fasaha.composeapp.generated.resources.Res
import fasaha.composeapp.generated.resources.bricolage_700
import fasaha.composeapp.generated.resources.bricolage_800
import fasaha.composeapp.generated.resources.dmsans_400
import fasaha.composeapp.generated.resources.dmsans_500
import fasaha.composeapp.generated.resources.dmsans_700
import fasaha.composeapp.generated.resources.fraunces_500
import fasaha.composeapp.generated.resources.gloock_400
import fasaha.composeapp.generated.resources.literata_400
import fasaha.composeapp.generated.resources.literata_400i
import fasaha.composeapp.generated.resources.literata_700
import fasaha.composeapp.generated.resources.lora_400
import fasaha.composeapp.generated.resources.lora_400i
import fasaha.composeapp.generated.resources.lora_700
import fasaha.composeapp.generated.resources.manrope_400
import fasaha.composeapp.generated.resources.manrope_500
import fasaha.composeapp.generated.resources.manrope_700
import fasaha.composeapp.generated.resources.merriweather_400
import fasaha.composeapp.generated.resources.merriweather_400i
import fasaha.composeapp.generated.resources.merriweather_700
import fasaha.composeapp.generated.resources.nunito_400
import fasaha.composeapp.generated.resources.nunito_600
import fasaha.composeapp.generated.resources.nunito_700
import fasaha.composeapp.generated.resources.outfit_400
import fasaha.composeapp.generated.resources.outfit_500
import fasaha.composeapp.generated.resources.outfit_600
import fasaha.composeapp.generated.resources.playfair_700
import fasaha.composeapp.generated.resources.playfair_700i
import fasaha.composeapp.generated.resources.sourceserif_400
import fasaha.composeapp.generated.resources.sourceserif_400i
import fasaha.composeapp.generated.resources.sourceserif_700
import org.jetbrains.compose.resources.Font

enum class ThemeId(
    val label: String,
) {
    Tidepool("Tidepool"),
    OledTidepool("OLED Tidepool"),
    Nocturne("Nocturne"),
    Grove("Grove"),
    Marquee("Marquee"),
}

/** Colour roles from docs/DESIGN.md. Every colour in the app comes from one of these. */
@Immutable
data class FasahaColors(
    val id: ThemeId,
    val background: Color,
    val screen: Color,
    val text: Color,
    val muted: Color,
    val lines: Color,
    val accent: Color,
    val onAccent: Color,
    val card1: Color,
    val card2: Color,
    val card3: Color,
    val highlight: Color,
    val sheet: Color,
    val onSheet: Color,
    val success: Color,
    /** OLED: cards have no fill, only an outline. */
    val card1Outline: Color? = null,
    val card2Outline: Color? = null,
    val sheetOutline: Color? = null,
    /** Text on Card 1 (the Continue card). */
    val onCard1: Color = text,
)

private fun hex(v: Long) = Color(v)

val Tidepool =
    FasahaColors(
        ThemeId.Tidepool,
        hex(0xFF06222B),
        hex(0xFF0A2E38),
        hex(0xFFE6F7F7),
        hex(0xFF8FBCC2),
        hex(0xFF1D5562),
        hex(0xFF62E3E0),
        hex(0xFF06222B),
        hex(0xFF127A8C),
        hex(0xFF0F3A46),
        hex(0xFFFFD166),
        hex(0xFF62E3E0).copy(alpha = 0.20f),
        hex(0xFF62E3E0),
        hex(0xFF06222B),
        hex(0xFFFFD166),
    )

val OledTidepool =
    FasahaColors(
        ThemeId.OledTidepool,
        hex(0xFF000000),
        hex(0xFF000000),
        hex(0xFFE9E9E9),
        hex(0xFF8A8A8A),
        hex(0xFF222222),
        hex(0xFF62E3E0),
        hex(0xFF000000),
        hex(0xFF000000),
        hex(0xFF0B0B0B),
        hex(0xFFFFD166),
        hex(0xFF62E3E0).copy(alpha = 0.18f),
        hex(0xFF0F0F0F),
        hex(0xFFE9E9E9),
        hex(0xFFFFD166),
        card1Outline = hex(0xFF222222),
        card2Outline = hex(0xFF1A1A1A),
        sheetOutline = hex(0xFF2A2A2A),
    )

val Nocturne =
    FasahaColors(
        ThemeId.Nocturne,
        hex(0xFF0B1424),
        hex(0xFF11203A),
        hex(0xFFE9EEF8),
        hex(0xFF8FA1C2),
        hex(0xFF2C4166),
        hex(0xFFF3C96A),
        hex(0xFF1A1406),
        hex(0xFF16324A),
        hex(0xFF18294A),
        hex(0xFF5FA8E8),
        hex(0xFFF3C96A).copy(alpha = 0.20f),
        hex(0xFFF3C96A),
        hex(0xFF1A1406),
        hex(0xFF7ED6A6),
    )

val Grove =
    FasahaColors(
        ThemeId.Grove,
        hex(0xFF0E1D17),
        hex(0xFF13271F),
        hex(0xFFEEF4E8),
        hex(0xFF9DB8A6),
        hex(0xFF2D4A3D),
        hex(0xFFD8EC7A),
        hex(0xFF13271F),
        hex(0xFFF4A582),
        hex(0xFF1B3328),
        hex(0xFFB8B5F0),
        hex(0xFFD8EC7A).copy(alpha = 0.25f),
        hex(0xFFEEF4E8),
        hex(0xFF13271F),
        hex(0xFF7CC6A4),
        onCard1 = hex(0xFF13271F),
    )

val Marquee =
    FasahaColors(
        ThemeId.Marquee,
        hex(0xFF2A0C14),
        hex(0xFF3A111C),
        hex(0xFFFBEEE2),
        hex(0xFFD6A6A6),
        hex(0xFF6B2A3A),
        hex(0xFFF2B33D),
        hex(0xFF2A0C14),
        hex(0xFFE9A33C),
        hex(0xFF4A1724),
        hex(0xFFE0574A),
        hex(0xFFE0574A).copy(alpha = 0.33f),
        hex(0xFFFBEEE2),
        hex(0xFF2A0C14),
        hex(0xFF4F9A6A),
        onCard1 = hex(0xFF2A0C14),
    )

fun colorsFor(id: ThemeId) =
    when (id) {
        ThemeId.Tidepool -> Tidepool
        ThemeId.OledTidepool -> OledTidepool
        ThemeId.Nocturne -> Nocturne
        ThemeId.Grove -> Grove
        ThemeId.Marquee -> Marquee
    }

/** The three type roles: headings, reading text and interface. */
@Immutable
data class FasahaFonts(
    val heading: FontFamily,
    val reading: FontFamily,
    val ui: FontFamily,
    /** Display weight from the mock-ups: 700 Tidepool/Marquee, 500 Nocturne, 400 Grove. */
    val headingWeight: FontWeight = FontWeight.Bold,
)

/** Each theme's fonts from docs/DESIGN.md (Google Fonts, bundled). */
@Composable
private fun fontsFor(id: ThemeId): FasahaFonts {
    val bricolage = FontFamily(Font(Res.font.bricolage_700, FontWeight.Bold), Font(Res.font.bricolage_800, FontWeight.ExtraBold))
    val manrope =
        FontFamily(
            Font(Res.font.manrope_400, FontWeight.Normal),
            Font(Res.font.manrope_500, FontWeight.Medium),
            Font(Res.font.manrope_700, FontWeight.Bold),
        )
    val merriweather =
        FontFamily(
            Font(Res.font.merriweather_400, FontWeight.Normal),
            Font(Res.font.merriweather_400i, FontWeight.Normal, FontStyle.Italic),
            Font(Res.font.merriweather_700, FontWeight.Bold),
        )
    return when (id) {
        ThemeId.Tidepool, ThemeId.OledTidepool -> FasahaFonts(bricolage, merriweather, manrope)
        ThemeId.Nocturne ->
            FasahaFonts(
                heading = FontFamily(Font(Res.font.fraunces_500, FontWeight.Medium)),
                reading =
                    FontFamily(
                        Font(Res.font.literata_400, FontWeight.Normal),
                        Font(Res.font.literata_400i, FontWeight.Normal, FontStyle.Italic),
                        Font(Res.font.literata_700, FontWeight.Bold),
                    ),
                ui =
                    FontFamily(
                        Font(Res.font.dmsans_400, FontWeight.Normal),
                        Font(Res.font.dmsans_500, FontWeight.Medium),
                        Font(Res.font.dmsans_700, FontWeight.Bold),
                    ),
                headingWeight = FontWeight.Medium,
            )
        ThemeId.Grove ->
            FasahaFonts(
                heading = FontFamily(Font(Res.font.gloock_400, FontWeight.Normal)),
                reading =
                    FontFamily(
                        Font(Res.font.lora_400, FontWeight.Normal),
                        Font(Res.font.lora_400i, FontWeight.Normal, FontStyle.Italic),
                        Font(Res.font.lora_700, FontWeight.Bold),
                    ),
                ui =
                    FontFamily(
                        Font(Res.font.nunito_400, FontWeight.Normal),
                        Font(Res.font.nunito_600, FontWeight.Medium),
                        Font(Res.font.nunito_700, FontWeight.Bold),
                    ),
                headingWeight = FontWeight.Normal,
            )
        ThemeId.Marquee ->
            FasahaFonts(
                heading =
                    FontFamily(
                        Font(Res.font.playfair_700, FontWeight.Bold),
                        Font(Res.font.playfair_700i, FontWeight.Bold, FontStyle.Italic),
                    ),
                reading =
                    FontFamily(
                        Font(Res.font.sourceserif_400, FontWeight.Normal),
                        Font(Res.font.sourceserif_400i, FontWeight.Normal, FontStyle.Italic),
                        Font(Res.font.sourceserif_700, FontWeight.Bold),
                    ),
                ui =
                    FontFamily(
                        Font(Res.font.outfit_400, FontWeight.Normal),
                        Font(Res.font.outfit_500, FontWeight.Medium),
                        Font(Res.font.outfit_600, FontWeight.Bold),
                    ),
            )
    }
}

/** Reader settings kept in prefs. */
class ThemeState(
    id: ThemeId,
    textSize: Float,
    lineHeight: Float,
) {
    var id by mutableStateOf(id)
    var textSize by mutableStateOf(textSize)
    var lineHeight by mutableStateOf(lineHeight)

    fun setTheme(t: ThemeId) {
        id = t
        Prefs.set(Prefs.THEME, t.name)
        // Widgets follow the app's theme at once.
        app.fasaha.platform.refreshWidgets()
    }

    fun setText(
        size: Float,
        height: Float,
    ) {
        textSize = size
        lineHeight = height
        Prefs.set(Prefs.TEXT_SIZE, size.toString())
        Prefs.set(Prefs.LINE_HEIGHT, height.toString())
    }

    companion object {
        fun fromPrefs() =
            ThemeState(
                Prefs.get(Prefs.THEME)?.let { n -> ThemeId.entries.firstOrNull { it.name == n } } ?: ThemeId.Tidepool,
                Prefs.get(Prefs.TEXT_SIZE)?.toFloatOrNull() ?: 17f,
                Prefs.get(Prefs.LINE_HEIGHT)?.toFloatOrNull() ?: 1.65f,
            )
    }
}

val LocalColors = staticCompositionLocalOf { Tidepool }
val LocalFonts = staticCompositionLocalOf { FasahaFonts(FontFamily.Default, FontFamily.Serif, FontFamily.Default) }
val LocalThemeState = staticCompositionLocalOf<ThemeState> { error("no theme") }

@Composable
fun FasahaTheme(
    state: ThemeState,
    content: @Composable () -> Unit,
) {
    val c = colorsFor(state.id)
    val fonts = fontsFor(state.id)
    val scheme =
        darkColorScheme(
            primary = c.accent,
            onPrimary = c.onAccent,
            background = c.background,
            onBackground = c.text,
            surface = c.screen,
            onSurface = c.text,
            surfaceVariant = c.card2,
            onSurfaceVariant = c.muted,
            surfaceContainer = c.card2,
            // Dialogs and menus sit on the screen colour with a thin line, not a heavy grey slab.
            surfaceContainerHigh = if (c.card2Outline != null) c.sheet else c.screen,
            surfaceContainerHighest = c.lines,
            surfaceContainerLow = c.screen,
            outline = c.lines,
            outlineVariant = c.lines,
            secondary = c.card3,
            error = Color(0xFFFF8A80),
        )
    // Material parts (dialogs, fields, buttons) use the theme's fonts and soft, rounded shapes.
    val base = androidx.compose.material3.Typography()

    fun androidx.compose.ui.text.TextStyle.ui() = copy(fontFamily = fonts.ui)

    fun androidx.compose.ui.text.TextStyle.head() = copy(fontFamily = fonts.heading, fontWeight = fonts.headingWeight)
    val type =
        androidx.compose.material3.Typography(
            displayLarge = base.displayLarge.head(),
            displayMedium = base.displayMedium.head(),
            displaySmall = base.displaySmall.head(),
            headlineLarge = base.headlineLarge.head(),
            headlineMedium = base.headlineMedium.head(),
            headlineSmall = base.headlineSmall.head(),
            titleLarge = base.titleLarge.head(),
            titleMedium = base.titleMedium.ui(),
            titleSmall = base.titleSmall.ui(),
            bodyLarge = base.bodyLarge.ui(),
            bodyMedium = base.bodyMedium.ui(),
            bodySmall = base.bodySmall.ui(),
            labelLarge = base.labelLarge.ui(),
            labelMedium = base.labelMedium.ui(),
            labelSmall = base.labelSmall.ui(),
        )
    val shapes =
        androidx.compose.material3.Shapes(
            extraSmall =
                androidx.compose.foundation.shape
                    .RoundedCornerShape(14.dp),
            small =
                androidx.compose.foundation.shape
                    .RoundedCornerShape(14.dp),
            medium =
                androidx.compose.foundation.shape
                    .RoundedCornerShape(20.dp),
            large =
                androidx.compose.foundation.shape
                    .RoundedCornerShape(24.dp),
            extraLarge =
                androidx.compose.foundation.shape
                    .RoundedCornerShape(28.dp),
        )
    CompositionLocalProvider(LocalColors provides c, LocalFonts provides fonts, LocalThemeState provides state) {
        MaterialTheme(colorScheme = scheme, typography = type, shapes = shapes, content = content)
    }
}
