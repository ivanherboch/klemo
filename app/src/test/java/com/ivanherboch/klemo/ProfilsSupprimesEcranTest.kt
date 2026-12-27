package com.ivanherboch.klemo

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ivanherboch.klemo.content.ParentCode
import com.ivanherboch.klemo.content.SpacedReview.DAY_MS
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.feature.parent.AdultCheckDialog
import com.ivanherboch.klemo.feature.parent.ParentAreaActions
import com.ivanherboch.klemo.feature.parent.ParentAreaState
import com.ivanherboch.klemo.feature.parent.ProfilesCard
import com.ivanherboch.klemo.feature.parent.eraseCheck
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Un profil supprimé se retrouve d'une touche ; l'effacer demande un nombre qu'un enfant ne sait pas lire. */
@RunWith(AndroidJUnit4::class)
class ProfilsSupprimesEcranTest {
    @get:Rule
    val rule = createComposeRule()

    private val now = 100 * DAY_MS
    private val lina = ChildProfile(1L, "Lina", "avatar_renard", 1L)
    private val sacha = ChildProfile(2L, "Sacha", "avatar_lapin", 2L, deletedAt = now - 3 * DAY_MS)
    private val tom = ChildProfile(3L, "Tom", "avatar_ours", 3L, deletedAt = now - 29 * DAY_MS - 1)
    private val log = mutableListOf<String>()

    @Composable
    private fun Card(deleted: List<ChildProfile> = listOf(sacha, tom)) = ProfilesCard(
        ParentAreaState(profiles = listOf(lina), activeProfile = lina, deletedProfiles = deleted),
        ParentAreaActions(onRecoverProfile = { log += "récupérer ${it.name}" }, onEraseProfile = { log += "effacer ${it.name}" }),
        nowMs = now,
    )

    private fun touch(label: String, index: Int = 0) = rule.onAllNodes(hasText(label) and hasClickAction())[index].performClick()

    /** Rien à montrer tant que rien n'est supprimé ; ensuite, une ligne repliée. */
    @Test @Config(qualifiers = PHONE)
    fun rienDeSupprimeRienAVoir() {
        rule.prepare(Device.PHONE) { Card(deleted = emptyList()) }
        rule.onNodeWithText("Profils supprimés").assertDoesNotExist()
    }

    @Test @Config(qualifiers = PHONE)
    fun lesProfilsSupprimes() {
        rule.prepare(Device.PHONE) { Card() }
        rule.capture("deleted_folded_phone")
        rule.onNodeWithText("Sacha").assertDoesNotExist()
        touch("Profils supprimés")
        rule.onNodeWithText("S'efface dans 27 jours").assertIsDisplayed()
        rule.onNodeWithText("S'efface d'ici demain").assertIsDisplayed()
        rule.capture("deleted_open_phone")
        touch("Récupérer", index = 1)
        touch("Supprimer définitivement", index = 0)
        rule.runOnIdle { assertEquals(listOf("récupérer Tom", "effacer Sacha"), log) }
    }

    @Test @Config(qualifiers = SMALL)
    fun lesProfilsSupprimesEnGrandePolice() {
        rule.prepare(Device.PHONE) {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.6f)) { Column(Modifier.verticalScroll(rememberScrollState())) { Card(listOf(sacha)) } }
        }
        touch("Profils supprimés")
        rule.onNodeWithText("Supprimer définitivement").performScrollTo()
        rule.capture("deleted_big_font_small")
    }

    @Composable
    private fun Erasing() = Box(Modifier.fillMaxSize()) {
        Card()
        AdultCheckDialog(eraseCheck(sacha, everywhere = true) { log += "effacé" }, onDismiss = { log += "fermé" }, code = ParentCode(347))
    }

    private fun type(digits: String) = digits.forEach { rule.onNodeWithContentDescription("$it").performClick() }

    @Test @Config(qualifiers = PHONE)
    fun troisChiffresPourEffacer() {
        rule.prepare(Device.PHONE) { Erasing() }
        rule.onNodeWithText("Tapez trois cent quarante-sept").assertIsDisplayed()
        rule.capture("erase_gate_phone")
        type("34")
        rule.runOnIdle { assertEquals(emptyList<String>(), log) }
        type("7")
        rule.runOnIdle { assertEquals(listOf("fermé", "effacé"), log) }
    }

    /** Un enfant qui tape au hasard : le nombre change, puis la question se ferme, et rien n'est effacé. */
    @Test @Config(qualifiers = PHONE)
    fun auHasardRienNeSEfface() {
        rule.prepare(Device.PHONE) { Erasing() }
        type("123")
        rule.onNodeWithText("Tapez trois cent quarante-sept").assertDoesNotExist()
        rule.capture("erase_gate_wrong_phone")
        type("111")
        rule.runOnIdle { assertEquals(listOf("fermé"), log) }
    }

    @Test @Config(qualifiers = LANDSCAPE)
    fun effacerCouche() {
        rule.prepare(Device.LANDSCAPE) { Erasing() }
        for (digit in 1..9) rule.onNodeWithContentDescription("$digit").assertIsDisplayed()
        rule.onNodeWithText("Retour").assertIsDisplayed()
        rule.capture("erase_gate_landscape")
    }

    @Test @Config(qualifiers = SMALL)
    fun effacerEnGrandePolice() {
        rule.prepare(Device.PHONE) {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.6f)) { Erasing() }
        }
        rule.capture("erase_gate_big_font_small")
        type("347")
        rule.runOnIdle { assertEquals(listOf("fermé", "effacé"), log) }
    }
}
