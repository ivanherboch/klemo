package com.ivanherboch.klemo.feature.parent

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.content.Advice
import com.ivanherboch.klemo.content.Change
import com.ivanherboch.klemo.content.ChildReport
import com.ivanherboch.klemo.content.Outcome
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.SkillReport
import com.ivanherboch.klemo.content.SkillState
import com.ivanherboch.klemo.content.Standing
import com.ivanherboch.klemo.content.Step
import com.ivanherboch.klemo.content.buildsOn
import com.ivanherboch.klemo.content.goalIn
import com.ivanherboch.klemo.content.guide
import com.ivanherboch.klemo.ui.ButtonVariant
import com.ivanherboch.klemo.ui.Caption
import com.ivanherboch.klemo.ui.KlemoButton
import com.ivanherboch.klemo.ui.KlemoSheet
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.SectionTitle
import com.ivanherboch.klemo.ui.icons.TouchApp
import com.ivanherboch.klemo.ui.tied
import java.time.temporal.ChronoUnit

/** La fiche d'une compétence, dans un tiroir. [chosen] : les leçons que « Jouer » suit ; [replaces] : en suivre une autre ferait oublier un choix, même mis de côté. */
@Composable
internal fun SkillSheet(skill: Skill, report: ChildReport, chosen: Set<Skill>, replaces: Boolean, onOpen: (Skill) -> Unit, onFollow: (Advice) -> Unit, onClose: () -> Unit) {
    KlemoSheet(title = skill.label, onClose = onClose) { SkillDetails(skill, report, chosen, replaces, onOpen, onFollow = { onFollow(it); onClose() }) }
}

/** Ce que l'enfant apprend et à quoi cela sert, où il en est, une idée à la maison, le détail pour qui le veut, et de quoi travailler cette seule leçon. */
@Composable
internal fun ColumnScope.SkillDetails(skill: Skill, report: ChildReport, chosen: Set<Skill>, replaces: Boolean, onOpen: (Skill) -> Unit, onFollow: (Advice) -> Unit) {
    val c = LocalKlemo.current
    val mine = report.skills.firstOrNull { it.skill == skill } ?: return
    val state = mine.state
    val guide = skill.guide
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(guide.aim.tied(), color = c.text, style = MaterialTheme.typography.bodyLarge)
        Caption(guide.why, color = c.text)
        skill.goalIn(report.level)?.let { Caption("Repère ${report.level.ofClass} : $it") }
        SectionTitle("Où en est votre enfant")
        Row(Modifier.semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StandingMark(mine.standing, 28.dp)
            Text(mine.standing.label, color = c.text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        Text(explanation(mine, report).tied(), color = c.text, style = MaterialTheme.typography.bodyMedium)
        report.changes.firstOrNull { it.skill == skill && it !is Change.Acquired }?.told(report)?.let { (what, proof) -> Caption("$what. $proof", color = c.text) }
        Pills("Confond", mine.confusions.map { "${it.one} et ${it.other} : ${it.times} fois" }, c.gold)
        Pills("Hésite encore", mine.shaky, c.gold)
        if (state != null) Caption(rhythm(state, report, skill))
        if (mine.steps.isNotEmpty()) {
            SectionTitle("Étapes franchies : ${mine.steps.size} sur ${Step.entries.size}")
            Path(mine)
        }
        SectionTitle("À la maison, sans écran")
        Text(mine.homeIdea.text.tied(), color = c.text, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(4.dp))
        if (state != null && !skill.isGesture) {
            Fold("Le détail de ses jeux") {
                LastGames(mine.outcomes)
                Pills("Reconnaît bien", mine.sure, c.green)
            }
        }
        val base = report.skills.firstOrNull { it.skill == skill.buildsOn }
        if (base != null) {
            SectionTitle("S'appuie sur")
            SkillRow(base, onOpen, lead = base.standing.label, note = base.skill.guide.aim)
        }
        if (skill in chosen) {
            Caption("Cette leçon fait partie de celles que vous avez choisies. Pour changer : « Leçons ».")
        } else if (mine.standing != Standing.ACQUIRED) {
            KlemoButton("Travailler cette leçon", { onFollow(Advice.Focus(listOf(skill))) }, Modifier.fillMaxWidth(), accent = c.blue, variant = ButtonVariant.PRIMARY)
            Caption("« Jouer » la fera travailler à chaque séance${if (replaces) ", à la place des leçons déjà choisies" else ""}, avec un peu de révision. Pour revenir à toute la classe : « Leçons ».")
        }
    }
}

/** Les cinq étapes, en toutes lettres : ce qui est franchi, la prochaine en gras, et ce qui viendra. */
@Composable
private fun Path(mine: SkillReport) {
    val c = LocalKlemo.current
    val next = Step.entries.firstOrNull { it !in mine.steps }
    for (step in Step.entries) {
        val done = step in mine.steps
        Row(
            Modifier.semantics(mergeDescendants = true) { stateDescription = if (done) "franchie" else if (step == next) "la prochaine" else "plus tard" },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Mark(c.blue, if (done) Icons.Rounded.Check else null, 20.dp)
            Text(
                step.told(mine.state, isNext = step == next),
                color = if (done || step == next) c.text else c.muted,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (step == next) FontWeight.Bold else null,
            )
        }
    }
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
