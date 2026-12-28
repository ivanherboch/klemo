package com.ivanherboch.klemo

import android.os.Looper
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ivanherboch.klemo.feature.bench.ReviewFilter
import com.ivanherboch.klemo.feature.voicelab.LabPage
import com.ivanherboch.klemo.feature.voicelab.Series
import com.ivanherboch.klemo.feature.voicelab.VoiceLabActions
import com.ivanherboch.klemo.feature.voicelab.VoiceLabContent
import com.ivanherboch.klemo.feature.voicelab.VoiceLabScreen
import com.ivanherboch.klemo.feature.voicelab.VoiceLabState
import com.ivanherboch.klemo.feature.voicelab.VoiceLabViewModel
import com.ivanherboch.klemo.review.Flaw
import com.ivanherboch.klemo.review.ItemReview
import com.ivanherboch.klemo.review.Verdict
import com.ivanherboch.klemo.ui.KlemoTheme
import com.ivanherboch.klemo.voice.BenchSound
import com.ivanherboch.klemo.voice.VoiceCatalog
import com.ivanherboch.klemo.voice.VoiceEngineInfo
import java.time.Duration
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Le banc d'écoute à l'écran : téléphone, petit téléphone, paysage, tablette, grande police, son coupé. */
@RunWith(AndroidJUnit4::class)
class VoiceLabRobolectricTest {
    @get:Rule
    val rule = createComposeRule()

    private fun render(state: VoiceLabState, isTwoPane: Boolean = false, fontScale: Float = 1f) {
        rule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                KlemoTheme { Box(Modifier.fillMaxSize()) { VoiceLabContent(state, isTwoPane, VoiceLabActions()) } }
            }
        }
        rule.waitForIdle()
    }

    private val sounds = BenchSound.of(VoiceCatalog.all, RecordedVoice.recordings::print)
    private val doubtful = sounds.filter { it.spoken in RecordedVoice.doubtful }

    /** [page] ouverte, [heard] sons déjà passés dont ceux de rang [bad] ne vont pas. [after] : une série plus loin dans la page. */
    private fun at(page: LabPage, heard: Int, bad: List<Int> = emptyList(), running: Boolean = false, muted: Boolean = false, after: Int = 0): VoiceLabState {
        val fresh = VoiceLabState(page = page, sounds = sounds, doubtful = doubtful, engineInfo = VoiceEngineInfo(mediaVolumeZero = muted))
        val series = fresh.left(page).drop(after).take(Series.SIZE)
        return fresh.copy(
            series = Series(series, series.take(heard).map { it.id }.toSet()),
            reviews = sounds.takeLast(90).associate { it.id to ItemReview(Verdict.GOOD) } +
                bad.associate { series[it].id to ItemReview(Verdict.BAD, flaws = if (it == bad.first()) setOf(Flaw.HEAVY_END) else emptySet()) },
            playingId = series[(heard - 1).coerceAtLeast(0)].id.takeIf { running },
            running = running,
            canGoBack = page != LabPage.FIRST,
        )
    }

    private fun searching(query: String = "", muted: Boolean = false): VoiceLabState {
        val found = VoiceLabState(sounds = sounds, query = query).found
        return VoiceLabState(
            page = LabPage.SEARCH,
            sounds = sounds,
            query = query,
            engineInfo = VoiceEngineInfo(mediaVolumeZero = muted),
            reviews = mapOf(found[0].id to ItemReview(Verdict.GOOD), found[1].id to ItemReview(Verdict.BAD, "on entend « è »", setOf(Flaw.OTHER_SOUND, Flaw.HEAVY_END))),
            outdated = mapOf(found[2].id to ItemReview(Verdict.BAD, flaws = setOf(Flaw.CUT))),
        )
    }

    /** La série ne continue pas une fois l'écran quitté : elle parlerait par-dessus les jeux de l'enfant. */
    @Test
    fun leavingTheScreenStopsTheSeries() {
        val voice = FakeVoice().apply { holdsSpeech = true }
        val vm = VoiceLabViewModel(voice, FakeReviewStore(), FakeSettings(), { emptyList() }, work = Dispatchers.Unconfined)
        var shown by mutableStateOf(true)
        rule.setContent { KlemoTheme { if (shown) VoiceLabScreen(vm, onBack = {}, onSend = {}) } }
        rule.onNode(hasText("Écouter les 18 sons")).performClick()
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1))
        rule.waitForIdle()
        assertEquals(1, voice.heard.size)

        shown = false
        rule.waitForIdle()
        voice.speakingState.value = false
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(5))
        assertEquals("La série a continué toute seule", 1, voice.heard.size)
    }

    /** Du premier appui à la série suivante, avec les vrais boutons. */
    @Test
    @Config(qualifiers = PHONE)
    fun aWholeSeriesByTouch() {
        val voice = FakeVoice()
        val store = FakeReviewStore()
        val vm = VoiceLabViewModel(voice, store, FakeSettings(), { emptyList() }, work = Dispatchers.Unconfined)
        var sent = 0
        rule.setContent { KlemoTheme { VoiceLabScreen(vm, onBack = {}, onSend = { sent++ }) } }
        fun wait() {
            repeat(3) {
                shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(10))
                rule.waitForIdle()
            }
        }
        rule.onNodeWithText("Écouter les 18 sons").performClick()
        wait()
        assertEquals(18, voice.heard.size)
        rule.onNodeWithText("Tout est bon").assertExists()
        rule.onNodeWithText("le tambour").performClick()
        wait()
        rule.onNodeWithText("Coupé").performClick()
        wait()
        rule.onNodeWithText("Les 17 autres sont bons").performClick()
        wait()
        assertEquals(18, vm.state.value.counts.rated)
        assertEquals(setOf("bruit_drum"), store.reviews.value.filterValues { it.flaws == setOf(Flaw.CUT) }.keys)
        assertTrue("La suite s'enchaîne", voice.heard.size > 18 + 1)
        rule.onNodeWithContentDescription("Envoyer le bilan").performClick()
        rule.runOnIdle { assertEquals(1, sent) }
        val heard = voice.heard.size
        wait()
        assertEquals("On prépare le bilan : la série se tait", heard, voice.heard.size)
    }

    @Test
    @Config(qualifiers = PHONE)
    fun phoneStart() {
        render(at(LabPage.FIRST, heard = 0))
        rule.capture("phone_depart")
    }

    @Test
    @Config(qualifiers = PHONE)
    fun phoneRunning() {
        render(at(LabPage.SYLLABLES, heard = 8, bad = listOf(3), running = true))
        rule.capture("phone_en_cours")
    }

    @Test
    @Config(qualifiers = PHONE)
    fun phoneFinished() {
        render(at(LabPage.WORDS, heard = 18, bad = listOf(3, 10)))
        rule.capture("phone_fini")
    }

    @Test
    @Config(qualifiers = PHONE)
    fun phoneMuted() {
        render(at(LabPage.SOUNDS, heard = 0, muted = true))
        rule.capture("phone_son_coupe")
    }

    /** Sous « ll », « rr » ou « y », ce que Léo doit dire : sans cela, on ne sait pas si on attend le nom ou le son. */
    @Test
    @Config(qualifiers = PHONE)
    fun phoneSounds() {
        render(at(LabPage.SOUNDS, heard = 6, bad = listOf(3), running = true, after = TWINS))
        rule.onNode(hasText("deux l", substring = true)).assertIsDisplayed()
        rule.capture("phone_sons")
    }

    @Test
    @Config(qualifiers = SMALL)
    fun smallPhoneSounds() {
        render(at(LabPage.SOUNDS, heard = 18, bad = listOf(3), after = LAST))
        rule.capture("petit_sons")
    }

    @Test
    @Config(qualifiers = PHONE)
    fun largeFontSounds() {
        render(at(LabPage.SOUNDS, heard = 0, after = LAST), fontScale = 1.6f)
        rule.capture("grande_police_sons")
    }

    @Test
    @Config(qualifiers = LANDSCAPE)
    fun landscapeSounds() {
        render(at(LabPage.SOUNDS, heard = 18, bad = listOf(3), after = LAST), isTwoPane = true)
        rule.capture("paysage_sons")
    }

    @Test
    @Config(qualifiers = PHONE)
    fun phoneSearch() {
        render(searching("ch"))
        rule.capture("phone_chercher")
    }

    @Test
    @Config(qualifiers = PHONE)
    fun phoneAllJudged() {
        render(VoiceLabState(page = LabPage.WORDS, sounds = sounds, reviews = sounds.associate { it.id to ItemReview(Verdict.GOOD) }))
        rule.capture("phone_tout_juge")
    }

    /** Tout est écouté, deux sons restent mauvais : leur liste seule, avec ce qu'il faut entendre et ce qu'on leur reproche. */
    private fun onlyBad() = VoiceLabState(
        page = LabPage.SEARCH,
        filter = ReviewFilter.BAD,
        sounds = sounds,
        reviews = sounds.associate { it.id to ItemReview(Verdict.GOOD) } + ("syl_com" to ItemReview(Verdict.BAD, "« con » ou « comme » ?")) + ("bruit_car" to ItemReview(Verdict.BAD, flaws = setOf(Flaw.UNNATURAL))),
    )

    @Test
    @Config(qualifiers = PHONE)
    fun phoneBad() {
        render(onlyBad())
        rule.onNodeWithText("${sounds.size} sur ${sounds.size}, 2 mauvais").assertIsDisplayed()
        rule.onNodeWithText("com").assertIsDisplayed()
        rule.onNodeWithText("le tambour").assertDoesNotExist()
        rule.capture("phone_mauvais")
    }

    @Test
    @Config(qualifiers = SMALL)
    fun smallPhoneFinished() {
        render(at(LabPage.WORDS, heard = 18, bad = listOf(3, 10, 11)))
        rule.capture("petit_fini")
    }

    @Test
    @Config(qualifiers = PHONE)
    fun largeFontFinished() {
        render(at(LabPage.WORDS, heard = 18, bad = listOf(3, 10)), fontScale = 1.6f)
        rule.capture("grande_police_fini")
    }

    @Test
    @Config(qualifiers = PHONE)
    fun largeFontSearch() {
        render(searching(muted = true), fontScale = 1.6f)
        rule.capture("grande_police_chercher")
    }

    @Test
    @Config(qualifiers = LANDSCAPE)
    fun landscapeFinished() {
        render(at(LabPage.SYLLABLES, heard = 18, bad = listOf(3, 10, 11)), isTwoPane = true)
        rule.capture("paysage_fini")
    }

    @Test
    @Config(qualifiers = LANDSCAPE)
    fun landscapeSearch() {
        render(searching(), isTwoPane = true)
        rule.capture("paysage_chercher")
    }

    @Test
    @Config(qualifiers = TABLET)
    fun tabletRunning() {
        render(at(LabPage.WORDS, heard = 8, bad = listOf(3), running = true), isTwoPane = true)
        rule.capture("tablette_en_cours")
    }

    @Test
    @Config(qualifiers = TABLET)
    fun tabletSearch() {
        render(searching(), isTwoPane = true)
        rule.capture("tablette_chercher")
    }

    @Test
    @Config(qualifiers = TABLET_PORT)
    fun tabletPortrait() {
        render(at(LabPage.WORDS, heard = 18, bad = listOf(3, 10)))
        rule.capture("tablette_debout_fini")
    }

    private companion object {
        /** Où commencent, dans la page « Sons », les lettres doublées puis les derniers sons. */
        const val TWINS = 24
        const val LAST = 36
    }
}
