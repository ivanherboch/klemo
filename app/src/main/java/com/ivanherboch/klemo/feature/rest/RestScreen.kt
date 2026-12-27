package com.ivanherboch.klemo.feature.rest

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.feature.home.ParentCorner
import com.ivanherboch.klemo.ui.BedsideLamp
import com.ivanherboch.klemo.ui.ChildScreen
import com.ivanherboch.klemo.ui.HandHint
import com.ivanherboch.klemo.ui.KlemoGreen
import com.ivanherboch.klemo.ui.KlemoPillButton
import com.ivanherboch.klemo.ui.KlemoVeil
import com.ivanherboch.klemo.ui.LeoInBed
import com.ivanherboch.klemo.ui.LocalCompactHeight
import com.ivanherboch.klemo.ui.LocalFeedback
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.LocalLeftHanded
import com.ivanherboch.klemo.ui.MoonAfterSunset
import com.ivanherboch.klemo.ui.MoonPath
import com.ivanherboch.klemo.ui.NIGHT_FALLS_MS
import com.ivanherboch.klemo.ui.NightBlue
import com.ivanherboch.klemo.ui.PreloadBedroom
import com.ivanherboch.klemo.ui.SleepyLeo
import com.ivanherboch.klemo.ui.SunThenMoon
import com.ivanherboch.klemo.ui.WINDOW_RATIO
import com.ivanherboch.klemo.ui.adaptive
import com.ivanherboch.klemo.ui.card
import com.ivanherboch.klemo.ui.forHand
import com.ivanherboch.klemo.ui.rememberAnimationsEnabled
import com.ivanherboch.klemo.ui.squish
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay

/** Si l'enfant n'éteint pas la lampe, elle finit par s'éteindre toute seule. */
internal const val LAMP_WAIT_MS = 25_000L

private val EveningWall = Color(0xFFA996D6)
private val NightWall = Color(0xFF2A3163)

@Immutable
class RestActions(
    val onLampOff: () -> Unit = {},
    val onAsk: () -> Unit = {},
    val onOpenParents: () -> Unit = {},
)

/**
 * Léo est au lit : on ne joue plus, et l'enfant comprend pourquoi. D'abord la lampe est allumée, et c'est lui qui l'éteint ; ensuite, la lune avance vers
 * le soleil, et quand elle l'atteint l'accueil revient. Ni bouton vert, ni compte à rebours en chiffres. Le cadenas reste là pour les parents.
 */
@Composable
fun RestScreen(state: PlayTimeState, actions: RestActions) {
    // « Retour » n'y change rien : Léo dort.
    BackHandler(onBack = actions.onAsk)
    PreloadBedroom()
    LaunchedEffect(state.lampOn) {
        if (state.lampOn) {
            delay(LAMP_WAIT_MS)
            actions.onLampOff()
        }
    }
    val animate = rememberAnimationsEnabled()
    val wall by animateColorAsState(if (state.lampOn) EveningWall else NightWall, tween(if (animate) NIGHT_FALLS_MS else 0), label = "nightFalls")
    val bed: @Composable (Modifier) -> Unit = { m ->
        Box(
            m
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClick = actions.onAsk)
                .semantics { contentDescription = if (state.lampOn) "Léo est au lit, il a sommeil" else "Léo dort" },
        ) {
            LeoInBed(awake = state.lampOn, Modifier.fillMaxSize())
        }
    }
    val below: @Composable (Modifier) -> Unit = { m ->
        // La lampe s'éteint sous le doigt, puis laisse sa place à la lune.
        AnimatedContent(
            targetState = state.lampOn,
            modifier = m,
            transitionSpec = {
                if (animate) fadeIn(tween(700, delayMillis = 1_300)) togetherWith fadeOut(tween(500, delayMillis = 900)) else EnterTransition.None togetherWith ExitTransition.None
            },
            label = "lampThenMoon",
        ) { evening ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (evening) LampKey(on = state.lampOn, actions.onLampOff) else MoonWindow(state, actions.onAsk)
            }
        }
    }
    ChildScreen(gap = adaptive(phone = 12.dp, compact = 4.dp, tablet = 20.dp), backdrop = { Box(Modifier.fillMaxSize().background(wall)) }) {
        ParentCorner(onOpen = actions.onOpenParents)
        if (LocalIsTwoPane.current) {
            Row(Modifier.weight(1f).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = forHand(Arrangement.spacedBy(adaptive(phone = 20.dp, tablet = 40.dp)))) {
                bed(Modifier.weight(1f).fillMaxHeight())
                below(Modifier.weight(1f).fillMaxHeight())
            }
        } else {
            bed(Modifier.weight(1f).fillMaxWidth())
            below(Modifier.fillMaxWidth().height(adaptive(phone = 210.dp, tablet = 340.dp)))
        }
    }
}

/** L'heure du réveil, pour l'adulte seulement. */
internal fun clockTime(ms: Long, zone: ZoneId = ZoneId.systemDefault()): String = CLOCK.format(Instant.ofEpochMilli(ms).atZone(zone))

private val CLOCK = DateTimeFormatter.ofPattern("H 'h' mm")

/** La lampe elle-même est la touche : elle s'écrase un peu sous le doigt, et la main la montre tant qu'elle est allumée. */
@Composable
private fun LampKey(on: Boolean, onClick: () -> Unit) = Box {
    val feedback = LocalFeedback.current
    val source = remember { MutableInteractionSource() }
    BedsideLamp(
        on,
        Modifier
            .size(adaptive(phone = 206.dp, compact = 200.dp, tablet = 390.dp))
            .squish(source, on)
            .clickable(interactionSource = source, indication = null, enabled = on, role = Role.Button) {
                feedback?.key()
                onClick()
            }
            .semantics { contentDescription = "Éteindre la lampe" },
    )
    if (on) {
        val left = LocalLeftHanded.current
        HandHint(Modifier.align(if (left) Alignment.CenterStart else Alignment.CenterEnd).offset(y = adaptive(phone = 14.dp, tablet = 22.dp)), size = adaptive(phone = 60.dp, tablet = 84.dp))
    }
}

@Composable
private fun MoonWindow(state: PlayTimeState, onClick: () -> Unit) = MoonPath(
    state.nightDone,
    Modifier
        .widthIn(max = adaptive(phone = 480.dp, tablet = 760.dp))
        .aspectRatio(WINDOW_RATIO)
        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClick = onClick)
        .semantics { contentDescription = "La lune avance vers le soleil" },
)

/**
 * Léo prévient, avant de commencer le dernier jeu ou entre deux pages : en pyjama, il bâille. Une seule touche, la flèche verte : l'enfant a compris.
 * Encore un petit moment, la carte est claire : le soleil d'abord, la lune ensuite. Un dernier jeu, la nuit est déjà tombée sur la carte, et le geste
 * « retour » ne l'efface pas : Léo redit seulement que c'est le dernier.
 */
@Composable
fun RestNoticeOverlay(notice: RestNotice, onAccept: () -> Unit, onRepeat: () -> Unit) {
    val last = notice == RestNotice.LAST_GAME
    BackHandler(onBack = if (last) onRepeat else onAccept)
    PreloadBedroom()
    val compact = LocalCompactHeight.current
    Box(
        Modifier
            .fillMaxSize()
            .background(KlemoVeil)
            // Le voile absorbe les appuis à côté de la carte.
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .padding(20.dp)
                .widthIn(max = adaptive(phone = 420.dp, tablet = 560.dp))
                .card(if (last) NightBlue else Color.White, elevation = 12.dp, shape = RoundedCornerShape(adaptive(phone = 40.dp, tablet = 52.dp)))
                .padding(if (compact) 14.dp else 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 20.dp),
        ) {
            SleepyLeo(adaptive(phone = 168.dp, compact = 104.dp, tablet = 230.dp), contentDescription = "Léo a sommeil, touche pour réécouter", onClick = onRepeat)
            val sky = Modifier.widthIn(max = adaptive(phone = 260.dp, compact = 230.dp, tablet = 400.dp)).fillMaxWidth(0.9f).height(adaptive(phone = 84.dp, compact = 60.dp, tablet = 120.dp))
            if (last) MoonAfterSunset(sky) else SunThenMoon(sky)
            KlemoPillButton(
                color = KlemoGreen,
                onClick = onAccept,
                modifier = Modifier.fillMaxWidth(),
                height = if (compact) 64.dp else 80.dp,
                icon = Icons.AutoMirrored.Rounded.ArrowForward,
                iconSize = 44.dp,
                contentDescription = "J'ai compris, je continue",
            )
        }
    }
}

/** Un parent joue avec l'enfant depuis un bon moment : rappelé en passant, sans rien arrêter. */
@Composable
internal fun TogetherReminder(minutes: Int, modifier: Modifier = Modifier) {
    val c = LocalKlemo.current
    Text(
        "$minutes min à deux",
        color = c.text,
        style = MaterialTheme.typography.labelLarge,
        modifier = modifier.navigationBarsPadding().padding(12.dp).background(c.surface.copy(alpha = 0.94f), CircleShape).padding(horizontal = 14.dp, vertical = 8.dp),
    )
}
