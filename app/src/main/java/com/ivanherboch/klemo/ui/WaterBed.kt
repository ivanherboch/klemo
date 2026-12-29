package com.ivanherboch.klemo.ui

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

/** Le rayon du pouf et la hauteur de son eau. L'unité est celle du dessin en 3D. */
internal const val BED_RADIUS = 1.05f
private const val DEEP = 0.55f

/** Ce que vaut une unité, en mètres : le pouf fait soixante centimètres de large. C'est ce qui donne aux vagues leur vraie vitesse. */
private const val UNIT_M = 0.28f

/** La gravité de la Terre, en m/s². */
internal const val EARTH = 9.81f

/** La tension de la toile et la raideur de la peluche, rapportées à la densité de l'eau : la première retient les bosses, la seconde empêche les plis. */
private const val TENSION = 4f
private const val STIFFNESS = 0.15f

/** Ce que l'eau, la toile et les poils freinent : un peu partout, et surtout les petites rides. */
private const val DRAG = 0.7f
private const val VISCOSITY = 0.20f

/** De combien le doigt descend, la largeur de sa marque, et son élan : il est au fond en un dixième de seconde. */
private const val REACH = 0.21f
private const val FINGERTIP = 0.34f
private const val REACHING_S = 0.03f

/** La pulpe du doigt : elle est souple, et ne rebondit pas sur la toile. */
private const val PULP = 9_000f
private const val PULP_DRAG = 250f

/** L'eau se calcule par petits pas égaux : le mouvement est le même sur un écran à 60 ou à 120 images par seconde. */
private const val STEP_S = 1f / 240
private const val LONGEST_S = 0.1f

/** Le temps qu'il faut à l'eau pour s'arrêter sous un doigt immobile. */
private const val SETTLED_S = 4f

/** Sous cette vitesse, l'eau est calme ; et il faut plus que cet écart pour qu'elle reparte. */
private const val CALM = 0.012f
private const val STIRS = 0.008f

/** Les tranches du milieu au bord où le profil des ondes est calculé d'avance. */
private const val SLICES = 128

/** Là où s'annule la pente de chaque onde au bord : les zéros de la dérivée des fonctions de Bessel J₀, J₁, J₂… */
private val ZEROS = listOf(
    listOf(3.83171, 7.01559, 10.17347),
    listOf(1.84118, 5.33144, 8.53632, 11.70600),
    listOf(3.05424, 6.70613, 9.96947),
    listOf(4.20119, 8.01524, 11.34592),
    listOf(5.31755, 9.28240),
    listOf(6.41562, 10.51986),
    listOf(7.50127, 11.73494),
    listOf(8.57784),
    listOf(9.64742),
    listOf(10.71143),
    listOf(11.77088),
)

/**
 * L'eau enfermée dans le pouf, comme dans un matelas à eau : une cuve ronde fermée par une toile tendue.
 *
 * Toute vague d'une cuve ronde est une somme d'ondes simples, ses **modes propres** : l'eau qui penche d'un côté, qui se creuse au milieu, qui ondule en trèfle…
 * Chacune est un pendule, avec sa propre cadence, donnée par la relation de dispersion des vagues : ω² = k·tanh(k·H)·(g + T·k²), où g est la gravité, H la hauteur
 * d'eau et T la tension de la toile, à laquelle s'ajoute la raideur de la peluche. Pencher l'appareil pousse ces pendules, et le doigt aussi : il descend et reste là,
 * l'eau s'arrange autour. Il peut pousser la toile, jamais la tirer.
 *
 * L'eau ne se comprime pas : aucun mode ne change le volume, ce qui descend sous le doigt remonte donc ailleurs. Chaque pendule est résolu exactement à chaque pas :
 * rien ne peut s'emballer.
 */
internal class WaterBed {
    /** Une onde simple : [m] creux et bosses autour du pouf, sur le cosinus ou le sinus. [height] et [speed] : où en est ce pendule. */
    class Mode(val m: Int, val sine: Boolean, zero: Double) {
        val k = (zero / BED_RADIUS).toFloat()

        /** Son profil et sa pente, du milieu au bord : calculés une fois, ils se lisent ensuite sans refaire la série de Bessel. */
        private val profile = FloatArray(SLICES + 1) { (bessel(m, zero * it / SLICES) / bessel(m, zero)).toFloat() }
        private val incline = FloatArray(SLICES + 1) {
            val at = zero * it / SLICES
            (k * (if (m == 0) -bessel(1, at) else (bessel(m - 1, at) - bessel(m + 1, at)) / 2) / bessel(m, zero)).toFloat()
        }
        val depth = k * tanh(k * DEEP)
        val drag = DRAG + VISCOSITY * k * k

        /** Ce que cette onde prend d'une eau penchée : seules celles qui n'ont qu'une bosse et un creux en prennent. */
        val lean = if (m == 1) (2 * BED_RADIUS / (zero * zero - 1)).toFloat() else 0f

        /** Ce qu'il en reste sous la largeur d'un doigt, et ce qu'elle prend d'une poussée là où elle vaut un. */
        val blunt = exp(-k * k * FINGERTIP * FINGERTIP / 2)
        val takes = ((if (m == 0) 2.0 else 4.0) / (BED_RADIUS * BED_RADIUS * (1 - m * m / (zero * zero)))).toFloat()

        var height = 0f
        var speed = 0f

        /** La hauteur de cette onde au point ([x], [z]), puis sa pente vers la droite et vers le haut du dessin, rangées dans [into]. */
        fun shape(x: Float, z: Float, into: FloatArray) {
            val r = hypot(x, z).coerceIn(1e-3f, BED_RADIUS)
            val slice = r / BED_RADIUS * SLICES
            val before = slice.toInt().coerceAtMost(SLICES - 1)
            val value = profile[before] + (profile[before + 1] - profile[before]) * (slice - before)
            val along = incline[before] + (incline[before + 1] - incline[before]) * (slice - before)
            val angle = atan2(z, x)
            val turn = if (sine) sin(m * angle) else cos(m * angle)
            val across = m * value / r * (if (sine) cos(m * angle) else -sin(m * angle))
            into[0] = value * turn
            into[1] = along * turn * cos(angle) - across * sin(angle)
            into[2] = along * turn * sin(angle) + across * cos(angle)
        }

        fun at(x: Float, z: Float): Float = FloatArray(3).also { shape(x, z, it) }[0]
    }

    val modes = ZEROS.flatMapIndexed { m, zeros -> zeros.flatMap { zero -> listOf(false, true).filter { m > 0 || !it }.map { Mode(m, it, zero) } } }

    /** Pour chaque onde : sa hauteur moyenne sous le doigt, puis de combien un pas la déplace et l'accélère quand le doigt pousse d'une unité. */
    private val under = FloatArray(modes.size)
    private val yields = FloatArray(modes.size)
    private val hastens = FloatArray(modes.size)
    private var pressing = 0f
    private var rest = 0f
    private var unrest = 0f

    /** Le doigt est posé, là où [touch] l'a dit. */
    var pressed = false
        private set

    /** L'eau penche encore : elle va revenir à plat, lentement ([Balance]). S'arrêter entre-temps la ferait avancer par à-coups. */
    private var leans = false

    /** Plus rien ne bouge, à moins d'un demi-pixel près : inutile de redessiner. */
    val isCalm get() = unrest < CALM && !leans

    /** L'eau calme aurait de quoi se remettre en mouvement sous la gravité [pull]. Le tremblement d'une main ou du capteur ne suffit pas. */
    fun isUnsettled(pull: Pull): Boolean = !isCalm || modes.any { it.lean > 0f && abs(goal(it, stiffness(it, pull), pull) - it.height) > STIRS }

    /** Le doigt se pose au point ([x], [z]) du pouf. Au bord, il glisserait : il appuie un peu plus au milieu. */
    fun touch(x: Float, z: Float) {
        val inside = (0.72f * BED_RADIUS / hypot(x, z).coerceAtLeast(1e-4f)).coerceAtMost(1f)
        for ((i, mode) in modes.withIndex()) under[i] = mode.blunt * mode.at(x * inside, z * inside)
        // Il part de la toile là où elle est, même si elle remontait encore.
        rest = heightUnder().coerceAtMost(0f)
        pressing = 0f
        pressed = true
        unrest = CALM
    }

    fun letGo() {
        pressed = false
        unrest = CALM
    }

    /** Fait passer [seconds], sous la gravité [pull]. */
    fun flow(seconds: Float, pull: Pull = Pull.LEVEL) {
        val steps = (seconds.coerceAtMost(LONGEST_S) / STEP_S).roundToInt().coerceAtLeast(1)
        repeat(steps) { step(seconds.coerceAtMost(LONGEST_S) / steps, pull) }
    }

    private fun step(seconds: Float, pull: Pull) {
        unrest = 0f
        leans = false
        var gives = 0f
        var givesFast = 0f
        for ((i, mode) in modes.withIndex()) {
            val stiffness = stiffness(mode, pull)
            val beat = mode.depth * stiffness
            // La solution exacte d'un pendule freiné, tiré vers son repos pendant ce pas.
            val sway = sqrt(max(beat - mode.drag * mode.drag, 1e-3f))
            val fade = exp(-mode.drag * seconds)
            val c = cos(sway * seconds)
            val s = sin(sway * seconds) / sway
            val goal = goal(mode, stiffness, pull)
            val off = mode.height - goal
            val height = goal + fade * (off * (c + mode.drag * s) + mode.speed * s)
            mode.speed = fade * (mode.speed * (c - mode.drag * s) - beat * off * s)
            mode.height = height
            if (pressed) {
                val push = -mode.takes * under[i] / stiffness
                yields[i] = push * (1f - fade * (c + mode.drag * s))
                hastens[i] = push * fade * beat * s
                gives += under[i] * yields[i]
                givesFast += under[i] * hastens[i]
            }
            unrest = max(unrest, hypot(mode.speed, sqrt(beat) * (height - goal)))
            leans = leans || abs(goal) > STIRS
        }
        if (pressed) push(seconds, gives, givesFast)
    }

    /** Le doigt descend vers sa place et y reste : il pousse juste ce qu'il faut pour que la toile soit sous lui à la fin de ce pas. */
    private fun push(seconds: Float, gives: Float, givesFast: Float) {
        pressing += seconds
        val t = pressing / REACHING_S
        val place = -REACH + (REACH + rest) * (1f + t) * exp(-t)
        val speed = -(REACH + rest) * t / REACHING_S * exp(-t)
        var fast = 0f
        for ((i, mode) in modes.withIndex()) fast += under[i] * mode.speed
        val force = ((PULP * (heightUnder() - place) + PULP_DRAG * (fast - speed)) / (1f - PULP * gives - PULP_DRAG * givesFast)).coerceAtLeast(0f)
        for ((i, mode) in modes.withIndex()) {
            mode.height += force * yields[i]
            mode.speed += force * hastens[i]
        }
        unrest = if (t < 8f) CALM else modes.maxOf { abs(it.speed) }
    }

    private fun heightUnder(): Float {
        var sum = 0f
        for ((i, mode) in modes.withIndex()) sum += under[i] * mode.height
        return sum
    }

    /** Va tout de suite là où l'eau finirait par s'arrêter : pour qui a coupé les animations. */
    fun settle() {
        if (pressed) {
            repeat((SETTLED_S / STEP_S).toInt()) { step(STEP_S, Pull.LEVEL) }
        } else {
            for (mode in modes) mode.height = 0f
        }
        for (mode in modes) mode.speed = 0f
        unrest = 0f
        leans = false
    }

    /** Ce qui ramène ce pendule à plat : la gravité, et la toile. */
    private fun stiffness(mode: Mode, pull: Pull): Float = (mode.k * mode.k).let { pull.down / UNIT_M + TENSION * it + STIFFNESS * it * it }

    /** Là où ce pendule s'arrêterait sans le doigt : la pente de l'eau. */
    private fun goal(mode: Mode, stiffness: Float, pull: Pull): Float = (if (mode.sine) pull.up else pull.right) / UNIT_M * mode.lean / stiffness

    /** La hauteur de l'eau au-dessus de son repos, au point ([x], [z]). */
    fun heightAt(x: Float, z: Float): Float = modes.sumOf { (it.height * it.at(x, z)).toDouble() }.toFloat()
}

/** La gravité telle que l'eau la sent, en m/s² : vers la droite du dessin, vers le haut du dessin, et vers le fond du pouf. */
internal data class Pull(val right: Float, val up: Float, val down: Float) {
    companion object {
        val LEVEL = Pull(0f, 0f, EARTH)
    }
}

/** La fonction de Bessel Jₘ, qui donne le profil des ondes rondes : sa série, exacte ici où [x] ne dépasse pas douze. */
internal fun bessel(m: Int, x: Double): Double {
    var term = 1.0
    for (i in 1..m) term *= x / 2 / i
    var sum = term
    var n = 1
    while (n < 40 && abs(term) > 1e-14) {
        term *= -x * x / 4 / (n * (n + m))
        sum += term
        n++
    }
    return sum
}

/** L'angle sous lequel on voit le pouf : entre le dessus du pouf et l'œil. */
private const val VIEW = 32 * PI / 180
internal val SEEN_UP = sin(VIEW).toFloat()
internal val SEEN_FRONT = cos(VIEW).toFloat()

/** Le temps que le pouf met à prendre pour « à plat » une nouvelle façon de tenir l'appareil. */
private const val SETTLES_S = 20f

/**
 * Ce que l'accéléromètre dit de la gravité, pour l'eau du pouf. Il mesure la pesanteur et les secousses ensemble, comme l'eau les sent.
 *
 * Le pouf est à plat dans l'herbe quand l'enfant tient l'appareil comme d'habitude, sur ses genoux, à la main ou sur la table. C'est donc cette position-là qui sert
 * d'horizontale ; elle se corrige lentement si l'enfant s'installe autrement.
 */
internal class Balance {
    private var level: FloatArray? = null

    /** Ce que l'eau sent. */
    var pull = Pull.LEVEL
        private set

    /** Une mesure, dans le repère de l'écran, en m/s² : vers sa droite, vers son haut, vers l'enfant. [seconds] depuis la précédente. */
    fun feel(right: Float, up: Float, front: Float, seconds: Float) {
        val now = floatArrayOf(right, up, front)
        val flat = level ?: now.copyOf()
        val share = 1f - exp(-seconds / SETTLES_S)
        for (i in 0..2) flat[i] += (now[i] - flat[i]) * share
        level = flat
        val size = sqrt(flat[0] * flat[0] + flat[1] * flat[1] + flat[2] * flat[2])
        if (size < 1f) return
        // La plus petite rotation qui remet cette position à plat, appliquée à la mesure (formule de Rodrigues). Le dessus du pouf est vers (0, SEEN_UP, SEEN_FRONT).
        val (x, y, z) = FloatArray(3) { flat[it] / size }.toList()
        val turn = floatArrayOf(y * SEEN_FRONT - z * SEEN_UP, -x * SEEN_FRONT, x * SEEN_UP)
        val once = cross(turn, now)
        val twice = cross(turn, once)
        val same = (1f + y * SEEN_UP + z * SEEN_FRONT).coerceAtLeast(0.2f)
        val felt = FloatArray(3) { now[it] + once[it] + twice[it] / same }
        val side = -felt[0]
        val far = -(felt[1] * SEEN_FRONT - felt[2] * SEEN_UP)
        // Une toile bien pleine résiste de plus en plus à l'eau qui s'entasse : au-delà d'une forte pente, presque plus rien ne change.
        val slope = hypot(side, far).coerceAtLeast(1e-3f)
        val most = MOST * tanh(slope / MOST) / slope
        pull = Pull(side * most, far * most, (felt[1] * SEEN_UP + felt[2] * SEEN_FRONT).coerceIn(0.4f * EARTH, 2f * EARTH))
    }

    private fun cross(a: FloatArray, b: FloatArray) = floatArrayOf(a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0])

    private companion object {
        const val MOST = 0.4f * EARTH
    }
}
