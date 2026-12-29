package com.ivanherboch.klemo.feature.parent

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.ivanherboch.klemo.content.Advice
import com.ivanherboch.klemo.content.PlayRule
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionLength
import com.ivanherboch.klemo.content.advisedPlay
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.feature.rest.clockTime
import com.ivanherboch.klemo.ui.ButtonVariant
import com.ivanherboch.klemo.ui.Caption
import com.ivanherboch.klemo.ui.ChipRow
import com.ivanherboch.klemo.ui.KlemoButton
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.SectionTitle

/** Changer de classe ou reprendre tout le programme : un conseil à la fois, à suivre d'un appui. Rien ne change tant que les parents ne le décident pas. */
@Composable
internal fun AdviceCard(state: ParentAreaState, onFollow: (Advice) -> Unit) {
    val advice = state.advice?.takeIf { it !is Advice.Focus } ?: return
    val level = state.settings.levelOf(state.activeProfile)
    ParentCard("Un conseil pour ${state.activeProfile?.name ?: "votre enfant"}") {
        Text(
            when (advice) {
                is Advice.GoUp ->
                    "Tout ce que Klémo vérifie dans le programme ${level.ofClass} est acquis, et encore réussi du premier coup au moins une semaine après. Vous pouvez essayer ${advice.level.article}."
                is Advice.GoDown -> "Beaucoup de jeux ${level.ofClass} sont encore difficiles. Revenir un moment à ${advice.level.article} redonnerait confiance."
                else -> "Les leçons que vous aviez choisies ne posent plus de problème. « Jouer » peut reprendre un peu de tout."
            },
            color = LocalKlemo.current.text,
            style = MaterialTheme.typography.bodyMedium,
        )
        FollowButton(
            when (advice) {
                is Advice.GoUp -> "Passer en ${advice.level.inSentence}"
                is Advice.GoDown -> "Revenir en ${advice.level.inSentence}"
                else -> "Reprendre toute la classe"
            },
        ) { onFollow(advice) }
        Caption(
            if (advice is Advice.FullProgramme) "Vous pouvez changer d'avis à tout moment dans « Leçons »."
            else "La classe dans Klémo peut être différente de celle de l'école : parlez-en à son enseignant ou enseignante. Rien n'est effacé, et vous pouvez revenir en arrière.",
        )
    }
}

/** Ce qui résiste peut se travailler à chaque séance : le conseil est donné là où ces leçons sont expliquées. */
@Composable
internal fun FocusAdvice(advice: Advice.Focus, replacesChoice: Boolean, onFollow: (Advice) -> Unit) {
    val one = advice.skills.size == 1
    val bases = if (advice.bases.isEmpty()) "" else ", avec ce sur quoi ${if (one) "elle s'appuie" else "elles s'appuient"} (${advice.bases.joinToString(" · ") { it.label }})"
    FollowButton(if (one) "Travailler cette leçon" else "Travailler ces leçons") { onFollow(advice) }
    Caption(
        "« Jouer » ${if (one) "la fera travailler" else "les fera travailler"} à chaque séance$bases, le temps que cela devienne facile. " +
            if (replacesChoice) "Cela remplace les leçons déjà choisies." else "Vous pouvez changer d'avis à tout moment dans « Leçons ».",
    )
}

/** Le conseil vient d'être suivi : on peut encore revenir à ce que « Jouer » faisait avant. */
@Composable
internal fun UndoCard(onUndo: () -> Unit) {
    ParentCard("« Jouer » suit maintenant ce conseil") {
        KlemoButton("Annuler", onUndo, Modifier.fillMaxWidth(), variant = ButtonVariant.OUTLINED)
    }
}

@Composable
private fun FollowButton(label: String, onClick: () -> Unit) = KlemoButton(label, onClick, Modifier.fillMaxWidth(), accent = LocalKlemo.current.blue, variant = ButtonVariant.PRIMARY)

private val SchoolLevel.article: String get() = if (this == SchoolLevel.CP) "le CP" else "la ${label.lowercase()}"

private val SchoolLevel.placed: String get() = if (this == SchoolLevel.CP) "au CP" else "en ${label.lowercase()}"

/** Léo dort : les parents savent jusqu'à quand, passent l'écran à un frère ou une sœur ([siblings]), ou le réveillent. */
@Composable
internal fun RestingCard(name: String, untilMs: Long, siblings: List<ChildProfile>, actions: ParentAreaActions) {
    ParentCard("Léo dort jusqu'à ${clockTime(untilMs)}") {
        for (child in siblings) KlemoButton("Passer au profil de ${child.name}", { actions.onPlayAs(child) }, Modifier.fillMaxWidth(), accent = LocalKlemo.current.green, variant = ButtonVariant.PRIMARY)
        Caption("$name a joué le temps prévu. Pour que la pause garde son sens, mieux vaut ne la raccourcir qu'exceptionnellement.", color = LocalKlemo.current.text)
        KlemoButton("Laisser rejouer maintenant", actions.onLetPlay, Modifier.fillMaxWidth(), accent = LocalKlemo.current.blue, variant = ButtonVariant.OUTLINED)
    }
}

/** Les parents regardent la page d'un enfant qui ne joue pas : l'accueil retrouvera l'autre, sauf s'ils le changent ici. */
@Composable
internal fun WatchedCard(child: ChildProfile, playing: ChildProfile, isResting: Boolean, onPlayAs: () -> Unit) {
    ParentCard("Profil en cours : ${playing.name}") {
        Caption(
            "Vous regardez la page de ${child.name}. En quittant cet espace, Klémo reviendra à ${playing.name}." + if (isResting) " Léo dort encore pour ${child.name}." else "",
            color = LocalKlemo.current.text,
        )
        KlemoButton("Passer au profil de ${child.name}", onPlayAs, Modifier.fillMaxWidth(), accent = LocalKlemo.current.blue, variant = ButtonVariant.OUTLINED)
    }
}

/** Temps de jeu avant la pause, durée de la pause, et longueur d'une séance. [together] : nul si cet enfant n'est pas celui qui joue. */
@Composable
internal fun PlayTimeCard(state: ParentAreaState, actions: ParentAreaActions, together: Boolean?) {
    val rule = state.settings.playRule
    val level = state.settings.levelOf(state.activeProfile)
    ParentCard("Temps de jeu") {
        if (together != null) {
            ToggleRow("Nous jouons à deux", together, actions.onPlayTogether)
            Caption(
                "Les livres d'images, et les jeux d'oreille au CP, ne comptent alors plus dans son temps de jeu. Léo attend aussi plus longtemps avant de répéter. " +
                    "Cela s'arrête tout seul quand vous quittez Klémo.",
            )
        }
        AdvisedPlay(level, rule, actions.onSetPlayRule)
        SectionTitle("Jouer au plus")
        ChipRow(
            options = PlayRule.PLAY_CHOICES,
            isSelected = { it == rule.playMinutes },
            label = { if (it == PlayRule.NO_LIMIT) "Sans limite" else "$it min" },
            onSelect = { actions.onSetPlayRule(rule.playing(it)) },
        )
        if (!rule.isOn) Caption(level.screenAdvice, color = LocalKlemo.current.text)
        if (rule.isOn) {
            SectionTitle("Puis une pause")
            ChipRow(
                options = PlayRule.REST_CHOICES,
                isSelected = { it == rule.restMinutes },
                label = { if (it == PlayRule.UNTIL_TOMORROW) "Jusqu'à demain" else hoursOf(it) },
                onSelect = { actions.onSetPlayRule(rule.copy(restMinutes = it)) },
            )
            SectionTitle("Au plus par jour")
            ChipRow(
                options = PlayRule.DAY_CHOICES.filter { it == PlayRule.NO_LIMIT || it >= rule.playMinutes },
                isSelected = { it == rule.dayMinutes },
                label = { if (it == PlayRule.NO_LIMIT) "Pas de maximum" else "$it min" },
                onSelect = { actions.onSetPlayRule(rule.copy(dayMinutes = it)) },
            )
            Caption(
                "Léo prévient trois minutes avant, puis demande qu'on éteigne sa lampe et s'endort. Un jeu ou une leçon commencés vont toujours au bout : " +
                    "la pause peut donc arriver quelques minutes plus tard.",
            )
            ToggleRow("L'icône de Klémo dort aussi", state.iconSleeps, actions.onSetIconSleeps)
            Caption(
                if (state.homeDropsIcons) "Votre écran d'accueil retire l'icône quand elle change : mieux vaut laisser ce réglage éteint."
                else "Si l'icône quitte l'écran d'accueil après une pause, éteignez ce réglage.",
            )
        }
        SectionTitle("Une séance")
        val lengths = SessionLength.of(level)
        if (lengths.size > 1) {
            ChipRow(
                options = lengths,
                isSelected = { it == SessionLength.of(level, state.settings.sessionMinutes) },
                label = { it.label },
                onSelect = { actions.onSetSessionMinutes(it.stored) },
            )
        }
        val length = SessionLength.of(level, state.settings.sessionMinutes)
        Caption("Environ ${length.minutes} minutes : ${length.games} jeux, et une petite leçon quand quelque chose est nouveau.", color = LocalKlemo.current.text)
    }
}

/** Ce que Klémo conseille à cet âge, et un bouton pour y revenir si les parents ont choisi autre chose. */
@Composable
private fun AdvisedPlay(level: SchoolLevel, rule: PlayRule, onSet: (PlayRule) -> Unit) {
    val advised = level.advisedPlay
    Caption("Conseillé ${level.placed} : ${advised.told}", color = LocalKlemo.current.text)
    if (level == SchoolLevel.PETITE) Caption("À cet âge, une seule partie par jour suffit : choisissez alors une pause « Jusqu'à demain ».")
    if (rule != advised) KlemoButton("Reprendre ces durées", { onSet(advised) }, Modifier.fillMaxWidth(), accent = LocalKlemo.current.blue, variant = ButtonVariant.OUTLINED)
}

/** « 10 minutes de jeu, 3 h de pause, 20 minutes par jour au plus. » */
internal val PlayRule.told: String get() = "$playMinutes minutes de jeu, ${hoursOf(restMinutes)} de pause, $dayMinutes minutes par jour au plus."

private fun hoursOf(minutes: Int): String = when {
    minutes < 60 -> "$minutes min"
    minutes % 60 == 0 -> "${minutes / 60} h"
    else -> "${minutes / 60} h ${minutes % 60}"
}
