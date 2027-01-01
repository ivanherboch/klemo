package com.ivanherboch.klemo.feature.pastgames

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ivanherboch.klemo.data.GameHistory
import com.ivanherboch.klemo.data.PastGame
import com.ivanherboch.klemo.feature.bench.BenchTitle
import com.ivanherboch.klemo.feature.bench.RemarkSheet
import com.ivanherboch.klemo.feature.devtools.counted
import com.ivanherboch.klemo.feature.parent.dateLabel
import com.ivanherboch.klemo.review.Flaw
import com.ivanherboch.klemo.review.Verdict
import com.ivanherboch.klemo.ui.ButtonVariant
import com.ivanherboch.klemo.ui.Caption
import com.ivanherboch.klemo.ui.ChipRow
import com.ivanherboch.klemo.ui.EmptyState
import com.ivanherboch.klemo.ui.EqualRow
import com.ivanherboch.klemo.ui.KlemoButton
import com.ivanherboch.klemo.ui.KlemoIconButton
import com.ivanherboch.klemo.ui.KlemoRadius
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.SectionTitle
import com.ivanherboch.klemo.ui.icons.History
import com.ivanherboch.klemo.ui.tied
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Actions du banc des jeux. */
@Immutable
data class PastGamesActions(
    val onBack: () -> Unit = {},
    val onOpen: (PastGame) -> Unit = {},
    val onKeepGames: () -> Unit = {},
    val onChoosePage: (GamePage) -> Unit = {},
    val onSend: () -> Unit = {},
)

/**
 * Le banc des jeux : les dernières questions posées à l'enfant, telles qu'il les a vues, avec sa réponse. Klémo montre d'abord celles qui l'ont gêné ;
 * ses parents disent si c'est la faute du jeu, l'un après l'autre, et envoient le bilan.
 */
@Composable
fun PastGamesScreen(vm: PastGamesViewModel, onBack: () -> Unit, onSend: () -> Unit) {
    BackHandler(onBack = onBack)
    val state by vm.state.collectAsStateWithLifecycle()
    var opened by remember { mutableStateOf<String?>(null) }
    // Ouvert depuis « À vérifier » : quand on a fini avec un jeu, le suivant s'ouvre.
    var oneByOne by remember { mutableStateOf(false) }
    DisposableEffect(vm) {
        vm.open()
        onDispose(vm::leave)
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { vm.save() }

    PastGamesContent(
        state,
        remember(vm, onBack, onSend) {
            PastGamesActions(
                onBack,
                onOpen = {
                    oneByOne = vm.state.value.page == GamePage.TO_CHECK
                    opened = it.id
                },
                vm::keepGames, vm::choose, onSend,
            )
        },
    )

    state.games?.firstOrNull { it.id == opened }?.let { game ->
        val next = if (oneByOne) state.nextToCheck(game) else null
        key(game.id) {
            PastGameSheet(
                game,
                hasNext = next != null,
                onToggleFlaw = { vm.toggleFlaw(game, it) },
                onComment = { vm.setComment(game, it) },
                onDone = {
                    vm.done(game)
                    opened = next?.id
                },
                onClose = {
                    opened = null
                    vm.save()
                },
            )
        }
    }
}

/** Version sans état du banc des jeux, directement testable sous Robolectric / Roborazzi. [now] : le moment où l'on regarde, pour dire « hier ». */
@Composable
fun PastGamesContent(state: PastGamesState, actions: PastGamesActions, now: Long = remember { System.currentTimeMillis() }) {
    val c = LocalKlemo.current
    val games = state.games
    Column(
        Modifier.fillMaxSize().background(c.bg).windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        BenchTitle(
            title = "Banc des jeux",
            subtitle = gamesSubtitle(state.childName, games.orEmpty().size),
            onBack = actions.onBack,
        ) {
            if (!games.isNullOrEmpty()) KlemoIconButton(Icons.Rounded.Share, "Envoyer le bilan", actions.onSend, accent = c.green)
        }
        when {
            games == null -> Unit
            games.isEmpty() -> NothingYet(state, actions.onKeepGames)
            else -> {
                if (!state.keeps) {
                    Caption("Klémo ne garde plus les nouveaux jeux : l'historique est éteint.")
                    KlemoButton("Garder les prochains jeux", actions.onKeepGames, Modifier.fillMaxWidth(), accent = c.blue)
                }
                if (state.pages.size > 1) {
                    ChipRow(
                        state.pages.keys.toList(),
                        isSelected = { it == state.page },
                        label = { if (it == GamePage.ALL) it.label else "${it.label} (${state.pages.getValue(it).size})" },
                        onSelect = actions.onChoosePage,
                    )
                }
                Caption(state.help)
                Games(state.shown, now, actions.onOpen, Modifier.weight(1f))
            }
        }
    }
}

/** À quoi sert la page ouverte. */
private val PastGamesState.help: String
    get() = when (page) {
        GamePage.TO_CHECK -> "Quelque chose a gêné ${childName.ifEmpty { "votre enfant" }}. Touchez un jeu : est-il mal fait ?"
        GamePage.FLAGGED -> "Ceux que vous trouvez mal faits. Ils partent dans le bilan."
        GamePage.ALL -> "Touchez un jeu pour le revoir, et dire s'il est mal fait." +
            if (shown.any { it.pictures.isEmpty() }) " Sans image : joué avant la version 0.63, ou passé trop vite." else ""
    }

/** « Lina, 38 jeux ». */
internal fun gamesSubtitle(firstName: String, games: Int): String = listOfNotNull(firstName.ifEmpty { null }, if (games > 0) counted(games, "jeu") else null).joinToString(", ")

@Composable
private fun NothingYet(state: PastGamesState, onKeepGames: () -> Unit) = if (state.keeps) {
    EmptyState(Icons.Rounded.History, "Aucun jeu pour l'instant", "Les prochains jeux apparaîtront ici, en images. Klémo vous montrera d'abord ceux qui ont gêné votre enfant.")
} else {
    EmptyState(
        icon = Icons.Rounded.History,
        title = "Klémo ne garde pas encore les jeux",
        message = "Activez l'historique : les prochains jeux s'afficheront ici en images, et d'abord ceux qui ont gêné votre enfant. Vous direz s'ils sont mal faits. Ils restent sur vos appareils, ${GameHistory.KEPT_DAYS} jours au plus, et votre enfant ne voit rien.",
        actionLabel = "Garder les prochains jeux",
        onAction = onKeepGames,
    )
}

/** Jour par jour, un jeu par ligne ; sur une tablette, plusieurs colonnes. */
@Composable
private fun Games(games: List<PastGame>, now: Long, onOpen: (PastGame) -> Unit, modifier: Modifier) {
    val zone = remember { ZoneId.systemDefault() }
    val today = remember(now) { dayOf(now, zone) }
    val days = remember(games) { games.groupBy { dayOf(it.at, zone) } }
    LazyVerticalGrid(GridCells.Adaptive(320.dp), modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for ((day, played) in days) {
            item(key = day.toEpochDay(), span = { GridItemSpan(maxLineSpan) }) { SectionTitle(dateLabel(day, today).replaceFirstChar { it.uppercase() }) }
            items(played, key = { it.id }) { GameRow(it, zone) { onOpen(it) } }
        }
    }
}

private fun dayOf(at: Long, zone: ZoneId): LocalDate = Instant.ofEpochMilli(at).atZone(zone).toLocalDate()

/** En gros caractères, « 11 h 59 » passe à la ligne d'un bloc, et « 28 décembre » aussi. */
private fun String.unbroken() = replace(" ", "\u00A0").replace(",\u00A0", ", ")

/** Le jeu en image, la question, ce que l'enfant a fait, et ce que les parents en ont dit. */
@Composable
private fun GameRow(game: PastGame, zone: ZoneId, onOpen: () -> Unit) {
    val c = LocalKlemo.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(KlemoRadius.M))
            .background(c.surface)
            .clickable(onClickLabel = "revoir ce jeu", role = Role.Button, onClick = onOpen)
            .heightIn(min = 56.dp)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // L'écran de la réponse dit tout : la question, les cartes, celle qui a été écartée et la bonne.
        game.pictures.lastOrNull()?.let { Picture(it, Modifier.width(120.dp), closeUp = true) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                game.asked.ifEmpty { game.title }.tied(),
                color = c.text,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
            )
            if (game.isMissed || game.pictures.isEmpty()) game.solution?.let { Text(it.tied(), color = c.text, style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis) }
            Text(game.result.tied(), color = if (game.isMissed) c.text else if (game.isSettled) c.greenText else c.muted, style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
            if (game.isToCheck) Caption(game.manner)
            if (game.asked.isNotEmpty()) Caption(game.title)
            Caption(game.moment(zone).unbroken())
            if (game.isFlagged) Caption(game.review.remark, color = c.redText) else if (game.review.verdict == Verdict.GOOD) Caption("Vérifié : bien fait", color = c.greenText)
        }
    }
}

/**
 * Un jeu en grand : la question et la réponse côte à côte, ce que l'enfant a fait, et de quoi dire s'il est mal fait. [hasNext] : un autre jeu à vérifier s'ouvre ensuite.
 */
@Composable
internal fun PastGameSheet(game: PastGame, hasNext: Boolean, onToggleFlaw: (Flaw) -> Unit, onComment: (String) -> Unit, onDone: () -> Unit, onClose: () -> Unit) {
    val c = LocalKlemo.current
    RemarkSheet(
        title = game.title,
        of = game,
        review = game.review,
        flaws = Flaw.OF_GAME,
        onToggleFlaw = onToggleFlaw,
        onComment = onComment,
        onClose = onClose,
        top = {
            Caption("Joué le ${game.moment().unbroken()}.")
            if (game.asked.isNotEmpty()) Text("Léo : « ${game.asked} »".tied(), color = c.text, style = MaterialTheme.typography.bodyMedium)
            if (game.pictures.isEmpty() && game.words.cards.isNotEmpty()) Caption("Les cartes : ${game.words.cards.joinToString(", ")}.")
            Pictures(game.pictures)
            Text("${game.result}.".tied(), color = c.text, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            game.solution?.let { Text(it.tied(), color = c.text, style = MaterialTheme.typography.bodyMedium) }
            Caption(game.manner)
            SectionTitle("Ce jeu est-il mal fait ?")
        },
        bottom = {
            // Rien à redire : l'enfant s'est trompé, et c'est normal.
            KlemoButton(
                if (!game.isFlagged) "Non, il est bien fait" else if (hasNext) "Jeu suivant" else "C'est noté",
                onDone,
                Modifier.fillMaxWidth().padding(top = 12.dp),
                accent = c.green,
                variant = ButtonVariant.PRIMARY,
                icon = if (game.isFlagged) Icons.Rounded.Check else Icons.Rounded.ThumbUp,
            )
        },
    )
}

/** Les images du jeu, côte à côte. Toucher l'une d'elles la montre seule, sur toute la largeur ; la toucher encore revient aux deux. */
@Composable
private fun Pictures(files: List<File>) {
    if (files.isEmpty()) return
    var alone by remember(files) { mutableStateOf<File?>(null) }
    val tall = (LocalConfiguration.current.screenHeightDp * 0.38f).dp.coerceAtMost(360.dp)
    Box(Modifier.padding(vertical = 8.dp)) {
        EqualRow {
            for (file in alone?.let(::listOf) ?: files) {
                val isAnswer = file != files.first()
                Picture(
                    file,
                    Modifier
                        .weight(1f)
                        .then(if (alone == null) Modifier.heightIn(max = tall) else Modifier)
                        .clickable(onClickLabel = if (alone == null) "agrandir" else "réduire", role = Role.Button) { alone = if (alone == null) file else null },
                    description = if (isAnswer) "L'écran avec la réponse" else "L'écran pendant la question",
                )
            }
        }
    }
}

/** Où se lisent les images des jeux ; les tests les lisent aussitôt, au lieu de les attendre. */
internal val LocalPictureReading = staticCompositionLocalOf<CoroutineDispatcher> { Dispatchers.IO }

/**
 * L'image d'un jeu, lue hors du fil de l'écran. D'ici là, sa place l'attend : elle a presque toujours la forme de cet écran.
 * [closeUp] : d'un écran debout, seulement là où sont les cartes ; Léo et son décor, au-dessus, n'aident pas à reconnaître le jeu.
 */
@Composable
private fun Picture(file: File, modifier: Modifier, description: String? = null, closeUp: Boolean = false) {
    val reading = LocalPictureReading.current
    val image by produceState<ImageBitmap?>(null, file) {
        value = withContext(reading) { BitmapFactory.decodeFile(file.path)?.asImageBitmap() }
    }
    Box(modifier, contentAlignment = Alignment.Center) {
        val shape = image?.let { it.width.toFloat() / it.height } ?: LocalConfiguration.current.run { screenWidthDp.toFloat() / screenHeightDp }
        val cut = closeUp && shape < CARDS_SHAPE
        Box(Modifier.aspectRatio(if (cut) CARDS_SHAPE else shape).clip(RoundedCornerShape(8.dp)).background(LocalKlemo.current.surfaceSubtle)) {
            image?.let { Image(it, description, Modifier.fillMaxSize(), alignment = if (cut) BiasAlignment(0f, CARDS_HEIGHT) else Alignment.Center, contentScale = if (cut) ContentScale.Crop else ContentScale.Fit) }
        }
    }
}

/** Sur un écran debout : la forme de la partie où sont les cartes, et sa place, entre le haut (-1) et le bas (1). */
private const val CARDS_SHAPE = 0.75f
private const val CARDS_HEIGHT = 0.6f
