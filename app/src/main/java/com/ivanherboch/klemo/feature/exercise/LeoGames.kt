package com.ivanherboch.klemo.feature.exercise

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.Face
import com.ivanherboch.klemo.content.LeoPart
import com.ivanherboch.klemo.ui.FaceArt
import com.ivanherboch.klemo.ui.LeoMascot
import com.ivanherboch.klemo.ui.LeoMood
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.ToyKey
import com.ivanherboch.klemo.ui.adaptive
import com.ivanherboch.klemo.ui.rememberAnimationsEnabled

/** Un rond à toucher sur Léo, dans son repère de 240 × 240 (voir `drawLeo`). */
internal class Spot(val x: Float, val y: Float, val radius: Float) {
    fun distanceTo(at: Offset) = (Offset(x, y) - at).getDistance()
}

/** Où se touche chaque partie de Léo. Deux parties ne se recouvrent jamais. */
internal val LEO_SPOTS: Map<LeoPart, List<Spot>> = mapOf(
    LeoPart.EARS to listOf(Spot(74f, 42f, 26f), Spot(166f, 42f, 26f)),
    LeoPart.EYES to listOf(Spot(87f, 98f, 16f), Spot(153f, 98f, 16f)),
    LeoPart.NOSE to listOf(Spot(120f, 117f, 12f)),
    LeoPart.MOUTH to listOf(Spot(120f, 139f, 10f)),
    LeoPart.BELLY to listOf(Spot(120f, 192f, 25f)),
    LeoPart.CHEEKS to listOf(Spot(68f, 124f, 15f), Spot(172f, 124f, 15f)),
    LeoPart.PAWS to listOf(Spot(99f, 224f, 13f), Spot(141f, 224f, 13f), Spot(78f, 187f, 12f), Spot(162f, 187f, 12f)),
)

private const val LEO_SIDE = 240f

/** Un petit doigt vise le nez et touche la joue : la partie demandée se prend de plus loin que les autres. */
private const val KIND = 1.7f
private const val FAIR = 1.15f

/** La partie touchée en [at] ; nulle à côté de Léo ou entre deux parties, où ce n'est pas une erreur. */
internal fun leoPartAt(at: Offset, asked: LeoPart): LeoPart? {
    fun near(part: LeoPart) = LEO_SPOTS.getValue(part).minOf { it.distanceTo(at) / it.radius }
    // Le doigt posé en plein sur une autre partie l'a vraiment choisie.
    LeoPart.entries.firstOrNull { it != asked && near(it) <= 0.75f && near(it) < near(asked) }?.let { return it }
    if (near(asked) <= KIND) return asked
    return LeoPart.entries.minBy(::near).takeIf { near(it) <= FAIR }
}

/** « Où sont mes oreilles ? Montre-moi ! » : Léo est l'image, et ce sont ses vraies oreilles qu'on touche. Après deux erreurs, deux ronds restent. */
@Composable
internal fun TouchLeoLayout(ex: Exercise.TouchLeo, mood: LeoMood, session: ExerciseSessionState, onChoice: (String) -> Unit, modifier: Modifier = Modifier) {
    val c = LocalKlemo.current
    val open = LocalAnswersOpen.current
    val canTouch by rememberUpdatedState(open)
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val side = min(min(maxWidth, maxHeight), 620.dp)
        val rings = when {
            session.isSettled -> listOf(ex.part)
            session.eliminatedIds.isNotEmpty() -> LeoPart.entries.filter { it.name !in session.eliminatedIds }
            else -> emptyList()
        }
        Box(
            Modifier.size(side).pointerInput(ex) {
                detectTapGestures(onPress = { at -> if (canTouch) leoPartAt(at * (LEO_SIDE / size.width), ex.part)?.let { onChoice(it.name) } })
            },
        ) {
            // À la réussite, il garde les yeux ouverts : on revoit ce qu'on a trouvé.
            LeoMascot(mood = if (mood == LeoMood.CELEBRATING && ex.part in FACE) LeoMood.IDLE else mood, size = side)
            Box(
                Modifier.fillMaxSize().drawBehind {
                    val unit = size.width / LEO_SIDE
                    for (part in rings) for (spot in LEO_SPOTS.getValue(part)) {
                        val radius = maxOf(spot.radius, 13f) * 1.12f * unit
                        val center = Offset(spot.x, spot.y) * unit
                        drawCircle(Color.White, radius, center, style = Stroke(6.5f * unit))
                        drawCircle(if (session.isSettled) c.green else c.select, radius, center, style = Stroke(4f * unit))
                    }
                },
            )
            for (part in LeoPart.entries) for ((index, spot) in LEO_SPOTS.getValue(part).withIndex()) {
                val unit = side / LEO_SIDE
                Box(
                    Modifier.offset(unit * (spot.x - spot.radius), unit * (spot.y - spot.radius)).size(unit * (spot.radius * 2f)).semantics {
                        contentDescription = "Léo : ${part.spoken}" + if (index > 0) " (${index + 1})" else ""
                        role = Role.Button
                        if (open) onClick { onChoice(part.name); true }
                    },
                )
            }
        }
    }
}

private val FACE = setOf(LeoPart.EYES, LeoPart.NOSE, LeoPart.MOUTH, LeoPart.CHEEKS)

/** Un album de Léo : une grande page à la fois. Toucher l'image la fait raconter encore ; la flèche verte la tourne. */
@Composable
internal fun AlbumLayout(ex: Exercise.Album, mood: LeoMood, page: Int, onListen: () -> Unit, modifier: Modifier = Modifier) = PictureStage(mood, onListen, modifier) { m ->
    val animations = rememberAnimationsEnabled()
    val turn = remember(ex.id, page) { Animatable(if (animations && page > 0) 0f else 1f) }
    LaunchedEffect(ex.id, page) { turn.animateTo(1f, tween(420)) }
    Box(m, contentAlignment = Alignment.Center) {
        ToyKey(
            contentDescription = "Page ${page + 1} : ${ex.book.told[page]} Touche pour réécouter",
            onClick = onListen,
            enabled = LocalAnswersOpen.current,
            contentPadding = 0.dp,
            modifier = Modifier
                .widthIn(max = adaptive(phone = 480.dp, tablet = 680.dp))
                .aspectRatio(1f, matchHeightConstraintsFirst = LocalIsTwoPane.current)
                .graphicsLayer {
                    // La page se rabat sur la précédente, reliée à gauche comme un vrai livre.
                    transformOrigin = TransformOrigin(0f, 0.5f)
                    cameraDistance = 14f * density
                    rotationY = -70f * (1f - turn.value)
                    alpha = (turn.value * 2f).coerceAtMost(1f)
                },
        ) { FaceArt(Face.Page(ex.book, page), Modifier.fillMaxSize().padding(adaptive(phone = 10.dp, tablet = 16.dp))) }
    }
}
