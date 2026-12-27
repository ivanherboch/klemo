package com.ivanherboch.klemo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.sync.ChildCard
import com.ivanherboch.klemo.data.sync.OtherDevice
import com.ivanherboch.klemo.data.sync.SameChild
import com.ivanherboch.klemo.data.sync.SyncLink
import com.ivanherboch.klemo.data.sync.SyncProblem
import com.ivanherboch.klemo.data.sync.SyncState
import com.ivanherboch.klemo.feature.parent.FirstLaunchScreen
import com.ivanherboch.klemo.feature.parent.ParentAreaActions
import com.ivanherboch.klemo.feature.parent.ParentAreaContent
import com.ivanherboch.klemo.feature.parent.ParentAreaState
import com.ivanherboch.klemo.feature.parent.ParentTab
import com.ivanherboch.klemo.feature.parent.RetireDialog
import com.ivanherboch.klemo.feature.parent.SameChildDialog
import com.ivanherboch.klemo.feature.parent.SyncActions
import com.ivanherboch.klemo.feature.parent.SyncCard
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** La synchronisation vue par les parents : une touche pour l'activer, une phrase pour savoir où elle en est. */
@RunWith(AndroidJUnit4::class)
class SynchroEcranTest {
    @get:Rule
    val rule = createComposeRule()

    private val now = LocalDateTime.of(2026, 12, 26, 18, 30).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    private val linked = SyncState(
        SyncLink(
            connected = true, account = "parent@exemple.fr", joined = true, lastAt = now - 1_500_000L, devices = listOf(OtherDevice("f", "Tablette du salon", "0.48.0", now - 86_400_000L), OtherDevice("g", "Ancien téléphone", "0.47.0", now - 40 * 86_400_000L)),
        ),
        device = "Mon téléphone",
    )
    private val question = SameChild(ChildCard(1L, "Lina", "avatar_renard"), listOf(ChildCard(2L, "Lina", "avatar_lapin")))

    private fun card(name: String, state: SyncState, actions: SyncActions = SyncActions()) {
        rule.prepare(Device.PHONE) { SyncCard(state, actions, onUpdate = {}, nowMs = now) }
        rule.capture(name)
    }

    private fun touch(label: String) = rule.onNode(hasText(label) and hasClickAction()).performClick()

    @Test @Config(qualifiers = PHONE)
    fun carteAvant() {
        var asked = 0
        card("sync_off_phone", SyncState(), SyncActions(onConnect = { asked++ }))
        touch("Se connecter avec Google")
        rule.runOnIdle { assertEquals(1, asked) }
    }

    /** Pendant la connexion, une deuxième touche ne la redemande pas. */
    @Test @Config(qualifiers = PHONE)
    fun carteEnConnexion() {
        card("sync_connecting_phone", SyncState(working = true))
        rule.onNode(hasText("Connexion…")).assertIsNotEnabled()
    }

    /** Petit écran et grande police : le bouton de Google s'agrandit et reste entier. */
    @Test @Config(qualifiers = SMALL)
    fun carteEnGrandePolice() {
        rule.prepare(Device.PHONE) {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.6f)) { SyncCard(SyncState(), SyncActions(), onUpdate = {}, nowMs = now) }
        }
        rule.capture("sync_off_big_font_small")
    }

    @Test @Config(qualifiers = PHONE)
    fun carteReliee() {
        var stopped = 0
        card("sync_on_phone", linked, SyncActions(onStop = { stopped++ }))
        rule.onNode(hasText("Synchronisé aujourd'hui à 18 h 05")).assertExists()
        rule.onNode(hasText("Dernier échange hier à 18 h 30")).assertExists()
        // Seuls les autres appareils se retirent.
        rule.onNode(hasText("Mon téléphone")).assertExists()
        rule.onAllNodes(hasText("Retirer")).assertCountEquals(2)
        touch("Arrêter la synchronisation")
        rule.runOnIdle { assertEquals("on demande d'abord", 0, stopped) }
        rule.onNode(hasText("Arrêter") and hasClickAction()).performClick()
        rule.runOnIdle { assertEquals(1, stopped) }
    }

    @Test @Config(qualifiers = PHONE)
    fun onPeutSynchroniserToutDeSuite() {
        var asked = 0
        rule.prepare(Device.PHONE) { SyncCard(linked, SyncActions(onExchange = { asked++ }), onUpdate = {}, nowMs = now) }
        touch("Synchroniser maintenant")
        rule.runOnIdle { assertEquals(1, asked) }
    }

    /** Pendant un échange, on ne retire rien. */
    @Test @Config(qualifiers = PHONE)
    fun unAppareilSeRetire() {
        val retired = mutableListOf<String>()
        var state by mutableStateOf(linked.copy(working = true))
        rule.prepare(Device.PHONE) { SyncCard(state, SyncActions(onRetire = { retired += it.name }), onUpdate = {}, nowMs = now) }
        rule.onAllNodes(hasText("Retirer"))[1].assertIsNotEnabled()
        state = linked
        rule.onAllNodes(hasText("Retirer") and hasClickAction())[1].performClick()
        rule.runOnIdle { assertEquals(listOf("Ancien téléphone"), retired) }
    }

    @Test @Config(qualifiers = PHONE)
    fun carteSeule() = card("sync_alone_phone", linked.copy(link = linked.link.copy(devices = emptyList())))

    @Test @Config(qualifiers = PHONE)
    fun carteSansReseau() = card("sync_offline_phone", linked.copy(problem = SyncProblem.OFFLINE))

    /** Avant la connexion, Klémo ne promet pas de réessayer tout seul. */
    @Test @Config(qualifiers = PHONE)
    fun carteSansReseauAvantLaConnexion() {
        card("sync_off_offline_phone", SyncState(problem = SyncProblem.OFFLINE))
        rule.onNode(hasText("tout seul", substring = true)).assertDoesNotExist()
    }

    @Test @Config(qualifiers = PHONE)
    fun carteAReconnecter() {
        var asked = 0
        card("sync_reconnect_phone", linked.copy(problem = SyncProblem.RECONNECT), SyncActions(onConnect = { asked++ }))
        touch("Se connecter avec Google")
        rule.runOnIdle { assertEquals(1, asked) }
    }

    @Test @Config(qualifiers = PHONE)
    fun carteTropAncienne() = card("sync_too_old_phone", linked.copy(problem = SyncProblem.TOO_OLD))

    @Test @Config(qualifiers = PHONE)
    fun carteNonDeclaree() {
        var asked = 0
        card("sync_not_declared_phone", SyncState(SyncLink(undeclared = true), problem = SyncProblem.NOT_DECLARED, detail = "Google 10"), SyncActions(onConnect = { asked++ }))
        rule.onNode(hasText("Se connecter avec Google")).assertDoesNotExist()
        touch("Vérifier de nouveau")
        rule.runOnIdle { assertEquals(1, asked) }
    }

    /** Le lendemain, la panne est oubliée, mais pas la réponse de Google. */
    @Test @Config(qualifiers = PHONE)
    fun carteBientot() = card("sync_soon_phone", SyncState(SyncLink(undeclared = true)))

    @Test @Config(qualifiers = PHONE)
    fun carteAvecQuestion() = card("sync_question_card_phone", linked.copy(question = question))

    /** La question s'ouvre par-dessus les réglages. */
    private fun asking(dialog: @Composable () -> Unit) = rule.prepare(Device.PHONE) {
        SyncCard(linked.copy(question = question), SyncActions(), onUpdate = {}, nowMs = now)
        dialog()
    }

    @Test @Config(qualifiers = PHONE)
    fun avantDeRetirer() {
        val log = mutableListOf<String>()
        asking { RetireDialog(linked.link.devices.last(), onRetire = { log += "retiré" }, onDismiss = { log += "gardé" }) }
        val dialog = rule.onNode(isRoot() and hasAnyDescendant(hasText("Annuler")))
        rule.capture("sync_retire_phone", dialog)
        touch("Annuler")
        rule.onNode(hasText("Retirer") and hasClickAction() and hasAnyAncestor(hasAnyDescendant(hasText("Annuler")))).performClick()
        rule.runOnIdle { assertEquals(listOf("gardé", "retiré"), log) }
    }

    /** La question se pose une fois ; chaque réponse a sa touche. */
    @Test @Config(qualifiers = PHONE)
    fun leMemeEnfant() {
        val log = mutableListOf<Any?>()
        asking { SameChildDialog(question, laterLabel = "Plus tard", onReply = { log += it }, onLater = { log += "plus tard" }) }
        rule.capture("sync_same_child_phone", rule.onNode(isRoot() and hasAnyDescendant(hasText("Est-ce le même enfant ?"))))
        for (label in listOf("Oui, c'est Lina", "Non, c'est un autre enfant", "Plus tard")) rule.onNode(hasText(label) and hasClickAction()).performClick()
        rule.runOnIdle { assertEquals(listOf(2L, null, "plus tard"), log) }
    }

    @Test @Config(qualifiers = PHONE)
    fun plusieursEnfants() {
        val several = question.copy(others = question.others + ChildCard(3L, "Sacha", "avatar_chat"))
        asking { SameChildDialog(several, laterLabel = "Annuler l'importation", onReply = {}, onLater = {}) }
        rule.capture("sync_which_child_phone", rule.onNode(isRoot() and hasAnyDescendant(hasText("Qui est Lina ?"))))
        rule.onNode(hasText("C'est Sacha") and hasClickAction()).assertExists()
    }

    private fun first(name: String, state: SyncState) = rule.shoot(name, Device.PHONE) { FirstLaunchScreen(onCreateProfile = { _, _, _, _, _ -> }, sync = state) }

    @Test @Config(qualifiers = PHONE)
    fun premierLancementBientot() = first("first_launch_soon_phone", SyncState(SyncLink(undeclared = true)))

    @Test @Config(qualifiers = PHONE)
    fun premierLancementEnRecherche() = first("first_launch_searching_phone", SyncState(SyncLink(connected = true), working = true))

    @Test @Config(qualifiers = PHONE)
    fun premierLancementSansProfil() = first("first_launch_nobody_phone", SyncState(SyncLink(connected = true, joined = true, lastAt = now)))

    /** Ce qui attend les parents se voit dès « Suivi », et y mène. */
    @Test @Config(qualifiers = PHONE)
    fun uneQuestionSeVoitDansLeSuivi() {
        val tabs = mutableListOf<ParentTab>()
        val lina = ChildProfile(1L, "Lina", "avatar_renard", 1_000L)
        rule.prepare(Device.PHONE) {
            ParentAreaContent(ParentAreaState(profiles = listOf(lina), activeProfile = lina), ParentAreaActions(), onTab = { tabs += it }, sync = linked.copy(problem = SyncProblem.TOO_OLD))
        }
        touch("Voir pourquoi")
        rule.runOnIdle { assertEquals(listOf(ParentTab.SETTINGS), tabs) }
    }
}
