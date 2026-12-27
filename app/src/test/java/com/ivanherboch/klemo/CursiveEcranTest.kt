package com.ivanherboch.klemo

import androidx.compose.ui.test.junit4.createComposeRule
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.feature.exercise.ExerciseActions
import com.ivanherboch.klemo.feature.exercise.StepExerciseScreen
import com.ivanherboch.klemo.feature.exercise.StepUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** La cursive à tracer, sur la réglure du cahier : petites lettres, boucles, deux lettres attachées. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CursiveEcranTest {
    @get:Rule val rule = createComposeRule()

    private fun trace(name: String, sign: String, device: Device) {
        val session = ExerciseSessionState(SessionMode.LETTERS, listOf(Exercise.LetterTrace("t", sign, cursive = true)), index = 0, totalPlanned = 6)
        rule.shoot(name, device) { StepExerciseScreen(StepUiState(letterStyle = LetterStyle.SCRIPT), session, ExerciseActions()) }
    }

    @Test @Config(qualifiers = PHONE) fun smallLetter() = trace("cursive_a_phone", "a", Device.PHONE)

    @Test @Config(qualifiers = PHONE) fun longLetter() = trace("cursive_f_phone", "f", Device.PHONE)

    @Test @Config(qualifiers = PHONE) fun straightLetter() = trace("cursive_d_phone", "d", Device.PHONE)

    @Test @Config(qualifiers = PHONE) fun littleLoop() = trace("cursive_o_phone", "o", Device.PHONE)

    @Test @Config(qualifiers = PHONE) fun wideLetter() = trace("cursive_m_phone", "m", Device.PHONE)

    @Test @Config(qualifiers = PHONE) fun attachedLetters() = trace("cursive_ch_phone", "ch", Device.PHONE)

    @Test @Config(qualifiers = LANDSCAPE) fun loopLetterLandscape() = trace("cursive_b_landscape", "b", Device.LANDSCAPE)

    @Test @Config(qualifiers = TABLET) fun attachedLettersTablet() = trace("cursive_ou_tab_land", "ou", Device.TABLET)

    @Test @Config(qualifiers = TABLET_PORT) fun lowLetterTablet() = trace("cursive_g_tab_port", "g", Device.TABLET_PORT)
}
