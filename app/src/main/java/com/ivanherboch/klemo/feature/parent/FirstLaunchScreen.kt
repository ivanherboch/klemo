package com.ivanherboch.klemo.feature.parent

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.content.PROFILE_PICTURES
import com.ivanherboch.klemo.content.PlayRule
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.advisedPlay
import com.ivanherboch.klemo.data.sync.SyncState
import com.ivanherboch.klemo.ui.AvatarPicker
import com.ivanherboch.klemo.ui.Caption
import com.ivanherboch.klemo.ui.ChipRow
import com.ivanherboch.klemo.ui.KlemoBlue
import com.ivanherboch.klemo.ui.KlemoGreen
import com.ivanherboch.klemo.ui.KlemoPillButton
import com.ivanherboch.klemo.ui.KlemoTextField
import com.ivanherboch.klemo.ui.LeoMascot
import com.ivanherboch.klemo.ui.LeoMood
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.card
import com.ivanherboch.klemo.ui.icons.Play

/** Longueur maximale d'un prénom : il doit tenir dans la barre haute de l'enfant. */
internal const val MAX_NAME_LENGTH = 20

/**
 * Premier lancement (parent) : crée le premier profil enfant, ou va le chercher là où il existe déjà. Aucune classe n'est choisie d'avance : elle décide de tout,
 * et un enfant de petite section se retrouverait en moyenne section sans que personne l'ait voulu.
 */
@Composable
fun FirstLaunchScreen(
    sync: SyncState = SyncState(),
    syncActions: SyncActions = SyncActions(),
    onCreateProfile: (name: String, avatarId: String, level: SchoolLevel, leftHanded: Boolean, play: PlayRule?) -> Unit,
) {
    val c = LocalKlemo.current
    var name by remember { mutableStateOf("") }
    var avatarId by remember { mutableStateOf(PROFILE_PICTURES.first().id) }
    var level by remember { mutableStateOf<SchoolLevel?>(null) }
    var play by remember(level) { mutableStateOf(level?.advisedPlay) }
    var leftHanded by remember { mutableStateOf(false) }
    val isReady = name.isNotBlank() && level != null

    Box(
        Modifier
            .fillMaxSize()
            .background(c.bg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .card(c.surface)
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            LeoMascot(mood = LeoMood.CELEBRATING, size = 118.dp)
            Text(
                "Bienvenue dans Klémo",
                color = c.text,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Text(
                "Aucune publicité, aucun suivi. Créez le premier profil enfant pour commencer.",
                color = c.muted,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
            AlreadyHere(sync, syncActions.onConnect)
            KlemoTextField(
                value = name,
                onValueChange = { name = it.take(MAX_NAME_LENGTH) },
                label = "Prénom de l'enfant",
                modifier = Modifier.fillMaxWidth(),
            )
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Sa classe", color = c.muted, style = MaterialTheme.typography.labelLarge)
                SchoolLevelChoice(level, onSelect = { level = it })
            }
            level?.let { PlayTimeChoice(it, play ?: it.advisedPlay, onSelect = { rule -> play = rule }) }
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Sa main pour dessiner", color = c.muted, style = MaterialTheme.typography.labelLarge)
                HandChoice(leftHanded, onSelect = { leftHanded = it })
            }
            Text(
                "Son image de profil",
                color = c.muted,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.fillMaxWidth(),
            )
            AvatarPicker(avatarId, onSelect = { avatarId = it })
            KlemoPillButton(
                label = "Commencer",
                color = if (isReady) KlemoGreen else KlemoBlue,
                onClick = { level?.let { onCreateProfile(name, avatarId, it, leftHanded, play.takeIf { rule -> rule != it.advisedPlay }) } },
                enabled = isReady,
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                height = 60.dp,
                icon = Icons.Rounded.Play,
            )
        }
    }
}

/** Le temps de jeu conseillé à cet âge, que le parent peut changer tout de suite, et ce que dit le ministère. */
@Composable
private fun PlayTimeChoice(level: SchoolLevel, rule: PlayRule, onSelect: (PlayRule) -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Son temps de jeu", color = LocalKlemo.current.muted, style = MaterialTheme.typography.labelLarge)
        ChipRow(PlayRule.PLAY_CHOICES - PlayRule.NO_LIMIT, isSelected = { it == rule.playMinutes }, label = { "$it min" }, onSelect = { onSelect(level.advisedPlay.playing(it)) })
        Caption("${rule.told} Léo prévient, puis s'endort. Tout se change dans l'Espace parents.")
        ScreenAdvice(level)
    }
}

/** Klémo est déjà sur un autre appareil de la famille : ses profils arrivent, et l'accueil s'ouvre tout seul. */
@Composable
private fun AlreadyHere(sync: SyncState, onConnect: () -> Unit) {
    val c = LocalKlemo.current
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Déjà Klémo sur un autre appareil ?", color = c.muted, style = MaterialTheme.typography.labelLarge)
        if (sync.link.undeclared) ComingSoon("En attendant, créez ici le profil, puis importez votre sauvegarde : Espace parents, « Réglages », « Sauvegarde ».", sync, onConnect)
        else GoogleButton(busy = if (sync.working) "Recherche des profils…" else null, onConnect)
    }
    when {
        sync.working -> Unit
        sync.problem != null -> Problem(sync)
        sync.link.joined -> Caption(
            "Aucun profil dans ce compte Google. Sur l'autre appareil, ouvrez l'Espace parents, « Réglages », puis « Synchronisation », et connectez-vous avec le même compte. Revenez ensuite toucher ce bouton.",
            color = c.blueText,
        )
    }
}
