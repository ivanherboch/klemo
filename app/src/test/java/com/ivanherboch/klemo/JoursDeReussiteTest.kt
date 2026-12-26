package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.Difficulty
import com.ivanherboch.klemo.content.GameTrace
import com.ivanherboch.klemo.content.GraphemeState
import com.ivanherboch.klemo.content.Need
import com.ivanherboch.klemo.content.Outcome
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.SkillBook
import com.ivanherboch.klemo.content.SkillState
import com.ivanherboch.klemo.content.SpacedReview
import com.ivanherboch.klemo.content.SpacedReview.dayOf
import com.ivanherboch.klemo.content.reportOf
import com.ivanherboch.klemo.data.skillsFor
import com.ivanherboch.klemo.data.toProgress
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** « Trois jours différents » : des jours comptés à l'heure de la famille, même quand la date de la tablette a été mal réglée un moment. */
class JoursDeReussiteTest {
    private val martinique = ZoneId.of("America/Martinique")
    private val day = SpacedReview.DAY_MS

    private fun at(hour: Int, minute: Int, date: Int = 10, zone: ZoneId = martinique) =
        LocalDateTime.of(2026, 3, date, hour, minute).atZone(zone).toInstant().toEpochMilli()

    /** À Fort-de-France, il est déjà demain à Greenwich dès 20 h : une seule soirée ne fait pas deux jours. */
    @Test
    fun oneEveningIsOneDay() {
        val evening = listOf(at(19, 50), at(20, 10))
        assertEquals(1, evening.fold(SkillState(Skill.SHAPE)) { state, now -> state.after(Outcome.ALONE, now, martinique) }.successDays)
        assertEquals(1, evening.fold(GraphemeState("m")) { state, now -> SpacedReview.recordSuccess(state, now, dayOf(now, martinique)) }.successDays)
        val next = at(8, 0, date = 11)
        assertEquals("le lendemain matin en fait un autre", 2, (evening + next).fold(SkillState(Skill.SHAPE)) { state, now -> state.after(Outcome.ALONE, now, martinique) }.successDays)
    }

    /** À Nouméa, la matinée et l'après-midi tombent sur deux jours de Greenwich. */
    @Test
    fun whatResistedThisMorningWaitsUntilTomorrow() {
        val noumea = ZoneId.of("Pacific/Noumea")
        val resists = SkillState(Skill.SHAPE, Difficulty.EASY, lastPlayedAt = at(9, 0, zone = noumea))
        fun awaits(now: Long) = SkillBook(mapOf(Skill.SHAPE to resists), now, zone = noumea).awaitsReview(Skill.SHAPE)
        assertFalse(awaits(at(15, 0, zone = noumea)))
        assertTrue(awaits(at(9, 0, date = 11, zone = noumea)))
    }

    /** Quelqu'un avance la date d'un an, l'enfant joue, puis la date est corrigée : les jours suivants comptent de nouveau. */
    @Test
    fun aDateSetTooFarDoesNotFreezeTheChild() {
        val now = at(17, 0)
        val later = now + 365 * day
        val skill = SkillState(Skill.SHAPE).after(Outcome.ALONE, later, martinique)
        val sound = SpacedReview.recordSuccess(GraphemeState("m"), later, dayOf(later, martinique))

        assertTrue("on y revient sans attendre un an", skill.isDue(now) && SpacedReview.isDue(sound, now))
        assertEquals(Need.RECALL, SkillBook(mapOf(Skill.SHAPE to skill), now, zone = martinique).need(Skill.SHAPE))
        fun play(days: Int) = (0 until days).fold(skill to sound) { (a, b), d ->
            a.after(Outcome.ALONE, now + d * day, martinique) to SpacedReview.recordSuccess(b, now + d * day, dayOf(now + d * day, martinique))
        }
        assertEquals("le jour de la correction, on ne sait pas s'il est nouveau", 1, play(1).first.successDays)
        assertEquals(3, play(3).first.successDays)
        assertTrue("le son est acquis", SpacedReview.isMastered(play(3).second))
    }

    @Test
    fun anOrdinaryReminderStillWaits() {
        val now = at(17, 0)
        val acquired = SkillState(Skill.SHAPE, Difficulty.HARD, lastPlayedAt = now, acquiredAt = now, reviewStage = SpacedReview.INTERVAL_DAYS.lastIndex)
        assertFalse(acquired.isDue(now + 59 * day))
        assertTrue(acquired.isDue(now + 60 * day))
        val sound = GraphemeState("m", nextReviewAt = now + 60 * day)
        assertFalse(SpacedReview.isDue(sound, now))
        assertTrue(SpacedReview.isDue(sound, now + 60 * day))
    }

    /** Un jeu noté dans l'avenir ne gonfle pas la semaine des parents pendant un an. */
    @Test
    fun gamesFromTheFutureStayOutOfTheReport() {
        val now = at(17, 0)
        fun game(ago: Long) = GameTrace(SchoolLevel.MOYENNE, Skill.SHAPE, now - ago, 60, Outcome.HELPED, "carré", "rond")
        val report = reportOf(SchoolLevel.MOYENNE, emptyMap(), listOf(game(day), game(-300 * day)), emptySet(), now, martinique)
        assertEquals(1, report.games)
        assertEquals(1, report.minutes)
        assertTrue(report.skills.all { it.confusions.isEmpty() || it.confusions.single().times == 1 })
    }

    /**
     * Trois jours, et pas un de moins : un jeu qu'il a fallu montrer remet le compte à zéro le jour même. Relue sur l'appareil, cette ligne ressemblait à
     * celles d'avant la 0.27.0, et la compétence passait pour acquise en une seule journée.
     */
    @Test
    fun aSingleGoodDayIsNeverEnough() {
        val now = at(17, 0)
        fun reread(state: SkillState) = listOf(state.toProgress(1L, SchoolLevel.MOYENNE)).skillsFor(SchoolLevel.MOYENNE).getValue(Skill.SHAPE)
        var state = SkillState(Skill.SHAPE, Difficulty.HARD).after(Outcome.ALONE, now).after(Outcome.SHOWN, now)
        repeat(6) { state = reread(state.after(Outcome.ALONE, now)) }
        assertEquals(Difficulty.HARD to SkillState.STREAK_UP, state.difficulty to state.streak)
        assertFalse(state.isAcquired)

        val before = SkillState(Skill.SHAPE, Difficulty.HARD, streak = 3, lastPlayedAt = now)
        assertTrue("acquise avant la 0.27.0, elle le reste", reread(before).isAcquired)
    }
}
