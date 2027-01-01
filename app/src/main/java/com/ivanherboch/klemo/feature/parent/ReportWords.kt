package com.ivanherboch.klemo.feature.parent

import com.ivanherboch.klemo.content.Change
import com.ivanherboch.klemo.content.ChildReport
import com.ivanherboch.klemo.content.Confusion
import com.ivanherboch.klemo.content.Difficulty
import com.ivanherboch.klemo.content.HomePlace
import com.ivanherboch.klemo.content.LAST
import com.ivanherboch.klemo.content.Outcome
import com.ivanherboch.klemo.content.Position
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.SkillReport
import com.ivanherboch.klemo.content.SkillState
import com.ivanherboch.klemo.content.SpacedReview
import com.ivanherboch.klemo.content.Standing
import com.ivanherboch.klemo.content.Step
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
            Standing.WEAK -> (outcomes.size - alone).let { helped ->
                if (outcomes.size < 2) "A encore besoin d'aide, même avec des jeux simplifiés."
                else "A eu besoin d'aide dans ${if (helped == outcomes.size) "" else "$helped de "}ses ${outcomes.size} derniers jeux, maintenant simplifiés."
            }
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
            when (state.stumbles) {
                0 -> "Klémo vérifie de temps en temps que cela tient."
                1 -> "Un faux pas au dernier jeu : Klémo le vérifie dès la prochaine fois."
                else -> "Quelques faux pas de suite : Klémo y revient dès la prochaine fois, et le retravaillera si cela continue."
            }
        Standing.GROWING -> mine.nextStep!!
        Standing.WEAK -> "${mine.nextStep} Klémo refait la petite leçon et y revient un autre jour. C'est courant quand une notion est nouvelle. " +
            "Si rien ne change après plusieurs semaines, parlez-en à son enseignant ou enseignante."
        Standing.FRESH -> "Pas encore travaillé dans cette classe. Une petite leçon viendra avant le premier jeu."
        Standing.PRACTISED -> "Un geste ou une comptine se pratique : Klémo ne les juge pas."
    }
}

/** Ce qui est acquis, en une phrase. L'enfant n'y est comparé qu'à lui-même. */
internal fun headline(name: String, report: ChildReport): String {
    if (report.skills.all { it.state == null }) return "Ce tableau de bord se remplira tout seul, dès les premiers jeux."
    val acquired = report.acquired.size
    val recent = report.newlyAcquired
    return when {
        acquired == 0 -> "$name découvre les jeux de sa classe : rien n'est encore acquis, et c'est normal au début."
        acquired == 1 -> "$name a acquis une compétence${if (recent == 1) " depuis moins d'un mois" else ""}."
        recent == 0 -> "$name a acquis $acquired compétences."
        recent == acquired -> "$name a acquis $acquired compétences, toutes depuis moins d'un mois."
        else -> "$name a acquis $acquired compétences, dont ${if (recent == 1) "une" else "$recent"} depuis moins d'un mois."
    }
}

/** Ce qui réussit le mieux : des domaines entiers ; à défaut, ce qui est acquis depuis le plus longtemps. Rien tant qu'il est trop tôt pour le dire. */
internal val ChildReport.strengths: List<String>
    get() = strongDomains.map { "${it.domain.label} : ${it.succeeding} compétences réussies sur ${it.tried} travaillées" }
        .ifEmpty { acquired.sortedBy { it.state!!.acquiredAt }.map { it.skill.label } }.take(MOST_NAMED)

/** Ce qui résiste, et ce que Klémo en fait. Nul avant les premiers jeux jugés. */
internal val ChildReport.needs: String?
    get() {
        if (judged.all { it.state == null }) return null
        val others = resisting.size - MOST_NAMED
        return when {
            resisting.isEmpty() -> "Rien ne résiste en ce moment."
            others <= 0 -> resisting.joinToString(" · ") { it.skill.label }
            else -> resisting.take(MOST_NAMED).joinToString(" · ") { it.skill.label } + ", et ${if (others == 1) "une autre" else "$others autres"}. Klémo simplifie ces jeux et revient sur les bases."
        }
    }

/** Ce qui a changé, puis ce qui le montre. */
internal fun Change.told(report: ChildReport): Pair<String, String> = when (this) {
    is Change.Acquired -> "Acquis ${dayLabel(report.dayOf(at), report.today)}" to ""
    is Change.Untangled -> "Ne confond plus ${quoted(one)} et ${quoted(other)}" to "Les deux sont reconnus sans aide, plusieurs jours différents."
    is Change.Recognised -> "Sait maintenant sans aide : ${items.take(MOST_SHAKY).map(::quoted).listed()}" to "Il fallait encore aider il y a peu."
    is Change.Unaided -> "Y arrive bien mieux sans aide" to "Avant, ${rate(before, LAST)} du premier coup ; maintenant, ${rate(now, LAST)}."
}

private fun rate(alone: Int, games: Int): String = when (alone) {
    0 -> "aucun jeu sur $games réussi"
    1 -> "1 jeu sur $games réussi"
    else -> "$alone jeux sur $games réussis"
}

/** Ce qui tient dans le temps : le signe le plus sûr d'un apprentissage. Nul tant que rien n'a été vérifié une semaine après. */
internal val ChildReport.memory: String?
    get() = when {
        remembered == 0 -> null
        remembered == longAcquired -> if (remembered == 1) "La compétence acquise il y a plus d'une semaine est toujours sue." else "Les $remembered compétences acquises il y a plus d'une semaine sont toujours sues."
        else -> "${if (remembered == 1) "Une" else "$remembered"} des $longAcquired compétences acquises il y a plus d'une semaine ${if (remembered == 1) "est toujours sue" else "sont toujours sues"}. Klémo vérifie les autres peu à peu."
    }

/** Les réussites du premier coup, avec ce qu'elles veulent dire : seules, elles se liraient comme une note. Les repères sont ceux du choix des leçons. Nul sans jeu jugé. */
internal val ChildReport.challenge: String?
    get() {
        if (games == 0) return null
        val meaning = when {
            games < ENOUGH_GAMES -> "c'est trop peu pour en dire plus."
            alone * 10 < games * 7 -> "c'est un peu difficile. Dans ce cas, Klémo simplifie les jeux et retarde les nouveautés."
            alone * 10 < games * 9 -> "la difficulté est bonne, assez facile pour réussir, assez grande pour apprendre."
            else -> "c'est devenu facile. Dans ce cas, Klémo propose des jeux plus difficiles et des nouveautés."
        }
        return "${rate(alone, games).replaceFirstChar { it.uppercase() }} du premier coup : $meaning"
    }

internal val Position.label: String
    get() = when (this) {
        Position.OFTEN -> "Réussit souvent"
        Position.ON_THE_WAY -> "En voie de réussite"
        Position.NOT_YET -> "Ne réussit pas encore"
    }

/** Une étape, et ce qu'il en manque quand c'est la prochaine. */
internal fun Step.told(state: SkillState?, isNext: Boolean): String = when (this) {
    Step.DISCOVERED -> "Découvrir avec Léo"
    Step.CLASS_GAMES -> "Réussir les jeux de sa classe" + if (isNext && state?.difficulty == Difficulty.EASY) " : simplifiés pour l'instant" else ""
    Step.HARDEST_GAMES -> "Réussir les plus difficiles"
    Step.SEVERAL_DAYS -> "Y arriver ${SpacedReview.MASTER_DAYS} jours différents" + if (isNext && state != null && state.successDays > 0) " : ${state.successDays} pour l'instant" else ""
    Step.REMEMBERED -> "S'en souvenir une semaine après"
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
    section("Points forts", report.strengths)
    section("Ses progrès depuis un mois", report.changes.filter { it !is Change.Acquired }.map { "${it.skill.label}. ${it.told(report).toList().joinToString(". ")}" } + listOfNotNull(report.memory))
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
private const val MOST_NAMED = 2
private const val ENOUGH_GAMES = 10
private const val MOST_SHAKY = 3
private const val MOST_IDEAS = 3
