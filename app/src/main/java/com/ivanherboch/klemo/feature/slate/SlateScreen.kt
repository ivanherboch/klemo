package com.ivanherboch.klemo.feature.slate

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.content.CursiveStrokes
import com.ivanherboch.klemo.content.Face
import com.ivanherboch.klemo.content.Hue
import com.ivanherboch.klemo.content.Ink
import com.ivanherboch.klemo.content.InkSign
import com.ivanherboch.klemo.content.LetterStrokes
import com.ivanherboch.klemo.content.NameLetter
import com.ivanherboch.klemo.content.SlateReading
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.content.photo
import com.ivanherboch.klemo.content.spoken
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.ui.ChildBackButton
import com.ivanherboch.klemo.ui.ChildRepeatButton
import com.ivanherboch.klemo.ui.ChildScreen
import com.ivanherboch.klemo.ui.ConfettiBurst
import com.ivanherboch.klemo.ui.EraserArt
import com.ivanherboch.klemo.ui.FaceArt
import com.ivanherboch.klemo.ui.FittedLetter
import com.ivanherboch.klemo.ui.HandHint
import com.ivanherboch.klemo.ui.InkDrawing
import com.ivanherboch.klemo.ui.KlemoBlue
import com.ivanherboch.klemo.ui.KlemoPillButton
import com.ivanherboch.klemo.ui.LeoMascot
import com.ivanherboch.klemo.ui.LeoMood
import com.ivanherboch.klemo.ui.LocalFeedback
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.Picture
import com.ivanherboch.klemo.ui.PillShape
import com.ivanherboch.klemo.ui.PlayPill
import com.ivanherboch.klemo.ui.SlateBoard
import com.ivanherboch.klemo.ui.SlateGold
import com.ivanherboch.klemo.ui.SlateInk
import com.ivanherboch.klemo.ui.ToyKey
import com.ivanherboch.klemo.ui.World
import com.ivanherboch.klemo.ui.adaptive
import com.ivanherboch.klemo.ui.card
import com.ivanherboch.klemo.ui.forHand
import com.ivanherboch.klemo.ui.land
import com.ivanherboch.klemo.ui.rememberAnimationsEnabled

/** Hésitation devant l'ardoise vide avant que Léo ne montre la lettre à écrire. */
private const val HESITATION_MS = 7_000L

/** Tout ce que l'enfant peut faire sur l'ardoise magique. Ce qui est écrit accompagne l'appui sur Léo. */
@Immutable
class SlateActions(
    val onBack: () -> Unit = {},
    /** Une séance d'écriture. */
    val onPlay: () -> Unit = {},
    val onAsk: (Ink) -> Unit = {},
    val onWriting: () -> Unit = {},
    val onPause: (Ink) -> Unit = {},
    val onErase: () -> Unit = {},
    val onRestartName: () -> Unit = {},
)

/**
 * L'ardoise magique : une grande ardoise vide, les cases du prénom et Léo. L'enfant écrit, s'arrête, et Léo lit ;
 * la lettre rejoint alors sa case, ou s'efface pour laisser la place à la suivante.
 * La gomme n'est là que s'il y a quelque chose à effacer. Comme dans l'imagier, le bouton vert lance une séance.
 */
@Composable
fun SlateScreen(state: SlateUiState, actions: SlateActions) = SlateScreen(state, actions, remember { SlateInk() })

@Composable
internal fun SlateScreen(state: SlateUiState, actions: SlateActions, ink: SlateInk) {
    BackHandler(onBack = actions.onBack)
    val fb = LocalFeedback.current
    val places = remember { Places() }
    val flight = rememberFlight(state, ink)
    LaunchedEffect(state.read) { if (state.read is SlateReading.Sign) fb?.success() }
    LaunchedEffect(state.nameDone) { if (state.nameDone) fb?.party() }

    val leo: @Composable () -> Unit = {
        LeoMascot(
            mood = if (state.nameDone && state.speaking) LeoMood.CELEBRATING else if (state.speaking) LeoMood.SPEAKING else if (!ink.isEmpty) LeoMood.LISTENING else LeoMood.IDLE,
            size = if (LocalIsTwoPane.current) adaptive(phone = 104.dp, tablet = 168.dp) else adaptive(phone = 96.dp, tablet = 140.dp),
            onClick = { actions.onAsk(ink.strokes) },
        )
    }
    val beside: @Composable (Modifier) -> Unit = { BesideLeo(state, ink, actions, it) }
    val writing: @Composable (Modifier) -> Unit = { modifier ->
        Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(adaptive(phone = 12.dp, compact = 8.dp, tablet = 18.dp))) {
            if (state.name.isNotEmpty()) NameBoxes(state, flying = flight?.box, places)
            SlatePad(
                ink = ink,
                description = "Ardoise magique : écris une lettre avec ton doigt",
                model = state.next?.model,
                cursive = state.nextCursive,
                shows = state.shows,
                read = state.read is SlateReading.Sign,
                onWriting = actions.onWriting,
                onPause = actions.onPause,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                hesitationMs = HESITATION_MS.takeIf { !state.speaking },
                hesitationKey = state.page,
                onPlaced = { places.board = it },
            )
        }
    }

    ChildScreen(
        land = World.SLATE.land(),
        gap = adaptive(phone = 10.dp, compact = 6.dp, tablet = 16.dp),
        overlay = {
            Box(Modifier.fillMaxSize().onGloballyPositioned { places.screen = it }.drawBehind { flight?.draw(this, places) })
            ConfettiBurst(burstKey = Unit.takeIf { state.nameDone }, modifier = Modifier.fillMaxSize(), pieces = 36)
        },
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            ChildBackButton(onClick = actions.onBack, contentDescription = "Retour")
            PlayPill("Jouer à écrire et à dessiner", actions.onPlay)
            ChildRepeatButton(mediaVolumeZero = state.mediaVolumeZero, onRepeat = { actions.onAsk(ink.strokes) })
        }
        if (LocalIsTwoPane.current) {
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = forHand(Arrangement.spacedBy(adaptive(phone = 16.dp, tablet = 28.dp)))) {
                Column(
                    Modifier.width(adaptive(phone = 168.dp, tablet = 240.dp)).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceEvenly,
                ) {
                    leo()
                    beside(Modifier.fillMaxWidth().height(adaptive(phone = 88.dp, tablet = 124.dp)))
                }
                writing(Modifier.weight(1f).fillMaxHeight())
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = forHand(Arrangement.spacedBy(12.dp)), verticalAlignment = Alignment.CenterVertically) {
                leo()
                beside(Modifier.weight(1f).height(adaptive(phone = 96.dp, tablet = 140.dp)))
            }
            writing(Modifier.weight(1f).fillMaxWidth())
        }
    }
}

/** Où sont l'ardoise et les cases à l'écran, pour que la lettre sache où s'envoler. */
private class Places {
    var screen by mutableStateOf<LayoutCoordinates?>(null)
    var board by mutableStateOf<LayoutCoordinates?>(null)
    val boxes = mutableStateMapOf<Int, LayoutCoordinates>()

    fun of(place: LayoutCoordinates?): Rect? {
        val on = screen?.takeIf { it.isAttached } ?: return null
        return place?.takeIf { it.isAttached }?.let(on::localBoundingBoxOf)
    }
}

/** La lettre lue quitte l'ardoise : vers sa case, ou en s'effaçant si elle n'est pas du prénom ([box] nul). */
private class Flight(ink: Ink, val box: Int?) {
    val progress = Animatable(0f)
    private val drawing = InkDrawing(ink)

    fun draw(scope: DrawScope, places: Places) {
        val board = places.of(places.board) ?: return
        val target = box?.let { places.of(places.boxes[it]) }
        if (target != null) drawing.draw(scope, board, target, progress.value, SlateGold)
        else drawing.draw(scope, board, board, 0f, SlateGold.copy(alpha = 1f - progress.value))
    }
}

@Composable
private fun rememberFlight(state: SlateUiState, ink: SlateInk): Flight? {
    val animate = rememberAnimationsEnabled()
    var flight by remember { mutableStateOf<Flight?>(null) }
    val now by rememberUpdatedState(state)
    LaunchedEffect(state.page) {
        val gone = ink.strokes
        ink.clear()
        if (!animate || gone.isEmpty()) return@LaunchedEffect
        val leaving = Flight(gone, box = now.written.lastIndex.takeIf { now.written.lastOrNull() == gone })
        flight = leaving
        leaving.progress.animateTo(1f, tween(if (leaving.box != null) SlateViewModel.FLIGHT_MS.toInt() else 380, easing = FastOutSlowInEasing))
        flight = null
    }
    return flight
}

/** Les cases du prénom, de gauche à droite : le modèle à copier, puis l'écriture de l'enfant. Un prénom long, ou composé, prend deux lignes. */
@Composable
private fun NameBoxes(state: SlateUiState, flying: Int?, places: Places) {
    val gap = adaptive(phone = 6.dp, compact = 4.dp, tablet = 10.dp)
    val rows = remember(state.name) { nameRows(state.name) }
    val widest = if (rows.size == 1) adaptive(phone = 56.dp, compact = 44.dp, tablet = 84.dp) else adaptive(phone = 42.dp, compact = 26.dp, tablet = 64.dp)
    Column(
        Modifier.fillMaxWidth().semantics { contentDescription = "Ton prénom, lettre par lettre" },
        verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        for (row in rows) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally)) {
                for (i in row) NameBox(state, i, flying, places, Modifier.weight(1f, fill = false).widthIn(max = widest))
            }
        }
    }
}

/** La case [i] : la lettre à copier, entourée quand c'est son tour, puis celle de l'enfant. */
@Composable
private fun NameBox(state: SlateUiState, i: Int, flying: Int?, places: Places, modifier: Modifier) {
    val c = LocalKlemo.current
    val mine = state.written.getOrNull(i)?.takeIf { flying != i }
    Box(
        modifier
            .aspectRatio(0.88f)
            .onGloballyPositioned { places.boxes[i] = it }
            .card(
                background = if (i < state.written.size) SlateBoard else Color.White,
                ring = c.select.takeIf { i == state.written.size },
                ringWidth = adaptive(phone = 3.dp, tablet = 5.dp),
                shape = RoundedCornerShape(26),
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (mine != null) {
            val drawing = remember(mine) { InkDrawing(mine) }
            Canvas(Modifier.fillMaxSize()) { drawing.drawIn(this, Rect(Offset.Zero, size), SlateGold) }
        } else if (i >= state.written.size) {
            FittedLetter(state.name[i].shown, LetterStyle.UPPERCASE, Modifier.fillMaxSize().padding(adaptive(phone = 5.dp, compact = 3.dp, tablet = 9.dp)), color = if (i == state.written.size) c.text else c.muted)
        }
    }
}

/** À côté de Léo : ce qu'il vient de lire, ou la gomme tant qu'il y a de l'encre, ou « encore » une fois le prénom fini. */
@Composable
private fun BesideLeo(state: SlateUiState, ink: SlateInk, actions: SlateActions, modifier: Modifier) = Box(modifier, contentAlignment = Alignment.Center) {
    val button = adaptive(phone = 72.dp, compact = 64.dp, tablet = 88.dp)
    val read = state.read
    if (read is SlateReading.Sign) {
        ReadCard(read, cursive = state.cursive)
    } else {
        if (!ink.isEmpty) {
            ToyKey(
                contentDescription = "Effacer l'ardoise",
                onClick = {
                    ink.clear()
                    actions.onErase()
                },
                modifier = Modifier.size(width = button * 1.5f, height = button),
                color = KlemoBlue,
                shape = PillShape,
                rippleColor = Color.White,
            ) {
                EraserArt(Modifier.size(button * 0.62f))
            }
            if (read == SlateReading.Drawing && !state.speaking) HandHint(Modifier.align(Alignment.BottomCenter))
        } else if (state.nameDone) {
            KlemoPillButton(
                color = KlemoBlue,
                onClick = actions.onRestartName,
                modifier = Modifier.width(button * 1.5f),
                height = button,
                icon = Icons.Rounded.Refresh,
                contentDescription = "Écrire encore",
            )
        }
    }
}

/** Ce que Léo a lu : une lettre en capitale et en script, puis en [cursive] dès qu'on l'apprend, avec la photo de son mot ; ou les deux signes qui se ressemblent. */
@Composable
private fun BoxScope.ReadCard(read: SlateReading.Sign, cursive: Boolean) {
    val sign = read.sign
    val twin = read.twin
    val picture = (sign as? InkSign.Letter)?.takeIf { twin == null }?.let { WordCatalog.byId[it.letter.exampleWordId]?.photo }
    val part = Modifier.fillMaxHeight()
    val styles = if (cursive) LetterStyle.entries else listOf(LetterStyle.UPPERCASE, LetterStyle.SCRIPT)
    val letters = if (cursive && sign is InkSign.Letter) 1.6f else 1f
    Row(
        Modifier
            .align(Alignment.Center)
            .fillMaxHeight()
            .aspectRatio(if (twin == null && picture == null) 1f else if (letters > 1f) 2.5f else 1.9f, matchHeightConstraintsFirst = true)
            .card(shape = RoundedCornerShape(adaptive(phone = 24.dp, tablet = 32.dp)))
            .padding(adaptive(phone = 8.dp, tablet = 14.dp))
            .semantics(mergeDescendants = true) { contentDescription = "Léo lit ${sign.described}" + twin?.let { ", ou ${it.described}" }.orEmpty() },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SignArt(sign, styles, part.weight(letters))
        if (twin != null) SignArt(twin, styles, part.weight(if (twin is InkSign.Letter) letters else 1f))
        if (picture != null) Picture(picture, part.weight(1f))
    }
}

/** Pour un lecteur d'écran, qui sait lui-même nommer une lettre. */
private val InkSign.described: String get() = if (this is InkSign.Letter) "la lettre ${letter.letter}" else spoken

/** Une lettre dans chacun de ses habits ([styles]) : l'enfant y retrouve celui qu'il a écrit. */
@Composable
private fun SignArt(sign: InkSign, styles: List<LetterStyle>, modifier: Modifier) = when (sign) {
    is InkSign.Letter -> Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        val part = Modifier.weight(1f).fillMaxHeight()
        for (style in styles) if (style == LetterStyle.CURSIVE) CursiveArt(sign.letter.letter, part.padding(horizontal = 2.dp)) else FittedLetter(sign.letter.letter, style, part)
    }
    is InkSign.Digit -> FittedLetter(sign.digit.toString(), LetterStyle.UPPERCASE, modifier)
    is InkSign.Shape -> FaceArt(Face.Figure(sign.form, Hue.BLUE), modifier.padding(4.dp))
}

/** La lettre telle que Léo l'écrit, aussi grande que sa case : la police, elle, garderait la place des boucles même pour un « a ». */
@Composable
private fun CursiveArt(letter: String, modifier: Modifier) {
    val ink = LocalKlemo.current.text
    val model = remember(letter) { CursiveStrokes.modelFor(letter) }
    Canvas(modifier) {
        val points = model.strokes.flatten()
        val (left, right) = points.minOf { it.x } to points.maxOf { it.x }
        val (top, bottom) = points.minOf { it.y } to points.maxOf { it.y }
        val pen = size.height * 0.06f
        val scale = minOf((size.width - pen) / (right - left), size.height * 0.84f / (bottom - top), size.height * 0.36f / model.interline)
        fun place(x: Float, y: Float) = center + Offset(x - (left + right) / 2, y - (top + bottom) / 2) * scale
        for (stroke in model.strokes) {
            val path = Path().apply { stroke.forEachIndexed { i, point -> place(point.x, point.y).let { if (i == 0) moveTo(it.x, it.y) else lineTo(it.x, it.y) } } }
            drawPath(path, ink, style = Stroke(pen, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

/** Au-delà, des cases trop étroites pour y lire une lettre. */
private const val ROW_LETTERS = 8

/** Les rangs des lettres du prénom, ligne par ligne : une seule si elle tient ; sinon on coupe au trait d'union, ou au milieu. */
internal fun nameRows(name: List<NameLetter>): List<List<Int>> {
    if (name.size <= ROW_LETTERS) return listOf(name.indices.toList())
    val second = name.indexOfFirst { it.part > 0 }
    val cut = if (second > 0 && maxOf(second, name.size - second) <= ROW_LETTERS) second else (name.size + 1) / 2
    return listOf((0 until cut).toList(), (cut until name.size).toList())
}

/** Ce que Léo montre de la prochaine lettre : avec son accent s'il sait le tracer. */
private val NameLetter.model: String get() = if (LetterStrokes.isTraceable(shown)) shown else letter.letter
