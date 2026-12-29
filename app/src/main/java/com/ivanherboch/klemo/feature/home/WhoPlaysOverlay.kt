package com.ivanherboch.klemo.feature.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.R
import com.ivanherboch.klemo.feature.parent.GATE_IDLE_MS
import com.ivanherboch.klemo.feature.rest.Sibling
import com.ivanherboch.klemo.ui.Avatar
import com.ivanherboch.klemo.ui.Drawing
import com.ivanherboch.klemo.ui.KlemoGreen
import com.ivanherboch.klemo.ui.KlemoVeil
import com.ivanherboch.klemo.ui.LocalFeedback
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.NightBlue
import com.ivanherboch.klemo.ui.adaptive
import com.ivanherboch.klemo.ui.card
import kotlinx.coroutines.delay

/**
 * Qui joue ? Chacun reconnaît son portrait. Pour un enfant en pause, la lune est posée dessus et rien ne se passe : le relais ne sert pas à jouer plus.
 * Toucher à côté referme, sans rien changer ; ne rien toucher aussi : le nombre qui garde ce choix n'aurait plus de sens si l'adulte le laissait ouvert derrière lui.
 * [active] : l'enfant qui jouait.
 */
@Composable
internal fun WhoPlaysOverlay(family: List<Sibling>, active: Long?, onPick: (Sibling?) -> Unit) {
    BackHandler { onPick(null) }
    LaunchedEffect(Unit) {
        delay(GATE_IDLE_MS)
        onPick(null)
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(KlemoVeil)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onPick(null) }
            .semantics { contentDescription = "Fermer, sans changer d'enfant" },
        contentAlignment = Alignment.Center,
    ) {
        FlowRow(
            Modifier
                .padding(adaptive(phone = 12.dp, tablet = 20.dp))
                .widthIn(max = adaptive(phone = 420.dp, compact = 640.dp, tablet = 720.dp))
                .card(elevation = 12.dp, shape = RoundedCornerShape(adaptive(phone = 40.dp, tablet = 52.dp)))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .verticalScroll(rememberScrollState())
                .padding(adaptive(phone = 16.dp, tablet = 32.dp)),
            horizontalArrangement = Arrangement.spacedBy(adaptive(phone = 14.dp, tablet = 26.dp), Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(adaptive(phone = 16.dp, tablet = 26.dp)),
        ) { for (who in family) Face(who, isActive = who.child.id == active, onPick = { onPick(who) }) }
    }
}

@Composable
private fun Face(who: Sibling, isActive: Boolean, onPick: () -> Unit) {
    val fb = LocalFeedback.current
    val size = adaptive(phone = 104.dp, tablet = 168.dp)
    Column(
        Modifier
            .clickable(enabled = !who.isResting, role = Role.Button) {
                fb?.key()
                onPick()
            }
            .clearAndSetSemantics { contentDescription = who.child.name + if (who.isResting) ", Léo dort encore" else if (isActive) ", joue en ce moment" else "" },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box {
            Avatar(who.child.avatarId, size, Modifier.border(6.dp, if (isActive) KlemoGreen else Color.Transparent, CircleShape).padding(9.dp).alpha(if (who.isResting) 0.35f else 1f))
            if (who.isResting) Box(Modifier.align(Alignment.BottomEnd).size(size * 0.42f).background(NightBlue, CircleShape).padding(size * 0.06f)) { Drawing(R.drawable.ciel_lune, Modifier.fillMaxSize()) }
        }
        Text(
            who.child.name,
            color = if (who.isResting) LocalKlemo.current.muted else LocalKlemo.current.text,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = size * 1.2f),
        )
    }
}
