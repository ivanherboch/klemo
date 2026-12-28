package com.ivanherboch.klemo.feature.exercise

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.ivanherboch.klemo.content.Board
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.Place
import com.ivanherboch.klemo.content.SessionEngine
import com.ivanherboch.klemo.ui.BoardBack
import com.ivanherboch.klemo.ui.BoardFront
import com.ivanherboch.klemo.ui.HAND_TIP_Y
import com.ivanherboch.klemo.ui.HandHint
import com.ivanherboch.klemo.ui.LocalFeedback
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.LocalLeftHanded
import com.ivanherboch.klemo.ui.PieceArt
import com.ivanherboch.klemo.ui.adaptive
import com.ivanherboch.klemo.ui.card
import com.ivanherboch.klemo.ui.dashedSlot
import com.ivanherboch.klemo.ui.handTipX
import com.ivanherboch.klemo.ui.rememberAnimationsEnabled
import com.ivanherboch.klemo.ui.rememberIdle

/** Silence devant le plateau avant que la main ne montre le geste, puis le chemin d'une pièce qui résiste. */
private const val SHOW_GESTURE_MS = 3_000L
private const val SHOW_WAY_MS = 900L

/** Après autant d'essais, on ne montre plus seulement le geste : la bonne place s'éclaire. */
private const val HELP_AFTER = 2

/** Le temps que met Léo à poser une pièce à la place de l'enfant. */
private const val LEO_MOVES_MS = 1_000

/**
 * Prendre une pièce et la poser : tous les jeux de mains, du plateau à formes à l'assiette de Léo.
 * - La pièce suit le doigt dès qu'il la touche ; lâchée près de sa place, elle s'y met ; lâchée ailleurs, elle revient sans que ce soit une erreur.
 * - Qui ne sait pas encore glisser touche la pièce, puis sa place ; dans le train, sur le collier et pour donner, un seul appui suffit : c'est la pièce touchée qui part, jamais une autre.
 * - Dans l'assiette, une pièce touchée, ou portée dehors, revient sur l'étagère ([onTaken]).
 * - Une main ou une paume posée à côté ne gêne pas : on suit le doigt qui tient la pièce.
 * - La main montre le geste si l'enfant hésite, et le chemin après deux erreurs. Après quatre, Léo pose la pièce lui-même ([SessionEngine.place]).
 */
@Composable
internal fun ArrangeLayout(
    ex: Exercise.Arrange,
    session: ExerciseSessionState,
    onListen: () -> Unit,
    onPlaced: (piece: Int, spot: Int) -> Unit,
    onTaken: (piece: Int) -> Unit,
    modifier: Modifier = Modifier,
) = PictureStage(onListen, modifier) { m ->
    Box(m, contentAlignment = Alignment.Center) {
        BoxWithConstraints(Modifier.widthIn(max = adaptive(phone = 640.dp, tablet = if (LocalIsTwoPane.current) 980.dp else 660.dp)).fillMaxSize()) {
            val density = LocalDensity.current
            val sideways = LocalIsTwoPane.current
            val gap = with(density) { adaptive(phone = 16.dp, compact = 12.dp, tablet = 28.dp).toPx() }
            val area = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
            val leftHanded = LocalLeftHanded.current
            val top = remember(ex, area, sideways, gap, leftHanded) { Tabletop(ex, area, sideways, gap, leftHanded) }
            Table(ex, top, session, onPlaced, onTaken)
        }
    }
}

/** Où sont les pièces en ce moment, sous le doigt ou en train de rentrer chez elles. */
@Stable
private class Pieces(top: Tabletop) {
    val at = top.waiting.map { mutableStateOf(it) }
    var held by mutableIntStateOf(NONE)

    /** Touchée sans être déplacée : elle attend qu'on montre où la poser. */
    var chosen by mutableIntStateOf(if (at.size == 1) 0 else NONE)

    /** La dernière qui s'est trompée de place. */
    var stuck by mutableIntStateOf(NONE)

    companion object {
        const val NONE = -1
    }
}

@Composable
private fun Table(ex: Exercise.Arrange, top: Tabletop, session: ExerciseSessionState, onPlaced: (Int, Int) -> Unit, onTaken: (Int) -> Unit) {
    val c = LocalKlemo.current
    val fb = LocalFeedback.current
    val density = LocalDensity.current
    val open = LocalAnswersOpen.current && !session.isSettled
    val placed = session.placed
    val pieces = remember(ex, top) { Pieces(top) }
    // Un doigt qui a moins bougé a seulement touché la pièce : la même tolérance que partout chez l'enfant.
    val slop = LocalViewConfiguration.current.touchSlop
    val canTake by rememberUpdatedState(open)
    val nowPlaced by rememberUpdatedState(placed)

    LaunchedEffect(placed.size) { if (placed.isNotEmpty() && !session.isSettled) fb?.key() }

    fun put(piece: Int, spot: Int) {
        if (!ex.accepts(piece, spot, nowPlaced)) pieces.stuck = piece
        pieces.chosen = if (ex.pieces.size == 1) 0 else Pieces.NONE
        onPlaced(piece, spot)
    }

    fun touchPiece(piece: Int) {
        val spot = if (ex.board.goesOnItsOwn) (0 until ex.board.spots).firstOrNull { ex.isFree(it, nowPlaced) } else null
        if (spot != null) put(piece, spot) else pieces.chosen = piece
    }

    fun touchBoard(at: Offset) {
        val piece = pieces.chosen.takeIf { it != Pieces.NONE && it !in nowPlaced } ?: return
        top.spotUnder(at, piece, nowPlaced)?.let { put(piece, it) }
    }

    fun takeBack(piece: Int) {
        pieces.chosen = Pieces.NONE
        onTaken(piece)
    }

    fun drop(piece: Int, tapped: Boolean) {
        val at = pieces.at[piece].value.center
        pieces.held = Pieces.NONE
        when {
            piece in nowPlaced -> if (tapped || !top.board.contains(at)) takeBack(piece)
            tapped -> touchPiece(piece)
            else -> top.spotUnder(at, piece, nowPlaced)?.let { put(piece, it) }
        }
    }

    val guide = way(ex, session, pieces.stuck)
    Box(
        Modifier.fillMaxSize().pointerInput(ex, top) {
            followFinger(
                canTake = { canTake },
                slop = slop,
                pieceAt = { top.pieceAt(it, nowPlaced) ?: top.givenAt(it, nowPlaced) },
                onHeld = { piece, at ->
                    pieces.held = piece
                    pieces.chosen = piece
                    pieces.at[piece].value = around(at, top.heldSize(piece))
                },
                onDropped = ::drop,
                onLost = { pieces.held = Pieces.NONE },
                onTapElsewhere = ::touchBoard,
            )
        },
    ) {
        // Des objets à donner attendent sur du papier blanc, où leurs photos se fondent. Une fois tout posé, l'étagère vide s'en va, sauf si l'on peut encore y reposer quelque chose.
        val shelf by animateFloatAsState(if (placed.size == ex.pieces.size && !ex.board.isHandedOver) 0f else 1f, label = "shelf")
        Box(Modifier.at(top.tray, density).graphicsLayer { alpha = shelf }.then(if (ex.board is Board.Plate || ex.board is Board.Share) Modifier.card() else Modifier.card(Color.White.copy(alpha = 0.8f), depth = 0.dp)))
        BoardBack(ex, top.plan, next = placed.size.takeIf { ex.board is Board.Thread && !session.isSettled }, Modifier.at(top.board, density))
        BoardFront(ex, top.plan, placed.values, done = session.isSettled, Modifier.at(top.board, density).zIndex(2f))

        if (open && guide != null) {
            val spot = top.spots[guide.second]
            Box(Modifier.at(spot, density).zIndex(2.5f).dashedSlot(c.select, corner = 22.dp, width = 5.dp))
        }
        for (spot in top.spots.indices) if (open && pieces.chosen != Pieces.NONE && ex.isFree(spot, placed)) {
            Box(
                Modifier.at(top.spots[spot], density).semantics {
                    contentDescription = "Poser ici, place ${spot + 1}"
                    role = Role.Button
                    onClick { touchBoard(top.spots[spot].center); true }
                },
            )
        }
        for (piece in ex.pieces.indices) {
            val spot = placed[piece]
            val held = pieces.held == piece
            val before = spot?.let { placed.entries.takeWhile { it.key != piece }.count { it.value == spot } } ?: 0
            val target = if (spot != null) top.landing(spot, before) else top.waiting[piece]
            PieceBox(
                ex = ex,
                piece = piece,
                position = { pieces.at[piece].value },
                onMove = { pieces.at[piece].value = it },
                target = target,
                held = held,
                biggest = top.heldSize(piece),
                gently = session.placedByLeo,
                ready = open || held || spot != null,
                modifier = Modifier.zIndex(
                    when {
                        held -> 5f
                        spot == null -> 3f
                        else -> levelOf(ex, spot)
                    },
                ),
            )
            if (spot == null) {
                val cell = top.homes[piece]
                Box(
                    Modifier.at(cell, density).zIndex(3.5f).then(if (pieces.chosen == piece && ex.pieces.size > 1 && !held && open) Modifier.dashedSlot(c.select, corner = 22.dp) else Modifier).semantics {
                        contentDescription = when (val board = ex.board) {
                            is Board.Plate -> "Donner ${board.thing.one}"
                            is Board.Cup -> "Cacher ${board.thing.one}"
                            else -> "Pièce ${piece + 1}" + ex.pieces[piece].said.takeIf { it.isNotEmpty() }?.let { " : $it" }.orEmpty()
                        }
                        role = Role.Button
                        if (open) onClick { touchPiece(piece); true }
                    },
                )
            } else if (ex.board.isHandedOver && open) {
                Box(
                    Modifier.at(target, density).zIndex(3.5f).semantics {
                        contentDescription = "Reprendre ${ex.board.counted?.one}"
                        role = Role.Button
                        onClick { takeBack(piece); true }
                    },
                )
            }
        }
        Hand(ex, top, session, guide, pieces, open, density)
    }
}

/** À quelle hauteur se pose une pièce : entre le fond et le devant du plateau (2). Celles d'une image se recouvrent dans l'ordre où on la dessine. */
private fun levelOf(ex: Exercise.Arrange, spot: Int): Float = when (val board = ex.board) {
    is Board.Picture -> 1f + spot * 0.01f
    is Board.Around -> if (board.places[spot] == Place.IN_FRONT) 2.2f else 1f
    else -> 1f
}

/** Après deux erreurs : la pièce à prendre, et sa place. */
private fun way(ex: Exercise.Arrange, session: ExerciseSessionState, stuck: Int): Pair<Int, Int>? {
    if (session.isSettled || session.attemptsOnCurrent < HELP_AFTER) return null
    return if (stuck in ex.pieces.indices || ex.board is Board.Thread) ex.wayFor(stuck, session.placed) else null
}

/** Une pièce, dessinée une fois pour toutes à sa plus grande taille : bouger ne redessine rien. */
@Composable
private fun PieceBox(
    ex: Exercise.Arrange,
    piece: Int,
    position: () -> Rect,
    onMove: (Rect) -> Unit,
    target: Rect,
    held: Boolean,
    biggest: Size,
    /** Léo aide : ce qui va loin y va doucement, pour qu'on ait le temps de voir où. */
    gently: Boolean,
    ready: Boolean,
    modifier: Modifier,
) {
    val animations = rememberAnimationsEnabled()
    LaunchedEffect(target, held) {
        if (held) return@LaunchedEffect
        if (animations && position() != target) {
            val far = (position().center - target.center).getDistance() > biggest.maxDimension
            animate(Rect.VectorConverter, position(), target, animationSpec = if (gently && far) tween(LEO_MOVES_MS) else spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow)) { value, _ -> onMove(value) }
        } else {
            onMove(target)
        }
    }
    val density = LocalDensity.current
    Box(
        modifier
            .graphicsLayer {
                val now = position()
                transformOrigin = TransformOrigin(0f, 0f)
                translationX = now.left
                translationY = now.top
                scaleX = now.width / biggest.width
                scaleY = now.height / biggest.height
            }
            .size(with(density) { biggest.width.toDp() }, with(density) { biggest.height.toDp() })
            .answer(ready),
    ) { PieceArt(ex, piece, Modifier.fillMaxSize()) }
}

/** La main : d'abord le geste, de l'étagère vers le plateau, sans dire où ; puis, après deux erreurs, le vrai chemin. Dans l'assiette, une fois le geste compris, elle ne dit pas d'en mettre encore. */
@Composable
private fun Hand(ex: Exercise.Arrange, top: Tabletop, session: ExerciseSessionState, guide: Pair<Int, Int>?, pieces: Pieces, enabled: Boolean, density: Density) {
    val still = Triple(ex.id, session.placed.size, session.attemptsOnCurrent) to pieces.held
    val show = rememberIdle(still, if (guide != null) SHOW_WAY_MS else SHOW_GESTURE_MS, enabled = enabled && !LocalLeoSpeaks.current && pieces.held == Pieces.NONE)
    if (!show || ex.board.isHandedOver && session.placed.isNotEmpty()) return
    val piece = guide?.first ?: ex.pieces.indices.firstOrNull { it !in session.placed } ?: return
    val from = top.waiting[piece].center
    val to = guide?.let { top.spots[it.second].center } ?: (from + (top.board.center - from) * 0.45f)
    val size = adaptive(phone = 72.dp, tablet = 100.dp)
    with(density) {
        // Le bout de l'index part du milieu de la pièce.
        HandHint(
            Modifier.offset(from.x.toDp() - size * handTipX(LocalLeftHanded.current), from.y.toDp() - size * HAND_TIP_Y).zIndex(6f),
            size = size,
            travel = (to.x - from.x).toDp(),
            travelDown = (to.y - from.y).toDp(),
        )
    }
}

private fun around(at: Offset, size: Size) = Rect(at - Offset(size.width / 2f, size.height / 2f), size)

private fun Modifier.at(rect: Rect, density: Density) = with(density) { offset(rect.left.toDp(), rect.top.toDp()).size(rect.width.toDp(), rect.height.toDp()) }

/** Suit le doigt qui a pris une pièce, et lui seul : les autres, posés à côté, ne comptent pas. */
private suspend fun PointerInputScope.followFinger(
    canTake: () -> Boolean,
    slop: Float,
    pieceAt: (Offset) -> Int?,
    onHeld: (piece: Int, at: Offset) -> Unit,
    onDropped: (piece: Int, tapped: Boolean) -> Unit,
    onLost: () -> Unit,
    onTapElsewhere: (Offset) -> Unit,
) = awaitPointerEventScope {
    var finger: PointerId? = null
    var piece = 0
    var start = Offset.Zero
    var moved = false
    try {
        while (true) {
            for (change in awaitPointerEvent().changes) {
                when {
                    finger == null && change.changedToDown() && canTake() -> {
                        val taken = pieceAt(change.position)
                        if (taken == null) {
                            onTapElsewhere(change.position)
                        } else {
                            finger = change.id
                            piece = taken
                            start = change.position
                            moved = false
                            onHeld(piece, change.position)
                        }
                    }
                    change.id == finger -> {
                        moved = moved || (change.position - start).getDistance() > slop
                        onHeld(piece, change.position)
                        if (!change.pressed) {
                            finger = null
                            onDropped(piece, !moved)
                        }
                    }
                }
                change.consume()
            }
        }
    } finally {
        // Le geste est interrompu (appel, retour à l'accueil) : la pièce rentre chez elle.
        if (finger != null) onLost()
    }
}
