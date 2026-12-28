package com.ivanherboch.klemo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.core.app.ApplicationProvider
import com.ivanherboch.klemo.feature.bench.ReviewFilter
import com.ivanherboch.klemo.feature.drawinglab.Drawing
import com.ivanherboch.klemo.feature.drawinglab.DrawingCatalog
import com.ivanherboch.klemo.feature.drawinglab.DrawingLabActions
import com.ivanherboch.klemo.feature.drawinglab.DrawingLabContent
import com.ivanherboch.klemo.feature.drawinglab.DrawingLabScreen
import com.ivanherboch.klemo.feature.drawinglab.DrawingLabState
import com.ivanherboch.klemo.feature.drawinglab.DrawingLabViewModel
import com.ivanherboch.klemo.feature.drawinglab.DrawingPage
import com.ivanherboch.klemo.feature.drawinglab.SHEET_SIZE
import com.ivanherboch.klemo.feature.drawinglab.fingerprint
import com.ivanherboch.klemo.review.DataStoreReviewStore
import com.ivanherboch.klemo.review.Flaw
import com.ivanherboch.klemo.review.ItemReview
import com.ivanherboch.klemo.review.Verdict
import com.ivanherboch.klemo.review.judging
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Le banc des dessins : tout ce que l'enfant voit y est, et se juge douze par douze sur tous les écrans. */
@RunWith(RobolectricTestRunner::class)
class BancDesDessinsTest {
    @get:Rule
    val rule = createComposeRule()

    private val app: KlemoApp get() = ApplicationProvider.getApplicationContext()
    private val drawings = DrawingCatalog.of { it }

    // ---- Le catalogue ----

    /** Les avis sont rangés par identifiant : deux dessins ne le partagent pas. Et chacun dit ce qu'il doit montrer. */
    @Test
    fun everyDrawingHasItsOwnNameAndPlace() {
        assertEquals(emptyList<String>(), drawings.groupBy { it.id }.filterValues { it.size > 1 }.keys.toList())
        for (drawing in drawings) assertTrue(drawing.id, drawing.id.matches(Regex("[a-z0-9_]+")) && drawing.names.all { it.isNotBlank() } && drawing.page != DrawingPage.SEARCH)
    }

    /** Une image ajoutée à l'application sans passer par le banc se verrait ici. */
    @Test
    fun everyPictureOfTheApplicationIsInADrawing() {
        val shown = drawings.flatMap { it.files }.map { app.resources.getResourceEntryName(it) }.toSet()
        val files = checkNotNull(File("src/main/res/drawable-nodpi").list()).map { it.substringBefore('.') }.toSet()
        assertEquals("Ces images ne sont dans aucun dessin du banc", emptyList<String>(), (files - shown).sorted())
    }

    /** L'empreinte vient du fichier : une image refaite revient au banc toute seule. */
    @Test
    fun aRemadePictureHasAnotherPrint() {
        val cat = app.resources.fingerprint(R.drawable.pic_chat)
        assertEquals(cat, app.resources.fingerprint(R.drawable.pic_chat))
        assertNotEquals(cat, app.resources.fingerprint(R.drawable.pic_chien))
        assertEquals(app.container.drawings.map { it.id }, drawings.map { it.id })
        val remade = DrawingCatalog.of { if (it == R.drawable.pic_chat) it + 1 else it }
        assertEquals(listOf("pic_chat"), remade.indices.filter { remade[it].print != drawings[it].print }.map { remade[it].id })
    }

    /** Chaque banc a son étagère : les avis des sons, déjà donnés, ne bougent pas. */
    @Test
    fun theTwoBenchesDoNotMix() = runBlocking {
        val scope = CoroutineScope(Dispatchers.Unconfined)
        val sounds = DataStoreReviewStore(app, scope, "reviews_clara")
        val pictures = DataStoreReviewStore(app, scope, "reviews_dessins")
        sounds.update { mapOf("syl_so" to ItemReview(Verdict.GOOD)) }
        pictures.update { it.judging(drawings.first()) { review -> review.toggled(Verdict.BAD) } }
        assertEquals(setOf("syl_so"), sounds.saved.first().keys)
        assertEquals(mapOf(drawings.first().id to ItemReview(Verdict.BAD, print = drawings.first().print)), pictures.saved.first())
        scope.cancel()
    }

    // ---- L'écran ----

    /** La feuille [after] de [page], où les dessins de rang [bad] ne vont pas. */
    private fun at(page: DrawingPage, after: Int = 0, bad: List<Int> = emptyList(), remade: Int? = null): DrawingLabState {
        val fresh = DrawingLabState(page = page, drawings = drawings)
        val sheet = fresh.left(page).drop(after * SHEET_SIZE).take(SHEET_SIZE)
        return fresh.copy(
            sheet = sheet,
            reviews = fresh.left(page).take(after * SHEET_SIZE).associate { it.id to ItemReview(Verdict.GOOD) } + bad.associate { sheet[it].id to ItemReview(Verdict.BAD, flaws = setOf(Flaw.UGLY)) },
            outdated = remade?.let { mapOf(sheet[it].id to ItemReview(Verdict.BAD)) }.orEmpty(),
            pointed = bad.lastOrNull()?.let(sheet::get),
            canGoBack = after > 0,
        )
    }

    private fun shoot(name: String, state: DrawingLabState, device: Device = Device.PHONE, fontScale: Float = 1f) = rule.shoot(name, device) {
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
            Box(Modifier.fillMaxSize()) { DrawingLabContent(state, device.twoPane, DrawingLabActions()) }
        }
    }

    @Test @Config(qualifiers = PHONE)
    fun phoneWords() {
        shoot("dessins_phone_mots", at(DrawingPage.WORDS))
        rule.onAllNodes(hasStateDescription("pas marqué")).let { tiles ->
            assertEquals("Toute la feuille est à l'écran", SHEET_SIZE, tiles.fetchSemanticsNodes().size)
            repeat(SHEET_SIZE) { tiles[it].assertIsDisplayed().assertHeightIsAtLeast(90.dp) }
        }
    }

    @Test @Config(qualifiers = PHONE)
    fun phoneBadOnes() = shoot("dessins_phone_objets", at(DrawingPage.THINGS, after = 4, bad = listOf(2, 7), remade = 0))

    @Test @Config(qualifiers = SMALL)
    fun smallPhoneScenes() {
        shoot("dessins_petit_scenes", at(DrawingPage.SCENES, after = 5, bad = listOf(5)))
        rule.onNodeWithText("Les 11 autres sont bons").assertIsDisplayed()
    }

    @Test @Config(qualifiers = PHONE)
    fun largeFont() = shoot("dessins_grande_police", at(DrawingPage.GAMES, after = 4, bad = listOf(3)), fontScale = 1.6f)

    @Test @Config(qualifiers = LANDSCAPE)
    fun landscapeGames() = shoot("dessins_paysage", at(DrawingPage.GAMES, after = 5, bad = listOf(3)), Device.LANDSCAPE)

    @Test @Config(qualifiers = TABLET)
    fun tabletScenes() = shoot("dessins_tablette", at(DrawingPage.SCENES, after = 4, bad = listOf(3)), Device.TABLET)

    @Test @Config(qualifiers = TABLET_PORT)
    fun tabletUpright() = shoot("dessins_tablette_debout", at(DrawingPage.GAMES, after = 8), Device.TABLET_PORT)

    /** Tout est vu, trois dessins restent mauvais : leur liste seule, avec ce qu'on leur reproche. */
    @Test @Config(qualifiers = PHONE)
    fun phoneBadList() {
        val bad = mapOf(
            "objet_salt" to ItemReview(Verdict.BAD, flaws = setOf(Flaw.UNCLEAR)),
            "album_bedtime_1" to ItemReview(Verdict.BAD, "le lavabo est coupé", setOf(Flaw.MISTAKE)),
            "pays_plage" to ItemReview(Verdict.BAD),
        )
        shoot("dessins_phone_mauvais", DrawingLabState(DrawingPage.SEARCH, drawings, reviews = drawings.associate { it.id to ItemReview(Verdict.GOOD) } + bad, filter = ReviewFilter.BAD))
        rule.onNodeWithText("${drawings.size} sur ${drawings.size}, 3 mauvais").assertIsDisplayed()
        rule.onNodeWithText("pas clair").assertIsDisplayed()
    }

    @Test @Config(qualifiers = PHONE)
    fun phoneAllJudged() = shoot("dessins_phone_tout_juge", DrawingLabState(DrawingPage.WORDS, drawings, reviews = drawings.associate { it.id to ItemReview(Verdict.GOOD) }))

    /** Avec les vrais boutons : deux dessins touchés, un vu en grand, puis la feuille suivante. */
    @Test @Config(qualifiers = PHONE)
    fun aWholeSheetByTouch() {
        val store = FakeReviewStore()
        val vm = DrawingLabViewModel(store, { drawings }, work = Dispatchers.Unconfined)
        rule.prepare(Device.PHONE) { DrawingLabScreen(vm, onBack = {}, onSend = {}) }
        val sheet = drawings.take(SHEET_SIZE)
        rule.onNodeWithText(sheet[1].name).performClick()
        rule.onNodeWithText("Moche").performClick()
        rule.onNodeWithText("Les 11 autres sont bons").assertIsDisplayed()
        rule.onNodeWithText(sheet[5].name).performTouchInput { longClick() }
        rule.waitForIdle()
        rule.onNode(hasText("Mauvais")).performClick()
        rule.onAllNodes(hasText("Erreur")).onLast().performClick() // La même pastille attend sous la feuille.
        rule.waitForIdle()
        rule.capture("dessins_en_grand")
        assertEquals(ItemReview(Verdict.BAD, flaws = setOf(Flaw.MISTAKE), print = sheet[5].print), store.reviews.value[sheet[5].id])
        assertEquals(ItemReview(Verdict.BAD, flaws = setOf(Flaw.UGLY), print = sheet[1].print), store.reviews.value[sheet[1].id])
        vm.validate()
        rule.waitForIdle()
        assertEquals(drawings.subList(12, 24), vm.state.value.sheet)
    }

    // ---- Les planches : ce que le jeu compose, et les décors ----

    private fun planche(part: Int) = rule.shoot("dessins_jeux_${part + 1}", Device.TABLET) {
        Column(Modifier.fillMaxSize().background(Color(0xFFDDDDDD)).padding(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (row in drawings.filter { it.page == DrawingPage.GAMES }.chunked(60)[part].chunked(10)) Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (drawing in row) Labelled(drawing)
            }
        }
    }

    @Composable
    private fun Labelled(drawing: Drawing) = Column(Modifier.size(134.dp, 138.dp).background(Color.White)) {
        drawing.art(Modifier.fillMaxWidth().weight(1f).padding(4.dp), false)
        Text(drawing.name, fontSize = 9.sp, lineHeight = 10.sp, maxLines = 1)
    }

    @Test @Config(qualifiers = TABLET)
    fun games1() = planche(0)

    @Test @Config(qualifiers = TABLET)
    fun games2() = planche(1)

    @Test @Config(qualifiers = TABLET)
    fun games3() = planche(2)
}
