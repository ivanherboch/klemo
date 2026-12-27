package com.ivanherboch.klemo.feature.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.ui.ChildScreen
import com.ivanherboch.klemo.ui.KlemoGreen
import com.ivanherboch.klemo.ui.LeoTrick
import com.ivanherboch.klemo.ui.LocalFeedback
import com.ivanherboch.klemo.ui.LocalLeftHanded
import com.ivanherboch.klemo.ui.Outside
import com.ivanherboch.klemo.ui.PillShape
import com.ivanherboch.klemo.ui.Scenery
import com.ivanherboch.klemo.ui.SlideTolerance
import com.ivanherboch.klemo.ui.World
import com.ivanherboch.klemo.ui.adaptive
import com.ivanherboch.klemo.ui.onAnyTouch
import com.ivanherboch.klemo.ui.rememberIdle
import java.time.LocalDateTime
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Hésitation sur l'accueil avant que la main et Léo ne montrent la flèche verte. */
internal const val HOME_HINT_MS = 20_000L

/** L'accueil tourne en rond : la flèche verte, les activités, la flèche verte… Personne n'arrivera au bout. */
private const val ROUND = 2_000

/** Il faut un vrai glissement pour tourner la page : plus court, c'est un appui maladroit sur la flèche verte, et il compte. */
private val PAGE_SLIDE = 44.dp

private val Int.isGames: Boolean get() = this % 2 == 1

/** Ce que l'enfant peut faire depuis l'accueil, et le parent. */
@Immutable
class HomeActions(
    val onQuickPlay: () -> Unit = {},
    val onOpenGame: (SessionMode) -> Unit = {},
    val onOpenLessons: (SessionMode) -> Unit = {},
    val onOpenAlphabet: () -> Unit = {},
    val onOpenSlate: () -> Unit = {},
    val onOpenImagier: () -> Unit = {},
    /** L'enfant a glissé vers les activités (vrai), ou il est revenu à la flèche verte. */
    val onTurnTo: (Boolean) -> Unit = {},
    val onRepeat: () -> Unit = {},
    val onLeoTrick: (LeoTrick) -> Unit = {},
    val onNameTap: () -> Unit = {},
    /** Le doigt reste sur le prénom : un frère ou une sœur veut prendre la place. */
    val onNameHold: () -> Unit = {},
    val onIdleReminder: () -> Unit = {},
    val onOpenParents: () -> Unit = {},
)

/**
 * Accueil de la zone enfant, en deux pages et sans aucun texte d'interface (seuls le prénom de l'enfant et ce qu'il apprend apparaissent) :
 * - Léo et la grande flèche verte ([HeroStage]). Il n'y a rien d'autre à choisir : elle compose la séance, et c'est là qu'on arrive toujours ;
 * - une carte par activité ([HomeDoors]), à un glissement du doigt, vers la gauche comme vers la droite : l'enfant ne peut pas se tromper de sens.
 *   Le même geste ramène à la flèche verte ; les deux petits signes du bas ([PageSigns]) disent où l'on est, et se touchent.
 *
 * Le cadenas des parents, le prénom et « Réécouter » restent en haut. Derrière, un seul paysage, dans la saison et l'heure du moment ([Scenery]).
 * Si l'enfant hésite devant la flèche verte, une main la montre et Léo redit quoi faire, une seule fois.
 * [parentNews] : ce qui attend les parents, une mise à jour ou un conseil.
 */
@Composable
fun ChildHomeScreen(
    state: ChildHomeState,
    actions: HomeActions,
    parentNews: String? = null,
    speaking: State<Boolean> = remember { mutableStateOf(false) },
    outside: Outside = remember { Outside.at(LocalDateTime.now()) },
) {
    var touches by remember { mutableIntStateOf(0) }
    var leo by remember { mutableStateOf(Rect.Zero) }
    val pages = rememberPagerState(initialPage = ROUND / 2 + if (state.atGames) 1 else 0) { ROUND }
    val atGames = pages.currentPage.isGames
    val showHand = rememberPlayHint(touches, speaking.value, enabled = !atGames, actions.onIdleReminder)
    val scope = rememberCoroutineScope()
    val turn: () -> Unit = { scope.launch { pages.animateScrollToPage(pages.currentPage + if (atGames) -1 else 1) } }

    val turnTo by rememberUpdatedState(actions.onTurnTo)
    LaunchedEffect(pages) { snapshotFlow { pages.settledPage }.map { it.isGames }.distinctUntilChanged().drop(1).collect { turnTo(it) } }
    // Un autre enfant, ou Léo qui se réveille : on repart de la flèche verte.
    LaunchedEffect(state.atGames) { if (state.atGames != pages.settledPage.isGames) pages.scrollToPage(ROUND / 2 + if (state.atGames) 1 else 0) }
    BackHandler(enabled = atGames, onBack = turn)

    ChildScreen(
        gap = adaptive(phone = 10.dp, compact = 4.dp, tablet = 14.dp),
        modifier = Modifier.onAnyTouch { touches++ },
        backdrop = { Scenery(outside) { leo } },
    ) {
        MenuTopBar(state, parentNews, actions)
        HomePages(pages, state, actions, speaking, showHand, onLeoPlaced = { leo = it }, Modifier.weight(1f))
        PageSigns(atGames, onTurn = turn, Modifier.align(Alignment.CenterHorizontally))
    }
}

/** Les deux pages, qui glissent d'un bord à l'autre de l'écran devant un paysage immobile. */
@Composable
private fun HomePages(
    pages: PagerState,
    state: ChildHomeState,
    actions: HomeActions,
    speaking: State<Boolean>,
    showHand: Boolean,
    onLeoPlaced: (Rect) -> Unit,
    modifier: Modifier,
) = SlideTolerance(with(LocalDensity.current) { PAGE_SLIDE.toPx() }) {
    val margin = adaptive(phone = 14.dp, tablet = 24.dp)
    val density = LocalDensity.current
    val leftHanded = LocalLeftHanded.current
    HorizontalPager(
        state = pages,
        modifier = modifier
            .overflow(margin)
            .onPlaced { at ->
                with(density) {
                    val layout = HeroLayout((at.size.width.toDp() - margin * 2), at.size.height.toDp())
                    val side = layout.leo.toPx()
                    onLeoPlaced(Rect(at.positionInRoot() + Offset((margin + layout.leoLeft(leftHanded)).toPx(), layout.leoTop.toPx()), Size(side, side)))
                }
            },
    ) { page ->
        val full = Modifier.fillMaxSize().padding(horizontal = margin)
        if (page.isGames) {
            HomeDoors(state, actions, full)
        } else {
            HeroStage(speaking, showHand, actions.onLeoTrick, actions.onQuickPlay, full)
        }
    }
}

/** Déborde de [margin] de chaque côté : ce qui glisse sort de l'écran, pas d'un cadre. */
private fun Modifier.overflow(margin: Dp): Modifier = layout { measurable, constraints ->
    val extra = margin.roundToPx()
    val width = constraints.maxWidth + extra * 2
    val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
    layout(constraints.maxWidth, placeable.height) { placeable.place(-extra, 0) }
}

/** Où l'on est, et ce qu'il y a à côté : un rond vert pour la flèche, quatre petites cartes pour les activités. Les toucher tourne la page. */
@Composable
private fun PageSigns(atGames: Boolean, onTurn: () -> Unit, modifier: Modifier = Modifier) {
    val fb = LocalFeedback.current
    Row(
        modifier
            .height(48.dp)
            .clip(PillShape)
            .clickable(role = Role.Button) {
                fb?.key()
                onTurn()
            }
            .semantics { contentDescription = if (atGames) "Revenir à la flèche verte" else "Toutes les activités" }
            .padding(vertical = 6.dp, horizontal = 8.dp)
            .background(Color.White.copy(alpha = 0.72f), PillShape)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.signOf(here = !atGames).background(KlemoGreen, CircleShape))
        FourCards(Modifier.signOf(here = atGames))
    }
}

private fun Modifier.signOf(here: Boolean): Modifier = alpha(if (here) 1f else 0.4f).size(if (here) 22.dp else 16.dp)

@Composable
private fun FourCards(modifier: Modifier) = Box(modifier) {
    val spots = listOf(Alignment.TopStart, Alignment.TopEnd, Alignment.BottomStart, Alignment.BottomEnd)
    for ((world, spot) in listOf(World.LETTERS, World.SLATE, World.NUMBERS, World.TOYS).zip(spots)) {
        Box(Modifier.align(spot).fillMaxSize(0.44f).background(world.tile, RoundedCornerShape(30)))
    }
}

/**
 * Vrai quand l'enfant hésite devant la flèche verte. La main ne se montre qu'une fois par passage sur l'écran, avec [onIdleReminder] : elle aide,
 * elle ne rappelle pas l'enfant à jouer. Elle reste jusqu'au prochain appui, même pendant que Léo parle.
 */
@Composable
private fun rememberPlayHint(touches: Int, speaking: Boolean, enabled: Boolean, onIdleReminder: () -> Unit): Boolean {
    var reminded by remember { mutableStateOf(false) }
    val hesitating = rememberIdle(touches to speaking, HOME_HINT_MS, enabled = enabled && !speaking && !reminded)
    var handShown by remember { mutableStateOf(false) }
    LaunchedEffect(hesitating) {
        if (!hesitating) return@LaunchedEffect
        handShown = true
        reminded = true
        onIdleReminder()
    }
    LaunchedEffect(touches) { handShown = false }
    return handShown
}
