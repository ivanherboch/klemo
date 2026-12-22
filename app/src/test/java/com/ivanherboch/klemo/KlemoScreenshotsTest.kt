package com.ivanherboch.klemo

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.ivanherboch.klemo.content.ParentGate
import com.ivanherboch.klemo.content.ThemeId
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.KlemoSettings
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.feature.ChildHomeScreen
import com.ivanherboch.klemo.feature.ChildHomeState
import com.ivanherboch.klemo.feature.ChildSpace
import com.ivanherboch.klemo.feature.ParentAreaContent
import com.ivanherboch.klemo.feature.ParentAreaState
import com.ivanherboch.klemo.feature.ParentGateDialog
import com.ivanherboch.klemo.feature.RoomBookScreen
import com.ivanherboch.klemo.ui.KlemoTheme
import com.ivanherboch.klemo.ui.LocalCompactHeight
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Captures Roborazzi du squelette Klémo v0.2.0 (icône 3D, Léo, 6 portes, 10 pièces, imagier, parents). */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class KlemoScreenshotsTest {
    @get:Rule
    val rule = createComposeRule()

    private fun shotFile(name: String): File {
        val dir = System.getenv("SHOT_DIR")?.takeIf { it.isNotBlank() }?.let(::File)
            ?: File("build/screenshots")
        dir.mkdirs()
        return File(dir, "$name.png")
    }

    private val lina = ChildProfile(1L, "Lina", "avatar_renard", 1000L, unlockedUpToStep = 3)
    private val sacha = ChildProfile(2L, "Sacha", "avatar_lapin", 2000L, unlockedUpToStep = 1)

    private val sampleChild = ChildHomeState(
        loaded = true,
        profiles = listOf(lina, sacha),
        activeProfile = lina,
        settings = KlemoSettings(activeProfileId = 1L, letterStyle = LetterStyle.SCRIPT),
        masteredGraphemes = setOf("a", "i", "l", "o", "r", "u", "m", "é", "s", "e", "f", "ou"),
        space = ChildSpace.DOORS,
        offlineFrenchAvailable = true,
    )

    private val sampleParent = ParentAreaState(
        profiles = listOf(lina, sacha),
        activeProfile = lina,
        settings = KlemoSettings(activeProfileId = 1L, letterStyle = LetterStyle.SCRIPT),
        masteredSoundsCount = 12,
        soundsToReviewCount = 2,
        wordsReadCount = 18,
        offlineFrenchAvailable = true,
        voiceName = "fr-fr-x-frc-local",
    )

    private fun render(
        isTwoPane: Boolean = false,
        compactHeight: Boolean = false,
        fontScale: Float = 1.0f,
        content: @Composable () -> Unit,
    ) {
        rule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale),
                LocalIsTwoPane provides isTwoPane,
                LocalCompactHeight provides compactHeight,
            ) {
                KlemoTheme {
                    Box(Modifier.fillMaxSize()) { content() }
                }
            }
        }
        rule.waitForIdle()
    }

    @Test
    @Config(qualifiers = "w420dp-h220dp-xxhdpi")
    fun iconPreview() {
        render {
            Row(
                Modifier.fillMaxSize().background(Color(0xFFF1F5F9)).padding(24.dp),
                horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(136.dp).clip(CircleShape)) {
                    Image(painterResource(R.drawable.ic_launcher_background), null, Modifier.fillMaxSize())
                    Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.fillMaxSize())
                }
                Box(Modifier.size(136.dp).clip(RoundedCornerShape(30.dp))) {
                    Image(painterResource(R.drawable.ic_launcher_background), null, Modifier.fillMaxSize())
                    Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.fillMaxSize())
                }
            }
        }
        rule.onRoot().captureRoboImage(shotFile("icon_preview"))
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp-xxhdpi")
    fun childHomeDoorsPhone() {
        render {
            ChildHomeScreen(sampleChild, {}, {}, {}, {}, {}, {})
        }
        rule.onRoot().captureRoboImage(shotFile("child_home_doors_phone"))
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp-xxhdpi")
    fun childHomeHousePhone() {
        render {
            ChildHomeScreen(sampleChild.copy(space = ChildSpace.HOUSE), {}, {}, {}, {}, {}, {})
        }
        rule.onRoot().captureRoboImage(shotFile("child_home_house_phone"))
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp-xxhdpi")
    fun roomBookPhone() {
        render {
            RoomBookScreen(
                theme = ThemeId.ANIMAUX,
                state = sampleChild.copy(openRoom = ThemeId.ANIMAUX, roomIndex = 1), // morse (e muet !)
                onBack = {},
                onPrev = {},
                onNext = {},
                onSpeakWord = {},
                onRepeat = {},
            )
        }
        rule.onRoot().captureRoboImage(shotFile("room_book_phone"))
    }

    @Test
    @Config(qualifiers = "w760dp-h360dp-land-xxhdpi")
    fun childHomeLandscapePhone() {
        render(isTwoPane = true, compactHeight = true) {
            ChildHomeScreen(sampleChild, {}, {}, {}, {}, {}, {})
        }
        rule.onRoot().captureRoboImage(shotFile("child_home_landscape_phone"))
    }

    @Test
    @Config(qualifiers = "w1280dp-h800dp-land-xhdpi")
    fun childHomeTablet() {
        render(isTwoPane = true, compactHeight = false) {
            ChildHomeScreen(sampleChild.copy(space = ChildSpace.HOUSE), {}, {}, {}, {}, {}, {})
        }
        rule.onRoot().captureRoboImage(shotFile("child_home_tablet"))
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp-xxhdpi")
    fun parentGatePhone() {
        render {
            ChildHomeScreen(sampleChild, {}, {}, {}, {}, {}, {})
            ParentGateDialog(ParentGate.questions.first(), {}, {})
        }
        rule.onRoot().captureRoboImage(shotFile("parent_gate_phone"))
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp-xxhdpi")
    fun parentAreaPhone() {
        render {
            ParentAreaContent(sampleParent, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {})
        }
        rule.onRoot().captureRoboImage(shotFile("parent_area_phone"))
    }

    @Test
    @Config(qualifiers = "w360dp-h760dp-xxhdpi")
    fun parentAreaLargeFont() {
        render(fontScale = 1.6f) {
            ParentAreaContent(sampleParent, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {})
        }
        rule.onRoot().captureRoboImage(shotFile("parent_area_large_font"))
    }
}
