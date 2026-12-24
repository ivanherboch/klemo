package com.ivanherboch.klemo.feature.parent

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivanherboch.klemo.BuildConfig
import com.ivanherboch.klemo.content.Difficulty
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SkillState
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.content.skill
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.ui.Avatar
import com.ivanherboch.klemo.ui.ButtonVariant
import com.ivanherboch.klemo.ui.Caption
import com.ivanherboch.klemo.ui.ChipRow
import com.ivanherboch.klemo.ui.EqualRow
import com.ivanherboch.klemo.ui.InfoPill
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
import com.ivanherboch.klemo.ui.icons.Upload
import com.ivanherboch.klemo.ui.icons.VolumeUp
import com.ivanherboch.klemo.ui.icons.VpnKey

private val SESSION_MINUTES = listOf(5, 7, 10)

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
internal fun ProfilesCard(state: ParentAreaState, actions: ParentAreaActions) {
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
        KlemoButton(
            "Ajouter un profil",
            actions.onAddProfile,
            Modifier.fillMaxWidth(),
            accent = LocalKlemo.current.blue,
            variant = ButtonVariant.OUTLINED,
            icon = Icons.Rounded.Add,
        )
    }
}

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
            Caption(if (active) "Profil actif · ${level.label}" else level.label)
        }
        KlemoIconButton(Icons.Rounded.Edit, "Modifier ${profile.name}", onEdit)
        if (onDelete != null) KlemoIconButton(Icons.Rounded.DeleteOutline, "Supprimer ${profile.name}", onDelete, accent = c.red)
    }
}

/** Ce que l'enfant fait dans Klémo selon sa classe. */
private val SchoolLevel.summary: String
    get() = when (this) {
        SchoolLevel.PETITE -> "Des mots et de petites histoires, son prénom, les syllabes frappées dans les mains, des traits et des ronds, les quantités jusqu'à 3 puis 4, " +
            "les formes, le jour et la nuit, et le monde. Deux images au choix, des séances plus courtes, et rien à lire."
        SchoolLevel.MOYENNE -> "Les lettres du prénom et les voyelles, les syllabes à l'oreille, les quantités et les chiffres jusqu'à 6, les formes, " +
            "le vocabulaire, le temps, l'espace et le monde. Rien à lire : à cet âge, c'est normal."
        SchoolLevel.GRANDE -> "La même chose, puis les rimes, les sons qui durent (l, m, r, s, f, ch, v…), les premières syllabes écrites, les nombres et les chiffres jusqu'à 10, " +
            "la gauche et la droite, les saisons et les mois. Lire des mots s'apprend au CP."
        SchoolLevel.CP -> "Lire des syllabes, puis des mots dont toutes les lettres sont déjà apprises, étape par étape. " +
            "Les nombres jusqu'à 10 et le monde sont une révision de la maternelle."
    }

/** La classe de l'enfant, qui décide du contenu de l'accueil et des séances. */
@Composable
internal fun SchoolLevelChoice(level: SchoolLevel, onSelect: (SchoolLevel) -> Unit) {
    ChipRow(SchoolLevel.entries, isSelected = { it == level }, label = { it.label }, onSelect = onSelect)
    Caption(level.summary)
}

/** Une ligne qui se déplie au toucher : le détail n'est là que pour qui le demande. */
@Composable
internal fun Fold(title: String, note: String? = null, noted: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    val c = LocalKlemo.current
    var open by rememberSaveable(title) { mutableStateOf(false) }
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
            Text(title, color = c.text, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            if (note != null) Text(note, color = if (noted) c.blueRole.text else c.muted, style = MaterialTheme.typography.labelLarge)
            Icon(if (open) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = c.muted)
        }
        if (open) Column(Modifier.padding(start = 14.dp, end = 14.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

/** Classe, progression en mots simples et, au CP, choix de l'étape. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ProgressCard(state: ParentAreaState, onSetSchoolLevel: (SchoolLevel) -> Unit, onSetUnlockedStep: (Int) -> Unit) {
    val c = LocalKlemo.current
    val level = state.settings.levelOf(state.activeProfile)
    val unlockedStep = state.settings.openStepOf(state.activeProfile)
    ParentCard("Progression de ${state.activeProfile?.name ?: "l'enfant"}") {
        SectionTitle("Sa classe")
        SchoolLevelChoice(level, onSetSchoolLevel)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            InfoPill("Clés gagnées : ${state.masteredSoundsCount}", icon = Icons.Rounded.VpnKey, accent = c.gold)
            InfoPill("Sons à revoir : ${state.soundsToReviewCount}", icon = Icons.Rounded.Hearing, accent = c.blue)
            InfoPill("Mots écoutés : ${state.wordsReadCount}", accent = c.green)
        }
        Caption("Aucun score ni classement : les clés gagnées restent toujours sur le trousseau.")
        SkillLists(state.skills)
        if (level != SchoolLevel.CP) return@ParentCard
        SectionTitle("Dernière étape ouverte")
        Caption("La suivante s'ouvre toute seule. Choisissez une autre étape si la classe avance plus vite ou plus lentement.")
        ChipRow(
            options = 1..Progression.LAST_STEP,
            isSelected = { it == unlockedStep },
            label = { "Étape $it" },
            onSelect = onSetUnlockedStep,
        )
    }
}

/** Ce que l'enfant sait déjà faire et ce qu'il travaille : les noms des jeux, sans note ni pourcentage. */
@Composable
private fun SkillLists(skills: List<SkillState>) {
    val c = LocalKlemo.current
    val (gestures, judged) = skills.partition { it.skill.isGesture }
    val (acquired, learning) = judged.partition { it.isAcquired }
    val (eased, ongoing) = learning.partition { it.difficulty == Difficulty.EASY }
    SkillList("Déjà acquis", acquired, c.green)
    SkillList("En cours", ongoing, c.blue)
    SkillList("À reprendre en douceur", eased, c.gold)
    SkillList("Gestes et comptines pratiqués", gestures, c.blue)
    Caption(
        if (skills.isEmpty()) {
            "Après quelques jeux, vous verrez ici ce qui est acquis et ce qui est en cours."
        } else {
            "Klémo ajuste chaque jeu tout seul : plus simple dès que Léo a dû montrer la réponse, un peu plus difficile après plusieurs réussites " +
                "du premier coup, sans jamais dépasser le programme de la classe."
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SkillList(title: String, skills: List<SkillState>, accent: Color) {
    if (skills.isEmpty()) return
    SectionTitle(title)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (state in skills) InfoPill(state.skill.label, accent = accent)
    }
}

@Composable
internal fun LetterStyleCard(style: LetterStyle, onSelect: (LetterStyle) -> Unit) {
    ParentCard("Style des lettres") {
        Caption("Comme en classe : majuscules d'abord, script dès la moyenne section, cursive en grande section. On trace toujours en majuscules.")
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
        Caption(
            when (state.offlineFrenchAvailable) {
                true -> "Voix française hors-ligne : ${state.voiceName ?: "disponible"}"
                false -> "Aucune voix française hors-ligne installée."
                null -> "Vérification de la voix française…"
            },
            color = c.text,
        )
        if (state.offlineFrenchAvailable == false) {
            EqualRow {
                KlemoButton("Installer une voix", actions.onInstallVoice, Modifier.weight(1f), accent = c.blue, variant = ButtonVariant.PRIMARY, icon = Icons.Rounded.Download)
                KlemoButton("Revérifier", actions.onRefreshVoice, Modifier.weight(1f), variant = ButtonVariant.OUTLINED, icon = Icons.Rounded.Refresh)
            }
        }
        SectionTitle("Vitesse de lecture")
        SpeechRateChips(state.settings.speechRate, actions.onSetSpeechRate)
        EqualRow {
            KlemoButton("Tester la voix", actions.onTestVoice, Modifier.weight(1f), accent = c.blue, variant = ButtonVariant.PRIMARY, icon = Icons.AutoMirrored.Rounded.VolumeUp)
            KlemoButton("Banc d'écoute", actions.onOpenVoiceLab, Modifier.weight(1f), accent = c.blue, variant = ButtonVariant.OUTLINED, icon = Icons.Rounded.Hearing)
        }
    }
}

@Composable
internal fun SessionCard(state: ParentAreaState, actions: ParentAreaActions) {
    ParentCard("Séance") {
        SectionTitle("Durée conseillée")
        ChipRow(
            options = SESSION_MINUTES,
            isSelected = { it == state.settings.sessionMinutes },
            label = { "$it min" },
            onSelect = actions.onSetSessionMinutes,
        )
        ToggleRow("Effets sonores", state.settings.soundEffectsEnabled, actions.onSetSoundEffects)
        ToggleRow("Vibrations", state.settings.hapticsEnabled, actions.onSetHaptics)
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, color = LocalKlemo.current.text, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

/** Domaines du programme de maternelle qui demandent un corps, des mains et de vrais objets : des idées pour la maison. */
private val OFF_SCREEN = listOf(
    "Bouger" to "courir, sauter, grimper, lancer une balle, danser.",
    "Raconter" to "faire parler l'enfant de ses journées, des livres lus et des images : une application écoute mal un enfant.",
    "Créer" to "dessiner, modeler, découper, chanter, jouer d'un instrument.",
    "Compter pour de vrai" to "mettre la table, distribuer les parts, jouer au dé et aux petits chevaux.",
    "Reconnaître les solides" to "toucher et empiler des cubes, des boules et des boîtes : sur une image à plat, ils trompent.",
    "Écrire en cursive" to "le geste s'apprend avec l'enseignant, sur une feuille.",
    "Toucher et essayer" to "cuisiner, transvaser de l'eau, faire fondre un glaçon, planter une graine.",
    "Se repérer" to "nommer le jour chaque matin, raconter sa journée dans l'ordre.",
)

/** Ce que le ministère de l'Éducation nationale conseille aux familles (« Bien grandir avec les écrans »), et comment rester dans l'application. */
@Composable
internal fun PlayTogetherCard(level: SchoolLevel) {
    ParentCard("Jouer avec votre enfant") {
        Text(
            if (level.isNursery) {
                "De 3 à 6 ans, le ministère de l'Éducation nationale déconseille les écrans : un usage exceptionnel, accompagné d'un adulte, " +
                    "avec un contenu éducatif. Jouez donc à deux, quelques minutes, puis refaites le jeu sans écran : frapper les syllabes de son " +
                    "prénom, chercher ses lettres dans un livre."
            } else {
                "De 6 à 9 ans, le ministère de l'Éducation nationale conseille un usage des écrans limité et encadré. Préférez une séance " +
                    "courte, près de vous, et gardez du temps pour lire des livres ensemble."
            },
            color = LocalKlemo.current.text,
            style = MaterialTheme.typography.bodyMedium,
        )
        if (level == SchoolLevel.PETITE) Caption("Avant 3 ans, il demande de s'en passer tout à fait. En petite section, une séance de 5 minutes suffit largement.", color = LocalKlemo.current.text)
        Caption("À éviter à tout âge : le matin avant l'école, pendant les repas, dans la chambre et avant de dormir.")
        if (level.isNursery) {
            Fold("Le reste du programme, sans écran") {
                for ((domain, idea) in OFF_SCREEN) Caption("$domain : $idea", color = LocalKlemo.current.text)
            }
        }
        Fold("Empêcher de quitter Klémo") {
            Caption(
                "Activez l'épinglage d'application dans les réglages de sécurité d'Android, puis, dans les applications récentes, touchez " +
                    "l'icône de Klémo et choisissez « Épingler ». Pour revenir ici, gardez le doigt deux secondes sur le cadenas de l'accueil.",
                color = LocalKlemo.current.text,
            )
        }
    }
}

@Composable
internal fun BackupCard(message: String?, onExport: () -> Unit, onImport: () -> Unit) {
    val c = LocalKlemo.current
    ParentCard("Sauvegarde") {
        Caption("Exportez ou restaurez les profils et la progression dans un fichier JSON local.")
        EqualRow {
            KlemoButton("Exporter", onExport, Modifier.weight(1f), accent = c.green, variant = ButtonVariant.PRIMARY, icon = Icons.Rounded.Download)
            KlemoButton("Importer", onImport, Modifier.weight(1f), accent = c.blue, variant = ButtonVariant.OUTLINED, icon = Icons.Rounded.Upload)
        }
        if (message != null) Caption(message, color = c.blueText)
    }
}

@Composable
internal fun AboutCard() {
    ParentCard("À propos") {
        Text(
            "Klémo v${BuildConfig.VERSION_NAME} — © Ivan Herboch, 2026.",
            color = LocalKlemo.current.text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Caption("Confidentialité : aucune publicité, aucun compte, aucun suivi, aucun microphone. Toutes les données restent sur cet appareil.")
        Fold("Licences") {
            Caption(
                "• Outfit & Playwrite France Traditionnelle (SIL OFL 1.1)\n" +
                    "• Imagier photographique Montessori (151 mots, 10 pièces, 6 avatars) & mascotte Léo : visuels originaux Klémo\n" +
                    "• Voix provisoires : Piper SIWIS (CC BY 4.0)\n" +
                    "• Icônes Material (Apache 2.0)",
            )
        }
    }
}
