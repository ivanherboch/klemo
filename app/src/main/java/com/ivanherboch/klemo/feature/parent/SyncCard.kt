package com.ivanherboch.klemo.feature.parent

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.data.sync.OtherDevice
import com.ivanherboch.klemo.data.sync.SameChild
import com.ivanherboch.klemo.data.sync.Sync
import com.ivanherboch.klemo.data.sync.SyncProblem
import com.ivanherboch.klemo.data.sync.SyncState
import com.ivanherboch.klemo.feature.rest.clockTime
import com.ivanherboch.klemo.ui.Avatar
import com.ivanherboch.klemo.ui.ButtonVariant
import com.ivanherboch.klemo.ui.Caption
import com.ivanherboch.klemo.ui.ConfirmDialog
import com.ivanherboch.klemo.ui.KlemoButton
import com.ivanherboch.klemo.ui.KlemoRadius
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.SectionTitle
import com.ivanherboch.klemo.ui.icons.SystemUpdate
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.launch

/** Ce que les parents peuvent faire de la synchronisation. */
@Immutable
class SyncActions(
    val onConnect: () -> Unit = {},
    val onExchange: () -> Unit = {},
    val onStop: () -> Unit = {},
    /** Rouvre la question « Est-ce le même enfant ? » remise à plus tard. */
    val onAnswer: () -> Unit = {},
    /** Enlève de la liste un appareil qui ne sert plus. */
    val onRetire: (OtherDevice) -> Unit = {},
)

/** Relie la synchronisation à l'écran où Google demande l'accord des parents. */
@Composable
fun rememberSyncActions(sync: Sync, onAnswer: () -> Unit = {}, onRetire: (OtherDevice) -> Unit = {}): SyncActions {
    val scope = rememberCoroutineScope()
    val consent = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { sync.onAnswer(it.data) }
    return remember(sync, consent) {
        SyncActions(
            onConnect = { scope.launch { sync.connect()?.let { consent.launch(IntentSenderRequest.Builder(it).build()) } } },
            onExchange = sync::exchange,
            onStop = sync::stop,
            onAnswer = onAnswer,
            onRetire = onRetire,
        )
    }
}

/** Les mêmes profils et les mêmes progrès sur tous les appareils : une touche pour l'activer, une pour l'arrêter. */
@Composable
internal fun SyncCard(state: SyncState, actions: SyncActions, onUpdate: () -> Unit, nowMs: Long = System.currentTimeMillis()) {
    val c = LocalKlemo.current
    val link = state.link
    ParentCard("Synchronisation") {
        if (!link.connected) {
            Caption("Retrouvez les mêmes profils, les mêmes progrès et les mêmes réglages sur votre téléphone et votre tablette. Klémo les range dans votre propre Google Drive, dans un dossier à part que lui seul peut ouvrir.")
            if (link.undeclared) ComingSoon("En attendant, « Exporter » et « Importer », plus bas dans « Sauvegarde », font passer les profils d'un appareil à l'autre.", state, actions.onConnect)
            else ConnectButton(state, actions.onConnect)
            Problem(state)
            return@ParentCard
        }
        Text(
            when {
                state.question != null -> "Une question avant de commencer"
                state.working -> "Synchronisation en cours…"
                link.lastAt > 0L -> "Synchronisé ${momentLabel(link.lastAt, nowMs)}"
                else -> "Connecté"
            },
            color = c.text,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
        )
        link.account?.let { Caption("Compte Google : $it") }
        when {
            state.question != null -> KlemoButton("Répondre", actions.onAnswer, Modifier.fillMaxWidth(), accent = c.green, variant = ButtonVariant.PRIMARY)
            state.problem == null -> KlemoButton("Synchroniser maintenant", actions.onExchange, Modifier.fillMaxWidth(), enabled = !state.working, accent = c.blue, icon = Icons.Rounded.Refresh)
            else -> {
                Problem(state)
                when (state.problem) {
                    // Klémo réessaie de lui-même.
                    SyncProblem.OFFLINE -> Unit
                    SyncProblem.RECONNECT -> ConnectButton(state, actions.onConnect)
                    SyncProblem.TOO_OLD -> KlemoButton("Mettre Klémo à jour", onUpdate, Modifier.fillMaxWidth(), accent = c.green, variant = ButtonVariant.PRIMARY, icon = Icons.Rounded.SystemUpdate)
                    else -> KlemoButton("Réessayer", actions.onExchange, Modifier.fillMaxWidth(), enabled = !state.working, accent = c.blue, icon = Icons.Rounded.Refresh)
                }
            }
        }
        if (link.joined) {
            SectionTitle("Vos appareils")
            DeviceRow(state.device, "Cet appareil")
            for (device in link.devices) DeviceRow(device.name, "Dernier échange ${momentLabel(device.lastAt, nowMs)}", onRetire = { actions.onRetire(device) }, enabled = !state.working)
        }
        if (link.joined && link.devices.isEmpty()) Caption("Sur votre autre appareil, installez Klémo, puis touchez aussi « Se connecter avec Google » et choisissez ce même compte.")
        Fold("Ce qui suit d'un appareil à l'autre") {
            Caption(
                "Les profils, les progrès, tous les réglages, la pause de Léo, les questions déjà posées et vos avis de l'aide au développement. L'historique des jeux aussi, si vous l'avez activé.\n" +
                    "Chaque appareil garde l'enfant qui joue, car deux enfants peuvent jouer en même temps, et l'icône qui dort, que certains écrans d'accueil font disparaître.",
                color = c.text,
            )
        }
        var stopping by remember { mutableStateOf(false) }
        KlemoButton("Arrêter la synchronisation", { stopping = true }, Modifier.fillMaxWidth(), accent = c.blue, variant = ButtonVariant.OUTLINED)
        if (stopping) StopDialog(
            onStop = {
                stopping = false
                actions.onStop()
            },
            onDismiss = { stopping = false },
        )
        Fold("Arrêter, et effacer la copie") {
            Caption(
                "Arrêter ne supprime rien : cet appareil garde les profils et les progrès, et les autres continuent entre eux.\n" +
                    "Pour effacer aussi la copie, ouvrez drive.google.com sur un ordinateur, puis Paramètres et Gérer les applications. À côté de Klémo, touchez Options, puis « Déconnecter de Drive » : la synchronisation s'arrête alors partout.",
                color = c.text,
            )
        }
    }
}

/** Un appareil de la famille. [onRetire] nul : c'est celui-ci. */
@Composable
private fun DeviceRow(name: String, note: String, onRetire: (() -> Unit)? = null, enabled: Boolean = true) {
    val c = LocalKlemo.current
    Row(
        Modifier.fillMaxWidth().background(c.surfaceSubtle, RoundedCornerShape(KlemoRadius.L)).heightIn(min = 56.dp).padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(name, color = c.text, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
            Caption(note)
        }
        if (onRetire != null) KlemoButton("Retirer", onRetire, enabled = enabled, accent = c.blue)
    }
}

@Composable
internal fun RetireDialog(device: OtherDevice, onRetire: () -> Unit, onDismiss: () -> Unit) = ConfirmDialog(
    title = "Retirer « ${device.name} » ?",
    text = "Les progrès qu'il a partagés restent ici. S'il sert encore, il reviendra dans la liste dès que Klémo s'y ouvrira. " +
        "Pour l'en empêcher, touchez d'abord « Arrêter la synchronisation » sur l'appareil à retirer.",
    confirmLabel = "Retirer",
    onConfirm = onRetire,
    onDismiss = onDismiss,
)

@Composable
private fun StopDialog(onStop: () -> Unit, onDismiss: () -> Unit) = ConfirmDialog(
    title = "Arrêter la synchronisation ?",
    text = "Cet appareil garde les profils et les progrès, mais n'en échange plus avec les autres. Vous pourrez le reconnecter quand vous voudrez.",
    confirmLabel = "Arrêter",
    onConfirm = onStop,
    onDismiss = onDismiss,
)

/** Google ne connaît pas encore Klémo : on le dit, et l'on propose [instead]. Seul l'adulte qui sait que c'est fait a une raison de revérifier. */
@Composable
internal fun ComingSoon(instead: String, state: SyncState, onCheck: () -> Unit) {
    Caption("Bientôt disponible. $instead", color = LocalKlemo.current.text)
    KlemoButton(if (state.working) "Vérification…" else "Vérifier de nouveau", onCheck, Modifier.fillMaxWidth(), enabled = !state.working, accent = LocalKlemo.current.blue)
}

@Composable
private fun ConnectButton(state: SyncState, onClick: () -> Unit) = GoogleButton(busy = if (state.working) "Connexion…" else null, onClick)

/** Ce qui n'a pas marché, s'il y a lieu. */
@Composable
internal fun Problem(state: SyncState) {
    val c = LocalKlemo.current
    val problem = state.problem ?: return
    // Pas encore reliés, rien ne se refera tout seul.
    val words = if (problem == SyncProblem.OFFLINE && !state.link.connected) "Pas de connexion. Réessayez quand cet appareil aura Internet." else problem.words
    Caption(words, color = if (problem == SyncProblem.OFFLINE) c.blueText else c.redText)
    state.detail?.let { Caption("Détail technique : $it") }
}

/** Ce qui se passe, et quoi faire. */
private val SyncProblem.words: String
    get() = when (this) {
        SyncProblem.OFFLINE -> "Pas de connexion pour l'instant. Tout est gardé sur cet appareil, et Klémo réessaiera tout seul."
        SyncProblem.RECONNECT -> "Google demande de nouveau votre accord. Reconnectez-vous, et laissez cochée la case du dossier de Klémo si elle apparaît."
        SyncProblem.NOT_DECLARED -> "La synchronisation n'est pas encore ouverte : la déclaration de Klémo chez Google n'est pas terminée."
        SyncProblem.NO_GOOGLE -> "La synchronisation a besoin des services Google, qui manquent sur cet appareil ou ne sont pas à jour. Un fichier peut la remplacer : Espace parents, « Réglages », « Sauvegarde »."
        SyncProblem.DRIVE_FULL -> "Votre Google Drive est plein. Faites-y un peu de place pour reprendre la synchronisation."
        SyncProblem.TOO_OLD -> "Un autre appareil a une version plus récente de Klémo. Mettez Klémo à jour ici pour reprendre la synchronisation : rien n'est perdu."
        SyncProblem.OTHER -> "La synchronisation n'a pas marché. Rien n'est perdu ; réessayez un peu plus tard."
    }

/** « aujourd'hui à 14 h 05 », « hier à 9 h 30 ». */
private fun momentLabel(ms: Long, nowMs: Long): String {
    fun day(at: Long): LocalDate = Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault()).toLocalDate()
    return "${dayLabel(day(ms), day(nowMs))} à ${clockTime(ms)}"
}

/**
 * Le même prénom ne suffit pas à reconnaître un enfant : l'adulte le dit. [onReply] : la clé de l'enfant, ou nul si c'en est un autre.
 * [laterLabel] : ce que fait celui qui ne répond pas.
 */
@Composable
internal fun SameChildDialog(question: SameChild, laterLabel: String, onReply: (Long?) -> Unit, onLater: () -> Unit) {
    val c = LocalKlemo.current
    val alone = question.others.singleOrNull()
    AlertDialog(
        onDismissRequest = onLater,
        title = { Text(if (alone != null) "Est-ce le même enfant ?" else "Qui est ${question.mine.name} ?", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "${question.mine.name} a un profil sur cet appareil." + if (alone != null) " Voici celui qui vient d'ailleurs :" else " Voici ceux qui viennent d'ailleurs :",
                    style = MaterialTheme.typography.bodyMedium,
                )
                for (other in question.others) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Avatar(other.avatarId, size = 40.dp)
                        KlemoButton(if (alone != null) "Oui, c'est ${other.name}" else "C'est ${other.name}", { onReply(other.key) }, Modifier.weight(1f), accent = c.green, variant = ButtonVariant.PRIMARY)
                    }
                }
                KlemoButton("Non, c'est un autre enfant", { onReply(null) }, Modifier.fillMaxWidth(), accent = c.blue, variant = ButtonVariant.OUTLINED)
                Caption("Si c'est le même, ses progrès s'additionnent dans un seul profil.")
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onLater) { Text(laterLabel, color = c.text, style = MaterialTheme.typography.labelLarge) } },
        containerColor = c.surface,
        titleContentColor = c.text,
        textContentColor = c.text,
    )
}
