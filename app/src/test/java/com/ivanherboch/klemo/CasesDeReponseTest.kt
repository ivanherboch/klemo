package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.FeedbackKind
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.feature.exercise.ChoiceStatus
import com.ivanherboch.klemo.ui.Rim
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Ce que le cadre d'une case de réponse dit à l'enfant, à chaque moment du jeu. */
class CasesDeReponseTest {
    private val game = Exercise.LetterListenChoose("jeu", "a", listOf("a", "i", "o"))
    private val start = ExerciseSessionState(SessionMode.LETTERS, listOf(game))

    private fun rim(session: ExerciseSessionState, id: String, open: Boolean = true, named: Boolean = false) = ChoiceStatus(session, id, "a", open).rim(named)

    @Test
    fun `la case attend, se nomme, puis se releve quand c'est a l'enfant`() {
        assertEquals(Rim.WAITING, rim(start, "i", open = false))
        assertEquals(Rim.NAMED, rim(start, "i", open = false, named = true))
        assertEquals(Rim.READY, rim(start, "i"))
        assertFalse("enfoncée : ce n'est pas le moment", Rim.WAITING.raised)
        assertTrue("relevée : on peut appuyer", Rim.READY.raised)
        assertEquals("ce que Léo nomme se voit bien", 0f, Rim.WAITING.veil)
    }

    @Test
    fun `une erreur s'efface et la bonne reponse garde seule son cadre vert`() {
        val missed = start.copy(attemptsOnCurrent = 1, triedWrongIds = setOf("i"), lastWrongId = "i")
        assertEquals(listOf(Rim.READY, Rim.ASIDE, Rim.READY), listOf("a", "i", "o").map { rim(missed, it) })
        val found = missed.copy(feedback = FeedbackKind.CORRECT)
        for (open in listOf(true, false)) assertEquals(listOf(Rim.FOUND, Rim.ASIDE, Rim.ASIDE), listOf("a", "i", "o").map { rim(found, it, open) })
        assertEquals("la bonne réponse reste verte pendant que Léo la redit", Rim.FOUND, rim(found, "a", open = false, named = true))
    }
}
