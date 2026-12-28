package com.ivanherboch.klemo.feature.parent

import com.ivanherboch.klemo.content.ChildReport
import com.ivanherboch.klemo.content.Confusion
import com.ivanherboch.klemo.content.Difficulty
import com.ivanherboch.klemo.content.HomePlace
import com.ivanherboch.klemo.content.Outcome
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.SkillReport
import com.ivanherboch.klemo.content.SpacedReview
import com.ivanherboch.klemo.content.Standing
import com.ivanherboch.klemo.content.guide
import com.ivanherboch.klemo.content.homePlace
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

// Le bilan d'un enfant en phrases, comme un enseignant l'écrirait dans un carnet de suivi : ce qui est réussi, ce qui reste à travailler, jamais une note.
// Les phrases se passent de sujet : ni « il » ni « elle » pour un prénom dont Klémo ne sait rien.

/** « 6 et 9 », « triangle et carré » entre guillemets : un mot isolé se perdrait dans la phrase. */
private fun quoted(item: String): String = if (item.length <= 2) item else "« $item »"

private fun List<String>.listed(): String = if (size < 2) joinToString() else dropLast(1).joinToString(", ") + " et " + last()

/** Ce qui se mélange ou fait hésiter, s'il y a quelque chose de précis à en dire. */
private val SkillReport.trouble: String?
    get() = confusions.firstOrNull()?.let { "Confond encore ${quoted(it.one)} et ${quoted(it.other)}." }
        ?: shaky.take(MOST_SHAKY).takeIf { it.isNotEmpty() }?.let { items -> "Hésite encore sur ${items.map(::quoted).listed()}." }

/** Ce qu'il reste à réussir, d'après ses derniers jeux. Nul pour ce qui est acquis, jamais travaillé, ou qui ne se juge pas. */
internal val SkillReport.nextStep: String?
    get() {
        val state = state ?: return null
        val alone = outcomes.count { it == Outcome.ALONE }
        val step = when (standing) {
            Standing.WEAK -> "A encore besoin d'aide, même avec des jeux simplifiés."
            Standing.GROWING -> when {
                outcomes.size < 2 -> "Tout juste commencé : c'est trop tôt pour en dire plus."
                alone * 2 < outcomes.size -> "A encore besoin d'aide la plupart du temps."
                state.difficulty == Difficulty.EASY -> "Y arrive avec des jeux simplifiés. Prochain pas : ceux de sa classe."
                state.difficulty == Difficulty.NORMAL -> "Y arrive souvent sans aide. Prochain pas : des jeux un peu plus difficiles."
                state.successDays < SpacedReview.MASTER_DAYS -> (SpacedReview.MASTER_DAYS - state.successDays).let { days ->
                    "Arrive aux jeux les plus difficiles. Reste à y réussir encore ${if (days == 1) "un autre jour" else "$days autres jours"}."
                }
                else -> "Arrive aux jeux les plus difficiles. Reste à en réussir plusieurs de suite."
            }
            Standing.ACQUIRED, Standing.FRESH, Standing.PRACTISED -> return null
        }
        return listOfNotNull(trouble, step).joinToString(" ")
    }

/** Où en est l'enfant dans une compétence, et ce que Klémo va faire. */
internal fun explanation(mine: SkillReport, report: ChildReport): String {
    val state = mine.state
    return when (mine.standing) {
        Standing.ACQUIRED -> "Réussi sans aide depuis ${sinceLabel(report.dayOf(state!!.acquiredAt), report.today)}. " +
            if (state.stumbles > 0) "Un faux pas au dernier jeu : Klémo le vérifie dès la prochaine fois." else "Klémo vérifie de temps en temps que cela tient."
        Standing.GROWING -> mine.nextStep!! + if (state!!.difficulty == Difficulty.HARD) "" else " Ce sera acquis après des réussites sans aide trois jours différents, jusqu'aux jeux les plus difficiles de sa classe."
        Standing.WEAK -> "${mine.nextStep} Klémo refait la petite leçon et y revient un autre jour. C'est courant quand une notion est nouvelle. " +
            "Si rien ne change après plusieurs semaines, parlez-en à son enseignant ou enseignante."
        Standing.FRESH -> "Pas encore travaillé dans cette classe. Une petite leçon viendra avant le premier jeu."
        Standing.PRACTISED -> "Un geste ou une comptine se pratique : Klémo ne les juge pas."
    }
}

/** La vue d'ensemble en deux phrases. L'enfant n'y est comparé qu'à lui-même. */
internal fun headline(name: String, report: ChildReport): String {
    if (report.skills.all { it.state == null }) return "Ce tableau de bord se remplira tout seul, dès les premiers jeux."
    val acquired = report.judged.count { it.standing == Standing.ACQUIRED }
    val recent = report.newlyAcquired.size
    val known = when {
        acquired == 0 -> "$name découvre les jeux de sa classe : rien n'est encore acquis, et c'est normal au début."
        acquired == 1 -> "$name a acquis une compétence${if (recent == 1) " depuis moins d'un mois" else ""}."
        recent == 0 -> "$name a acquis $acquired compétences."
        recent == acquired -> "$name a acquis $acquired compétences, toutes depuis moins d'un mois."
        else -> "$name a acquis $acquired compétences, dont ${if (recent == 1) "une" else "$recent"} depuis moins d'un mois."
    }
    val weak = report.judged.count { it.standing == Standing.WEAK }
    return known + when {
        weak >= MANY_WEAK -> " Plusieurs autres résistent en ce moment : Klémo simplifie ces jeux et revient sur les bases."
        weak > 1 -> " $weak autres résistent encore : Klémo les reprend en premier."
        weak == 1 -> " Une autre résiste encore : Klémo y revient en premier."
        else -> " Rien ne résiste en ce moment."
    }
}

/** « Matin : de 9 h 10 à 9 h 25. » : quand l'enfant a joué aujourd'hui, une ligne par partie de la journée. */
internal val ChildReport.timesOfDay: List<String>
    get() = moments.groupBy { if (it.from.hour < 12) "Matin" else if (it.from.hour < 18) "Après-midi" else "Soir" }
        .map { (part, all) -> "$part : ${all.joinToString(", ") { "de ${CLOCK.format(it.from)} à ${CLOCK.format(it.to)}" }}." }

/** Une idée pour jouer sans écran, et le moment où elle tombe bien. */
internal class HomeIdea(val skill: Skill, val text: String) {
    val place: HomePlace get() = skill.homePlace
}

/** L'idée de cette compétence ; ou, quand l'enfant prend une chose pour une autre, de quoi les démêler. */
internal val SkillReport.homeIdea: HomeIdea
    get() = HomeIdea(skill, confusions.firstOrNull()?.let { untangle(skill, it) } ?: skill.guide.home)

private fun untangle(skill: Skill, pair: Confusion): String {
    val (one, other) = pair.one to pair.other
    return when {
        skill == Skill.QUANTITY || skill == Skill.SAME_QUANTITY -> "Posez $one cubes d'un côté et $other de l'autre : lequel en a $other ? Comptez-les ensemble pour vérifier."
        one.length <= 2 -> "Écrivez $one et $other en grand, sur deux papiers. Nommez-en un, votre enfant le montre, puis échangez les rôles."
        else -> "${quoted(one)} et ${quoted(other)} se mélangent encore. Montrez l'un, puis l'autre, et cherchez ensemble ce qui change."
    }
}

/** De quoi faire à la maison : d'abord ce qui se travaille en ce moment, sans rester dans un seul domaine. */
internal val ChildReport.homeIdeas: List<HomeIdea>
    get() = plan.run { again + learning + fresh }.let { pool -> (pool.distinctBy { it.domain } + pool).distinct() }.map { skill -> skills.first { it.skill == skill }.homeIdea }

/** Une idée pour chaque moment de la journée ; [turn] : combien de fois on en a demandé d'autres. */
internal fun List<HomeIdea>.shown(turn: Int): List<HomeIdea> = groupBy { it.place }.toSortedMap().values.map { it[turn % it.size] }

/** Le bilan en texte simple, à envoyer à l'autre parent ou à garder pour un rendez-vous à l'école. */
internal fun bilanText(name: String, report: ChildReport): String = buildString {
    fun section(title: String, lines: List<String>) {
        if (lines.isEmpty()) return
        appendLine().appendLine(title)
        for (line in lines) appendLine("• $line")
    }
    val byStanding = report.judged.groupBy { it.standing }
    val planned = report.plan.let { it.again + it.learning }.toSet()
    fun ongoing(standing: Standing) = byStanding[standing].orEmpty().sortedByDescending { it.skill in planned }.map { "${it.skill.label}. ${it.nextStep}" }
    appendLine("Où en est $name avec Klémo, le ${dayOfMonth(report.today)} ${report.today.year}")
    appendLine("Programme ${report.level.ofClass}")
    appendLine().appendLine(headline(name, report))
    section("Acquis", byStanding[Standing.ACQUIRED].orEmpty().map { "${it.skill.label}, depuis le ${dayOfMonth(report.dayOf(it.state!!.acquiredAt))}" })
    section("À renforcer", ongoing(Standing.WEAK))
    section("En bonne voie", ongoing(Standing.GROWING))
    section("Quelques idées à la maison", report.homeIdeas.take(MOST_IDEAS).map { it.text })
    appendLine().append("Ces mots décrivent les jeux de Klémo. Ils ne remplacent pas l'avis de l'école.")
}

/** « aujourd'hui », « hier », « il y a 4 jours », « le 12 mars ». */
internal fun dayLabel(day: LocalDate, today: LocalDate): String = when (val ago = ChronoUnit.DAYS.between(day, today)) {
    in Long.MIN_VALUE..0L -> "aujourd'hui"
    1L -> "hier"
    in 2L..6L -> "il y a $ago jours"
    else -> "le ${dayOfMonth(day)}"
}

/** « aujourd'hui, lundi 28 décembre », « hier, dimanche 27 décembre », « samedi 26 décembre » : pour retrouver un jour, sans compter. */
internal fun dateLabel(day: LocalDate, today: LocalDate): String =
    listOfNotNull(if (day >= today.minusDays(1)) dayLabel(day, today) else null, "${WEEKDAY.format(day)} ${dayOfMonth(day)}").joinToString(", ")

private fun sinceLabel(day: LocalDate, today: LocalDate): String = if (day >= today.minusDays(1)) dayLabel(day, today) else "le ${dayOfMonth(day)}"

/** « 28 décembre », « 1er janvier ». */
internal fun dayOfMonth(day: LocalDate): String = if (day.dayOfMonth == 1) "1er ${MONTH.format(day)}" else "${day.dayOfMonth} ${MONTH.format(day)}"

/** « moyenne section », « CP » : au milieu d'une phrase. */
internal val SchoolLevel.inSentence: String get() = if (this == SchoolLevel.CP) label else label.lowercase()

private val CLOCK = DateTimeFormatter.ofPattern("H 'h' mm")
private val MONTH = DateTimeFormatter.ofPattern("MMMM", Locale.FRANCE)
private val WEEKDAY = DateTimeFormatter.ofPattern("EEEE", Locale.FRANCE)
private const val MANY_WEAK = 5
private const val MOST_SHAKY = 3
private const val MOST_IDEAS = 3
