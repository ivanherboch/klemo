package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.ParentCode
import com.ivanherboch.klemo.content.ParentGate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ParentGateTest {
    /** Deux touches, dans l'ordre où on lit le nombre ; assez de nombres pour qu'un enfant n'en retienne aucun. */
    @Test
    fun everyCodeIsTypedAsItIsRead() {
        assertTrue(ParentGate.codes.size >= 30)
        for (code in ParentGate.codes) {
            assertEquals(code.words, 2, code.digits.toSet().size)
            assertTrue(code.words, '0' !in code.digits)
            assertTrue(code.words, code.words.none { it.isDigit() })
        }
        assertEquals("quarante-deux", ParentCode(42).words)
        assertTrue("« soixante-douze » commence par six à l'oreille", ParentGate.codes.none { it.number >= 70 })
    }

    /** Pour effacer un enfant : trois touches différentes, et un autre nombre aussi long après une erreur. */
    @Test
    fun longCodesTakeThreeDigits() {
        assertTrue(ParentGate.longCodes.size >= 200)
        for (code in ParentGate.longCodes) {
            assertEquals(code.words, 3, code.digits.toSet().size)
            assertTrue(code.words, '0' !in code.digits && code.words.none { it.isDigit() })
        }
        assertEquals("trois cent quarante-sept", ParentCode(347).words)
        assertEquals("neuf cent soixante et un", ParentCode(961).words)
        repeat(50) {
            val code = ParentGate.pickLong()
            val next = ParentGate.pick(after = code)
            assertEquals(3, next.digits.length)
            assertNotEquals(code, next)
        }
    }

    @Test
    fun anotherTryAsksForAnotherNumber() {
        for (code in ParentGate.codes) repeat(20) { assertNotEquals(code, ParentGate.pick(after = code)) }
    }
}
