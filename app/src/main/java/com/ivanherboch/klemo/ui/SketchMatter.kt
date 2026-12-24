package com.ivanherboch.klemo.ui

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate

// Les aliments, les matières, les outils, le tri, les dangers et les solides.

// ---- Aliments et matières premières ----

internal fun Square.egg() {
    floor(0.5f)
    blob(Color(0xFFF7E0C4), 0.5f to 0.1f, 0.7f to 0.28f, 0.79f to 0.58f, 0.68f to 0.82f, 0.5f to 0.89f, 0.32f to 0.82f, 0.21f to 0.58f, 0.3f to 0.28f, thick = 0.02f)
    scope.glint(at(0.4f, 0.34f), 0.24f * side)
}

internal fun Square.milk() {
    floor(0.44f)
    polygon(Pane, 0.4f to 0.14f, 0.6f to 0.14f, 0.6f to 0.28f, 0.7f to 0.42f, 0.7f to 0.91f, 0.3f to 0.91f, 0.3f to 0.42f, 0.4f to 0.28f, corner = 0.05f)
    polygon(Color.White, 0.42f to 0.3f, 0.58f to 0.3f, 0.67f to 0.44f, 0.67f to 0.88f, 0.33f to 0.88f, 0.33f to 0.44f, corner = 0.04f)
    block(Ocean, 0.37f, 0.07f, 0.26f, 0.1f, corner = 0.03f, thick = 0.014f)
    block(Ocean.lit(0.3f), 0.3f, 0.55f, 0.4f, 0.2f, corner = 0.02f, thick = 0f)
    // Une petite tête de vache sur l'étiquette.
    circle(Color.White, 0.5f, 0.64f, 0.065f)
    oval(Rosy, 0.5f, 0.685f, 0.1f, 0.055f)
    for (s in listOf(-1f, 1f)) {
        circle(Midnight, 0.5f + s * 0.024f, 0.63f, 0.01f)
        oval(Color(0xFF9A6236), 0.5f + s * 0.08f, 0.615f, 0.06f, 0.035f)
    }
}

internal fun Square.meat() {
    floor(0.7f, 0.86f)
    val meat = Color(0xFFD9604F)
    blob(Color(0xFFFFE6D8), 0.1f to 0.5f, 0.24f to 0.24f, 0.54f to 0.17f, 0.84f to 0.3f, 0.9f to 0.56f, 0.72f to 0.76f, 0.42f to 0.8f, 0.2f to 0.72f, thick = 0.03f)
    blob(meat, 0.17f to 0.5f, 0.29f to 0.3f, 0.54f to 0.24f, 0.78f to 0.35f, 0.83f to 0.55f, 0.69f to 0.69f, 0.43f to 0.73f, 0.25f to 0.66f)
    curve(Color(0xFFFFE6D8), 0.5f to 0.32f, 0.66f to 0.4f, 0.72f to 0.55f, 0.022f)
    curve(Color(0xFFFFE6D8), 0.4f to 0.64f, 0.54f to 0.62f, 0.6f to 0.52f, 0.02f)
    circle(Paper, 0.35f, 0.47f, 0.075f)
    circle(Color(0xFFE9C9A4), 0.35f, 0.47f, 0.04f)
}

internal fun Square.carrot() {
    for ((x, y) in listOf(0.7f to 0.08f, 0.84f to 0.1f, 0.92f to 0.22f, 0.9f to 0.34f)) {
        line(Leafy.deep(0.1f), 0.68f to 0.32f, x to y, 0.022f)
        circle(Leafy, x, y, 0.05f)
    }
    blob(Tangerine, 0.62f to 0.25f, 0.76f to 0.38f, 0.66f to 0.56f, 0.4f to 0.76f, 0.08f to 0.93f, 0.24f to 0.6f, 0.44f to 0.34f, thick = 0.022f)
    for ((from, to) in listOf((0.52f to 0.32f) to (0.59f to 0.38f), (0.64f to 0.56f) to (0.55f to 0.49f), (0.34f to 0.5f) to (0.42f to 0.56f), (0.42f to 0.72f) to (0.35f to 0.66f))) line(Tangerine.deep(0.3f), from, to, 0.015f)
}

internal fun Square.honey() {
    floor(0.6f)
    block(Color(0xFFF2AE2E), 0.22f, 0.26f, 0.56f, 0.64f, corner = 0.12f, thick = 0.022f)
    block(Buttery, 0.2f, 0.15f, 0.6f, 0.13f, corner = 0.04f, thick = 0.018f)
    block(Paper, 0.3f, 0.46f, 0.4f, 0.27f, corner = 0.03f, thick = 0f)
    oval(Color(0xFFD9ECFB), 0.47f, 0.53f, 0.09f, 0.08f)
    oval(Sunny, 0.5f, 0.61f, 0.18f, 0.115f)
    for (x in listOf(0.465f, 0.515f)) line(Midnight, x to 0.57f, x to 0.65f, 0.018f)
    circle(Midnight, 0.565f, 0.6f, 0.011f)
    line(Color.White, 0.27f to 0.38f, 0.27f to 0.76f, 0.026f, alpha = 0.6f)
}

internal fun Square.wheat() {
    val gold = Color(0xFFE9B23C)
    for ((x, tilt) in listOf(0.3f to -14f, 0.7f to 14f, 0.5f to 0f)) scope.rotate(tilt, at(0.5f, 0.95f)) {
        line(gold.deep(0.16f), 0.5f to 0.94f, 0.5f to 0.2f, 0.02f)
        for (i in 0..4) for (s in listOf(-1f, 1f)) leaf(gold.lit(if (x == 0.5f) 0.1f else 0f), 0.5f + s * 0.045f, 0.2f + i * 0.085f, 0.12f, s * -52f)
        leaf(gold, 0.5f, 0.12f, 0.13f, 90f)
    }
    block(Cherry, 0.42f, 0.7f, 0.16f, 0.06f, corner = 0.02f, thick = 0.012f)
}

internal fun Square.log() {
    val bark = Color(0xFF8A5A33)
    floor(0.86f, 0.84f)
    fun one(x: Float, y: Float) {
        block(bark, x, y - 0.13f, 0.6f, 0.26f, corner = 0.12f, thick = 0.022f)
        for ((from, length) in listOf(0.3f to 0.2f, 0.36f to 0.16f)) line(bark.deep(0.3f), x + from to y - 0.05f + (from - 0.3f) * 1.6f, x + from + length to y - 0.05f + (from - 0.3f) * 1.6f, 0.014f)
        circle(WoodLight, x + 0.13f, y, 0.12f)
        for (radius in listOf(0.085f, 0.045f)) scope.drawCircle(Wood.deep(0.1f), radius * side, at(x + 0.13f, y), style = Stroke(0.014f * side))
        circle(Wood.deep(0.1f), x + 0.13f, y, 0.012f)
    }
    one(0.04f, 0.68f)
    one(0.36f, 0.68f)
    one(0.2f, 0.4f)
}

internal fun Square.wool() {
    floor(0.62f)
    curve(Cherry.deep(0.1f), 0.66f to 0.84f, 0.98f to 0.98f, 0.94f to 0.7f, 0.028f)
    line(SteelDark, 0.16f to 0.06f, 0.62f to 0.6f, 0.026f)
    line(SteelDark, 0.84f to 0.06f, 0.38f to 0.6f, 0.026f)
    for (x in listOf(0.16f, 0.84f)) ball(Sunny, x, 0.06f, 0.04f)
    disc(Cherry, 0.5f, 0.56f, 0.34f, thick = 0.022f)
    val yarn = Cherry.lit(0.32f)
    for (dy in listOf(-0.16f, -0.06f, 0.04f)) curve(yarn, 0.2f to 0.6f + dy, 0.42f to 0.36f + dy, 0.74f to 0.42f + dy, 0.016f)
    for (dx in listOf(0f, 0.08f, 0.16f)) curve(yarn, 0.42f + dx to 0.86f, 0.72f + dx * 0.4f to 0.8f, 0.8f to 0.56f + dx * 0.5f, 0.016f)
}

internal fun Square.dough() {
    floor(0.8f, 0.88f)
    block(Wood, 0.06f, 0.7f, 0.88f, 0.14f, corner = 0.04f, thick = 0.022f)
    blob(Color(0xFFF3DDAE), 0.16f to 0.68f, 0.24f to 0.48f, 0.46f to 0.38f, 0.7f to 0.46f, 0.82f to 0.68f, 0.5f to 0.74f, thick = 0.018f)
    curve(Color(0xFFD9BC82), 0.36f to 0.54f, 0.46f to 0.48f, 0.56f to 0.55f, 0.016f)
    scope.rotate(-16f, at(0.55f, 0.26f)) {
        line(WoodDark, 0.18f to 0.26f, 0.92f to 0.26f, 0.05f)
        block(WoodLight, 0.28f, 0.18f, 0.54f, 0.16f, corner = 0.05f, thick = 0.018f)
    }
}

internal fun Square.ingredients() {
    floor(0.9f)
    // La farine, le beurre et deux œufs.
    block(Paper, 0.1f, 0.18f, 0.36f, 0.6f, corner = 0.03f, thick = 0.02f)
    rect(PaperLine, 0.1f, 0.18f, 0.36f, 0.09f, corner = 0.02f)
    for (i in 0..2) for (s in listOf(-1f, 1f)) leaf(Color(0xFFE9B23C), 0.28f + s * 0.035f, 0.42f + i * 0.07f, 0.1f, s * -50f)
    line(Color(0xFFD9A24E), 0.28f to 0.38f, 0.28f to 0.68f, 0.014f)
    block(Color(0xFFFFE07A), 0.53f, 0.52f, 0.4f, 0.18f, corner = 0.03f, thick = 0.03f)
    line(Color(0xFFE9C04E), 0.65f to 0.54f, 0.65f to 0.69f, 0.012f)
    for ((x, y) in listOf(0.53f to 0.83f, 0.72f to 0.85f)) blob(Color(0xFFF7E0C4), x to y - 0.13f, x + 0.085f to y - 0.02f, x + 0.06f to y + 0.06f, x to y + 0.08f, x - 0.06f to y + 0.06f, x - 0.085f to y - 0.02f, thick = 0.012f)
}

// ---- Matières et expériences ----

internal fun Square.nail() = scope.rotate(28f, at(0.5f, 0.5f)) {
    polygon(Steel.deep(0.1f), 0.455f to 0.16f, 0.545f to 0.16f, 0.545f to 0.8f, 0.5f to 0.95f, 0.455f to 0.8f, corner = 0.006f)
    line(Color.White, 0.478f to 0.2f, 0.478f to 0.78f, 0.014f, alpha = 0.8f)
    block(Steel, 0.34f, 0.07f, 0.32f, 0.08f, corner = 0.035f, thick = 0.018f)
    for (y in listOf(0.2f, 0.24f, 0.28f)) line(SteelDark, 0.46f to y, 0.54f to y, 0.01f)
}

internal fun Square.magnet() {
    floor(0.6f)
    fun horseshoe(color: Color, dy: Float) {
        arc(color, 0.5f, 0.4f + dy, 0.26f, 180f, 180f, 0.18f)
        for (x in listOf(0.24f, 0.76f)) rect(color, x - 0.09f, 0.4f + dy, 0.18f, 0.34f, corner = 0f)
    }
    horseshoe(Cherry.deep(0.36f), 0.025f)
    for (x in listOf(0.24f, 0.76f)) block(Steel, x - 0.09f, 0.7f, 0.18f, 0.16f, corner = 0.015f, thick = 0.025f)
    horseshoe(Cherry, 0f)
    arc(Color.White, 0.5f, 0.4f, 0.3f, 200f, 60f, 0.022f)
    for ((x, y) in listOf(0.4f to 0.8f, 0.6f to 0.8f, 0.5f to 0.9f)) line(Sunny, x to y, x to y + 0.001f, 0.03f)
}

internal fun Square.spoon() = scope.rotate(32f, at(0.5f, 0.5f)) {
    block(Steel, 0.465f, 0.42f, 0.07f, 0.52f, corner = 0.03f, thick = 0.014f)
    blob(Steel, 0.5f to 0.04f, 0.62f to 0.12f, 0.64f to 0.28f, 0.54f to 0.44f, 0.46f to 0.44f, 0.36f to 0.28f, 0.38f to 0.12f, thick = 0.018f)
    oval(SteelDark, 0.5f, 0.23f, 0.18f, 0.28f, alpha = 0.35f)
    line(Color.White, 0.44f to 0.14f, 0.43f to 0.26f, 0.024f, alpha = 0.9f)
}

internal fun Square.key() = scope.rotate(-38f, at(0.5f, 0.5f)) {
    val brass = Sunny.deep(0.1f)
    block(brass, 0.4f, 0.455f, 0.54f, 0.09f, corner = 0.03f, thick = 0.018f)
    for (x in listOf(0.72f, 0.84f)) block(brass, x, 0.53f, 0.07f, 0.13f, corner = 0.015f, thick = 0.018f)
    scope.drawCircle(brass.deep(0.36f), 0.15f * side, at(0.24f, 0.518f), style = Stroke(0.1f * side))
    scope.drawCircle(brass, 0.15f * side, at(0.24f, 0.5f), style = Stroke(0.1f * side))
    arc(Color.White, 0.24f, 0.5f, 0.165f, 190f, 70f, 0.018f)
}

internal fun Square.cork() {
    floor(0.46f)
    val bark = Color(0xFFD8A46A)
    wedge(bark, 0.28f to 0.2f, 0.72f to 0.2f, 0.67f to 0.9f, 0.33f to 0.9f, corner = 0.05f)
    oval(bark.lit(0.35f), 0.5f, 0.21f, 0.43f, 0.13f)
    for ((x, y) in listOf(0.4f to 0.4f, 0.57f to 0.46f, 0.46f to 0.58f, 0.6f to 0.7f, 0.4f to 0.76f, 0.52f to 0.33f, 0.52f to 0.84f)) oval(bark.deep(0.3f), x, y, 0.045f, 0.025f)
}

internal fun Square.sugar() {
    floor(0.74f, 0.86f)
    fun lump(x: Float, y: Float) = cuboid(Color(0xFFF4F6FB), x, y, 0.32f, 0.24f, 0.13f)
    lump(0.08f, 0.6f)
    lump(0.48f, 0.6f)
    lump(0.28f, 0.33f)
}

internal fun Square.windowPane() {
    block(Wood, 0.1f, 0.08f, 0.8f, 0.8f, corner = 0.03f, thick = 0.025f, shadow = true)
    for (x in listOf(0.17f, 0.525f)) for (y in listOf(0.15f, 0.505f)) {
        rect(Pane, x, y, 0.305f, 0.305f, corner = 0.01f)
        line(Color.White, x + 0.05f to y + 0.2f, x + 0.2f to y + 0.05f, 0.03f, alpha = 0.85f)
        line(Color.White, x + 0.13f to y + 0.24f, x + 0.24f to y + 0.13f, 0.018f, alpha = 0.7f)
    }
}

internal fun Square.balloon() {
    curve(SteelDark, 0.5f to 0.72f, 0.4f to 0.84f, 0.54f to 0.97f, 0.014f)
    polygon(Cherry.deep(0.2f), 0.5f to 0.66f, 0.56f to 0.75f, 0.44f to 0.75f, corner = 0.01f)
    blob(Cherry, 0.5f to 0.05f, 0.73f to 0.14f, 0.8f to 0.36f, 0.68f to 0.58f, 0.5f to 0.7f, 0.32f to 0.58f, 0.2f to 0.36f, 0.27f to 0.14f, thick = 0.012f)
    scope.glint(at(0.36f, 0.22f), 0.3f * side)
}

internal fun Square.pinwheel() {
    line(Wood, 0.5f to 0.42f, 0.5f to 0.95f, 0.045f)
    for ((index, color) in listOf(Cherry, Sunny, Ocean, Leafy).withIndex()) scope.rotate(index * 90f, at(0.5f, 0.4f)) {
        wedge(color, 0.5f to 0.4f, 0.5f to 0.04f, 0.78f to 0.14f, corner = 0.02f, thick = 0.012f)
        polygon(color.deep(0.18f), 0.5f to 0.4f, 0.5f to 0.04f, 0.6f to 0.24f, corner = 0.015f)
    }
    ball(Paper, 0.5f, 0.4f, 0.05f)
}

internal fun Square.iceCube() {
    oval(Water, 0.5f, 0.88f, 0.8f, 0.12f, alpha = 0.4f)
    cuboid(Color(0xFFC4E6FA), 0.16f, 0.32f, 0.5f, 0.5f, 0.2f)
    line(Color.White, 0.24f to 0.42f, 0.24f to 0.64f, 0.04f, alpha = 0.95f)
    line(Color.White, 0.36f to 0.7f, 0.52f to 0.5f, 0.02f, alpha = 0.8f)
    droplet(0.78f, 0.86f, 0.12f)
}

internal fun Square.waterPuddle() {
    blob(Water.deep(0.14f), 0.06f to 0.64f, 0.2f to 0.5f, 0.46f to 0.5f, 0.72f to 0.45f, 0.94f to 0.6f, 0.84f to 0.76f, 0.56f to 0.76f, 0.34f to 0.84f, 0.14f to 0.78f)
    blob(Water, 0.06f to 0.62f, 0.2f to 0.48f, 0.46f to 0.48f, 0.72f to 0.43f, 0.94f to 0.58f, 0.84f to 0.74f, 0.56f to 0.74f, 0.34f to 0.82f, 0.14f to 0.76f)
    curve(Color.White, 0.2f to 0.6f, 0.32f to 0.53f, 0.44f to 0.58f, 0.022f, alpha = 0.85f)
    curve(Color.White, 0.6f to 0.63f, 0.72f to 0.58f, 0.8f to 0.62f, 0.018f, alpha = 0.85f)
    droplet(0.5f, 0.38f, 0.17f)
    droplet(0.7f, 0.3f, 0.12f)
}

internal fun Square.steam() {
    floor(0.7f)
    for ((x, top) in listOf(0.32f to 0.1f, 0.5f to 0.02f, 0.68f to 0.1f)) {
        val middle = (top + 0.42f) / 2f
        curve(PaperLine, x to 0.42f, x - 0.09f to (middle + 0.42f) / 2f, x to middle, 0.035f)
        curve(PaperLine, x to middle, x + 0.09f to (middle + top) / 2f, x to top, 0.035f)
    }
    for (x in listOf(0.08f, 0.8f)) block(Midnight.lit(0.2f), x, 0.56f, 0.12f, 0.07f, corner = 0.03f, thick = 0.01f)
    block(Cherry, 0.17f, 0.5f, 0.66f, 0.36f, corner = 0.07f, thick = 0.022f)
    block(Steel, 0.14f, 0.47f, 0.72f, 0.07f, corner = 0.03f, thick = 0.012f)
    for ((x, r) in listOf(0.3f to 0.032f, 0.44f to 0.04f, 0.58f to 0.03f, 0.7f to 0.038f)) circle(Water.lit(0.2f), x, 0.46f, r)
    for (x in listOf(0.32f, 0.5f, 0.68f)) flame(Tangerine, x, 0.965f, 0.07f)
}

internal fun Square.rainCloud() {
    cloud(0.5f, 0.34f, 2.4f, Color(0xFFC3CEE0))
    for ((x, y) in listOf(0.24f to 0.64f, 0.42f to 0.6f, 0.6f to 0.64f, 0.78f to 0.6f, 0.33f to 0.86f, 0.51f to 0.83f, 0.69f to 0.87f)) droplet(x, y, 0.15f)
}

// ---- Tri et économies ----

internal fun Square.plasticBottle() {
    floor(0.36f)
    block(Ocean, 0.43f, 0.04f, 0.14f, 0.08f, corner = 0.02f, thick = 0.012f)
    blob(Pane, 0.44f to 0.12f, 0.56f to 0.12f, 0.6f to 0.24f, 0.67f to 0.36f, 0.64f to 0.58f, 0.67f to 0.84f, 0.6f to 0.92f, 0.4f to 0.92f, 0.33f to 0.84f, 0.36f to 0.58f, 0.33f to 0.36f, 0.4f to 0.24f, thick = 0.014f)
    block(Ocean.lit(0.2f), 0.345f, 0.42f, 0.31f, 0.2f, corner = 0.01f, thick = 0f)
    droplet(0.5f, 0.6f, 0.14f, Color.White)
    for (y in listOf(0.7f, 0.77f, 0.84f)) curve(Water, 0.37f to y, 0.5f to y + 0.03f, 0.63f to y, 0.012f)
}

internal fun Square.jar() {
    floor(0.5f)
    block(Pane, 0.24f, 0.24f, 0.52f, 0.66f, corner = 0.1f, thick = 0.02f)
    block(SteelDark, 0.25f, 0.12f, 0.5f, 0.12f, corner = 0.03f, thick = 0.018f)
    line(Color.White, 0.32f to 0.36f, 0.32f to 0.76f, 0.04f, alpha = 0.95f)
    line(Color.White, 0.41f to 0.36f, 0.41f to 0.5f, 0.022f, alpha = 0.85f)
}

internal fun Square.cardboardBox() {
    floor(0.8f)
    closedCarton(0.12f, 0.24f, 0.76f, 0.66f)
}

internal fun Square.peel() {
    floor(0.8f, 0.86f)
    val skin = Sunny
    fun flap(vararg points: Pair<Float, Float>) = blob(skin, *points, thick = 0.016f)
    flap(0.5f to 0.42f, 0.3f to 0.48f, 0.06f to 0.74f, 0.1f to 0.82f, 0.32f to 0.68f, 0.52f to 0.6f)
    flap(0.5f to 0.42f, 0.7f to 0.48f, 0.94f to 0.74f, 0.9f to 0.82f, 0.68f to 0.68f, 0.48f to 0.6f)
    blob(Color(0xFFFFF0B8), 0.46f to 0.52f, 0.28f to 0.62f, 0.14f to 0.78f, 0.34f to 0.66f, 0.5f to 0.6f)
    blob(Color(0xFFFFF0B8), 0.54f to 0.52f, 0.72f to 0.62f, 0.86f to 0.78f, 0.66f to 0.66f, 0.5f to 0.6f)
    flap(0.43f to 0.4f, 0.57f to 0.4f, 0.6f to 0.66f, 0.55f to 0.86f, 0.45f to 0.86f, 0.4f to 0.66f)
    block(Color(0xFF9A7A2E), 0.455f, 0.18f, 0.09f, 0.26f, corner = 0.03f, thick = 0.012f)
}

internal fun Square.tap(isOn: Boolean) {
    val metal = Color(0xFFA9B6CC)
    fun pipe(color: Color, dy: Float) {
        line(color, 0.16f to 0.4f + dy, 0.56f to 0.4f + dy, 0.13f)
        curve(color, 0.56f to 0.4f + dy, 0.74f to 0.4f + dy, 0.74f to 0.56f + dy, 0.13f)
    }
    block(metal.deep(0.2f), 0.04f, 0.26f, 0.09f, 0.3f, corner = 0.03f, thick = 0.018f)
    pipe(metal.deep(0.36f), 0.022f)
    pipe(metal, 0f)
    line(Color.White, 0.2f to 0.365f, 0.54f to 0.365f, 0.022f, alpha = 0.7f)
    line(metal.deep(0.2f), 0.4f to 0.32f, 0.4f to 0.18f, 0.05f)
    scope.rotate(if (isOn) -24f else 0f, at(0.4f, 0.15f)) { block(if (isOn) Leafy else Cherry, 0.24f, 0.11f, 0.32f, 0.09f, corner = 0.04f, thick = 0.016f) }
    if (isOn) {
        block(Water, 0.695f, 0.64f, 0.09f, 0.3f, corner = 0.03f, thick = 0f)
        line(Color.White, 0.725f to 0.67f, 0.725f to 0.86f, 0.014f, alpha = 0.8f)
        oval(Water, 0.74f, 0.94f, 0.4f, 0.07f)
        for ((x, y) in listOf(0.6f to 0.86f, 0.9f to 0.87f, 0.64f to 0.78f)) circle(Water, x, y, 0.02f)
    }
}

internal fun Square.litter() {
    val frame = Path().apply { addOval(Rect(at(0.04f, 0.46f), at(0.96f, 0.94f))) }
    scope.drawPath(frame, Grass)
    fun crumpled(x: Float, y: Float, scale: Float, color: Color) {
        blob(color, x - 0.12f * scale to y, x - 0.08f * scale to y - 0.1f * scale, x + 0.03f * scale to y - 0.13f * scale, x + 0.12f * scale to y - 0.04f * scale, x + 0.1f * scale to y + 0.08f * scale, x - 0.03f * scale to y + 0.11f * scale, thick = 0.014f)
        trail(color.deep(0.25f), 0.01f, x - 0.06f * scale to y - 0.02f * scale, x + 0.01f * scale to y - 0.05f * scale, x + 0.03f * scale to y + 0.04f * scale)
    }
    crumpled(0.3f, 0.62f, 1.1f, Paper)
    crumpled(0.72f, 0.78f, 0.9f, Paper)
    crumpled(0.5f, 0.52f, 0.7f, Rosy)
    scope.rotate(-24f, at(0.4f, 0.8f)) {
        block(Cherry, 0.32f, 0.75f, 0.18f, 0.1f, corner = 0.02f, thick = 0.012f)
        line(Color.White, 0.35f to 0.8f, 0.46f to 0.8f, 0.02f)
    }
    scope.rotate(68f, at(0.76f, 0.56f)) { block(Ocean, 0.68f, 0.52f, 0.17f, 0.1f, corner = 0.03f, thick = 0.012f) }
}

internal fun Square.bin() {
    floor(0.5f)
    wedge(Leafy, 0.24f to 0.28f, 0.76f to 0.28f, 0.69f to 0.9f, 0.31f to 0.9f, corner = 0.04f)
    for (x in listOf(0.39f, 0.5f, 0.61f)) line(Leafy.deep(0.28f), x to 0.38f, 0.5f + (x - 0.5f) * 0.8f to 0.82f, 0.022f)
    block(Leafy, 0.19f, 0.18f, 0.62f, 0.1f, corner = 0.04f, thick = 0.022f)
    block(Leafy.deep(0.2f), 0.41f, 0.1f, 0.18f, 0.08f, corner = 0.03f, thick = 0.012f)
}

// ---- Outils ----

internal fun Square.scissors() {
    for (s in listOf(-1f, 1f)) {
        polygon(if (s < 0) Steel else Steel.deep(0.12f), 0.5f + s * 0.03f to 0.58f, 0.5f - s * 0.2f to 0.05f, 0.5f - s * 0.09f to 0.1f, 0.5f + s * 0.1f to 0.54f, corner = 0.012f)
        line(Cherry.deep(0.36f), 0.5f + s * 0.05f to 0.58f, 0.5f + s * 0.12f to 0.68f, 0.07f)
        scope.drawOval(Cherry.deep(0.36f), at(0.5f + s * 0.2f - 0.12f, 0.645f), Size(0.24f, 0.29f) * side, style = Stroke(0.07f * side))
        scope.drawOval(Cherry, at(0.5f + s * 0.2f - 0.12f, 0.63f), Size(0.24f, 0.29f) * side, style = Stroke(0.07f * side))
    }
    ball(SteelDark, 0.5f, 0.5f, 0.035f)
}

internal fun Square.hammer() = scope.rotate(30f, at(0.5f, 0.5f)) {
    block(Wood, 0.45f, 0.26f, 0.11f, 0.7f, corner = 0.04f, thick = 0.018f)
    block(Cherry, 0.45f, 0.7f, 0.11f, 0.26f, corner = 0.04f, thick = 0.018f)
    wedge(SteelDark, 0.6f to 0.1f, 0.84f to 0.06f, 0.78f to 0.2f, 0.6f to 0.27f, corner = 0.02f, thick = 0.02f)
    block(SteelDark, 0.4f, 0.1f, 0.22f, 0.17f, corner = 0.02f, thick = 0.02f)
    block(SteelDark, 0.2f, 0.07f, 0.21f, 0.23f, corner = 0.03f, thick = 0.02f)
}

internal fun Square.broom() = scope.rotate(16f, at(0.5f, 0.5f)) {
    line(WoodDark, 0.5f to 0.03f, 0.5f to 0.62f, 0.05f)
    line(WoodLight, 0.49f to 0.05f, 0.49f to 0.6f, 0.014f)
    wedge(Color(0xFFE9B23C), 0.38f to 0.62f, 0.62f to 0.62f, 0.78f to 0.95f, 0.22f to 0.95f, corner = 0.03f, thick = 0.018f)
    for (x in listOf(-0.16f, -0.08f, 0f, 0.08f, 0.16f)) line(Color(0xFFB98A2E), 0.5f + x * 0.6f to 0.72f, 0.5f + x * 1.3f to 0.92f, 0.012f)
    block(Cherry, 0.36f, 0.58f, 0.28f, 0.08f, corner = 0.03f, thick = 0.014f)
}

internal fun Square.sponge() {
    floor(0.8f, 0.84f)
    block(Leafy, 0.1f, 0.62f, 0.8f, 0.17f, corner = 0.05f, thick = 0.022f)
    block(Sunny, 0.1f, 0.36f, 0.8f, 0.29f, corner = 0.06f, thick = 0f)
    for ((x, y, r) in listOf(Triple(0.24f, 0.46f, 0.03f), Triple(0.42f, 0.54f, 0.024f), Triple(0.56f, 0.44f, 0.034f), Triple(0.74f, 0.52f, 0.028f), Triple(0.32f, 0.57f, 0.016f), Triple(0.82f, 0.43f, 0.018f))) oval(Sunny.deep(0.24f), x, y, r * 2f, r * 1.5f)
    for ((x, y, r) in listOf(Triple(0.26f, 0.24f, 0.06f), Triple(0.42f, 0.14f, 0.04f), Triple(0.7f, 0.2f, 0.075f))) {
        circle(Foam, x, y, r)
        circle(Color.White, x - r * 0.3f, y - r * 0.35f, r * 0.3f)
    }
}

internal fun Square.wateringCan() {
    floor(0.7f)
    line(Leafy.deep(0.36f), 0.62f to 0.74f, 0.88f to 0.36f, 0.075f)
    line(Leafy, 0.62f to 0.72f, 0.88f to 0.34f, 0.075f)
    scope.rotate(34f, at(0.89f, 0.32f)) { block(Leafy, 0.8f, 0.27f, 0.19f, 0.08f, corner = 0.03f, thick = 0.014f) }
    arc(Leafy.deep(0.2f), 0.2f, 0.6f, 0.17f, 80f, 200f, 0.05f)
    block(Leafy, 0.18f, 0.42f, 0.5f, 0.48f, corner = 0.05f, thick = 0.022f)
    arc(Leafy.deep(0.2f), 0.43f, 0.43f, 0.18f, 180f, 180f, 0.045f)
    rect(Leafy.lit(0.3f), 0.18f, 0.55f, 0.5f, 0.05f, corner = 0f)
    for ((x, y) in listOf(0.86f to 0.2f, 0.95f to 0.26f, 0.9f to 0.1f)) droplet(x, y, 0.07f)
}

internal fun Square.shovel() = scope.rotate(24f, at(0.5f, 0.5f)) {
    line(WoodDark, 0.5f to 0.12f, 0.5f to 0.6f, 0.06f)
    line(WoodLight, 0.488f to 0.14f, 0.488f to 0.58f, 0.016f)
    block(Cherry, 0.36f, 0.05f, 0.28f, 0.085f, corner = 0.04f, thick = 0.016f)
    blob(Steel, 0.33f to 0.58f, 0.5f to 0.56f, 0.67f to 0.58f, 0.67f to 0.78f, 0.5f to 0.97f, 0.33f to 0.78f, thick = 0.018f)
    line(Color.White, 0.42f to 0.64f, 0.42f to 0.78f, 0.022f, alpha = 0.8f)
}

internal fun Square.paintbrush() {
    curve(Ocean, 0.08f to 0.86f, 0.26f to 0.72f, 0.4f to 0.84f, 0.1f)
    scope.rotate(42f, at(0.5f, 0.5f)) {
        block(Sunny, 0.45f, -0.02f, 0.1f, 0.56f, corner = 0.045f, thick = 0.016f)
        block(Steel, 0.435f, 0.52f, 0.13f, 0.14f, corner = 0.015f, thick = 0.012f)
        blob(WoodDark, 0.44f to 0.66f, 0.56f to 0.66f, 0.57f to 0.78f, 0.5f to 0.93f, 0.43f to 0.78f)
        blob(Ocean, 0.435f to 0.77f, 0.565f to 0.77f, 0.55f to 0.85f, 0.5f to 0.94f, 0.45f to 0.85f)
    }
}

// ---- Dangers ----

/** Le losange blanc bordé de rouge des produits dangereux. */
private inline fun Square.dangerSign(symbol: Square.() -> Unit) {
    wedge(Cherry, 0.5f to 0.01f, 0.97f to 0.48f, 0.5f to 0.95f, 0.03f to 0.48f, corner = 0.03f, thick = 0.022f)
    polygon(Color.White, 0.5f to 0.11f, 0.87f to 0.48f, 0.5f to 0.85f, 0.13f to 0.48f, corner = 0.02f)
    symbol()
}

internal fun Square.poisonSign() = dangerSign {
    for (s in listOf(-1f, 1f)) {
        line(Midnight, 0.5f - s * 0.19f to 0.56f, 0.5f + s * 0.19f to 0.7f, 0.035f)
        for ((x, y) in listOf(-0.2f to 0.54f, -0.215f to 0.58f, 0.2f to 0.68f, 0.185f to 0.72f)) circle(Midnight, 0.5f + s * x, y, 0.024f)
    }
    circle(Midnight, 0.5f, 0.4f, 0.155f)
    rect(Midnight, 0.42f, 0.48f, 0.16f, 0.12f, corner = 0.03f)
    for (s in listOf(-1f, 1f)) circle(Color.White, 0.5f + s * 0.062f, 0.4f, 0.042f)
    polygon(Color.White, 0.5f to 0.44f, 0.525f to 0.49f, 0.475f to 0.49f, corner = 0.004f)
    for (x in listOf(0.465f, 0.5f, 0.535f)) line(Color.White, x to 0.54f, x to 0.585f, 0.009f)
}

internal fun Square.fireSign() = dangerSign {
    blob(Midnight, 0.52f to 0.22f, 0.6f to 0.36f, 0.66f to 0.48f, 0.62f to 0.63f, 0.5f to 0.68f, 0.38f to 0.62f, 0.35f to 0.48f, 0.42f to 0.42f, 0.46f to 0.34f)
    flame(Color.White, 0.51f, 0.67f, 0.18f)
    line(Midnight, 0.36f to 0.735f, 0.64f to 0.735f, 0.03f)
}

/** Le triangle jaune du danger électrique. */
internal fun Square.shockSign() {
    wedge(Midnight, 0.5f to 0.04f, 0.98f to 0.88f, 0.02f to 0.88f, corner = 0.06f, thick = 0.022f)
    polygon(Sunny, 0.5f to 0.15f, 0.88f to 0.82f, 0.12f to 0.82f, corner = 0.04f)
    polygon(Midnight, 0.55f to 0.29f, 0.38f to 0.58f, 0.49f to 0.57f, 0.44f to 0.77f, 0.63f to 0.49f, 0.51f to 0.5f, corner = 0.004f)
}

internal fun Square.medicine() {
    floor(0.76f)
    block(Tangerine, 0.12f, 0.3f, 0.4f, 0.6f, corner = 0.05f, thick = 0.022f)
    block(Paper, 0.1f, 0.18f, 0.44f, 0.13f, corner = 0.035f, thick = 0.016f)
    rect(Paper, 0.16f, 0.45f, 0.32f, 0.28f, corner = 0.02f)
    line(Cherry, 0.32f to 0.51f, 0.32f to 0.67f, 0.045f)
    line(Cherry, 0.24f to 0.59f, 0.4f to 0.59f, 0.045f)
    scope.rotate(-28f, at(0.75f, 0.6f)) {
        block(Cherry, 0.6f, 0.54f, 0.17f, 0.12f, corner = 0.06f, thick = 0.014f)
        block(Paper, 0.74f, 0.54f, 0.17f, 0.12f, corner = 0.06f, thick = 0.014f)
        rect(Paper, 0.74f, 0.54f, 0.06f, 0.12f, corner = 0f)
    }
    for ((x, y) in listOf(0.68f to 0.84f, 0.86f to 0.86f)) disc(Color.White, x, y, 0.06f, thick = 0.014f)
}

internal fun Square.knife() = scope.rotate(38f, at(0.5f, 0.5f)) {
    blob(Steel, 0.45f to 0.6f, 0.44f to 0.3f, 0.47f to 0.1f, 0.5f to 0.02f, 0.57f to 0.16f, 0.6f to 0.4f, 0.58f to 0.6f, thick = 0.014f)
    line(Color.White, 0.475f to 0.18f, 0.475f to 0.54f, 0.018f, alpha = 0.9f)
    block(Midnight.lit(0.15f), 0.43f, 0.6f, 0.17f, 0.36f, corner = 0.05f, thick = 0.018f)
    for (y in listOf(0.69f, 0.78f, 0.87f)) circle(Steel, 0.515f, y, 0.018f)
}

internal fun Square.matches() {
    floor(0.8f)
    block(Ocean, 0.08f, 0.56f, 0.72f, 0.32f, corner = 0.03f, thick = 0.022f)
    rect(Midnight.lit(0.2f), 0.08f, 0.8f, 0.72f, 0.08f, corner = 0.01f)
    flame(Tangerine, 0.34f, 0.76f, 0.17f)
    for ((x, tilt) in listOf(0.24f to -8f, 0.4f to 4f)) scope.rotate(tilt, at(x, 0.56f)) {
        line(WoodLight.deep(0.08f), x to 0.55f, x to 0.32f, 0.026f)
        ball(Cherry, x, 0.31f, 0.03f)
    }
    scope.rotate(20f, at(0.76f, 0.5f)) {
        line(WoodLight.deep(0.08f), 0.76f to 0.6f, 0.76f to 0.3f, 0.028f)
        circle(Sunny, 0.76f, 0.2f, 0.16f, alpha = 0.22f)
        flame(Tangerine, 0.76f, 0.32f, 0.24f)
        flame(Sunny, 0.76f, 0.31f, 0.14f)
    }
}

internal fun Square.socket() {
    block(Paper, 0.12f, 0.12f, 0.76f, 0.74f, corner = 0.09f, thick = 0.025f, shadow = true)
    circle(PaperLine, 0.5f, 0.49f, 0.27f)
    circle(Paper.deep(0.05f), 0.5f, 0.5f, 0.25f)
    for (x in listOf(0.39f, 0.61f)) circle(Midnight, x, 0.5f, 0.042f)
    line(SteelDark, 0.5f to 0.36f, 0.5f to 0.3f, 0.04f)
}

internal fun Square.emergencyCall() {
    floor(0.4f)
    block(Midnight, 0.26f, 0.05f, 0.48f, 0.86f, corner = 0.08f, thick = 0.022f)
    rect(Color.White, 0.3f, 0.12f, 0.4f, 0.7f, corner = 0.03f)
    // Un, un, deux.
    val top = 0.24f
    for (x in listOf(0.385f, 0.48f)) trail(Cherry, 0.036f, x - 0.03f to top + 0.04f, x to top, x to top + 0.17f)
    curve(Cherry, 0.555f to top + 0.03f, 0.61f to top - 0.05f, 0.64f to top + 0.05f, 0.036f)
    trail(Cherry, 0.036f, 0.64f to top + 0.05f, 0.555f to top + 0.17f, 0.645f to top + 0.17f)
    disc(Leafy, 0.5f, 0.64f, 0.115f, thick = 0.012f)
    scope.rotate(-42f, at(0.5f, 0.64f)) {
        curve(Color.White, 0.44f to 0.625f, 0.5f to 0.7f, 0.56f to 0.625f, 0.026f)
        for (x in listOf(0.44f, 0.56f)) line(Color.White, x to 0.62f, x to 0.645f, 0.04f)
    }
}

// ---- Vivre ensemble ----

internal fun Square.yes() {
    badge(Leafy)
    trail(Color.White, 0.1f, 0.31f to 0.49f, 0.45f to 0.63f, 0.7f to 0.34f)
}

internal fun Square.no() {
    badge(Cherry)
    line(Color.White, 0.35f to 0.33f, 0.65f to 0.63f, 0.1f)
    line(Color.White, 0.65f to 0.33f, 0.35f to 0.63f, 0.1f)
}

internal fun Square.raisedHand() {
    block(Ocean, 0.36f, 0.74f, 0.3f, 0.2f, corner = 0.03f, thick = 0.02f)
    fun hand(color: Color, dy: Float) {
        for ((x, y) in listOf(0.33f to 0.24f, 0.44f to 0.14f, 0.55f to 0.13f, 0.66f to 0.22f)) line(color, x + (0.5f - x) * 0.2f to 0.5f + dy, x to y + dy, 0.095f)
        line(color, 0.6f to 0.64f + dy, 0.81f to 0.44f + dy, 0.095f)
        rect(color, 0.3f, 0.42f + dy, 0.39f, 0.32f, corner = 0.1f)
        rect(color, 0.4f, 0.64f + dy, 0.22f, 0.12f, corner = 0f)
    }
    hand(SkinTone.deep(0.3f), 0.018f)
    hand(SkinTone, 0f)
    curve(SkinTone.deep(0.24f), 0.38f to 0.6f, 0.5f to 0.53f, 0.6f to 0.6f, 0.014f)
}

// ---- Solides ----

/** Un pavé vu un peu d'en haut et de la droite : le dessus en pleine lumière, le côté à l'ombre. */
internal fun Square.cuboid(color: Color, x: Float, y: Float, width: Float, height: Float, depth: Float) {
    val back = depth * 0.62f
    polygon(color.deep(0.24f), x + width to y, x + width + depth to y - back, x + width + depth to y + height - back, x + width to y + height, corner = 0.008f)
    polygon(color.lit(0.3f), x to y, x + depth to y - back, x + width + depth to y - back, x + width to y, corner = 0.008f)
    polygon(color, x to y, x + width to y, x + width to y + height, x to y + height, corner = 0.008f)
    val edges = color.deep(0.4f)
    trail(edges, 0.01f, x to y, x + width to y, x + width to y + height)
    line(edges, x + width to y, x + width + depth to y - back, 0.01f)
}

/** Un cylindre debout. */
internal fun Square.cylinder(color: Color, x: Float, top: Float, bottom: Float, radius: Float) {
    val cap = radius * 0.62f
    val body = Path().apply {
        addRect(Rect(at(x - radius, top), at(x + radius, bottom)))
        addOval(Rect(at(x - radius, bottom - cap / 2f), at(x + radius, bottom + cap / 2f)))
    }
    scope.drawPath(body, Brush.horizontalGradient(0f to color.lit(0.1f), 0.3f to color.lit(0.24f), 1f to color.deep(0.3f), startX = at(x - radius, 0f).x, endX = at(x + radius, 0f).x))
    oval(color.lit(0.42f), x, top, radius * 2f, cap)
    scope.drawOval(color.deep(0.3f), at(x - radius, top - cap / 2f), Size(radius * 2f, cap) * side, style = Stroke(0.008f * side))
}

/** Un cône posé sur son rond. */
internal fun Square.cone(color: Color, x: Float, top: Float, bottom: Float, radius: Float) {
    val cap = radius * 0.52f
    val body = Path().apply {
        at(x, top).let { moveTo(it.x, it.y) }
        at(x + radius, bottom).let { lineTo(it.x, it.y) }
        arcTo(Rect(at(x - radius, bottom - cap / 2f), at(x + radius, bottom + cap / 2f)), 0f, 180f, forceMoveTo = false)
        close()
    }
    scope.drawPath(body, Brush.horizontalGradient(0f to color.lit(0.1f), 0.32f to color.lit(0.26f), 1f to color.deep(0.32f), startX = at(x - radius, 0f).x, endX = at(x + radius, 0f).x))
}

internal fun Square.die() {
    floor(0.8f, 0.86f)
    cuboid(Color(0xFFF7F8FC), 0.12f, 0.3f, 0.54f, 0.56f, 0.24f)
    for ((x, y) in listOf(0.25f to 0.43f, 0.53f to 0.43f, 0.39f to 0.58f, 0.25f to 0.73f, 0.53f to 0.73f)) circle(Cherry, x, y, 0.048f)
    for ((x, y) in listOf(0.38f to 0.24f, 0.63f to 0.21f)) oval(Midnight, x, y, 0.085f, 0.045f)
    oval(Midnight, 0.78f, 0.49f, 0.055f, 0.1f)
}

internal fun Square.gift() {
    floor(0.8f, 0.86f)
    cuboid(Ocean, 0.14f, 0.36f, 0.5f, 0.5f, 0.22f)
    rect(Sunny, 0.34f, 0.36f, 0.1f, 0.5f, corner = 0f)
    polygon(Sunny.lit(0.3f), 0.34f to 0.36f, 0.56f to 0.224f, 0.66f to 0.224f, 0.44f to 0.36f, corner = 0.004f)
    for (s in listOf(-1f, 1f)) blob(Sunny.deep(if (s < 0) 0f else 0.08f), 0.5f to 0.28f, 0.5f + s * 0.07f to 0.12f, 0.5f + s * 0.2f to 0.1f, 0.5f + s * 0.18f to 0.24f, thick = 0.01f)
    ball(Sunny.deep(0.1f), 0.5f, 0.27f, 0.04f)
}

internal fun Square.can() {
    floor(0.56f)
    cylinder(Steel, 0.5f, 0.18f, 0.84f, 0.27f)
    // L'étiquette fait le tour, avec une tomate.
    val label = Path().apply {
        addRect(Rect(at(0.23f, 0.34f), at(0.77f, 0.7f)))
    }
    scope.drawPath(label, Brush.horizontalGradient(0f to Leafy.lit(0.1f), 0.3f to Leafy.lit(0.2f), 1f to Leafy.deep(0.25f), startX = at(0.23f, 0f).x, endX = at(0.77f, 0f).x))
    ball(Cherry, 0.48f, 0.53f, 0.11f)
    star(Leafy.deep(0.3f), 0.48f, 0.445f, 0.05f)
}

internal fun Square.partyHat() {
    floor(0.7f, 0.92f)
    cone(Grape, 0.5f, 0.12f, 0.84f, 0.31f)
    for ((x, y, color) in listOf(Triple(0.5f, 0.36f, Sunny), Triple(0.42f, 0.54f, Rosy), Triple(0.58f, 0.58f, Pane), Triple(0.36f, 0.76f, Pane), Triple(0.52f, 0.76f, Sunny), Triple(0.68f, 0.76f, Rosy))) circle(color, x, y, 0.035f)
    ball(Sunny, 0.5f, 0.1f, 0.065f)
}

internal fun Square.brick() {
    floor(0.9f, 0.76f)
    cuboid(Color(0xFFCB6242), 0.05f, 0.46f, 0.7f, 0.3f, 0.2f)
    for (x in listOf(0.28f, 0.48f, 0.68f)) oval(Color(0xFF8E3D26), x, 0.4f, 0.11f, 0.055f)
}

internal fun Square.pyramid() {
    circle(Sunny, 0.85f, 0.17f, 0.09f)
    oval(Color(0xFFF6DCA6), 0.5f, 0.84f, 0.98f, 0.18f)
    val stone = Color(0xFFE9BC62)
    polygon(stone, 0.46f to 0.12f, 0.6f to 0.88f, 0.04f to 0.8f, corner = 0.008f)
    polygon(stone.deep(0.26f), 0.46f to 0.12f, 0.94f to 0.76f, 0.6f to 0.88f, corner = 0.008f)
    for ((y, left, middle, right) in listOf(listOf(0.36f, 0.31f, 0.5f, 0.64f), listOf(0.54f, 0.2f, 0.535f, 0.775f), listOf(0.7f, 0.1f, 0.565f, 0.89f))) {
        line(stone.deep(0.22f), left to y - 0.02f, middle to y, 0.01f)
        line(stone.deep(0.42f), middle to y, right to y - 0.03f, 0.01f)
    }
}

internal fun Square.solidCube() {
    floor(0.8f, 0.84f)
    cuboid(Cherry, 0.12f, 0.3f, 0.54f, 0.54f, 0.24f)
}

internal fun Square.solidSphere() = ball(Ocean, 0.5f, 0.48f, 0.4f, shadow = true)

internal fun Square.solidCylinder() {
    floor(0.56f)
    cylinder(Leafy, 0.5f, 0.2f, 0.84f, 0.26f)
}

internal fun Square.solidCone() {
    floor(0.7f, 0.92f)
    cone(Tangerine, 0.5f, 0.08f, 0.82f, 0.31f)
}

internal fun Square.solidBox() {
    floor(0.92f, 0.78f)
    cuboid(Grape, 0.05f, 0.42f, 0.68f, 0.36f, 0.22f)
}

