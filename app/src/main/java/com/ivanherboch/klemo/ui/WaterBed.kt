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

/**
 * Ce que vaut une unité, en mètres : un petit coussin de dix-huit centimètres. C'est ce qui donne à l'eau sa cadence, un peu plus de deux va-et-vient par seconde :
 * assez vive pour suivre une main. Dans un pouf de soixante centimètres, elle serait deux fois plus lente, et les secousses n'y feraient rien.
 */
private const val UNIT_M = 0.086f

/** La gravité de la Terre, en m/s². */
internal const val EARTH = 9.81f

/**
 * La tension de la toile et la raideur de la peluche, rapportées à la densité de l'eau : la première retient les bosses, la seconde empêche les plis.
 * [HARDENING] : la toile s'allonge quand l'eau la déforme, et se tend d'autant plus, jusqu'à [TIGHTEST].
 */
private const val TENSION = 6f
private const val STIFFNESS = 0.5f
private const val HARDENING = 250f
private const val TIGHTEST = 60f

/** Au plus près du fond, l'eau n'est arrêtée que tant de fois plus fort : assez pour ne jamais le traverser. */
private const val HARDEST = 12f

/** Le coussin s'aplatit quand il pèse plus lourd, et se redresse quand il pèse moins : sa cadence (au carré), son frein, et jusqu'où la toile le laisse faire. */
private const val SQUASH_BEAT = 420f
private const val SQUASH_DRAG = 4f
private const val SQUASH_MOST = 0.12f

/** Le doigt pèse aussi sur tout le coussin : huit newtons sur un peu plus d'un kilo d'eau, en part de la gravité. Il le tient : le coussin ne rebondit pas sous lui. */
private const val FINGER_WEIGHT = 0.7f
private const val HELD_DRAG = 14f

/**
 * Ce que l'eau, la toile et les poils freinent : un peu partout, et surtout les petites rides. [TURBULENCE] : une eau qui va vite se brasse, et freine d'autant plus ;
 * une forte secousse s'use donc tout de suite, et le petit clapot qui reste dure plus longtemps.
 */
private const val DRAG = 0.7f
private const val VISCOSITY = 0.20f
private const val TURBULENCE = 1.3f

/** De combien le doigt descend, la largeur de sa marque, et son élan : il est au fond en un dixième de seconde. */
private const val REACH = 0.21f
private const val FINGERTIP = 0.34f
private const val REACHING_S = 0.03f

/** La pulpe du doigt : elle est souple, et ne rebondit pas sur la toile. */
private const val PULP = 9_000f
private const val PULP_DRAG = 250f

/** L'eau se calcule par petits pas égaux : le mouvement est le même sur un écran à 60 ou à 120 images par seconde. */
private const val STEP_S = 1f / 480
private const val LONGEST_S = 0.1f

/** Le temps qu'il faut à l'eau pour s'arrêter sous un doigt immobile, et les essais pour trouver où elle se pose sans lui. */
private const val SETTLED_S = 4f
private const val SETTLING = 120

/** Sous cette vitesse, l'eau est calme ; et il faut plus que cet écart pour qu'elle reparte. */
private const val CALM = 0.02f
private const val STIRS = 0.004f

/**
 * L'élan qu'il faut à l'eau pour que son coup se sente, et celui des plus grands coups : de côté, de haut en bas, puis pour le coussin qui s'aplatit. Une main qui tremble
 * ou un appareil penché doucement restent en dessous. Les deux derniers demandent bien plus d'élan : deux pas par seconde, c'est aussi la cadence de l'eau, et la flèche
 * vibrerait à chaque pas de celui qui marche.
 */
private val SIDE_KNOCKS = 0.7f..6f
private val UP_KNOCKS = 2.8f..7f
private val SQUASH_KNOCKS = 2.6f..5f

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
 * Chacune est un pendule amorti : ä + 2c·ȧ + ω²·a = k·tanh(k·H)·(poussée). Sa cadence suit la relation de dispersion des vagues, ω² = k·tanh(k·H)·(g + T·k² + B·k⁴) :
 * g est la gravité que sent l'eau à cet instant, H sa hauteur, T la tension de la toile, B la raideur de la peluche.
 *
 * L'accéléromètre donne les trois axes. Ce qui tire de côté pousse l'eau de ce côté. Ce qui tire vers le fond la rend plus lourde : les vagues vont plus vite, et le
 * coussin s'aplatit ([squash]). L'eau résiste de plus en plus à mesure qu'elle penche : la toile s'allonge, T = T₀ + E·½⟨|pente|²⟩ (corde de Kirchhoff), et le côté qui
 * se vide approche du fond, qu'il ne peut pas traverser : sa raideur est divisée par 1 − (a/H)².
 * Le doigt, lui, descend et reste là, l'eau s'arrange autour. Il peut pousser la toile, jamais la tirer.
 *
 * L'eau ne se comprime pas : aucun mode ne change le volume, ce qui descend d'un côté remonte donc de l'autre. Chaque pendule est résolu exactement à chaque pas :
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

        /** Sa hauteur au carré, puis sa pente au carré, en moyenne sur tout le pouf : ce qu'elle brasse, et ce qu'elle allonge la toile. */
        val share = 2 / (BED_RADIUS * BED_RADIUS * takes)
        val stretch = k * k * share

        /**
         * De combien l'eau de surface glisse de côté quand cette onde monte : sous une vague, elle ne fait pas que monter et descendre. Seules les ondes qui penchent
         * emmènent toute l'eau, et la peluche avec elle.
         */
        val glide = if (m == 1) 1 / (k * tanh(k * DEEP)) else 0f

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

    /** De combien le coussin est aplati, en part de sa hauteur. Négatif : il s'étire. */
    var squash = 0f
        private set
    private var squashing = 0f

    private var pressing = 0f
    private var rest = 0f
    private var unrest = 0f

    /** Le doigt est posé, là où [touch] l'a dit. */
    var pressed = false
        private set

    private val sideways = modes.first { it.m == 1 && !it.sine }
    private val upward = modes.first { it.m == 1 && it.sine }
    private val swings = List(3) { Swing() }
    private var knock = 0f

    /** Le plus fort des coups que l'eau a donnés contre sa toile depuis la dernière fois, de 0 à 1. Sous un doigt qui la tient, elle n'en donne pas. */
    fun takeKnock(): Float = knock.also { knock = 0f }

    /** Plus rien ne bouge, à moins d'un demi-pixel près : inutile de redessiner. */
    val isCalm get() = unrest < CALM

    /** L'eau calme aurait de quoi se remettre en mouvement sous la gravité [pull]. Le tremblement du capteur ne suffit pas. */
    fun isUnsettled(pull: Pull): Boolean {
        if (!isCalm) return true
        val tension = tension()
        val floor = floor()
        return abs(flattened(pull) - squash) > STIRS || modes.any { it.lean > 0f && abs(goal(it, stiffness(it, pull, tension, floor), pull) - it.height) > STIRS }
    }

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

    /** Fait passer [seconds], sous les gravités [pulls] mesurées pendant ce temps, dans l'ordre : même la secousse la plus brève compte. */
    fun flow(seconds: Float, vararg pulls: Pull = arrayOf(Pull.LEVEL)) {
        val steps = (seconds.coerceAtMost(LONGEST_S) / STEP_S).roundToInt().coerceAtLeast(pulls.size)
        repeat(steps) { step(seconds.coerceAtMost(LONGEST_S) / steps, pulls[it * pulls.size / steps]) }
    }

    private fun step(seconds: Float, pull: Pull) {
        unrest = 0f
        val tension = tension()
        val floor = floor()
        val churn = churn()
        var gives = 0f
        var givesFast = 0f
        for ((i, mode) in modes.withIndex()) {
            val stiffness = stiffness(mode, pull, tension, floor)
            val beat = mode.depth * stiffness
            // La solution exacte d'un pendule freiné, tiré vers son repos pendant ce pas.
            val drag = mode.drag + churn
            val sway = sqrt(max(beat - drag * drag, 1e-3f))
            val fade = exp(-drag * seconds)
            val c = cos(sway * seconds)
            val s = sin(sway * seconds) / sway
            val goal = goal(mode, stiffness, pull)
            val off = mode.height - goal
            val height = goal + fade * (off * (c + drag * s) + mode.speed * s)
            mode.speed = fade * (mode.speed * (c - drag * s) - beat * off * s)
            mode.height = height
            if (pressed) {
                val push = -mode.takes * under[i] / stiffness
                yields[i] = push * (1f - fade * (c + drag * s))
                hastens[i] = push * fade * beat * s
                gives += under[i] * yields[i]
                givesFast += under[i] * hastens[i]
            }
            unrest = max(unrest, hypot(mode.speed, sqrt(beat) * (height - goal)))
        }
        flatten(seconds, pull)
        if (pressed) push(seconds, gives, givesFast)
        knock(swings[0].passes(sideways.speed), SIDE_KNOCKS)
        knock(swings[1].passes(upward.speed), UP_KNOCKS)
        knock(swings[2].passes(squashing), SQUASH_KNOCKS)
    }

    private fun knock(speed: Float, felt: ClosedFloatingPointRange<Float>) {
        // En racine : la peau distingue bien les petits coups entre eux, et mal les grands.
        if (!pressed && speed > felt.start) knock = max(knock, sqrt(((speed - felt.start) / (felt.endInclusive - felt.start)).coerceAtMost(1f)))
    }

    /** Un va-et-vient de l'eau : au bout de sa course, elle cogne la toile avec l'élan qu'elle avait pris. */
    private class Swing {
        private var fastest = 0f
        private var before = 0f

        /** L'élan du coup, à l'instant où l'eau repart dans l'autre sens ; zéro sinon. */
        fun passes(speed: Float): Float {
            val turns = speed * before < 0f
            val hit = if (turns) fastest else 0f
            fastest = if (turns) abs(speed) else max(fastest, abs(speed))
            before = speed
            return hit
        }
    }

    /** Le coussin plus lourd ou plus léger : un pendule de plus, qui l'aplatit ou l'étire. */
    private fun flatten(seconds: Float, pull: Pull) {
        val beat = squashBeat()
        val goal = load(pull) / beat
        val drag = if (pressed) HELD_DRAG else SQUASH_DRAG
        val sway = sqrt(beat - drag * drag)
        val fade = exp(-drag * seconds)
        val c = cos(sway * seconds)
        val s = sin(sway * seconds) / sway
        val off = squash - goal
        squash = goal + fade * (off * (c + drag * s) + squashing * s)
        squashing = fade * (squashing * (c - drag * s) - beat * off * s)
        unrest = max(unrest, hypot(squashing, sqrt(beat) * (squash - goal)))
    }

    private fun squashBeat(): Float = SQUASH_BEAT * (1f + (squash / SQUASH_MOST).let { it * it })

    /** Le poids en trop, celui du doigt compris. Pendant que le coussin s'aplatit, son eau descend et s'écarte à la fois : c'est l'inertie de ces deux mouvements qui est en dessous. */
    private fun load(pull: Pull): Float = DEEP / 2 / (BED_RADIUS * BED_RADIUS / 8 + DEEP * DEEP / 3) *
        (pull.down - EARTH + if (pressed) FINGER_WEIGHT * EARTH else 0f) / UNIT_M

    /** De combien il finirait par être aplati. */
    private fun flattened(pull: Pull): Float = load(pull) / squashBeat()

    /** Ce que freine le brassage : à la mesure de la vitesse moyenne de l'eau. */
    private fun churn(): Float {
        var fast = 0f
        for (mode in modes) fast += mode.share * mode.speed * mode.speed
        return TURBULENCE * sqrt(fast)
    }

    private fun tension(): Float {
        var stretched = 0f
        for (mode in modes) stretched += mode.stretch * mode.height * mode.height
        val tighter = HARDENING * stretched / 2
        return TENSION + tighter / (1f + tighter / TIGHTEST)
    }

    /** Combien de fois plus fort l'eau est retenue, là où elle approche du fond. */
    private fun floor(): Float {
        var deep = 0f
        for (mode in modes) if (mode.lean > 0f) deep += mode.height * mode.height
        return 1f / (1f - deep / (DEEP * DEEP)).coerceAtLeast(1f / HARDEST)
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
        unrest = if (t < 8f) CALM else max(modes.maxOf { abs(it.speed) }, abs(squashing))
    }

    private fun heightUnder(): Float {
        var sum = 0f
        for ((i, mode) in modes.withIndex()) sum += under[i] * mode.height
        return sum
    }

    /** Va tout de suite là où l'eau finirait par s'arrêter sous la gravité [pull] : l'accueil s'ouvre avec une eau déjà posée, et rien ne coule pour qui a coupé les animations. */
    fun settle(pull: Pull = Pull.LEVEL) {
        if (pressed) {
            repeat((SETTLED_S / STEP_S).toInt()) { step(STEP_S, pull) }
        } else {
            // La toile se tend d'autant plus que l'eau penche : on s'en approche en quelques fois.
            repeat(SETTLING) {
                val tension = tension()
                val floor = floor()
                for (mode in modes) mode.height += (goal(mode, stiffness(mode, pull, tension, floor), pull) - mode.height) / 8
                squash += (flattened(pull) - squash) / 8
            }
        }
        for (mode in modes) mode.speed = 0f
        squashing = 0f
        unrest = 0f
        knock = 0f
    }

    /** Ce qui ramène ce pendule à plat : la gravité, et la toile. */
    private fun stiffness(mode: Mode, pull: Pull, tension: Float, floor: Float): Float =
        (mode.k * mode.k).let { pull.down / UNIT_M + tension * it + STIFFNESS * it * it } * (if (mode.lean > 0f) floor else 1f)

    /** Là où ce pendule s'arrêterait sans le doigt : la pente de l'eau. */
    private fun goal(mode: Mode, stiffness: Float, pull: Pull): Float = (if (mode.sine) pull.up else pull.right) / UNIT_M * mode.lean / stiffness

    /** La hauteur de l'eau au-dessus de son repos, au point ([x], [z]). */
    fun heightAt(x: Float, z: Float): Float = modes.sumOf { (it.height * it.at(x, z)).toDouble() }.toFloat()
}

/** La gravité telle que l'eau la sent, en m/s² : vers la droite du dessin, vers le haut du dessin, et vers le fond du pouf. */
internal data class Pull(val right: Float, val up: Float, val down: Float) {
    companion object {
        val LEVEL = Pull(0f, 0f, EARTH)

        /**
         * Ce que dit l'accéléromètre, dans le repère de l'écran, en m/s² : vers sa droite, vers son haut, vers l'enfant. Il mesure la pesanteur et les secousses ensemble,
         * et c'est bien ainsi que l'eau les sent : enfermée dans un appareil qui accélère, elle ne peut pas les distinguer (principe d'équivalence).
         *
         * [held] : l'inclinaison de l'appareil, au-dessus de l'horizontale, pour laquelle le pouf est à plat dans l'herbe.
         */
        fun felt(right: Float, up: Float, front: Float, held: Float): Pull {
            val (s, c) = (held * PI / 180).toFloat().let { sin(it) to cos(it) }
            return Pull(-right, front * s - up * c, (up * s + front * c).coerceIn(0f, HEAVIEST * EARTH))
        }

        /** Au-delà, l'accéléromètre a reçu un choc : le coussin ne pèse pas plus. */
        private const val HEAVIEST = 3f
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

/** L'angle sous lequel on voit le pouf : entre l'œil et ce qui sort tout droit du dessus (`90 - SEEN` dans `fleche.py`). */
private const val VIEW = 47 * PI / 180
internal val SEEN_UP = sin(VIEW).toFloat()
internal val SEEN_FRONT = cos(VIEW).toFloat()

/**
 * L'inclinaison d'un téléphone qu'on tient, en degrés au-dessus de l'horizontale : 41° assis, 30° en marchant (Soltani et autres, 2018, quarante personnes, capteurs du
 * téléphone) ; 41° aussi dans une autre étude (Glazunov et Lehne, 2018).
 */
internal const val PHONE_HELD = 41f

/** Une tablette est posée quand son inclinaison ne change plus que de [STEADY_DEG] degrés pendant [STEADY_S] secondes. Le pouf se remet alors à plat, en [SETTLES_S] secondes. */
private const val STEADY_DEG = 2f
private const val STEADY_S = 1.5f
private const val SETTLES_S = 0.8f

/**
 * L'inclinaison de l'écran pour laquelle le pouf est à plat.
 *
 * Un téléphone se tient toujours à peu près pareil : [usual]. Une tablette, non : chacun la règle à sa façon, à plat sur une table ou presque droite dans son étui. Avec un seul
 * angle, l'eau s'amasserait d'un côté, et le pouf n'aurait pas l'air posé sur le sol du paysage. [usual] est donc nul : l'écran est une fenêtre, et le sol derrière elle reste à
 * l'horizontale, comme celui de la pièce. Tant qu'on la penche, l'eau suit. Elle ne revient à plat qu'une fois la tablette posée autrement.
 */
internal class Level(private val usual: Float? = null) {
    private var held = Float.NaN
    private var around = 0f
    private var still = 0f

    /** L'accéléromètre sent [up] vers le haut de l'écran et [front] vers l'enfant, [seconds] après la mesure d'avant. [fresh] : l'écran vient de s'ouvrir ou de tourner. */
    fun hear(up: Float, front: Float, seconds: Float, fresh: Boolean): Float {
        if (usual != null) return usual
        // Entre à plat sur la table et tout droit : au-delà, l'enfant ne la regarde plus.
        val now = (atan2(up, front) * 180 / PI).toFloat().coerceIn(0f, 90f)
        if (fresh || held.isNaN()) held = now
        if (fresh || abs(now - around) > STEADY_DEG) {
            around = now
            still = 0f
        } else {
            still += seconds
        }
        if (still > STEADY_S) held = now + (held - now) * exp(-seconds / SETTLES_S)
        return held
    }
}
