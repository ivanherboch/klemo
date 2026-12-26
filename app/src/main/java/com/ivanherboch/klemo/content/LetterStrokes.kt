package com.ivanherboch.klemo.content

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Point normalisé (0..1) d'un tracé de lettre. */
data class StrokePoint(val x: Float, val y: Float)

/** Les tracés de petite section, sur une page blanche : ni lettre ni ligne d'écriture. [sign] : leur place dans [LetterStrokes]. */
enum class Line(val sign: String, val spoken: String, val like: String) {
    DOTS(".", "des points", "comme la neige"),
    UPRIGHT("|", "des bâtons verticaux", "comme la pluie"),
    FLAT("-", "des bâtons horizontaux", "comme une route"),
    CIRCLE("○", "un cercle", "comme le soleil"),
    LOOPS("∞", "des boucles", "comme la laine du mouton"),
}

/**
 * Trajectoires normalisées (0..1) des lettres capitales : les 26 lettres, les lettres accentuées (`é, è, ê, ç`),
 * les graphèmes à 2 lettres (`ou, ch, on, gn`), les chiffres de 1 à 9, les tracés de petite section ([Line]) et le contour des formes ([Form]).
 *
 * À l'école, on trace d'abord les capitales, puis la cursive ([CursiveStrokes]) ; le script se lit, il ne s'écrit pas.
 * L'écriture à tracer dépend donc de la classe, et non de l'écriture choisie pour lire.
 *
 * Pur Kotlin, zéro dépendance Android.
 */
object LetterStrokes {
    private const val LOOP_STEPS = 60

    /** Un arc est découpé assez fin pour paraître rond, même sur une grande tablette. */
    private const val ARC_DETAIL = 3

    private fun arc(
        cx: Float,
        cy: Float,
        rx: Float,
        ry: Float,
        startDeg: Float,
        endDeg: Float,
        steps: Int = 14,
    ): List<StrokePoint> = (0..steps * ARC_DETAIL).map { i ->
        val t = startDeg + (endDeg - startDeg) * (i.toFloat() / (steps * ARC_DETAIL))
        val rad = t * PI / 180.0
        StrokePoint(
            x = (cx + rx * cos(rad)).toFloat().coerceIn(0.08f, 0.94f),
            y = (cy + ry * sin(rad)).toFloat().coerceIn(0.08f, 0.94f),
        )
    }

    private fun line(x0: Float, y0: Float, x1: Float, y1: Float, steps: Int = 10): List<StrokePoint> =
        (0..steps).map { i ->
            val f = i.toFloat() / steps
            StrokePoint(x0 + (x1 - x0) * f, y0 + (y1 - y0) * f)
        }

    /**
     * Tracés unitaires en majuscules d'imprimerie (capitales bâton) pour `A..Z` ainsi que `É, È, Ê, Ç`, et chiffres.
     * Proportions : ciel `0.18`, ligne médiane `0.49`, terre `0.80` (cédille `Ç` sous la ligne).
     */
    private val strokesByChar: Map<Char, List<List<StrokePoint>>> = mapOf(
        'a' to listOf(
            line(0.50f, 0.18f, 0.24f, 0.80f, steps = 12),
            line(0.50f, 0.18f, 0.76f, 0.80f, steps = 12),
            line(0.33f, 0.58f, 0.67f, 0.58f, steps = 8),
        ),
        'b' to listOf(
            line(0.30f, 0.18f, 0.30f, 0.80f, steps = 12),
            line(0.30f, 0.18f, 0.52f, 0.18f, steps = 6) +
                arc(cx = 0.52f, cy = 0.33f, rx = 0.17f, ry = 0.15f, startDeg = -90f, endDeg = 90f, steps = 12).drop(1) +
                line(0.52f, 0.48f, 0.30f, 0.48f, steps = 6).drop(1),
            line(0.30f, 0.48f, 0.54f, 0.48f, steps = 6) +
                arc(cx = 0.54f, cy = 0.64f, rx = 0.19f, ry = 0.16f, startDeg = -90f, endDeg = 90f, steps = 12).drop(1) +
                line(0.54f, 0.80f, 0.30f, 0.80f, steps = 6).drop(1),
        ),
        'c' to listOf(
            arc(cx = 0.53f, cy = 0.49f, rx = 0.25f, ry = 0.31f, startDeg = -45f, endDeg = -315f, steps = 18),
        ),
        'd' to listOf(
            line(0.30f, 0.18f, 0.30f, 0.80f, steps = 12),
            line(0.30f, 0.18f, 0.48f, 0.18f, steps = 5) +
                arc(cx = 0.48f, cy = 0.49f, rx = 0.25f, ry = 0.31f, startDeg = -90f, endDeg = 90f, steps = 16).drop(1) +
                line(0.48f, 0.80f, 0.30f, 0.80f, steps = 5).drop(1),
        ),
        'e' to listOf(
            line(0.30f, 0.18f, 0.30f, 0.80f, steps = 12),
            line(0.30f, 0.18f, 0.72f, 0.18f, steps = 9),
            line(0.30f, 0.49f, 0.65f, 0.49f, steps = 8),
            line(0.30f, 0.80f, 0.72f, 0.80f, steps = 9),
        ),
        'é' to listOf(
            line(0.30f, 0.28f, 0.30f, 0.80f, steps = 11),
            line(0.30f, 0.28f, 0.72f, 0.28f, steps = 9),
            line(0.30f, 0.54f, 0.65f, 0.54f, steps = 8),
            line(0.30f, 0.80f, 0.72f, 0.80f, steps = 9),
            line(0.58f, 0.11f, 0.45f, 0.22f, steps = 5),
        ),
        'è' to listOf(
            line(0.30f, 0.28f, 0.30f, 0.80f, steps = 11),
            line(0.30f, 0.28f, 0.72f, 0.28f, steps = 9),
            line(0.30f, 0.54f, 0.65f, 0.54f, steps = 8),
            line(0.30f, 0.80f, 0.72f, 0.80f, steps = 9),
            line(0.42f, 0.11f, 0.55f, 0.22f, steps = 5),
        ),
        'ê' to listOf(
            line(0.30f, 0.28f, 0.30f, 0.80f, steps = 11),
            line(0.30f, 0.28f, 0.72f, 0.28f, steps = 9),
            line(0.30f, 0.54f, 0.65f, 0.54f, steps = 8),
            line(0.30f, 0.80f, 0.72f, 0.80f, steps = 9),
            line(0.38f, 0.21f, 0.50f, 0.11f, steps = 5) +
                line(0.50f, 0.11f, 0.62f, 0.21f, steps = 5).drop(1),
        ),
        'f' to listOf(
            line(0.31f, 0.18f, 0.31f, 0.80f, steps = 12),
            line(0.31f, 0.18f, 0.72f, 0.18f, steps = 9),
            line(0.31f, 0.49f, 0.64f, 0.49f, steps = 8),
        ),
        'g' to listOf(
            arc(cx = 0.52f, cy = 0.49f, rx = 0.25f, ry = 0.31f, startDeg = -40f, endDeg = -355f, steps = 20),
            line(0.53f, 0.52f, 0.76f, 0.52f, steps = 7),
        ),
        'h' to listOf(
            line(0.28f, 0.18f, 0.28f, 0.80f, steps = 12),
            line(0.72f, 0.18f, 0.72f, 0.80f, steps = 12),
            line(0.28f, 0.49f, 0.72f, 0.49f, steps = 9),
        ),
        'i' to listOf(
            line(0.50f, 0.18f, 0.50f, 0.80f, steps = 12),
        ),
        'j' to listOf(
            line(0.60f, 0.18f, 0.60f, 0.62f, steps = 10) +
                arc(cx = 0.44f, cy = 0.62f, rx = 0.16f, ry = 0.18f, startDeg = 0f, endDeg = 165f, steps = 10).drop(1),
        ),
        'k' to listOf(
            line(0.30f, 0.18f, 0.30f, 0.80f, steps = 12),
            line(0.72f, 0.18f, 0.31f, 0.50f, steps = 9) +
                line(0.31f, 0.50f, 0.74f, 0.80f, steps = 9).drop(1),
        ),
        'l' to listOf(
            line(0.31f, 0.18f, 0.31f, 0.80f, steps = 12) +
                line(0.31f, 0.80f, 0.72f, 0.80f, steps = 9).drop(1),
        ),
        'm' to listOf(
            line(0.22f, 0.18f, 0.22f, 0.80f, steps = 12),
            line(0.22f, 0.18f, 0.50f, 0.58f, steps = 9) +
                line(0.50f, 0.58f, 0.78f, 0.18f, steps = 9).drop(1) +
                line(0.78f, 0.18f, 0.78f, 0.80f, steps = 12).drop(1),
        ),
        'n' to listOf(
            line(0.27f, 0.18f, 0.27f, 0.80f, steps = 12),
            line(0.27f, 0.18f, 0.73f, 0.80f, steps = 12),
            line(0.73f, 0.18f, 0.73f, 0.80f, steps = 12),
        ),
        'o' to listOf(
            arc(cx = 0.50f, cy = 0.49f, rx = 0.26f, ry = 0.31f, startDeg = -90f, endDeg = -450f, steps = 20),
        ),
        'p' to listOf(
            line(0.31f, 0.18f, 0.31f, 0.80f, steps = 12),
            line(0.31f, 0.18f, 0.53f, 0.18f, steps = 6) +
                arc(cx = 0.53f, cy = 0.35f, rx = 0.19f, ry = 0.17f, startDeg = -90f, endDeg = 90f, steps = 14).drop(1) +
                line(0.53f, 0.52f, 0.31f, 0.52f, steps = 6).drop(1),
        ),
        'q' to listOf(
            arc(cx = 0.49f, cy = 0.49f, rx = 0.25f, ry = 0.30f, startDeg = -90f, endDeg = -450f, steps = 20),
            line(0.55f, 0.64f, 0.77f, 0.83f, steps = 7),
        ),
        'r' to listOf(
            line(0.30f, 0.18f, 0.30f, 0.80f, steps = 12),
            line(0.30f, 0.18f, 0.52f, 0.18f, steps = 6) +
                arc(cx = 0.52f, cy = 0.34f, rx = 0.18f, ry = 0.16f, startDeg = -90f, endDeg = 90f, steps = 14).drop(1) +
                line(0.52f, 0.50f, 0.30f, 0.50f, steps = 6).drop(1),
            line(0.48f, 0.50f, 0.73f, 0.80f, steps = 9),
        ),
        's' to listOf(
            arc(cx = 0.50f, cy = 0.335f, rx = 0.19f, ry = 0.155f, startDeg = -25f, endDeg = -270f, steps = 11) +
                arc(cx = 0.50f, cy = 0.645f, rx = 0.20f, ry = 0.155f, startDeg = -90f, endDeg = 155f, steps = 11).drop(1),
        ),
        't' to listOf(
            line(0.24f, 0.18f, 0.76f, 0.18f, steps = 10),
            line(0.50f, 0.18f, 0.50f, 0.80f, steps = 12),
        ),
        'u' to listOf(
            line(0.28f, 0.18f, 0.28f, 0.58f, steps = 9) +
                arc(cx = 0.50f, cy = 0.58f, rx = 0.22f, ry = 0.22f, startDeg = 180f, endDeg = 0f, steps = 12).drop(1) +
                line(0.72f, 0.58f, 0.72f, 0.18f, steps = 9).drop(1),
        ),
        'v' to listOf(
            line(0.25f, 0.18f, 0.50f, 0.80f, steps = 11) +
                line(0.50f, 0.80f, 0.75f, 0.18f, steps = 11).drop(1),
        ),
        'w' to listOf(
            line(0.18f, 0.18f, 0.32f, 0.80f, steps = 9) +
                line(0.32f, 0.80f, 0.50f, 0.38f, steps = 8).drop(1) +
                line(0.50f, 0.38f, 0.68f, 0.80f, steps = 8).drop(1) +
                line(0.68f, 0.80f, 0.82f, 0.18f, steps = 9).drop(1),
        ),
        'x' to listOf(
            line(0.27f, 0.18f, 0.73f, 0.80f, steps = 12),
            line(0.73f, 0.18f, 0.27f, 0.80f, steps = 12),
        ),
        'y' to listOf(
            line(0.26f, 0.18f, 0.50f, 0.50f, steps = 8),
            line(0.74f, 0.18f, 0.50f, 0.50f, steps = 8),
            line(0.50f, 0.50f, 0.50f, 0.80f, steps = 8),
        ),
        'z' to listOf(
            line(0.26f, 0.18f, 0.74f, 0.18f, steps = 9) +
                line(0.74f, 0.18f, 0.26f, 0.80f, steps = 12).drop(1) +
                line(0.26f, 0.80f, 0.74f, 0.80f, steps = 9).drop(1),
        ),
        'ç' to listOf(
            arc(cx = 0.53f, cy = 0.47f, rx = 0.24f, ry = 0.29f, startDeg = -45f, endDeg = -315f, steps = 18),
            arc(cx = 0.53f, cy = 0.84f, rx = 0.08f, ry = 0.08f, startDeg = -110f, endDeg = 135f, steps = 8),
        ),
    ) + digitStrokes() + lineStrokes() + shapeStrokes()

    /** De haut en bas, de gauche à droite, et des cercles qui tournent comme ceux des lettres. */
    private fun lineStrokes(): Map<Char, List<List<StrokePoint>>> = mapOf(
        '.' to listOf(0.28f to 0.28f, 0.72f to 0.28f, 0.50f to 0.50f, 0.28f to 0.72f, 0.72f to 0.72f).map { (x, y) -> line(x, y, x, y + 0.005f, steps = 1) },
        '|' to listOf(0.26f, 0.50f, 0.74f).map { line(it, 0.18f, it, 0.80f, steps = 12) },
        '-' to listOf(0.26f, 0.50f, 0.74f).map { line(0.18f, it, 0.82f, it, steps = 12) },
        '○' to listOf(arc(cx = 0.50f, cy = 0.50f, rx = 0.31f, ry = 0.31f, startDeg = -90f, endDeg = -450f, steps = 20)),
        '∞' to listOf(
            (0..LOOP_STEPS * 2).map { i ->
                val turns = i.toFloat() / LOOP_STEPS
                StrokePoint(x = 0.24f + 0.26f * turns + 0.17f * sin(2 * PI * turns).toFloat(), y = 0.50f + 0.24f * cos(2 * PI * turns).toFloat())
            },
        ),
    )

    /** Le contour d'une forme d'un seul trait, en partant du haut. Le disque est le rond de [Line]. */
    private fun shapeStrokes(): Map<Char, List<List<StrokePoint>>> = mapOf(
        '□' to outline(0.22f to 0.22f, 0.78f to 0.22f, 0.78f to 0.78f, 0.22f to 0.78f),
        '▭' to outline(0.14f to 0.30f, 0.86f to 0.30f, 0.86f to 0.70f, 0.14f to 0.70f),
        '△' to outline(0.50f to 0.20f, 0.18f to 0.78f, 0.82f to 0.78f),
    )

    private fun outline(vararg corners: Pair<Float, Float>): List<List<StrokePoint>> = listOf(
        (corners.asList() + corners.first()).zipWithNext { (x0, y0), (x1, y1) -> line(x0, y0, x1, y1, steps = 12) }.reduce { path, side -> path + side.drop(1) },
    )

    /** Les chiffres tels qu'on les écrit à l'école en France : un « 1 » avec son trait, un « 7 » avec sa barre. */
    private fun digitStrokes(): Map<Char, List<List<StrokePoint>>> = mapOf(
        '1' to listOf(
            line(0.36f, 0.36f, 0.56f, 0.18f, steps = 5) +
                line(0.56f, 0.18f, 0.56f, 0.80f, steps = 12).drop(1),
        ),
        '2' to listOf(
            arc(cx = 0.50f, cy = 0.36f, rx = 0.20f, ry = 0.18f, startDeg = -170f, endDeg = 30f, steps = 12) +
                line(0.67f, 0.45f, 0.29f, 0.80f, steps = 9).drop(1) +
                line(0.29f, 0.80f, 0.72f, 0.80f, steps = 8).drop(1),
        ),
        '3' to listOf(
            arc(cx = 0.48f, cy = 0.335f, rx = 0.19f, ry = 0.155f, startDeg = -150f, endDeg = 90f, steps = 12) +
                arc(cx = 0.48f, cy = 0.645f, rx = 0.21f, ry = 0.155f, startDeg = -90f, endDeg = 150f, steps = 12).drop(1),
        ),
        '4' to listOf(
            line(0.56f, 0.18f, 0.26f, 0.60f, steps = 10) +
                line(0.26f, 0.60f, 0.76f, 0.60f, steps = 9).drop(1),
            line(0.60f, 0.42f, 0.60f, 0.82f, steps = 8),
        ),
        '5' to listOf(
            line(0.35f, 0.18f, 0.32f, 0.46f, steps = 6) +
                arc(cx = 0.48f, cy = 0.61f, rx = 0.22f, ry = 0.19f, startDeg = -138f, endDeg = 140f, steps = 14).drop(1),
            line(0.35f, 0.18f, 0.68f, 0.18f, steps = 7),
        ),
        '6' to listOf(
            arc(cx = 0.62f, cy = 0.60f, rx = 0.34f, ry = 0.42f, startDeg = -78f, endDeg = -180f, steps = 10) +
                arc(cx = 0.49f, cy = 0.62f, rx = 0.21f, ry = 0.18f, startDeg = 180f, endDeg = -170f, steps = 16).drop(1),
        ),
        '7' to listOf(
            line(0.28f, 0.18f, 0.72f, 0.18f, steps = 8) +
                line(0.72f, 0.18f, 0.42f, 0.80f, steps = 12).drop(1),
            line(0.43f, 0.50f, 0.70f, 0.50f, steps = 6),
        ),
        '8' to listOf(
            arc(cx = 0.50f, cy = 0.335f, rx = 0.17f, ry = 0.155f, startDeg = -30f, endDeg = -270f, steps = 12) +
                arc(cx = 0.50f, cy = 0.645f, rx = 0.20f, ry = 0.155f, startDeg = -90f, endDeg = 270f, steps = 16).drop(1) +
                arc(cx = 0.50f, cy = 0.335f, rx = 0.17f, ry = 0.155f, startDeg = 90f, endDeg = -20f, steps = 6).drop(1),
        ),
        '9' to listOf(
            arc(cx = 0.49f, cy = 0.37f, rx = 0.20f, ry = 0.19f, startDeg = -10f, endDeg = -360f, steps = 16) +
                line(0.69f, 0.37f, 0.69f, 0.58f, steps = 5).drop(1) +
                arc(cx = 0.47f, cy = 0.58f, rx = 0.22f, ry = 0.22f, startDeg = 0f, endDeg = 130f, steps = 8).drop(1),
        ),
    )

    private fun remapX(strokes: List<List<StrokePoint>>, minX: Float, maxX: Float): List<List<StrokePoint>> {
        val srcMin = 0.18f
        val srcMax = 0.82f
        val scale = (maxX - minX) / (srcMax - srcMin)
        return strokes.map { s ->
            s.map { pt ->
                StrokePoint(
                    x = (minX + (pt.x - srcMin) * scale).coerceIn(0.08f, 0.94f),
                    y = pt.y,
                )
            }
        }
    }

    /** Vrai si le graphème (1 ou 2 lettres présentes dans la table) peut être tracé sur l'ardoise. */
    fun isTraceable(graphemeOrChar: String): Boolean {
        val disp = Progression.displayToken(graphemeOrChar).lowercase()
        return disp.length in 1..2 && disp.all { it in strokesByChar }
    }

    /** Retourne les traits normalisés d'une lettre ou d'un digramme, en capitales, ou d'un chiffre. */
    fun strokesFor(graphemeOrChar: String): List<List<StrokePoint>> {
        val disp = Progression.displayToken(graphemeOrChar).lowercase()
        if (disp.length == 1) {
            strokesByChar[disp[0]]?.let { return it }
        }
        if (disp.length == 2) {
            val left = strokesByChar[disp[0]]
            val right = strokesByChar[disp[1]]
            if (left != null && right != null) {
                return remapX(left, 0.08f, 0.48f) + remapX(right, 0.52f, 0.92f)
            }
        }
        return listOf(line(0.50f, 0.20f, 0.50f, 0.80f, steps = 10))
    }
}
