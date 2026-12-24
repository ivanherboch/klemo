package com.ivanherboch.klemo.ui

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate

// Objets de tous les jours, contraires, écrits, outils et objets d'autrefois.

// ---- Un mot, plusieurs sens ----

internal fun Square.mirror() {
    block(Wood, 0.44f, 0.7f, 0.12f, 0.24f, corner = 0.05f, thick = 0.02f)
    disc(Wood, 0.5f, 0.41f, 0.34f, thick = 0.03f)
    circle(Pane, 0.5f, 0.41f, 0.27f)
    for ((x, length) in listOf(0.38f to 0.2f, 0.47f to 0.27f)) line(Color.White, x to 0.5f, x + length * 0.7f to 0.5f - length, 0.035f, alpha = 0.9f)
}

internal fun Square.iceCream() {
    ball(Buttery.deep(0.06f), 0.4f, 0.38f, 0.17f)
    ball(Rosy, 0.6f, 0.38f, 0.17f)
    ball(Color(0xFF9A6A3C), 0.5f, 0.24f, 0.16f)
    ball(Cherry, 0.52f, 0.08f, 0.045f)
    wedge(Color(0xFFE9B06A), 0.27f to 0.46f, 0.73f to 0.46f, 0.5f to 0.95f, corner = 0.03f, thick = 0.018f)
    for (i in 0..2) {
        line(WoodDark, 0.36f + i * 0.12f to 0.49f, 0.44f + i * 0.045f to 0.8f - i * 0.08f, 0.01f, alpha = 0.7f)
        line(WoodDark, 0.64f - i * 0.12f to 0.49f, 0.56f - i * 0.045f to 0.8f - i * 0.08f, 0.01f, alpha = 0.7f)
    }
}

internal fun Square.paperSheet() = sheet(lines = 7, from = 0.2f)

internal fun Square.mouse() {
    val fur = Color(0xFFA9B0C2)
    curve(Rosy, 0.2f to 0.76f, 0f to 0.72f, 0.1f to 0.46f, 0.03f)
    floor(0.7f, 0.86f)
    blob(fur, 0.16f to 0.7f, 0.24f to 0.46f, 0.46f to 0.36f, 0.68f to 0.46f, 0.93f to 0.7f, 0.7f to 0.82f, 0.36f to 0.84f, thick = 0.018f)
    disc(fur.deep(0.06f), 0.52f, 0.36f, 0.12f, thick = 0.012f)
    circle(Rosy, 0.52f, 0.36f, 0.075f)
    disc(fur, 0.68f, 0.38f, 0.115f, thick = 0.012f)
    circle(Rosy, 0.68f, 0.38f, 0.07f)
    eye(0.76f, 0.58f)
    ball(Rosy.deep(0.1f), 0.93f, 0.69f, 0.035f)
    for (dy in listOf(-0.03f, 0.03f)) line(Midnight, 0.8f to 0.7f + dy * 0.4f, 0.66f to 0.7f + dy * 1.6f, 0.007f)
    for (x in listOf(0.34f, 0.62f)) oval(Rosy, x, 0.84f, 0.12f, 0.05f)
}

internal fun Square.computerMouse() {
    curve(SteelDark, 0.5f to 0.3f, 0.5f to 0.02f, 0.86f to 0.06f, 0.028f)
    floor(0.5f)
    block(Paper, 0.28f, 0.22f, 0.44f, 0.68f, corner = 0.21f, thick = 0.03f)
    line(PaperLine, 0.31f to 0.5f, 0.69f to 0.5f, 0.012f)
    line(PaperLine, 0.5f to 0.25f, 0.5f to 0.5f, 0.012f)
    block(Ocean, 0.465f, 0.31f, 0.07f, 0.14f, corner = 0.035f, thick = 0.01f)
}

internal fun Square.coin() {
    disc(Sunny.deep(0.08f), 0.5f, 0.48f, 0.42f, thick = 0.035f, shadow = true)
    circle(Color(0xFFE6EBF4), 0.5f, 0.48f, 0.29f)
    trail(SteelDark, 0.065f, 0.43f to 0.38f, 0.53f to 0.3f, 0.53f to 0.65f)
    for (i in 0 until 12) around(0.5f, 0.48f, 0.355f, i * 30f).let { (x, y) -> circle(Color.White, x, y, 0.017f) }
}

internal fun Square.puzzlePiece() {
    fun round(x: Float, y: Float) = Path().apply { addOval(Rect(at(x, y), 0.105f * side)) }
    val body = roundedPolygon(listOf(at(0.16f, 0.26f), at(0.76f, 0.26f), at(0.76f, 0.86f), at(0.16f, 0.86f)), 0.04f * side)
    val knobs = Path.combine(PathOperation.Union, round(0.46f, 0.19f), round(0.83f, 0.56f))
    val holes = Path.combine(PathOperation.Union, round(0.2f, 0.56f), round(0.46f, 0.82f))
    scope.piece(Path.combine(PathOperation.Difference, Path.combine(PathOperation.Union, body, knobs), holes), Ocean, 0.03f * side)
}

internal fun Square.meal() {
    floor(0.8f, 0.86f)
    disc(Color.White, 0.5f, 0.5f, 0.36f, thick = 0.03f)
    circle(KlemoVowelBg, 0.5f, 0.5f, 0.27f)
    blob(Color(0xFFB5703B), 0.34f to 0.44f, 0.46f to 0.34f, 0.6f to 0.38f, 0.58f to 0.5f, 0.42f to 0.53f, thick = 0.018f)
    for ((x, y) in listOf(0.4f to 0.6f, 0.46f to 0.64f, 0.44f to 0.57f, 0.52f to 0.6f, 0.5f to 0.67f)) ball(Leafy, x, y, 0.032f)
    for ((x, y) in listOf(0.62f to 0.56f, 0.68f to 0.5f, 0.64f to 0.63f)) ball(Tangerine, x, y, 0.04f)
    line(SteelDark, 0.07f to 0.3f, 0.07f to 0.76f, 0.03f)
    for (dx in listOf(-0.035f, 0f, 0.035f)) line(SteelDark, 0.07f + dx to 0.2f, 0.07f + dx to 0.32f, 0.013f)
    line(SteelDark, 0.93f to 0.46f, 0.93f to 0.76f, 0.03f)
    blob(Steel, 0.91f to 0.5f, 0.9f to 0.28f, 0.945f to 0.18f, 0.955f to 0.5f)
}

internal fun Square.rope() {
    fun strand(color: Color, width: Float) {
        for ((radius, y) in listOf(0.33f to 0.6f, 0.25f to 0.6f)) scope.drawOval(
            color, at(0.46f - radius, y - radius * 0.62f), Size(radius * 2f * side, radius * 1.24f * side), style = Stroke(width * side),
        )
        curve(color, 0.7f to 0.42f, 0.98f to 0.34f, 0.86f to 0.1f, width)
    }
    floor(0.7f, 0.86f, 0.46f)
    strand(WoodDark, 0.085f)
    strand(Color(0xFFE9C48C), 0.065f)
    for (i in 0 until 18) {
        val (x, y) = around(0f, 0f, 1f, i * 20f)
        for (radius in listOf(0.33f, 0.25f)) line(WoodDark, 0.46f + x * radius - 0.012f to 0.6f + y * radius * 0.62f - 0.018f, 0.46f + x * radius + 0.012f to 0.6f + y * radius * 0.62f + 0.018f, 0.009f, alpha = 0.7f)
    }
}

internal fun Square.plantPot() {
    floor(0.44f)
    for ((x, y, turn) in listOf(Triple(0.34f, 0.42f, 35f), Triple(0.66f, 0.42f, -35f), Triple(0.38f, 0.24f, 60f), Triple(0.62f, 0.24f, -60f), Triple(0.5f, 0.17f, 90f))) {
        line(Leafy.deep(0.1f), 0.5f to 0.6f, x to y, 0.022f)
        leaf(Leafy, x, y, 0.3f, turn)
    }
    wedge(Color(0xFFD9784A), 0.28f to 0.6f, 0.72f to 0.6f, 0.64f to 0.9f, 0.36f to 0.9f, corner = 0.03f)
    block(Color(0xFFE58A5B), 0.25f, 0.55f, 0.5f, 0.1f, corner = 0.03f, thick = 0.018f)
}

// ---- Contraires ----

internal fun Square.glass(isFull: Boolean) {
    floor(0.44f)
    polygon(Pane, 0.24f to 0.1f, 0.76f to 0.1f, 0.67f to 0.92f, 0.33f to 0.92f, corner = 0.05f, alpha = 0.55f)
    if (isFull) {
        polygon(Ocean.lit(0.35f), 0.262f to 0.2f, 0.738f to 0.2f, 0.655f to 0.89f, 0.345f to 0.89f, corner = 0.045f)
        oval(Ocean.lit(0.6f), 0.5f, 0.2f, 0.47f, 0.055f)
    }
    val rim = SteelDark
    trail(rim, 0.018f, 0.24f to 0.11f, 0.335f to 0.91f, 0.665f to 0.91f, 0.76f to 0.11f)
    scope.drawOval(rim, at(0.24f, 0.075f), Size(0.52f * side, 0.07f * side), style = Stroke(0.014f * side))
    line(Color.White, 0.345f to 0.28f, 0.4f to 0.74f, 0.03f, alpha = 0.75f)
}

internal fun Square.door(isOpen: Boolean) {
    floor(0.7f, 0.94f)
    block(WoodDark, 0.2f, 0.05f, 0.6f, 0.87f, corner = 0.03f, thick = 0.02f)
    if (isOpen) {
        rect(Color(0xFFFFE9A8), 0.27f, 0.12f, 0.46f, 0.8f, corner = 0.01f)
        rect(Color(0xFFE9B06A), 0.27f, 0.76f, 0.46f, 0.16f, corner = 0f)
        wedge(Ocean, 0.27f to 0.12f, 0.03f to 0.2f, 0.03f to 0.99f, 0.27f to 0.92f, corner = 0.012f, thick = 0.012f)
        ball(Sunny, 0.075f, 0.6f, 0.028f)
    } else {
        block(Ocean, 0.27f, 0.12f, 0.46f, 0.8f, corner = 0.015f, thick = 0f)
        for (y in listOf(0.18f, 0.55f)) for (x in listOf(0.32f, 0.52f)) rect(Ocean.deep(0.2f), x, y, 0.155f, 0.31f, corner = 0.02f)
        ball(Sunny, 0.67f, 0.52f, 0.03f)
    }
}

internal fun Square.lamp(isOn: Boolean) {
    if (isOn) {
        circle(Sunny, 0.5f, 0.38f, 0.44f, alpha = 0.16f)
        circle(Sunny, 0.5f, 0.38f, 0.35f, alpha = 0.22f)
    }
    floor(0.42f)
    line(SteelDark, 0.5f to 0.5f, 0.5f to 0.86f, 0.045f)
    if (isOn) polygon(Color(0xFFFFF3C4), 0.3f to 0.56f, 0.7f to 0.56f, 0.82f to 0.86f, 0.18f to 0.86f, alpha = 0.6f)
    block(Cherry, 0.3f, 0.84f, 0.4f, 0.075f, corner = 0.035f, thick = 0.02f)
    wedge(if (isOn) Sunny else Color(0xFF8E9AB8), 0.36f to 0.14f, 0.64f to 0.14f, 0.8f to 0.56f, 0.2f to 0.56f, corner = 0.04f, thick = 0.022f)
    if (isOn) {
        ball(Color(0xFFFFF3C4), 0.5f, 0.6f, 0.05f)
        for (turn in listOf(-70f, -40f, 40f, 70f)) line(Sunny, around(0.5f, 0.36f, 0.4f, turn), around(0.5f, 0.36f, 0.47f, turn), 0.025f)
    }
}

internal fun Square.shirt(isDirty: Boolean) {
    floor(0.5f)
    wedge(
        if (isDirty) Color.White.deep(0.06f) else Color.White, 0.34f to 0.12f, 0.66f to 0.12f, 0.95f to 0.3f, 0.86f to 0.48f, 0.73f to 0.42f, 0.73f to 0.9f, 0.27f to 0.9f, 0.27f to 0.42f, 0.14f to 0.48f, 0.05f to 0.3f,
        corner = 0.03f, thick = 0.022f,
    )
    for (y in listOf(0.5f, 0.62f, 0.74f)) rect(Ocean, 0.27f, y, 0.46f, 0.05f, corner = 0f)
    arc(Ocean, 0.5f, 0.1f, 0.13f, 15f, 150f, 0.035f)
    if (isDirty) {
        val mud = Color(0xFF8A5A33)
        blob(mud, 0.36f to 0.44f, 0.48f to 0.38f, 0.58f to 0.46f, 0.55f to 0.58f, 0.44f to 0.6f, 0.34f to 0.55f)
        blob(mud, 0.56f to 0.72f, 0.66f to 0.69f, 0.7f to 0.78f, 0.62f to 0.85f, 0.55f to 0.8f)
        for ((x, y, r) in listOf(Triple(0.32f, 0.7f, 0.03f), Triple(0.63f, 0.36f, 0.025f), Triple(0.38f, 0.82f, 0.035f), Triple(0.2f, 0.34f, 0.03f), Triple(0.44f, 0.68f, 0.018f))) circle(mud, x, y, r)
    } else {
        for ((x, y) in listOf(0.88f to 0.68f, 0.12f to 0.7f)) star(Sunny, x, y, 0.06f)
    }
}

// ---- Bruits ----

/** Un haut-parleur, avec [waves] ondes de plus en plus grandes. */
internal fun Square.speaker(waves: Int, color: Color) {
    val x = if (waves > 1) 0.06f else 0.2f
    block(Midnight.lit(0.15f), x, 0.38f, 0.16f, 0.24f, corner = 0.03f, thick = 0.02f)
    wedge(Midnight.lit(0.25f), x + 0.14f to 0.38f, x + 0.36f to 0.18f, x + 0.36f to 0.82f, x + 0.14f to 0.62f, corner = 0.03f, thick = 0.02f)
    for (i in 1..waves) arc(color, x + 0.3f, 0.5f, 0.05f + i * 0.125f, -42f, 84f, if (waves > 1) 0.03f + i * 0.012f else 0.025f)
}

/** Une échelle de lignes, et une note tout en haut ou tout en bas. */
internal fun Square.pitch(isHigh: Boolean) {
    for (i in 0..5) line(PaperLine, 0.12f to 0.1f + i * 0.16f, 0.88f to 0.1f + i * 0.16f, 0.016f)
    val (color, y) = if (isHigh) Cherry to 0.24f else Ocean to 0.82f
    val stem = if (isHigh) y + 0.3f else y - 0.42f
    line(color, (if (isHigh) 0.42f else 0.58f) to y, (if (isHigh) 0.42f else 0.58f) to stem, 0.035f)
    scope.rotate(-20f, at(0.5f, y)) { oval(color, 0.5f, y, 0.2f, 0.145f) }
    val (tip, tail) = if (isHigh) 0.1f to 0.5f else 0.9f to 0.5f
    val back = if (isHigh) 0.09f else -0.09f
    trail(color.lit(0.35f), 0.035f, 0.8f to tail, 0.8f to tip, 0.72f to tip + back)
    line(color.lit(0.35f), 0.8f to tip, 0.88f to tip + back, 0.035f)
}

/** Des coups serrés ou espacés, comme on les code en classe. */
internal fun Square.beats(places: List<Float>, color: Color) {
    line(PaperLine, 0.04f to 0.7f, 0.96f to 0.7f, 0.016f)
    for (x in places) {
        line(color, x to 0.36f, x to 0.68f, 0.03f)
        ball(color, x, 0.34f, 0.055f)
    }
}

/** Un son qui s'arrête tout de suite, ou qui dure. */
internal fun Square.duration(isHeld: Boolean) {
    line(PaperLine, 0.04f to 0.66f, 0.96f to 0.66f, 0.016f)
    if (isHeld) block(Leafy, 0.06f, 0.4f, 0.88f, 0.17f, corner = 0.085f, thick = 0.03f) else ball(Tangerine, 0.2f, 0.48f, 0.095f)
}

// ---- Écrits ----

internal fun Square.recipe() {
    sheet(lines = 4, from = 0.55f)
    // Un gâteau, puis les étapes.
    block(Color(0xFF9A6A3C), 0.32f, 0.27f, 0.36f, 0.14f, corner = 0.03f, thick = 0.02f)
    block(Rosy, 0.31f, 0.22f, 0.38f, 0.08f, corner = 0.035f, thick = 0.01f)
    ball(Cherry, 0.5f, 0.18f, 0.04f)
    for (i in 0..3) circle(listOf(Cherry, Ocean, Sunny, Leafy)[i], 0.25f, 0.55f + i * 0.085f, 0.022f)
}

internal fun Square.envelope(x: Float = 0.07f, y: Float = 0.24f, scale: Float = 1f) {
    fun p(dx: Float, dy: Float) = x + dx * scale to y + dy * scale
    block(Paper, x, y, 0.86f * scale, 0.56f * scale, corner = 0.04f * scale, thick = 0.022f * scale)
    trail(PaperLine, 0.018f * scale, p(0.03f, 0.03f), p(0.43f, 0.34f), p(0.83f, 0.03f))
    line(PaperLine, p(0.03f, 0.53f), p(0.31f, 0.27f), 0.014f * scale)
    line(PaperLine, p(0.83f, 0.53f), p(0.55f, 0.27f), 0.014f * scale)
    val (hx, hy) = p(0.43f, 0.34f)
    circle(Cherry, hx - 0.032f * scale, hy - 0.01f * scale, 0.042f * scale)
    circle(Cherry, hx + 0.032f * scale, hy - 0.01f * scale, 0.042f * scale)
    polygon(Cherry, hx - 0.07f * scale to hy, hx + 0.07f * scale to hy, hx to hy + 0.08f * scale, corner = 0.01f)
}

internal fun Square.letter() {
    floor(0.8f, 0.86f)
    envelope()
    block(Color.White, 0.75f, 0.28f, 0.13f, 0.16f, corner = 0.01f, thick = 0.008f)
    rect(Leafy, 0.77f, 0.3f, 0.09f, 0.12f, corner = 0.01f)
    circle(Sunny, 0.815f, 0.36f, 0.025f)
}

internal fun Square.menu() {
    floor(0.7f)
    wedge(Cherry, 0.5f to 0.1f, 0.88f to 0.06f, 0.88f to 0.86f, 0.5f to 0.92f, corner = 0.02f, thick = 0.018f)
    wedge(Cherry.lit(0.12f), 0.12f to 0.06f, 0.5f to 0.1f, 0.5f to 0.92f, 0.12f to 0.86f, corner = 0.02f, thick = 0.018f)
    polygon(Paper, 0.17f to 0.13f, 0.46f to 0.16f, 0.46f to 0.84f, 0.17f to 0.79f)
    polygon(Paper, 0.54f to 0.16f, 0.83f to 0.13f, 0.83f to 0.79f, 0.54f to 0.84f)
    circle(PaperLine, 0.315f, 0.42f, 0.09f)
    circle(Color.White, 0.315f, 0.42f, 0.06f)
    line(Midnight, 0.205f to 0.32f, 0.205f to 0.55f, 0.016f)
    line(Midnight, 0.425f to 0.32f, 0.425f to 0.55f, 0.016f)
    for (i in 0..4) line(PaperLine, 0.59f to 0.28f + i * 0.1f, (if (i % 2 == 0) 0.77f else 0.7f) to 0.275f + i * 0.1f, 0.022f)
}

internal fun Square.poster() {
    floor(0.6f)
    block(Sunny, 0.16f, 0.06f, 0.68f, 0.84f, corner = 0.03f, thick = 0.018f)
    for ((x, color) in listOf(0.34f to Cherry, 0.5f to Ocean, 0.66f to Leafy)) {
        line(Midnight, x to 0.42f, 0.5f to 0.62f, 0.008f)
        oval(color, x, 0.33f, 0.15f, 0.19f)
        circle(Color.White, x - 0.03f, 0.28f, 0.015f, alpha = 0.9f)
    }
    rect(Cherry, 0.24f, 0.66f, 0.52f, 0.07f, corner = 0.02f)
    for ((y, half) in listOf(0.78f to 0.18f, 0.84f to 0.12f)) line(Midnight, 0.5f - half to y, 0.5f + half to y, 0.02f)
    circle(Cherry, 0.5f, 0.1f, 0.022f)
}

internal fun Square.shoppingList() {
    sheet(0.24f, 0.05f, 0.52f, 0.86f)
    for (i in 0..3) {
        val y = 0.2f + i * 0.17f
        rect(PaperLine, 0.31f, y - 0.035f, 0.075f, 0.075f, corner = 0.012f)
        rect(Color.White, 0.323f, y - 0.022f, 0.049f, 0.049f, corner = 0.006f)
        if (i < 2) trail(Leafy, 0.02f, 0.325f to y, 0.345f to y + 0.025f, 0.39f to y - 0.04f)
        line(Midnight.lit(0.4f), 0.44f to y, (if (i % 2 == 0) 0.69f else 0.62f) to y, 0.022f)
    }
}

internal fun Square.songSheet() {
    sheet(0.12f, 0.08f, 0.76f, 0.8f)
    for (row in 0..1) {
        val top = 0.2f + row * 0.34f
        for (i in 0..4) line(PaperLine, 0.18f to top + i * 0.045f, 0.82f to top + i * 0.045f, 0.008f)
        for ((index, x) in listOf(0.27f, 0.43f, 0.59f, 0.74f).withIndex()) {
            val y = top + listOf(0.13f, 0.09f, 0.045f, 0.11f)[(index + row) % 4]
            line(Midnight, x + 0.03f to y, x + 0.03f to y - 0.13f, 0.014f)
            scope.rotate(-20f, at(x, y)) { oval(listOf(Cherry, Ocean, Leafy, Tangerine)[index], x, y, 0.075f, 0.055f) }
        }
    }
}

internal fun Square.calendar() {
    floor(0.6f)
    block(Paper, 0.14f, 0.1f, 0.72f, 0.8f, corner = 0.05f, thick = 0.022f)
    block(Cherry, 0.14f, 0.1f, 0.72f, 0.19f, corner = 0.05f, thick = 0f)
    for (x in listOf(0.32f, 0.68f)) block(Steel, x - 0.02f, 0.04f, 0.04f, 0.13f, corner = 0.02f, thick = 0.008f)
    for (row in 0..3) for (column in 0..4) rect(if (row == 1 && column == 2) Sunny else PaperLine.lit(0.4f), 0.2f + column * 0.125f, 0.35f + row * 0.13f, 0.095f, 0.095f, corner = 0.02f)
}

internal fun Square.newspaper() {
    floor(0.8f)
    block(Paper.deep(0.05f), 0.12f, 0.06f, 0.76f, 0.84f, corner = 0.015f, thick = 0.02f)
    rect(Midnight, 0.18f, 0.12f, 0.64f, 0.09f, corner = 0.01f)
    rect(Pane, 0.18f, 0.27f, 0.36f, 0.27f, corner = 0.01f)
    circle(Sunny, 0.45f, 0.33f, 0.035f)
    polygon(Leafy, 0.18f to 0.54f, 0.3f to 0.4f, 0.4f to 0.5f, 0.46f to 0.45f, 0.54f to 0.54f, corner = 0.01f)
    for (i in 0..3) line(SteelDark, 0.6f to 0.29f + i * 0.075f, 0.8f to 0.29f + i * 0.075f, 0.018f)
    for (i in 0..3) for (x in listOf(0.2f, 0.43f, 0.66f)) line(SteelDark, x to 0.62f + i * 0.065f, x + 0.14f to 0.62f + i * 0.065f, 0.016f)
}

/** Un livre fermé, vu de face. */
private inline fun Square.book(cover: Color, emblem: Square.() -> Unit) {
    floor(0.64f)
    block(Paper, 0.2f, 0.1f, 0.65f, 0.81f, corner = 0.02f, thick = 0.02f)
    block(cover, 0.15f, 0.06f, 0.67f, 0.82f, corner = 0.035f, thick = 0.018f)
    rect(cover.deep(0.25f), 0.15f, 0.06f, 0.07f, 0.82f, corner = 0.03f)
    emblem()
}

internal fun Square.encyclopedia() = book(Leafy) {
    rect(Paper, 0.28f, 0.14f, 0.48f, 0.1f, corner = 0.02f)
    line(Leafy.deep(0.2f), 0.33f to 0.19f, 0.71f to 0.19f, 0.022f)
    circle(Pane, 0.52f, 0.54f, 0.24f)
    oval(Water, 0.52f, 0.67f, 0.4f, 0.14f)
    duck(0.52f, 0.6f)
}

internal fun Square.storyBook() = book(Grape) {
    circle(Color(0xFFFFE9A8), 0.52f, 0.46f, 0.2f)
    circle(Grape.lit(0.14f), 0.6f, 0.4f, 0.17f)
    for ((x, y, r) in listOf(Triple(0.64f, 0.36f, 0.055f), Triple(0.7f, 0.56f, 0.04f), Triple(0.34f, 0.22f, 0.045f))) star(Sunny, x, y, r)
    rect(Sunny, 0.32f, 0.74f, 0.4f, 0.05f, corner = 0.02f)
}

// ---- Durées ----

internal fun Square.hourglass() {
    floor(0.56f)
    val sand = Color(0xFFF2BE5C)
    blob(Pane, 0.26f to 0.16f, 0.5f to 0.13f, 0.74f to 0.16f, 0.68f to 0.36f, 0.53f to 0.49f, 0.68f to 0.62f, 0.74f to 0.84f, 0.5f to 0.87f, 0.26f to 0.84f, 0.32f to 0.62f, 0.47f to 0.49f, 0.32f to 0.36f)
    polygon(sand, 0.35f to 0.32f, 0.65f to 0.32f, 0.5f to 0.47f, corner = 0.02f)
    line(sand, 0.5f to 0.44f, 0.5f to 0.76f, 0.012f)
    polygon(sand, 0.28f to 0.84f, 0.5f to 0.66f, 0.72f to 0.84f, corner = 0.03f)
    line(Color.White, 0.34f to 0.22f, 0.37f to 0.33f, 0.025f, alpha = 0.9f)
    for (y in listOf(0.06f, 0.83f)) block(Wood, 0.18f, y, 0.64f, 0.08f, corner = 0.03f, thick = 0.02f)
    for (x in listOf(0.22f, 0.78f)) line(WoodDark, x to 0.16f, x to 0.82f, 0.03f)
}

internal fun Square.watch() {
    block(Cherry, 0.39f, 0.02f, 0.22f, 0.9f, corner = 0.05f, thick = 0.02f)
    for (y in listOf(0.79f, 0.84f)) circle(Cherry.deep(0.4f), 0.5f, y, 0.014f)
    block(Steel, 0.74f, 0.44f, 0.08f, 0.07f, corner = 0.02f, thick = 0.01f)
    dial(0.5f, 0.47f, 0.27f, hour = 10, rim = Steel)
}

internal fun Square.alarmClock() {
    floor(0.56f)
    for ((x, tilt) in listOf(0.27f to -34f, 0.73f to 34f)) {
        scope.rotate(tilt, at(x, 0.2f)) { blob(Sunny, x - 0.13f to 0.22f, x - 0.08f to 0.12f, x to 0.09f, x + 0.08f to 0.12f, x + 0.13f to 0.22f, x to 0.235f, thick = 0.012f) }
    }
    line(SteelDark, 0.5f to 0.08f, 0.5f to 0.18f, 0.03f)
    line(SteelDark, 0.42f to 0.08f, 0.58f to 0.08f, 0.035f)
    line(Cherry.deep(0.3f), 0.28f to 0.8f, 0.2f to 0.92f, 0.05f)
    line(Cherry.deep(0.3f), 0.72f to 0.8f, 0.8f to 0.92f, 0.05f)
    dial(0.5f, 0.53f, 0.35f, hour = 7, rim = Cherry)
}

// ---- Autrefois ----

internal fun Square.carriage() {
    floor(0.8f)
    line(WoodDark, 0.8f to 0.74f, 0.98f to 0.66f, 0.028f)
    blob(Sunny, 0.14f to 0.46f, 0.24f to 0.24f, 0.5f to 0.16f, 0.76f to 0.24f, 0.86f to 0.46f, 0.76f to 0.68f, 0.5f to 0.74f, 0.24f to 0.68f, thick = 0.025f)
    block(Ocean, 0.4f, 0.26f, 0.2f, 0.42f, corner = 0.05f, thick = 0.012f)
    rect(Pane, 0.435f, 0.3f, 0.13f, 0.17f, corner = 0.03f)
    for (x in listOf(0.21f, 0.67f)) rect(Pane, x, 0.34f, 0.12f, 0.15f, corner = 0.04f)
    circle(Cherry, 0.57f, 0.54f, 0.014f)
    for ((x, color) in listOf(0.4f to Cherry, 0.5f to Cherry, 0.6f to Cherry)) ball(color, x, if (x == 0.5f) 0.08f else 0.12f, 0.03f)
    rect(Sunny.deep(0.2f), 0.37f, 0.13f, 0.26f, 0.05f, corner = 0.01f)
    for (x in listOf(0.26f, 0.74f)) {
        circle(Cherry.deep(0.2f), x, 0.79f, 0.15f)
        circle(Color.White, x, 0.79f, 0.115f)
        for (i in 0 until 4) line(Cherry.deep(0.2f), around(x, 0.79f, 0.115f, i * 45f), around(x, 0.79f, 0.115f, i * 45f + 180f), 0.014f)
        ball(Sunny, x, 0.79f, 0.035f)
    }
}

internal fun Square.oldPhone() {
    val black = Midnight.lit(0.1f)
    floor(0.7f)
    wedge(black, 0.32f to 0.4f, 0.68f to 0.4f, 0.86f to 0.88f, 0.14f to 0.88f, corner = 0.07f, thick = 0.02f)
    for (x in listOf(0.34f, 0.6f)) block(black, x, 0.29f, 0.06f, 0.14f, corner = 0.02f, thick = 0f)
    trail(black, 0.1f, 0.16f to 0.29f, 0.3f to 0.22f, 0.7f to 0.22f, 0.84f to 0.29f)
    line(black.lit(0.35f), 0.32f to 0.195f, 0.68f to 0.195f, 0.018f)
    circle(Paper, 0.5f, 0.64f, 0.17f)
    for (i in 0 until 10) around(0.5f, 0.64f, 0.12f, i * 32f + 20f).let { (x, y) -> circle(black, x, y, 0.024f) }
    circle(Sunny, 0.5f, 0.64f, 0.055f)
}

internal fun Square.smartphone() {
    floor(0.4f)
    block(Midnight, 0.27f, 0.05f, 0.46f, 0.86f, corner = 0.08f, thick = 0.022f)
    rect(Pane, 0.31f, 0.13f, 0.38f, 0.68f, corner = 0.03f)
    val icons = listOf(Cherry, Sunny, Leafy, Ocean, Grape, Tangerine, Rosy, Water, Leafy)
    icons.forEachIndexed { index, color -> rect(color, 0.345f + index % 3 * 0.112f, 0.24f + index / 3 * 0.14f, 0.085f, 0.085f, corner = 0.022f) }
    circle(Steel, 0.5f, 0.86f, 0.025f)
}

internal fun Square.oilLamp() {
    floor(0.5f)
    circle(Sunny, 0.5f, 0.32f, 0.26f, alpha = 0.22f)
    block(Color(0xFFB9853C), 0.3f, 0.82f, 0.4f, 0.09f, corner = 0.03f, thick = 0.018f)
    blob(Color(0xFFD9A24E), 0.32f to 0.72f, 0.42f to 0.62f, 0.58f to 0.62f, 0.68f to 0.72f, 0.6f to 0.84f, 0.4f to 0.84f, thick = 0.016f)
    flame(Tangerine, 0.5f, 0.54f, 0.26f)
    flame(Sunny, 0.5f, 0.54f, 0.16f)
    blob(Pane.copy(alpha = 0.5f), 0.41f to 0.06f, 0.59f to 0.06f, 0.6f to 0.24f, 0.68f to 0.42f, 0.59f to 0.58f, 0.41f to 0.58f, 0.32f to 0.42f, 0.4f to 0.24f)
    line(Color.White, 0.4f to 0.36f, 0.39f to 0.46f, 0.025f, alpha = 0.9f)
    block(Color(0xFFB9853C), 0.37f, 0.56f, 0.26f, 0.07f, corner = 0.02f, thick = 0.012f)
    arc(Color(0xFFB9853C), 0.7f, 0.74f, 0.09f, -110f, 220f, 0.025f)
}

internal fun Square.quill() {
    floor(0.6f, 0.92f, 0.44f)
    blob(Ocean.lit(0.4f), 0.44f to 0.68f, 0.5f to 0.34f, 0.7f to 0.12f, 0.93f to 0.03f, 0.88f to 0.3f, 0.68f to 0.56f, 0.5f to 0.72f, thick = 0.014f)
    line(Color.White, 0.4f to 0.8f, 0.88f to 0.09f, 0.016f)
    for ((x, y) in listOf(0.58f to 0.53f, 0.68f to 0.39f, 0.78f to 0.24f)) line(Ocean, x to y, x + 0.09f to y - 0.02f, 0.01f)
    block(Midnight, 0.2f, 0.62f, 0.42f, 0.28f, corner = 0.09f, thick = 0.022f)
    block(Midnight.lit(0.2f), 0.3f, 0.55f, 0.22f, 0.1f, corner = 0.03f, thick = 0.012f)
    rect(Paper, 0.28f, 0.72f, 0.26f, 0.1f, corner = 0.02f)
}

internal fun Square.castle() {
    val stone = Color(0xFFC3CAD9)
    floor(0.92f)
    block(stone.deep(0.08f), 0.24f, 0.44f, 0.52f, 0.46f, corner = 0.01f, thick = 0.02f)
    for (i in 0..3) rect(stone.deep(0.08f), 0.27f + i * 0.13f, 0.37f, 0.075f, 0.09f, corner = 0.01f)
    for (x in listOf(0.06f, 0.7f)) {
        block(stone, x, 0.32f, 0.24f, 0.58f, corner = 0.01f, thick = 0.02f)
        for (i in 0..2) rect(stone, x + i * 0.088f, 0.25f, 0.064f, 0.09f, corner = 0.01f)
        rect(Midnight.lit(0.2f), x + 0.095f, 0.47f, 0.05f, 0.13f, corner = 0.025f)
    }
    line(SteelDark, 0.82f to 0.25f, 0.82f to 0.06f, 0.016f)
    polygon(Cherry, 0.825f to 0.06f, 0.97f to 0.11f, 0.825f to 0.16f, corner = 0.008f)
    block(WoodDark, 0.4f, 0.6f, 0.2f, 0.3f, corner = 0.09f, thick = 0f)
    rect(WoodDark, 0.4f, 0.75f, 0.2f, 0.15f, corner = 0f)
    for (x in listOf(0.45f, 0.5f, 0.55f)) line(Midnight, x to 0.65f, x to 0.89f, 0.01f)
}

internal fun Square.dinosaur() {
    val skin = Color(0xFF6DBE8A)
    floor(0.76f, 0.92f)
    for (x in listOf(0.36f, 0.6f)) block(skin.deep(0.18f), x, 0.66f, 0.1f, 0.24f, corner = 0.04f, thick = 0.01f)
    blob(
        skin, 0.02f to 0.76f, 0.2f to 0.62f, 0.34f to 0.44f, 0.52f to 0.42f, 0.66f to 0.46f, 0.72f to 0.3f, 0.75f to 0.13f, 0.88f to 0.08f, 0.97f to 0.17f, 0.88f to 0.24f, 0.84f to 0.4f, 0.78f to 0.64f, 0.62f to 0.76f, 0.4f to 0.76f, 0.22f to 0.73f,
        thick = 0.018f,
    )
    for (x in listOf(0.28f, 0.68f)) block(skin, x, 0.66f, 0.11f, 0.25f, corner = 0.045f, thick = 0.012f)
    for ((x, y) in listOf(0.4f to 0.52f, 0.52f to 0.5f, 0.6f to 0.58f, 0.46f to 0.62f)) circle(skin.deep(0.22f), x, y, 0.026f)
    eye(0.86f, 0.145f, 0.02f)
    curve(Midnight, 0.9f to 0.2f, 0.93f to 0.215f, 0.955f to 0.185f, 0.01f)
}
