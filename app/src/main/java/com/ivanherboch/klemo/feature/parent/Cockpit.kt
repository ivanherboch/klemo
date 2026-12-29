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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ivanherboch.klemo.content.Advice
import com.ivanherboch.klemo.content.ChildReport
import com.ivanherboch.klemo.content.DayOfPlay
import com.ivanherboch.klemo.content.Domain
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.SkillReport
import com.ivanherboch.klemo.content.SpacedReview
import com.ivanherboch.klemo.content.Standing
import com.ivanherboch.klemo.content.Step
import com.ivanherboch.klemo.content.goalIn
import com.ivanherboch.klemo.content.guide
import com.ivanherboch.klemo.content.unseen
import com.ivanherboch.klemo.ui.ButtonVariant
import com.ivanherboch.klemo.ui.Caption
import com.ivanherboch.klemo.ui.InfoPill
import com.ivanherboch.klemo.ui.KlemoButton
import com.ivanherboch.klemo.ui.KlemoColors
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.SectionTitle
import com.ivanherboch.klemo.ui.tied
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

/** La vue d'ensemble : quatre nombres, ce qu'ils veulent dire, puis ce qui réussit et ce qui résiste. */
@Composable
internal fun OverviewCard(name: String, report: ChildReport) {
    val c = LocalKlemo.current
    ParentCard("Où en est $name") {
        Caption("${report.judged.size} compétences au programme ${report.level.ofClass}")
        SplitBar(report.judged, 14.dp)
        Figures(JUDGED.map { standing -> Figure("${report.judged.count { it.standing == standing }}", standing.label, standing) })
        Text(headline(name, report).tied(), color = c.text, style = MaterialTheme.typography.bodyMedium)
        report.strengths.takeIf { it.isNotEmpty() }?.let { Insight(Standing.ACQUIRED, "Points forts", it.joinToString("\n")) }
        report.needs?.let { Insight(if (report.resisting.isEmpty()) Standing.GROWING else Standing.WEAK, "À renforcer", it) }
    }
}

@Composable
private fun Insight(sign: Standing, title: String, text: String) {
    val c = LocalKlemo.current
    Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StandingMark(sign)
        Column(Modifier.weight(1f)) {
            Text(title, color = c.text, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
            Text(text.tied(), color = c.text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** Ce qui avance : le nombre de compétences acquises au fil des semaines, ce qui a changé depuis un mois, et ce qui est resté. L'enfant n'y est comparé qu'à lui-même. */
@Composable
internal fun ProgressCard(report: ChildReport, onOpen: (Skill) -> Unit) {
    if (report.judged.all { it.state == null }) return
    val c = LocalKlemo.current
    ParentCard("Ses progrès") {
        // Les semaines d'avant la première compétence acquise ne disent rien : une seule suffit à montrer d'où l'on part.
        val weeks = report.acquiredByWeek.let { all -> all.drop((all.indexOfFirst { it > 0 } - 1).coerceAtLeast(0)) }
        if (weeks.last() > 0) {
            SectionTitle("Compétences acquises, semaine après semaine")
            Bars(
                weeks.mapIndexed { index, count ->
                    Bar(count, null, "${weeksAgo(weeks.lastIndex - index)} : $count")
                },
                most = weeks.max().coerceAtLeast(LEAST_SKILLS),
                color = c.green,
            )
            Row(Modifier.fillMaxWidth().clearAndSetSemantics {}, horizontalArrangement = Arrangement.SpaceBetween) { for (ago in listOf(weeks.lastIndex, 0)) Caption(weeksAgo(ago)) }
        }
        SectionTitle("Ce qui a changé depuis un mois")
        if (report.changes.isEmpty()) Caption("Pas encore de changement net. Klémo attend plusieurs réussites, des jours différents, avant de le dire : apprendre prend du temps.", color = c.text)
        Column {
            for (change in report.changes.take(MOST_NEWS)) {
                val (lead, note) = change.told(report)
                SkillRow(report.skills.first { it.skill == change.skill }, onOpen, lead = lead, note = note)
            }
        }
        report.changes.drop(MOST_NEWS).takeIf { it.isNotEmpty() }?.let { others -> Caption("Et aussi : ${others.joinToString(" · ") { it.skill.label }}.") }
        report.memory?.let { Caption(it, color = c.text) }
    }
}

private fun weeksAgo(ago: Int): String = when (ago) {
    0 -> "Aujourd'hui"
    1 -> "Il y a une semaine"
    else -> "Il y a $ago semaines"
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

/** La journée d'un coup d'œil : combien de temps, combien de fois, à quelles heures, et si Léo a été réveillé avant l'heure. */
@Composable
internal fun TodayCard(report: ChildReport) {
    if (!report.hasJournal) return
    val c = LocalKlemo.current
    ParentCard("Aujourd'hui") {
        if (report.moments.isEmpty()) return@ParentCard Caption("Pas encore de jeu aujourd'hui.", color = c.text)
        val times = report.moments.size
        Figures(
            listOfNotNull(
                Figure(duration(report.days.last().minutes), "dans les jeux"),
                Figure("$times", if (times == 1) "moment de jeu" else "moments de jeu"),
                Figure("${report.liftedToday}", if (report.liftedToday == 1) "pause levée" else "pauses levées").takeIf { report.liftedToday > 0 },
            ),
        )
        for (line in report.timesOfDay) Caption(line, color = c.text)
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
            ),
        )
        if (report.daysPlayed > 0) DayBars(report.days)
        if (report.liftedThisWeek > 0) Caption("Vous avez levé la pause ${report.liftedThisWeek} fois en sept jours, sur cet appareil.", color = LocalKlemo.current.text)
        report.challenge?.let { Caption(it, color = LocalKlemo.current.text) }
    }
}

private fun duration(minutes: Int): String = if (minutes < 60) "$minutes min" else "${minutes / 60} h ${"%02d".format(minutes % 60)}"

@Composable
private fun DayBars(days: List<DayOfPlay>) {
    Bars(
        days.map { day ->
            val name = day.date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.FRANCE)
            Bar(day.minutes, name.take(3), "$name : ${day.minutes} min")
        },
        // Une échelle qui ne change pas pour un petit jour : cinq minutes ne remplissent pas la colonne.
        most = days.maxOf { it.minutes }.coerceAtLeast(LEAST_SCALE),
        color = LocalKlemo.current.muted,
    )
    Caption("Minutes de jeu par jour, leçons comprises.")
}

/** [spoken] : ce que lit un lecteur d'écran ; [label] : ce qui est écrit dessous, s'il le faut. */
private class Bar(val value: Int, val label: String?, val spoken: String)

/** Des barres côte à côte, chacune avec son nombre ; [most] remplit la hauteur. */
@Composable
private fun Bars(bars: List<Bar>, most: Int, color: Color) {
    val c = LocalKlemo.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
        for (bar in bars) {
            Column(
                Modifier.weight(1f).clearAndSetSemantics { contentDescription = bar.spoken },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (bar.value > 0) {
                    Text("${bar.value}", color = c.text, style = MaterialTheme.typography.labelMedium)
                    Box(Modifier.widthIn(max = 24.dp).fillMaxWidth().height(BAR_HEIGHT * bar.value / most).clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)).background(color))
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(c.outline))
                if (bar.label != null) Text(bar.label, color = c.muted, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

/** Une ligne par domaine du programme ; le toucher déplie ses compétences, et chacune ouvre sa fiche. */
@Composable
internal fun SkillsCard(state: ParentAreaState, report: ChildReport, onOpen: (Skill) -> Unit) {
    ParentCard("Ses compétences") {
        Caption("Pour chaque domaine : le nombre de compétences acquises et, dès que c'est possible, comment réussit ce qui est déjà travaillé. Touchez un domaine, puis une compétence, pour savoir comment l'aider.")
        for (domain in Domain.entries) {
            val skills = report.skills.filter { it.skill.domain == domain }
            if (skills.isEmpty()) continue
            val judged = skills.filterNot { it.skill.isGesture }
            val position = report.domains.firstOrNull { it.domain == domain }?.position
            Fold(
                domain.label,
                note = "${judged.count { it.standing == Standing.ACQUIRED }} sur ${judged.size}",
                under = {
                    SplitBar(judged, 8.dp)
                    if (position != null) Caption(position.label, color = LocalKlemo.current.text)
                },
            ) {
                Caption("D'ici la fin ${report.level.ofYear} : ${domain.goalIn(report.level)}", color = LocalKlemo.current.text)
                Column { for (skill in skills) SkillRow(skill, onOpen, lead = skill.standing.label, note = skill.skill.guide.aim) }
            }
        }
        SoundsFold(state)
        Caption("Une compétence est acquise quand elle est réussie du premier coup trois jours différents, jusqu'aux jeux les plus difficiles de la classe. Ces mots décrivent les jeux de Klémo : ils ne remplacent pas l'avis de l'école.")
    }
}

/** Les étapes franchies, d'un coup d'œil ; elles se lisent en toutes lettres dans la fiche de la compétence. */
@Composable
private fun StepsBar(done: Set<Step>) {
    val c = LocalKlemo.current
    Row(Modifier.padding(top = 5.dp).clearAndSetSemantics { contentDescription = "Étapes franchies : ${done.size} sur ${Step.entries.size}" }, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        for (index in Step.entries.indices) Box(Modifier.size(width = 22.dp, height = 6.dp).clip(CircleShape).background(if (index < done.size) c.blue else c.surfaceHi))
    }
}

/**
 * Une compétence, son état et la porte de sa fiche. [lead] : l'état ou la date, en gras devant l'explication ; [next] : ce qui reste à travailler, dessous ;
 * [steps] : montrer aussi les étapes franchies.
 */
@Composable
internal fun SkillRow(report: SkillReport, onOpen: (Skill) -> Unit, note: String, lead: String? = null, next: String? = null, steps: Boolean = false) {
    val c = LocalKlemo.current
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button) { onOpen(report.skill) }.heightIn(min = 52.dp).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        StandingMark(report.standing)
        Column(Modifier.weight(1f)) {
            Text(report.skill.label, color = c.text, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(
                buildAnnotatedString {
                    if (lead != null) withStyle(SpanStyle(color = c.text, fontWeight = FontWeight.SemiBold)) { append("$lead. ") }
                    append(note.tied())
                },
                color = c.muted,
                style = MaterialTheme.typography.bodySmall,
            )
            if (next != null) Caption(next, color = c.text)
            if (steps) StepsBar(report.steps)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = c.muted)
    }
}

/** Où en est chaque lettre et chaque son, déplié au CP, où tout en dépend. En petite section, on n'apprend que le nom des lettres : rien n'y parle de sons. */
@Composable
private fun SoundsFold(state: ParentAreaState) {
    val c = LocalKlemo.current
    val sounds = state.sounds
    if (sounds.known.isEmpty() && sounds.learning.isEmpty()) return
    val lettersOnly = state.settings.levelOf(state.activeProfile) == SchoolLevel.PETITE
    Fold(if (lettersOnly) "Lettres" else "Lettres et sons", note = "${sounds.known.size} sur ${sounds.known.size + sounds.learning.size}", opened = state.settings.levelOf(state.activeProfile) == SchoolLevel.CP) {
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

/** Ce qui se travaille, avec ce qu'il reste à réussir, puis ce qui viendra : les parents voient pourquoi un jeu revient. */
@Composable
internal fun WorkCard(state: ParentAreaState, report: ChildReport, onOpen: (Skill) -> Unit, onFollow: (Advice) -> Unit, onWholeClass: () -> Unit) {
    val plan = report.plan
    if (plan.isEmpty || report.skills.all { it.state == null }) return
    fun of(skill: Skill) = report.skills.first { it.skill == skill }
    ParentCard("Ce qui se travaille en ce moment") {
        if (state.settings.programmeOf(state.activeProfile).isNotEmpty()) {
            Caption("Vous avez choisi des leçons : « Jouer » ne prend que parmi elles.")
            KlemoButton("Reprendre toute la classe", onWholeClass, Modifier.fillMaxWidth(), accent = LocalKlemo.current.blue, variant = ButtonVariant.OUTLINED)
        }
        if (plan.again.isNotEmpty()) {
            SectionTitle("À renforcer")
            Column { for (skill in plan.again) SkillRow(of(skill), onOpen, note = skill.guide.aim, next = of(skill).nextStep) }
        }
        (state.advice as? Advice.Focus)?.let { FocusAdvice(it, state.hasChosenLessons, onFollow) }
        if (plan.learning.isNotEmpty()) {
            SectionTitle("En bonne voie")
            Column { for (skill in plan.learning) SkillRow(of(skill), onOpen, note = of(skill).nextStep ?: skill.guide.aim, steps = true) }
            Caption("Traits bleus : les étapes franchies, sur les cinq d'une compétence. Touchez une ligne pour les lire.")
        }
        if (plan.fresh.isNotEmpty()) {
            SectionTitle(if (plan.hasRoom) "À découvrir ensuite" else "À découvrir quand le reste tiendra mieux")
            Column { for (skill in plan.fresh) SkillRow(of(skill), onOpen, note = skill.guide.aim) }
        }
        if (plan.check.isNotEmpty()) Caption("Klémo vérifiera aussi que ceci est bien retenu : ${plan.check.joinToString(" · ") { it.label }}.")
    }
}

/** De petites idées sans écran, choisies d'après ce qui se travaille : une par moment de la journée. */
@Composable
internal fun HomeCard(report: ChildReport) {
    val c = LocalKlemo.current
    val ideas = remember(report) { report.homeIdeas }
    if (ideas.isEmpty()) return
    var turn by rememberSaveable { mutableIntStateOf(0) }
    ParentCard("À faire ensemble, sans écran") {
        for (idea in ideas.shown(turn)) {
            Column(Modifier.semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                SectionTitle(idea.place.label)
                Text(idea.text.tied(), color = c.text, style = MaterialTheme.typography.bodyMedium)
                Caption("Pour : ${idea.skill.label.replaceFirstChar { it.lowercase() }}")
            }
        }
        if (ideas.size > ideas.shown(turn).size) KlemoButton("Une autre idée", { turn++ }, Modifier.fillMaxWidth(), accent = c.blue)
        Caption("Une seule suffit, quelques minutes, au fil de la journée : inutile de refaire l'école à la maison.")
    }
}

/** Ce que les jeux ne montrent pas, d'après la fiche du ministère, et de quoi en parler avec l'école. [onShare] nul : rien à envoyer avant le premier jeu. */
@Composable
internal fun BeyondCard(level: SchoolLevel, onReadGuide: () -> Unit, onShare: (() -> Unit)?) {
    val c = LocalKlemo.current
    ParentCard("Ce que Klémo ne voit pas") {
        Caption("Klémo n'entend pas votre enfant parler, et ne le voit ni bouger, ni écrire sur une feuille. D'ici la fin ${level.ofYear}, à vous d'observer aussi :", color = c.text)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (line in level.unseen) {
                Row(Modifier.semantics(mergeDescendants = true) {}, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("•", color = c.muted, style = MaterialTheme.typography.bodyMedium)
                    Text(line.tied(), color = c.text, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        Caption("D'après « Ce que votre enfant va apprendre », les fiches du ministère de l'Éducation nationale pour les parents (novembre 2026). Ce sont des repères, pas une liste à cocher : chaque enfant avance à son rythme.")
        KlemoButton("Lire la fiche du ministère", onReadGuide, Modifier.fillMaxWidth(), accent = c.blue, variant = ButtonVariant.OUTLINED)
        if (onShare == null) return@ParentCard
        KlemoButton("Envoyer le bilan", onShare, Modifier.fillMaxWidth(), accent = c.blue, variant = ButtonVariant.OUTLINED)
        Caption("Un texte simple, pour l'autre parent ou pour préparer un rendez-vous à l'école. Rien ne part sans vous.")
    }
}

private const val MOST_NEWS = 3
private const val LEAST_SCALE = 15
private const val LEAST_SKILLS = 4
private const val LARGE_FONT = 1.25f
private val BAR_HEIGHT = 64.dp
