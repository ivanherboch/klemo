package com.ivanherboch.klemo

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Color as Pixel
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.FeedbackKind
import com.ivanherboch.klemo.content.Moment
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.feature.exercise.ExerciseActions
import com.ivanherboch.klemo.feature.exercise.StepExerciseScreen
import com.ivanherboch.klemo.feature.exercise.StepUiState
import com.ivanherboch.klemo.ui.ChildZone
import com.ivanherboch.klemo.ui.Outside
import com.ivanherboch.klemo.ui.World
import com.ivanherboch.klemo.ui.landOf
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Les pays des jeux : des bandes sans couture, et une marche qui s'arrête toujours au même endroit. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class PaysTest {
    @get:Rule
    val rule = createComposeRule()

    private val seasons = listOf(Moment.SPRING, Moment.SUMMER, Moment.AUTUMN, Moment.WINTER)
    private val lands = (seasons.map { landOf(World.PLAY, Outside(it)) } + World.entries.map { landOf(it, Outside(Moment.SPRING)) }).distinct()

    private fun gap(a: Int, b: Int) = (abs(Pixel.red(a) - Pixel.red(b)) + abs(Pixel.green(a) - Pixel.green(b)) + abs(Pixel.blue(a) - Pixel.blue(b))) / 3

    @Test
    fun landsLoopWithoutASeamAndMeetTheirGround() {
        assertEquals("quatre saisons et sept activités", 11, lands.size)
        val resources = ApplicationProvider.getApplicationContext<Context>().resources
        for (land in lands) for (res in listOf(land.far, land.near)) {
            val name = resources.getResourceEntryName(res)
            val image = BitmapFactory.decodeResource(resources, res)
            val solid = (0 until image.height).filter { Pixel.alpha(image.getPixel(0, it)) > 250 && Pixel.alpha(image.getPixel(image.width - 1, it)) > 250 }
            assertTrue("$name : rien au bord", solid.size > image.height / 10)
            val seam = solid.map { gap(image.getPixel(0, it), image.getPixel(image.width - 1, it)) }.average()
            assertTrue("$name : couture de $seam", seam < 8)
            if (res == land.near) {
                val foot = (0 until image.width step 40).maxOf { gap(image.getPixel(it, image.height - 1), land.ground.toArgb()) }
                assertTrue("$name : le sol change de couleur sous les cartes ($foot)", foot <= 3)
            }
            image.recycle()
        }
    }

    @Test
    fun walkBringsTheNextGameThenStops() {
        val first = Exercise.LetterPictureMatch("a", graphemeId = "l", isInitial = true, correctWordId = "lama", choiceWordIds = listOf("lama", "velo", "mur"))
        var session by mutableStateOf(ExerciseSessionState(SessionMode.GUIDED, listOf(first, first.copy(id = "b"))))
        rule.mainClock.autoAdvance = false
        rule.prepare(Device.PHONE) { ChildZone { StepExerciseScreen(StepUiState(session = session), session, ExerciseActions()) } }
        rule.mainClock.advanceTimeBy(1_500L)
        fun leo() = rule.onNodeWithContentDescription("Léo le renardeau", substring = true).fetchSemanticsNode().boundsInRoot
        fun card() = rule.onAllNodes(hasContentDescription("Image à choisir")).fetchSemanticsNodes().first().boundsInRoot
        val leoAtRest = leo()
        val cardAtRest = card()

        session = session.copy(feedback = FeedbackKind.CORRECT)
        rule.mainClock.advanceTimeBy(900L)
        session = session.copy(index = 1, feedback = FeedbackKind.NONE)
        rule.mainClock.advanceTimeBy(300L)
        assertTrue("la carte arrive de droite", card().left > cardAtRest.left + 20f)

        rule.mainClock.advanceTimeBy(1_200L)
        assertEquals("la carte s'arrête à sa place", cardAtRest.left, card().left, 1f)
        assertEquals("Léo aussi", leoAtRest.center.x, leo().center.x, 1f)
        rule.onNodeWithContentDescription("Léo le renardeau", substring = true).assertIsDisplayed()
    }
}
