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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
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
import com.ivanherboch.klemo.feature.bench.ExportReportSheet
import com.ivanherboch.klemo.feature.bench.RemarkSheet
import com.ivanherboch.klemo.feature.bench.deviceInfo
import com.ivanherboch.klemo.feature.parent.dayLabel
import com.ivanherboch.klemo.feature.rest.clockTime
import com.ivanherboch.klemo.review.Flaw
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Actions de l'écran des derniers jeux. */
@Immutable
data class PastGamesActions(
    val onBack: () -> Unit = {},
    val onOpen: (PastGame) -> Unit = {},
    val onKeepGames: () -> Unit = {},
    val onShowOnlyFlagged: (Boolean) -> Unit = {},
    val onOpenExport: () -> Unit = {},
)

/** Les dernières questions posées à l'enfant, telles qu'il les a vues, avec sa réponse. Les parents touchent celle qui ne va pas, disent pourquoi, et envoient le bilan. */
@Composable
fun PastGamesScreen(vm: PastGamesViewModel, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val state by vm.state.collectAsStateWithLifecycle()
    var opened by remember { mutableStateOf<String?>(null) }
    var showExport by remember { mutableStateOf(false) }
    DisposableEffect(vm) {
        vm.open()
        onDispose(vm::leave)
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { vm.save() }

    PastGamesContent(
        state,
        remember(vm, onBack) { PastGamesActions(onBack, onOpen = { opened = it.id }, vm::keepGames, vm::showOnlyFlagged, onOpenExport = { showExport = true }) },
    )

    state.games?.firstOrNull { it.id == opened }?.let { game ->
        PastGameSheet(
            game,
            onToggleFlaw = { vm.toggleFlaw(game, it) },
            onComment = { vm.setComment(game, it) },
            onClose = {
                opened = null
                vm.save()
            },
        )
    }
    if (showExport) {
        ExportReportSheet(
            title = "Bilan des jeux",
            purpose = "il contient la question exacte de chaque jeu signalé, sans le prénom ni les images.",
            file = "klemo-bilan-jeux.md",
            report = remember(state) { vm.buildReport(deviceInfo()) },
            onClose = { showExport = false },
        )
    }
}

/** Version sans état des derniers jeux, directement testable sous Robolectric / Roborazzi. [now] : le moment où l'on regarde, pour dire « hier ». */
@Composable
fun PastGamesContent(state: PastGamesState, actions: PastGamesActions, now: Long = remember { System.currentTimeMillis() }) {
    val c = LocalKlemo.current
    val games = state.games
    Column(
        Modifier.fillMaxSize().background(c.bg).windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        BenchTitle(
            title = "Derniers jeux",
            subtitle = listOfNotNull(
                state.childName.ifEmpty { null },
                games?.size?.takeIf { it > 0 }?.let { if (it == 1) "1 jeu" else "$it jeux" },
                state.flagged.size.takeIf { it > 0 }?.let { if (it == 1) "1 signalé" else "$it signalés" },
            ).joinToString(", "),
            onBack = actions.onBack,
        ) {
            if (!games.isNullOrEmpty()) KlemoIconButton(Icons.Rounded.Share, "Envoyer le bilan", actions.onOpenExport, accent = c.green)
        }
        when {
            games == null -> Unit
            games.isEmpty() -> NothingYet(state, actions.onKeepGames)
            else -> {
                if (!state.keeps) {
                    Caption("Klémo ne garde plus les nouveaux jeux : l'historique est éteint.")
                    KlemoButton("Garder les prochains jeux", actions.onKeepGames, Modifier.fillMaxWidth(), accent = c.blue)
                }
                if (state.flagged.isNotEmpty()) {
                    ChipRow(listOf(false, true), isSelected = { it == state.onlyFlagged }, label = { if (it) "Signalés" else "Tous" }, onSelect = actions.onShowOnlyFlagged)
                } else {
                    Caption("Touchez un jeu qui ne va pas, et dites pourquoi.")
                }
                Games(state.shown, now, actions.onOpen, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun NothingYet(state: PastGamesState, onKeepGames: () -> Unit) = if (state.keeps) {
    EmptyState(Icons.Rounded.History, "Aucun jeu pour l'instant", "Les prochains jeux apparaîtront ici, tels que votre enfant les voit.")
} else {
    EmptyState(
        icon = Icons.Rounded.History,
        title = "Klémo ne garde pas encore les jeux",
        message = "Activez l'historique : les prochaines questions s'afficheront ici, avec leur image et la réponse. Elles restent sur cet appareil, ${GameHistory.KEPT_DAYS} jours au plus, et votre enfant ne voit rien.",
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
            item(key = day.toEpochDay(), span = { GridItemSpan(maxLineSpan) }) { SectionTitle(dayLabel(day, today).replaceFirstChar { it.uppercase() }) }
            items(played, key = { it.id }) { GameRow(it, zone) { onOpen(it) } }
        }
    }
}

private fun dayOf(at: Long, zone: ZoneId): LocalDate = Instant.ofEpochMilli(at).atZone(zone).toLocalDate()

/** L'écran en petit, la question, ce que l'enfant a fait, et ce que les parents en ont dit. */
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
        game.pictures.firstOrNull()?.let { file ->
            Picture(file, small = true, Modifier.sizeIn(maxWidth = 136.dp, maxHeight = 132.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                game.asked.ifEmpty { game.title }.tied(),
                color = c.text,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Text(game.result.tied(), color = c.text, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Caption(listOfNotNull(clockTime(game.at, zone), game.title.takeIf { game.asked.isNotEmpty() }).joinToString(", "))
            if (game.isFlagged) Caption(game.review.remark, color = c.redText)
        }
    }
}

/** Un jeu en grand : la question et la réponse côte à côte, ce que l'enfant a fait, et de quoi dire ce qui ne va pas. */
@Composable
internal fun PastGameSheet(game: PastGame, onToggleFlaw: (Flaw) -> Unit, onComment: (String) -> Unit, onClose: () -> Unit) {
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
            if (game.asked.isNotEmpty()) Text("Léo : « ${game.asked} »".tied(), color = c.text, style = MaterialTheme.typography.bodyMedium)
            Pictures(game.pictures)
            Text(game.result.tied(), color = c.text, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Caption(game.manner)
            SectionTitle("Ce qui ne va pas")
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
                    small = false,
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

/** L'image d'un jeu, lue hors du fil de l'écran. D'ici là, sa place l'attend : elle a presque toujours la forme de cet écran. */
@Composable
private fun Picture(file: File, small: Boolean, modifier: Modifier, description: String? = null) {
    val image by produceState<ImageBitmap?>(null, file, small) {
        value = withContext(Dispatchers.IO) { BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = if (small) 2 else 1 })?.asImageBitmap() }
    }
    Box(modifier, contentAlignment = Alignment.Center) {
        val shape = image?.let { it.width.toFloat() / it.height } ?: LocalConfiguration.current.run { screenWidthDp.toFloat() / screenHeightDp }
        Box(Modifier.aspectRatio(shape).clip(RoundedCornerShape(8.dp)).background(LocalKlemo.current.surfaceSubtle)) {
            image?.let { Image(it, description, Modifier.fillMaxSize()) }
        }
    }
}
