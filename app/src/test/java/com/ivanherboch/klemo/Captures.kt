package com.ivanherboch.klemo

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.ivanherboch.klemo.content.Moment
import com.ivanherboch.klemo.ui.KlemoTheme
import com.ivanherboch.klemo.ui.LocalCompactHeight
import com.ivanherboch.klemo.ui.LocalIsTablet
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.LocalLeftHanded
import com.ivanherboch.klemo.ui.LocalOutside
import com.ivanherboch.klemo.ui.Outside
import java.io.File
import org.junit.Assert.assertTrue

/** Écrans de référence des captures. */
internal enum class Device(val twoPane: Boolean = false, val compact: Boolean = false, val tablet: Boolean = false) {
    PHONE, LANDSCAPE(twoPane = true, compact = true), TABLET(twoPane = true, tablet = true), TABLET_PORT(tablet = true)
}

internal const val PHONE = "w360dp-h760dp-xxhdpi"
internal const val SMALL = "w320dp-h600dp-xhdpi"
internal const val LANDSCAPE = "w760dp-h360dp-land-xxhdpi"
internal const val TABLET = "w1400dp-h876dp-land-xhdpi"
internal const val TABLET_PORT = "w876dp-h1400dp-port-xhdpi"

/** Affiche [content], puis [capture]. */
internal fun ComposeContentTestRule.shoot(name: String, device: Device, leftHanded: Boolean = false, content: @Composable () -> Unit) {
    prepare(device, leftHanded, content)
    capture(name)
}

internal fun ComposeContentTestRule.prepare(device: Device, leftHanded: Boolean = false, content: @Composable () -> Unit) = setContent {
    CompositionLocalProvider(
        LocalIsTwoPane provides device.twoPane,
        LocalCompactHeight provides device.compact,
        LocalIsTablet provides device.tablet,
        LocalLeftHanded provides leftHanded,
        // Toute l'année, les jeux de la flèche verte se photographient au printemps.
        LocalOutside provides Outside(Moment.SPRING),
    ) { KlemoTheme(content = content) }
}

/** Dossier où garder les images. Sans lui, un écran est seulement dessiné : fabriquer 540 images que personne ne regarde prenait l'essentiel du temps des tests. */
private val shotDir: File? = System.getenv("SHOT_DIR")?.takeIf { it.isNotBlank() }?.let { File(it).apply { mkdirs() } }

/** L'image de contrôle est huit fois plus petite que l'écran : tout y est composé, placé et dessiné, pour trente fois moins de temps. */
private const val SHRINK = 8

/** Dessine l'écran et vérifie qu'il n'est pas vide ; avec `SHOT_DIR=dossier`, l'enregistre en taille réelle pour le comparer à une version précédente. */
internal fun ComposeContentTestRule.capture(name: String, window: SemanticsNodeInteraction = onRoot()) {
    waitForIdle()
    if (shotDir != null) {
        window.captureRoboImage(File(shotDir, "$name.png"))
        return
    }
    // Un menu ou une question s'ouvre dans sa propre fenêtre, par-dessus l'écran.
    for (window in onAllNodes(isRoot()).fetchSemanticsNodes()) assertTrue("$name : écran vide", (window.root as ViewRootForTest).view.showsSomething())
}

private fun View.showsSomething(): Boolean {
    val image = Bitmap.createBitmap(width / SHRINK, height / SHRINK, Bitmap.Config.ARGB_8888)
    draw(Canvas(image).apply { scale(1f / SHRINK, 1f / SHRINK) })
    val pixels = IntArray(image.width * image.height).also { image.getPixels(it, 0, image.width, 0, 0, image.width, image.height) }
    image.recycle()
    return pixels.any { it != pixels[0] }
}
