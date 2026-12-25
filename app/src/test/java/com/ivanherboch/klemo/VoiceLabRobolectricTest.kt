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
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ivanherboch.klemo.feature.voicelab.VoiceLabActions
import com.ivanherboch.klemo.feature.voicelab.VoiceLabContent
import com.ivanherboch.klemo.feature.voicelab.VoiceLabScreen
import com.ivanherboch.klemo.feature.voicelab.VoiceLabState
import com.ivanherboch.klemo.feature.voicelab.VoiceLabViewModel
import com.ivanherboch.klemo.ui.KlemoTheme
import com.ivanherboch.klemo.voice.ItemReview
import com.ivanherboch.klemo.voice.Verdict
import com.ivanherboch.klemo.voice.VoiceCatalog
import com.ivanherboch.klemo.voice.VoiceCategory
import com.ivanherboch.klemo.voice.VoiceEngineInfo
import com.ivanherboch.klemo.voice.VoiceSource
import java.time.Duration
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Captures Roborazzi du banc d'écoute voix (téléphone portrait/paysage, grande police, son coupé, tablette). */
@RunWith(AndroidJUnit4::class)
class VoiceLabRobolectricTest {
    @get:Rule
    val rule = createComposeRule()

    private fun render(
        state: VoiceLabState,
        isTwoPane: Boolean = false,
        compactHeight: Boolean = false,
        fontScale: Float = 1.0f,
    ) {
        rule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(baseDensity.density, fontScale)) {
                KlemoTheme {
                    Box(Modifier.fillMaxSize()) {
                        VoiceLabContent(state, isTwoPane, compactHeight, VoiceLabActions())
                    }
                }
            }
        }
        rule.waitForIdle()
    }

    private val sampleReviews = mapOf(
        "lettre_a" to ItemReview(Verdict.GOOD),
        "lettre_e" to ItemReview(Verdict.BAD, comment = "On entend « è »"),
        "mot_klemo" to ItemReview(Verdict.GOOD, comment = "à valider à l'oreille"),
    )

    private val readyEngine = VoiceEngineInfo()

    /** « Tout écouter » ne continue pas une fois l'écran quitté : la liste parlerait par-dessus les jeux de l'enfant. */
    @Test
    fun leavingTheScreenStopsTheList() {
        val voice = S1RecordingVoice().apply { holdsSpeech = true }
        val vm = VoiceLabViewModel(voice, FakeReviewStore())
        var shown by mutableStateOf(true)
        rule.setContent { KlemoTheme { if (shown) VoiceLabScreen(vm, onBack = {}) } }
        rule.runOnIdle { vm.startPlayAll() }
        rule.waitForIdle()
        assertEquals(1, voice.plays.size)

        shown = false
        rule.waitForIdle()
        voice.speakingState.value = false
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(5))
        assertEquals("La liste a continué toute seule", 1, voice.plays.size)
    }

    @Test
    @Config(qualifiers = PHONE)
    fun phonePortraitSounds() {
        render(
            VoiceLabState(
                selectedCategory = VoiceCategory.SOUND,
                reviews = sampleReviews,
                engineInfo = readyEngine,
                speaking = true,
                activeItemId = "lettre_a",
                lastSource = VoiceSource.RECORDED,
            ),
        )
        rule.capture("phone_portrait_sounds")
    }

    @Test
    @Config(qualifiers = PHONE)
    fun phonePortraitAlerts() {
        render(
            VoiceLabState(
                selectedCategory = VoiceCategory.SOUND,
                reviews = sampleReviews,
                engineInfo = VoiceEngineInfo(mediaVolumeZero = true),
            ),
        )
        rule.capture("phone_portrait_alerts")
    }

    @Test
    @Config(qualifiers = PHONE)
    fun phonePortraitEditor() {
        render(
            VoiceLabState(
                selectedCategory = VoiceCategory.WORD,
                reviews = sampleReviews,
                engineInfo = readyEngine,
                editingItemId = "mot_klemo",
            ),
        )
        rule.onNodeWithText("Ce qui ne va pas").performScrollTo()
        rule.waitForIdle()
        rule.capture("phone_portrait_editor")
    }

    @Test
    @Config(qualifiers = LANDSCAPE)
    fun phoneLandscape() {
        render(
            VoiceLabState(
                selectedCategory = VoiceCategory.SOUND,
                reviews = sampleReviews,
                engineInfo = readyEngine,
            ),
            isTwoPane = true,
            compactHeight = true,
        )
        rule.capture("phone_landscape")
    }

    @Test
    @Config(qualifiers = PHONE)
    fun phoneLargeFont() {
        render(
            VoiceLabState(
                selectedCategory = VoiceCategory.SOUND,
                reviews = sampleReviews,
                engineInfo = VoiceEngineInfo(mediaVolumeZero = true),
            ),
            fontScale = 1.6f,
        )
        rule.capture("phone_large_font")
    }

    @Test
    @Config(qualifiers = PHONE)
    fun phoneLargeFontCard() {
        render(
            VoiceLabState(
                selectedCategory = VoiceCategory.SOUND,
                allItems = VoiceCatalog.sounds.take(2),
                reviews = sampleReviews,
                engineInfo = readyEngine,
            ),
            fontScale = 1.6f,
        )
        rule.onAllNodesWithText("Mauvais").onFirst().performScrollTo()
        rule.waitForIdle()
        rule.capture("phone_large_font_card")
    }

    @Test
    @Config(qualifiers = "w1280dp-h800dp-land-xhdpi")
    fun tabletLandscape() {
        render(
            VoiceLabState(
                selectedCategory = VoiceCategory.SOUND,
                reviews = sampleReviews,
                engineInfo = readyEngine,
                allItems = VoiceCatalog.all,
            ),
            isTwoPane = true,
            compactHeight = false,
        )
        rule.capture("tablet_landscape")
    }
}
