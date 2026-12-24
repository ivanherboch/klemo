package com.ivanherboch.klemo.feature.exercise

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.WordEntry
import com.ivanherboch.klemo.content.photo
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.ui.CheckBadge
import com.ivanherboch.klemo.ui.KEY_DEPTH
import com.ivanherboch.klemo.ui.KlemoPeachBg
import com.ivanherboch.klemo.ui.KlemoSuccessBg
import com.ivanherboch.klemo.ui.KlemoSuccessInk
import com.ivanherboch.klemo.ui.LearningText
import com.ivanherboch.klemo.ui.LeoMascot
import com.ivanherboch.klemo.ui.LeoMood
import com.ivanherboch.klemo.ui.LocalFeedback
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.Picture
import com.ivanherboch.klemo.ui.PillShape
import com.ivanherboch.klemo.ui.SpeakerBadge
import com.ivanherboch.klemo.ui.SyllableWordDisplay
import com.ivanherboch.klemo.ui.adaptive
import com.ivanherboch.klemo.ui.card
import com.ivanherboch.klemo.ui.dashedSlot
import com.ivanherboch.klemo.ui.rememberAnimationsEnabled
import com.ivanherboch.klemo.ui.rememberFlash
import com.ivanherboch.klemo.ui.squish
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.map

/** Un petit glissement de tuile (doigt qui tremble) compte comme un appui. */
private val TILE_TAP_SLACK = 56.dp

/** Tuile tirée vers le haut d'au moins cette distance : elle rejoint la première case libre. */
private val TILE_DROP_DISTANCE = 48.dp

/** Temps pendant lequel les morceaux mal placés restent visibles, en orange, avant de revenir dans la réserve. */
private const val WRONG_TILES_MS = 700L

private const val TAPPED_SYLLABLE_MS = 700L

/**
 * Assemblage d'une syllabe ([word] nul) ou d'un mot à partir de tuiles : image ou Léo à écouter,
 * cases à remplir de gauche à droite, réserve de tuiles.
 */
@Composable
internal fun BuildLayout(
    mood: LeoMood,
    word: WordEntry?,
    expected: List<String>,
    pool: List<String>,
    session: ExerciseSessionState,
    style: LetterStyle,
    onListen: () -> Unit,
    onTileTap: (String) -> Unit,
    onRemoveSlot: (Int) -> Unit,
    onPlayWordSyllable: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val wrongTiles = rememberWrongTiles(session)
    val placed = wrongTiles ?: session.assembledTiles

    val media: @Composable () -> Unit = {
        val picture = word?.photo
        if (picture != null) {
            WordPictureCard(picture, onListen)
        } else {
            LeoMascot(mood = mood, size = adaptive(phone = 124.dp, compact = 112.dp, tablet = 168.dp), onClick = onListen)
        }
    }
    val assembly: @Composable () -> Unit = {
        AssemblySlots(
            count = expected.size,
            placed = placed,
            solved = session.isSettled,
            showingWrong = wrongTiles != null,
            wholeWord = word != null,
            style = style,
            onRemove = onRemoveSlot,
        )
        if (session.isSettled && word != null) {
            BuiltWordCard(word, style, key = session.index, onPlaySyllable = { onPlayWordSyllable(word.id, it) })
        } else {
            TileTray(pool, placed, session, wholeWord = word != null, style = style, onTileTap = onTileTap)
        }
    }

    if (LocalIsTwoPane.current) {
        Row(
            modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(adaptive(phone = 20.dp, tablet = 28.dp)),
        ) {
            Box(Modifier.weight(0.75f), contentAlignment = Alignment.Center) { media() }
            Column(
                Modifier.weight(1.25f).fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(adaptive(phone = 26.dp, compact = 16.dp, tablet = 32.dp), Alignment.CenterVertically),
            ) {
                assembly()
            }
        }
    } else {
        Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceEvenly) {
            media()
            assembly()
        }
    }
}

/** Morceaux du dernier essai manqué, le temps que l'enfant voie son erreur ; nul le reste du temps. */
@Composable
private fun rememberWrongTiles(session: ExerciseSessionState): List<String>? {
    var showing by remember(session.index, session.attemptsOnCurrent) { mutableStateOf(false) }
    LaunchedEffect(session.index, session.attemptsOnCurrent, session.feedback) {
        showing = session.isMistake && session.lastWrongTiles.isNotEmpty()
        if (showing) {
            delay(WRONG_TILES_MS)
            showing = false
        }
    }
    return session.lastWrongTiles.takeIf { showing }
}

/** Image du mot à construire ou à retrouver : la toucher fait réécouter le mot. */
@Composable
internal fun WordPictureCard(@DrawableRes picture: Int, onListen: () -> Unit) {
    val fb = LocalFeedback.current
    Box(
        Modifier
            .size(adaptive(phone = if (LocalIsTwoPane.current) 208.dp else 184.dp, compact = 156.dp, tablet = 256.dp))
            .card()
            .clickable(enabled = LocalAnswersOpen.current, role = Role.Button) {
                fb?.key()
                onListen()
            }
            .semantics { contentDescription = "Touche pour réécouter le mot" }
            .padding(10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Picture(picture, Modifier.fillMaxSize(0.90f))
        SpeakerBadge(
            size = adaptive(phone = 36.dp, tablet = 44.dp),
            iconSize = adaptive(phone = 20.dp, tablet = 24.dp),
            modifier = Modifier.align(Alignment.TopEnd),
        )
    }
}

/** Cases à remplir de gauche à droite ; toucher une case remplie rend sa tuile. */
@Composable
private fun AssemblySlots(
    count: Int,
    placed: List<String>,
    solved: Boolean,
    showingWrong: Boolean,
    wholeWord: Boolean,
    style: LetterStyle,
    onRemove: (Int) -> Unit,
) {
    val fontSize = when {
        !wholeWord -> adaptive(phone = 42.sp, tablet = 46.sp)
        count >= 4 -> adaptive(phone = 22.sp, tablet = 30.sp)
        count == 3 -> adaptive(phone = 28.sp, tablet = 36.sp)
        else -> adaptive(phone = 34.sp, tablet = 42.sp)
    }
    val height = adaptive(phone = 82.dp, compact = 68.dp, tablet = 104.dp)
    // Trois cases ou plus se partagent toute la largeur : un mot long ne déborde jamais.
    val shareWidth = count >= 3
    Row(
        if (shareWidth) Modifier.fillMaxWidth() else Modifier,
        horizontalArrangement = Arrangement.spacedBy(
            if (count >= 4) 8.dp else adaptive(phone = 12.dp, tablet = 18.dp),
            Alignment.CenterHorizontally,
        ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(count) { index ->
            AssemblySlot(
                index = index,
                tile = placed.getOrNull(index),
                isNext = index == placed.size && !solved && !showingWrong,
                solved = solved,
                showingWrong = showingWrong,
                style = style,
                fontSize = fontSize,
                onRemove = { onRemove(index) },
                modifier = if (shareWidth) {
                    Modifier.weight(1f).widthIn(max = adaptive(phone = 108.dp, tablet = 148.dp)).height(height)
                } else {
                    val minWidth = if (wholeWord) adaptive(phone = 104.dp, tablet = 136.dp) else adaptive(phone = 86.dp, tablet = 112.dp)
                    Modifier.widthIn(min = minWidth).height(height)
                },
            )
        }
    }
}

@Composable
private fun AssemblySlot(
    index: Int,
    tile: String?,
    isNext: Boolean,
    solved: Boolean,
    showingWrong: Boolean,
    style: LetterStyle,
    fontSize: TextUnit,
    onRemove: () -> Unit,
    modifier: Modifier,
) {
    val c = LocalKlemo.current
    val shape = tileShape()
    val background = when {
        solved -> KlemoSuccessBg
        tile != null && showingWrong -> KlemoPeachBg
        tile != null -> Color.White
        else -> Color.White.copy(alpha = 0.4f)
    }
    Box(
        modifier
            .card(background, shape = shape, depth = if (tile != null) KEY_DEPTH else 0.dp)
            .then(
                when {
                    solved -> Modifier.border(5.dp, c.green, shape)
                    tile != null && showingWrong -> Modifier.border(5.dp, c.select, shape)
                    tile != null -> Modifier
                    else -> Modifier.dashedSlot(if (isNext) c.select else c.outlineStrong.copy(alpha = 0.55f), tileCorner())
                },
            )
            .clickable(enabled = tile != null && !solved && !showingWrong && LocalAnswersOpen.current, role = Role.Button, onClick = onRemove)
            .padding(horizontal = 8.dp)
            .semantics {
                contentDescription = if (tile != null) "Case ${index + 1} : $tile. Touche pour retirer." else "Case ${index + 1} vide"
            },
        contentAlignment = Alignment.Center,
    ) {
        if (tile != null) {
            LearningText(tile, style, fontSize, color = if (solved) KlemoSuccessInk else c.text, maxLines = 1)
        } else if (isNext) {
            NextSlotMark()
        }
    }
}

/** Petit trait orange qui respire dans la case à remplir maintenant. */
@Composable
private fun NextSlotMark() {
    val pulse = if (rememberAnimationsEnabled()) {
        rememberInfiniteTransition(label = "slotPulse").animateFloat(
            initialValue = 0.45f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
            label = "slotDotAlpha",
        )
    } else null
    Box(
        Modifier
            .width(adaptive(phone = 28.dp, tablet = 36.dp))
            .height(adaptive(phone = 6.dp, tablet = 8.dp))
            .graphicsLayer { alpha = pulse?.value ?: 0.75f }
            .clip(PillShape)
            .background(LocalKlemo.current.select),
    )
}

/** Le mot est construit : ses syllabes redeviennent des touches à écouter. */
@Composable
private fun BuiltWordCard(word: WordEntry, style: LetterStyle, key: Any, onPlaySyllable: (String) -> Unit) {
    var tapped by rememberFlash<Int>(key, TAPPED_SYLLABLE_MS)
    Row(
        Modifier
            .fillMaxWidth()
            .card(KlemoSuccessBg, ring = LocalKlemo.current.green)
            .padding(horizontal = 16.dp, vertical = adaptive(phone = 14.dp, compact = 10.dp, tablet = 14.dp)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
    ) {
        SyllableWordDisplay(
            word = word,
            style = style,
            fontSize = adaptive(phone = 38.sp, compact = 30.sp, tablet = 44.sp),
            showArcs = true,
            showArticle = true,
            highlightedSyllableIndex = tapped,
            onSyllableTap = { index, syllable ->
                tapped = index
                onPlaySyllable(syllable)
            },
        )
        CheckBadge()
    }
}

/** Réserve de tuiles : un appui, ou un geste vers le haut, envoie la tuile dans la première case libre. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TileTray(
    pool: List<String>,
    placed: List<String>,
    session: ExerciseSessionState,
    wholeWord: Boolean,
    style: LetterStyle,
    onTileTap: (String) -> Unit,
) {
    // Le même morceau peut être là deux fois (« pa » et « pa ») : c'est celui que l'enfant a touché qui part.
    var touched by remember(session.index) { mutableStateOf(emptyList<Int>()) }
    val used = usedTileIndices(pool, placed, touched)
    val open = LocalAnswersOpen.current
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(adaptive(phone = 12.dp, tablet = 16.dp), Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(adaptive(phone = 10.dp, tablet = 14.dp)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        pool.forEachIndexed { index, tile ->
            val eliminated = tile in session.eliminatedIds
            DraggableTile(
                tile = tile,
                key = session.index to index,
                enabled = open && index !in used && !eliminated && !session.isSettled,
                ready = open || session.isSettled,
                alpha = if (eliminated) 0f else if (index in used) 0.28f else 1f,
                wholeWord = wholeWord,
                style = style,
                onTap = {
                    touched = touched - index + index
                    onTileTap(tile)
                },
            )
        }
    }
}

/** Positions, dans la réserve, des tuiles déjà posées : d'abord celles que l'enfant a [touched], la dernière en premier. */
internal fun usedTileIndices(pool: List<String>, placed: List<String>, touched: List<Int>): Set<Int> {
    val remaining = placed.map { it.lowercase() }.toMutableList()
    return (touched.reversed() + (pool.indices - touched.toSet())).filterTo(mutableSetOf()) { remaining.remove(pool[it].lowercase()) }
}

@Composable
private fun DraggableTile(
    tile: String,
    key: Any,
    enabled: Boolean,
    ready: Boolean,
    alpha: Float,
    wholeWord: Boolean,
    style: LetterStyle,
    onTap: () -> Unit,
) {
    val c = LocalKlemo.current
    val fb = LocalFeedback.current
    val shape = tileShape()
    val height = adaptive(phone = 74.dp, compact = 64.dp, tablet = 88.dp)
    val minWidth = if (wholeWord) adaptive(phone = 88.dp, tablet = 112.dp) else adaptive(phone = 76.dp, tablet = 94.dp)
    val source = remember { MutableInteractionSource() }
    // Une tuile qui n'est plus à prendre revient à sa place, même si le doigt la tenait.
    var drag by remember(key, tile, enabled) { mutableStateOf(Offset.Zero) }
    val send: () -> Unit = {
        fb?.key()
        onTap()
    }
    Box(
        Modifier
            .offset { IntOffset(drag.x.roundToInt(), drag.y.roundToInt()) }
            .widthIn(min = minWidth)
            .height(height)
            .answer(ready, alpha),
    ) {
        Box(
            Modifier
                .height(height)
                .widthIn(min = minWidth)
                .squish(source, enabled)
                .card(shape = shape, depth = KEY_DEPTH)
                .pointerInput(key, tile, enabled) {
                    if (!enabled) return@pointerInput
                    detectDragGestures(
                        onDragCancel = { drag = Offset.Zero },
                        onDragEnd = {
                            if (drag.y <= -TILE_DROP_DISTANCE.toPx() || drag.getDistance() <= TILE_TAP_SLACK.toPx()) send()
                            drag = Offset.Zero
                        },
                        onDrag = { change, amount ->
                            change.consume()
                            drag += amount
                        },
                    )
                }
                .clickable(source, ripple(color = c.blue), enabled = enabled, role = Role.Button, onClick = send)
                .padding(horizontal = adaptive(phone = 14.dp, tablet = 18.dp))
                .semantics { contentDescription = "Tuile $tile" },
            contentAlignment = Alignment.Center,
        ) {
            LearningText(tile, style, tileFontSize(tile.length, wholeWord), maxLines = 1)
        }
    }
}

@Composable
private fun tileCorner(): Dp = adaptive(phone = 24.dp, tablet = 30.dp)

@Composable
private fun tileShape(): Shape = RoundedCornerShape(tileCorner())

/** Taille d'écriture d'une tuile : une syllabe de mot longue est plus petite, pour tenir sur une ligne. */
@Composable
private fun tileFontSize(length: Int, wholeWord: Boolean): TextUnit = when {
    wholeWord && length >= 5 -> adaptive(phone = 24.sp, tablet = 30.sp)
    wholeWord && length == 4 -> adaptive(phone = 28.sp, tablet = 34.sp)
    wholeWord -> adaptive(phone = 32.sp, compact = 28.sp, tablet = 40.sp)
    length >= 3 -> adaptive(phone = 32.sp, tablet = 42.sp)
    length == 2 -> adaptive(phone = 36.sp, tablet = 42.sp)
    else -> adaptive(phone = 42.sp, compact = 36.sp, tablet = 42.sp)
}
