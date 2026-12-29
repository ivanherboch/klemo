package com.ivanherboch.klemo.content

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.sin

/** Ce que l'enfant a écrit : ses traits, dans l'ordre. L'unité est la même en largeur et en hauteur. */
typealias Ink = List<List<StrokePoint>>

/** Plus grand côté de la boîte qui contient tous les traits. */
fun Ink.extent(): Float {
    val points = flatten()
    if (points.isEmpty()) return 0f
    return maxOf(points.maxOf { it.x } - points.minOf { it.x }, points.maxOf { it.y } - points.minOf { it.y })
}

/** La même encre vue dans un miroir. */
fun Ink.mirrored(): Ink = map { stroke -> stroke.map { it.copy(x = -it.x) } }

/**
 * De 1 pour une forme aussi large que haute à presque 0 pour un trait, quelle que soit son orientation :
 * c'est le rapport des côtés de la plus petite boîte, droite ou penchée, qui contient tout le tracé.
 */
fun Ink.squareness(): Float {
    val points = flatten()
    return (0 until 90 step BOX_TURN).map { degrees ->
        val angle = Math.toRadians(degrees.toDouble())
        val (c, s) = cos(angle).toFloat() to sin(angle).toFloat()
        val across = points.map { it.x * c + it.y * s }
        val down = points.map { it.y * c - it.x * s }
        (across.max() - across.min()) to (down.max() - down.min())
    }.minBy { (width, height) -> width * height }.let { (width, height) -> minOf(width, height) / maxOf(width, height, 1e-6f) }
}

private const val BOX_TURN = 3

/**
 * Le lecteur de l'ardoise magique : un petit réseau de neurones qui reconnaît une lettre, un chiffre ou une forme tracés au doigt, ou voit que ce n'en est pas.
 * Une lettre est la même en capitale, en script ou en cursive.
 * Il lit l'image du tracé, pas l'ordre des traits : chacun écrit comme il peut. Tout se passe sur l'appareil.
 * [model] : les poids appris, produits par `scripts/lecteur` (voir `docs/ardoise-magique.md`).
 *
 * Pur Kotlin, zéro dépendance Android.
 */
class InkReader(model: ByteArray) {
    private val layers: List<Layer>
    private val dense: Layer

    init {
        val bytes = ByteBuffer.wrap(model).order(ByteOrder.LITTLE_ENDIAN)
        layers = CHANNELS.zipWithNext { from, to -> Layer.read(bytes, from * KERNEL * KERNEL, to) }
        dense = Layer.read(bytes, CHANNELS.last() * LAST_SIDE * LAST_SIDE, SIGNS.length + 1)
        require(!bytes.hasRemaining()) { "Lecteur de l'ardoise illisible" }
    }

    /** Une couche : ses poids, rangés par sortie, et ce qu'elle ajoute à chaque sortie. */
    private class Layer(val inputs: Int, val weights: FloatArray, val bias: FloatArray) {
        companion object {
            fun read(bytes: ByteBuffer, inputs: Int, outputs: Int): Layer {
                val bias = FloatArray(outputs) { bytes.float }
                val scales = FloatArray(outputs) { bytes.float }
                return Layer(inputs, FloatArray(inputs * outputs) { bytes.get() * scales[it / inputs] }, bias)
            }
        }
    }

    /** La confiance du lecteur, de 0 à 1, pour chaque signe de [SIGNS] ; la dernière case est « rien de tout cela ». */
    fun scores(ink: Ink): FloatArray {
        var maps = picture(ink)
        var side = SIDE
        layers.forEachIndexed { i, layer ->
            maps = convolve(maps, side, CHANNELS[i], layer)
            if (i in SHRINK_AFTER) {
                maps = shrink(maps, side, CHANNELS[i + 1])
                side /= 2
            }
        }
        val sums = FloatArray(dense.bias.size) { out ->
            var sum = dense.bias[out]
            for (i in maps.indices) sum += maps[i] * dense.weights[out * dense.inputs + i]
            sum
        }
        val top = sums.max()
        val powers = FloatArray(sums.size) { exp(sums[it] - top) }
        val total = powers.sum()
        return FloatArray(sums.size) { powers[it] / total }
    }

    /** Filtres de 3 × 3 ; une bordure de zéros évite de traiter les bords à part. Une sortie négative devient nulle. */
    private fun convolve(maps: FloatArray, side: Int, channels: Int, layer: Layer): FloatArray {
        val wide = side + 2
        val framed = FloatArray(channels * wide * wide)
        for (channel in 0 until channels) for (y in 0 until side) {
            val row = (channel * side + y) * side
            maps.copyInto(framed, (channel * wide + y + 1) * wide + 1, row, row + side)
        }
        val area = side * side
        val result = FloatArray(area * layer.bias.size)
        for (out in layer.bias.indices) {
            val to = out * area
            result.fill(layer.bias[out], to, to + area)
            for (channel in 0 until channels) {
                val first = out * layer.inputs + channel * KERNEL * KERNEL
                val (a, b, c) = Three(layer.weights, first)
                val (d, e, f) = Three(layer.weights, first + KERNEL)
                val (g, h, i) = Three(layer.weights, first + 2 * KERNEL)
                for (y in 0 until side) {
                    val row = to + y * side
                    val above = (channel * wide + y) * wide
                    val middle = above + wide
                    val below = middle + wide
                    for (x in 0 until side) {
                        result[row + x] = result[row + x] +
                            a * framed[above + x] + b * framed[above + x + 1] + c * framed[above + x + 2] +
                            d * framed[middle + x] + e * framed[middle + x + 1] + f * framed[middle + x + 2] +
                            g * framed[below + x] + h * framed[below + x + 1] + i * framed[below + x + 2]
                    }
                }
            }
            for (at in to until to + area) if (result[at] < 0f) result[at] = 0f
        }
        return result
    }

    /** Une ligne d'un filtre. */
    private class Three(private val weights: FloatArray, private val at: Int) {
        operator fun component1() = weights[at]
        operator fun component2() = weights[at + 1]
        operator fun component3() = weights[at + 2]
    }

    /** Chaque carré de 2 × 2 ne garde que sa plus forte valeur. */
    private fun shrink(maps: FloatArray, side: Int, channels: Int): FloatArray {
        val half = side / 2
        return FloatArray(channels * half * half) { i ->
            val corner = (i / (half * half)) * side * side + (i / half % half) * 2 * side + i % half * 2
            maxOf(maxOf(maps[corner], maps[corner + 1]), maxOf(maps[corner + side], maps[corner + side + 1]))
        }
    }

    companion object {
        const val SQUARE = '□'
        const val TRIANGLE = '△'

        /** Les signes que Léo sait lire, dans l'ordre du modèle. Le zéro et le disque se lisent « O » : ils se tracent pareil. Tout ce qui a quatre côtés se lit [SQUARE]. */
        const val SIGNS = "abcdefghijklmnopqrstuvwxyz123456789$SQUARE$TRIANGLE"

        private const val KERNEL = 3
        private val CHANNELS = listOf(1, 16, 16, 32, 32, 48)
        private val SHRINK_AFTER = setOf(1, 3, 4)

        internal const val SIDE = 28
        private const val LAST_SIDE = 3

        /** Le tracé tient dans une boîte de ce côté, au centre de l'image ; un trait y fait 2 points de large. */
        private const val BOX = 22f
        private const val PEN = 1f
        private const val REACH = PEN + 0.5f

        /** Un trait bien plus petit que la lettre est un doigt posé par mégarde. */
        private const val CRUMB = 0.07f

        /** L'image du tracé, recadrée : écrire petit, ou dans un coin de l'ardoise, ne change rien. 1 sur le trait, 0 à côté. */
        internal fun picture(ink: Ink): FloatArray {
            val size = ink.extent()
            val strokes = ink.filter { listOf(it).extent() >= size * CRUMB }.ifEmpty { ink }
            val points = strokes.flatten()
            val image = FloatArray(SIDE * SIDE)
            if (points.isEmpty()) return image
            val scale = BOX / maxOf(strokes.extent(), 1e-6f)
            val middleX = (points.minOf { it.x } + points.maxOf { it.x }) / 2
            val middleY = (points.minOf { it.y } + points.maxOf { it.y }) / 2
            fun placed(p: StrokePoint) = StrokePoint((p.x - middleX) * scale + SIDE / 2f, (p.y - middleY) * scale + SIDE / 2f)
            for (stroke in strokes) {
                var before = placed(stroke.first())
                for (point in stroke) {
                    val now = placed(point)
                    ink(image, before, now)
                    before = now
                }
            }
            return image
        }

        private fun ink(image: FloatArray, a: StrokePoint, b: StrokePoint) {
            fun span(p: Float, q: Float) = floor(minOf(p, q) - REACH).toInt().coerceAtLeast(0)..floor(maxOf(p, q) + REACH).toInt().coerceAtMost(SIDE - 1)
            val dx = b.x - a.x
            val dy = b.y - a.y
            val square = dx * dx + dy * dy
            for (row in span(a.y, b.y)) for (column in span(a.x, b.x)) {
                val x = column + 0.5f - a.x
                val y = row + 0.5f - a.y
                val along = if (square < 1e-9f) 0f else ((x * dx + y * dy) / square).coerceIn(0f, 1f)
                val shade = (REACH - hypot(x - along * dx, y - along * dy)).coerceIn(0f, 1f)
                val pixel = row * SIDE + column
                if (shade > image[pixel]) image[pixel] = shade
            }
        }
    }
}
