package app.fasaha.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.max

/** The theme's Continue-card picture, drawn on a 300×200 canvas scaled to cover the box (like SVG "slice"). */
@Composable
fun Illustration(
    id: ThemeId,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier) { drawIllustration(id) }
}

/** Draws the illustration to fill this scope (also used to paint the home-screen widgets). */
fun DrawScope.drawIllustration(id: ThemeId) {
    run {
        val s = max(size.width / 300f, size.height / 200f)
        val dx = (size.width - 300f * s) / 2f
        // Wide boxes show the band with the sun and the top waves (y ≈ 20–130), not the middle.
        val dy = (size.height / 2f - 75f * s).coerceIn(size.height - 200f * s, 0f)
        withTransform({
            translate(dx, dy)
            scale(s, s, pivot = Offset.Zero)
        }) {
            when (id) {
                ThemeId.Tidepool -> tidepool()
                ThemeId.OledTidepool -> oled(s)
                ThemeId.Nocturne -> nocturne()
                ThemeId.Grove -> grove()
                ThemeId.Marquee -> marquee()
            }
        }
    }
}

private fun c(v: Long) = Color(v)

/** A wave like the SVG path `M0 y Q50 y-a 100 y T200 y T300 y V200 H0Z`. */
private fun wave(
    y: Float,
    amp: Float,
): Path =
    Path().apply {
        moveTo(0f, y)
        quadraticTo(50f, y - amp, 100f, y)
        quadraticTo(150f, y + amp, 200f, y)
        quadraticTo(250f, y - amp, 300f, y)
        lineTo(300f, 200f)
        lineTo(0f, 200f)
        close()
    }

private fun waveLine(
    y: Float,
    amp: Float,
): Path =
    Path().apply {
        moveTo(-10f, y)
        quadraticTo(45f, y - amp, 100f, y)
        quadraticTo(150f, y + amp, 200f, y)
        quadraticTo(250f, y - amp, 310f, y)
    }

private fun DrawScope.tidepool() {
    drawRect(
        c(0xFF127A8C),
        size =
            androidx.compose.ui.geometry
                .Size(300f, 200f),
    )
    drawPath(wave(90f, 30f), c(0xFF2AA7B5))
    drawPath(wave(125f, 25f), c(0xFF0E5D6B))
    drawPath(wave(160f, 18f), c(0xFF0A3F4A))
    drawCircle(c(0xFFFFD166), 18f, Offset(240f, 40f))
}

private fun DrawScope.oled(scale: Float) {
    drawRect(
        Color.Black,
        size =
            androidx.compose.ui.geometry
                .Size(300f, 200f),
    )
    // Only the wave lines are drawn, not the closed shape, so no edges show at the sides.
    val w = 1.6f
    drawPath(waveLine(90f, 30f), c(0xFF62E3E0), style = Stroke(w))
    drawPath(waveLine(125f, 25f), c(0xFF62E3E0).copy(alpha = 0.6f), style = Stroke(w))
    drawPath(waveLine(160f, 18f), c(0xFF62E3E0).copy(alpha = 0.3f), style = Stroke(w))
    drawCircle(c(0xFFFFD166), 18f, Offset(240f, 40f), style = Stroke(w))
}

private fun DrawScope.nocturne() {
    val bg = c(0xFF16324A)
    drawRect(
        bg,
        size =
            androidx.compose.ui.geometry
                .Size(300f, 200f),
    )
    drawCircle(c(0xFFF3C96A), 26f, Offset(230f, 55f))
    drawCircle(bg, 24f, Offset(242f, 47f))
    listOf(Offset(60f, 30f) to 2f, Offset(120f, 50f) to 1.5f, Offset(170f, 22f) to 2f, Offset(30f, 70f) to 1.2f, Offset(95f, 18f) to 1.4f)
        .forEach { (o, r) -> drawCircle(c(0xFFF6E7C1), r, o) }
    drawPath(
        Path().apply {
            moveTo(0f, 150f)
            quadraticTo(80f, 100f, 160f, 140f)
            quadraticTo(240f, 180f, 300f, 120f)
            lineTo(300f, 200f)
            lineTo(0f, 200f)
            close()
        },
        c(0xFF0F2537),
    )
    drawPath(
        Path().apply {
            moveTo(0f, 175f)
            quadraticTo(100f, 140f, 200f, 170f)
            quadraticTo(260f, 185f, 300f, 160f)
            lineTo(300f, 200f)
            lineTo(0f, 200f)
            close()
        },
        c(0xFF0A1A28),
    )
}

private fun DrawScope.grove() {
    drawRect(
        c(0xFFF4A582),
        size =
            androidx.compose.ui.geometry
                .Size(300f, 200f),
    )
    drawCircle(c(0xFFB8B5F0), 44f, Offset(210f, 60f))
    drawCircle(c(0xFFD8EC7A), 30f, Offset(260f, 110f))
    drawCircle(c(0xFF9AD3C0), 26f, Offset(170f, 115f))
}

private fun DrawScope.marquee() {
    drawRect(
        c(0xFFE9A33C),
        size =
            androidx.compose.ui.geometry
                .Size(300f, 200f),
    )
    drawCircle(c(0xFFC0392B), 70f, Offset(200f, 80f))
    drawCircle(c(0xFF2A0C14), 34f, Offset(215f, 85f))
    drawLine(c(0xFFFBEEE2), Offset(110f, 150f), Offset(300f, 20f), strokeWidth = 6f)
}
