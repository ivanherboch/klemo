package com.ivanherboch.klemo.feature.parent

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.content.ChildReport
import com.ivanherboch.klemo.content.DayOfPlay
import com.ivanherboch.klemo.content.Domain
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.SkillReport
import com.ivanherboch.klemo.content.SpacedReview
import com.ivanherboch.klemo.content.Standing
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.ui.Caption
import com.ivanherboch.klemo.ui.InfoPill
import com.ivanherboch.klemo.ui.KlemoColors
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.SectionTitle
import java.time.format.TextStyle
import java.util.Locale

// Le tableau de bord des parents : la vue d'ensemble d'abord, le détail au toucher. Un état se lit toujours à sa couleur, à son signe et à son mot.

internal val Standing.label: String
    get() = when (this) {
        Standing.ACQUIRED -> "Acquis"
        Standing.GROWING -> "En bonne voie"
        Standing.WEAK -> "À renforcer"
        Standing.FRESH -> "À découvrir"
        Standing.PRACTISED -> "Pratiqué"
    }

internal fun Standing.color(c: KlemoColors): Color = when (this) {
    Standing.ACQUIRED -> c.green
    Standing.GROWING, Standing.PRACTISED -> c.blue
    Standing.WEAK -> c.select
    Standing.FRESH -> c.outline
}

private val Standing.icon: ImageVector?
    get() = when (this) {
        Standing.ACQUIRED -> Icons.Rounded.Check
        Standing.GROWING -> Icons.Rounded.KeyboardArrowUp
        Standing.WEAK -> Icons.Rounded.Refresh
        Standing.PRACTISED -> Icons.Rounded.Edit
        Standing.FRESH -> null
    }

/** Un signe blanc ou nuit sur une pastille de couleur ; un anneau vide pour ce qui reste à découvrir. Le mot qui va avec est toujours à côté. */
@Composable
internal fun Mark(color: Color, icon: ImageVector?, size: Dp = 22.dp) {
    val c = LocalKlemo.current
    if (icon == null) {
        Box(Modifier.size(size).border(2.5.dp, c.outlineStrong, CircleShape))
    } else {
        Box(Modifier.size(size).clip(CircleShape).background(color), Alignment.Center) {
            Icon(icon, contentDescription = null, tint = if (color == c.select) c.text else Color.White, modifier = Modifier.size(size * 0.76f))
        }
    }
}

@Composable
internal fun StandingMark(standing: Standing, size: Dp = 22.dp) = Mark(standing.color(LocalKlemo.current), standing.icon, size)

/** Ce que Klémo juge, dans l'ordre où la barre le montre. */
private val JUDGED = listOf(Standing.ACQUIRED, Standing.GROWING, Standing.WEAK, Standing.FRESH)

/** Un tout partagé entre les quatre états ; les nombres sont écrits à côté. */
@Composable
private fun SplitBar(skills: List<SkillReport>, height: Dp) {
    val c = LocalKlemo.current
    val counts = JUDGED.map { standing -> standing to skills.count { it.standing == standing } }.filter { it.second > 0 }
    Row(Modifier.fillMaxWidth().height(height).clip(CircleShape).clearAndSetSemantics {}, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        for ((standing, count) in counts) Box(Modifier.weight(count.toFloat()).fillMaxHeight().background(standing.color(c)))
    }
}

/** La vue d'ensemble : quatre nombres, une phrase, et ce qui vient d'être acquis. */
@Composable
internal fun OverviewCard(name: String, report: ChildReport, onOpen: (Skill) -> Unit) {
    val c = LocalKlemo.current
    ParentCard("Où en est $name") {
        Caption("${report.judged.size} compétences au programme ${report.level.ofClass}")
        SplitBar(report.judged, 14.dp)
        Figures(JUDGED.map { standing -> Figure("${report.judged.count { it.standing == standing }}", standing.label, standing) })
        Text(headline(name, report), color = c.text, style = MaterialTheme.typography.bodyMedium)
        if (report.newlyAcquired.isNotEmpty()) {
            SectionTitle("Acquis récemment")
            Column { for (skill in report.newlyAcquired.take(MOST_NEWS)) SkillRow(skill, onOpen, note = dayLabel(report.dayOf(skill.state!!.acquiredAt), report.today)) }
        }
    }
}

private fun headline(name: String, report: ChildReport): String {
    val weak = report.judged.count { it.standing == Standing.WEAK }
    return when {
        report.skills.all { it.state == null } -> "Ce tableau de bord se remplira tout seul, dès les premiers jeux de $name."
        weak >= MANY_WEAK -> "Plusieurs compétences résistent en ce moment : Klémo simplifie ces jeux et revient sur les bases."
        weak > 1 -> "$name avance. $weak compétences résistent encore : Klémo les reprend en premier."
        weak == 1 -> "$name avance. Une compétence résiste encore : Klémo y revient."
        else -> "$name avance bien : rien ne résiste en ce moment."
    }
}

/** Un nombre et ce qu'il compte ; [standing] : l'état dont il porte la pastille. */
private class Figure(val value: String, val label: String, val standing: Standing? = null)

/** Des nombres côte à côte ; écrits en grand, ils passent à deux par ligne plutôt que d'être coupés. */
@Composable
private fun Figures(figures: List<Figure>) {
    val perRow = if (LocalDensity.current.fontScale > LARGE_FONT) 2 else figures.size
    for (row in figures.chunked(perRow)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) { for (figure in row) FigureTile(figure) }
    }
}

@Composable
private fun RowScope.FigureTile(figure: Figure) {
    val c = LocalKlemo.current
    Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            figure.standing?.let { StandingMark(it) }
            Text(figure.value, color = c.text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1)
        }
        Text(figure.label, color = c.muted, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
    }
}

/** Le rythme des sept derniers jours. */
@Composable
internal fun WeekCard(report: ChildReport) {
    ParentCard("Ces 7 derniers jours") {
        if (!report.hasJournal) {
            Caption("Klémo note chaque jeu depuis cette version : ce relevé commence au prochain.")
            return@ParentCard
        }
        Figures(
            listOf(
                Figure(duration(report.minutes), "dans les jeux"),
                Figure("${report.daysPlayed} sur 7", "jours de jeu"),
                Figure(if (report.games == 0) "–" else "${report.alone} sur ${report.games}", "du premier coup"),
            ),
        )
        if (report.daysPlayed > 0) DayBars(report.days)
        Caption("Le nombre de réussites du premier coup ne grimpe pas forcément : dès qu'un jeu devient facile, Klémo en propose un plus difficile.")
    }
}

private fun duration(minutes: Int): String = if (minutes < 60) "$minutes min" else "${minutes / 60} h ${"%02d".format(minutes % 60)}"

@Composable
private fun DayBars(days: List<DayOfPlay>) {
    val c = LocalKlemo.current
    // Une échelle qui ne change pas pour un petit jour : cinq minutes ne remplissent pas la colonne.
    val most = days.maxOf { it.minutes }.coerceAtLeast(LEAST_SCALE)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
        for (day in days) {
            val name = day.date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.FRANCE)
            Column(
                Modifier.weight(1f).clearAndSetSemantics { contentDescription = "$name : ${day.minutes} min" },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (day.minutes > 0) {
                    Text("${day.minutes}", color = c.text, style = MaterialTheme.typography.labelMedium)
                    Box(Modifier.widthIn(max = 24.dp).fillMaxWidth().height(BAR_HEIGHT * day.minutes / most).clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)).background(c.muted))
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(c.outline))
                Text(name.take(3), color = c.muted, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
    Caption("Minutes de jeu par jour, leçons comprises.")
}

/** Une ligne par domaine du programme ; le toucher déplie ses compétences, et chacune ouvre sa fiche. */
@Composable
internal fun SkillsCard(state: ParentAreaState, report: ChildReport, onOpen: (Skill) -> Unit) {
    ParentCard("Ses compétences") {
        Caption("Le nombre de compétences acquises, domaine par domaine. Touchez un domaine, puis une compétence, pour voir le détail.")
        for (domain in Domain.entries) {
            val skills = report.skills.filter { it.skill.domain == domain }
            if (skills.isEmpty()) continue
            val judged = skills.filterNot { it.skill.isGesture }
            Fold(domain.label, note = "${judged.count { it.standing == Standing.ACQUIRED }} sur ${judged.size}", under = { SplitBar(judged, 8.dp) }) {
                Column { for (skill in skills) SkillRow(skill, onOpen, note = skill.standing.label) }
            }
        }
        SoundsFold(state)
        Caption("Une compétence est acquise quand elle est réussie du premier coup trois jours différents, jusqu'aux jeux les plus difficiles de la classe. Ces mots décrivent les jeux de Klémo : ils ne remplacent pas l'avis de l'école.")
    }
}

/** Une compétence, son état et la porte de sa fiche. */
@Composable
internal fun SkillRow(report: SkillReport, onOpen: (Skill) -> Unit, note: String) {
    val c = LocalKlemo.current
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button) { onOpen(report.skill) }.heightIn(min = 52.dp).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        StandingMark(report.standing)
        Column(Modifier.weight(1f)) {
            Text(report.skill.label, color = c.text, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(note, color = c.muted, style = MaterialTheme.typography.labelMedium)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = c.muted)
    }
}

/** Où en est chaque lettre et chaque son. En petite section, on n'apprend que le nom des lettres : rien n'y parle de sons. */
@Composable
private fun SoundsFold(state: ParentAreaState) {
    val c = LocalKlemo.current
    val sounds = state.sounds
    if (sounds.known.isEmpty() && sounds.learning.isEmpty()) return
    val lettersOnly = state.settings.levelOf(state.activeProfile) == SchoolLevel.PETITE
    Fold(if (lettersOnly) "Lettres" else "Lettres et sons", note = "${sounds.known.size} sur ${sounds.known.size + sounds.learning.size}") {
        Caption(if (lettersOnly) "Les lettres que votre enfant a déjà rencontrées, une par une." else "Les lettres et les sons que votre enfant a déjà rencontrés, un par un.")
        LetterTiles(if (lettersOnly) "Acquises" else "Acquis", sounds.known, c.green)
        LetterTiles("En cours", sounds.learning, c.blue)
        LetterTiles("À revoir maintenant", sounds.due, c.gold)
        Caption(if (lettersOnly) "Une lettre est acquise après ${SpacedReview.MASTER_DAYS} jours de réussite." else "Une lettre ou un son est acquis après ${SpacedReview.MASTER_DAYS} jours de réussite.")
        if (state.wordsReadCount > 0) Caption("Mots écoutés dans l'imagier et les jeux : ${state.wordsReadCount}.")
    }
}

/** Chaque lettre dans sa case, bien à part de sa voisine : côte à côte, on croirait lire un mot. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LetterTiles(title: String, letters: List<String>, accent: Color) {
    if (letters.isEmpty()) return
    val role = LocalKlemo.current.role(accent)
    val shape = RoundedCornerShape(10.dp)
    SectionTitle("$title : ${letters.size}")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        for (letter in letters) {
            Text(
                letter,
                color = role.text,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.background(role.fill.copy(alpha = 0.10f), shape).border(1.5.dp, role.fill.copy(alpha = 0.55f), shape).widthIn(min = 42.dp).padding(horizontal = 10.dp, vertical = 8.dp),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun Pills(title: String, labels: List<String>, accent: Color) {
    if (labels.isEmpty()) return
    SectionTitle(title)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { for (label in labels) InfoPill(label, accent = accent) }
}

/** Ce que le réglage automatique prépare : les parents voient pourquoi un jeu revient. */
@Composable
internal fun PlanCard(state: ParentAreaState, report: ChildReport) {
    val c = LocalKlemo.current
    val plan = report.plan
    if (plan.isEmpty || report.skills.all { it.state == null }) return
    val chosen = state.settings.programmeOf(state.activeProfile).isNotEmpty()
    ParentCard("Ce que « Jouer » prépare") {
        if (chosen) Caption("Vous avez choisi des leçons : « Jouer » ne prend que parmi elles.")
        Pills("À reprendre d'abord", plan.again.map { it.label }, c.gold)
        Pills("En cours, à revoir ces jours-ci", plan.learning.map { it.label }, c.blue)
        Pills("Acquis, à vérifier", plan.check.map { it.label }, c.green)
        Pills(if (plan.hasRoom) "À découvrir ensuite" else "À découvrir quand le reste tiendra mieux", plan.fresh.map { it.label }, c.muted)
        Caption(
            "Comme un professeur particulier, Klémo rappelle la dernière leçon, reprend ce qui bloque, puis en commence une autre s'il y a de la place. " +
                "Chaque jeu devient plus simple ou plus difficile tout seul.",
        )
    }
}

private const val MOST_NEWS = 3
private const val MANY_WEAK = 5
private const val LEAST_SCALE = 15
private const val LARGE_FONT = 1.25f
private val BAR_HEIGHT = 64.dp
