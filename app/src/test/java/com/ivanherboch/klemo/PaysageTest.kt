package com.ivanherboch.klemo

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import com.ivanherboch.klemo.ui.LeoPiece
import com.ivanherboch.klemo.ui.Renders
import com.ivanherboch.klemo.ui.landscapeIn
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Le paysage de l'accueil et les calques de Léo, des images modelées en 3D, tombent toujours juste. */
@RunWith(RobolectricTestRunner::class)
class PaysageTest {
    private val ratio = 8.6f / 8.9f

    /** Tous les formats, du petit téléphone à la tablette, avec Léo à gauche, au milieu ou à droite. */
    private fun everyStage(check: (Size, Rect) -> Unit) {
        for (screen in listOf(Size(320f, 600f), Size(360f, 760f), Size(412f, 915f), Size(760f, 360f), Size(876f, 1400f), Size(1400f, 876f), Size(2400f, 1080f))) {
            for (across in listOf(0.3f, 0.5f, 0.68f)) for (tall in listOf(0.22f, 0.35f, 0.5f)) {
                val side = screen.minDimension * tall * 1.6f
                val top = (screen.height * 0.45f - side / 2f).coerceAtLeast(0f)
                check(screen, Rect(Offset(screen.width * across - side / 2f, top), Size(side, side)))
            }
        }
    }

    @Test
    fun theLandscapeAlwaysReachesTheEdges() = everyStage { screen, leo ->
        val image = landscapeIn(screen, leo, ratio)
        assertTrue("$screen $leo : bord gauche", image.left <= 0.5f)
        assertTrue("$screen $leo : bord droit", image.right >= screen.width - 0.5f)
        assertTrue("$screen $leo : bas", image.bottom >= screen.height - 0.5f)
    }

    @Test
    fun leoStandsOnTheHillAtTheRightScale() = everyStage { screen, leo ->
        val image = landscapeIn(screen, leo, ratio)
        // La colline où il se tient est à 47 % du haut de l'image, sous ses pieds.
        assertEquals(leo.top + leo.height * 0.965f, image.top + image.height * 0.4719f, 0.5f)
        // Jamais plus petite que lui, et sans la déformer.
        assertTrue(image.width >= leo.width * 8.6f / 2.4f - 0.5f)
        assertEquals(ratio, image.width / image.height, 0.001f)
    }

    /** Une place mal recopiée étirerait Léo ou décollerait ses yeux. */
    @Test
    fun everyLayerOfLeoKeepsItsProportions() {
        for (piece in LeoPiece.entries) {
            val image = Renders[piece.res]
            assertEquals("$piece", image.width / image.height.toFloat(), piece.width / piece.height, 0.02f)
            assertTrue("$piece sort du repère", piece.x >= 0f && piece.y >= 0f && piece.x + piece.width <= 240.1f && piece.y + piece.height <= 240.1f)
        }
    }
}
