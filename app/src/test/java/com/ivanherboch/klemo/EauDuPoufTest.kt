package com.ivanherboch.klemo

import com.ivanherboch.klemo.ui.BED_RADIUS
import com.ivanherboch.klemo.ui.Balance
import com.ivanherboch.klemo.ui.EARTH
import com.ivanherboch.klemo.ui.Pull
import com.ivanherboch.klemo.ui.WaterBed
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** L'eau de la flèche en peluche obéit à la physique : c'est ce qui la rend naturelle. */
class EauDuPoufTest {
    private val water = WaterBed()
    private val spots = (0 until 12).flatMap { ring -> (0 until 24).map { turn -> (ring + 0.5f) / 12 * BED_RADIUS to turn * PI.toFloat() / 12 } }

    private fun flow(seconds: Float, pull: Pull = Pull.LEVEL, frame: Float = 1f / 60, then: () -> Unit = {}) = repeat((seconds / frame).toInt()) {
        water.flow(frame, pull)
        then()
    }

    /** Ce que l'eau a gagné en volume, en hauteur moyenne sur tout le pouf. */
    private fun swelling(): Float = spots.map { (r, turn) -> water.heightAt(r * cos(turn), r * sin(turn)) * r }.sum() / spots.map { it.first }.sum()
    private fun highest(): Float = spots.maxOf { (r, turn) -> abs(water.heightAt(r * cos(turn), r * sin(turn))) }
    private val right get() = water.heightAt(0.9f, 0f)
    private val left get() = water.heightAt(-0.9f, 0f)

    private fun tilted(degrees: Double) = (degrees * PI / 180).let { Pull((EARTH * sin(it)).toFloat(), 0f, (EARTH * cos(it)).toFloat()) }

    @Test
    fun itNeverGainsNorLosesWater() {
        water.touch(0.3f, -0.2f)
        flow(0.3f) { assertEquals(0f, swelling(), 0.004f) }
        water.letGo()
        flow(1f, tilted(20.0)) { assertEquals(0f, swelling(), 0.004f) }
    }

    @Test
    fun itRunsToTheLowSideThenComesBack() {
        flow(4f, tilted(15.0))
        assertTrue("elle monte du côté bas : $right", right in 0.08f..0.30f)
        assertEquals("et descend d'autant de l'autre", -right, left, 0.01f)
        assertFalse("tant qu'elle penche, elle peut encore revenir : on ne la fige pas", water.isCalm)
        flow(4f, Pull(0f, EARTH * 0.25f, EARTH))
        assertTrue("vers le haut du dessin aussi", water.heightAt(0f, 0.9f) > 0.08f && water.heightAt(0f, -0.9f) < -0.08f)
        flow(6f)
        assertTrue("à plat, elle redevient plate : ${highest()}", highest() < 0.004f)
        assertTrue("et on peut cesser de la dessiner", water.isCalm)
    }

    /** Une cuve de cette taille a sa propre cadence : l'eau y va et vient en huit dixièmes de seconde. */
    @Test
    fun itSwaysAtTheRhythmOfWater() {
        flow(4f, tilted(10.0))
        val crossings = mutableListOf<Int>()
        var before = right
        var frame = 0
        flow(3f) {
            if (before * right < 0f) crossings += frame
            before = right
            frame++
        }
        val period = 2f * (crossings[2] - crossings[0]) / 2 / 60
        assertTrue("un va-et-vient dure $period s", period in 0.7f..0.95f)
    }

    @Test
    fun eachWaveIsSmallerThanTheLast() {
        water.touch(0f, 0f)
        flow(0.3f)
        water.letGo()
        val waves = List(5) {
            var most = 0f
            flow(0.8f) { most = maxOf(most, highest()) }
            most
        }
        assertTrue("$waves", waves.zipWithNext().all { (a, b) -> b < 0.6f * a })
        assertTrue("en quatre secondes, elle est calme", water.isCalm)
    }

    @Test
    fun theFingerPushesItAsideAndStays() {
        water.touch(0f, 0f)
        flow(0.12f)
        assertTrue("il est au fond tout de suite : ${water.heightAt(0f, 0f)}", water.heightAt(0f, 0f) < -0.2f)
        assertTrue("et le bord se gonfle", right > 0.05f && left > 0.05f)
        flow(3f)
        assertTrue("il ne remonte pas tant que le doigt est posé", water.heightAt(0f, 0f) < -0.2f)
        assertTrue("et l'eau finit par s'arrêter", water.isCalm)
    }

    @Test
    fun itSinksWhereTheFingerIs() {
        water.touch(-0.7f, 0f)
        flow(0.15f)
        assertTrue(water.heightAt(-0.7f, 0f) < -0.15f && water.heightAt(0.7f, 0f) > -0.02f)
    }

    /** L'enfant relâche et rappuie aussitôt : le doigt rattrape la toile, sans à-coup. */
    @Test
    fun aFingerThatComesBackDoesNotJolt() {
        var before = 0f
        val steady = {
            assertTrue("jamais d'à-coup", abs(water.heightAt(0f, 0f) - before) < 0.14f)
            before = water.heightAt(0f, 0f)
        }
        repeat(4) {
            water.touch(0f, 0f)
            flow(0.1f, then = steady)
            water.letGo()
            flow(0.1f, then = steady)
        }
    }

    @Test
    fun itMovesTheSameOnEveryScreen() {
        val heights = listOf(1f / 60, 1f / 120, 1f / 30).map { frame ->
            val bed = WaterBed()
            bed.touch(0.2f, 0.1f)
            repeat((0.4f / frame).toInt()) { bed.flow(frame, tilted(12.0)) }
            bed.heightAt(0.6f, 0.3f)
        }
        assertEquals(heights[0], heights[1], 0.004f)
        assertEquals(heights[0], heights[2], 0.02f)
    }

    /** Un petit secoue l'appareil de toutes ses forces : le pouf danse, mais garde sa forme. */
    @Test
    fun shakingItHardDoesNotBreakIt() {
        val random = Random(4)
        val balance = Balance()
        var most = 0f
        repeat(1_200) {
            if (it % 90 == 0) water.touch(random.nextFloat() - 0.5f, random.nextFloat() - 0.5f) else if (it % 90 == 40) water.letGo()
            balance.feel(random.nextFloat() * 60 - 30, 7f + random.nextFloat() * 60 - 30, 7f + random.nextFloat() * 60 - 30, 1f / 60)
            water.flow(1f / 60, balance.pull)
            most = maxOf(most, highest())
        }
        assertTrue("$most", most < 0.6f)
    }

    @Test
    fun aTremblingHandDoesNotWakeIt() {
        val random = Random(5)
        val balance = Balance()
        repeat(500) {
            balance.feel(random.nextFloat() * 0.1f - 0.05f, 6.9f + random.nextFloat() * 0.1f, 6.9f + random.nextFloat() * 0.1f, 0.02f)
            assertFalse(water.isUnsettled(balance.pull))
        }
    }

    /** Sur la table, sur les genoux ou debout : la façon dont l'enfant tient l'appareil est l'horizontale du pouf. */
    @Test
    fun howeverTheChildHoldsItTheWaterStartsLevel() {
        for (pitch in listOf(0.0, 30.0, 60.0, 90.0)) for (roll in listOf(-20.0, 0.0, 20.0)) {
            val pull = Balance().apply { hold(pitch, roll) }.pull
            assertEquals("à $pitch° et $roll°", 0f, pull.right, 0.01f)
            assertEquals(0f, pull.up, 0.01f)
            assertEquals(EARTH, pull.down, 0.01f)
        }
    }

    @Test
    fun itFeelsTheSideThatGoesDown() {
        for (pitch in listOf(0.0, 45.0, 80.0)) {
            val right = Balance().apply { hold(pitch, 0.0); hold(pitch, 15.0) }.pull
            assertTrue("à $pitch°, son côté droit descend : $right", right.right > 1.4f && abs(right.up) < 0.5f)
            val left = Balance().apply { hold(pitch, 0.0); hold(pitch, -15.0) }.pull
            assertTrue("puis son côté gauche : $left", left.right < -1.4f)
            val back = Balance().apply { hold(pitch, 0.0); hold(pitch - 15.0, 0.0) }.pull
            assertTrue("couché en arrière, l'eau va vers le haut du dessin : $back", back.up > 1.4f && abs(back.right) < 0.1f)
        }
    }

    /** L'enfant s'installe autrement : l'eau ne reste pas de travers toute la journée. */
    @Test
    fun itGetsUsedToANewWayOfHoldingIt() {
        val balance = Balance().apply { hold(45.0, 0.0) }
        repeat(50) { balance.hold(45.0, 20.0) }
        val soon = balance.pull.right
        assertTrue("une seconde après, l'eau est toujours en bas", soon > 2.3f)
        repeat(4_000) { balance.hold(45.0, 20.0) }
        assertTrue("puis elle revient doucement", balance.pull.right < 0.1f * soon)
    }

    /** L'enfant garde l'appareil penché : l'eau revient à plat d'un seul mouvement, sans à-coup ni petite vague. */
    @Test
    fun itComesBackLevelInOneSmoothMove() {
        val balance = Balance().apply { hold(45.0, 0.0) }
        fun hold(frames: Int) = List(frames) {
            balance.hold(45.0, 20.0)
            water.flow(0.02f, balance.pull)
            right
        }
        hold(300)
        val way = hold(1_500).zipWithNext { a, b -> b - a }
        assertTrue("toujours dans le même sens, et lentement : ${way.min()} à ${way.max()}", way.all { it in -0.002f..0.0001f })
    }

    /** Une mesure de l'appareil dressé de [pitch] degrés au-dessus de la table, son côté droit plus bas de [roll] degrés. */
    private fun Balance.hold(pitch: Double, roll: Double) {
        val (p, r) = pitch * PI / 180 to roll * PI / 180
        feel((-EARTH * sin(r)).toFloat(), (EARTH * cos(r) * sin(p)).toFloat(), (EARTH * cos(r) * cos(p)).toFloat(), 0.02f)
    }
}
