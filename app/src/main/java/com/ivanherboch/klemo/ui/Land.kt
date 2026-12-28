package com.ivanherboch.klemo.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.R
import com.ivanherboch.klemo.content.Moment
import java.time.LocalDateTime
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin

// Les pays des jeux, modelés en 3D (scripts/dessins/pays.py) : un par activité, à sa couleur. Deux longues bandes qui bouclent, à l'échelle de Léo :
// les collines du lointain et celle où il marche. Le ciel et la suite du sol, sous les cartes, sont unis : rien n'y distrait.

/** Une bande fait [LONG] mètres de Léo, qui en mesure 2,4 ; il s'arrête tous les [STRIDE], là où rien ne pousse derrière lui. */
private const val LONG = 26f
private const val STRIDE = LONG / 8f
private const val LEO_TALL = 2.4f

/** Jusqu'où montent les deux bandes au-dessus de ses pieds, et jusqu'où descend celle de devant. */
private const val NEAR_TOP = 3.7f
private const val FAR_TOP = 3.36f
private const val NEAR_FOOT = 2.3f

/** Au-delà de cette hauteur de ciel, en mètres, il paraîtrait vide. */
private const val HIGH_SKY = 6.5f

/** Le lointain défile moins vite que le premier plan. */
private const val FAR_SPEED = 0.4f

/** La taille d'un pays vu de loin. */
private const val DISTANT = 0.55f

/** D'un jeu au suivant, la marche de Léo. */
private const val WALK_MS = 700

/** Un pays : son ciel, du haut à l'horizon, son sol, et ses deux bandes. [tint] : la couleur des pièces de l'imagier, posée sur un pays tout gris. */
@Stable
internal class Land(val sky: List<Color>, val ground: Color, @DrawableRes val far: Int, @DrawableRes val near: Int, val tint: Color? = null)

private fun land(top: Long, horizon: Long, ground: Long, @DrawableRes far: Int, @DrawableRes near: Int) = Land(listOf(Color(top), Color(horizon)), Color(ground), far, near)

private val SPRING_LAND = land(0xFF86CCF7, 0xFFEFF9FF, 0xFFBEF195, R.drawable.pays_printemps_loin, R.drawable.pays_printemps)
private val SUMMER_LAND = land(0xFF7CC8F8, 0xFFEFF9FF, 0xFFB1EE83, R.drawable.pays_ete_loin, R.drawable.pays_ete)
private val AUTUMN_LAND = land(0xFF9CCDEB, 0xFFFCF0DC, 0xFFF5E198, R.drawable.pays_automne_loin, R.drawable.pays_automne)
private val WINTER_LAND = land(0xFF9CCBF0, 0xFFF3F8FE, 0xFFC4D9F1, R.drawable.pays_hiver_loin, R.drawable.pays_hiver)
private val BEACH = land(0xFF8FD6F8, 0xFFFFF6DC, 0xFFF6D899, R.drawable.pays_plage_loin, R.drawable.pays_plage)
private val MUSHROOMS = land(0xFFFFD3B8, 0xFFFFF5EA, 0xFFF9C6AE, R.drawable.pays_champignons_loin, R.drawable.pays_champignons)
private val JUNGLE = land(0xFF9BE0E3, 0xFFEFFCF6, 0xFFB6EFD5, R.drawable.pays_jungle_loin, R.drawable.pays_jungle)
private val LAVENDER = land(0xFFC3B8F7, 0xFFFBEFFB, 0xFFD4C5F6, R.drawable.pays_lavande_loin, R.drawable.pays_lavande)
private val ORCHARD = land(0xFFBFD9FB, 0xFFFFF0F6, 0xFFF8C5D8, R.drawable.pays_cerisiers_loin, R.drawable.pays_cerisiers)
private val SUNFLOWERS = land(0xFF97D8F5, 0xFFF8FBDD, 0xFFD8F28A, R.drawable.pays_tournesols_loin, R.drawable.pays_tournesols)
private val BALLOONS = land(0xFF8FC4F9, 0xFFEAF5FF, 0xFFACD2F5, R.drawable.pays_ballons_loin, R.drawable.pays_ballons)

/** Le sol du pays gris, avant qu'on le teinte. */
private val PLAIN_GROUND = Color(0xFFF8F8F6)

/** Le temps qu'il fait dehors ; nul, celui de l'horloge. Les captures d'écran le fixent. */
internal val LocalOutside = staticCompositionLocalOf<Outside?> { null }

/** Le pays d'une activité. La flèche verte emmène Léo se promener dans le paysage de l'accueil, à la saison du jour. */
@Composable
internal fun World.land(): Land {
    val outside = LocalOutside.current
    return remember(this, outside) { landOf(this, outside ?: Outside.at(LocalDateTime.now())) }
}

internal fun landOf(world: World, outside: Outside): Land = when (world) {
    World.HOME, World.PLAY -> when (outside.season) {
        Moment.SUMMER -> SUMMER_LAND
        Moment.AUTUMN -> AUTUMN_LAND
        Moment.WINTER -> WINTER_LAND
        else -> SPRING_LAND
    }
    World.LETTERS -> BEACH
    World.SYLLABLES -> MUSHROOMS
    World.WORDS, World.EARS -> JUNGLE
    World.HOUSE -> LAVENDER
    World.NUMBERS -> ORCHARD
    World.SLATE -> SUNFLOWERS
    World.TOYS -> BALLOONS
}

/** Une pièce de l'imagier : les mêmes collines, à la couleur de la pièce. */
@Composable
internal fun RoomColors.land(): Land = remember(this) {
    val tint = tile
    Land(listOf(tile.lit(0.10f), tile.lit(0.8f)), PLAIN_GROUND.times(tint), R.drawable.pays_doux_loin, R.drawable.pays_doux, tint)
}

private fun Color.times(other: Color) = Color(red * other.red, green * other.green, blue * other.blue)

/** Lit d'avance, hors du fil de l'écran, le pays où mène la flèche verte. */
internal fun prepareLand(outside: Outside) = landOf(World.PLAY, outside).let { Renders.land(it.far); Renders.land(it.near) }

/** Ce que le décor sait de l'écran posé dessus. */
@Stable
internal class Stage {
    /** La place de Léo : la colline passe sous ses pieds. Vide tant qu'il n'est pas là. */
    var leo by mutableStateOf(Rect.Zero)

    /** La bonne réponse, quand elle vient d'être trouvée : la fête part de là. */
    var found by mutableStateOf<Offset?>(null)
}

internal val LocalStage = staticCompositionLocalOf<Stage?> { null }

/**
 * Le chemin de la séance : d'un jeu au suivant, Léo fait quelques pas, le pays défile et les nouvelles cartes arrivent avec lui. Ensuite plus rien ne bouge,
 * l'enfant réfléchit. [side] : de quel côté arrive la suite.
 */
@Stable
internal class Walk(private val stop: Int, private val at: Animatable<Float, *>, private val stumble: State<Float>, val side: Int) {
    /** Où en est Léo, en arrêts. */
    val steps: Float get() = at.value

    /** Ce qu'il lui reste à parcourir, de 1 à 0. */
    val left: Float get() = (stop - at.value).coerceIn(0f, 1f)

    /** L'écart, en dp, de ce qui fait « non » après une erreur. */
    val wobble: Float get() = stumble.value
}

internal val LocalWalk = compositionLocalOf<Walk?> { null }

@Composable
internal fun rememberWalk(stop: Int, stumble: State<Float>): Walk {
    val animations = rememberDecorEnabled()
    val at = remember { Animatable(if (animations) stop - 1f else stop.toFloat()) }
    LaunchedEffect(stop) {
        if (!animations) {
            at.snapTo(stop.toFloat())
        } else {
            // Une séance rejouée repart du début : on ne refait pas tout le chemin à l'envers.
            if (abs(stop - at.value) > 1f) at.snapTo(stop - 1f)
            at.animateTo(stop.toFloat(), tween(WALK_MS, easing = FastOutSlowInEasing))
        }
    }
    val side = if (LocalIsTwoPane.current && LocalLeftHanded.current) -1 else 1
    return remember(stop, side) { Walk(stop, at, stumble, side) }
}

/** Ce qui arrive avec le pays : les cartes, l'ardoise, le plateau. */
@Composable
internal fun Modifier.arrives(): Modifier {
    val walk = LocalWalk.current ?: return this
    val meter = leoSize() / LEO_TALL
    return wideLayer {
        val left = walk.left
        translationX = left * STRIDE * meter.toPx() * walk.side + walk.wobble.dp.toPx()
        alpha = (1f - left * 1.5f).coerceAtLeast(0f)
    }
}

/** Léo avance en trois petits bonds, les pieds au sol à l'arrivée. */
@Composable
internal fun Modifier.walks(): Modifier {
    val walk = LocalWalk.current ?: return this
    return graphicsLayer {
        val pace = sin(walk.left * 3f * PI.toFloat())
        translationY = -abs(pace) * size.height * 0.075f
        rotationZ = pace * 3.5f * walk.side
    }
}

/** Léo a toujours la même taille d'un jeu à l'autre, au même endroit : le sol ne saute jamais. */
@Composable
internal fun leoSize(): Dp {
    val tall = LocalConfiguration.current.screenHeightDp.dp
    return if (LocalIsTwoPane.current) {
        (tall * adaptive(phone = 0.40f, tablet = 0.25f)).coerceIn(adaptive(phone = 112.dp, tablet = 168.dp), adaptive(phone = 168.dp, tablet = 230.dp))
    } else {
        (tall * adaptive(phone = 0.185f, tablet = 0.16f)).coerceIn(adaptive(phone = 96.dp, tablet = 152.dp), adaptive(phone = 168.dp, tablet = 230.dp))
    }
}

/**
 * Le pays [land] derrière l'écran, sous les pieds de Léo. [walk] : où il en est du chemin.
 * [distant] : un écran rempli de cartes, sans Léo. Le pays s'éloigne tout en haut, derrière la barre, et les cartes sont posées sur un sol uni.
 */
@Composable
internal fun LandBackdrop(land: Land, stage: Stage, walk: Walk? = null, distant: Boolean = false) {
    val density = LocalDensity.current
    val size = if (distant) leoSize() * DISTANT else leoSize()
    val bar = adaptive(phone = 86.dp, compact = 78.dp, tablet = 102.dp)
    val insets = WindowInsets.safeDrawing
    val sideways = LocalIsTwoPane.current
    val atRight = sideways && LocalLeftHanded.current
    // Son propre calque : quand le pays défile, lui seul se redessine.
    Box(
        Modifier.fillMaxSize().graphicsLayer {}.drawBehind {
            val leo = stage.leo.takeUnless { it.isEmpty } ?: with(density) {
                // Sans Léo à l'écran, le pays se tient comme s'il était là.
                val side = size.toPx()
                val top = insets.getTop(this) + bar.toPx()
                if (distant) return@with Rect(Offset((this@drawBehind.size.width - side) / 2f, top - side), Size(side, side))
                val x = if (!sideways) this@drawBehind.size.width / 2f else 24.dp.toPx() + side / 2f
                val y = if (!sideways) top else top + (this@drawBehind.size.height - top - side) / 2f
                Rect(Offset((if (atRight) this@drawBehind.size.width - x else x) - side / 2f, y), Size(side, side))
            }
            draw(land, leo, size.toPx() / LEO_TALL, walk?.steps ?: 0f, mirrored = atRight)
        },
    )
}

/** Un bout de pays et rien d'autre, avec Léo à la place [leo], pour le regarder seul. [mini] : en vignette. */
@Composable
internal fun LandView(land: Land, mini: Boolean, modifier: Modifier, leo: (Size) -> Rect, steps: () -> Float) = Canvas(modifier) {
    val at = leo(size)
    draw(land, at, at.height / LEO_TALL, steps(), mirrored = false, mini = mini)
}

/** [meter] : un mètre de Léo, à sa taille habituelle, même quand il est montré en grand. */
private fun DrawScope.draw(land: Land, leo: Rect, meter: Float, steps: Float, mirrored: Boolean, mini: Boolean = false) {
    val horizon = leo.top + leo.height * LEO_FEET
    drawRect(Brush.verticalGradient(land.sky, endY = (horizon - meter * 0.8f).coerceAtLeast(1f)))
    // Sur une grande tablette couchée, deux nuages habitent le haut du ciel ; ailleurs, les arbres l'occupent déjà.
    if (horizon > meter * HIGH_SKY) {
        val high = horizon - meter * 4.3f
        cloud(R.drawable.ciel_nuage2, across = 0.33f, at = high, width = meter * 1.9f)
        cloud(R.drawable.ciel_nuage1, across = 0.74f, at = high - meter * 0.5f, width = meter * 2.6f)
    }
    // Le sol continue jusqu'en bas, à peine plus soutenu sous les cartes.
    val foot = horizon + (NEAR_FOOT - 0.1f) * meter
    if (foot < size.height) drawRect(Brush.verticalGradient(listOf(land.ground, land.ground.deep(0.05f)), startY = foot, endY = size.height), Offset(0f, foot), Size(size.width, size.height - foot))
    scale(if (mirrored) -1f else 1f, 1f, pivot = Offset(size.width / 2f, 0f)) {
        val x = if (mirrored) size.width - leo.center.x else leo.center.x
        strip(if (mini) Renders.mini(land.far) else Renders.land(land.far), land.tint, x - steps * STRIDE * meter * FAR_SPEED, horizon - FAR_TOP * meter, meter)
        strip(if (mini) Renders.mini(land.near) else Renders.land(land.near), land.tint, x - steps * STRIDE * meter, horizon - NEAR_TOP * meter, meter)
    }
}

private fun DrawScope.cloud(@DrawableRes res: Int, across: Float, at: Float, width: Float) {
    val image = Renders[res]
    val height = width * image.height / image.width
    render(image, size.width * across - width / 2f, at - height / 2f, width, height, alpha = 0.9f)
}

/** Une bande qui boucle, son début en [start]. Tombée sur des pixels entiers, elle n'a pas de couture. */
private fun DrawScope.strip(image: ImageBitmap, tint: Color?, start: Float, top: Float, meter: Float) {
    val width = (LONG * meter).roundToInt()
    if (width <= 0) return
    val height = width * image.height / image.width.toFloat()
    var x = start.roundToInt() - (floor(start / width).toInt() + 1) * width
    while (x < size.width) {
        if (x + width > 0) render(image, x.toFloat(), top, width.toFloat(), height, filter = tint?.let { ColorFilter.tint(it, BlendMode.Modulate) })
        x += width
    }
}
