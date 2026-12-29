package com.ivanherboch.klemo

import android.graphics.Bitmap
import android.graphics.Canvas
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ivanherboch.klemo.feature.home.HeroLayout
import com.ivanherboch.klemo.ui.HeroPlayButton
import com.ivanherboch.klemo.ui.PLUSH_FRAMES
import com.ivanherboch.klemo.ui.PLUSH_FULL
import com.ivanherboch.klemo.ui.PLUSH_WINDS
import com.ivanherboch.klemo.ui.Renders
import com.ivanherboch.klemo.ui.plushMotion
import kotlin.math.abs
import kotlin.math.roundToInt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** La flèche verte en peluche : son pelage vit, et elle ne s'enfonce que sous le doigt. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = PHONE)
class FlecheEnPelucheTest {
    @get:Rule val rule = createComposeRule()

    private var played = 0
    private val arrow get() = rule.onNodeWithContentDescription("Jouer tout de suite avec Léo")

    private fun show(animations: Boolean = true) {
        val context = ApplicationProvider.getApplicationContext<KlemoApp>()
        Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, if (animations) 1f else 0f)
        rule.mainClock.autoAdvance = false
        rule.prepare(Device.PHONE) { Box(Modifier.background(Color(0xFFCFE7FA)).padding(48.dp)) { HeroPlayButton(200.dp, onClick = { played++ }) } }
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

    private infix fun IntArray.widerThan(other: IntArray): Boolean = wide() > 1.06 * other.wide()

    @Test
    fun itSinksThenSpringsBack() {
        val depths = (0..plushMotion.endMs.toInt()).map { plushMotion.depth(it.toFloat()) }
        val held = plushMotion.heldMs.toInt()
        assertEquals(0f, depths.first(), 0f)
        assertTrue("il descend tout de suite, sans se gonfler d'abord", depths.take(held).min() >= 0f)
        assertTrue("et il est au fond en un instant", depths[120] > 0.9f)
        assertTrue("il s'écrase un peu trop, puis se cale", depths.take(held).max() in 1.02f..1.2f)
        assertEquals("il reste au fond", 1f, depths[held], 0.03f)
        assertTrue("il remonte plus haut que son repos", depths.drop(held).min() in -0.4f..-0.15f)
        assertEquals("puis se calme", 0f, depths.last(), 0f)
        assertTrue("jamais d'à-coup", depths.zipWithNext().all { (a, b) -> abs(b - a) < 0.02f })
    }

    /** Agrandie, une image devient floue : sur le téléphone le plus fin comme sur la tablette, la flèche au repos ne l'est jamais. */
    @Test
    fun itIsNeverBlurredByStretching() {
        val phones = listOf(360 to 3f, 411 to 2.625f, 384 to 3.75f, 411 to 3.5f)
        val shown = phones.map { (width, density) -> HeroLayout(width.dp, 700.dp).button.value * density } + HeroLayout(1400.dp, 876.dp).button.value * 2f
        for (picture in listOf(PLUSH_FRAMES.first()) + PLUSH_WINDS) assertTrue(Renders[picture].width >= (PLUSH_FULL * shown.max()).roundToInt())
    }

    @Test
    fun itsPicturesFollowOneAnother() {
        val moments = plushMotion.moments
        assertEquals("une image par instant", PLUSH_FRAMES.size, moments.size)
        assertEquals(moments.sorted().distinct(), moments)
        assertTrue(moments.first() == 0 && moments.last() < plushMotion.endMs)
        for (frame in moments.indices) {
            val from = moments[frame].toFloat()
            val to = moments.getOrNull(frame + 1)?.toFloat() ?: plushMotion.endMs
            val shares = (0..20).map { plushMotion.share(frame, from + (to - from) * it / 20) }
            assertEquals("l'image $frame", 0f, shares.first(), 0.01f)
            assertEquals("puis la suivante", 1f, shares.last(), 0.01f)
            assertTrue("sans revenir en arrière : $shares", shares.zipWithNext().all { (a, b) -> b >= a - 0.02f })
        }
    }

    /** L'enfant relâche et rappuie aussitôt : le pouf redescend d'où il est. */
    @Test
    fun aFingerThatComesBackCatchesItOnItsWay() {
        for (depth in listOf(0f, 0.3f, 0.8f)) assertEquals(depth, plushMotion.depth(plushMotion.sinkingAt(depth)), 0.03f)
    }

    @Test
    fun itsFurSwaysButItNeverPressesItself() {
        show()
        val still = picture()
        assertTrue("la brise passe dans les poils", after(BREEZE_MS) hairs still > 4.0)
        repeat(25) { assertEquals("sans doigt, le pouf ne s'enfonce pas", 1.0, after(BREEZE_MS / 3).wide() / still.wide(), 0.015) }
        assertEquals(0, played)
    }

    /** Deux images qui se mêlent font toujours une image : ni éclair blanc, ni hachures, ni trou. */
    @Test
    fun itNeverFlashes() {
        show()
        val glare = { image: IntArray -> image.count { red(it) > 252 && green(it) > 252 && blue(it) > 252 } }
        val light = { image: IntArray -> image.sumOf { green(it).toDouble() } / image.size }
        val still = picture()
        fun watch(what: String, ms: Float) = repeat((ms / 48).toInt()) {
            val image = after(48L)
            assertTrue("pas d'éclair $what après ${48 * (it + 1)} ms : ${glare(image)} points blancs", glare(image) < glare(still) + 200)
            assertEquals("ni trop clair ni trop sombre $what après ${48 * (it + 1)} ms", 1.0, light(image) / light(still), 0.05)
        }
        watch("sous la brise", 1_900f)
        arrow.performTouchInput { down(center) }
        watch("sous le doigt", plushMotion.heldMs)
        arrow.performTouchInput { up() }
        watch("quand il remonte", plushMotion.endMs - plushMotion.heldMs)
    }

    @Test
    fun itStaysDownUnderTheFinger() {
        show()
        val still = picture()
        arrow.performTouchInput { down(center) }
        repeat(2) { assertTrue("au fond tant que le doigt est posé", after(1_500L) widerThan still) }
        assertEquals(0, played)
        arrow.performTouchInput { up() }
        rule.mainClock.advanceTimeByFrame()
        assertEquals("le pouf remonte d'abord", 0, played)
        assertEquals("puis il a repris sa place", 1.0, after(plushMotion.endMs.toLong()).wide() / still.wide(), 0.015)
        assertEquals("et le jeu s'est ouvert", 1, played)
    }

    /** L'enfant tape vite, et souvent plusieurs fois : il voit quand même le pouf s'écraser à fond, et le jeu s'ouvre une seule fois, sans tarder. */
    @Test
    fun aQuickTapShowsThePressBeforeTheGame() {
        show()
        val still = picture()
        arrow.performClick()
        assertTrue("il s'écrase", after(BOTTOM_MS) widerThan still)
        arrow.performClick()
        assertTrue("et reste au fond le temps d'être vu", after(BOTTOM_MS) widerThan still)
        assertEquals("le jeu attend", 0, played)
        arrow.performClick()
        assertEquals("il remonte", 1.0, after(OPENS_MS - 2 * BOTTOM_MS).wide() / still.wide(), 0.04)
        assertEquals("le jeu s'ouvre une fois", 1, played)
        rule.mainClock.advanceTimeBy(4 * plushMotion.endMs.toLong())
        assertEquals("et une seule", 1, played)
    }

    @Test
    fun withoutAnimationsNothingMovesByItself() {
        show(animations = false)
        val still = picture()
        assertEquals(0.0, after(5_000L) hairs still, 0.0)
        arrow.performTouchInput { down(center) }
        assertTrue("sous le doigt, elle s'enfonce quand même", after(500L) widerThan still)
        arrow.performTouchInput { up() }
        assertTrue("et on a le temps de le voir", after(BOTTOM_MS) widerThan still)
        assertEquals(0, played)
        assertEquals("avant qu'elle remonte", 0.0, after(OPENS_MS) hairs still, 0.0)
        assertEquals("et que le jeu s'ouvre", 1, played)
    }

    private companion object {
        const val SIDE = 800
        const val ARRIVED_MS = 700L
        const val BREEZE_MS = 900L

        /** Après la touche : le pouf est au fond, puis le jeu est ouvert. */
        const val BOTTOM_MS = 160L
        const val OPENS_MS = 620L
    }
}
