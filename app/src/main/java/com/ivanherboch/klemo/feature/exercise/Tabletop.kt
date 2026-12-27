package com.ivanherboch.klemo.feature.exercise

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import com.ivanherboch.klemo.content.Board
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.ui.BoardPlan
import kotlin.math.ceil

/**
 * La table de jeu, en pixels : le plateau, puis les pièces à prendre, dessous en portrait, ou à côté en paysage ([sideways]) : à droite, ou à gauche pour un gaucher.
 * Que du calcul, sans rien d'affiché : c'est ici que se décide où tombe une pièce lâchée.
 */
internal class Tabletop(private val ex: Exercise.Arrange, area: Size, sideways: Boolean, gap: Float, leftHanded: Boolean = false) {
    val plan = BoardPlan(ex.board)

    /** Le plateau : le plus grand possible, en laissant aux pièces une place où les prendre. */
    val board: Rect

    /** L'étagère où attendent les pièces. */
    val tray: Rect

    init {
        val few = ex.pieces.size == 1
        if (sideways) {
            // Dix pommes, ou des crayons debout sur une seule ligne : il faut alors une étagère plus grande que le plateau.
            val roomy = ex.board is Board.Stairs || ex.board is Board.Plate || ex.board is Board.Share
            val side = minOf(area.height / plan.height, (area.width - gap) * if (few) 0.72f else if (roomy) 0.48f else 0.62f)
            val shelf = minOf(area.width - gap - side, side * if (few) 0.45f else if (roomy) 1.1f else 0.8f)
            val left = (area.width - side - gap - shelf) / 2f + if (leftHanded) shelf + gap else 0f
            val height = side * plan.height
            board = Rect(Offset(left, (area.height - height) / 2f), Size(side, height))
            val shelfHeight = if (few) minOf(area.height, shelf) else minOf(area.height, maxOf(height, side * 0.62f, if (roomy) shelf * 0.75f else 0f))
            tray = Rect(Offset(if (leftHanded) board.left - gap - shelf else board.right + gap, (area.height - shelfHeight) / 2f), Size(shelf, shelfHeight))
        } else {
            val side = minOf(area.width, area.height * (if (few) 0.72f else 0.6f) / plan.height)
            val height = side * plan.height
            val shelf = minOf(area.height - gap - height, side * if (few) 0.36f else 0.62f)
            val top = (area.height - height - gap - shelf) / 2f
            board = Rect(Offset((area.width - side) / 2f, top), Size(side, height))
            val shelfWidth = if (few) minOf(area.width, shelf * 1.6f) else area.width
            tray = Rect(Offset((area.width - shelfWidth) / 2f, board.bottom + gap), Size(shelfWidth, shelf))
        }
    }

    val spots: List<Rect> = plan.spots.map(::onBoard)

    /** Le coin de l'étagère où l'on prend chaque pièce : bien plus grand qu'elle quand elle est petite. */
    val homes: List<Rect> = cells()

    /** Une pièce à prendre est à la taille de sa place : c'est en la comparant que l'enfant trouve. Une photo, elle, s'agrandit. */
    val waiting: List<Rect> = homes.mapIndexed { piece, cell -> fit(landingOf(piece).size, cell, if (ex.board.isCompared) 1f else 1.7f) }

    fun landing(spot: Int, before: Int): Rect = onBoard(plan.landing(spot, before))

    /** La taille d'une pièce sous le doigt : jamais plus petite que sur l'étagère. */
    fun heldSize(piece: Int): Size = maxOf(landingOf(piece).size, waiting[piece].size, compareBy { it.width })

    /** La pièce que l'on prend en touchant [at]. */
    fun pieceAt(at: Offset, placed: Map<Int, Int>): Int? = homes.indices.filter { it !in placed && homes[it].contains(at) }.minByOrNull { (homes[it].center - at).getDistance() }

    /** Dans l'assiette, celle que l'on reprend en touchant [at], ou juste à côté. */
    fun givenAt(at: Offset, placed: Map<Int, Int>): Int? {
        if (!ex.board.isHandedOver) return null
        return placed.entries.filter { (_, spot) -> spots[spot].inflate(board.width * 0.02f).contains(at) }.minByOrNull { (_, spot) -> (spots[spot].center - at).getDistance() }?.key
    }

    /**
     * La place où tombe la pièce [piece] lâchée en [at], nulle si elle revient sur l'étagère sans que ce soit une erreur.
     * Un petit doigt lâche souvent un peu à côté : la bonne place attire de plus loin que les autres.
     */
    fun spotUnder(at: Offset, piece: Int, placed: Map<Int, Int>): Int? {
        val free = spots.indices.filter { ex.isFree(it, placed) }
        fun distance(spot: Int) = (spots[spot].center - at).getDistance()
        return when {
            // Des boîtes ou des assiettes : en plein dedans, c'est elle, même fausse ; juste à côté, la plus proche.
            ex.board.isShared -> free.firstOrNull { spots[it].contains(at) } ?: free.filter { spots[it].inflate(board.width * NEAR).contains(at) }.minByOrNull(::distance)
            // Le train et le collier se remplissent : n'importe où dessus, c'est au bon endroit.
            ex.board.goesOnItsOwn -> if (board.contains(at)) free.minByOrNull(::distance) else null
            // En plein sur une place : c'est elle, même fausse. Les pièces d'une image, elles, se recouvrent.
            else -> free.firstOrNull { ex.board !is Board.Picture && core(it).contains(at) }
                ?: free.filter { it in ex.pieces[piece].fits && spots[it].inflate(board.width * NEAR).contains(at) }.minByOrNull(::distance)
                ?: free.filter { spots[it].contains(at) }.minByOrNull(::distance)
        }
    }

    /** Le milieu d'une place. */
    private fun core(spot: Int): Rect = with(spots[spot]) { Rect(left + width * 0.2f, top + height * 0.2f, right - width * 0.2f, bottom - height * 0.2f) }

    private fun landingOf(piece: Int): Rect = landing(ex.pieces[piece].fits.first(), 0)

    private fun onBoard(rect: Rect) = Rect(board.topLeft + rect.topLeft * board.width, rect.size * board.width)

    private fun fit(size: Size, cell: Rect, most: Float): Rect {
        val scale = minOf(cell.width * FILLED / size.width, cell.height * FILLED / size.height, most)
        return Rect(cell.center - Offset(size.width, size.height) * scale / 2f, size * scale)
    }

    /** Autant de cases que de pièces, en rangées ; on garde le rangement où la plus à l'étroit est la plus grande, et à égalité les cases les plus larges. */
    private fun cells(): List<Rect> {
        val count = ex.pieces.size
        fun grid(columns: Int): List<Rect> {
            val rows = ceil(count / columns.toFloat()).toInt()
            val cell = Size(tray.width / columns, tray.height / rows)
            return List(count) { index ->
                val row = index / columns
                val inRow = minOf(columns, count - row * columns)
                val start = tray.left + (tray.width - inRow * cell.width) / 2f
                Rect(Offset(start + index % columns * cell.width, tray.top + row * cell.height), cell)
            }
        }
        fun room(cells: List<Rect>) = cells.withIndex().minOf { (piece, cell) -> landingOf(piece).let { minOf(cell.width / it.width, cell.height / it.height) } }
        // Un arrondi ne départage pas deux rangements : la table d'un gaucher serait rangée autrement que celle d'un droitier.
        return (1..count).map(::grid).reduce { best, cells -> if (room(cells) > room(best) * 1.001f) cells else best }
    }

    private companion object {
        const val FILLED = 0.84f

        /** Un petit doigt lâche souvent un peu à côté : de combien une place s'étend, en part du plateau. */
        const val NEAR = 0.07f
    }
}
