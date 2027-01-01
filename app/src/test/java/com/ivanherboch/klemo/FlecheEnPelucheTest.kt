package com.ivanherboch.klemo

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.VibrationEffect.Composition.PRIMITIVE_LOW_TICK
import android.os.VibrationEffect.Composition.PRIMITIVE_THUD
import android.os.Vibrator
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.click
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ivanherboch.klemo.feature.home.HeroLayout
import com.ivanherboch.klemo.ui.Feedback
import com.ivanherboch.klemo.ui.HeroPlayButton
import com.ivanherboch.klemo.ui.LEO_FEET
import com.ivanherboch.klemo.ui.LocalFeedback
import com.ivanherboch.klemo.ui.PHONE_HELD
import com.ivanherboch.klemo.ui.PLUSH_FULL
import com.ivanherboch.klemo.ui.PLUSH_PICTURE
import com.ivanherboch.klemo.ui.PlushNet
import com.ivanherboch.klemo.ui.Pull
import com.ivanherboch.klemo.ui.Renders
import com.ivanherboch.klemo.ui.WaterBed
import com.ivanherboch.klemo.ui.plushShape
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.SensorEventBuilder
import org.robolectric.shadows.ShadowSensor
import org.robolectric.shadows.ShadowVibrator

/** La flèche verte en peluche, remplie d'eau : elle ne bouge que sous le doigt, ou quand on penche l'appareil. L'eau elle-même est dans [EauDuPoufTest]. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = PHONE)
class FlecheEnPelucheTest {
    @get:Rule val rule = createComposeRule()

    private var played = 0
    private val arrow get() = rule.onNodeWithContentDescription("Jouer tout de suite avec Léo")

    private val sensors get() = shadowOf(ApplicationProvider.getApplicationContext<Context>().getSystemService(Context.SENSOR_SERVICE) as SensorManager)
    private val gravity = ShadowSensor.newInstance(Sensor.TYPE_ACCELEROMETER)
    private var measured = 1_000_000_000L
    private val motor = shadowOf(ApplicationProvider.getApplicationContext<Context>().getSystemService(Vibrator::class.java))
    private val feedback = Feedback(ApplicationProvider.getApplicationContext())
    private val felt = mutableListOf<Pair<Int, Float>>()
    private val life = object : LifecycleOwner {
        override val lifecycle = LifecycleRegistry(this)
    }

    /** Le geste, puis le temps que l'écran l'apprenne. */
    private fun touch(gesture: TouchInjectionScope.() -> Unit) {
        arrow.performTouchInput(gesture)
        rule.waitForIdle()
    }

    /** L'appareil est tenu comme d'habitude, puis penché de [side] vers la droite pendant [ms]. */
    private fun hold(side: Float, ms: Long) = repeat((ms / 16).toInt()) {
        measured += 16_000_000L
        val event = SensorEventBuilder.newBuilder().setSensor(gravity).setTimestamp(measured).setValues(floatArrayOf(-9.81f * side, 6.436f, 7.404f)).build()
        rule.runOnUiThread { sensors.sendSensorEventToListeners(event) }
        rule.mainClock.advanceTimeBy(16L)
        feel()
    }

    private fun show(animations: Boolean = true) {
        val context = ApplicationProvider.getApplicationContext<KlemoApp>()
        Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, if (animations) 1f else 0f)
        sensors.addSensor(gravity)
        rule.runOnUiThread { life.lifecycle.currentState = Lifecycle.State.RESUMED }
        rule.mainClock.autoAdvance = false
        rule.prepare(Device.PHONE) {
            CompositionLocalProvider(LocalLifecycleOwner provides life, LocalFeedback provides feedback) {
                Box(Modifier.background(Color(0xFFCFE7FA)).padding(48.dp)) { HeroPlayButton(200.dp, onClick = { played++ }) }
            }
        }
        rule.mainClock.advanceTimeBy(ARRIVED_MS)
    }

    private fun after(ms: Long): IntArray {
        rule.mainClock.advanceTimeBy(ms)
        return picture()
    }

    private fun picture(): IntArray {
        val view = (rule.onAllNodes(isRoot()).fetchSemanticsNodes().first().root as ViewRootForTest).view
        val image = Bitmap.createBitmap(SIDE, SIDE, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { view.draw(Canvas(image)) }
        return IntArray(SIDE * SIDE).also { image.getPixels(it, 0, SIDE, 0, 0, SIDE, SIDE) }
    }

    private fun red(color: Int) = color shr 16 and 0xFF
    private fun green(color: Int) = color shr 8 and 0xFF
    private fun blue(color: Int) = color and 0xFF

    private fun isPouf(color: Int) = green(color) > 1.6f * red(color) || red(color) > 180 && red(color) >= blue(color)

    /** Ce qui a changé d'une image à l'autre sur le pouf, poil par poil : en moyenne, sur 255. */
    private infix fun IntArray.hairs(other: IntArray): Double = indices.filter { isPouf(other[it]) }.map { abs(green(this[it]) - green(other[it])) }.average()

    /** La largeur du pouf, vert et crème ; le ciel derrière lui et son ombre, bleutés, n'en sont pas. Il s'élargit quand il s'écrase. */
    private fun IntArray.wide(): Double = (0 until SIDE).count { x -> (0 until SIDE).count { y -> isPouf(this[y * SIDE + x]) } > 8 }.toDouble()

    /** Le haut du pouf, derrière. */
    private fun IntArray.back(): Int = (0 until SIDE).first { y -> (0 until SIDE).count { x -> isPouf(this[y * SIDE + x]) } > 8 }

    /** Le milieu du pouf, d'un bord à l'autre : il se déplace quand l'eau s'en va d'un côté. */
    private fun IntArray.middle(): Double = (0 until SIDE).filter { x -> (0 until SIDE).count { y -> isPouf(this[y * SIDE + x]) } > 8 }.average()

    private infix fun IntArray.widerThan(other: IntArray): Boolean = wide() > 1.06 * other.wide()

    /** Relève ce que le moteur vient de faire : le faux moteur ne garde que sa dernière vibration. */
    private fun feel() {
        motor.primitiveSegmentsInPrimitiveEffects.orEmpty().mapTo(felt) { it.id to it.scale }
        ShadowVibrator.reset()
        motor.setSupportedPrimitives(listOf(PRIMITIVE_THUD, PRIMITIVE_LOW_TICK))
    }

    /** Ce que la main sent pendant [act], puis pendant les [ms] suivantes : les touches du moteur, dans l'ordre, avec leur force. */
    private fun felt(ms: Long = 0L, act: () -> Unit): List<Pair<Int, Float>> {
        feel()
        felt.clear()
        act()
        feel()
        repeat((ms / 16).toInt()) {
            rule.mainClock.advanceTimeBy(16L)
            feel()
        }
        return felt.toList()
    }

    /** Un choc sourd quand il s'enfonce, un tout petit quand il remonte ; le doigt qui reste posé ne fait rien vibrer. */
    @Test
    fun itIsFeltUnderTheFinger() {
        feel()
        show()
        assertEquals("une fois, dès qu'il s'enfonce", listOf(PRIMITIVE_THUD to 0.7f), felt(500L) { touch { down(center) } })
        assertEquals("plus léger en remontant", listOf(PRIMITIVE_LOW_TICK to 0.4f), felt(BOTTOM_MS + 50L) { touch { up() } })
    }

    /** L'eau qui remue se sent aussi, toujours moins que l'appui, et jamais quand les parents ont coupé les vibrations. */
    @Test
    fun itsWaterIsFeltWhenItIsShaken() {
        feel()
        show()
        fun shake() = repeat(4) {
            hold(0.8f, 160)
            hold(-0.8f, 160)
        }
        assertEquals("immobile", emptyList<Any>(), felt { hold(0f, 1_000) })
        val shaken = felt { shake() }
        assertTrue("$shaken", shaken.size in 4..11 && shaken.all { (id, scale) -> id == PRIMITIVE_LOW_TICK && scale <= 0.5f })
        feedback.hapticsEnabled = false
        assertEquals("coupées", emptyList<Any>(), felt { shake() })
    }

    /** Agrandie, une image devient floue : sur le téléphone le plus fin comme sur la tablette, la flèche au repos ne l'est jamais. */
    @Test
    fun itIsNeverBlurredByStretching() {
        val phones = listOf(360 to 3f, 411 to 2.625f, 384 to 3.75f, 411 to 3.5f)
        val shown = phones.map { (width, density) -> HeroLayout(width.dp, 700.dp).button.value * density } + HeroLayout(1400.dp, 876.dp).button.value * 2f
        assertTrue(Renders[PLUSH_PICTURE].width >= (PLUSH_FULL * shown.max()).roundToInt())
    }

    /**
     * Le pouf est posé dans la pente, plus bas que les pieds de Léo : au-dessus, il n'y a plus d'herbe sous lui, et il flotterait devant les arbres. Il tient dans l'écran, et ne
     * couvre pas Léo.
     */
    @Test
    fun itLiesInTheGrassOnEveryScreen() {
        val screens = listOf(360 to 560, 411 to 640, 320 to 430, 840 to 270, 640 to 220, 828 to 1180, 1352 to 690, 1232 to 620, 700 to 690)
        for ((width, height) in screens) for (leftHanded in listOf(false, true)) {
            val at = HeroLayout(width.dp, height.dp)
            val name = "$width × $height${if (leftHanded) ", à gauche" else ""}"
            val feet = at.leoTop + at.leo * LEO_FEET
            val (left, right) = at.buttonLeft(leftHanded).let { it to it + at.button }
            val (back, front) = (at.buttonTop + at.button / 2).let { it - at.button * 0.4f to it + at.button * 0.4f }
            assertTrue("$name : il est devant Léo, pas derrière", front > feet + at.leo * 0.4f && back > at.leoTop + at.leo * 0.5f)
            assertTrue("$name : il dépasse", left >= 0.dp && right <= width.dp && front <= height.dp + 16.dp)
            val (leo, besideHim) = at.leoLeft(leftHanded).let { it to it + at.leo }
            assertTrue("$name : il couvre Léo", back > feet || left > besideHim - at.leo * 0.05f || right < leo + at.leo * 0.05f)
            assertTrue("$name : Léo dépasse", leo >= 0.dp && besideHim <= width.dp && at.leoTop >= -at.leo * 0.1f)
        }
    }

    /** Sans doigt, et l'appareil immobile, rien ne bouge : ni vent, ni respiration, ni bouton qui s'enfonce tout seul. */
    @Test
    fun withoutACauseNothingMoves() {
        show()
        hold(0f, 200L)
        val still = picture()
        repeat(10) {
            hold(0f, 700L)
            assertEquals(0.0, picture() hairs still, 0.0)
        }
        assertEquals(0, played)
    }

    /** Même secoué de toutes ses forces, le bord qui gonfle ne passe jamais par-dessus ce qui l'entoure : l'image s'y déchirerait en triangles. */
    @Test
    fun itsPictureNeverFoldsOverItself() {
        val shakes = mapOf<String, (Float) -> Pull>(
            "de côté" to { Pull.felt(15f * it, 6.4f, 7.4f, PHONE_HELD) },
            "de haut en bas" to { Pull.felt(0f, 6.4f + 15f * it, 7.4f, PHONE_HELD) },
            "vers soi" to { Pull.felt(0f, 6.4f, 7.4f + 15f * it, PHONE_HELD) },
            "dans tous les sens" to { Pull.felt(12f * it, 6.4f - 12f * it, 7.4f + 12f * it, PHONE_HELD) },
        )
        val folded = mutableListOf<String>()
        for ((way, pull) in shakes) for (rhythm in listOf(1.5f, 2.5f, 3.5f, 5f)) {
            val water = WaterBed()
            val net = PlushNet(plushShape, water)
            var tightest = 1f
            repeat(120) { frame ->
                if (frame == 60) water.touch(0.5f, 0.2f)
                water.flow(1f / 60, pull(sin(frame / 60f * rhythm * 2 * PI.toFloat())))
                net.follow(1f)
                tightest = minOf(tightest, net.tightest())
            }
            if (tightest <= 0f) folded += "$way à $rhythm : $tightest"
        }
        assertEquals("cases retournées", emptyList<String>(), folded)
    }

    /** La case la plus serrée du filet, par rapport à sa taille au repos. Moins que zéro : elle est retournée. */
    private fun PlushNet.tightest(): Float {
        val row = plushShape.mesh + 1
        var least = 1f
        for (y in 0 until row - 1) for (x in 0 until row - 1) {
            val (a, b, c) = Triple(2 * (y * row + x), 2 * (y * row + x + 1), 2 * ((y + 1) * row + x))
            val area = (points[b] - points[a]) * (points[c + 1] - points[a + 1]) - (points[b + 1] - points[a + 1]) * (points[c] - points[a])
            least = minOf(least, area * plushShape.mesh * plushShape.mesh)
        }
        return least
    }

    @Test
    fun itsWaterFollowsTheDevice() {
        show()
        hold(0f, 200L)
        val still = picture()
        hold(0.3f, 1_500L)
        val right = picture()
        assertTrue("l'eau va du côté qui descend", right.middle() > still.middle() + 10)
        hold(-0.3f, 3_000L)
        assertTrue("puis de l'autre", picture().middle() < still.middle() - 10)
        hold(0f, 5_000L)
        assertEquals("à plat, le pouf reprend sa forme", still.middle(), picture().middle(), 2.0)
        assertEquals("pencher n'est pas appuyer", 0, played)
    }

    /** Quand l'enfant n'est plus devant l'accueil, l'accéléromètre s'éteint. Et il ne s'allume pas du tout pour qui a coupé les animations. */
    @Test
    fun itOnlyListensWhileItIsSeen() {
        val listens = { sensors.listeners.any() }
        show()
        assertTrue(listens())
        rule.runOnUiThread { life.lifecycle.currentState = Lifecycle.State.STARTED }
        rule.mainClock.advanceTimeByFrame()
        assertFalse(listens())
        rule.runOnUiThread { life.lifecycle.currentState = Lifecycle.State.RESUMED }
        rule.mainClock.advanceTimeByFrame()
        assertTrue(listens())
    }

    @Test
    fun itSinksUnderTheFingerItself() {
        show()
        val spots = listOf(0.25f, 0.75f).map { x ->
            touch { down(Offset(width * x, height * 0.45f)) }
            val image = after(BOTTOM_MS)
            touch { cancel() }
            rule.mainClock.advanceTimeBy(CALM_MS)
            image
        }
        assertTrue("à droite, il ne s'enfonce pas comme à gauche", spots[0].middle() - spots[1].middle() > 10)
        assertEquals("un geste interrompu n'ouvre rien", 0, played)
    }

    /** L'eau change la lumière du pelage, mais sans éclair blanc, ni hachures, ni trou. */
    @Test
    fun itNeverFlashes() {
        show()
        val glare = { image: IntArray -> image.count { red(it) > 252 && green(it) > 252 && blue(it) > 252 } }
        val light = { image: IntArray -> image.sumOf { green(it).toDouble() } / image.size }
        val still = picture()
        fun watch(what: String, ms: Long, side: Float = 0f) = repeat((ms / 48).toInt()) {
            hold(side, 48L)
            val image = picture()
            assertTrue("pas d'éclair $what après ${48 * (it + 1)} ms : ${glare(image)} points blancs", glare(image) < glare(still) + 200)
            assertEquals("ni trop clair ni trop sombre $what après ${48 * (it + 1)} ms", 1.0, light(image) / light(still), 0.06)
        }
        watch("penché", 700L, side = 0.4f)
        watch("remis à plat", 700L)
        touch { down(center) }
        watch("sous le doigt", 400L)
        touch { up() }
        watch("quand il remonte", 900L)
    }

    /** L'eau que le doigt chasse va derrière : vu de biais, le pouf aurait l'air de gonfler. Il s'étale vers l'enfant, et s'abaisse quand on vise la flèche. */
    @Test
    fun itNeverSeemsToSwellUnderTheFinger() {
        show()
        val still = picture().back()
        for ((y, least) in listOf(0.5f to -0.02f, 0.4f to 0.01f)) {
            touch { down(Offset(width * 0.5f, height * y)) }
            val sunk = (after(BOTTOM_MS).back() - still) / SIDE.toFloat()
            assertTrue("touché à $y, son bord de derrière descend de $sunk", sunk > least)
            touch { cancel() }
            rule.mainClock.advanceTimeBy(CALM_MS)
        }
    }

    @Test
    fun itStaysDownUnderTheFinger() {
        show()
        val still = picture()
        touch { down(center) }
        repeat(2) { assertTrue("au fond tant que le doigt est posé", after(1_500L) widerThan still) }
        assertEquals(0, played)
        touch { up() }
        rule.mainClock.advanceTimeByFrame()
        assertEquals("le pouf remonte d'abord", 0, played)
        assertEquals("puis il a repris sa place", 1.0, after(CALM_MS).wide() / still.wide(), 0.01)
        assertEquals("et le jeu s'est ouvert", 1, played)
    }

    /** L'enfant tape vite, et souvent plusieurs fois : il voit quand même le pouf s'écraser à fond, et le jeu s'ouvre une seule fois, sans tarder. */
    @Test
    fun aQuickTapShowsThePressBeforeTheGame() {
        show()
        val still = picture()
        touch { click() }
        assertTrue("il s'écrase", after(BOTTOM_MS) widerThan still)
        touch { click() }
        assertTrue("et reste au fond le temps d'être vu", after(BOTTOM_MS) widerThan still)
        assertEquals("le jeu attend", 0, played)
        touch { click() }
        assertFalse("il remonte", after(OPENS_MS - 2 * BOTTOM_MS) widerThan still)
        assertEquals("le jeu s'ouvre une fois", 1, played)
        rule.mainClock.advanceTimeBy(CALM_MS)
        assertEquals("et une seule", 1, played)
    }

    @Test
    fun withoutAnimationsNothingMovesByItself() {
        show(animations = false)
        assertFalse("l'accéléromètre reste éteint", sensors.listeners.any())
        val still = picture()
        assertEquals(0.0, after(5_000L) hairs still, 0.0)
        touch { down(center) }
        assertTrue("sous le doigt, elle s'enfonce quand même", after(500L) widerThan still)
        touch { up() }
        assertTrue("et on a le temps de le voir", after(BOTTOM_MS) widerThan still)
        assertEquals(0, played)
        assertEquals("avant qu'elle remonte", 0.0, after(OPENS_MS) hairs still, 0.0)
        assertEquals("et que le jeu s'ouvre", 1, played)
    }

    private companion object {
        const val SIDE = 800
        const val ARRIVED_MS = 700L

        /** Le temps que l'eau se calme. */
        const val CALM_MS = 4_000L

        /** Après la touche : le pouf est au fond, puis le jeu est ouvert. */
        const val BOTTOM_MS = 160L
        const val OPENS_MS = 620L
    }
}
