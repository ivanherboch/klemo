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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.ThemeId
import com.ivanherboch.klemo.content.initialOfName
import com.ivanherboch.klemo.ui.ChildScreen
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.World
import com.ivanherboch.klemo.ui.adaptive
import com.ivanherboch.klemo.ui.onAnyTouch
import com.ivanherboch.klemo.ui.rememberIdle

/** Hésitation sur l'accueil avant que la main et Léo ne montrent le bouton vert. */
internal const val HOME_HINT_MS = 9_000L

/**
 * Écran principal de la zone enfant :
 * - Aucun texte d'interface (seuls le prénom de l'enfant et le contenu d'apprentissage apparaissent).
 * - Fond uni très clair : seuls Léo, le bouton vert et les cartes attirent l'œil.
 * - Léo le renardeau et son grand bouton vert « Jouer ».
 * - De 4 à 6 énormes cartes de couleur, selon la classe, sans défilement ; chaque couleur suit l'enfant dans l'univers.
 * - Cadenas discret des parents : appui long puis question écrite. Un appui court ne fait que répondre
 *   « C'est pour les grands ! » et affiche brièvement le mode d'emploi, à l'écrit, pour l'adulte.
 * - Si l'enfant hésite, une main montre le bouton « Jouer » et Léo redit quoi faire, une seule fois.
 * - Gros bouton « Réécouter » (≥ 64 dp, 72 dp sur tablette) toujours en haut à droite.
 */
@Composable
fun ChildHomeScreen(
    state: ChildHomeState,
    hasUpdateAvailable: Boolean = false,
    onOpenMenu: () -> Unit,
    onSelectSpace: (ChildSpace) -> Unit,
    onBackToMenu: () -> Unit,
    onRepeat: () -> Unit,
    onQuickPlay: () -> Unit,
    onOpenGame: (SessionMode) -> Unit,
    onOpenLessons: (SessionMode) -> Unit,
    onOpenRoom: (ThemeId) -> Unit,
    onOpenAlphabet: () -> Unit,
    onOpenSlate: () -> Unit = {},
    onNameTap: () -> Unit = {},
    onParentLockTap: () -> Unit = {},
    onIdleReminder: () -> Unit = {},
) {
    var touches by remember { mutableIntStateOf(0) }
    val showHand = rememberPlayHint(touches, state, onIdleReminder)
    if (state.space != ChildSpace.MENU) BackHandler(onBack = onBackToMenu)

    ChildScreen(
        background = if (state.space == ChildSpace.HOUSE) World.HOUSE.page else World.HOME.page,
        gap = adaptive(phone = 10.dp, compact = 6.dp, tablet = 14.dp),
        modifier = Modifier.onAnyTouch { touches++ },
    ) {
        when (state.space) {
            ChildSpace.MENU -> MenuTopBar(state, hasUpdateAvailable, onOpenMenu, onParentLockTap, onNameTap, onRepeat)
            ChildSpace.HOUSE -> HouseTopBar(state, onBack = onBackToMenu, onPlay = { onOpenGame(SessionMode.DISCOVER) }, onRepeat = onRepeat)
        }
        AnimatedContent(
            targetState = state.space,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "childSpace",
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) { space ->
            when (space) {
                ChildSpace.MENU -> MenuSpace(
                    state = state,
                    showHand = showHand,
                    onLeoClick = onRepeat,
                    onQuickPlay = onQuickPlay,
                    onOpenGame = onOpenGame,
                    onOpenLessons = onOpenLessons,
                    onOpenAlphabet = onOpenAlphabet,
                    onOpenHouse = { onSelectSpace(ChildSpace.HOUSE) },
                    onOpenSlate = onOpenSlate,
                )
                ChildSpace.HOUSE -> HouseSpace(state.unlockedStep, onOpenRoom)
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

/** Léo et son bouton vert, puis les cartes de couleur : côte à côte en paysage, l'un sous l'autre en portrait. */
@Composable
private fun MenuSpace(
    state: ChildHomeState,
    showHand: Boolean,
    onLeoClick: () -> Unit,
    onQuickPlay: () -> Unit,
    onOpenGame: (SessionMode) -> Unit,
    onOpenLessons: (SessionMode) -> Unit,
    onOpenAlphabet: () -> Unit,
    onOpenHouse: () -> Unit,
    onOpenSlate: () -> Unit,
) {
    val hero: @Composable (Modifier) -> Unit = { HeroStage(state.speaking, showHand, onLeoClick, onQuickPlay, it) }
    val cards: @Composable (Modifier) -> Unit = {
        MenuGrid(
            style = state.letterStyle,
            level = state.level,
            step = state.activeTargetStep,
            onOpenAlphabet = onOpenAlphabet,
            onOpenGame = onOpenGame,
            onOpenLessons = onOpenLessons,
            onOpenHouse = onOpenHouse,
            onOpenSlate = onOpenSlate,
            initial = initialOfName(state.activeProfile?.name.orEmpty()).letter,
            modifier = it,
        )
    }
    if (LocalIsTwoPane.current) {
        Row(
            Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(adaptive(phone = 20.dp, compact = 14.dp, tablet = 20.dp)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            hero(Modifier.width(adaptive(phone = 248.dp, compact = 180.dp, tablet = 320.dp)).fillMaxHeight())
            cards(Modifier.weight(1f).fillMaxHeight())
        }
    } else {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(adaptive(phone = 12.dp, tablet = 18.dp))) {
            hero(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp))
            cards(Modifier.weight(1f).fillMaxWidth())
        }
    }
}
