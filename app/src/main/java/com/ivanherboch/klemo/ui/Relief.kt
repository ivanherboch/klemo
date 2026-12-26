package com.ivanherboch.klemo.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset

// Le relief de Klémo : des jouets en bois peint, épais et aux coins ronds. La lumière vient toujours d'en haut à gauche.
// Ce qui se touche a une épaisseur ; le décor et les détails restent plats.

/** L'ombre de toute chose : l'encre bleu nuit, jamais du noir. */
private val Shade = Color(0xFF232A4D)

/** La même couleur en pleine lumière. */
internal fun Color.lit(amount: Float) = lerp(this, Color.White, amount).copy(alpha = alpha)

/** La même couleur à l'ombre : ce qui domine baisse le moins, et le jaune devient ambré, jamais gris. */
internal fun Color.deep(amount: Float): Color {
    fun shaded(channel: Float) = channel * (1f - amount * (1.35f - 0.8f * channel))
    return Color(shaded(red), shaded(green), shaded(blue), alpha)
}

/** L'ombre d'une carte au sol : quelques voiles, chacun plus large que le précédent. */
private const val SOFT_LAYERS = 7
private const val SOFT_VEIL = 0.019f

/** Épaisseur d'une touche ou d'une carte, vue par-dessous, et son ombre douce au sol. Elles débordent un peu : la mise en page ne change pas. */
internal fun Modifier.thick(shape: Shape, depth: Dp, edge: Color): Modifier = thick(shape, depth, soft = edge.alpha == 1f) { edge }

/** La même, dont la couleur [edge] peut changer sans rien recomposer. [soft] : avec son ombre au sol. */
internal fun Modifier.thick(shape: Shape, depth: Dp, soft: Boolean = true, edge: () -> Color): Modifier = drawWithCache {
    val outline = shape.createOutline(size, layoutDirection, this)
    val thick = depth.toPx()
    val veils = if (!soft) emptyList() else List(SOFT_LAYERS) { layer ->
        val spread = thick * (0.05f + 0.21f * layer)
        spread to shape.createOutline(Size(size.width + 2f * spread, size.height + 2f * spread), layoutDirection, this)
    }
    onDrawBehind {
        for ((spread, veil) in veils) translate(-spread, thick * 1.75f - spread) { drawOutline(veil, Shade, alpha = SOFT_VEIL) }
        translate(top = thick) { drawOutline(outline, edge()) }
    }
}

/** De quoi laisser voir l'épaisseur et l'ombre d'une carte autour d'elle. */
private val HALO = 18.dp

/** Un calque [layer] plus grand que ce qu'il contient, sans rien déplacer : pâlie, une carte garde son épaisseur et son ombre au lieu d'être coupée à ses bords. */
internal fun Modifier.wideLayer(layer: GraphicsLayerScope.() -> Unit): Modifier = layout { measurable, constraints ->
    val room = HALO.roundToPx()
    val card = measurable.measure(constraints.offset(2 * room, 2 * room))
    layout(card.width - 2 * room, card.height - 2 * room) { card.place(-room, -room) }
}.graphicsLayer(layer).padding(HALO)

/** Le bord du papier blanc : un bleu très pâle, franc sur l'herbe comme sur le sable. */
private val PaperEdge = Color(0xFFD9E1F1)

/** Le bord d'une surface [face] : la même couleur à l'ombre. */
internal fun edgeOf(face: Color): Color = if (face == Color.White) PaperEdge else face.deep(0.3f)

/** Au-delà de cette clarté, une surface est du papier. */
private const val PAPER_LUMINANCE = 0.66f

/** Une touche de couleur est un peu plus claire en haut ; le papier, blanc ou pâle, reste uni : les photos s'y fondent. */
internal fun faceOf(color: Color): Brush =
    if (color.luminance() > PAPER_LUMINANCE) SolidColor(color) else Brush.verticalGradient(listOf(color.lit(0.14f), color))

/** La même couleur, plus vive : ce qui domine monte le plus, sans blanchir. */
private fun Color.vivid(amount: Float) = Color((red * (1f + amount)).coerceAtMost(1f), (green * (1f + amount)).coerceAtMost(1f), (blue * (1f + amount)).coerceAtMost(1f), alpha)

/** Un bouton qui agit : bombé, plus vif là où la lumière tombe, avec un filet brillant en haut, comme la flèche verte de l'accueil. [bright] : assez sombre pour y lire du texte s'il est faux. */
internal fun Modifier.glossy(color: Color, shape: Shape, bright: Boolean): Modifier = drawWithCache {
    val face = if (bright) Brush.verticalGradient(0f to color.vivid(0.30f).lit(0.08f), 0.6f to color.vivid(0.12f), 1f to color) else faceOf(color)
    val line = 2.dp.toPx()
    val rim = shape.createOutline(Size(size.width - 2 * line, size.height - 2 * line), layoutDirection, this)
    val light = Brush.verticalGradient(0f to Color.White.copy(alpha = 0.55f), 0.45f to Color.White.copy(alpha = 0f))
    onDrawBehind {
        drawOutline(shape.createOutline(size, layoutDirection, this), face)
        translate(line, line) { drawOutline(rim, light, style = Stroke(line)) }
    }
}

// ---- Contours ----

/** Un polygone aux sommets adoucis de [radius] : on doit pouvoir les compter. */
internal fun roundedPolygon(points: List<Offset>, radius: Float): Path = Path().apply {
    points.forEachIndexed { i, corner ->
        val before = points[(i + points.size - 1) % points.size] - corner
        val after = points[(i + 1) % points.size] - corner
        val start = corner + before * (radius / before.getDistance()).coerceAtMost(0.5f)
        val end = corner + after * (radius / after.getDistance()).coerceAtMost(0.5f)
        if (i == 0) moveTo(start.x, start.y) else lineTo(start.x, start.y)
        quadraticTo(corner.x, corner.y, end.x, end.y)
    }
    close()
}

private fun Path.moved(by: Offset): Path = Path().also { it.addPath(this, by) }

internal fun Path.turned(degrees: Float, around: Offset): Path = apply {
    if (degrees == 0f) return@apply
    transform(
        Matrix().apply {
            translate(around.x, around.y)
            rotateZ(degrees)
            translate(-around.x, -around.y)
        },
    )
}

// ---- Volumes ----

/** Tranche d'une pièce, dessinée en quelques couches : aucune encoche aux coins ni sur les côtés d'un disque. */
private const val EDGE_LAYERS = 7

/** Une pièce de bois peint, de l'épaisseur [thick] : son ombre, sa tranche, sa face éclairée et un filet de lumière. */
internal fun DrawScope.piece(path: Path, color: Color, thick: Float, shadow: Boolean = true) {
    val box = path.getBounds()
    if (shadow) translate(top = thick * 1.9f) { drawPath(path, Shade, alpha = 0.10f * color.alpha) }
    val edge = color.deep(0.36f)
    for (layer in EDGE_LAYERS downTo 1) translate(top = thick * layer / EDGE_LAYERS) { drawPath(path, edge) }
    drawPath(path, Brush.linearGradient(listOf(color.lit(0.18f), color, color.deep(0.05f)), box.topLeft, box.bottomRight))
    val light = thick * 0.38f
    drawPath(Path.combine(PathOperation.Difference, path, path.moved(Offset(light, light))), Color.White, alpha = 0.36f * color.alpha)
}

/** Une boule brillante : perle, balle, tête de pion. */
internal fun DrawScope.marble(color: Color, center: Offset, radius: Float, alpha: Float = 1f, shadow: Boolean = true) {
    if (shadow) drawOval(Shade, center + Offset(-0.82f, 0.78f) * radius, Size(1.64f, 0.42f) * radius, alpha = 0.13f * alpha)
    val lamp = center + Offset(-0.34f, -0.4f) * radius
    drawCircle(Brush.radialGradient(0f to color.lit(0.32f), 0.5f to color, 1f to color.deep(0.34f), center = lamp, radius = radius * 1.55f), radius, center, alpha)
    glint(center + Offset(-0.38f, -0.46f) * radius, radius, alpha)
}

/** Un reflet ovale, penché. */
internal fun DrawScope.glint(at: Offset, radius: Float, alpha: Float = 1f) =
    rotate(-38f, at) { drawOval(Color.White, at - Offset(0.24f, 0.13f) * radius, Size(0.48f, 0.26f) * radius, alpha = 0.72f * alpha) }

/** Un jeton à compter : un disque épais au bord creusé. */
internal fun DrawScope.counter(color: Color, center: Offset, radius: Float, alpha: Float = 1f) {
    val thick = radius * 0.17f
    val middle = center - Offset(0f, thick * 0.6f)
    val r = radius * 0.94f
    if (alpha == 1f) drawCircle(Shade, r, middle + Offset(0f, thick * 1.9f), alpha = 0.10f)
    drawCircle(color.deep(0.36f), r, middle + Offset(0f, thick), alpha)
    drawCircle(Brush.linearGradient(listOf(color.lit(0.2f), color), middle - Offset(r, r), middle + Offset(r, r)), r, middle, alpha)
    drawCircle(color.deep(0.14f), r * 0.66f, middle, alpha, Stroke(r * 0.09f))
    drawArc(Color.White, 190f, 70f, false, middle - Offset(r, r) * 0.84f, Size(r, r) * 1.68f, 0.55f * alpha, Stroke(r * 0.1f, cap = StrokeCap.Round))
}

// ---- Un carré à dessiner ----

/** Dessine dans le plus grand carré centré ; [draw] y travaille de 0 à 1. */
internal inline fun DrawScope.inSquare(draw: Square.() -> Unit) {
    val side = size.minDimension
    Square(this, side, Offset((size.width - side) / 2f, (size.height - side) / 2f)).draw()
}

/** Une feuille de 1 sur 1. À plat : [rect], [circle], [oval], [polygon], [line], [curve]. En relief : [block], [disc], [wedge], [ball]. */
internal class Square(val scope: DrawScope, val side: Float, val origin: Offset) {
    fun at(x: Float, y: Float) = Offset(origin.x + x * side, origin.y + y * side)

    // À plat.

    fun rect(color: Color, x: Float, y: Float, width: Float, height: Float, corner: Float = 0.02f, alpha: Float = 1f) =
        scope.drawRoundRect(color, at(x, y), Size(width * side, height * side), CornerRadius(corner * side), alpha = alpha)

    fun circle(color: Color, x: Float, y: Float, radius: Float, alpha: Float = 1f) = scope.drawCircle(color, radius * side, at(x, y), alpha)

    fun oval(color: Color, x: Float, y: Float, width: Float, height: Float, alpha: Float = 1f) =
        scope.drawOval(color, at(x - width / 2f, y - height / 2f), Size(width * side, height * side), alpha)

    fun polygon(color: Color, vararg points: Pair<Float, Float>, corner: Float = 0.02f, alpha: Float = 1f) =
        scope.drawPath(roundedPolygon(points.map { (x, y) -> at(x, y) }, corner * side), color, alpha)

    fun line(color: Color, from: Pair<Float, Float>, to: Pair<Float, Float>, width: Float, alpha: Float = 1f) =
        scope.drawLine(color, at(from.first, from.second), at(to.first, to.second), strokeWidth = width * side, cap = StrokeCap.Round, alpha = alpha)

    /** Une courbe de [from] à [to], tirée vers [pull]. */
    fun curve(color: Color, from: Pair<Float, Float>, pull: Pair<Float, Float>, to: Pair<Float, Float>, width: Float, alpha: Float = 1f) {
        val path = Path().apply {
            at(from.first, from.second).let { moveTo(it.x, it.y) }
            val middle = at(pull.first, pull.second)
            val end = at(to.first, to.second)
            quadraticTo(middle.x, middle.y, end.x, end.y)
        }
        scope.drawPath(path, color, alpha, Stroke(width * side, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }

    /** Un fond qui change doucement de couleur, de [top] en haut à [bottom] en bas. */
    fun fade(top: Color, bottom: Color, from: Float = 0f, to: Float = 1f) =
        scope.drawRect(Brush.verticalGradient(listOf(top, bottom), at(0f, from).y, at(0f, to).y), at(0f, from), Size(side, (to - from) * side))

    // En relief.

    fun block(color: Color, x: Float, y: Float, width: Float, height: Float, corner: Float = 0.03f, thick: Float = 0.025f, shadow: Boolean = false) {
        val box = Rect(at(x, y), Size(width * side, height * side))
        scope.piece(Path().apply { addRoundRect(RoundRect(box, CornerRadius(corner * side))) }, color, thick * side, shadow)
    }

    fun disc(color: Color, x: Float, y: Float, radius: Float, thick: Float = 0.025f, shadow: Boolean = false) =
        scope.piece(Path().apply { addOval(Rect(at(x, y), radius * side)) }, color, thick * side, shadow)

    fun wedge(color: Color, vararg points: Pair<Float, Float>, corner: Float = 0.04f, thick: Float = 0.025f, shadow: Boolean = false) =
        scope.piece(roundedPolygon(points.map { (x, y) -> at(x, y) }, corner * side), color, thick * side, shadow)

    fun ball(color: Color, x: Float, y: Float, radius: Float, shadow: Boolean = false) = scope.marble(color, at(x, y), radius * side, shadow = shadow)
}
