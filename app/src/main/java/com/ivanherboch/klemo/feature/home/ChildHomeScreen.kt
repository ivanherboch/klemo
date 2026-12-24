package com.ivanherboch.klemo.feature.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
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
import com.ivanherboch.klemo.content.ThemeId
import com.ivanherboch.klemo.ui.ChildScreen
import com.ivanherboch.klemo.ui.LeoTrick
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.Outside
import com.ivanherboch.klemo.ui.PlayPill
import com.ivanherboch.klemo.ui.World
import com.ivanherboch.klemo.ui.adaptive
import com.ivanherboch.klemo.ui.hills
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
    val onSelectSpace: (ChildSpace) -> Unit = {},
    val onBackToMenu: () -> Unit = {},
    val onOpenRoom: (ThemeId) -> Unit = {},
    val onRepeat: () -> Unit = {},
    val onLeoTrick: (LeoTrick) -> Unit = {},
    val onNameTap: () -> Unit = {},
    val onIdleReminder: () -> Unit = {},
    val onParentLockTap: () -> Unit = {},
    val onOpenParents: () -> Unit = {},
)

/**
 * Accueil de la zone enfant et ses étagères, les lettres, les nombres avec les jouets, et l'imagier :
 * - Aucun texte d'interface (seuls le prénom de l'enfant et le contenu d'apprentissage apparaissent).
 * - Léo se tient sur sa colline, dans la saison et l'heure du moment ([outside]) ; il fait un tour chaque fois qu'on le touche.
 * - Une action évidente, le grand bouton vert « Jouer », et quatre cartes, jamais plus, les mêmes de la moyenne section au CP.
 * - Cadenas discret des parents : appui long puis question écrite. Un appui court ne fait que répondre
 *   « C'est pour les grands ! » et affiche brièvement le mode d'emploi, à l'écrit, pour l'adulte.
 * - Si l'enfant hésite, une main montre le bouton « Jouer » et Léo redit quoi faire, une seule fois.
 *   [parentNews] : ce qui les attend, une mise à jour ou un conseil.
 * - Gros bouton « Réécouter » (≥ 64 dp, 72 dp sur tablette) toujours en haut à droite.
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
    if (state.space != ChildSpace.MENU) BackHandler(onBack = actions.onBackToMenu)
    val world = when (state.space) {
        ChildSpace.MENU -> World.HOME
        ChildSpace.LETTERS -> World.LETTERS
        ChildSpace.NUMBERS -> World.NUMBERS
        ChildSpace.HOUSE -> World.HOUSE
    }

    ChildScreen(
        background = world.page,
        gap = adaptive(phone = 10.dp, compact = 6.dp, tablet = 14.dp),
        modifier = Modifier.onAnyTouch { touches++ },
        backdrop = if (state.space == ChildSpace.MENU) Modifier.outside(outside) { leo } else Modifier.hills(world.page),
    ) {
        when (state.space) {
            ChildSpace.MENU -> MenuTopBar(state, parentNews, actions)
            ChildSpace.LETTERS, ChildSpace.NUMBERS -> SpaceTopBar(state, actions.onBackToMenu, actions.onRepeat)
            ChildSpace.HOUSE -> SpaceTopBar(state, actions.onBackToMenu, actions.onRepeat) {
                PlayPill("Jouer avec les images du monde") { actions.onOpenGame(SessionMode.DISCOVER) }
            }
        }
        AnimatedContent(
            targetState = state.space,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "childSpace",
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) { space ->
            when (space) {
                ChildSpace.MENU -> MenuSpace(state, actions, showHand, onLeoPlaced = { leo = it.boundsInRoot() })
                ChildSpace.LETTERS -> LettersShelf(state, actions)
                ChildSpace.NUMBERS -> NumbersShelf(actions)
                ChildSpace.HOUSE -> HouseSpace(state.unlockedStep, actions.onOpenRoom)
            }
        }
    }
}

/**
 * Vrai quand l'enfant hésite sur l'accueil. Une fois montrée, la main reste jusqu'au prochain appui, même pendant
 * que Léo parle ; [onIdleReminder] n'est appelé qu'une fois par passage sur l'écran.
 */
@Composable
private fun rememberPlayHint(touches: Int, state: ChildHomeState, onIdleReminder: () -> Unit): Boolean {
    val waiting = state.space == ChildSpace.MENU && !state.speaking
    val hesitating = rememberIdle(touches to state.speaking, HOME_HINT_MS, enabled = waiting)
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

/** Léo et son bouton vert, puis les quatre cartes : côte à côte en paysage, l'un sous l'autre en portrait. */
@Composable
private fun MenuSpace(state: ChildHomeState, actions: HomeActions, showHand: Boolean, onLeoPlaced: (LayoutCoordinates) -> Unit) {
    val hero: @Composable (Modifier) -> Unit = { HeroStage(state.speaking, showHand, actions.onLeoTrick, actions.onQuickPlay, onLeoPlaced, it) }
    if (LocalIsTwoPane.current) {
        Row(
            Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(adaptive(phone = 20.dp, compact = 14.dp, tablet = 20.dp)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            hero(Modifier.width(adaptive(phone = 248.dp, compact = 180.dp, tablet = 320.dp)).fillMaxHeight())
            HomeDoors(state, actions, Modifier.weight(1f).fillMaxHeight())
        }
    } else {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(adaptive(phone = 12.dp, tablet = 18.dp))) {
            hero(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp))
            HomeDoors(state, actions, Modifier.weight(1f).fillMaxWidth())
        }
    }
}
