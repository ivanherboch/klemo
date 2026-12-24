package com.ivanherboch.klemo.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate

// Les personnages des contes, les animaux et leurs maisons.

// ---- Contes ----

/** La tête d'un loup ou d'un renard, vue de face. */
private fun Square.wildHead(coat: Color, cheeks: Color, isWicked: Boolean) {
    floor(0.5f, 0.95f)
    for (s in listOf(-1f, 1f)) {
        wedge(coat.deep(0.1f), 0.5f + s * 0.13f to 0.26f, 0.5f + s * 0.4f to 0.04f, 0.5f + s * 0.38f to 0.42f, corner = 0.03f, thick = 0.014f)
        polygon(Midnight.lit(0.25f), 0.5f + s * 0.22f to 0.25f, 0.5f + s * 0.35f to 0.13f, 0.5f + s * 0.33f to 0.34f, corner = 0.02f)
    }
    blob(coat, 0.5f to 0.2f, 0.78f to 0.3f, 0.92f to 0.55f, 0.72f to 0.74f, 0.5f to 0.92f, 0.28f to 0.74f, 0.08f to 0.55f, 0.22f to 0.3f, thick = 0.02f)
    for (s in listOf(-1f, 1f)) blob(cheeks, 0.5f + s * 0.06f to 0.56f, 0.5f + s * 0.24f to 0.52f, 0.5f + s * 0.38f to 0.56f, 0.5f + s * 0.2f to 0.74f, 0.5f to 0.88f)
    blob(cheeks, 0.4f to 0.6f, 0.5f to 0.52f, 0.6f to 0.6f, 0.6f to 0.78f, 0.5f to 0.87f, 0.4f to 0.78f)
    for (s in listOf(-1f, 1f)) {
        oval(Color.White, 0.5f + s * 0.18f, 0.44f, 0.14f, if (isWicked) 0.11f else 0.12f)
        eye(0.5f + s * 0.17f, 0.45f, 0.034f)
        if (isWicked) line(Midnight, 0.5f + s * 0.08f to 0.4f, 0.5f + s * 0.28f to 0.33f, 0.03f) else line(coat.deep(0.12f), 0.5f + s * 0.1f to 0.375f, 0.5f + s * 0.27f to 0.41f, 0.04f)
    }
    oval(Midnight, 0.5f, 0.6f, 0.13f, 0.09f)
    if (isWicked) {
        blob(Color(0xFF5B2333), 0.36f to 0.71f, 0.5f to 0.735f, 0.64f to 0.71f, 0.5f to 0.85f)
        for (x in listOf(0.42f, 0.5f, 0.58f)) polygon(Color.White, x - 0.032f to 0.722f, x + 0.032f to 0.722f, x to 0.785f, corner = 0.004f)
    } else {
        curve(Midnight, 0.4f to 0.72f, 0.5f to 0.8f, 0.62f to 0.69f, 0.02f)
    }
}

internal fun Square.wolf() = wildHead(Color(0xFF7F8AA3), Color(0xFFD7DDE9), isWicked = true)

internal fun Square.fox() = wildHead(Color(0xFFEE8436), Color(0xFFFFF4E4), isWicked = false)

/** Une petite figurine de bois : une robe, une tête ronde et un sourire. [behind] et [above] : ce qui passe derrière et devant la tête. */
private inline fun Square.figurine(dress: Color, hair: Color, behind: Square.() -> Unit = {}, above: Square.() -> Unit) {
    floor(0.56f)
    behind()
    blob(hair, 0.32f to 0.32f, 0.5f to 0.18f, 0.68f to 0.32f, 0.71f to 0.52f, 0.5f to 0.56f, 0.29f to 0.52f)
    for (s in listOf(-1f, 1f)) {
        line(dress.deep(0.12f), 0.5f + s * 0.1f to 0.58f, 0.5f + s * 0.24f to 0.68f, 0.07f)
        circle(SkinTone, 0.5f + s * 0.27f, 0.7f, 0.038f)
    }
    wedge(dress, 0.42f to 0.5f, 0.58f to 0.5f, 0.77f to 0.9f, 0.23f to 0.9f, corner = 0.05f)
    disc(SkinTone, 0.5f, 0.37f, 0.155f, thick = 0.012f)
    for (s in listOf(-1f, 1f)) {
        eye(0.5f + s * 0.06f, 0.375f, 0.02f)
        circle(Rosy, 0.5f + s * 0.1f, 0.42f, 0.025f, alpha = 0.6f)
    }
    above()
}

internal fun Square.princess() = figurine(Rosy, Color(0xFFF2B632)) {
    blob(Color(0xFFF2B632), 0.345f to 0.35f, 0.4f to 0.23f, 0.5f to 0.2f, 0.6f to 0.23f, 0.655f to 0.35f, 0.5f to 0.27f)
    curve(Cherry, 0.45f to 0.44f, 0.5f to 0.475f, 0.55f to 0.44f, 0.014f)
    wedge(Sunny, 0.37f to 0.22f, 0.35f to 0.06f, 0.44f to 0.14f, 0.5f to 0.03f, 0.56f to 0.14f, 0.65f to 0.06f, 0.63f to 0.22f, corner = 0.01f, thick = 0.012f)
    for ((x, color) in listOf(0.43f to Cherry, 0.5f to Ocean, 0.57f to Cherry)) circle(color, x, 0.185f, 0.016f)
    for ((x, y) in listOf(0.36f to 0.84f, 0.5f to 0.84f, 0.64f to 0.84f)) circle(Color.White, x, y, 0.022f, alpha = 0.9f)
}

internal fun Square.fairy() = figurine(
    Color(0xFF7CC6EE), Color(0xFF9A6A3C),
    behind = {
        for (s in listOf(-1f, 1f)) {
            blob(Color(0xFFD9ECFB), 0.5f + s * 0.06f to 0.56f, 0.5f + s * 0.26f to 0.32f, 0.5f + s * 0.45f to 0.34f, 0.5f + s * 0.42f to 0.54f, 0.5f + s * 0.2f to 0.62f, thick = 0.01f)
            blob(Color(0xFFD9ECFB), 0.5f + s * 0.06f to 0.6f, 0.5f + s * 0.32f to 0.62f, 0.5f + s * 0.36f to 0.76f, 0.5f + s * 0.18f to 0.78f, thick = 0.01f)
        }
    },
) {
    blob(Color(0xFF9A6A3C), 0.345f to 0.36f, 0.4f to 0.23f, 0.5f to 0.2f, 0.6f to 0.23f, 0.655f to 0.36f, 0.52f to 0.28f)
    curve(Cherry, 0.45f to 0.44f, 0.5f to 0.475f, 0.55f to 0.44f, 0.014f)
    line(Wood, 0.77f to 0.7f, 0.86f to 0.3f, 0.022f)
    star(Sunny, 0.87f, 0.2f, 0.11f)
    for ((x, y) in listOf(0.72f to 0.12f, 0.96f to 0.06f, 0.7f to 0.24f)) circle(Sunny, x, y, 0.016f)
}

internal fun Square.witch() = figurine(
    Color(0xFF6A4BA8), Color(0xFF9AA3B5),
    behind = {
        line(WoodDark, 0.8f to 0.18f, 0.8f to 0.7f, 0.03f)
        wedge(Sunny.deep(0.15f), 0.77f to 0.68f, 0.83f to 0.68f, 0.92f to 0.92f, 0.68f to 0.92f, corner = 0.02f, thick = 0.012f)
    },
) {
    val hat = Midnight.lit(0.06f)
    polygon(SkinTone.deep(0.16f), 0.485f to 0.385f, 0.515f to 0.385f, 0.56f to 0.455f, 0.49f to 0.44f, corner = 0.008f)
    curve(Midnight, 0.44f to 0.475f, 0.5f to 0.455f, 0.55f to 0.48f, 0.014f)
    for (s in listOf(-1f, 1f)) line(Midnight, 0.5f + s * 0.03f to 0.345f, 0.5f + s * 0.09f to 0.325f, 0.014f)
    wedge(hat, 0.37f to 0.27f, 0.46f to 0.05f, 0.6f to 0.01f, 0.56f to 0.1f, 0.63f to 0.27f, corner = 0.02f, thick = 0.01f)
    rect(Cherry, 0.375f, 0.215f, 0.25f, 0.045f, corner = 0.01f)
    oval(hat, 0.5f, 0.275f, 0.48f, 0.07f)
}

internal fun Square.ogre() {
    floor(0.8f)
    val coat = Color(0xFF7A9A4A)
    for (s in listOf(-1f, 1f)) {
        block(Midnight.lit(0.15f), 0.5f + s * 0.15f - 0.09f, 0.82f, 0.18f, 0.09f, corner = 0.04f, thick = 0.012f)
        trail(coat.deep(0.12f), 0.13f, 0.5f + s * 0.26f to 0.52f, 0.5f + s * 0.38f to 0.68f)
        circle(SkinTone.deep(0.06f), 0.5f + s * 0.4f, 0.75f, 0.065f)
    }
    blob(coat, 0.28f to 0.48f, 0.5f to 0.42f, 0.72f to 0.48f, 0.82f to 0.7f, 0.68f to 0.86f, 0.32f to 0.86f, 0.18f to 0.7f, thick = 0.018f)
    rect(WoodDark, 0.19f, 0.71f, 0.62f, 0.06f, corner = 0.01f)
    block(Sunny, 0.45f, 0.695f, 0.1f, 0.09f, corner = 0.015f, thick = 0.008f)
    disc(SkinTone.deep(0.06f), 0.5f, 0.29f, 0.23f, thick = 0.014f)
    // Une barbe en broussaille, une grande bouche et de gros sourcils.
    blob(Color(0xFF8A4B2A), 0.27f to 0.3f, 0.36f to 0.4f, 0.5f to 0.36f, 0.64f to 0.4f, 0.73f to 0.3f, 0.7f to 0.47f, 0.6f to 0.54f, 0.5f to 0.59f, 0.4f to 0.54f, 0.3f to 0.47f)
    blob(Color(0xFF5B2333), 0.37f to 0.41f, 0.5f to 0.425f, 0.63f to 0.41f, 0.5f to 0.52f)
    for (x in listOf(0.43f, 0.5f, 0.57f)) rect(Color.White, x - 0.022f, 0.42f, 0.044f, 0.032f, corner = 0.008f)
    ball(SkinTone.deep(0.16f), 0.5f, 0.33f, 0.05f)
    for (s in listOf(-1f, 1f)) {
        eye(0.5f + s * 0.09f, 0.25f, 0.026f)
        line(Color(0xFF8A4B2A), 0.5f + s * 0.04f to 0.2f, 0.5f + s * 0.16f to 0.17f, 0.04f)
        blob(Color(0xFF8A4B2A), 0.5f + s * 0.06f to 0.08f, 0.5f + s * 0.2f to 0.12f, 0.5f + s * 0.23f to 0.26f, 0.5f + s * 0.16f to 0.15f)
    }
}

internal fun Square.dragon() {
    val scales = Color(0xFF3FAE7C)
    floor(0.7f)
    blob(scales.deep(0.24f), 0.44f to 0.5f, 0.3f to 0.16f, 0.1f to 0.1f, 0.14f to 0.3f, 0.04f to 0.36f, 0.16f to 0.5f, 0.3f to 0.6f, thick = 0.012f)
    for ((x, y) in listOf(0.13f to 0.13f, 0.08f to 0.36f)) line(scales.deep(0.4f), 0.4f to 0.54f, x to y, 0.012f)
    curve(scales, 0.3f to 0.82f, 0f to 0.92f, 0.08f to 0.66f, 0.07f)
    polygon(Cherry, 0.02f to 0.7f, 0.08f to 0.56f, 0.15f to 0.69f, corner = 0.01f)
    for ((x, y) in listOf(0.31f to 0.48f, 0.38f to 0.37f, 0.44f to 0.26f, 0.47f to 0.14f)) polygon(Sunny, x - 0.05f to y + 0.08f, x - 0.03f to y - 0.05f, x + 0.07f to y + 0.03f, corner = 0.01f)
    blob(
        scales, 0.25f to 0.78f, 0.3f to 0.54f, 0.43f to 0.4f, 0.46f to 0.2f, 0.6f to 0.1f, 0.74f to 0.17f, 0.8f to 0.29f, 0.7f to 0.36f, 0.62f to 0.36f, 0.64f to 0.56f, 0.62f to 0.8f, 0.44f to 0.88f,
        thick = 0.02f,
    )
    blob(Color(0xFFF6E0A0), 0.5f to 0.5f, 0.58f to 0.46f, 0.6f to 0.64f, 0.56f to 0.82f, 0.46f to 0.84f, 0.46f to 0.66f)
    for (y in listOf(0.58f, 0.67f, 0.76f)) line(Color(0xFFD9B95E), 0.49f to y, 0.575f to y, 0.012f)
    for (x in listOf(0.34f, 0.56f)) block(scales.deep(0.12f), x, 0.8f, 0.15f, 0.1f, corner = 0.045f, thick = 0.01f)
    eye(0.61f, 0.2f, 0.028f)
    circle(Midnight, 0.75f, 0.24f, 0.012f)
    // Le feu qu'il crache.
    scope.rotate(100f, at(0.8f, 0.31f)) {
        flame(Tangerine, 0.8f, 0.33f, 0.24f)
        flame(Sunny, 0.8f, 0.32f, 0.14f)
    }
}

// ---- Petits et parents ----

internal fun Square.puppy() {
    val fur = Color(0xFFE3B073)
    val ear = Color(0xFF9A6236)
    floor(0.5f, 0.95f)
    disc(fur, 0.5f, 0.5f, 0.36f, thick = 0.022f)
    for (s in listOf(-1f, 1f)) blob(ear, 0.5f + s * 0.2f to 0.19f, 0.5f + s * 0.36f to 0.2f, 0.5f + s * 0.46f to 0.42f, 0.5f + s * 0.44f to 0.68f, 0.5f + s * 0.33f to 0.66f, 0.5f + s * 0.28f to 0.4f, thick = 0.014f)
    blob(Color.White, 0.34f to 0.66f, 0.42f to 0.54f, 0.58f to 0.54f, 0.66f to 0.66f, 0.58f to 0.8f, 0.42f to 0.8f)
    blob(Rosy.deep(0.06f), 0.46f to 0.72f, 0.54f to 0.72f, 0.555f to 0.83f, 0.5f to 0.88f, 0.445f to 0.83f)
    for (s in listOf(-1f, 1f)) {
        eye(0.5f + s * 0.14f, 0.45f, 0.042f)
        curve(Midnight, 0.5f to 0.65f, 0.5f + s * 0.05f to 0.75f, 0.5f + s * 0.11f to 0.68f, 0.016f)
    }
    oval(Midnight, 0.5f, 0.59f, 0.13f, 0.09f)
}

internal fun Square.kitten() {
    val fur = Color(0xFF9FA8BE)
    floor(0.5f, 0.95f)
    for (s in listOf(-1f, 1f)) {
        wedge(fur, 0.5f + s * 0.1f to 0.2f, 0.5f + s * 0.34f to 0.04f, 0.5f + s * 0.38f to 0.42f, corner = 0.03f, thick = 0.014f)
        polygon(Rosy, 0.5f + s * 0.2f to 0.2f, 0.5f + s * 0.3f to 0.13f, 0.5f + s * 0.32f to 0.3f, corner = 0.02f)
    }
    disc(fur, 0.5f, 0.53f, 0.36f, thick = 0.022f)
    for (dx in listOf(-0.09f, 0f, 0.09f)) line(fur.deep(0.3f), 0.5f + dx to 0.22f, 0.5f + dx * 0.8f to 0.33f, 0.028f)
    blob(Color.White, 0.36f to 0.69f, 0.43f to 0.59f, 0.57f to 0.59f, 0.64f to 0.69f, 0.57f to 0.79f, 0.43f to 0.79f)
    for (s in listOf(-1f, 1f)) {
        circle(Color(0xFF9BD36A), 0.5f + s * 0.15f, 0.49f, 0.066f)
        eye(0.5f + s * 0.15f, 0.49f, 0.042f)
        curve(Midnight, 0.5f to 0.68f, 0.5f + s * 0.04f to 0.76f, 0.5f + s * 0.1f to 0.7f, 0.014f)
        for (dy in listOf(-0.035f, 0.02f)) line(Midnight, 0.5f + s * 0.17f to 0.68f + dy * 0.5f, 0.5f + s * 0.43f to 0.67f + dy * 1.8f, 0.009f)
    }
    polygon(Rosy.deep(0.12f), 0.455f to 0.625f, 0.545f to 0.625f, 0.5f to 0.68f, corner = 0.012f)
}

internal fun Square.chick() {
    floor(0.46f)
    for (x in listOf(0.42f, 0.56f)) {
        line(Tangerine, x to 0.82f, x to 0.91f, 0.026f)
        line(Tangerine, x - 0.045f to 0.92f, x + 0.05f to 0.92f, 0.026f)
    }
    disc(Sunny, 0.48f, 0.6f, 0.26f, thick = 0.02f)
    disc(Sunny, 0.55f, 0.3f, 0.19f, thick = 0.012f)
    for (dx in listOf(-0.04f, 0f, 0.04f)) line(Sunny.deep(0.1f), 0.53f to 0.12f, 0.53f + dx to 0.055f, 0.02f)
    blob(Sunny.deep(0.14f), 0.3f to 0.54f, 0.46f to 0.53f, 0.5f to 0.64f, 0.38f to 0.73f, 0.27f to 0.67f)
    polygon(Tangerine, 0.71f to 0.27f, 0.85f to 0.32f, 0.71f to 0.37f, corner = 0.015f)
    eye(0.61f, 0.27f, 0.03f)
    circle(Tangerine, 0.55f, 0.36f, 0.032f, alpha = 0.35f)
}

internal fun Square.calf() {
    val patch = Color(0xFF9A6236)
    floor(0.46f, 0.95f)
    for (s in listOf(-1f, 1f)) blob(if (s < 0) patch else Color.White, 0.5f + s * 0.24f to 0.3f, 0.5f + s * 0.4f to 0.2f, 0.5f + s * 0.48f to 0.3f, 0.5f + s * 0.42f to 0.42f, 0.5f + s * 0.26f to 0.42f, thick = 0.012f)
    blob(Color.White, 0.5f to 0.12f, 0.7f to 0.2f, 0.75f to 0.42f, 0.7f to 0.68f, 0.5f to 0.8f, 0.3f to 0.68f, 0.25f to 0.42f, 0.3f to 0.2f, thick = 0.02f)
    blob(patch, 0.31f to 0.2f, 0.45f to 0.15f, 0.47f to 0.36f, 0.42f to 0.52f, 0.3f to 0.54f, 0.26f to 0.38f)
    blob(Rosy.lit(0.3f), 0.28f to 0.74f, 0.4f to 0.63f, 0.6f to 0.63f, 0.72f to 0.74f, 0.62f to 0.9f, 0.38f to 0.9f, thick = 0.014f)
    for (s in listOf(-1f, 1f)) {
        eye(0.5f + s * 0.12f, 0.43f, 0.042f)
        oval(Rosy.deep(0.3f), 0.5f + s * 0.09f, 0.74f, 0.05f, 0.065f)
        ball(Buttery, 0.5f + s * 0.12f, 0.13f, 0.035f)
    }
    curve(Midnight, 0.41f to 0.82f, 0.5f to 0.87f, 0.59f to 0.82f, 0.014f)
}

/** Une tête de mouton dans sa laine bouclée. */
private fun Square.woolly(wool: Color, face: Color) {
    for (i in 0 until 9) around(0.5f, 0.45f, 0.27f, i * 40f).let { (x, y) -> disc(wool, x, y, 0.135f, thick = 0.012f) }
    circle(wool, 0.5f, 0.45f, 0.28f)
    for (s in listOf(-1f, 1f)) blob(face.deep(0.08f), 0.5f + s * 0.2f to 0.42f, 0.5f + s * 0.38f to 0.4f, 0.5f + s * 0.45f to 0.5f, 0.5f + s * 0.3f to 0.54f, thick = 0.01f)
    blob(face, 0.5f to 0.3f, 0.66f to 0.38f, 0.68f to 0.58f, 0.6f to 0.8f, 0.5f to 0.86f, 0.4f to 0.8f, 0.32f to 0.58f, 0.34f to 0.38f, thick = 0.014f)
    for ((x, y) in listOf(0.42f to 0.27f, 0.52f to 0.24f, 0.6f to 0.29f, 0.49f to 0.31f)) circle(wool, x, y, 0.07f)
    for (s in listOf(-1f, 1f)) {
        eye(0.5f + s * 0.09f, 0.53f, 0.036f)
        curve(Midnight, 0.5f to 0.75f, 0.5f + s * 0.03f to 0.8f, 0.5f + s * 0.07f to 0.76f, 0.013f)
    }
    polygon(Midnight.lit(0.15f), 0.455f to 0.69f, 0.545f to 0.69f, 0.5f to 0.745f, corner = 0.012f)
}

internal fun Square.lamb() {
    floor(0.4f, 0.95f)
    woolly(Color(0xFFF4F1EA), Color(0xFFF7D9C4))
}

internal fun Square.ram() {
    floor(0.4f, 0.95f)
    woolly(Color(0xFFE2D8C6), Color(0xFF8C7A6B))
    for (s in listOf(-1f, 1f)) {
        val horn = Color(0xFFD9A860)
        val x = 0.5f + s * 0.33f
        arc(horn.deep(0.35f), x, 0.4f, 0.13f, if (s < 0) -30f else 210f, if (s < 0) -290f else 290f, 0.105f)
        arc(horn, x, 0.395f, 0.13f, if (s < 0) -30f else 210f, if (s < 0) -290f else 290f, 0.085f)
        for (i in 0..5) {
            val turn = 90f - 45f * i
            line(horn.deep(0.3f), around(x, 0.395f, 0.1f, s * turn), around(x, 0.395f, 0.165f, s * turn), 0.012f)
        }
    }
}

internal fun Square.piglet() {
    val pink = Color(0xFFF9B4C6)
    floor(0.5f, 0.95f)
    for (s in listOf(-1f, 1f)) wedge(pink.deep(0.12f), 0.5f + s * 0.12f to 0.2f, 0.5f + s * 0.4f to 0.1f, 0.5f + s * 0.34f to 0.4f, corner = 0.05f, thick = 0.012f)
    disc(pink, 0.5f, 0.52f, 0.36f, thick = 0.022f)
    block(pink.deep(0.12f), 0.34f, 0.53f, 0.32f, 0.21f, corner = 0.1f, thick = 0.018f)
    for (s in listOf(-1f, 1f)) {
        oval(pink.deep(0.55f), 0.5f + s * 0.065f, 0.635f, 0.045f, 0.075f)
        eye(0.5f + s * 0.16f, 0.44f, 0.038f)
        circle(Cherry, 0.5f + s * 0.25f, 0.6f, 0.045f, alpha = 0.2f)
    }
    curve(Midnight, 0.41f to 0.8f, 0.5f to 0.85f, 0.59f to 0.8f, 0.016f)
}

internal fun Square.rooster() {
    floor(0.5f)
    for ((color, dx) in listOf(Leafy to 0f, Ocean to 0.05f, Grape to 0.1f, Tangerine to 0.15f)) curve(color, 0.34f to 0.62f, -0.02f + dx to 0.5f - dx * 0.6f, 0.06f + dx to 0.2f + dx * 0.35f, 0.075f)
    for (x in listOf(0.45f, 0.56f)) {
        line(Sunny.deep(0.15f), x to 0.8f, x to 0.91f, 0.026f)
        line(Sunny.deep(0.15f), x - 0.04f to 0.92f, x + 0.055f to 0.92f, 0.026f)
    }
    for ((x, y) in listOf(0.58f to 0.1f, 0.66f to 0.07f, 0.74f to 0.1f)) circle(Cherry, x, y, 0.05f)
    blob(Color(0xFFF4F1EA), 0.24f to 0.5f, 0.36f to 0.48f, 0.5f to 0.44f, 0.56f to 0.22f, 0.66f to 0.12f, 0.77f to 0.17f, 0.8f to 0.3f, 0.76f to 0.56f, 0.64f to 0.78f, 0.44f to 0.82f, 0.28f to 0.7f, thick = 0.02f)
    blob(Tangerine.lit(0.15f), 0.36f to 0.56f, 0.54f to 0.54f, 0.58f to 0.64f, 0.44f to 0.73f, 0.34f to 0.67f)
    polygon(Sunny.deep(0.06f), 0.79f to 0.2f, 0.95f to 0.25f, 0.79f to 0.29f, corner = 0.01f)
    blob(Cherry, 0.76f to 0.29f, 0.82f to 0.31f, 0.81f to 0.42f, 0.75f to 0.4f)
    eye(0.7f, 0.21f, 0.026f)
}

// ---- Autres animaux et leurs maisons ----

internal fun Square.snake() {
    val green = Color(0xFF63B75C)
    floor(0.8f, 0.86f)
    fun body(color: Color, width: Float) {
        curve(color, 0.07f to 0.78f, 0.24f to 0.98f, 0.38f to 0.74f, width)
        curve(color, 0.38f to 0.74f, 0.5f to 0.52f, 0.62f to 0.74f, width)
        curve(color, 0.62f to 0.74f, 0.96f to 0.98f, 0.84f to 0.56f, width)
        curve(color, 0.84f to 0.56f, 0.76f to 0.42f, 0.8f to 0.28f, width)
    }
    body(green.deep(0.3f), 0.125f)
    body(green, 0.1f)
    for ((x, y) in listOf(0.16f to 0.84f, 0.29f to 0.83f, 0.42f to 0.68f, 0.55f to 0.65f, 0.7f to 0.82f, 0.84f to 0.76f, 0.83f to 0.56f)) circle(Sunny, x, y, 0.022f)
    line(Cherry, 0.64f to 0.25f, 0.55f to 0.27f, 0.014f)
    trail(Cherry, 0.01f, 0.52f to 0.24f, 0.55f to 0.27f, 0.52f to 0.31f)
    blob(green, 0.64f to 0.26f, 0.72f to 0.16f, 0.84f to 0.16f, 0.89f to 0.25f, 0.82f to 0.34f, 0.72f to 0.33f, thick = 0.014f)
    eye(0.75f, 0.22f, 0.024f)
}

internal fun Square.snail() {
    val flesh = Color(0xFFE8C48F)
    val shell = Color(0xFFC77B48)
    floor(0.8f, 0.87f)
    for ((x, tip) in listOf(0.79f to 0.74f, 0.86f to 0.92f)) {
        line(flesh.deep(0.12f), x to 0.56f, tip to 0.32f, 0.025f)
        ball(Midnight, tip, 0.31f, 0.028f)
    }
    blob(flesh, 0.04f to 0.82f, 0.3f to 0.72f, 0.66f to 0.7f, 0.74f to 0.54f, 0.86f to 0.5f, 0.94f to 0.6f, 0.88f to 0.78f, 0.7f to 0.85f, 0.3f to 0.86f, thick = 0.014f)
    disc(shell, 0.42f, 0.49f, 0.28f, thick = 0.022f)
    for ((radius, start) in listOf(0.2f to -20f, 0.13f to 160f, 0.06f to -20f)) arc(shell.deep(0.4f), 0.42f + if (start < 0) 0f else 0.02f, 0.5f, radius, start, 250f, 0.024f)
    curve(Midnight, 0.84f to 0.68f, 0.88f to 0.71f, 0.92f to 0.66f, 0.012f)
}

internal fun Square.bee() {
    for ((x, turn) in listOf(0.42f to -28f, 0.58f to 20f)) scope.rotate(turn, at(x, 0.4f)) { oval(Color(0xFFD9ECFB), x, 0.26f, 0.22f, 0.38f) }
    floor(0.5f, 0.9f)
    val body = arrayOf(0.16f to 0.58f, 0.26f to 0.42f, 0.5f to 0.37f, 0.74f to 0.42f, 0.86f to 0.58f, 0.74f to 0.74f, 0.5f to 0.79f, 0.26f to 0.74f)
    polygon(Midnight, 0.17f to 0.53f, 0.05f to 0.58f, 0.17f to 0.63f, corner = 0.006f)
    blob(Sunny, *body, thick = 0.02f)
    for ((x, half) in listOf(0.33f to 0.16f, 0.48f to 0.19f, 0.62f to 0.17f)) line(Midnight, x to 0.58f - half, x to 0.58f + half, 0.06f)
    eye(0.77f, 0.54f, 0.032f)
    curve(Midnight, 0.76f to 0.64f, 0.8f to 0.67f, 0.83f to 0.62f, 0.014f)
    for ((x, tip) in listOf(0.72f to 0.78f, 0.78f to 0.88f)) {
        curve(Midnight, x to 0.44f, x to 0.3f, tip to 0.28f, 0.014f)
        circle(Midnight, tip, 0.28f, 0.022f)
    }
}

internal fun Square.nest() {
    floor(0.76f, 0.86f)
    val straw = Color(0xFFB98A4E)
    oval(straw.deep(0.35f), 0.5f, 0.52f, 0.78f, 0.24f)
    for ((x, turn) in listOf(0.35f to -10f, 0.65f to 10f, 0.5f to 0f)) scope.rotate(turn, at(x, 0.45f)) { ball(Pane.deep(0.05f), x, 0.43f, 0.13f) }
    blob(straw, 0.08f to 0.52f, 0.3f to 0.59f, 0.5f to 0.6f, 0.7f to 0.59f, 0.92f to 0.52f, 0.82f to 0.76f, 0.6f to 0.86f, 0.4f to 0.86f, 0.18f to 0.76f, thick = 0.018f)
    for ((from, to) in listOf((0.12f to 0.6f) to (0.45f to 0.74f), (0.2f to 0.74f) to (0.52f to 0.65f), (0.5f to 0.8f) to (0.86f to 0.62f), (0.6f to 0.66f) to (0.8f to 0.76f), (0.3f to 0.82f) to (0.66f to 0.78f), (0.03f to 0.56f) to (0.2f to 0.6f), (0.82f to 0.58f) to (0.97f to 0.5f))) {
        line(straw.lit(0.35f), from, to, 0.016f)
    }
}

internal fun Square.hive() {
    floor(0.7f)
    val straw = Color(0xFFF0B63C)
    listOf(0.17f to 0.26f, 0.29f to 0.42f, 0.41f to 0.54f, 0.53f to 0.62f, 0.65f to 0.66f, 0.77f to 0.62f).forEach { (y, width) -> block(straw, 0.5f - width / 2f, y - 0.065f, width, 0.145f, corner = 0.065f, thick = 0.014f) }
    circle(Midnight.lit(0.1f), 0.5f, 0.66f, 0.085f)
    for ((x, y) in listOf(0.14f to 0.24f, 0.86f to 0.34f, 0.8f to 0.12f)) {
        oval(Color(0xFFD9ECFB), x, y - 0.04f, 0.06f, 0.05f)
        oval(Sunny, x, y, 0.095f, 0.065f)
        line(Midnight, x to y - 0.026f, x to y + 0.026f, 0.017f)
    }
}

internal fun Square.kennel() {
    floor(0.8f)
    block(Wood, 0.16f, 0.42f, 0.68f, 0.48f, corner = 0.02f, thick = 0.02f)
    for (y in listOf(0.55f, 0.67f, 0.79f)) line(WoodDark, 0.18f to y, 0.82f to y, 0.01f, alpha = 0.7f)
    wedge(Cherry, 0.5f to 0.07f, 0.95f to 0.47f, 0.05f to 0.47f, corner = 0.04f)
    circle(Midnight.lit(0.08f), 0.5f, 0.66f, 0.16f)
    rect(Midnight.lit(0.08f), 0.34f, 0.66f, 0.32f, 0.24f, corner = 0f)
    // Un os, pour dire de qui c'est la maison.
    line(Paper, 0.42f to 0.33f, 0.58f to 0.33f, 0.04f)
    for (x in listOf(0.41f, 0.59f)) for (y in listOf(0.31f, 0.35f)) circle(Paper, x, y, 0.028f)
}

internal fun Square.caterpillar() {
    val green = Color(0xFF8CC63F)
    floor(0.86f, 0.8f)
    val rings = listOf(0.13f to 0.66f, 0.27f to 0.6f, 0.41f to 0.56f, 0.55f to 0.6f, 0.68f to 0.64f)
    for ((x, y) in rings) line(Midnight, x to y + 0.08f, x to y + 0.145f, 0.024f)
    rings.forEachIndexed { index, (x, y) -> ball(if (index % 2 == 0) green else Sunny, x, y, 0.1f) }
    for ((x, tip) in listOf(0.79f to 0.74f, 0.87f to 0.94f)) {
        line(Midnight, x to 0.4f, tip to 0.28f, 0.018f)
        circle(Cherry, tip, 0.28f, 0.026f)
    }
    ball(green, 0.83f, 0.52f, 0.14f)
    for (x in listOf(0.79f, 0.89f)) eye(x, 0.49f, 0.024f)
    curve(Midnight, 0.8f to 0.58f, 0.84f to 0.62f, 0.89f to 0.57f, 0.014f)
}

internal fun Square.chrysalis() {
    line(WoodDark, 0.06f to 0.14f, 0.94f to 0.09f, 0.06f)
    leaf(Leafy, 0.2f, 0.24f, 0.28f, 50f)
    leaf(Leafy, 0.82f, 0.2f, 0.26f, 120f)
    line(Color(0xFFE6E0CF), 0.5f to 0.12f, 0.5f to 0.24f, 0.02f)
    val pod = Color(0xFFA7B65A)
    blob(pod, 0.5f to 0.19f, 0.63f to 0.3f, 0.68f to 0.5f, 0.61f to 0.72f, 0.5f to 0.92f, 0.39f to 0.72f, 0.32f to 0.5f, 0.37f to 0.3f, thick = 0.02f)
    for ((y, half) in listOf(0.38f to 0.14f, 0.5f to 0.15f, 0.62f to 0.13f, 0.73f to 0.085f)) curve(pod.deep(0.35f), 0.5f - half to y, 0.5f to y + 0.07f, 0.5f + half to y, 0.016f)
    curve(pod.lit(0.4f), 0.42f to 0.3f, 0.36f to 0.42f, 0.38f to 0.56f, 0.025f)
}
