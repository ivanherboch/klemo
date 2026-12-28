package com.ivanherboch.klemo.feature.parent

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivanherboch.klemo.BuildConfig
import com.ivanherboch.klemo.content.ParentCode
import com.ivanherboch.klemo.content.ParentGate
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.GameHistory
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.review.BenchesLeft
import com.ivanherboch.klemo.ui.Avatar
import com.ivanherboch.klemo.ui.ButtonVariant
import com.ivanherboch.klemo.ui.Caption
import com.ivanherboch.klemo.ui.ChipRow
import com.ivanherboch.klemo.ui.CountBadge
import com.ivanherboch.klemo.ui.EqualRow
import com.ivanherboch.klemo.ui.KlemoButton
import com.ivanherboch.klemo.ui.KlemoIconButton
import com.ivanherboch.klemo.ui.KlemoRadius
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.SectionTitle
import com.ivanherboch.klemo.ui.SpeechRateChips
import com.ivanherboch.klemo.ui.SyllableWordDisplay
import com.ivanherboch.klemo.ui.card
import com.ivanherboch.klemo.ui.icons.DeleteOutline
import com.ivanherboch.klemo.ui.icons.Download
import com.ivanherboch.klemo.ui.icons.Hearing
import com.ivanherboch.klemo.ui.icons.History
import com.ivanherboch.klemo.ui.icons.Palette
import com.ivanherboch.klemo.ui.icons.Upload
import com.ivanherboch.klemo.ui.icons.VolumeUp
import com.ivanherboch.klemo.voice.Recordings

/** Rubrique de l'Espace parents. */
@Composable
internal fun ParentCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    val c = LocalKlemo.current
    Column(
        Modifier
            .fillMaxWidth()
            .card(c.surface)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            title,
            color = c.text,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.semantics { heading() },
        )
        content()
    }
}

@Composable
internal fun ProfilesCard(state: ParentAreaState, actions: ParentAreaActions, nowMs: Long = System.currentTimeMillis()) {
    ParentCard("Profils enfants") {
        state.profiles.forEach { profile ->
            ProfileRow(
                profile = profile,
                level = state.settings.levelOf(profile),
                active = profile.id == state.activeProfile?.id,
                onSelect = { actions.onSelectProfile(profile.id) },
                onEdit = { actions.onEditProfile(profile) },
                // Il reste toujours au moins un profil.
                onDelete = if (state.profiles.size > 1) ({ actions.onDeleteProfile(profile) }) else null,
            )
        }
        if (state.profiles.size > 1) Caption("Pour changer d'enfant sans venir ici : sur l'accueil, gardez le doigt sur l'étiquette du prénom. Un enfant dont Léo dort encore ne peut pas prendre la place.")
        KlemoButton(
            "Ajouter un profil",
            actions.onAddProfile,
            Modifier.fillMaxWidth(),
            accent = LocalKlemo.current.blue,
            variant = ButtonVariant.OUTLINED,
            icon = Icons.Rounded.Add,
        )
        val deleted = state.deletedProfiles
        if (deleted.isNotEmpty()) Fold("Profils supprimés", note = "${deleted.size}") {
            Caption("Un profil supprimé peut revenir avec tous ses progrès pendant ${ChildProfile.KEPT_DAYS} jours. Ensuite, il s'efface pour de bon.", color = LocalKlemo.current.text)
            for (profile in deleted) DeletedRow(profile, profile.daysLeft(nowMs), onRecover = { actions.onRecoverProfile(profile) }, onErase = { actions.onEraseProfile(profile) })
        }
    }
}

/** Un profil supprimé, et le choix de le ramener ou de l'effacer sans attendre. */
@Composable
private fun DeletedRow(profile: ChildProfile, daysLeft: Int, onRecover: () -> Unit, onErase: () -> Unit) {
    val c = LocalKlemo.current
    Column(Modifier.fillMaxWidth().padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Avatar(profile.avatarId, size = 40.dp)
            Column(Modifier.weight(1f)) {
                Text(profile.name, color = c.text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Caption(if (daysLeft == 1) "S'efface d'ici demain" else "S'efface dans $daysLeft jours")
            }
        }
        KlemoButton("Récupérer", onRecover, Modifier.fillMaxWidth(), accent = c.green, variant = ButtonVariant.PRIMARY)
        KlemoButton("Supprimer définitivement", onErase, Modifier.fillMaxWidth(), accent = c.red, variant = ButtonVariant.OUTLINED)
    }
}

/** Ce qui ne se rattrape pas, ou qui laisse jouer sans fin : [run] attend une question de trois chiffres, qu'un enfant arrivé ici par chance ne peut pas passer. */
internal class AdultCheck(val title: String, val note: String, val run: () -> Unit)

@Composable
internal fun AdultCheckDialog(check: AdultCheck, onDismiss: () -> Unit, code: ParentCode = remember(check) { ParentGate.pickLong() }) = ParentGateDialog(
    first = code,
    onSuccess = {
        onDismiss()
        check.run()
    },
    onDismiss = onDismiss,
    note = check.note,
    title = check.title,
)

internal fun eraseCheck(profile: ChildProfile, everywhere: Boolean, onErase: () -> Unit) = AdultCheck(
    "Supprimer définitivement ${profile.name} ?",
    "Tous ses progrès seront perdus${if (everywhere) ", sur tous vos appareils" else ""}. Seule une sauvegarde faite avant pourrait les ramener.",
    onErase,
)

internal fun clearHistoryCheck(onClear: () -> Unit) = AdultCheck("Effacer l'historique ?", "Pour tous les enfants, avec les images des derniers jeux et ce que vous en avez dit. Leurs progrès, eux, restent.", onClear)

internal fun letPlayCheck(onLetPlay: () -> Unit) = AdultCheck("Laisser rejouer maintenant ?", "La pause s'arrête là, et son temps de jeu repart de zéro.", onLetPlay)

internal fun noLimitCheck(level: SchoolLevel, onAllow: () -> Unit) = AdultCheck("Jouer sans limite ?", "Léo n'aura plus jamais sommeil. ${level.screenAdvice}", onAllow)

/** Ce que le ministère de l'Éducation nationale dit des écrans à cet âge (« Bien grandir avec les écrans »). */
internal val SchoolLevel.screenAdvice: String
    get() = if (isNursery) "De 3 à 6 ans, le ministère de l'Éducation nationale déconseille les écrans, sauf un usage exceptionnel, avec un adulte."
    else "De 6 à 9 ans, le ministère de l'Éducation nationale conseille un usage des écrans limité et encadré."

@Composable
private fun ProfileRow(profile: ChildProfile, level: SchoolLevel, active: Boolean, onSelect: () -> Unit, onEdit: () -> Unit, onDelete: (() -> Unit)?) {
    val c = LocalKlemo.current
    val shape = RoundedCornerShape(KlemoRadius.L)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (active) c.blueRole.fill.copy(alpha = 0.12f) else c.surfaceSubtle)
            .then(if (active) Modifier.border(2.5.dp, c.blue, shape) else Modifier)
            .clickable(role = Role.Button, onClick = onSelect)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Avatar(profile.avatarId, size = 40.dp)
        Column(Modifier.weight(1f)) {
            Text(profile.name, color = c.text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Caption(listOfNotNull("Profil actif".takeIf { active }, level.label, handLabel(profile.leftHanded).lowercase()).joinToString(" · "))
        }
        KlemoIconButton(Icons.Rounded.Edit, "Modifier ${profile.name}", onEdit)
        if (onDelete != null) KlemoIconButton(Icons.Rounded.DeleteOutline, "Supprimer ${profile.name}", onDelete, accent = c.red)
    }
}

/** Ce que l'enfant fait dans Klémo selon sa classe. */
private val SchoolLevel.summary: String
    get() = when (this) {
        SchoolLevel.PETITE -> "Des mots et de petites histoires, son prénom, les syllabes frappées dans les mains, des traits et des cercles, les quantités jusqu'à 3 puis 4, " +
            "les formes, le jour et la nuit, et le monde. Deux images au choix, des séances plus courtes, et rien à lire."
        SchoolLevel.MOYENNE -> "Les lettres du prénom et les voyelles, les syllabes à l'oreille, les quantités et les chiffres jusqu'à 6, les formes, " +
            "le vocabulaire, le temps, l'espace et le monde. Rien à lire : à cet âge, c'est normal."
        SchoolLevel.GRANDE -> "La même chose, puis les rimes, les sons qui durent (l, m, r, s, f, ch, v…), les premières syllabes écrites, les nombres et les chiffres jusqu'à 10, " +
            "la gauche et la droite, les saisons et les mois, et des lettres à tracer en cursive. Lire des mots s'apprend au CP."
        SchoolLevel.CP -> "Lire des syllabes, puis des mots dont toutes les lettres sont déjà apprises, étape par étape. " +
            "L'écriture en cursive, les nombres jusqu'à 100, les calculs, l'heure et la monnaie, la phrase et les accords, et le monde."
    }

/** La classe de l'enfant, qui décide du contenu de l'accueil et des séances. */
@Composable
internal fun SchoolLevelChoice(level: SchoolLevel?, onSelect: (SchoolLevel) -> Unit) {
    ChipRow(SchoolLevel.entries, isSelected = { it == level }, label = { it.label }, onSelect = onSelect)
    Caption(level?.summary ?: "Choisissez-la : elle décide de tout ce que Klémo lui propose.")
}

private fun handLabel(left: Boolean) = if (left) "Main gauche" else "Main droite"

/** Gaucher ou droitier : de quel côté se range ce que l'enfant touche. Chaque main est à sa place dans la ligne. */
@Composable
internal fun HandChoice(leftHanded: Boolean, onSelect: (Boolean) -> Unit) {
    ChipRow(listOf(true, false), isSelected = { it == leftHanded }, label = ::handLabel, onSelect = onSelect)
    Caption(
        if (leftHanded) "Pour un enfant gaucher : ce qu'il touche passe à gauche, et son bras ne cache plus ce qu'il regarde. On lit et on écrit toujours de gauche à droite."
        else "Jusqu'à 6 ans, beaucoup d'enfants hésitent encore : laissez le vôtre choisir sa main. Vous pourrez changer ce réglage.",
    )
}

/** Une ligne qui se déplie au toucher : le détail n'est là que pour qui le demande. [under] : ce qui se lit sous le titre sans déplier. */
@Composable
internal fun Fold(title: String, note: String? = null, noted: Boolean = false, opened: Boolean = false, under: @Composable (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val c = LocalKlemo.current
    var open by rememberSaveable(title, opened) { mutableStateOf(opened) }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(KlemoRadius.L)).background(c.surfaceSubtle)) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button) { open = !open }
                .semantics { stateDescription = if (open) "déplié" else "replié" }
                .heightIn(min = 52.dp)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(title, color = c.text, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                under?.invoke()
            }
            if (note != null) Text(note, color = if (noted) c.blueRole.text else c.muted, style = MaterialTheme.typography.labelLarge)
            Icon(if (open) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = c.muted)
        }
        if (open) Column(Modifier.padding(start = 14.dp, end = 14.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

/** Sa classe et, au CP, l'étape de lecture ouverte. */
@Composable
internal fun ClassCard(state: ParentAreaState, actions: ParentAreaActions) {
    val level = state.settings.levelOf(state.activeProfile)
    val unlockedStep = state.settings.openStepOf(state.activeProfile)
    ParentCard("Sa classe") {
        SchoolLevelChoice(level, actions.onSetSchoolLevel)
        if (!level.learnsToRead) return@ParentCard
        SectionTitle("Dernière étape de lecture ouverte")
        Caption("L'étape $unlockedStep apprend : ${Progression.stepOf(unlockedStep).graphemeIds.map(Progression::displayToken).distinct().joinToString(", ")}. La suivante s'ouvre toute seule ; choisissez-en une autre si la classe avance plus vite ou plus lentement.")
        ChipRow(
            options = 1..Progression.LAST_STEP,
            isSelected = { it == unlockedStep },
            label = { "Étape $it" },
            onSelect = actions.onSetUnlockedStep,
        )
        ClassSoundsFold(state, actions.onTickSounds, actions.onFollowClassSounds)
    }
}

@Composable
internal fun LetterStyleCard(style: LetterStyle, onSelect: (LetterStyle) -> Unit) {
    ParentCard("Style des lettres") {
        Caption("Comme en classe : majuscules d'abord, script dès la moyenne section, cursive en grande section. Pour tracer, Klémo suit la classe : majuscules en moyenne section, cursive aussi en grande section, puis toujours au CP.")
        ChipRow(LetterStyle.entries, isSelected = { it == style }, label = { it.label }, onSelect = onSelect)
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(KlemoRadius.L))
                .background(LocalKlemo.current.surfaceSubtle)
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            SyllableWordDisplay(
                word = WordCatalog.byId.getValue("table"),
                style = style,
                fontSize = 40.sp,
                showArcs = true,
                showArticle = true,
            )
        }
    }
}

@Composable
internal fun VoiceCard(state: ParentAreaState, actions: ParentAreaActions) {
    val c = LocalKlemo.current
    ParentCard("Voix") {
        Caption("${Recordings.VOICE_NAME}, enregistrée dans l'application : rien à installer.", color = c.text)
        if (state.rareName) {
            Caption("${Recordings.VOICE_NAME} ne connaît pas encore le prénom « ${state.activeProfile?.name} » : la voix de l'appareil le dit.")
            EqualRow {
                KlemoButton("Écouter son prénom", actions.onSayName, Modifier.weight(1f), variant = ButtonVariant.OUTLINED, icon = Icons.AutoMirrored.Rounded.VolumeUp)
                if (state.deviceSpeaksFrench == false) {
                    KlemoButton("Installer une voix", actions.onInstallVoice, Modifier.weight(1f), accent = c.blue, variant = ButtonVariant.PRIMARY, icon = Icons.Rounded.Download)
                }
            }
        }
        SectionTitle("Vitesse de lecture")
        SpeechRateChips(state.settings.speechRate, actions.onSetSpeechRate)
        KlemoButton("Tester la voix", actions.onTestVoice, Modifier.fillMaxWidth(), accent = c.blue, variant = ButtonVariant.PRIMARY, icon = Icons.AutoMirrored.Rounded.VolumeUp)
    }
}

/** Deux réglages opposés : prendre son temps, ou répondre sans attendre. Le second ne se propose qu'aux grands, et disparaît avec le premier. */
@Composable
internal fun PaceCard(state: ParentAreaState, actions: ParentAreaActions) {
    ParentCard("À son rythme") {
        ToggleRow("Confort de lecture", state.settings.readingComfort, actions.onSetReadingComfort)
        Caption("Lettres et mots plus espacés, plus de silence entre les phrases de Léo, moins de mouvement à l'écran. Utile à un enfant dyslexique, vite fatigué par la lecture ou vite distrait.")
        if (state.settings.readingComfort || state.settings.levelOf(state.activeProfile) < SchoolLevel.GRANDE) return@ParentCard
        ToggleRow("Répondre sans attendre", state.settings.fastMode, actions.onSetFastMode)
        Caption("Dans les jeux qu'il connaît déjà, il peut répondre pendant que Léo pose la question. Une nouveauté s'écoute toujours en entier.")
    }
}

@Composable
internal fun EffectsCard(state: ParentAreaState, actions: ParentAreaActions) {
    ParentCard("Sons et vibrations") {
        ToggleRow("Effets sonores", state.settings.soundEffectsEnabled, actions.onSetSoundEffects)
        ToggleRow("Vibrations", state.settings.hapticsEnabled, actions.onSetHaptics)
    }
}

/** Ce que tout parent devrait lire avant de donner l'écran, en deux phrases. */
@Composable
internal fun ScreenAdvice(level: SchoolLevel) {
    val c = LocalKlemo.current
    Caption(level.screenAdvice + if (level == SchoolLevel.PETITE) " Avant 3 ans, il demande de s'en passer tout à fait." else "", color = c.text)
    Caption(WHEN_TO_AVOID)
}

private const val WHEN_TO_AVOID = "À éviter à tout âge : le matin avant l'école, pendant les repas, dans la chambre et avant de dormir."

/** Toute la ligne se touche, et un lecteur d'écran dit le nom avec l'état. */
@Composable
internal fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().toggleable(checked, role = Role.Switch, onValueChange = onChange).heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, color = LocalKlemo.current.text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f).padding(end = 12.dp))
        Switch(checked = checked, onCheckedChange = null)
    }
}

/** Ce que le ministère de l'Éducation nationale conseille aux familles (« Bien grandir avec les écrans »), et comment rester dans l'application. */
@Composable
internal fun PlayTogetherCard(level: SchoolLevel) {
    ParentCard("Jouer avec votre enfant") {
        Text(
            level.screenAdvice + if (level.isNursery) {
                " Jouez donc à deux, quelques minutes, puis refaites le jeu sans écran : frapper les syllabes de son prénom, chercher ses lettres dans un livre."
            } else {
                " Préférez une séance courte, près de vous, et gardez du temps pour lire des livres ensemble."
            },
            color = LocalKlemo.current.text,
            style = MaterialTheme.typography.bodyMedium,
        )
        if (level == SchoolLevel.PETITE) Caption("Avant 3 ans, il demande de s'en passer tout à fait. En petite section, une ou deux séances de 3 minutes suffisent largement.", color = LocalKlemo.current.text)
        Caption(WHEN_TO_AVOID)
        Fold("Empêcher de quitter Klémo") {
            Caption(
                "Activez l'épinglage d'application dans les réglages de sécurité d'Android, puis, dans les applications récentes, touchez " +
                    "l'icône de Klémo et choisissez « Épingler ». Pour revenir ici, touchez le cadenas de l'accueil.",
                color = LocalKlemo.current.text,
            )
        }
    }
}

@Composable
internal fun BackupCard(message: String?, onExport: () -> Unit, onImport: () -> Unit) {
    val c = LocalKlemo.current
    ParentCard("Sauvegarde") {
        Caption("Gardez les profils et les progrès dans un fichier. L'importer les ajoute à ceux de cet appareil, sans rien effacer.")
        EqualRow {
            KlemoButton("Exporter", onExport, Modifier.weight(1f), accent = c.green, variant = ButtonVariant.PRIMARY, icon = Icons.Rounded.Download)
            KlemoButton("Importer", onImport, Modifier.weight(1f), accent = c.blue, variant = ButtonVariant.OUTLINED, icon = Icons.Rounded.Upload)
        }
        if (message != null) Caption(message, color = c.blueText)
    }
}

/** Ce dont une famille n'a pas besoin pour jouer, mais qui aide à améliorer Klémo : juger la voix, garder l'historique des jeux, montrer comment écrit un enfant. */
@Composable
internal fun HelpKlemoCard(state: ParentAreaState, history: HistoryState, left: BenchesLeft, actions: ParentAreaActions) {
    val c = LocalKlemo.current
    ParentCard("Aider à améliorer Klémo") {
        if (history.message != null) Caption(history.message, color = c.blueText)
        Fold("Outils d'aide au développement") {
            SectionTitle("La voix")
            Caption("Chaque lettre, syllabe et mot, à écouter et à juger.")
            BenchButton("Banc d'écoute", actions.onOpenVoiceLab, Icons.Rounded.Hearing, left.sounds, "son")
            SectionTitle("Les dessins")
            Caption("Chaque image que voit votre enfant, à regarder et à juger.")
            BenchButton("Banc des dessins", actions.onOpenDrawingLab, Icons.Rounded.Palette, left.drawings, "dessin")
            SectionTitle("Les jeux")
            Caption("Les dernières questions posées à votre enfant, telles qu'il les a vues, avec sa réponse. Touchez celle qui ne va pas.")
            KlemoButton("Revoir les derniers jeux", actions.onOpenPastGames, Modifier.fillMaxWidth(), accent = c.blue, variant = ButtonVariant.OUTLINED, icon = Icons.Rounded.History)
            ToggleRow("Garder l'historique des jeux", state.settings.keepsHistory, actions.onSetKeepsHistory)
            Caption(
                "Sur cet appareil seulement, ${GameHistory.KEPT_DAYS} jours au plus : les questions posées et l'image des derniers jeux, les réponses et les erreurs, les pages ouvertes, l'heure et le fuseau horaire. " +
                    "Le fichier à télécharger ne contient ni les images ni le prénom, mais les premières lettres travaillées sont les siennes : on pourrait le deviner. Donnez-le seulement à qui vous voulez.",
            )
            if (state.settings.keepsHistory || !history.isEmpty) EqualRow {
                KlemoButton("Télécharger", actions.onDownloadHistory, Modifier.weight(1f), accent = c.green, variant = ButtonVariant.OUTLINED, icon = Icons.Rounded.Download)
                KlemoButton("Effacer", actions.onClearHistory, Modifier.weight(1f), enabled = !history.isEmpty, accent = c.red, variant = ButtonVariant.OUTLINED, icon = Icons.Rounded.DeleteOutline)
            }
            SectionTitle("L'écriture")
            Caption("Quelques lettres écrites par votre enfant apprennent à Léo à lire les petites mains.")
            KlemoButton("Aider Léo à mieux lire", actions.onOpenInkWorkshop, Modifier.fillMaxWidth(), accent = c.blue, variant = ButtonVariant.OUTLINED)
        }
    }
}

/** Ouvre un banc ; le rond rouge dit combien de choses y attendent. [thing] : « son » ou « dessin ». */
@Composable
private fun BenchButton(label: String, onClick: () -> Unit, icon: ImageVector, left: Int, thing: String) = Box {
    KlemoButton(label, onClick, Modifier.fillMaxWidth(), accent = LocalKlemo.current.blue, variant = ButtonVariant.OUTLINED, icon = icon)
    CountBadge(left, Modifier.align(Alignment.TopEnd), said = if (left == 1) "Un $thing à revoir" else "$left ${thing}s à revoir")
}

/** Ce que l'historique contient, et ce qu'on vient d'en faire ; voir [GameHistory]. */
@Immutable
data class HistoryState(val isEmpty: Boolean = true, val message: String? = null)

@Composable
internal fun AboutCard(onReadPrivacy: () -> Unit) {
    ParentCard("À propos") {
        Text(
            "Klémo v${BuildConfig.VERSION_NAME} — © Ivan Herboch, 2026.",
            color = LocalKlemo.current.text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Caption("Confidentialité : aucune publicité, aucun suivi, aucun microphone. Les profils et les progrès restent chez vous : sur cet appareil et, si vous activez la synchronisation, dans votre propre Google Drive.")
        KlemoButton("Lire la page de confidentialité", onReadPrivacy, Modifier.fillMaxWidth(), accent = LocalKlemo.current.blue, variant = ButtonVariant.OUTLINED)
        Fold("Licences") {
            Caption(
                "• Outfit, Playwrite France Traditionnelle et Google Sans (SIL OFL 1.1)\n" +
                    "• Photos, dessins et mascotte Léo : visuels originaux Klémo\n" +
                    "• Voix de Léo : « ${Recordings.VOICE_NAME} », voix de synthèse, par Supertonic 3 de Supertone (OpenRAIL-M)\n" +
                    "• Bruits : Joseph Sardin (bigsoundbank.com), mooncubedesign, JarredGibb et kbnevel (freesound.org), domaine public (CC0)\n" +
                    "• Prénoms : fichier des prénoms de l'Insee (Licence Ouverte)\n" +
                    "• Icônes Material (Apache 2.0)",
            )
        }
    }
}
