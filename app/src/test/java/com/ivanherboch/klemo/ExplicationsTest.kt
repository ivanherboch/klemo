package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.Change
import com.ivanherboch.klemo.content.ChildReport
import com.ivanherboch.klemo.content.Difficulty
import com.ivanherboch.klemo.content.Domain
import com.ivanherboch.klemo.content.GameTrace
import com.ivanherboch.klemo.content.HomePlace
import com.ivanherboch.klemo.content.Outcome
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.SkillState
import com.ivanherboch.klemo.content.SpacedReview
import com.ivanherboch.klemo.content.Standing
import com.ivanherboch.klemo.content.goalIn
import com.ivanherboch.klemo.content.guide
import com.ivanherboch.klemo.content.homePlace
import com.ivanherboch.klemo.content.reportOf
import com.ivanherboch.klemo.content.unseen
import com.ivanherboch.klemo.feature.parent.bilanText
import com.ivanherboch.klemo.feature.parent.challenge
import com.ivanherboch.klemo.feature.parent.explanation
import com.ivanherboch.klemo.feature.parent.headline
import com.ivanherboch.klemo.feature.parent.homeIdea
import com.ivanherboch.klemo.feature.parent.homeIdeas
import com.ivanherboch.klemo.feature.parent.needs
import com.ivanherboch.klemo.feature.parent.nextStep
import com.ivanherboch.klemo.feature.parent.shown
import com.ivanherboch.klemo.feature.parent.strengths
import com.ivanherboch.klemo.feature.parent.told
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Ce que l'Espace parents explique en phrases : chaque compétence, puis où en est l'enfant et ce qui reste à travailler. */
class ExplicationsTest {
    private val day = SpacedReview.DAY_MS

    /** Un mercredi 18 février, à 17 h 13 à Paris. */
    private val now = 1_771_431_180_000L
    private val young = SchoolLevel.MOYENNE
    private val a = Outcome.ALONE
    private val h = Outcome.HELPED
    private val s = Outcome.SHOWN

    // ---- Chaque compétence ----

    private fun assertReadable(where: String, text: String, longest: Int) {
        assertTrue("$where : « $text » (${text.length})", text.length in 6..longest)
        assertTrue("$where finit mal : « $text »", text.last() in ".?!…»")
        assertEquals("$where a des blancs de trop : « $text »", text.trim().replace(Regex(" {2,}"), " "), text)
        assertFalse("$where garde un mot du code : « $text »", '_' in text || '$' in text)
    }

    @Test
    fun everySkillIsExplainedInThreeShortSentences() {
        for (skill in Skill.entries) {
            val guide = skill.guide
            assertReadable("$skill, ce qu'on apprend", guide.aim, 115)
            assertReadable("$skill, à quoi cela sert", guide.why, 115)
            assertReadable("$skill, à la maison", guide.home, 130)
            assertTrue("$skill commence par ce que fait l'enfant : « ${guide.aim} »", Regex("^(Ne pas |Se |S')?[A-ZÀ-Üa-zà-ü]+(er|ir|re|oir)\\b.*").matches(guide.aim))
        }
        for (part in listOf<(Skill) -> String>({ it.guide.aim }, { it.guide.why }, { it.guide.home })) {
            assertEquals("deux compétences disent la même chose", emptyMap<String, List<Skill>>(), Skill.entries.groupBy(part).filterValues { it.size > 1 })
        }
    }

    /** Le repère d'une classe n'existe que pour ce qu'on y apprend, et chaque domaine a le sien. */
    @Test
    fun everyClassKnowsWhereItIsGoing() {
        for (level in SchoolLevel.entries) {
            val goals = Domain.entries.map { it.goalIn(level) }
            for (goal in goals) assertReadable("$level", goal, 150)
            assertEquals("$level", goals.size, goals.toSet().size)
            for (skill in Skill.entries) skill.goalIn(level)?.let { assertReadable("$skill en $level", it, 100) }
            assertEquals("$level", 4, level.unseen.toSet().size)
            for (line in level.unseen) assertReadable("$level, à observer", line, 80)
        }
        assertEquals(listOf("jusqu'à 6.", "jusqu'à 12.", "jusqu'à 30.", "jusqu'à 100."), SchoolLevel.entries.map { Skill.COUNTING.goalIn(it) })
        assertEquals("une image, pas un nombre à atteindre", listOf(null, null, null, null), SchoolLevel.entries.map { Skill.COLORS.goalIn(it) })
    }

    // ---- Où en est l'enfant ----

    private fun state(skill: Skill, difficulty: Difficulty = Difficulty.NORMAL, days: Int = 0, acquiredAgo: Long? = null, stumbles: Int = 0, vararg recent: Outcome) =
        SkillState(skill, difficulty, 0, stumbles, now - day, recent.toList(), successDays = days, acquiredAt = acquiredAgo?.let { now - it * day } ?: 0L)

    private fun report(vararg states: SkillState, games: List<GameTrace> = emptyList(), chosen: Set<Skill> = emptySet()): ChildReport =
        reportOf(young, states.associateBy { it.skill }, games, chosen, now, ZoneId.of("Europe/Paris"))

    private fun ChildReport.of(skill: Skill) = skills.first { it.skill == skill }

    private fun next(state: SkillState, games: List<GameTrace> = emptyList()) = report(state, games = games).of(state.skill).nextStep

    private fun missed(right: String, touched: String?, ago: Long, outcome: Outcome = h) = GameTrace(young, Skill.DIGIT, now - ago * day, 30, outcome, right, touched)

    @Test
    fun whatRemainsToDoIsSaidInWords() {
        assertEquals("Tout juste commencé : c'est trop tôt pour en dire plus.", next(state(Skill.DIGIT, recent = arrayOf(h))))
        assertEquals("A encore besoin d'aide la plupart du temps.", next(state(Skill.DIGIT, recent = arrayOf(h, h, a))))
        assertEquals("Y arrive avec des jeux simplifiés. Prochain pas : ceux de sa classe.", next(state(Skill.DIGIT, Difficulty.EASY, recent = arrayOf(h, a, a))))
        assertEquals("Y arrive souvent sans aide. Prochain pas : des jeux un peu plus difficiles.", next(state(Skill.DIGIT, recent = arrayOf(a, a, h))))
        assertEquals("Arrive aux jeux les plus difficiles. Reste à y réussir encore 2 autres jours.", next(state(Skill.DIGIT, Difficulty.HARD, days = 1, recent = arrayOf(a, a, a))))
        assertEquals("Arrive aux jeux les plus difficiles. Reste à y réussir encore un autre jour.", next(state(Skill.DIGIT, Difficulty.HARD, days = 2, recent = arrayOf(a, a, a))))
        assertEquals("Arrive aux jeux les plus difficiles. Reste à en réussir plusieurs de suite.", next(state(Skill.DIGIT, Difficulty.HARD, days = 3, recent = arrayOf(a, a, h, a))))
        assertEquals("A encore besoin d'aide, même avec des jeux simplifiés.", next(state(Skill.DIGIT, Difficulty.EASY)))
        assertEquals("A eu besoin d'aide dans 3 de ses 4 derniers jeux, maintenant simplifiés.", next(state(Skill.DIGIT, Difficulty.EASY, recent = arrayOf(s, h, a, s))))
        assertNull("rien ne reste à faire", next(state(Skill.DIGIT, Difficulty.HARD, days = 4, acquiredAgo = 5, recent = arrayOf(a, a, a))))
        assertNull("un geste ne se juge pas", next(state(Skill.TRACE_LETTER)))
    }

    /** Ce qui est précis passe devant : « confond 6 et 9 » aide plus que « a besoin d'aide ». */
    @Test
    fun whatIsMixedUpComesFirst() {
        val digits = state(Skill.DIGIT, recent = arrayOf(a, h, a))
        assertEquals("Confond encore 6 et 9. Y arrive souvent sans aide. Prochain pas : des jeux un peu plus difficiles.", next(digits, listOf(missed("6", "9", 4), missed("9", "6", 3), missed("6", "9", 1))))
        val shaky = listOf("4", "7").flatMap { listOf(missed(it, null, 3), missed(it, null, 2, s)) }
        assertEquals("Hésite encore sur 4 et 7. Y arrive souvent sans aide. Prochain pas : des jeux un peu plus difficiles.", next(digits, shaky))
        val shape = state(Skill.SHAPE, recent = arrayOf(a, h, a))
        val games = listOf(3L, 2L, 1L).map { GameTrace(young, Skill.SHAPE, now - it * day, 30, h, "carré", "rectangle") }
        assertTrue("un mot se cite entre guillemets", next(shape, games)!!.startsWith("Confond encore « carré » et « rectangle »."))
    }

    @Test
    fun theSheetSaysWhatKlemoWillDo() {
        fun say(state: SkillState) = report(state).let { explanation(it.of(state.skill), it) }
        assertTrue("ni alarme ni silence", "C'est courant" in say(state(Skill.DIGIT, Difficulty.EASY, recent = arrayOf(s, s))))
        assertEquals("Réussi sans aide depuis le 1er février. Klémo vérifie de temps en temps que cela tient.", say(state(Skill.DIGIT, Difficulty.HARD, acquiredAgo = 17, recent = arrayOf(a, a, a))))
        assertTrue("Un faux pas" in say(state(Skill.DIGIT, Difficulty.HARD, acquiredAgo = 17, stumbles = 1, recent = arrayOf(a, a, h))))
        assertTrue("Quelques faux pas de suite" in say(state(Skill.DIGIT, Difficulty.HARD, acquiredAgo = 17, stumbles = 2, recent = arrayOf(a, h, h))))
        val empty = report()
        for (skill in listOf(Skill.DIGIT, Skill.TRACE_LETTER)) assertTrue(explanation(empty.of(skill), empty).startsWith("Pas encore travaillé"))
    }

    private fun acquired(skill: Skill, ago: Long) = state(skill, Difficulty.HARD, days = 4, acquiredAgo = ago, recent = arrayOf(a, a, a))

    private fun weak(skill: Skill) = state(skill, Difficulty.EASY, recent = arrayOf(s, s))

    /** Le prénom vient toujours en tête de phrase : ni « de Anna », ni un accord au hasard. */
    @Test
    fun theHeadlineCountsAndNeverGuesses() {
        fun say(vararg states: SkillState) = headline("Anna", report(*states))
        assertEquals("Ce tableau de bord se remplira tout seul, dès les premiers jeux.", say())
        assertTrue(say(state(Skill.DIGIT, recent = arrayOf(a))).startsWith("Anna découvre les jeux de sa classe : rien n'est encore acquis"))
        assertEquals("Anna a acquis une compétence.", say(acquired(Skill.SHAPE, 50)))
        assertEquals("Anna a acquis une compétence depuis moins d'un mois.", say(acquired(Skill.SHAPE, 5), weak(Skill.COMPARE)))
        assertEquals("Anna a acquis 2 compétences, dont une depuis moins d'un mois.", say(acquired(Skill.SHAPE, 5), acquired(Skill.COLORS, 50)))
    }

    /** Ce qui réussit et ce qui résiste se nomment ; deux noms suffisent, le reste se compte. */
    @Test
    fun strengthsAndNeedsHaveNames() {
        assertEquals("avant le premier jeu", emptyList<String>() to null, report().run { strengths to needs })
        assertEquals("un seul jeu ne dit rien", emptyList<String>() to "Rien ne résiste en ce moment.", report(state(Skill.DIGIT, recent = arrayOf(a))).run { strengths to needs })
        val one = report(acquired(Skill.SHAPE, 5), weak(Skill.COMPARE))
        assertEquals("une compétence ne fait pas un domaine", listOf(Skill.SHAPE.label) to Skill.COMPARE.label, one.run { strengths to needs })
        val shapes = report(acquired(Skill.SHAPE, 5), acquired(Skill.LENGTH, 9), weak(Skill.COMPARE), weak(Skill.DIGIT), weak(Skill.LETTER))
        assertEquals(listOf("${Domain.SHAPES.label} : 2 compétences réussies sur 2 travaillées"), shapes.strengths)
        assertTrue(shapes.needs, shapes.needs!!.endsWith(", et une autre. Klémo simplifie ces jeux et revient sur les bases."))
    }

    @Test
    fun progressIsToldWithItsProof() {
        val report = report(state(Skill.DIGIT))
        fun say(change: Change) = change.told(report)
        assertEquals("Acquis hier" to "", say(Change.Acquired(Skill.SHAPE, now - day)))
        assertEquals("Ne confond plus 6 et 9", say(Change.Untangled(Skill.DIGIT, "6", "9", now)).first)
        assertEquals("Sait maintenant sans aide : 4, 7 et « carré »", say(Change.Recognised(Skill.DIGIT, listOf("4", "7", "carré"), now)).first)
        assertEquals("Avant, 1 jeu sur 4 réussi du premier coup ; maintenant, 3 jeux sur 4 réussis.", say(Change.Unaided(Skill.DIGIT, 1, 3, now)).second)
    }

    /** Ce que valent les réussites du premier coup : Klémo règle la difficulté, le nombre seul tromperait. */
    @Test
    fun theDifficultyIsExplained() {
        fun say(alone: Int, of: Int) = report(games = List(of) { GameTrace(young, Skill.DIGIT, now - it * 1_000L, 30, if (it < alone) a else h) }).challenge
        assertNull(say(0, 0))
        assertEquals("1 jeu sur 9 réussi du premier coup : c'est trop peu pour en dire plus.", say(1, 9))
        assertTrue(say(12, 20)!!.startsWith("12 jeux sur 20 réussis du premier coup : c'est un peu difficile."))
        assertTrue("la difficulté est bonne" in say(16, 20)!!)
        assertTrue("c'est devenu facile" in say(19, 20)!!)
    }

    // ---- À la maison, et le bilan à envoyer ----

    @Test
    fun homeIdeasFollowWhatIsBeingLearned() {
        val report = report(weak(Skill.COMPARE), weak(Skill.PATTERN), state(Skill.LETTER, recent = arrayOf(a, a)), state(Skill.DIGIT, recent = arrayOf(a, a)))
        val ideas = report.homeIdeas.map { it.skill }.take(3)
        assertTrue("$ideas", ideas.containsAll(listOf(Skill.COMPARE, Skill.PATTERN)))
        assertEquals("un domaine à la fois, tant qu'il y en a d'autres : $ideas", 3, ideas.map { it.domain }.toSet().size)
        val chosen = setOf(Skill.COMPARE, Skill.DIGIT)
        assertEquals("rien que les leçons choisies", chosen, report(weak(Skill.COMPARE), weak(Skill.DIGIT), weak(Skill.PATTERN), chosen = chosen).homeIdeas.map { it.skill }.toSet())
    }

    /** Une idée par moment de la journée ; en demander d'autres les fait toutes passer, sans jamais en montrer deux pour le même moment. */
    @Test
    fun anotherIdeaIsAlwaysNew() {
        val all = report(weak(Skill.COMPARE), weak(Skill.PATTERN), weak(Skill.LETTER), weak(Skill.DIGIT), weak(Skill.RHYME)).homeIdeas
        val turns = List(all.size) { all.shown(it) }
        for (shown in turns) assertEquals(shown.map { it.place }.distinct().sorted(), shown.map { it.place })
        assertEquals("toutes passent", all.map { it.skill }.toSet(), turns.flatten().map { it.skill }.toSet())
        for (place in HomePlace.entries) assertTrue("$place", Skill.entries.count { it.homePlace == place } > 10)
    }

    /** Ce que l'enfant confond vraiment devient l'idée du jour, dans la page comme dans le bilan envoyé. */
    @Test
    fun aRealConfusionBecomesTheIdea() {
        fun games(skill: Skill, right: String, touched: String) = List(3) { GameTrace(young, skill, now - it * day, 30, h, right, touched) }
        fun idea(skill: Skill, right: String, touched: String) = report(weak(skill), games = games(skill, right, touched)).skills.first { it.skill == skill }.homeIdea.text
        assertEquals("Écrivez 6 et 9 en grand, sur deux papiers. Nommez-en un, votre enfant le montre, puis échangez les rôles.", idea(Skill.DIGIT, "6", "9"))
        assertEquals("Posez 4 cubes d'un côté et 5 de l'autre : lequel en a 5 ? Comptez-les ensemble pour vérifier.", idea(Skill.QUANTITY, "4", "5"))
        assertTrue(idea(Skill.SHAPE, "le carré", "le rectangle"), "le rectangle" in idea(Skill.SHAPE, "le carré", "le rectangle"))
        assertTrue("Écrivez 6 et 9 en grand" in bilanText("Lina", report(weak(Skill.DIGIT), games = games(Skill.DIGIT, "6", "9"))))
    }

    @Test
    fun theReportCanBeReadWithoutTheApp() {
        val report = report(acquired(Skill.SHAPE, 17), weak(Skill.COMPARE), state(Skill.DIGIT, recent = arrayOf(a, a, h)), state(Skill.TRACE_LETTER))
        val text = bilanText("Lina", report)
        val lines = text.lines()
        assertEquals("Où en est Lina avec Klémo, le 18 février 2026", lines.first())
        assertEquals("Programme de moyenne section", lines[1])
        assertTrue(text, "• ${Skill.SHAPE.label}, depuis le 1er février" in lines)
        assertTrue(text, "• ${Skill.COMPARE.label}. A eu besoin d'aide dans ses 2 derniers jeux, maintenant simplifiés." in lines)
        assertTrue(text, lines.indexOf("Points forts") in 0 until lines.indexOf("À renforcer"))
        assertTrue(text, lines.indexOf("À renforcer") in 0 until lines.indexOf("En bonne voie"))
        assertTrue(text, lines.any { it == "• ${report.homeIdeas.first().text}" })
        assertFalse("un geste ne se juge pas", Skill.TRACE_LETTER.label in text)
        assertEquals("Ces mots décrivent les jeux de Klémo. Ils ne remplacent pas l'avis de l'école.", lines.last())
        val first = bilanText("Lina", report())
        assertFalse("rien à dire : pas de titre vide", "Acquis\n" in first || "À renforcer" in first)
        assertNotNull(report.skills.firstOrNull { it.standing == Standing.FRESH })
    }
}
