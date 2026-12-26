package com.ivanherboch.klemo.feature.parent

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.content.Advice
import com.ivanherboch.klemo.content.PlayRule
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.skills
import com.ivanherboch.klemo.feature.rest.clockTime
import com.ivanherboch.klemo.ui.ButtonVariant
import com.ivanherboch.klemo.ui.Caption
import com.ivanherboch.klemo.ui.ChipRow
import com.ivanherboch.klemo.ui.InfoPill
import com.ivanherboch.klemo.ui.KlemoButton
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.SectionTitle

/** Le conseil du moment, un seul, et de quoi le suivre d'un appui. Rien ne change tant que les parents ne le décident pas. */
@Composable
internal fun AdviceCard(state: ParentAreaState, onFollow: (Advice) -> Unit) {
    val advice = state.advice ?: return
    val name = state.activeProfile?.name ?: "votre enfant"
    val level = state.settings.levelOf(state.activeProfile)
    val replacesChoice = advice is Advice.Focus && state.hasChosenLessons
    ParentCard("Un conseil pour $name") {
        Text(
            when (advice) {
                is Advice.Focus -> if (advice.skills.size == 1) {
                    "Une leçon résiste encore. « Jouer » peut la faire travailler à chaque séance, le temps qu'elle devienne facile."
                } else {
                    "Quelques leçons résistent encore. « Jouer » peut les faire travailler à chaque séance, le temps qu'elles deviennent faciles."
                }
                Advice.FullProgramme -> "Les leçons que vous aviez choisies ne posent plus de problème. « Jouer » peut reprendre un peu de tout."
                is Advice.GoUp ->
                    "Tout ce que Klémo vérifie dans le programme ${level.ofClass} est acquis, et encore réussi du premier coup au moins une semaine après. Vous pouvez essayer ${advice.level.article}."
                is Advice.GoDown -> "Beaucoup de jeux ${level.ofClass} sont encore difficiles. Revenir un moment à ${advice.level.article} redonnerait confiance."
            },
            color = LocalKlemo.current.text,
            style = MaterialTheme.typography.bodyMedium,
        )
        if (advice is Advice.Focus) {
            SkillPills(advice.skills, LocalKlemo.current.gold)
            if (advice.bases.isNotEmpty()) {
                Caption("Klémo y ajoute ce sur quoi ${if (advice.skills.size == 1) "elle s'appuie" else "elles s'appuient"} :")
                SkillPills(advice.bases, LocalKlemo.current.blue)
            }
        }
        KlemoButton(
            when (advice) {
                is Advice.Focus -> if (advice.skills.size == 1) "Travailler cette leçon" else "Travailler ces leçons"
                Advice.FullProgramme -> "Reprendre toute la classe"
                is Advice.GoUp -> "Passer en ${advice.level.label.inClass}"
                is Advice.GoDown -> "Revenir en ${advice.level.label.inClass}"
            },
            { onFollow(advice) },
            Modifier.fillMaxWidth(),
            accent = LocalKlemo.current.blue,
            variant = ButtonVariant.PRIMARY,
        )
        Caption(
            when {
                replacesChoice -> "Cela remplace les leçons déjà choisies. Vous pouvez changer d'avis à tout moment dans « Leçons »."
                advice is Advice.GoUp || advice is Advice.GoDown ->
                    "La classe dans Klémo peut être différente de celle de l'école : parlez-en à son enseignant ou enseignante. Rien n'est effacé, et vous pouvez revenir en arrière."
                else -> "Vous pouvez changer d'avis à tout moment dans « Leçons »."
            },
        )
    }
}

/** « Passer en grande section », « Passer en CP ». */
private val String.inClass: String get() = if (this == SchoolLevel.CP.label) this else lowercase()

private val SchoolLevel.article: String get() = if (this == SchoolLevel.CP) "le CP" else "la ${label.lowercase()}"

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SkillPills(skills: List<Skill>, accent: Color) = FlowRow(
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalArrangement = Arrangement.spacedBy(6.dp),
) {
    for (skill in skills) InfoPill(skill.label, accent = accent)
}

/** Léo dort : les parents savent jusqu'à quand, et peuvent le réveiller. */
@Composable
internal fun RestingCard(name: String, untilMs: Long, onLetPlay: () -> Unit) {
    ParentCard("Léo dort jusqu'à ${clockTime(untilMs)}") {
        Caption("$name a joué le temps prévu. Pour que la pause garde son sens, mieux vaut ne la raccourcir qu'exceptionnellement.", color = LocalKlemo.current.text)
        KlemoButton("Laisser rejouer maintenant", onLetPlay, Modifier.fillMaxWidth(), accent = LocalKlemo.current.blue, variant = ButtonVariant.OUTLINED)
    }
}

/** Temps de jeu avant la pause, durée de la pause, et longueur d'une séance. */
@Composable
internal fun PlayTimeCard(state: ParentAreaState, actions: ParentAreaActions) {
    val rule = state.settings.playRule
    ParentCard("Temps de jeu") {
        SectionTitle("Jouer au plus")
        ChipRow(
            options = PlayRule.PLAY_CHOICES,
            isSelected = { it == rule.playMinutes },
            label = { if (it == PlayRule.NO_LIMIT) "Sans limite" else "$it min" },
            onSelect = { actions.onSetPlayRule(rule.copy(playMinutes = it)) },
        )
        if (rule.isOn) {
            SectionTitle("Puis une pause")
            ChipRow(
                options = PlayRule.REST_CHOICES,
                isSelected = { it == rule.restMinutes },
                label = {
                    when {
                        it == PlayRule.UNTIL_TOMORROW -> "Jusqu'à demain"
                        it < 60 -> "$it min"
                        else -> "${it / 60} h"
                    }
                },
                onSelect = { actions.onSetPlayRule(rule.copy(restMinutes = it)) },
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
        SectionTitle("Une séance dure environ")
        ChipRow(
            options = SESSION_MINUTES,
            isSelected = { it == state.settings.sessionMinutes },
            label = { "$it min" },
            onSelect = actions.onSetSessionMinutes,
        )
    }
}

private val SESSION_MINUTES = listOf(5, 7, 10)
