package com.ivanherboch.klemo.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.ui.ChildScreen
import com.ivanherboch.klemo.ui.LeoTrick
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.Outside
import com.ivanherboch.klemo.ui.World
import com.ivanherboch.klemo.ui.adaptive
import com.ivanherboch.klemo.ui.forHand
import com.ivanherboch.klemo.ui.onAnyTouch
import com.ivanherboch.klemo.ui.outside
import com.ivanherboch.klemo.ui.rememberIdle
import java.time.LocalDateTime

/** Hésitation sur l'accueil avant que la main et Léo ne montrent le bouton vert. */
internal const val HOME_HINT_MS = 9_000L

/** Ce que l'enfant peut faire depuis l'accueil, et le parent. */
@Immutable
class HomeActions(
    val onQuickPlay: () -> Unit = {},
    val onOpenGame: (SessionMode) -> Unit = {},
    val onOpenLessons: (SessionMode) -> Unit = {},
    val onOpenAlphabet: () -> Unit = {},
    val onOpenSlate: () -> Unit = {},
    val onOpenImagier: () -> Unit = {},
    val onRepeat: () -> Unit = {},
    val onLeoTrick: (LeoTrick) -> Unit = {},
    val onNameTap: () -> Unit = {},
    val onIdleReminder: () -> Unit = {},
    val onOpenParents: () -> Unit = {},
)

/**
 * Accueil de la zone enfant :
 * - Aucun texte d'interface (seuls le prénom de l'enfant et le contenu d'apprentissage apparaissent).
 * - Léo se tient sur sa colline, dans la saison et l'heure du moment ([outside]) ; il fait un tour chaque fois qu'on le touche.
 * - Une action évidente, le grand bouton vert « Jouer », puis une carte par activité ([HomeDoors]) : tout s'ouvre en une touche, sans page intermédiaire.
 * - Cadenas discret des parents : un appui, puis un nombre écrit en lettres à taper en chiffres.
 * - Si l'enfant hésite, une main montre le bouton « Jouer » et Léo redit quoi faire, une seule fois.
 *   [parentNews] : ce qui les attend, une mise à jour ou un conseil.
 * - Gros bouton « Réécouter » (≥ 64 dp, 72 dp sur tablette) toujours en haut, du côté de la main de l'enfant ([forHand]).
 */
@Composable
fun ChildHomeScreen(
    state: ChildHomeState,
    actions: HomeActions,
    parentNews: String? = null,
    outside: Outside = remember { Outside.at(LocalDateTime.now()) },
) {
    var touches by remember { mutableIntStateOf(0) }
    var leo by remember { mutableStateOf(Rect.Zero) }
    val showHand = rememberPlayHint(touches, state, actions.onIdleReminder)

    ChildScreen(
        background = World.HOME.page,
        gap = adaptive(phone = 10.dp, compact = 6.dp, tablet = 14.dp),
        modifier = Modifier.onAnyTouch { touches++ },
        backdrop = Modifier.outside(outside) { leo },
    ) {
        MenuTopBar(state, parentNews, actions)
        HeroAndDoors(state, actions, showHand, onLeoPlaced = { leo = it.boundsInRoot() }, Modifier.weight(1f).fillMaxWidth())
    }
}

/**
 * Vrai quand l'enfant hésite sur l'accueil. Une fois montrée, la main reste jusqu'au prochain appui, même pendant
 * que Léo parle ; [onIdleReminder] n'est appelé qu'une fois par passage sur l'écran.
 */
@Composable
private fun rememberPlayHint(touches: Int, state: ChildHomeState, onIdleReminder: () -> Unit): Boolean {
    val hesitating = rememberIdle(touches to state.speaking, HOME_HINT_MS, enabled = !state.speaking)
    var reminded by remember { mutableStateOf(false) }
    var handShown by remember { mutableStateOf(false) }
    LaunchedEffect(hesitating) {
        if (!hesitating) return@LaunchedEffect
        handShown = true
        if (!reminded) {
            reminded = true
            onIdleReminder()
        }
    }
    LaunchedEffect(touches) { handShown = false }
    return handShown
}

/** Léo et son bouton vert, puis les cartes : côte à côte en paysage, l'un sous l'autre en portrait. */
@Composable
private fun HeroAndDoors(state: ChildHomeState, actions: HomeActions, showHand: Boolean, onLeoPlaced: (LayoutCoordinates) -> Unit, modifier: Modifier) {
    val hero: @Composable (Modifier) -> Unit = { HeroStage(state.speaking, showHand, actions.onLeoTrick, actions.onQuickPlay, onLeoPlaced, it) }
    if (LocalIsTwoPane.current) {
        Row(
            modifier,
            horizontalArrangement = Arrangement.spacedBy(adaptive(phone = 20.dp, compact = 14.dp, tablet = 20.dp)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            hero(Modifier.width(adaptive(phone = 248.dp, compact = 180.dp, tablet = 320.dp)).fillMaxHeight())
            HomeDoors(state, actions, Modifier.weight(1f).fillMaxHeight())
        }
    } else {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(adaptive(phone = 12.dp, tablet = 18.dp))) {
            hero(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp))
            HomeDoors(state, actions, Modifier.weight(1f).fillMaxWidth())
        }
    }
}
