package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.ParentGate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ParentGateTest {
    @Test
    fun allQuestionsAreValidWithUniqueChoices() {
        assertTrue(ParentGate.questions.size >= 10)
        for (q in ParentGate.questions) {
            assertTrue("Question vide", q.prompt.isNotBlank())
            assertEquals("4 choix attendus pour : ${q.prompt}", 4, q.choices.size)
            assertEquals("Choix dupliqués pour : ${q.prompt}", 4, q.choices.toSet().size)
            assertTrue("Index hors bornes pour : ${q.prompt}", q.correctIndex in q.choices.indices)
        }
    }
}
