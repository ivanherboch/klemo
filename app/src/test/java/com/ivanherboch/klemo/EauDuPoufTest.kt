package com.ivanherboch.klemo

import com.ivanherboch.klemo.ui.BED_RADIUS
import com.ivanherboch.klemo.ui.EARTH
import com.ivanherboch.klemo.ui.Level
import com.ivanherboch.klemo.ui.PHONE_HELD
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

    /** L'appareil dressé de [pitch] degrés au-dessus de la table, son côté droit plus bas de [roll] degrés. */
    private fun held(pitch: Double = PHONE_HELD.toDouble(), roll: Double = 0.0, usual: Float = PHONE_HELD): Pull {
        val (p, r) = pitch * PI / 180 to roll * PI / 180
        return Pull.felt((-EARTH * sin(r)).toFloat(), (EARTH * cos(r) * sin(p)).toFloat(), (EARTH * cos(r) * cos(p)).toFloat(), usual)
    }

    private fun tilted(degrees: Double) = held(roll = degrees)

    @Test
    fun itNeverGainsNorLosesWater() {
        water.touch(0.3f, -0.2f)
        flow(0.3f) { assertEquals(0f, swelling(), 0.004f) }
        water.letGo()
        flow(1f, tilted(20.0)) { assertEquals(0f, swelling(), 0.004f) }
    }

    @Test
    fun itRunsToTheLowSideAndStaysThere() {
        flow(4f, tilted(15.0))
        assertTrue("elle monte du côté bas : $right", right in 0.08f..0.30f)
        assertEquals("et descend d'autant de l'autre", -right, left, 0.01f)
        assertTrue("elle s'arrête", water.isCalm)
        val there = right
        flow(60f, tilted(15.0))
        assertEquals("et n'en bouge plus tant que l'appareil est penché", there, right, 0.002f)
        flow(4f)
        assertTrue("à plat, elle redevient plate : ${highest()}", highest() < 0.004f)
        assertTrue(water.isCalm)
    }

    /** Plus l'appareil penche, plus l'eau penche, mais la toile se tend et la retient de plus en plus. */
    @Test
    fun theMoreItTiltsTheMoreItLeans() {
        val leans = listOf(5.0, 10.0, 20.0, 40.0, 80.0).map { angle -> WaterBed().apply { settle(tilted(angle)) }.heightAt(0.9f, 0f) }
        assertTrue("$leans", leans.zipWithNext().all { (a, b) -> b > a })
        assertTrue("deux fois plus penché, presque deux fois plus d'eau : $leans", leans[1] / leans[0] in 1.7f..2f)
        assertTrue("mais jamais n'importe quoi : $leans", leans.last() < 0.45f)
    }

    /** Quand l'accueil s'ouvre, l'eau est déjà là où elle finirait par se poser : rien ne se met à couler tout seul. */
    @Test
    fun itOpensWithWaterAlreadySettled() {
        for (pull in listOf(held(), held(pitch = 0.0), held(pitch = 80.0, roll = 20.0))) {
            water.settle(pull)
            val before = spots.map { (r, turn) -> water.heightAt(r * cos(turn), r * sin(turn)) } + water.squash
            assertFalse(water.isUnsettled(pull))
            flow(3f, pull)
            val after = spots.map { (r, turn) -> water.heightAt(r * cos(turn), r * sin(turn)) } + water.squash
            assertTrue("$pull", before.zip(after).all { (a, b) -> abs(a - b) < 0.004f })
        }
    }

    /** Une cuve de cette taille a sa propre cadence : l'eau y va et vient un peu plus de deux fois par seconde, assez vite pour suivre une main. */
    @Test
    fun itSwaysAtTheRhythmOfWater() {
        flow(4f, tilted(10.0))
        val crossings = mutableListOf<Int>()
        var before = right
        var frame = 0
        flow(2f) {
            if (before * right < 0f) crossings += frame
            before = right
            frame++
        }
        val period = 2f * (crossings[2] - crossings[0]) / 2 / 60
        assertTrue("un va-et-vient dure $period s", period in 0.36f..0.52f)
    }

    @Test
    fun eachWaveIsSmallerThanTheLast() {
        water.touch(0f, 0f)
        flow(0.3f)
        water.letGo()
        val waves = List(5) {
            var most = 0f
            flow(0.6f) { most = maxOf(most, highest()) }
            most
        }
        assertTrue("$waves", waves.zipWithNext().all { (a, b) -> b < 0.7f * a })
        assertTrue("en trois secondes, il n'en reste presque rien : $waves", waves.last() < 0.03f)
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
        var fastest = 0f
        val steady = {
            fastest = maxOf(fastest, abs(water.heightAt(0f, 0f) - before))
            before = water.heightAt(0f, 0f)
        }
        repeat(4) {
            water.touch(0f, 0f)
            flow(0.1f, then = steady)
            water.letGo()
            flow(0.1f, then = steady)
        }
        assertTrue("jamais d'à-coup : $fastest", fastest < 0.2f)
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

    /** Entre deux images, le capteur mesure plusieurs fois : la secousse la plus brève compte aussi. */
    @Test
    fun evenTheShortestJoltCounts() {
        water.flow(1f / 60, Pull.LEVEL, Pull(20f, 0f, EARTH))
        flow(0.05f)
        assertTrue("$right", right > 0.01f)
    }

    /** Secoué vers soi, l'appareil rend l'eau plus lourde puis plus légère : le coussin s'aplatit, puis s'étire. */
    @Test
    fun itFlattensWhenItGetsHeavier() {
        flow(3f, Pull(0f, 0f, 1.6f * EARTH))
        assertTrue("${water.squash}", water.squash in 0.05f..0.25f)
        flow(3f, Pull(0f, 0f, 0.4f * EARTH))
        assertTrue("${water.squash}", water.squash in -0.25f..-0.05f)
        flow(3f)
        assertEquals(0f, water.squash, 0.002f)
        assertEquals("sans pencher", 0f, highest(), 0.001f)
    }

    /** Un petit secoue l'appareil de toutes ses forces : le pouf danse, mais garde sa forme. */
    @Test
    fun shakingItHardDoesNotBreakIt() {
        val random = Random(4)
        var most = 0f
        var flattest = 0f
        repeat(1_200) {
            if (it % 90 == 0) water.touch(random.nextFloat() - 0.5f, random.nextFloat() - 0.5f) else if (it % 90 == 40) water.letGo()
            water.flow(1f / 60, Pull.felt(random.nextFloat() * 60 - 30, 6f + random.nextFloat() * 60 - 30, 7f + random.nextFloat() * 60 - 30, PHONE_HELD))
            most = maxOf(most, highest())
            flattest = maxOf(flattest, abs(water.squash))
        }
        assertTrue("$most", most < 0.9f)
        assertTrue("$flattest", flattest < 0.42f)
    }

    /** Les coups que l'eau donne pendant que l'appareil suit [motion], une seconde et demie, puis se calme : l'instant de chacun et sa force. */
    private fun knocks(motion: (Float) -> Pull): List<Pair<Float, Float>> {
        water.settle(motion(0f))
        return (1..240).mapNotNull { frame ->
            val t = frame / 60f
            water.flow(1f / 60, motion(t))
            water.takeKnock().takeIf { it > 0f }?.let { t to it }
        }
    }

    /** Ce que la main sent : rien tant qu'elle tient ou marche, une touche légère quand elle penche vite, des coups qui s'éteignent quand elle secoue. */
    @Test
    fun itKnocksOnlyWhenItIsReallyMoved() {
        val turn = 2 * PI.toFloat()
        fun leaning(seconds: Float) = knocks { t -> tilted(25.0 * ((t - 0.5f) / seconds).coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }) }
        assertEquals("tenu à la main", emptyList<Any>(), knocks { t -> held(pitch = 41 + 1.2 * sin(9 * turn * t) + 4 * sin(2 * t), roll = 0.8 * sin(8 * turn * t) + 5 * sin(1.7f * t)) })
        assertEquals("en marchant", emptyList<Any>(), knocks { t -> held().let { Pull(it.right + 0.6f * sin(1.9f * PI.toFloat() * t), it.up + 1.2f * sin(1.9f * turn * t), it.down + 1.2f * sin(1.9f * turn * t)) } })
        assertEquals("penché doucement", emptyList<Any>(), leaning(1.2f))

        val quick = leaning(0.4f)
        assertTrue("penché vite : $quick", quick.size in 1..5 && quick.all { it.second < 0.6f })

        val shaken = knocks { t -> held().let { if (t < 1.5f) Pull(8 * sin(3 * turn * t), it.up, it.down) else it } }
        val (during, after) = shaken.partition { it.first < 1.6f }
        assertTrue("secoué, il cogne à chaque aller et à chaque retour : $during", during.size in 7..10 && during.all { it.second > 0.8f })
        assertTrue("puis de moins en moins fort : $after", after.size in 2..6 && after.zipWithNext().all { (a, b) -> b.second < a.second })
        assertTrue("et il se tait : $after", after.last().first < 3.5f)
    }

    /** Le doigt tient l'eau : c'est lui qui sent le pouf, et rien d'autre ne doit vibrer. */
    @Test
    fun itDoesNotKnockUnderTheFinger() {
        water.touch(0.5f, 0f)
        assertEquals(emptyList<Any>(), knocks { t -> Pull(8 * sin(6 * PI.toFloat() * t), 0f, EARTH) }.also { assertTrue(water.pressed) })
    }

    @Test
    fun theNoiseOfTheSensorDoesNotWakeIt() {
        val random = Random(5)
        fun noise() = random.nextFloat() * 0.08f - 0.04f
        water.settle(held())
        repeat(500) { assertFalse(water.isUnsettled(held().let { Pull(it.right + noise(), it.up + noise(), it.down + noise()) })) }
    }

    /** Un téléphone qu'on utilise est un peu couché en arrière : c'est là que le pouf est à plat. */
    @Test
    fun itIsLevelInTheHand() {
        val pull = held(pitch = PHONE_HELD.toDouble())
        assertEquals(0f, pull.right, 0.001f)
        assertEquals(0f, pull.up, 0.001f)
        assertEquals(EARTH, pull.down, 0.001f)
        assertTrue("à quelques degrés près, cela se voit à peine", WaterBed().apply { settle(held(pitch = 36.0)) }.heightAt(0f, 0.9f) < 0.07f)
    }

    /** Une centaine de mesures par seconde, la tablette dressée de [pitch] degrés pendant [seconds] : ce que l'eau y sent à la fin. */
    private fun Level.stay(pitch: Double, seconds: Double, fresh: Boolean = false): Pull {
        val (up, front) = (pitch * PI / 180).let { (EARTH * sin(it)).toFloat() to (EARTH * cos(it)).toFloat() }
        var held = 0f
        repeat((seconds * 100).toInt().coerceAtLeast(1)) { held = hear(up, front, 0.01f, fresh && it == 0) }
        return held(pitch, usual = held)
    }

    /** Une tablette se pose à plat, sur les genoux ou dressée dans son étui : le pouf y est toujours posé à plat sur son sol. Un téléphone, lui, garde son angle. */
    @Test
    fun onATabletItIsLevelHoweverItStands() {
        for (pitch in listOf(0.0, 15.0, 35.0, 65.0, 90.0)) assertEquals("dès l'ouverture, à $pitch°", 0f, Level().stay(pitch, 0.0, fresh = true).up, 0.01f)
        val level = Level()
        level.stay(20.0, 1.0, fresh = true)
        water.settle(held())
        assertTrue("redressée, l'eau descend", level.stay(65.0, 1.0).up < -6f)
        assertEquals("posée ainsi, elle revient à plat", 0f, level.stay(65.0, 6.0).up, 0.05f)
        assertEquals("l'écran tourne : à plat tout de suite", 0f, level.stay(30.0, 0.0, fresh = true).up, 0.01f)
        assertEquals(PHONE_HELD, Level(PHONE_HELD).hear(EARTH, 0f, 1f, fresh = true), 0f)
    }

    /** Une secousse, ou une tablette qu'on balance, n'est pas une tablette posée autrement : elle garde son sol, et l'eau suit tout du long. */
    @Test
    fun shakingATabletDoesNotTiltItsGround() {
        val level = Level()
        val rest = level.hear(6f, 7.8f, 0f, fresh = true)
        for (i in 1..1_000) assertEquals(rest, level.hear(6f + 4f * sin(i * 0.04f), 7.8f, 0.01f, fresh = false), 0f)
    }

    /** L'eau qui revient à plat toute seule ne se sent pas dans la main : rien n'a bougé. */
    @Test
    fun settlingOnATabletIsSilent() {
        val level = Level()
        level.hear(0f, EARTH, 0f, fresh = true)
        val (up, front) = (EARTH * sin(65 * PI / 180)).toFloat() to (EARTH * cos(65 * PI / 180)).toFloat()
        val knocks = (1..800).filter {
            water.flow(0.01f, Pull.felt(0f, up, front, level.hear(up, front, 0.01f, fresh = false)))
            water.takeKnock() > 0f
        }
        assertTrue("$knocks", knocks.all { it < 150 })
        assertTrue("au bout, il est à plat", abs(water.heightAt(0f, 0.9f)) < 0.01f)
    }

    @Test
    fun itFeelsTheSideThatGoesDown() {
        for (pitch in listOf(0.0, 41.0, 80.0)) {
            assertTrue("à $pitch°, son côté droit descend", held(pitch, 15.0).right > 2f)
            assertTrue("puis son côté gauche", held(pitch, -15.0).right < -2f)
        }
        assertTrue("posé sur la table, l'eau va vers le haut du dessin", held(pitch = 0.0).up > 5f)
        assertTrue("dressé, elle tombe vers le bas", held(pitch = 85.0).up < -5f)
    }
}
