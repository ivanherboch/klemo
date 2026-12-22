package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.GraphemeState
import com.ivanherboch.klemo.content.SpacedReview
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpacedReviewTest {
    @Test
    fun masteryRequiresMultipleDistinctDaysAndKeyIsNeverTakenBack() {
        val dayMs = SpacedReview.DAY_MS
        var s = GraphemeState("m")
        assertFalse(SpacedReview.isMastered(s))

        // Deux réussites le même jour ne comptent que pour 1 jour.
        s = SpacedReview.recordSuccess(s, nowMs = 10 * dayMs, epochDay = 10)
        s = SpacedReview.recordSuccess(s, nowMs = 10 * dayMs + 3600_000, epochDay = 10)
        assertEquals(1, s.successDays)
        assertFalse(SpacedReview.isMastered(s))

        // Jour 2
        s = SpacedReview.recordSuccess(s, nowMs = 11 * dayMs, epochDay = 11)
        assertEquals(2, s.successDays)
        assertFalse(SpacedReview.isMastered(s))

        // Jour 3 -> maîtrisé (clé gagnée !)
        s = SpacedReview.recordSuccess(s, nowMs = 12 * dayMs, epochDay = 12)
        assertTrue(SpacedReview.isMastered(s))
        val earnedAt = s.masteredAt

        // Un besoin de révision planifie un rappel à J+1 sans jamais reprendre la clé.
        s = SpacedReview.recordNeedsPractice(s, nowMs = 15 * dayMs)
        assertTrue(SpacedReview.isMastered(s))
        assertEquals(earnedAt, s.masteredAt)
        assertFalse(SpacedReview.isDue(s, 15 * dayMs + 1000))
        assertTrue(SpacedReview.isDue(s, 16 * dayMs))
    }
}
