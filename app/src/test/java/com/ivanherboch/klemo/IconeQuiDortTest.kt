package com.ivanherboch.klemo

import android.app.AlarmManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ivanherboch.klemo.content.PlayRule
import com.ivanherboch.klemo.content.PlayTime
import com.ivanherboch.klemo.data.SettingsRepository
import com.ivanherboch.klemo.feature.rest.IconFace
import com.ivanherboch.klemo.feature.rest.LauncherIcon
import java.time.ZoneId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

private const val START = 1_700_000_000_000L
private const val MINUTE = 60_000L

/** Quand Léo dort, l'icône de Klémo dort aussi ; elle ne change jamais sous les yeux de l'enfant, ni aux dépens d'un jeu. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class IconeQuiDortTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val settings = S1FakeSettings()
    private val rule = PlayRule(playMinutes = 15, restMinutes = 60)
    private val zone = ZoneId.of("Europe/Paris")

    private fun TestScope.icon() = LauncherIcon(context, S1FakeProfiles(), settings, backgroundScope, { START + testScheduler.currentTime }, zone)

    private fun leoSleeps() {
        settings.playTimes[1L] = PlayTime().resting(START, rule, zone)
    }

    private fun TestScope.leave(icon: LauncherIcon) {
        icon.onLeft()
        advanceTimeBy(LauncherIcon.SETTLE_MS + 1L)
    }

    /** Les icônes que montre le téléphone : toujours une, et une seule. */
    private fun launchable() = IconFace.entries.filter {
        val state = context.packageManager.getComponentEnabledSetting(ComponentName(context.packageName, it.entry))
        if (state == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT) it == IconFace.AWAKE else state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
    }

    private fun alarms() = shadowOf(context.getSystemService(AlarmManager::class.java)).scheduledAlarms.map { it.triggerAtMs }

    @Test
    fun theIconFallsAsleepOnceTheChildHasLeft() = runTest {
        settings.setPlayRule(rule)
        val icon = icon()
        icon.onShown()
        leoSleeps()
        icon.follow()
        assertEquals("jamais sous ses yeux", listOf(IconFace.AWAKE), launchable())

        leave(icon)
        assertEquals(listOf(IconFace.ASLEEP), launchable())
        assertEquals("elle se réveillera avec Léo", listOf(START + 60 * MINUTE), alarms())

        // L'alarme, sans que personne n'ouvre Klémo.
        advanceTimeBy(60 * MINUTE)
        icon.follow()
        assertEquals(listOf(IconFace.AWAKE), launchable())
        assertTrue(alarms().isEmpty())
    }

    @Test
    fun aGameLeftOpenIsNotClosedForAnIcon() = runTest {
        settings.setPlayRule(rule)
        leoSleeps()
        val icon = icon()
        leave(icon)
        assertEquals(listOf(IconFace.ASLEEP), launchable())

        // Les parents laissent rejouer ; l'enfant pose le téléphone au milieu d'un jeu.
        icon.onShown()
        settings.playTimes[1L] = PlayTime()
        icon.busy = true
        val left = START + testScheduler.currentTime
        leave(icon)
        assertEquals("le jeu reste ouvert", listOf(IconFace.ASLEEP), launchable())
        assertEquals(listOf(left + LauncherIcon.SETTLE_MS + LauncherIcon.LATER_MS), alarms())

        advanceTimeBy(LauncherIcon.LATER_MS)
        icon.onShown()
        icon.follow()
        assertEquals("il est revenu jouer", listOf(IconFace.ASLEEP), launchable())

        icon.busy = false
        leave(icon)
        assertEquals(listOf(IconFace.AWAKE), launchable())
    }

    @Test
    fun comingBackAtOnceChangesNothing() = runTest {
        settings.setPlayRule(rule)
        leoSleeps()
        val icon = icon()
        icon.onLeft()
        advanceTimeBy(LauncherIcon.SETTLE_MS / 2)
        icon.onShown()
        advanceTimeBy(LauncherIcon.SETTLE_MS)
        assertEquals(listOf(IconFace.AWAKE), launchable())
    }

    /** L'enfant rouvre Klémo pendant que l'icône lit les réglages : l'échange fermerait l'application devant lui. */
    @Test
    fun comingBackDuringTheChangeStopsIt() = runTest {
        settings.setPlayRule(rule)
        leoSleeps()
        lateinit var icon: LauncherIcon
        val slow = object : SettingsRepository by settings {
            override suspend fun playTime(profileId: Long): PlayTime = this@IconeQuiDortTest.settings.playTime(profileId).also { icon.onShown() }
        }
        icon = LauncherIcon(context, S1FakeProfiles(), slow, backgroundScope, { START + testScheduler.currentTime }, zone)
        leave(icon)
        assertEquals(listOf(IconFace.AWAKE), launchable())
    }

    @Test
    fun parentsCanKeepTheUsualIcon() = runTest {
        settings.setPlayRule(rule)
        leoSleeps()
        val icon = icon()
        leave(icon)
        assertEquals(listOf(IconFace.ASLEEP), launchable())
        settings.setIconSleeps(false)
        leave(icon)
        assertEquals(listOf(IconFace.AWAKE), launchable())
        assertTrue(alarms().isEmpty())
    }

    /** Sur un Pixel, le raccourci disparaîtrait à chaque pause : l'icône n'y change que si les parents le demandent. */
    @Test
    fun homesThatDropShortcutsAreLeftAlone() = runTest {
        settings.setPlayRule(rule)
        leoSleeps()
        val icon = icon()
        assertFalse(icon.homeDropsIcons())
        homeIs("com.google.android.apps.nexuslauncher")
        assertTrue(icon.homeDropsIcons())
        leave(icon)
        assertEquals(listOf(IconFace.AWAKE), launchable())
        settings.setIconSleeps(true)
        leave(icon)
        assertEquals(listOf(IconFace.ASLEEP), launchable())
    }

    private fun homeIs(launcher: String) {
        val info = ResolveInfo().apply { activityInfo = ActivityInfo().apply { packageName = launcher; name = "$launcher.Home" } }
        @Suppress("DEPRECATION")
        shadowOf(context.packageManager).addResolveInfoForIntent(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), info)
    }

    /** Le raccourci posé avant la 0.26.0 vise `MainActivity` : ce nom doit rester celui de l'icône habituelle, et les deux ouvrir Klémo. */
    @Test
    fun theShortcutOfTheFamiliesStillWorks() {
        val packages = context.packageManager
        val main = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(context.packageName)
        assertEquals(listOf("com.ivanherboch.klemo.MainActivity"), packages.queryIntentActivities(main, 0).map { it.activityInfo.name })
        val all = IconFace.entries.map { packages.getActivityInfo(ComponentName(context.packageName, it.entry), PackageManager.MATCH_DISABLED_COMPONENTS) }
        assertEquals(setOf(KlemoActivity::class.java.name), all.map { it.targetActivity }.toSet())
        assertEquals(listOf("Klémo", "Klémo dort"), all.map { it.loadLabel(packages).toString() })
        assertEquals("deux dessins différents", 2, all.map { it.iconResource }.toSet().size)
    }

    @Test
    fun withoutAnyChildTheIconIsAwake() = runTest {
        val icon = icon()
        leave(icon)
        assertEquals(listOf(IconFace.AWAKE), launchable())
        assertNull(settings.playTimes[1L])
    }
}

/** Les deux icônes côte à côte, rondes, carrées et toutes petites, puis en une seule couleur (icônes thématiques). */
@RunWith(AndroidJUnit4::class)
class IconeQuiDortScreenshotsTest {
    @get:Rule
    val rule = createComposeRule()

    /** Les masques ne montrent que 72 des 108 unités du dessin. */
    @Composable
    private fun Icon(size: Dp, shape: Shape, vararg layers: Int, paper: Color = Color.Transparent) = Box(Modifier.size(size).clip(shape).background(paper)) {
        for (layer in layers) Image(painterResource(layer), null, Modifier.fillMaxSize().graphicsLayer(scaleX = 1.5f, scaleY = 1.5f))
    }

    @Test
    @Config(qualifiers = "w760dp-h200dp-land-xxhdpi")
    fun bothIcons() = rule.shoot("icon_asleep_preview", Device.PHONE) {
        Row(Modifier.fillMaxSize().background(Color(0xFFE9E4F2)).padding(20.dp), Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
            for ((size, shape) in listOf(112.dp to CircleShape, 112.dp to RoundedCornerShape(32.dp), 48.dp to RoundedCornerShape(14.dp))) {
                Icon(size, shape, R.drawable.ic_launcher_background, R.drawable.ic_launcher_foreground)
                Icon(size, shape, R.drawable.ic_launcher_asleep_background, R.drawable.ic_launcher_asleep_foreground)
            }
        }
    }

    @Test
    @Config(qualifiers = "w320dp-h160dp-land-xxhdpi")
    fun themedIcons() = rule.shoot("icon_asleep_themed", Device.PHONE) {
        Row(Modifier.fillMaxSize().background(Color(0xFFE9E4F2)).padding(20.dp), Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
            Icon(112.dp, CircleShape, R.drawable.ic_launcher_monochrome, paper = Color(0xFF3B4664))
            Icon(112.dp, CircleShape, R.drawable.ic_launcher_asleep_monochrome, paper = Color(0xFF3B4664))
        }
    }
}
