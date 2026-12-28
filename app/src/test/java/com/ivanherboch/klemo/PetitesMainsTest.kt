package com.ivanherboch.klemo

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ivanherboch.klemo.content.InkReader
import com.ivanherboch.klemo.content.ParentCode
import com.ivanherboch.klemo.content.StrokePoint
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.feature.devtools.InkSample
import com.ivanherboch.klemo.feature.devtools.InkWorkshop
import com.ivanherboch.klemo.feature.devtools.clearHistoryCheck
import com.ivanherboch.klemo.feature.devtools.fileOf
import com.ivanherboch.klemo.feature.parent.AdultCheckDialog
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** « Aider Léo à mieux lire » : ce que l'enfant écrit reste à l'écran, et l'adulte n'emporte que ce qu'il a vu. */
@RunWith(AndroidJUnit4::class)
class PetitesMainsTest {
    @get:Rule
    val rule = createComposeRule()

    private fun button(label: String) = rule.onNode(hasText(label) and hasClickAction())

    private fun write(letter: Char) {
        rule.onNode(hasContentDescription("Ardoise : écrire la lettre $letter")).performTouchInput {
            down(Offset(width * 0.3f, height * 0.2f))
            repeat(12) { moveTo(Offset(width * (0.3f + 0.03f * it), height * (0.2f + 0.05f * it))) }
            up()
        }
        rule.waitForIdle()
    }

    @Test @Config(qualifiers = PHONE)
    fun lesLettresSEcriventSeVoientEtSeRetirent() {
        val saved = mutableListOf<List<InkSample>>()
        rule.prepare(Device.PHONE) { InkWorkshop(onClose = {}, onSave = { saved += it }) }
        rule.capture("ink_workshop_choice_phone")
        // Huit lettres sont déjà choisies ; il en faut cinq au moins.
        for (letter in "bdpq") rule.onNode(hasContentDescription("Lettre $letter, choisie")).performScrollTo().performClick()
        button("Commencer").performScrollTo().assertIsNotEnabled()
        rule.onNode(hasContentDescription("Lettre a")).performScrollTo().performClick()
        button("Commencer").performScrollTo().assertIsEnabled().performClick()

        button("Suivante").assertIsNotEnabled()
        write('a')
        rule.capture("ink_workshop_writing_phone")
        button("Effacer").performClick()
        write('a')
        button("Suivante").performClick()
        write('j')
        button("Suivante").performClick()
        for (letter in "ls") button("Passer").performClick()
        write('z')
        button("Suivante").performClick()

        rule.capture("ink_workshop_review_phone")
        rule.onAllNodes(hasText("Retirer") and hasClickAction()).onFirst().performClick()
        button("Enregistrer").performClick()
        rule.runOnIdle { assertEquals(listOf('j', 'z'), saved.single().map { it.letter }) }
    }

    /** Le fichier ne contient que les images et leurs lettres : ni date, ni prénom, ni appareil. */
    @Test
    fun leFichierNeDitRienDAutre() {
        val stroke = List(20) { StrokePoint(0.2f + 0.02f * it, 0.2f + 0.03f * it) }
        val file = JSONObject(fileOf(listOf(InkSample('b', LetterStyle.CURSIVE, listOf(stroke)))))
        assertEquals(setOf("format", "version", "side", "letters"), file.keys().asSequence().toSet())
        val letter = file.getJSONArray("letters").getJSONObject(0)
        assertEquals(setOf("letter", "writing", "points"), letter.keys().asSequence().toSet())
        assertEquals(InkReader.SIDE * InkReader.SIDE * 2, letter.getString("points").length)
        assertTrue("l'image n'est pas vide", letter.getString("points").any { it != '0' })
    }

    /** L'historique ne s'efface qu'après la question réservée aux adultes. */
    @Test @Config(qualifiers = PHONE)
    fun effacerLHistoriqueDemandeUnAdulte() {
        var cleared = 0
        rule.prepare(Device.PHONE) { AdultCheckDialog(clearHistoryCheck { cleared++ }, onDismiss = {}, code = ParentCode(468)) }
        rule.capture("history_clear_gate_phone")
        for (digit in "46") rule.onNode(hasContentDescription("$digit")).performClick()
        rule.runOnIdle { assertEquals(0, cleared) }
        rule.onNode(hasContentDescription("8")).performClick()
        rule.runOnIdle { assertEquals(1, cleared) }
    }
}
