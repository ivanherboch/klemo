package com.ivanherboch.klemo.feature.devtools

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ivanherboch.klemo.BuildConfig
import com.ivanherboch.klemo.KlemoViewModels
import com.ivanherboch.klemo.data.GameHistory
import com.ivanherboch.klemo.feature.bench.BenchTitle
import com.ivanherboch.klemo.feature.drawinglab.DrawingLabScreen
import com.ivanherboch.klemo.feature.parent.AdultCheck
import com.ivanherboch.klemo.feature.parent.AdultCheckDialog
import com.ivanherboch.klemo.feature.parent.Fold
import com.ivanherboch.klemo.feature.parent.ParentCard
import com.ivanherboch.klemo.feature.parent.ToggleRow
import com.ivanherboch.klemo.feature.pastgames.PastGamesScreen
import com.ivanherboch.klemo.feature.pastgames.gamesSubtitle
import com.ivanherboch.klemo.feature.voicelab.VoiceLabScreen
import com.ivanherboch.klemo.review.ReviewCounts
import com.ivanherboch.klemo.ui.ButtonVariant
import com.ivanherboch.klemo.ui.Caption
import com.ivanherboch.klemo.ui.CountBadge
import com.ivanherboch.klemo.ui.KlemoButton
import com.ivanherboch.klemo.ui.KlemoRadius
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.icons.DeleteOutline
import com.ivanherboch.klemo.ui.icons.Hearing
import com.ivanherboch.klemo.ui.icons.History
import com.ivanherboch.klemo.ui.icons.Palette

/** Les outils de l'aide au développement ; en quitter un ramène à leur menu. */
enum class DevTool { SOUNDS, DRAWINGS, GAMES, WRITING }

/** Ce qu'on peut faire dans le menu de l'aide au développement. */
@Immutable
class DevToolsActions(
    val onBack: () -> Unit = {},
    val onOpen: (DevTool) -> Unit = {},
    val onSend: () -> Unit = {},
    val onSetKeepsHistory: (Boolean) -> Unit = {},
    val onClearHistory: () -> Unit = {},
)

/** Ce dont une famille n'a pas besoin pour jouer, mais qui aide à améliorer Klémo : le menu, ses outils, et le bilan que chacun peut envoyer. */
@Composable
fun DevToolsScreen(onBack: () -> Unit) {
    val vm: DevToolsViewModel = viewModel(factory = KlemoViewModels.Factory)
    val context = LocalContext.current
    val say = { message: String -> Toast.makeText(context, message, Toast.LENGTH_LONG).show() }
    var open by rememberSaveable { mutableStateOf<DevTool?>(null) }
    var sending by rememberSaveable { mutableStateOf(false) }
    var check by remember { mutableStateOf<AdultCheck?>(null) }
    val toMenu = { open = null }
    val send = { sending = true }
    when (open) {
        DevTool.SOUNDS -> VoiceLabScreen(viewModel(factory = KlemoViewModels.Factory), toMenu, send)
        DevTool.DRAWINGS -> DrawingLabScreen(viewModel(factory = KlemoViewModels.Factory), toMenu, send)
        DevTool.GAMES -> PastGamesScreen(viewModel(factory = KlemoViewModels.Factory), toMenu, send)
        DevTool.WRITING -> InkWorkshopScreen(toMenu, say)
        null -> {
            BackHandler(onBack = onBack)
            val state by vm.state.collectAsStateWithLifecycle()
            LaunchedEffect(vm) { vm.refresh() }
            DevToolsContent(
                state,
                DevToolsActions(
                    onBack = onBack,
                    onOpen = { open = it },
                    onSend = send,
                    onSetKeepsHistory = vm::setKeepsHistory,
                    onClearHistory = { check = clearHistoryCheck { vm.clearHistory { say("Historique effacé.") } } },
                ),
            )
        }
    }
    if (sending) ReportSheet(vm, say, onClose = { sending = false })
    check?.let { AdultCheckDialog(it, onDismiss = { check = null }) }
}

internal fun clearHistoryCheck(onClear: () -> Unit) = AdultCheck("Effacer l'historique ?", "Pour tous les enfants et sur tous vos appareils synchronisés, avec les images des derniers jeux et ce que vous en avez dit. Leurs progrès, eux, restent.", onClear)

/** Version sans état du menu, directement testable : ce qui se juge et s'envoie, puis ce qui aide davantage. */
@Composable
fun DevToolsContent(state: DevToolsState, actions: DevToolsActions) {
    val c = LocalKlemo.current
    BoxWithConstraints(Modifier.fillMaxSize().background(c.bg).windowInsetsPadding(WindowInsets.safeDrawing), contentAlignment = Alignment.TopCenter) {
        val wide = maxWidth >= TWO_COLUMNS
        Column(Modifier.widthIn(max = if (wide) 1_180.dp else 760.dp).padding(horizontal = 14.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BenchTitle("Aide au développement", "Klémo ${BuildConfig.VERSION_NAME}", actions.onBack) {}
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 4.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                if (wide) {
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Box(Modifier.weight(1f)) { JudgeCard(state, actions) }
                        Box(Modifier.weight(1f)) { FurtherCard(state, actions) }
                    }
                } else {
                    JudgeCard(state, actions)
                    FurtherCard(state, actions)
                }
            }
        }
    }
}

private val TWO_COLUMNS = 700.dp

/** Ce qui se juge, chacun avec son avancée, puis le bouton qui envoie tout. */
@Composable
private fun JudgeCard(state: DevToolsState, actions: DevToolsActions) = ParentCard("Dire ce qui ne va pas") {
    ToolRow("Banc d'écoute", state.sounds.told("son"), Icons.Rounded.Hearing, { actions.onOpen(DevTool.SOUNDS) }, state.sounds?.left ?: 0, "son")
    ToolRow("Banc des dessins", state.drawings.told("dessin"), Icons.Rounded.Palette, { actions.onOpen(DevTool.DRAWINGS) }, state.drawings?.left ?: 0, "dessin")
    ToolRow("Banc des jeux", state.gamesTold, Icons.Rounded.History, { actions.onOpen(DevTool.GAMES) }, state.gamesToCheck, "jeu")
    KlemoButton("Envoyer le bilan", actions.onSend, Modifier.fillMaxWidth(), accent = LocalKlemo.current.green, variant = ButtonVariant.PRIMARY, icon = Icons.Rounded.Share)
    Caption("${if (state.keepsHistory) "Sons, dessins, jeux signalés et historique" else "Sons, dessins et jeux signalés"}, dans un seul fichier. Sans le prénom, sans les images.")
}

/** Le banc des jeux en une ligne : ce qui a gêné l'enfant d'abord, puis ce que l'on a signalé. */
private val DevToolsState.gamesTold: String
    get() = when {
        games == null -> "…"
        games == 0 -> if (keepsHistory) "Aucun jeu pour l'instant" else "L'historique est éteint"
        gamesToCheck > 0 -> if (childName.isEmpty()) "${counted(gamesToCheck, "jeu")} à vérifier" else "${counted(gamesToCheck, "jeu")} où $childName a buté"
        flaggedGames > 0 -> "${gamesSubtitle(childName, games)}, $flaggedGames à corriger"
        else -> "${gamesSubtitle(childName, games)}, rien à vérifier"
    }

/** « 200 sons jugés sur 420, 8 mauvais » ; une fois tout jugé, « 412 bons, 8 mauvais ». */
private fun ReviewCounts?.told(thing: String): String = when {
    this == null -> "…"
    rated == 0 -> "$total ${thing}s, aucun jugé"
    good == total -> "Les $total ${thing}s sont bons"
    unrated == 0 -> "$good bons, $bad mauvais"
    else -> "${counted(rated, thing)} jugé${if (rated > 1) "s" else ""} sur $total" + if (bad > 0) ", $bad mauvais" else ""
}

/** Ce qui aide davantage, si les parents le veulent. */
@Composable
private fun FurtherCard(state: DevToolsState, actions: DevToolsActions) = ParentCard("Aider encore plus") {
    ToggleRow("Garder l'historique des jeux", state.keepsHistory, actions.onSetKeepsHistory)
    Caption("Le banc des jeux en a besoin, et il complète le bilan. Il reste sur vos appareils, ${GameHistory.KEPT_DAYS} jours au plus ; synchronisés, ils se le partagent.")
    Fold("Ce qu'il garde, comment l'effacer") {
        Caption("Les questions posées, l'image des derniers jeux, les réponses et les erreurs, les pages ouvertes, l'heure et le fuseau horaire.")
        KlemoButton(
            if (state.historyEmpty) "Rien à effacer" else "Effacer l'historique",
            actions.onClearHistory,
            Modifier.fillMaxWidth(),
            enabled = !state.historyEmpty,
            accent = LocalKlemo.current.red,
            variant = ButtonVariant.OUTLINED,
            icon = Icons.Rounded.DeleteOutline,
        )
    }
    ToolRow("Aider Léo à mieux lire", "Quelques lettres écrites par votre enfant, dans un fichier à part", Icons.Rounded.Edit, { actions.onOpen(DevTool.WRITING) })
}

/** Un outil, et où il en est ; le rond rouge, en haut à droite, dit combien de choses y attendent. [thing] : « son », « dessin » ou « jeu ». */
@Composable
private fun ToolRow(title: String, note: String, icon: ImageVector, onClick: () -> Unit, left: Int = 0, thing: String = "") = Box {
    val c = LocalKlemo.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(KlemoRadius.L))
            .background(c.surfaceSubtle)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 68.dp)
            .padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(44.dp).background(c.blueRole.fill.copy(alpha = 0.14f), RoundedCornerShape(KlemoRadius.M)), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = c.blueRole.text)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = c.text, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
            Caption(note)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = c.muted)
    }
    CountBadge(left, Modifier.align(Alignment.TopEnd), said = if (left == 1) "Un $thing à revoir" else "${counted(left, thing)} à revoir")
}
