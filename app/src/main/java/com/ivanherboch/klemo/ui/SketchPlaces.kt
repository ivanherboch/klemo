package com.ivanherboch.klemo.ui

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate

// Le quartier, ce que l'on voit d'en haut, la Terre et les symboles de la France.

/** Un bâtiment de jouet : un mur, un toit ou un bandeau, deux rangées de fenêtres, et sur le devant ce qui dit à quoi il sert ([sign]). */
private inline fun Square.building(wall: Color, trim: Color, top: Float = 0.3f, windows: Boolean = true, door: Boolean = true, sign: Square.() -> Unit) {
    floor(0.92f)
    block(wall, 0.08f, top, 0.84f, 0.9f - top, corner = 0.02f, thick = 0.02f)
    block(trim, 0.04f, top - 0.04f, 0.92f, 0.075f, corner = 0.025f, thick = 0.018f)
    if (windows) for (x in listOf(0.14f, 0.72f)) for (y in listOf(top + 0.13f, top + 0.33f)) if (y < 0.74f) {
        rect(Color.White, x, y, 0.14f, 0.14f, corner = 0.015f)
        rect(Pane, x + 0.015f, y + 0.015f, 0.11f, 0.11f, corner = 0.01f)
    }
    if (door) {
        rect(trim.deep(0.25f), 0.4f, 0.66f, 0.2f, 0.24f, corner = 0.03f)
        circle(Sunny, 0.565f, 0.79f, 0.013f)
    }
    sign()
}

internal fun Square.townHall() = building(Buttery.deep(0.03f), Color(0xFF7E8BA8), top = 0.42f) {
    wedge(Color(0xFF7E8BA8), 0.24f to 0.4f, 0.5f to 0.2f, 0.76f to 0.4f, corner = 0.02f, thick = 0.018f)
    dial(0.5f, 0.335f, 0.06f, hour = 3, rim = Color.White)
    frenchFlag(0.5f, 0.22f)
    for (x in listOf(0.35f, 0.62f)) rect(Paper, x, 0.47f, 0.035f, 0.43f, corner = 0.01f)
    // Sa devise au-dessus de la porte.
    for (x in listOf(0.41f, 0.475f, 0.54f)) line(Midnight, x to 0.55f, x + 0.04f to 0.55f, 0.016f)
}

internal fun Square.school() = building(Color(0xFFF7C97A), Cherry, top = 0.4f) {
    wedge(Cherry, 0.3f to 0.38f, 0.5f to 0.14f, 0.7f to 0.38f, corner = 0.03f, thick = 0.018f)
    // La cloche de la cour, puis un crayon et une règle.
    circle(Color.White, 0.5f, 0.3f, 0.055f)
    blob(Sunny.deep(0.1f), 0.5f to 0.26f, 0.53f to 0.3f, 0.54f to 0.33f, 0.46f to 0.33f, 0.47f to 0.3f)
    block(Paper, 0.36f, 0.46f, 0.28f, 0.14f, corner = 0.02f, thick = 0.01f)
    line(Ocean, 0.41f to 0.5f, 0.55f to 0.5f, 0.028f)
    polygon(WoodLight.deep(0.06f), 0.555f to 0.484f, 0.6f to 0.5f, 0.555f to 0.516f, corner = 0.002f)
    line(Sunny, 0.41f to 0.555f, 0.59f to 0.555f, 0.028f)
}

internal fun Square.hospital() = building(Color.White, Pane.deep(0.1f), top = 0.2f) {
    block(Ocean, 0.36f, 0.27f, 0.28f, 0.28f, corner = 0.04f, thick = 0.014f)
    trail(Color.White, 0.045f, 0.44f to 0.33f, 0.44f to 0.49f)
    trail(Color.White, 0.045f, 0.56f to 0.33f, 0.56f to 0.49f)
    line(Color.White, 0.44f to 0.41f, 0.56f to 0.41f, 0.045f)
}

internal fun Square.pharmacy() = building(Paper, Leafy, top = 0.3f, windows = false) {
    for (x in listOf(0.13f, 0.66f)) {
        rect(Pane, x, 0.62f, 0.21f, 0.22f, corner = 0.015f)
        for (i in 0..2) rect(listOf(Cherry, Sunny, Ocean)[i], x + 0.03f + i * 0.055f, 0.74f, 0.04f, 0.1f, corner = 0.01f)
    }
    for ((x, y, w, h) in listOf(listOf(0.42f, 0.1f, 0.16f, 0.46f), listOf(0.27f, 0.25f, 0.46f, 0.16f))) block(Leafy, x, y, w, h, corner = 0.025f, thick = 0.02f)
    rect(Leafy, 0.42f, 0.12f, 0.16f, 0.42f, corner = 0.02f)
}

internal fun Square.bakery() = building(Color(0xFFF7DDB5), Color(0xFFB5703B), top = 0.22f, windows = false, door = false) {
    // Un pain doré en enseigne, le store rayé, et la vitrine.
    scope.rotate(-12f, at(0.5f, 0.33f)) {
        block(Color(0xFFE0A04E), 0.3f, 0.28f, 0.4f, 0.1f, corner = 0.05f, thick = 0.016f)
        for (x in listOf(0.38f, 0.47f, 0.56f)) line(Buttery, x to 0.35f, x + 0.04f to 0.31f, 0.014f)
    }
    for (i in 0 until 8) block(if (i % 2 == 0) Cherry else Color.White, 0.06f + i * 0.11f, 0.47f, 0.112f, 0.12f, corner = 0.03f, thick = 0.008f)
    rect(Pane, 0.13f, 0.64f, 0.44f, 0.2f, corner = 0.015f)
    for ((x, color) in listOf(0.22f to Color(0xFFD08A3E), 0.35f to Color(0xFFE0A04E), 0.48f to Color(0xFFD08A3E))) oval(color, x, 0.79f, 0.11f, 0.075f)
    rect(Color(0xFFB5703B), 0.66f, 0.62f, 0.19f, 0.28f, corner = 0.02f)
    circle(Sunny, 0.69f, 0.77f, 0.013f)
}

internal fun Square.library() = building(Color(0xFFC9B6EA), Grape, top = 0.24f, windows = false) {
    val spines = listOf(Cherry, Sunny, Ocean, Leafy, Tangerine, Rosy, Ocean, Cherry)
    block(WoodDark, 0.18f, 0.32f, 0.64f, 0.28f, corner = 0.02f, thick = 0.014f)
    rect(Buttery, 0.205f, 0.34f, 0.59f, 0.24f, corner = 0.01f)
    spines.forEachIndexed { index, color -> rect(color, 0.225f + index * 0.07f, 0.37f + index % 3 * 0.022f, 0.056f, 0.21f - index % 3 * 0.022f, corner = 0.01f) }
    for (x in listOf(0.14f, 0.72f)) rect(Pane, x, 0.68f, 0.14f, 0.14f, corner = 0.015f)
}

internal fun Square.postOffice() = building(Color(0xFFFFD75A), Ocean, top = 0.28f) {
    envelope(0.35f, 0.36f, 0.35f)
    block(Sunny.deep(0.04f), 0.02f, 0.66f, 0.14f, 0.24f, corner = 0.03f, thick = 0.012f)
    line(Midnight, 0.055f to 0.725f, 0.125f to 0.725f, 0.018f)
}

internal fun Square.fireStation() = building(Color(0xFFF0DCD2), Cherry, top = 0.2f, windows = false, door = false) {
    for (x in listOf(0.2f, 0.43f, 0.66f)) rect(Pane, x, 0.29f, 0.14f, 0.12f, corner = 0.015f)
    rect(Midnight.lit(0.25f), 0.14f, 0.47f, 0.72f, 0.43f, corner = 0.03f)
    // Le camion, prêt à sortir.
    block(Cherry, 0.24f, 0.54f, 0.52f, 0.3f, corner = 0.04f, thick = 0.016f)
    rect(Pane, 0.29f, 0.58f, 0.42f, 0.11f, corner = 0.02f)
    line(Color.White, 0.27f to 0.735f, 0.73f to 0.735f, 0.022f)
    for (x in listOf(0.31f, 0.69f)) ball(Sunny, x, 0.79f, 0.03f)
    for (x in listOf(0.28f, 0.62f)) rect(Midnight, x, 0.85f, 0.1f, 0.055f, corner = 0.015f)
    block(Ocean, 0.44f, 0.505f, 0.12f, 0.045f, corner = 0.02f, thick = 0.006f)
}

internal fun Square.pool() {
    floor(0.92f)
    block(Color(0xFFE9EFF8), 0.04f, 0.3f, 0.92f, 0.58f, corner = 0.08f, thick = 0.03f)
    rect(Color(0xFF5CC0EE), 0.1f, 0.36f, 0.8f, 0.46f, corner = 0.05f)
    for (y in listOf(0.51f, 0.66f)) for (i in 0 until 9) circle(if (i % 2 == 0) Cherry else Color.White, 0.14f + i * 0.09f, y, 0.017f)
    for ((x, y) in listOf(0.2f to 0.44f, 0.6f to 0.58f, 0.3f to 0.75f)) curve(Color.White, x to y, x + 0.05f to y - 0.04f, x + 0.1f to y, 0.014f, alpha = 0.9f)
    arc(Cherry, 0.68f, 0.72f, 0.065f, 0f, 360f, 0.045f)
    for (turn in listOf(0f, 90f, 180f, 270f)) arc(Color.White, 0.68f, 0.72f, 0.065f, turn - 12f, 24f, 0.045f)
    for (x in listOf(0.2f, 0.32f)) {
        line(SteelDark, x to 0.2f, x to 0.5f, 0.024f)
        arc(SteelDark, x - 0.03f, 0.2f, 0.03f, 180f, 180f, 0.024f)
    }
    for (y in listOf(0.31f, 0.4f)) line(SteelDark, 0.2f to y, 0.32f to y, 0.02f)
}

internal fun Square.trafficLight(isRed: Boolean) {
    floor(0.3f, 0.96f)
    block(SteelDark, 0.46f, 0.7f, 0.08f, 0.25f, corner = 0.01f, thick = 0.01f)
    block(Midnight, 0.31f, 0.04f, 0.38f, 0.7f, corner = 0.08f, thick = 0.02f)
    for ((y, color, isLit) in listOf(Triple(0.16f, Cherry, isRed), Triple(0.385f, Tangerine, false), Triple(0.61f, Color(0xFF3CC46F), !isRed))) {
        if (isLit) {
            circle(color, 0.5f, y, 0.15f, alpha = 0.35f)
            ball(color, 0.5f, y, 0.105f)
        } else {
            circle(color.deep(0.72f), 0.5f, y, 0.1f)
        }
    }
}

internal fun Square.crosswalk() {
    val road = roundedPolygon(listOf(at(0.02f, 0.2f), at(0.98f, 0.2f), at(0.98f, 0.92f), at(0.02f, 0.92f)), 0.05f * side)
    scope.drawPath(road, Color(0xFF6B7690))
    scope.clipPath(road) {
        rect(Color(0xFFCBD3E2), 0f, 0.2f, 1f, 0.09f, corner = 0f)
        for (i in 0 until 5) rect(Color.White, 0.1f + i * 0.17f, 0.33f, 0.1f, 0.56f, corner = 0.01f)
    }
    // Deux passants qui traversent en se donnant la main.
    for ((x, scale, color) in listOf(Triple(0.42f, 1f, Ocean), Triple(0.62f, 0.72f, Cherry))) {
        for (s in listOf(-1f, 1f)) line(Midnight, x to 0.62f, x + s * 0.05f * scale to 0.76f, 0.035f * scale)
        blob(color, x - 0.075f * scale to 0.63f, x to 0.63f - 0.27f * scale, x + 0.075f * scale to 0.63f, x to 0.65f, thick = 0.01f)
        disc(SkinTone, x, 0.6f - 0.3f * scale, 0.075f * scale, thick = 0.008f)
        blob(Color(0xFF7A4B2A), x - 0.075f * scale to 0.6f - 0.31f * scale, x to 0.6f - 0.39f * scale, x + 0.075f * scale to 0.6f - 0.31f * scale, x to 0.6f - 0.335f * scale)
    }
    line(SkinTone, 0.46f to 0.5f, 0.585f to 0.53f, 0.03f)
}

// ---- Vu d'en haut ----

internal fun Square.tableFromAbove() {
    block(Wood, 0.08f, 0.24f, 0.84f, 0.5f, corner = 0.05f, thick = 0.02f, shadow = true)
    for (y in listOf(0.36f, 0.49f, 0.62f)) line(WoodDark, 0.12f to y, 0.88f to y, 0.01f, alpha = 0.6f)
    circle(Color.White, 0.5f, 0.49f, 0.13f)
    circle(PaperLine, 0.5f, 0.49f, 0.09f, alpha = 0.6f)
}

internal fun Square.bedFromAbove() {
    block(Wood, 0.2f, 0.04f, 0.6f, 0.9f, corner = 0.05f, thick = 0.02f, shadow = true)
    rect(Color.White, 0.24f, 0.09f, 0.52f, 0.81f, corner = 0.03f)
    block(Paper, 0.3f, 0.12f, 0.4f, 0.17f, corner = 0.05f, thick = 0.012f)
    block(Ocean.lit(0.25f), 0.23f, 0.38f, 0.54f, 0.53f, corner = 0.03f, thick = 0f)
    rect(Color.White, 0.23f, 0.36f, 0.54f, 0.08f, corner = 0.02f)
    for ((x, y) in listOf(0.34f to 0.55f, 0.5f to 0.65f, 0.66f to 0.55f, 0.34f to 0.76f, 0.66f to 0.76f)) circle(Color.White, x, y, 0.024f, alpha = 0.8f)
}

internal fun Square.chairFromAbove() {
    block(Wood, 0.2f, 0.26f, 0.6f, 0.6f, corner = 0.08f, thick = 0.02f, shadow = true)
    for (x in listOf(0.35f, 0.5f, 0.65f)) line(WoodDark, x to 0.34f, x to 0.8f, 0.01f, alpha = 0.55f)
    block(WoodDark, 0.16f, 0.12f, 0.68f, 0.13f, corner = 0.05f, thick = 0.02f)
}

internal fun Square.carFromAbove() {
    for (x in listOf(0.2f, 0.72f)) for (y in listOf(0.16f, 0.66f)) rect(Midnight, x, y, 0.08f, 0.17f, corner = 0.03f)
    block(Cherry, 0.24f, 0.04f, 0.52f, 0.88f, corner = 0.13f, thick = 0.02f, shadow = true)
    polygon(Pane, 0.3f to 0.3f, 0.7f to 0.3f, 0.65f to 0.42f, 0.35f to 0.42f)
    rect(Cherry.lit(0.16f), 0.33f, 0.44f, 0.34f, 0.22f, corner = 0.03f)
    polygon(Pane, 0.35f to 0.68f, 0.65f to 0.68f, 0.7f to 0.78f, 0.3f to 0.78f)
    for (x in listOf(0.32f, 0.68f)) oval(Sunny, x, 0.075f, 0.09f, 0.04f)
}

internal fun Square.houseFromAbove() {
    val roof = Color(0xFFE8604F)
    block(roof, 0.08f, 0.18f, 0.84f, 0.32f, corner = 0.02f, thick = 0f)
    block(roof.deep(0.2f), 0.08f, 0.49f, 0.84f, 0.32f, corner = 0.02f, thick = 0.02f, shadow = true)
    for (i in 0..5) for (y in listOf(0.27f, 0.39f)) curve(roof.deep(0.25f), 0.1f + i * 0.135f to y, 0.167f + i * 0.135f to y + 0.045f, 0.235f + i * 0.135f to y, 0.01f)
    for (i in 0..5) for (y in listOf(0.59f, 0.71f)) curve(roof.deep(0.42f), 0.1f + i * 0.135f to y, 0.167f + i * 0.135f to y + 0.045f, 0.235f + i * 0.135f to y, 0.01f)
    line(roof.lit(0.25f), 0.09f to 0.49f, 0.91f to 0.49f, 0.03f)
    block(Color(0xFF9A6A3C), 0.66f, 0.27f, 0.13f, 0.13f, corner = 0.015f, thick = 0.02f)
    rect(Midnight, 0.69f, 0.3f, 0.07f, 0.07f, corner = 0.01f)
}

internal fun Square.compass() {
    disc(Sunny.deep(0.06f), 0.5f, 0.5f, 0.44f, thick = 0.03f, shadow = true)
    circle(Color.White, 0.5f, 0.5f, 0.36f)
    // Un N, en haut.
    trail(Midnight, 0.024f, 0.465f to 0.27f, 0.465f to 0.185f, 0.535f to 0.27f, 0.535f to 0.185f)
    for (turn in listOf(90f, 180f, 270f)) line(SteelDark, around(0.5f, 0.5f, 0.27f, turn), around(0.5f, 0.5f, 0.32f, turn), 0.026f)
    polygon(Cherry, 0.5f to 0.31f, 0.57f to 0.5f, 0.43f to 0.5f, corner = 0.008f)
    polygon(Steel, 0.5f to 0.72f, 0.57f to 0.5f, 0.43f to 0.5f, corner = 0.008f)
    ball(Midnight, 0.5f, 0.5f, 0.035f)
}

// ---- La Terre et la France ----

internal fun Square.earth() {
    disc(Color(0xFF3E8FE0), 0.5f, 0.49f, 0.43f, thick = 0.025f, shadow = true)
    val globe = Path().apply { addOval(Rect(at(0.5f, 0.49f), 0.43f * side)) }
    val land = Color(0xFF6CC06A)
    scope.clipPath(globe) {
        // L'Europe, l'Afrique, un bout de l'Asie et de l'Amérique du Sud.
        blob(land, 0.42f to 0.26f, 0.48f to 0.16f, 0.6f to 0.13f, 0.78f to 0.14f, 0.95f to 0.3f, 0.92f to 0.4f, 0.78f to 0.36f, 0.68f to 0.36f, 0.6f to 0.29f, 0.5f to 0.32f)
        blob(land, 0.4f to 0.38f, 0.52f to 0.34f, 0.64f to 0.38f, 0.75f to 0.5f, 0.67f to 0.6f, 0.62f to 0.76f, 0.54f to 0.8f, 0.52f to 0.62f, 0.44f to 0.56f, 0.36f to 0.48f)
        blob(land, 0.06f to 0.52f, 0.2f to 0.54f, 0.26f to 0.62f, 0.2f to 0.76f, 0.12f to 0.74f)
        blob(Color.White, 0.3f to 0.95f, 0.5f to 0.87f, 0.7f to 0.95f, 0.5f to 1f)
        blob(Color.White, 0.32f to 0.06f, 0.5f to 0.1f, 0.66f to 0.05f, 0.5f to 0f)
    }
    scope.glint(at(0.3f, 0.26f), 0.36f * side)
}

internal fun Square.marianne() {
    floor(0.6f)
    // Un buste de plâtre, sur son socle, et son bonnet phrygien.
    block(Color(0xFFD9DEE9), 0.3f, 0.8f, 0.4f, 0.11f, corner = 0.02f, thick = 0.018f)
    blob(Paper.deep(0.03f), 0.2f to 0.79f, 0.32f to 0.64f, 0.5f to 0.6f, 0.68f to 0.64f, 0.8f to 0.79f, 0.5f to 0.83f, thick = 0.014f)
    blob(Color(0xFF9A6A3C), 0.3f to 0.38f, 0.5f to 0.24f, 0.7f to 0.38f, 0.73f to 0.6f, 0.62f to 0.62f, 0.5f to 0.52f, 0.38f to 0.62f, 0.27f to 0.6f)
    block(SkinTone, 0.45f, 0.54f, 0.1f, 0.12f, corner = 0.02f, thick = 0f)
    disc(SkinTone, 0.5f, 0.43f, 0.155f, thick = 0.012f)
    for (s in listOf(-1f, 1f)) eye(0.5f + s * 0.06f, 0.43f, 0.02f)
    curve(Cherry, 0.455f to 0.5f, 0.5f to 0.53f, 0.545f to 0.5f, 0.014f)
    blob(Cherry, 0.32f to 0.36f, 0.35f to 0.17f, 0.52f to 0.06f, 0.7f to 0.08f, 0.74f to 0.19f, 0.66f to 0.2f, 0.69f to 0.36f, 0.5f to 0.31f, thick = 0.016f)
    circle(Ocean, 0.62f, 0.26f, 0.042f)
    circle(Color.White, 0.62f, 0.26f, 0.028f)
    circle(Cherry, 0.62f, 0.26f, 0.014f)
}

internal fun Square.eiffelTower() {
    val iron = Color(0xFF8C6A4A)
    floor(0.7f, 0.95f)
    for (s in listOf(-1f, 1f)) {
        polygon(iron, 0.5f + s * 0.03f to 0.2f, 0.5f to 0.2f, 0.5f + s * 0.03f to 0.52f, 0.5f + s * 0.18f to 0.94f, 0.5f + s * 0.36f to 0.94f, 0.5f + s * 0.16f to 0.62f, 0.5f + s * 0.09f to 0.44f, corner = 0.01f)
        for ((y, inner, outer) in listOf(Triple(0.72f, 0.09f, 0.2f), Triple(0.82f, 0.13f, 0.26f), Triple(0.5f, 0.02f, 0.1f))) line(iron.lit(0.35f), 0.5f + s * inner to y, 0.5f + s * outer to y + 0.05f, 0.012f)
    }
    arc(iron, 0.5f, 0.88f, 0.17f, 200f, 140f, 0.03f)
    block(iron.deep(0.15f), 0.27f, 0.62f, 0.46f, 0.045f, corner = 0.01f, thick = 0.01f)
    block(iron.deep(0.15f), 0.38f, 0.42f, 0.24f, 0.04f, corner = 0.01f, thick = 0.01f)
    block(iron.deep(0.15f), 0.45f, 0.17f, 0.1f, 0.035f, corner = 0.01f, thick = 0.008f)
    line(iron, 0.5f to 0.04f, 0.5f to 0.18f, 0.022f)
}

internal fun Square.fireworks() {
    val sky = roundedPolygon(listOf(at(0f, 0f), at(1f, 0f), at(1f, 1f), at(0f, 1f)), 0.1f * side)
    scope.drawPath(sky, Color(0xFF232E62))
    for ((x, y, radius, color) in listOf(Burst(0.36f, 0.34f, 0.26f, Cherry.lit(0.2f)), Burst(0.72f, 0.26f, 0.18f, Sunny), Burst(0.68f, 0.62f, 0.2f, Color(0xFF7CC6EE)))) {
        for (i in 0 until 12) {
            line(color, around(x, y, radius * 0.35f, i * 30f), around(x, y, radius * 0.8f, i * 30f), 0.016f)
            around(x, y, radius, i * 30f).let { (sx, sy) -> circle(color.lit(0.3f), sx, sy, 0.017f) }
        }
        circle(Color.White, x, y, 0.022f)
    }
    for ((x, height) in listOf(0.04f to 0.12f, 0.2f to 0.18f, 0.36f to 0.1f, 0.52f to 0.16f, 0.7f to 0.12f, 0.84f to 0.19f)) {
        rect(Color(0xFF141B3F), x, 1f - height, 0.13f, height, corner = 0.01f)
        rect(Sunny, x + 0.045f, 1.03f - height, 0.03f, 0.035f, corner = 0.004f)
    }
}

private data class Burst(val x: Float, val y: Float, val radius: Float, val color: Color)
