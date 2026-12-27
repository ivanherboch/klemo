package com.ivanherboch.klemo.content

import kotlin.math.abs

/**
 * Le modèle d'une écriture cursive : ses traits, et la réglure du cahier où ils se posent.
 * [ground] est la hauteur de la ligne où l'on écrit, [interline] l'écart entre deux lignes.
 */
class CursiveModel(val strokes: List<List<StrokePoint>>, val ground: Float, val interline: Float)

/**
 * La cursive minuscule de l'école, à tracer à partir de la grande section : une lettre s'écrit d'un seul geste, dans le sens enseigné,
 * et les deux lettres d'un son s'attachent. Les points des « i » et les barres des « t » viennent à la fin, comme sur le cahier.
 *
 * Les hauteurs sont celles du cahier Séyès : un interligne pour le corps des lettres, trois pour les boucles (b, f, h, k, l), deux pour les lettres droites (d, t),
 * et deux sous la ligne (f, g, j, p, q, y, z). Le « o » finit par sa petite boucle, d'où part la lettre suivante.
 * Aucune lettre ne commence par un trait d'attaque séparé : l'élan des lettres à boucle fait partie du geste, et les autres partent de leur sommet, comme dans la police.
 *
 * Les gestes suivent la police « Playwrite France », conçue pour l'école et accordée à ces hauteurs par `scripts/lecteur/police.py` ;
 * `scripts/lecteur/cursive.py` vérifie qu'ils ne la quittent pas.
 *
 * Pur Kotlin, zéro dépendance Android.
 */
object CursiveStrokes {
    /** Repères de la police : la ligne où l'on écrit, et un interligne, qui est aussi la hauteur d'un « a ». */
    private const val GROUND = 552f
    private const val INTERLINE = 137f

    /** Place d'une lettre sur l'ardoise, et taille au plus : un « a » ne remplit pas toute l'ardoise, un « m » y tient. */
    private const val ROOM = 0.78f
    private const val LARGEST = 0.0034f

    /** Les boucles hautes sont étroites : on les élargit pour qu'un doigt y passe sans les fermer. */
    private const val WIDEST = 1.6f

    private const val SMOOTH = 6

    private const val ROUND = "337,430 314,420 284,415 257,424 238,449 231,487 238,524 255,545 279,551 305,543 325,522 337,488 337,420"
    private const val EXIT = "337,500 339,532 346,547 357,551 368,549 378,542"
    private const val LOW_LOOP = "337,585 337,770 331,802 317,820 297,826 278,819 264,800 260,770 266,715 283,665 308,622 337,592 360,575 380,560"
    private const val HIGH_LOOP = "183,553 210,546 232,526 250,494 274,435 295,360 306,285 308,195 302,160 280,143 258,157 249,195 249,260"

    /**
     * Le chemin du crayon, point par point. « / » : le crayon repart dans un autre sens sans se lever ; « ; » : il se lève.
     */
    private val paths: Map<Char, String> = mapOf(
        'a' to "$ROUND / 337,420 $EXIT",
        'b' to "$HIGH_LOOP 249,350 249,480 253,520 267,545 293,553 320,545 340,518 348,480 343,444 330,414",
        'c' to "327,434 310,421 284,415 257,424 237,449 228,487 235,523 254,545 282,552 308,545 332,527",
        'd' to "$ROUND 337,340 337,278 / 337,278 337,340 337,420 $EXIT",
        'e' to "187,554 222,547 252,529 278,500 295,470 299,445 291,425 267,415 243,425 229,458 233,495 248,528 267,547 291,552 316,545 337,528",
        'f' to "$HIGH_LOOP 249,460 249,600 249,770 254,803 268,821 282,826 298,820 309,803 313,775 308,705 296,630 281,575 258,518 / 258,518 280,505 305,498",
        'g' to "$ROUND / 337,420 $LOW_LOOP",
        'h' to "$HIGH_LOOP 249,400 249,550 / 249,550 250,480 262,447 285,423 313,415 338,424 351,447 353,480 353,525 357,545 369,552 382,549 394,542",
        'i' to "240,420 240,500 242,533 249,548 260,552 272,549 282,541 ; 240,338 240,341",
        'j' to "246,420 246,585 246,770 240,802 226,820 206,826 187,819 174,800 171,770 177,715 195,665 219,622 246,592 269,575 288,560 ; 246,338 246,341",
        'k' to "$HIGH_LOOP 249,400 249,550 / 249,550 250,480 262,447 285,424 313,415 329,422 333,440 325,462 300,478 270,484 / 270,484 290,505 312,533 330,549 345,552 360,547 370,538",
        'l' to "$HIGH_LOOP 249,350 249,510 252,538 263,551 276,550 289,543",
        'm' to "194,447 200,425 221,416 240,425 248,452 248,550 / 248,550 249,480 262,445 285,422 309,416 334,425 348,455 348,550 / 348,550 349,480 362,445 385,422 409,416 434,425 447,455 447,520 452,545 465,552 477,549 488,544",
        'n' to "194,447 200,425 221,416 240,425 248,452 248,550 / 248,550 249,480 262,445 285,422 313,416 338,425 351,452 352,520 357,545 370,552 382,549 393,544",
        'o' to "305,418 286,415 258,424 239,449 232,484 238,520 257,545 287,553 316,545 336,520 343,484 336,449 320,427 298,417 276,421 259,433 258,449 273,462 297,466 322,462 346,449 377,428",
        'p' to "242,420 242,820 / 242,820 242,650 242,480 253,448 277,423 306,415 332,425 345,452 343,490 338,522 343,545 360,552 373,550 385,543",
        'q' to "$ROUND / 337,420 337,820",
        'r' to "183,553 208,543 227,516 238,470 241,430 236,405 / 236,405 243,425 262,427 290,418 308,420 321,434 322,465 319,515 323,543 336,552 348,550 360,543",
        's' to "186,553 212,545 235,512 252,465 261,435 262,402 / 262,402 264,432 285,452 310,474 327,500 331,522 322,544 300,554 275,552 255,543",
        't' to "247,278 247,400 247,520 250,540 260,550 272,552 288,548 301,538 ; 217,421 296,421",
        'u' to "240,422 240,500 244,530 258,548 280,552 305,545 328,525 342,490 342,422 / 342,422 342,510 345,538 357,552 370,550 384,543",
        'v' to "194,447 200,425 221,416 240,425 248,452 248,500 253,530 268,548 291,553 318,546 337,522 346,482 341,445 328,415",
        'w' to "194,447 200,425 221,416 240,425 248,452 248,500 253,530 268,548 288,552 312,545 330,525 337,490 337,420 / 337,420 337,505 343,532 358,548 378,552 402,546 422,522 431,482 426,445 413,415",
        'x' to "227,455 238,428 263,415 287,423 302,448 305,482 300,515 285,542 258,552 238,545 225,528 ; 382,446 372,425 351,416 325,424 310,448 305,482 309,515 325,542 350,553 370,547 384,531",
        'y' to "240,422 240,500 244,530 258,548 280,552 305,545 328,525 342,490 342,422 / 342,422 342,585 342,770 336,802 322,820 302,826 283,819 269,800 265,770 271,715 288,665 313,622 342,592 366,575 387,561",
        'z' to "229,435 247,421 273,416 297,424 310,448 306,472 290,490 272,502 245,517 / 245,517 270,519 292,532 306,560 312,600 313,690 308,750 296,795 280,818 263,824 245,816 232,795 229,768 236,705 258,645 286,598 316,568 345,543",
        'é' to accented("285,315 253,365"),
        'è' to accented("245,315 277,365"),
        'ê' to accented("235,366 266,320 / 266,320 300,366"),
        'ç' to "327,434 310,421 284,415 257,424 237,449 228,487 235,523 254,545 282,552 308,545 332,527 ; 282,553 275,590 / 275,590 290,590 302,602 299,620 280,629 252,624",
    )

    private fun accented(accent: String) = "187,554 222,547 252,529 278,500 295,470 299,445 291,425 267,415 243,425 229,458 233,495 248,528 267,547 291,552 316,545 337,528 ; $accent"

    /** Un trait sans lever le crayon : des courbes, qui ne se touchent qu'aux demi-tours. */
    private class Pen(val curves: List<List<StrokePoint>>) {
        fun moved(dx: Float) = Pen(curves.map { curve -> curve.map { StrokePoint(it.x + dx, it.y) } })
    }

    private fun pens(letter: Char): List<Pen> = paths.getValue(letter).split(" ; ").map { pen ->
        Pen(pen.split(" / ").map { curve -> curve.split(' ').map { point -> point.split(',').let { (x, y) -> StrokePoint(x.toFloat(), y.toFloat()) } } })
    }

    /** Vrai pour une lettre, ou deux lettres attachées. */
    fun has(graphemeOrChar: String): Boolean = Progression.displayToken(graphemeOrChar).lowercase().let { it.length in 1..2 && it.all { letter -> letter in paths } }

    fun modelFor(graphemeOrChar: String): CursiveModel {
        val text = Progression.displayToken(graphemeOrChar).lowercase()
        val pens = if (text.length == 1) pens(text[0]) else attached(pens(text[0]), pens(text[1]))
        val strokes = pens.map { pen -> pen.curves.map(::smooth).reduce { path, curve -> path + curve.drop(1) } }
        val points = strokes.flatten()
        val (left, right) = points.minOf { it.x } to points.maxOf { it.x }
        val (top, bottom) = points.minOf { it.y } to points.maxOf { it.y }
        val scale = minOf(LARGEST, ROOM / (bottom - top), ROOM / (right - left))
        val wide = scale * minOf(WIDEST, LARGEST / scale, ROOM / ((right - left) * scale)).coerceAtLeast(1f)
        fun height(y: Float) = 0.5f + (y - (top + bottom) / 2f) * scale
        return CursiveModel(
            strokes = strokes.map { stroke -> stroke.map { StrokePoint(0.5f + (it.x - (left + right) / 2f) * wide, height(it.y)) } },
            ground = height(GROUND),
            interline = INTERLINE * scale,
        )
    }

    /** La fin de la première lettre mène au début de la seconde, sans lever le crayon ; seul un « q », qui finit tout en bas, ne s'attache pas. */
    private fun attached(first: List<Pen>, second: List<Pen>): List<Pen> {
        val leaving = first.first().curves.let { if (it.last().last().x < it.last().maxOf { point -> point.x } - INTERLINE / 3) it + listOf(backAlong(it.last())) else it }
        val end = leaving.last().last()
        val arriving = second.first().curves
        val start = arriving.first().first()
        val high = end.y < GROUND - INTERLINE / 2
        // La petite boucle d'un « o » part déjà vers la droite : elle va droit à la lettre suivante.
        val rising = high && leaving.last().let { it[it.size - 2].x < end.x }
        val far = leaving.flatten().maxOf { it.x }
        if (end.y > GROUND + INTERLINE / 2) return first + second.map { it.moved(far + STEM_GAP - start.x) }
        // Un trait droit commence en haut, un peu plus loin ; un élan se partage avec la fin de la lettre d'avant.
        val stem = arriving.first()[1].let { it.x == start.x && it.y > start.y }
        val climbing = arriving.first().indices.takeWhile { start.y > GROUND && arriving.first()[it].y > GROUND - INTERLINE }
        val shared = climbing.minByOrNull { abs(arriving.first()[it].y - end.y) } ?: 0
        val dx = end.x - arriving.first()[shared].x + if (rising) LOOP_GAP else if (stem) STEM_GAP else if (high) HIGH_GAP else HOOK_GAP.takeIf { climbing.isEmpty() } ?: 0f
        val moved = second.map { it.moved(dx) }
        val entry = moved.first().curves
        val rest = if (stem) entry.first().take(1) else entry.first().drop(shared + 1)
        // Du haut, le lien se creuse un peu ; du bas, il monte en s'arrondissant.
        val bridge = when {
            rising -> emptyList()
            high -> listOf(StrokePoint(end.x + DIP, end.y + DIP / 2))
            climbing.isEmpty() -> listOf(StrokePoint(end.x + (rest.first().x - end.x) * 0.3f, end.y + (rest.first().y - end.y) * 0.25f))
            else -> emptyList()
        }
        val path = leaving.last().dropLast(if (climbing.isEmpty() && !high) 1 else 0) + bridge + rest
        val link = if (stem) listOf(path, entry.first()) else listOf(path)
        return listOf(Pen(leaving.dropLast(1) + link + entry.drop(1))) + first.drop(1) + moved.drop(1)
    }

    /** Un « s » finit à gauche : le crayon revient par le bas avant la lettre suivante. */
    private fun backAlong(curve: List<StrokePoint>): List<StrokePoint> = curve.asReversed().take(3) + StrokePoint(curve.maxOf { it.x } + 12f, GROUND - 10f)

    private const val STEM_GAP = 52f
    private const val HIGH_GAP = 30f
    private const val LOOP_GAP = 14f
    private const val HOOK_GAP = 34f
    private const val DIP = 24f

    /** Une courbe douce qui passe par chaque point (Catmull-Rom). */
    private fun smooth(points: List<StrokePoint>): List<StrokePoint> {
        fun at(i: Int) = points[i.coerceIn(points.indices)]
        return listOf(points.first()) + (0 until points.lastIndex).flatMap { i ->
            val (a, b, c, d) = listOf(at(i - 1), at(i), at(i + 1), at(i + 2))
            (1..SMOOTH).map { step ->
                val t = step.toFloat() / SMOOTH
                fun mix(before: Float, from: Float, to: Float, after: Float) =
                    0.5f * (2 * from + (to - before) * t + (2 * before - 5 * from + 4 * to - after) * t * t + (3 * from - before - 3 * to + after) * t * t * t)
                StrokePoint(mix(a.x, b.x, c.x, d.x), mix(a.y, b.y, c.y, d.y))
            }
        }
    }
}
