package com.ivanherboch.klemo.feature.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.ivanherboch.klemo.content.AVATAR_RES
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.ui.Avatar
import com.ivanherboch.klemo.ui.ChildBackButton
import com.ivanherboch.klemo.ui.ChildRepeatButton
import com.ivanherboch.klemo.ui.KlemoBlue
import com.ivanherboch.klemo.ui.KlemoGreen
import com.ivanherboch.klemo.ui.KlemoOrange
import com.ivanherboch.klemo.ui.LivelyCanvas
import com.ivanherboch.klemo.ui.LocalFeedback
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.PillShape
import com.ivanherboch.klemo.ui.ToyKey
import com.ivanherboch.klemo.ui.adaptive
import com.ivanherboch.klemo.ui.fontForStyle
import com.ivanherboch.klemo.ui.formatForStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

/** Durée d'appui sur le cadenas : naturelle pour un adulte, trop longue pour un appui d'enfant. */
internal const val PARENT_HOLD_MS = 2_000L

/** Temps d'affichage du mode d'emploi du cadenas après un appui court. */
private const val PARENT_HELP_MS = 4_000L

/** Barre de l'accueil : cadenas des parents · prénom de l'enfant · Réécouter. */
@Composable
internal fun MenuTopBar(
    state: ChildHomeState,
    parentNews: String?,
    actions: HomeActions,
) {
    val help = rememberParentHelp()
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ParentLockButton(
            news = parentNews,
            onShortTap = {
                help.show()
                actions.onParentLockTap()
            },
            onOpen = actions.onOpenParents,
        )
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            val profile = state.activeProfile
            when {
                help.shown -> ParentMessage("Parents : gardez le doigt sur le cadenas")
                state.offlineFrenchAvailable == false -> ParentMessage("Parents : voix française à installer")
                profile != null -> NameTag(profile, state.letterStyle, actions.onNameTap)
            }
        }
        ChildRepeatButton(mediaVolumeZero = state.mediaVolumeZero, onRepeat = actions.onRepeat)
    }
}

/** Mode d'emploi du cadenas, à l'écrit, affiché un moment après un appui court. */
@Stable
private class ParentHelp {
    var taps by mutableIntStateOf(0)
        private set
    var shown by mutableStateOf(false)

    fun show() {
        taps++
    }
}

@Composable
private fun rememberParentHelp(): ParentHelp {
    val help = remember { ParentHelp() }
    LaunchedEffect(help.taps) {
        if (help.taps > 0) {
            help.shown = true
            delay(PARENT_HELP_MS)
            help.shown = false
        }
    }
    return help
}

/** Le cadenas seul, quand il n'y a plus rien d'autre à toucher ; [message] s'affiche après un appui court. */
@Composable
internal fun ParentCorner(message: String, onShortTap: () -> Unit, onOpen: () -> Unit) {
    val help = rememberParentHelp()
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ParentLockButton(
            news = null,
            onShortTap = {
                help.show()
                onShortTap()
            },
            onOpen = onOpen,
        )
        if (help.shown) ParentMessage(message)
    }
}

/** Quelques mots écrits pour l'adulte, à la place du prénom. */
@Composable
private fun ParentMessage(text: String) = Text(
    text,
    color = LocalKlemo.current.text,
    fontSize = adaptive(phone = 14.sp, tablet = 18.sp),
    fontWeight = FontWeight.SemiBold,
    textAlign = TextAlign.Center,
    maxLines = 2,
    modifier = Modifier
        .clip(PillShape)
        .background(LocalKlemo.current.surface)
        .padding(horizontal = adaptive(phone = 12.dp, tablet = 16.dp), vertical = adaptive(phone = 6.dp, tablet = 8.dp)),
)

/** Au-delà, le prénom prend la place du compagnon. */
private const val LONG_NAME = 10
private val AFTER_FIRST_PART = Regex("([- ])")

/** Les couleurs des lettres du menu et des syllabes, l'une après l'autre. */
private val NAME_INKS = listOf(KlemoOrange, KlemoBlue, Color(0xFF0F766E), Color(0xFF7A3FC0))

/**
 * Le prénom de l'enfant, comme son étiquette en classe : son compagnon, puis ses lettres en couleur, dans l'écriture choisie.
 * Un appui les nomme une à une ; jamais il ne change de profil.
 */
@Composable
private fun NameTag(profile: ChildProfile, style: LetterStyle, onClick: () -> Unit) {
    val height = adaptive(phone = 52.dp, tablet = 64.dp)
    // Un prénom long prend toute la place, et un prénom composé passe à la ligne : jamais de points de suspension ni de mot coupé.
    val long = profile.name.length > LONG_NAME
    val name = formatForStyle(profile.name, style).let { if (long) it.replaceFirst(AFTER_FIRST_PART, "$1\n") else it }
    ToyKey(
        contentDescription = "Ton prénom : ${profile.name}, touche pour entendre ses lettres",
        onClick = onClick,
        shape = PillShape,
        modifier = Modifier.height(height),
    ) {
        Row(
            Modifier.padding(start = if (long) 14.dp else 5.dp, end = adaptive(phone = 14.dp, tablet = 22.dp)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(adaptive(phone = 8.dp, tablet = 12.dp)),
        ) {
            if (!long && profile.avatarId in AVATAR_RES) Avatar(profile.avatarId, size = height - 10.dp)
            BasicText(
                buildAnnotatedString {
                    var ink = 0
                    for (letter in name) {
                        val color = NAME_INKS[ink % NAME_INKS.size]
                        withStyle(SpanStyle(color = color)) { append(letter) }
                        if (letter.isLetter()) ink++
                    }
                },
                style = TextStyle(
                    fontFamily = fontForStyle(style),
                    fontWeight = FontWeight.Bold,
                    letterSpacing = if (style == LetterStyle.CURSIVE || long) 0.sp else 1.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = if (style == LetterStyle.CURSIVE) TextUnit.Unspecified else 1.1.em,
                ),
                maxLines = if (long) 2 else 1,
                softWrap = false,
                autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = adaptive(phone = 28.sp, tablet = 34.sp), stepSize = 1.sp),
                // La cursive a de longues hampes et de longs jambages : elle occupe toute la hauteur de l'étiquette.
                modifier = Modifier.weight(1f, fill = false).heightIn(max = height),
            )
        }
    }
}

/**
 * Cadenas de l'Espace parents : il faut le garder appuyé
 * [PARENT_HOLD_MS] ; un anneau se remplit pendant l'appui. TalkBack l'ouvre par un double appui, sans maintien
 * (la question écrite protège toujours l'entrée). [news] : ce qui attend les parents ; une pastille verte le signale.
 */
@Composable
private fun ParentLockButton(news: String?, onShortTap: () -> Unit, onOpen: () -> Unit) {
    val c = LocalKlemo.current
    val fb = LocalFeedback.current
    val currentShortTap by rememberUpdatedState(onShortTap)
    val currentOpen by rememberUpdatedState(onOpen)
    var holding by remember { mutableStateOf(false) }
    val ring = remember { Animatable(0f) }
    LaunchedEffect(holding) {
        if (holding) ring.animateTo(1f, tween(PARENT_HOLD_MS.toInt(), easing = LinearEasing)) else ring.snapTo(0f)
    }
    Box(
        Modifier
            .size(adaptive(phone = 52.dp, tablet = 58.dp))
            .clip(CircleShape)
            .background(c.surface)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown()
                    holding = true
                    var ended = false
                    var tapped = false
                    // Le délai fait foi, pas l'anneau : couper les animations n'ouvre pas le cadenas.
                    withTimeoutOrNull(PARENT_HOLD_MS) {
                        tapped = waitForUpOrCancellation() != null
                        ended = true
                    }
                    holding = false
                    if (!ended) {
                        fb?.key()
                        currentOpen()
                    } else if (tapped) {
                        currentShortTap()
                    }
                }
            }
            .semantics {
                role = Role.Button
                contentDescription = if (news != null) "Espace parents, $news" else "Espace parents"
                onClick(label = "Ouvrir") {
                    currentOpen()
                    true
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        LivelyCanvas(Modifier.fillMaxSize().padding(3.dp)) {
            if (ring.value > 0f) {
                drawArc(
                    color = c.blue,
                    startAngle = -90f,
                    sweepAngle = 360f * ring.value,
                    useCenter = false,
                    style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }
        Icon(Icons.Rounded.Lock, contentDescription = null, tint = c.muted, modifier = Modifier.size(adaptive(phone = 24.dp, tablet = 28.dp)))
        if (news != null) {
            Box(
                Modifier
                    .align(BiasAlignment(0.55f, -0.55f))
                    .size(adaptive(phone = 12.dp, tablet = 14.dp))
                    .clip(CircleShape)
                    .background(KlemoGreen),
            )
        }
    }
}

/** Barre d'une page du menu : retour, [play] pour jouer avec ce qu'on y voit s'il y a lieu, et Réécouter. */
@Composable
internal fun SpaceTopBar(state: ChildHomeState, onBack: () -> Unit, onRepeat: () -> Unit, play: (@Composable () -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        ChildBackButton(onClick = onBack, contentDescription = "Retour au grand menu")
        play?.invoke()
        ChildRepeatButton(mediaVolumeZero = state.mediaVolumeZero, onRepeat = onRepeat)
    }
}
