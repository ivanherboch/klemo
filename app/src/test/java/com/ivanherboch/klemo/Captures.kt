package com.ivanherboch.klemo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.ivanherboch.klemo.ui.KlemoTheme
import com.ivanherboch.klemo.ui.LocalCompactHeight
import com.ivanherboch.klemo.ui.LocalIsTablet
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import java.io.File

/** Écrans de référence des captures. */
internal enum class Device(val twoPane: Boolean = false, val compact: Boolean = false, val tablet: Boolean = false) {
    PHONE, LANDSCAPE(twoPane = true, compact = true), TABLET(twoPane = true, tablet = true), TABLET_PORT(tablet = true)
}

internal const val PHONE = "w360dp-h760dp-xxhdpi"
internal const val SMALL = "w320dp-h600dp-xhdpi"
internal const val LANDSCAPE = "w760dp-h360dp-land-xxhdpi"
internal const val TABLET = "w1400dp-h876dp-land-xhdpi"
internal const val TABLET_PORT = "w876dp-h1400dp-port-xhdpi"

/** Enregistre [content] dans `SHOT_DIR`, ou à défaut dans `build/screenshots`. */
internal fun ComposeContentTestRule.shoot(name: String, device: Device, content: @Composable () -> Unit) {
    prepare(device, content)
    capture(name)
}

internal fun ComposeContentTestRule.prepare(device: Device, content: @Composable () -> Unit) = setContent {
    CompositionLocalProvider(
        LocalIsTwoPane provides device.twoPane,
        LocalCompactHeight provides device.compact,
        LocalIsTablet provides device.tablet,
    ) { KlemoTheme(content = content) }
}

internal fun ComposeContentTestRule.capture(name: String) {
    waitForIdle()
    val dir = System.getenv("SHOT_DIR")?.takeIf { it.isNotBlank() }?.let(::File) ?: File("build/screenshots")
    dir.mkdirs()
    onRoot().captureRoboImage(File(dir, "$name.png"))
}
