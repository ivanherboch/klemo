package com.ivanherboch.klemo.feature.parent

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.content.Advice
import com.ivanherboch.klemo.content.ChildReport
import com.ivanherboch.klemo.content.Difficulty
import com.ivanherboch.klemo.content.Outcome
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.SkillReport
import com.ivanherboch.klemo.content.SkillState
import com.ivanherboch.klemo.content.Standing
import com.ivanherboch.klemo.content.buildsOn
import com.ivanherboch.klemo.ui.ButtonVariant
import com.ivanherboch.klemo.ui.Caption
import com.ivanherboch.klemo.ui.KlemoButton
import com.ivanherboch.klemo.ui.KlemoSheet
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.SectionTitle
import com.ivanherboch.klemo.ui.icons.TouchApp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/** La fiche d'une compétence, dans un tiroir. [chosen] : les leçons que « Jouer » suit ; [replaces] : en suivre une autre ferait oublier un choix, même mis de côté. */
@Composable
internal fun SkillSheet(skill: Skill, report: ChildReport, chosen: Set<Skill>, replaces: Boolean, onOpen: (Skill) -> Unit, onFollow: (Advice) -> Unit, onClose: () -> Unit) {
    KlemoSheet(title = skill.label, onClose = onClose) { SkillDetails(skill, report, chosen, replaces, onOpen, onFollow = { onFollow(it); onClose() }) }
}

/** Où l'enfant en est, ce qui le fait hésiter, sur quoi cela s'appuie, et de quoi travailler cette seule leçon. */
@Composable
internal fun ColumnScope.SkillDetails(skill: Skill, report: ChildReport, chosen: Set<Skill>, replaces: Boolean, onOpen: (Skill) -> Unit, onFollow: (Advice) -> Unit) {
    val c = LocalKlemo.current
    val mine = report.skills.firstOrNull { it.skill == skill } ?: return
    val state = mine.state
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StandingMark(mine.standing, 28.dp)
            Text(mine.standing.label, color = c.text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        Text(explanation(mine, report), color = c.text, style = MaterialTheme.typography.bodyMedium)
        if (state != null && !skill.isGesture) {
            SectionTitle("Difficulté des jeux")
            DifficultyScale(state.difficulty)
            LastGames(mine.outcomes)
            Pills("Reconnaît bien", mine.sure, c.green)
            Pills("Hésite encore", mine.shaky, c.gold)
            Pills("Confond", mine.confusions.map { "${it.one} et ${it.other} : ${it.times} fois" }, c.gold)
        }
        val base = report.skills.firstOrNull { it.skill == skill.buildsOn }
        if (base != null) {
            SectionTitle("S'appuie sur")
            SkillRow(base, onOpen, note = base.standing.label)
        }
        if (state != null) Caption(rhythm(state, report, skill))
        if (skill in chosen) {
            Caption("Cette leçon fait partie de celles que vous avez choisies. Pour changer : « Leçons ».")
        } else if (mine.standing != Standing.ACQUIRED) {
            KlemoButton("Travailler cette leçon", { onFollow(Advice.Focus(listOf(skill))) }, Modifier.fillMaxWidth(), accent = c.blue, variant = ButtonVariant.PRIMARY)
            Caption("« Jouer » la fera travailler à chaque séance${if (replaces) ", à la place des leçons déjà choisies" else ""}, avec un peu de révision. Pour revenir à toute la classe : « Leçons ».")
        }
    }
}

private fun explanation(mine: SkillReport, report: ChildReport): String {
    val state = mine.state
    return when (mine.standing) {
        Standing.ACQUIRED -> "Depuis ${sinceLabel(report.dayOf(state!!.acquiredAt), report.today)}. " +
            if (state.stumbles > 0) "Un faux pas au dernier jeu : Klémo le vérifie dès la prochaine fois." else "Klémo vérifie de temps en temps que cela tient."
        Standing.GROWING -> when (val days = state!!.successDays) {
            0 -> "Pour que ce soit acquis, il faudra réussir du premier coup trois jours différents, jusqu'aux jeux les plus difficiles de la classe."
            1 -> "Réussi du premier coup un jour. Il en faut trois, jusqu'aux jeux les plus difficiles de la classe."
            2 -> "Réussi du premier coup deux jours différents. Il en faut trois, jusqu'aux jeux les plus difficiles de la classe."
            else -> "Réussi du premier coup $days jours différents. Il reste à y arriver plusieurs fois de suite dans les jeux les plus difficiles de la classe."
        }
        Standing.WEAK -> "Même simplifié, ce jeu demande encore de l'aide. Klémo refait la petite leçon et y revient un autre jour."
        Standing.FRESH -> "Pas encore travaillé dans cette classe. Une petite leçon viendra avant le premier jeu."
        Standing.PRACTISED -> "Un geste ou une comptine se pratique : Klémo ne les juge pas."
    }
}

/** Trois crans ; l'état se lit aussi en toutes lettres. */
@Composable
private fun DifficultyScale(difficulty: Difficulty) {
    val c = LocalKlemo.current
    Row(Modifier.fillMaxWidth().clearAndSetSemantics {}, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for (step in Difficulty.entries) Box(Modifier.weight(1f).height(8.dp).clip(CircleShape).background(if (step <= difficulty) c.blue else c.surfaceHi))
    }
    Caption(
        when (difficulty) {
            Difficulty.EASY -> "Simplifiés : deux choix, de petites quantités."
            Difficulty.NORMAL -> "Ceux de sa classe."
            Difficulty.HARD -> "Les plus difficiles de sa classe."
        },
    )
}

private val Outcome.label: String
    get() = when (this) {
        Outcome.ALONE -> "du premier coup"
        Outcome.HELPED -> "avec une aide"
        Outcome.SHOWN -> "montré par Léo"
    }

@Composable
private fun OutcomeMark(outcome: Outcome, size: Dp = 26.dp) {
    val c = LocalKlemo.current
    when (outcome) {
        Outcome.ALONE -> Mark(c.green, Icons.Rounded.Check, size)
        Outcome.HELPED -> Mark(c.blue, Icons.Rounded.TouchApp, size)
        Outcome.SHOWN -> Mark(c.select, Icons.Rounded.Face, size)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LastGames(outcomes: List<Outcome>) {
    if (outcomes.isEmpty()) return
    val c = LocalKlemo.current
    SectionTitle("Ses derniers jeux, le plus récent à droite")
    Row(
        Modifier.clearAndSetSemantics { contentDescription = outcomes.joinToString(", ") { it.label } },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) { for (outcome in outcomes) OutcomeMark(outcome) }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (outcome in Outcome.entries.filter { it in outcomes }) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                OutcomeMark(outcome, 18.dp)
                Text("${outcome.label} : ${outcomes.count { it == outcome }}", color = c.muted, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

private fun rhythm(state: SkillState, report: ChildReport, skill: Skill): String {
    val last = "Travaillé ${dayLabel(report.dayOf(state.lastPlayedAt), report.today)}."
    val wait = ChronoUnit.DAYS.between(report.today, report.dayOf(state.dueAt))
    return when {
        skill.isGesture -> last
        // Un dernier jeu noté dans l'avenir : la date de la tablette a été corrigée depuis.
        wait <= 0L || report.dayOf(state.lastPlayedAt) > report.today -> "$last Revient dans une des prochaines séances."
        wait == 1L -> "$last Revient à partir de demain."
        else -> "$last Revient dans $wait jours environ."
    }
}

/** « aujourd'hui », « hier », « il y a 4 jours », « le 12 mars ». */
internal fun dayLabel(day: LocalDate, today: LocalDate): String = when (val ago = ChronoUnit.DAYS.between(day, today)) {
    in Long.MIN_VALUE..0L -> "aujourd'hui"
    1L -> "hier"
    in 2L..6L -> "il y a $ago jours"
    else -> "le ${dayOfMonth(day)}"
}

private fun sinceLabel(day: LocalDate, today: LocalDate): String = if (day >= today.minusDays(1)) dayLabel(day, today) else "le ${dayOfMonth(day)}"

private fun dayOfMonth(day: LocalDate): String = if (day.dayOfMonth == 1) "1er ${MONTH.format(day)}" else "${day.dayOfMonth} ${MONTH.format(day)}"

private val MONTH = DateTimeFormatter.ofPattern("MMMM", Locale.FRANCE)
