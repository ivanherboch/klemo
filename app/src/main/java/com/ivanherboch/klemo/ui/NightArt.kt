package com.ivanherboch.klemo.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.ivanherboch.klemo.R
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Quand Léo va dormir : sa lampe, son lit, et la fenêtre où la lune fait son chemin.

/** Le temps que la nuit tombe dans la chambre, une fois la lampe éteinte. */
internal const val NIGHT_FALLS_MS = 1_600

private val DeepNight = Color(0xFF1D2553)
internal val NightBlue = Color(0xFF3A4488)
private val Dusk = Color(0xFF9A6FB0)
private val MorningSky = Color(0xFF6F8FE0)
private val MorningPink = Color(0xFFFFC3A0)
private val Dawn = Color(0xFFFFA873)
private val MoonLight = Color(0xFFFFF0BF)

/** La lumière de la lampe, de l'ampoule au mur : elle passe par le rose, car du jaune fondu dans le violet du soir serait gris. */
private val LampGlow = arrayOf(0f to Color(0xFFFFF3C4), 0.38f to Color(0xD9FFDCAE), 0.7f to Color(0x59FFC6C0), 1f to Color(0x00D9B4DC))

/** La nuit tombe aussi sur le lit et sur la fenêtre : leurs couleurs bleuissent, sans se cacher. */
private val InTheDark = Color(0xFFB4BCEB)

/** Lit d'avance, hors du fil principal, les images de la chambre : Léo va bientôt dormir. */
@Composable
internal fun PreloadBedroom() = LaunchedEffect(Unit) {
    withContext(Dispatchers.Default) {
        for (res in listOf(R.drawable.dessin_night_bed_back, R.drawable.dessin_night_bed_front, R.drawable.dessin_night_lamp_on, R.drawable.dessin_night_lamp_off, R.drawable.dessin_night_window, R.drawable.dessin_night_hills)) {
            Renders.drawing(res)
        }
    }
}

// ---- La fenêtre ----

/** La largeur de la fenêtre, pour une hauteur de un ; et la place de la vitre dans l'image, voir `night_window` dans `scripts/dessins/objets_chambre.py`. */
internal const val WINDOW_RATIO = 1.887f
private val GLASS = Rect(0.1136f, 0.157f, 0.8864f, 0.869f)

/** Les étoiles du chemin : elles s'allument l'une après l'autre. */
private const val PATH_STARS = 5

/**
 * La fenêtre de Léo, où la lune avance, d'étoile en étoile, jusqu'au soleil qui attend derrière sa colline : un enfant qui ne lit pas l'heure voit ce qui
 * est fait et ce qui reste. Le ciel pâlit à mesure. [done] : de 0, Léo vient de s'endormir, à 1, le soleil se lève.
 */
@Composable
internal fun MoonPath(done: Float, modifier: Modifier = Modifier) = Box(modifier) {
    val time = rememberCalmTime()
    Canvas(Modifier.fillMaxSize()) {
        glass {
            val sun = sunAt(done)
            scope.drawRect(Brush.verticalGradient(listOf(lerp(DeepNight, MorningSky, done), lerp(NightBlue, MorningPink, done)), at(0f, 0f).y, at(0f, 0.8f).y))
            glow(Dawn, sun, 0.55f + 0.75f * done, 0.5f + 0.4f * done)
        }
    }
    LivelyCanvas(Modifier.fillMaxSize()) {
        val now = time?.value ?: 0L
        glass {
            for (i in 0 until PATH_STARS) {
                val t = (i + 0.7f) / (PATH_STARS + 0.4f)
                val spot = pathAt(t)
                // Celle que la lune cache ne se voit pas.
                if (abs(t - done) * (width - 1.2f) < 0.2f) continue
                val lit = t <= done
                val size = if (lit) 0.17f + 0.02f * (now + i * 700L).sway(900) else 0.11f
                sky(R.drawable.ciel_etoile, spot, size, alpha = if (lit) 1f else 0.45f)
            }
            sky(R.drawable.ciel_soleil, sunAt(done), 0.62f, turn = now % 60_000L / 60_000f * 360f)
            val moon = pathAt(done).let { Offset(it.x, it.y - 0.02f + 0.04f * now.sway(2_300)) }
            glow(MoonLight, moon, 0.36f, 0.45f * (1f - 0.6f * done))
            sky(R.drawable.ciel_lune, moon, 0.36f, turn = -7f + 14f * now.sway(3_100))
        }
    }
    Canvas(Modifier.fillMaxSize()) {
        glass {
            val hills = Renders.drawing(R.drawable.dessin_night_hills)
            val high = width * hills.height / hills.width
            val corner = at(0f, 1f - high)
            scope.render(hills, corner.x, corner.y, width * side, high * side, filter = ColorFilter.lighting(Color.White, lerp(Color.Black, Dawn, 0.22f * done)))
        }
        render(Renders.drawing(R.drawable.dessin_night_window), 0f, 0f, size.width, size.height, filter = ColorFilter.lighting(InTheDark, Color.Black))
    }
}

/** Le ciel vu par la fenêtre : la hauteur de la vitre vaut un, et sa largeur [width]. */
private class Glass(val scope: DrawScope, val side: Float, val width: Float, private val origin: Offset) {
    fun at(x: Float, y: Float) = Offset(origin.x + x * side, origin.y + y * side)

    /** Le chemin de la lune : une arche, du rideau de gauche jusqu'au-dessus du soleil. */
    fun pathAt(t: Float) = Offset(0.44f + t * (width - 1.2f), 0.54f - 0.16f * 4f * t * (1f - t) - 0.22f * t)

    /** Le soleil dépasse déjà de sa colline : c'est là que va la lune. */
    fun sunAt(done: Float) = Offset(width - 0.44f, 0.72f - 0.16f * done)

    fun glow(color: Color, spot: Offset, radius: Float, strength: Float) = at(spot.x, spot.y).let { middle ->
        scope.drawCircle(Brush.radialGradient(listOf(color.copy(alpha = strength), color.copy(alpha = 0f)), middle, radius * side), radius * side, middle)
    }

    fun sky(@DrawableRes res: Int, spot: Offset, size: Float, turn: Float = 0f, alpha: Float = 1f) {
        val middle = at(spot.x, spot.y)
        val across = size * side
        scope.rotate(turn, middle) { render(Renders.drawing(res), middle.x - across / 2f, middle.y - across / 2f, across, across, alpha) }
    }
}

private inline fun DrawScope.glass(crossinline draw: Glass.() -> Unit) {
    val pane = Rect(GLASS.left * size.width, GLASS.top * size.height, GLASS.right * size.width, GLASS.bottom * size.height)
    clipRect(pane.left, pane.top, pane.right, pane.bottom) { Glass(this, pane.height, pane.width / pane.height, pane.topLeft).draw() }
}

/** Le soleil, puis la lune : d'abord on joue encore, ensuite on dort. */
@Composable
internal fun SunThenMoon(modifier: Modifier = Modifier) = Canvas(modifier) {
    val sheet = Square(this, size.height, Offset.Zero)
    val width = size.width / size.height
    fun tile(x: Float, color: Color) = sheet.block(color, x, 0.04f, 0.88f, 0.88f, corner = 0.24f, thick = 0.05f)
    tile(0.02f, Color(0xFFBFE4FB))
    sheet.picture(R.drawable.ciel_soleil, 0.12f, 0.14f, 0.68f)
    // Les trois points tiennent entre les deux images, même serrées.
    val step = ((width - 1.8f) / 4f).coerceAtMost(0.17f)
    for (i in 0..2) sheet.circle(DeepNight, width / 2f + (i - 1) * step, 0.5f, step * (0.2f + 0.07f * i), alpha = 0.55f)
    tile(width - 0.9f, NightBlue)
    sheet.picture(R.drawable.ciel_lune, width - 0.72f, 0.2f, 0.54f)
    for ((x, y) in listOf(0.8f to 0.15f, 0.3f to 0.66f, 0.79f to 0.68f)) sheet.picture(R.drawable.ciel_etoile, width - x, y, 0.14f)
}

/** Le dernier jeu : le soleil est presque couché derrière sa colline, et la lune est déjà levée. */
@Composable
internal fun MoonAfterSunset(modifier: Modifier = Modifier) = Canvas(modifier) {
    val sheet = Square(this, size.height, Offset.Zero)
    val width = size.width / size.height
    clipPath(Path().apply { addRoundRect(RoundRect(Rect(Offset.Zero, size), CornerRadius(size.height * 0.24f))) }) {
        drawRect(Brush.horizontalGradient(0f to Dawn, 0.45f to Dusk, 1f to DeepNight))
        sheet.picture(R.drawable.ciel_soleil, 0.18f, 0.42f, 0.62f)
        val hills = Renders.drawing(R.drawable.dessin_night_hills)
        val high = width * hills.height / hills.width
        // Sur une carte plus large, les collines ne montent pas plus haut : le soleil dépasse toujours.
        sheet.scope.render(hills, 0f, size.height * (1.12f - 3.1f * hills.height / hills.width), size.width, size.height * high, filter = ColorFilter.lighting(InTheDark, Color.Black))
        sheet.picture(R.drawable.ciel_lune, width - 0.95f, 0.1f, 0.66f)
        for ((x, y, across) in listOf(Triple(1.32f, 0.16f, 0.17f), Triple(1.12f, 0.46f, 0.12f), Triple(0.24f, 0.2f, 0.13f))) sheet.picture(R.drawable.ciel_etoile, width - x, y, across)
    }
}

// ---- La lampe ----

/** La lampe de chevet de Léo, sur sa petite table. Allumée, sa lumière dorée se pose sur le mur et respire doucement. */
@Composable
internal fun BedsideLamp(on: Boolean, modifier: Modifier = Modifier) = Box(modifier) {
    if (on) {
        val time = rememberCalmTime()
        LivelyCanvas(Modifier.fillMaxSize()) {
            inSquare {
                val bulb = at(0.5f, 0.32f)
                val reach = side * (0.86f + 0.07f * (time?.value?.sway(1_900) ?: 0.5f))
                scope.drawCircle(Brush.radialGradient(*LampGlow, center = bulb, radius = reach), reach, bulb)
            }
        }
    }
    Drawing(if (on) R.drawable.dessin_night_lamp_on else R.drawable.dessin_night_lamp_off, Modifier.fillMaxSize())
}

/** Léo en pyjama, qui bâille : il va bientôt dormir. Le toucher lui fait redire ce qu'il vient d'annoncer. */
@Composable
internal fun SleepyLeo(size: Dp, contentDescription: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val time = rememberCalmTime()
    Box(
        modifier
            .size(size)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
    ) {
        LivelyCanvas(Modifier.fillMaxSize()) {
            val open = time?.value?.let(::yawnAt) ?: 1f
            drawLeo(eyesOpen = 0.55f * (1f - open), mouth = if (open > 0.05f) wideMouth(open) else null, pyjamas = true)
        }
    }
}

/** Un bâillement toutes les 4,2 s : la bouche s'ouvre, reste ouverte, puis se referme. */
private fun yawnAt(ms: Long): Float {
    val t = ms % 4_200
    return if (t < 2_550) ((t - 1_400) / 700f).coerceIn(0f, 1f) else ((3_600 - t) / 600f).coerceIn(0f, 1f)
}

/** Léo dans son lit. [awake] : il attend qu'on éteigne ; sinon il dort dans la pénombre, et de petits « z » montent. */
@Composable
internal fun LeoInBed(awake: Boolean, modifier: Modifier = Modifier) {
    val dark by animateFloatAsState(if (awake) 0f else 1f, tween(if (rememberAnimationsEnabled()) NIGHT_FALLS_MS else 0), label = "bedInTheDark")
    Box(modifier) {
        Canvas(Modifier.fillMaxSize().graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)) {
            inSquare { leoInBed(eyesOpen = if (awake) 0.6f else 0f) }
            if (dark > 0f) drawRect(lerp(Color.White, InTheDark, dark), blendMode = BlendMode.Modulate)
        }
        if (!awake) {
            val time = rememberCalmTime()
            LivelyCanvas(Modifier.fillMaxSize()) {
                inSquare {
                    for (i in 0..2) {
                        val t = ((time?.value?.let { it % 3_600 / 3_600f } ?: 0.5f) + i / 3f) % 1f
                        snore(0.6f + 0.14f * t, 0.15f - 0.15f * t, 0.035f + 0.05f * t, alpha = if (t < 0.2f) t * 5f else (1f - t) * 1.25f)
                    }
                }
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
