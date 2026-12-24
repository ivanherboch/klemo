package com.ivanherboch.klemo.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.ivanherboch.klemo.content.Hue
import kotlin.math.abs

// Quand Léo va dormir : sa lampe, son lit, et le chemin de la lune.

private val DeepNight = Color(0xFF1D2553)
private val NightBlue = Color(0xFF3A4488)
private val Dawn = Color(0xFFF7A877)
private val MoonLight = Color(0xFFFFF0BF)

/** Les étoiles du chemin : elles s'allument l'une après l'autre. */
private const val PATH_STARS = 7

/**
 * Le chemin de la lune, de gauche à droite, jusqu'au soleil qui attend derrière sa colline : un enfant qui ne lit pas l'heure voit ce qui est fait et
 * ce qui reste. [done] : de 0, Léo vient de s'endormir, à 1, le soleil se lève.
 */
@Composable
internal fun MoonPath(done: Float, modifier: Modifier = Modifier) = Canvas(modifier) {
    val sheet = Square(this, size.height, Offset.Zero)
    val width = size.width / size.height
    drawRect(Brush.verticalGradient(listOf(DeepNight, NightBlue)))
    // Le ciel rosit du côté du soleil, de plus en plus.
    drawRect(Brush.radialGradient(listOf(Dawn.copy(alpha = 0.45f + 0.5f * done), Color.Transparent), center = sheet.at(width - 0.42f, 0.95f), radius = size.height * (0.9f + 1.1f * done)))
    fun at(t: Float) = Offset(0.34f + t * (width - 1.06f), 0.64f - 0.34f * 4f * t * (1f - t))
    for (i in 0 until PATH_STARS) {
        val t = (i + 0.5f) / PATH_STARS
        val spot = at(t)
        // Celle que la lune cache ne se voit pas.
        if (abs(spot.x - at(done).x) < 0.28f) continue
        if (t <= done) sheet.star(SunYellow, spot.x, spot.y, 0.085f) else sheet.circle(Color.White, spot.x, spot.y, 0.028f, alpha = 0.6f)
    }
    val sun = Offset(width - 0.42f, 0.84f - 0.1f * done)
    sheet.sun(sun.x, sun.y, 0.2f)
    sheet.hill(NightBlue.deep(0.25f), width - 0.42f, 0.86f, 1.3f)
    sheet.hill(NightBlue.deep(0.4f), 0.5f, 0.9f, 2.4f)
    sheet.moon(at(done).x, at(done).y, 0.17f)
}

private fun Square.moon(x: Float, y: Float, radius: Float) {
    circle(MoonLight, x, y, radius * 1.5f, alpha = 0.18f)
    val crescent = Path.combine(
        PathOperation.Difference,
        Path().apply { addOval(Rect(at(x, y), radius * side)) },
        Path().apply { addOval(Rect(at(x - radius * 0.5f, y - radius * 0.3f), radius * 0.86f * side)) },
    )
    scope.drawPath(crescent, MoonLight)
}

/** Le soleil, puis la lune : d'abord on joue encore, ensuite on dort. */
@Composable
internal fun SunThenMoon(modifier: Modifier = Modifier) = Canvas(modifier) {
    val sheet = Square(this, size.height, Offset.Zero)
    val width = size.width / size.height
    fun tile(x: Float, color: Color) = sheet.block(color, x, 0.04f, 0.88f, 0.88f, corner = 0.24f, thick = 0.05f)
    tile(0.02f, Color(0xFFBFE4FB))
    sheet.sun(0.46f, 0.48f, 0.2f)
    // Les trois points tiennent entre les deux images, même serrées.
    val step = ((width - 1.8f) / 4f).coerceAtMost(0.17f)
    for (i in 0..2) sheet.circle(DeepNight, width / 2f + (i - 1) * step, 0.5f, step * (0.2f + 0.07f * i), alpha = 0.55f)
    tile(width - 0.9f, NightBlue)
    sheet.moon(width - 0.46f, 0.48f, 0.22f)
    for ((x, y) in listOf(0.72f to 0.24f, 0.7f to 0.74f, 0.22f to 0.24f)) sheet.star(Color.White, width - x, y, 0.045f)
}

/** Une lampe de chevet, allumée ou éteinte. */
@Composable
internal fun LampArt(on: Boolean, modifier: Modifier = Modifier) = Canvas(modifier) {
    inSquare {
        if (on) scope.drawCircle(Brush.radialGradient(listOf(Color(0xFFFFE58A), Color(0x00FFE58A)), at(0.5f, 0.42f), side * 0.5f), side * 0.5f, at(0.5f, 0.42f))
        block(Hue.BLUE.color, 0.3f, 0.82f, 0.4f, 0.09f, corner = 0.04f, thick = 0.03f)
        line(Hue.BLUE.color.deep(0.15f), 0.5f to 0.6f, 0.5f to 0.82f, 0.06f)
        if (on) circle(Color(0xFFFFF6CF), 0.5f, 0.6f, 0.085f)
        wedge(if (on) Color(0xFFFFC940) else Color(0xFF9A93B8), 0.36f to 0.16f, 0.64f to 0.16f, 0.8f to 0.56f, 0.2f to 0.56f, corner = 0.06f)
        line(Color.White, 0.36f to 0.27f, 0.3f to 0.47f, 0.03f, alpha = if (on) 0.6f else 0.2f)
    }
}

/** Léo en pyjama, qui bâille : il va bientôt dormir. Le toucher lui fait redire ce qu'il vient d'annoncer. */
@Composable
internal fun SleepyLeo(size: Dp, contentDescription: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val yawn = if (rememberAnimationsEnabled()) {
        rememberInfiniteTransition(label = "yawn").animateFloat(
            initialValue = 0f,
            targetValue = 0f,
            animationSpec = infiniteRepeatable(
                keyframes {
                    durationMillis = 4_200
                    0f at 1_400
                    1f at 2_100
                    1f at 3_000
                    0f at 3_600
                },
            ),
            label = "yawnMouth",
        )
    } else {
        null
    }
    Box(
        modifier
            .size(size)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val open = yawn?.value ?: 1f
            drawLeo(eyesOpen = 0.55f * (1f - open), mouthOpen = open, wag = 0f, cheering = false, suit = Hue.BLUE.color)
        }
    }
}

/** Léo dans son lit. [awake] : il attend qu'on éteigne ; sinon il dort, et de petits « z » montent. */
@Composable
internal fun LeoInBed(awake: Boolean, modifier: Modifier = Modifier) {
    val breath = if (!awake && rememberAnimationsEnabled()) {
        rememberInfiniteTransition(label = "sleep").animateFloat(0f, 1f, infiniteRepeatable(tween(3_600, easing = LinearEasing), RepeatMode.Restart), label = "sleepBreath")
    } else {
        null
    }
    Canvas(modifier) {
        inSquare {
            leoInBed(eyesOpen = if (awake) 0.6f else 0f)
            if (awake) return@inSquare
            for (i in 0..2) {
                val t = ((breath?.value ?: 0.5f) + i / 3f) % 1f
                snore(0.68f + 0.16f * t, 0.27f - 0.24f * t, 0.035f + 0.05f * t, alpha = if (t < 0.2f) t * 5f else (1f - t) * 1.25f)
            }
        }
    }
}

/** Un petit « z ». */
private fun Square.snore(x: Float, y: Float, size: Float, alpha: Float) {
    val width = size * 0.26f
    val ink = MoonLight
    val shown = alpha.coerceIn(0f, 1f)
    line(ink, x to y, x + size to y, width, shown)
    line(ink, x + size to y, x to y + size, width, shown)
    line(ink, x to y + size, x + size to y + size, width, shown)
}
