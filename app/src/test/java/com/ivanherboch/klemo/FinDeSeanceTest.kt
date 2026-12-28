package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.Lessons
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.feature.exercise.Fanfare
import com.ivanherboch.klemo.feature.exercise.celebrationPhrase
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** La fin d'une séance salue le travail, sans donner envie de recommencer juste pour elle. */
class FinDeSeanceTest {
    private val paris = ZoneId.of("Europe/Paris")
    private var now = ZonedDateTime.of(2026, 11, 3, 17, 0, 0, 0, paris)
    private val fanfare = Fanfare({ now.toInstant().toEpochMilli() }, paris)

    private fun sounds(level: SchoolLevel, minutes: Double, child: Long = 1L): Boolean = fanfare.sounds(child, level, (minutes * 60_000).toLong())

    @Test
    fun shortSessionsInARowEndInSilence() {
        for (level in listOf(SchoolLevel.MOYENNE, SchoolLevel.GRANDE, SchoolLevel.CP)) {
            now = now.plusDays(1)
            assertTrue("la première", sounds(level, 1.2))
            now = now.plusMinutes(2)
            assertFalse("une minute de plus ne vaut pas la fanfare", sounds(level, 1.2))
            now = now.plusMinutes(4)
            assertTrue("une vraie séance, si", sounds(level, 3.5))
            now = now.plusMinutes(9)
            assertFalse(sounds(level, 1.0))
            now = now.plusMinutes(1)
            assertTrue("dix minutes après la dernière entendue", sounds(level, 1.0))
        }
    }

    @Test
    fun theYoungestHearItOnceADay() {
        assertTrue(sounds(SchoolLevel.PETITE, 1.0))
        now = now.plusHours(2)
        assertFalse("même après une longue séance", sounds(SchoolLevel.PETITE, 6.0))
        assertTrue("sa sœur ne l'a pas encore entendue", sounds(SchoolLevel.PETITE, 1.0, child = 2L))
        now = now.plusHours(14)
        assertTrue("le lendemain", sounds(SchoolLevel.PETITE, 1.0))
    }

    /** Recommencer ne se propose qu'au CP, et s'il reste de quoi finir ; Léo ne dit alors pas de toucher un bouton qui n'est pas là. */
    @Test
    fun oneMoreGameIsOfferedOnlyWithTimeToFinishIt() {
        val lesson = Lessons.at(SessionMode.SYLLABLES, 1, 1)
        val end = ExerciseSessionState(SessionMode.SYLLABLES, emptyList(), lesson = lesson)
        assertTrue(end.canGoOn(SchoolLevel.CP))
        assertFalse(end.copy(hasTime = false).canGoOn(SchoolLevel.CP))
        assertFalse(end.copy(isLast = true).canGoOn(SchoolLevel.CP))
        for (level in SchoolLevel.entries.filter { it.isNursery }) assertFalse(end.canGoOn(level))
        assertTrue(celebrationPhrase(end, SchoolLevel.CP).endsWith("Pour continuer, touche la flèche verte !"))
        assertEquals("À bientôt !", celebrationPhrase(end.copy(hasTime = false), SchoolLevel.CP).takeLast(11))
    }

    /** L'écran s'arrête, et la suite se passe ailleurs : avec ses doigts, ses jouets ou un grand. Au CP, seulement sur une feuille. Quand Léo s'endort, il ne dit que cela. */
    @Test
    fun theNurseryGoesOnAwayFromTheScreen() {
        fun end(mode: SessionMode) = ExerciseSessionState(mode, emptyList())
        for (level in SchoolLevel.entries.filter { it.isNursery }) {
            assertTrue("Maintenant, compte tes doigts avec un grand !" in celebrationPhrase(end(SessionMode.NUMBERS), level))
            assertTrue("Maintenant, joue avec tes vrais jouets !" in celebrationPhrase(end(SessionMode.TOYS), level))
            assertTrue("Maintenant, raconte ton jeu à un grand !" in celebrationPhrase(end(SessionMode.GUIDED), level))
            assertFalse("Maintenant" in celebrationPhrase(end(SessionMode.GUIDED).copy(isLast = true), level))
        }
        assertFalse("Maintenant" in celebrationPhrase(end(SessionMode.NUMBERS), SchoolLevel.CP))
        assertTrue("Maintenant, essaie sur une feuille" in celebrationPhrase(end(SessionMode.WRITING), SchoolLevel.CP))
    }
}
