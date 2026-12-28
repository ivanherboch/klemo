package com.ivanherboch.klemo.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import com.ivanherboch.klemo.R
import com.ivanherboch.klemo.content.Moment
import java.time.LocalDateTime
import kotlin.math.roundToInt

/** Ce que l'enfant voit aussi par la fenêtre : la saison, le jour ou la nuit. Rien à débloquer, rien n'est enregistré. */
@Immutable
data class Outside(val season: Moment, val night: Boolean = false) {
    companion object {
        fun at(now: LocalDateTime) = Outside(
            season = when (now.monthValue) {
                in 3..5 -> Moment.SPRING
                in 6..8 -> Moment.SUMMER
                in 9..11 -> Moment.AUTUMN
                else -> Moment.WINTER
            },
            night = now.hour !in 7..19,
        )
    }
}

// Les paysages sont modelés en 3D autour de Léo (scripts/dessins/decor.py), le ciel restant transparent. Dans l'image : la place de ses pieds et sa taille.
private const val FEET_ACROSS = 0.3488f
private const val FEET_DOWN = 0.4719f
private const val LEO_IN_LANDSCAPE = 2.4f / 8.6f

/** Où Léo pose les pieds, en part de sa hauteur. */
internal const val LEO_FEET = 0.965f

/** Un nuage met ce temps à traverser son bout de ciel, puis il revient. */
private const val DRIFT_MS = 24_000

@DrawableRes
internal fun landscapeOf(outside: Outside): Int = when (outside.season) {
    Moment.SUMMER -> if (outside.night) R.drawable.decor_ete_nuit else R.drawable.decor_ete_jour
    Moment.AUTUMN -> if (outside.night) R.drawable.decor_automne_nuit else R.drawable.decor_automne_jour
    Moment.WINTER -> if (outside.night) R.drawable.decor_hiver_nuit else R.drawable.decor_hiver_jour
    else -> if (outside.night) R.drawable.decor_printemps_nuit else R.drawable.decor_printemps_jour
}

/** Le ciel, en haut puis à l'horizon. */
private fun skyOf(outside: Outside): List<Color> = when {
    outside.night -> listOf(Color(0xFF1F2A60), Color(0xFF4A5AA0), Color(0xFF8490CC))
    outside.season == Moment.AUTUMN -> listOf(Color(0xFF9CCDEB), Color(0xFFD5E9F0), Color(0xFFFCF0DC))
    outside.season == Moment.WINTER -> listOf(Color(0xFF9CCBF0), Color(0xFFCFE5F8), Color(0xFFF3F8FE))
    else -> listOf(Color(0xFF86CCF7), Color(0xFFC4E7FC), Color(0xFFF1FAFF))
}

/** Lit d'avance, hors du fil de l'écran, le paysage que l'accueil va montrer. */
internal fun prepareOutside(outside: Outside = Outside.at(LocalDateTime.now())) {
    Renders.landscape(landscapeOf(outside))
    prepareLand(outside)
    for (res in if (outside.night) listOf(R.drawable.ciel_lune, R.drawable.ciel_etoile) else listOf(R.drawable.ciel_soleil, R.drawable.ciel_nuage1, R.drawable.ciel_nuage2)) Renders[res]
}

/**
 * Le paysage derrière l'accueil, à l'échelle de Léo : [leo] est la place qu'il occupe, et la colline passe sous ses pieds, quel que soit l'écran.
 * Pour un gaucher, sur un écran large, Léo se tient à droite de sa flèche : le paysage se retourne avec lui. [mini] : en vignette.
 */
@Composable
internal fun Scenery(outside: Outside, mini: Boolean = false, leo: () -> Rect) = Box(Modifier.fillMaxSize()) {
    Box(Modifier.fillMaxSize().sky(outside, leo))
    if (!outside.night) {
        val time = rememberCalmTime()
        // De part et d'autre du soleil, et jamais loin de leur place.
        for ((res, across, down, width) in CLOUDS) {
            Render(
                res,
                Modifier
                    .placed { screen -> Heaven(screen, leo()).cloud(across, down, width) }
                    .graphicsLayer {
                        translationX = ((time?.value?.plus((across * DRIFT_MS).toLong())?.sway(DRIFT_MS) ?: 0.5f) - 0.5f) * size.width * 0.45f
                    },
            )
        }
    }
    Box(Modifier.fillMaxSize().drawBehind { ground(outside, leo(), mini) })
}

private class Cloud(@DrawableRes val res: Int, val across: Float, val down: Float, val width: Float) {
    operator fun component1() = res
    operator fun component2() = across
    operator fun component3() = down
    operator fun component4() = width
}

private val CLOUDS = listOf(Cloud(R.drawable.ciel_nuage2, 0.24f, -0.12f, 1.05f), Cloud(R.drawable.ciel_nuage1, 0.66f, 0.34f, 1.45f))

/** Où vont les choses du ciel : au-dessus des arbres, et sous la barre du haut quand il y a la place. Tout se mesure en mètres de Léo, qui en fait 2,4. */
private class Heaven(private val screen: Size, stage: Rect) {
    val meter = stage.height / 2.4f
    val horizon = stage.top + stage.height * LEO_FEET
    private val wide = screen.width > screen.height
    val middle = if (wide) maxOf(horizon - meter * 3.2f, meter * 0.62f) else minOf(horizon * 0.32f, horizon - meter * 2.55f)

    /** Le soleil ou la lune, en part de la largeur : sur un écran large, au-dessus des bois plutôt que derrière la maison. */
    val light = if (!wide) 0.84f else if (isMirrored(stage, screen)) 0.28f else 0.72f

    fun cloud(across: Float, down: Float, width: Float) =
        Rect(Offset(screen.width * across - meter * width / 2f, middle + meter * (down - width * 0.28f)), Size(meter * width, meter * width * 0.57f))
}

/** L'arbre à droite et la maison à gauche, quand Léo se tient à droite de sa flèche. */
private fun isMirrored(stage: Rect, screen: Size) = stage.center.x > screen.width * 0.55f

/** Mesure et pose un dessin dans le rectangle [place], calculé d'après la taille de l'écran. */
private fun Modifier.placed(place: (Size) -> Rect): Modifier = layout { measurable, constraints ->
    val at = place(Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()))
    val placeable = measurable.measure(Constraints.fixed(at.width.roundToInt().coerceAtLeast(0), at.height.roundToInt().coerceAtLeast(0)))
    layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(at.left.roundToInt(), at.top.roundToInt()) }
}

/** Le ciel, avec son soleil, ou sa lune et ses étoiles. */
private fun Modifier.sky(outside: Outside, leo: () -> Rect): Modifier = drawWithCache {
    val at = Heaven(size, leo())
    val air = Brush.verticalGradient(skyOf(outside), endY = (at.horizon - at.meter).coerceAtLeast(1f))
    val light = Offset(size.width * at.light, at.middle)
    val glow = if (outside.night) Color(0xFFFFF0C4) else Color(0xFFFFF3C2)
    val halo = Brush.radialGradient(listOf(glow.copy(alpha = if (outside.night) 0.38f else 0.75f), glow.copy(alpha = 0f)), light, (at.meter * 1.05f).coerceAtLeast(1f))
    onDrawBehind {
        drawRect(air)
        if (at.meter <= 0f) return@onDrawBehind
        if (outside.night) {
            for ((x, y, side) in STARS) {
                val star = at.meter * side
                render(Renders[R.drawable.ciel_etoile], size.width * x - star / 2f, at.middle + at.meter * y - star / 2f, star, star, alpha = 0.9f)
            }
        }
        drawCircle(halo, at.meter * 1.05f, light)
        val side = at.meter * if (outside.night) 0.72f else 1.15f
        render(Renders[if (outside.night) R.drawable.ciel_lune else R.drawable.ciel_soleil], light.x - side / 2f, light.y - side / 2f, side, side)
    }
}

/** Les étoiles, en part de la largeur de l'écran, puis en mètres de Léo autour de la hauteur de la lune. */
private val STARS = listOf(
    Triple(0.06f, 0.10f, 0.15f), Triple(0.17f, -0.32f, 0.10f), Triple(0.30f, 0.18f, 0.11f), Triple(0.42f, -0.14f, 0.16f),
    Triple(0.55f, 0.30f, 0.10f), Triple(0.64f, -0.22f, 0.12f), Triple(0.73f, 0.16f, 0.09f), Triple(0.96f, -0.36f, 0.12f), Triple(0.95f, 0.42f, 0.09f),
)

/** La prairie, l'arbre, la forêt et la maison. */
private fun DrawScope.ground(outside: Outside, stage: Rect, mini: Boolean) {
    if (stage.isEmpty) return
    val image = landscapeOf(outside).let { if (mini) Renders.mini(it) else Renders.landscape(it) }
    val at = landscapeIn(size, stage, image.width / image.height.toFloat())
    scale(if (isMirrored(stage, size)) -1f else 1f, 1f, pivot = at.center) { render(image, at.left, at.top, at.width, at.height) }
}

/**
 * Où poser l'image du paysage, [ratio] fois plus large que haute, pour que Léo ait les pieds dans l'herbe.
 * Elle est à son échelle, et grandit au besoin : elle va toujours jusqu'aux bords et jusqu'en bas de l'écran.
 */
internal fun landscapeIn(screen: Size, stage: Rect, ratio: Float): Rect {
    val feet = Offset(stage.center.x, stage.top + stage.height * LEO_FEET)
    val across = if (isMirrored(stage, screen)) 1f - FEET_ACROSS else FEET_ACROSS
    val width = maxOf(
        stage.width / LEO_IN_LANDSCAPE,
        feet.x / across,
        (screen.width - feet.x) / (1f - across),
        (screen.height - feet.y) / (1f - FEET_DOWN) * ratio,
    )
    return Rect(Offset(feet.x - width * across, feet.y - width / ratio * FEET_DOWN), Size(width, width / ratio))
}
