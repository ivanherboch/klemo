package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.CursiveStrokes
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.InkSign
import com.ivanherboch.klemo.content.LetterStrokes
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.nameToWrite
import com.ivanherboch.klemo.content.StepGenerator
import com.ivanherboch.klemo.feature.slate.SlateUiState
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** La cursive de l'école : en grande section et au CP, une lettre d'un seul geste, deux lettres attachées. */
class CursiveTest {
    private val traceable = Progression.graphemeById.keys.filter(LetterStrokes::isTraceable)

    @Test
    fun everythingTracedInCapitalsIsAlsoTracedInCursive() {
        for (sign in ('a'..'z').map { "$it" } + traceable) assertTrue("« $sign »", CursiveStrokes.has(sign))
        assertFalse(CursiveStrokes.has("7"))
    }

    @Test
    fun everyLetterStaysOnTheSlateAndOnItsLine() {
        for (sign in traceable) {
            val model = CursiveStrokes.modelFor(sign)
            for (point in model.strokes.flatten()) assertTrue("« $sign » sort de l'ardoise : $point", point.x in 0.08f..0.92f && point.y in 0.08f..0.92f)
            assertTrue("« $sign » : ligne à ${model.ground}", model.ground in 0.3f..0.92f)
            assertTrue("« $sign » : interligne de ${model.interline}", model.interline > 0.1f)
        }
    }

    /** « Une lettre s'écrit sans lever le crayon » : seuls un point, une barre, un accent ou la seconde moitié d'un « x » viennent après ; et un « q » finit trop bas pour s'attacher. */
    @Test
    fun aLetterIsOneGestureAndTwoLettersAreAttached() {
        for (sign in traceable) {
            val text = Progression.displayToken(sign)
            val after = text.count { it in "ijtxéèêç" } + if (text == "qu") 1 else 0
            assertEquals("« $text »", 1 + after, CursiveStrokes.modelFor(sign).strokes.size)
        }
    }

    /** Un rond tourne comme les aiguilles d'une montre à l'envers, et part d'en haut à droite. */
    @Test
    fun roundLettersTurnTheSchoolWay() {
        for (letter in listOf("a", "c", "d", "g", "o", "q")) {
            val stroke = CursiveStrokes.modelFor(letter).strokes.first()
            val left = stroke.indices.minBy { stroke[it].x }
            assertTrue("« $letter » va d'abord à gauche", stroke[left / 2].x < stroke[0].x)
            assertTrue("« $letter » passe par le haut avant le bas", stroke[left].y > stroke[0].y && stroke[left / 2].y < stroke[left].y)
        }
    }

    private fun traces(level: SchoolLevel) = (0 until 40).flatMap { seed ->
        StepGenerator.buildSession(1, SessionMode.GUIDED, 10, emptyMap(), 0L, Random(seed), level = level, firstName = "Lina", programme = setOf(Skill.TRACE_LETTER, Skill.WRITE_LETTER))
    }

    /** Moyenne section : les capitales. Grande section : les deux. CP : la cursive. */
    @Test
    fun theClassDecidesTheWriting() {
        fun writings(level: SchoolLevel) = traces(level).mapNotNull { ex ->
            when {
                ex is Exercise.LetterTrace -> ex.cursive
                ex is Exercise.WriteSign && ex.sign is InkSign.Letter -> ex.cursive
                else -> null
            }
        }.toSet()
        assertEquals(setOf(false), writings(SchoolLevel.MOYENNE))
        assertEquals(setOf(false, true), writings(SchoolLevel.GRANDE))
        assertEquals(setOf(true), writings(SchoolLevel.CP))
    }

    /** « Écrire son prénom en cursive » : la majuscule reste en capitale, dans chaque partie d'un prénom composé. */
    @Test
    fun aNameKeepsItsCapital() {
        val name = nameToWrite("Léa-Lou")
        val writings = name.indices.map { SlateUiState(name = name, written = List(it) { emptyList() }, cursive = true).nextCursive }
        assertEquals(listOf(false, true, true, false, true, true), writings)
        assertFalse(SlateUiState(name = name, written = listOf(emptyList())).nextCursive)
    }
}
