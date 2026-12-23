package com.ivanherboch.klemo.content

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Point normalisé (0..1) d'un tracé de lettre. */
data class StrokePoint(val x: Float, val y: Float)

/**
 * Trajectoires script scolaires normalisées (0..1) pour les 26 lettres de l'alphabet,
 * les lettres accentuées (`é, è, ê, ç`) et les graphèmes à 2 lettres (ex. `ou, ch, on, gn`).
 *
 * Repères verticaux cohérents avec `LetterTracingCanvas` :
 * - ciel : `0.18`
 * - herbe : `0.38`
 * - terre : `0.80`
 * - sous-sol (jambages `g, j, p, q, y`) : `0.93`
 *
 * Pur Kotlin, zéro dépendance Android.
 */
object LetterStrokes {
    private fun arc(
        cx: Float,
        cy: Float,
        rx: Float,
        ry: Float,
        startDeg: Float,
        endDeg: Float,
        steps: Int = 14,
    ): List<StrokePoint> = (0..steps).map { i ->
        val t = startDeg + (endDeg - startDeg) * (i.toFloat() / steps)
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

    private fun dotAt(x: Float, y: Float): List<StrokePoint> =
        listOf(StrokePoint(x, y - 0.02f), StrokePoint(x, y), StrokePoint(x, y + 0.02f))

    /** Tracés unitaires script pour chaque lettre `a..z` ainsi que `é, è, ê, ç`. */
    private val singleCharStrokes: Map<Char, List<List<StrokePoint>>> = mapOf(
        // Étape 1 (tracés déjà validés)
        'a' to listOf(
            arc(cx = 0.45f, cy = 0.58f, rx = 0.19f, ry = 0.21f, startDeg = -35f, endDeg = -395f, steps = 16),
            line(0.64f, 0.37f, 0.64f, 0.80f, steps = 10),
        ),
        'i' to listOf(
            line(0.50f, 0.42f, 0.50f, 0.80f, steps = 10),
            dotAt(0.50f, 0.26f),
        ),
        'l' to listOf(
            line(0.50f, 0.18f, 0.50f, 0.80f, steps = 14),
        ),
        'o' to listOf(
            arc(cx = 0.50f, cy = 0.55f, rx = 0.23f, ry = 0.24f, startDeg = -90f, endDeg = -450f, steps = 18),
        ),
        'r' to listOf(
            line(0.38f, 0.38f, 0.38f, 0.80f, steps = 10),
            arc(cx = 0.54f, cy = 0.52f, rx = 0.16f, ry = 0.14f, startDeg = 180f, endDeg = 325f, steps = 10),
        ),
        'u' to listOf(
            line(0.31f, 0.38f, 0.31f, 0.62f, steps = 6) +
                arc(cx = 0.50f, cy = 0.62f, rx = 0.19f, ry = 0.18f, startDeg = 180f, endDeg = 0f, steps = 10).drop(1),
            line(0.69f, 0.38f, 0.69f, 0.80f, steps = 10),
        ),
        'm' to listOf(
            line(0.20f, 0.40f, 0.20f, 0.80f, steps = 9),
            arc(cx = 0.35f, cy = 0.53f, rx = 0.15f, ry = 0.13f, startDeg = 180f, endDeg = 360f, steps = 8) +
                line(0.50f, 0.53f, 0.50f, 0.80f, steps = 6).drop(1),
            arc(cx = 0.65f, cy = 0.53f, rx = 0.15f, ry = 0.13f, startDeg = 180f, endDeg = 360f, steps = 8) +
                line(0.80f, 0.53f, 0.80f, 0.80f, steps = 6).drop(1),
        ),
        'é' to listOf(
            line(0.30f, 0.58f, 0.70f, 0.58f, steps = 7) +
                arc(cx = 0.50f, cy = 0.58f, rx = 0.20f, ry = 0.20f, startDeg = 0f, endDeg = -315f, steps = 14).drop(1),
            line(0.60f, 0.20f, 0.46f, 0.33f, steps = 6),
        ),
        's' to listOf(
            arc(cx = 0.50f, cy = 0.45f, rx = 0.16f, ry = 0.11f, startDeg = -25f, endDeg = -255f, steps = 9) +
                arc(cx = 0.50f, cy = 0.68f, rx = 0.17f, ry = 0.12f, startDeg = -75f, endDeg = 155f, steps = 9).drop(1),
        ),

        // Lettres restantes de l'alphabet + accents
        // Miroir b : grande barre gauche D'ABORD (trait 0), puis ventre à droite (trait 1).
        'b' to listOf(
            line(0.33f, 0.18f, 0.33f, 0.80f, steps = 12),
            arc(cx = 0.51f, cy = 0.59f, rx = 0.18f, ry = 0.21f, startDeg = -180f, endDeg = 180f, steps = 16),
        ),
        'c' to listOf(
            arc(cx = 0.52f, cy = 0.59f, rx = 0.21f, ry = 0.21f, startDeg = -40f, endDeg = -320f, steps = 14),
        ),
        // Miroir d : ventre rond à gauche D'ABORD (trait 0), puis grande barre droite (trait 1).
        'd' to listOf(
            arc(cx = 0.47f, cy = 0.59f, rx = 0.18f, ry = 0.21f, startDeg = -35f, endDeg = -395f, steps = 16),
            line(0.65f, 0.18f, 0.65f, 0.80f, steps = 12),
        ),
        'e' to listOf(
            line(0.30f, 0.58f, 0.70f, 0.58f, steps = 7) +
                arc(cx = 0.50f, cy = 0.58f, rx = 0.20f, ry = 0.20f, startDeg = 0f, endDeg = -315f, steps = 14).drop(1),
        ),
        'è' to listOf(
            line(0.30f, 0.58f, 0.70f, 0.58f, steps = 7) +
                arc(cx = 0.50f, cy = 0.58f, rx = 0.20f, ry = 0.20f, startDeg = 0f, endDeg = -315f, steps = 14).drop(1),
            line(0.42f, 0.20f, 0.56f, 0.33f, steps = 6),
        ),
        'ê' to listOf(
            line(0.30f, 0.58f, 0.70f, 0.58f, steps = 7) +
                arc(cx = 0.50f, cy = 0.58f, rx = 0.20f, ry = 0.20f, startDeg = 0f, endDeg = -315f, steps = 14).drop(1),
            line(0.38f, 0.32f, 0.50f, 0.20f, steps = 5) +
                line(0.50f, 0.20f, 0.62f, 0.32f, steps = 5).drop(1),
        ),
        'f' to listOf(
            arc(cx = 0.58f, cy = 0.28f, rx = 0.12f, ry = 0.10f, startDeg = -20f, endDeg = -180f, steps = 8) +
                line(0.46f, 0.28f, 0.46f, 0.80f, steps = 11).drop(1),
            line(0.32f, 0.44f, 0.64f, 0.44f, steps = 7),
        ),
        'g' to listOf(
            arc(cx = 0.48f, cy = 0.57f, rx = 0.19f, ry = 0.19f, startDeg = -35f, endDeg = -395f, steps = 16),
            line(0.67f, 0.38f, 0.67f, 0.76f, steps = 8) +
                arc(cx = 0.49f, cy = 0.76f, rx = 0.18f, ry = 0.17f, startDeg = 0f, endDeg = 165f, steps = 10).drop(1),
        ),
        'h' to listOf(
            line(0.31f, 0.18f, 0.31f, 0.80f, steps = 12),
            arc(cx = 0.49f, cy = 0.54f, rx = 0.18f, ry = 0.16f, startDeg = 180f, endDeg = 360f, steps = 10) +
                line(0.67f, 0.54f, 0.67f, 0.80f, steps = 6).drop(1),
        ),
        'j' to listOf(
            line(0.55f, 0.38f, 0.55f, 0.78f, steps = 9) +
                arc(cx = 0.42f, cy = 0.78f, rx = 0.13f, ry = 0.15f, startDeg = 0f, endDeg = 165f, steps = 9).drop(1),
            dotAt(0.55f, 0.25f),
        ),
        'k' to listOf(
            line(0.33f, 0.18f, 0.33f, 0.80f, steps = 12),
            line(0.66f, 0.38f, 0.34f, 0.60f, steps = 7) +
                line(0.34f, 0.60f, 0.68f, 0.80f, steps = 7).drop(1),
        ),
        'n' to listOf(
            line(0.31f, 0.38f, 0.31f, 0.80f, steps = 9),
            arc(cx = 0.50f, cy = 0.54f, rx = 0.19f, ry = 0.16f, startDeg = 180f, endDeg = 360f, steps = 10) +
                line(0.69f, 0.54f, 0.69f, 0.80f, steps = 6).drop(1),
        ),
        // Miroir p : barre gauche descendante D'ABORD (trait 0), puis ventre à droite (trait 1).
        'p' to listOf(
            line(0.34f, 0.38f, 0.34f, 0.93f, steps = 12),
            arc(cx = 0.52f, cy = 0.59f, rx = 0.18f, ry = 0.21f, startDeg = -180f, endDeg = 180f, steps = 16),
        ),
        // Miroir q : rond à gauche D'ABORD (trait 0), puis barre droite descendante (trait 1).
        'q' to listOf(
            arc(cx = 0.47f, cy = 0.59f, rx = 0.18f, ry = 0.21f, startDeg = -35f, endDeg = -395f, steps = 16),
            line(0.65f, 0.38f, 0.65f, 0.93f, steps = 12),
        ),
        't' to listOf(
            line(0.49f, 0.22f, 0.49f, 0.70f, steps = 10) +
                arc(cx = 0.59f, cy = 0.70f, rx = 0.10f, ry = 0.10f, startDeg = 180f, endDeg = 35f, steps = 7).drop(1),
            line(0.33f, 0.39f, 0.65f, 0.39f, steps = 7),
        ),
        'v' to listOf(
            line(0.28f, 0.38f, 0.50f, 0.80f, steps = 9) +
                line(0.50f, 0.80f, 0.72f, 0.38f, steps = 9).drop(1),
        ),
        'w' to listOf(
            line(0.18f, 0.38f, 0.34f, 0.80f, steps = 7) +
                line(0.34f, 0.80f, 0.50f, 0.46f, steps = 6).drop(1) +
                line(0.50f, 0.46f, 0.66f, 0.80f, steps = 6).drop(1) +
                line(0.66f, 0.80f, 0.82f, 0.38f, steps = 7).drop(1),
        ),
        'x' to listOf(
            line(0.30f, 0.38f, 0.70f, 0.80f, steps = 10),
            line(0.70f, 0.38f, 0.30f, 0.80f, steps = 10),
        ),
        'y' to listOf(
            line(0.29f, 0.38f, 0.50f, 0.77f, steps = 8),
            line(0.71f, 0.38f, 0.42f, 0.93f, steps = 12),
        ),
        'z' to listOf(
            line(0.28f, 0.38f, 0.72f, 0.38f, steps = 8) +
                line(0.72f, 0.38f, 0.28f, 0.80f, steps = 10).drop(1) +
                line(0.28f, 0.80f, 0.72f, 0.80f, steps = 8).drop(1),
        ),
        'ç' to listOf(
            arc(cx = 0.52f, cy = 0.56f, rx = 0.20f, ry = 0.19f, startDeg = -40f, endDeg = -320f, steps = 14),
            arc(cx = 0.52f, cy = 0.84f, rx = 0.08f, ry = 0.09f, startDeg = -110f, endDeg = 135f, steps = 8),
        ),
    )

    /**
     * Tracés unitaires en majuscules d'imprimerie (capitales bâton) pour `A..Z` ainsi que `É, È, Ê, Ç`.
     * Proportions : ciel `0.18`, ligne médiane `0.49`, terre `0.80` (cédille `Ç` sous la ligne).
     */
    private val upperCharStrokes: Map<Char, List<List<StrokePoint>>> = mapOf(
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
            arc(cx = 0.50f, cy = 0.34f, rx = 0.19f, ry = 0.16f, startDeg = -25f, endDeg = -255f, steps = 11) +
                arc(cx = 0.50f, cy = 0.64f, rx = 0.20f, ry = 0.16f, startDeg = -75f, endDeg = 155f, steps = 11).drop(1),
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
        return disp.length in 1..2 && disp.all { it in singleCharStrokes && it in upperCharStrokes }
    }

    /**
     * Indice du trait représentant la barre droite pour les lettres miroirs minuscules (`b, d, p, q`).
     * Retourne `null` en majuscules (`uppercase = true`) car `B, D, P, Q` ne sont pas des lettres miroirs.
     */
    fun stemStrokeIndex(graphemeOrChar: String, uppercase: Boolean = false): Int? {
        if (uppercase) return null
        return when (Progression.displayToken(graphemeOrChar).lowercase()) {
            "b", "p" -> 0
            "d", "q" -> 1
            else -> null
        }
    }

    /** Retourne les traits normalisés (majuscules bâton si [uppercase], sinon script) pour une lettre ou un digramme. */
    fun strokesFor(graphemeOrChar: String, uppercase: Boolean = false): List<List<StrokePoint>> {
        val disp = Progression.displayToken(graphemeOrChar).lowercase()
        val table = if (uppercase) upperCharStrokes else singleCharStrokes
        if (disp.length == 1) {
            table[disp[0]]?.let { return it }
        }
        if (disp.length == 2) {
            val left = table[disp[0]]
            val right = table[disp[1]]
            if (left != null && right != null) {
                return remapX(left, 0.08f, 0.48f) + remapX(right, 0.52f, 0.92f)
            }
        }
        return listOf(line(0.50f, 0.20f, 0.50f, 0.80f, steps = 10))
    }
}
