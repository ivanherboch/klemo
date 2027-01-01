package com.ivanherboch.klemo.data.sync

import com.ivanherboch.klemo.content.SpacedReview
import com.ivanherboch.klemo.data.BackupFormatException
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.GameHistory
import com.ivanherboch.klemo.data.readUpTo
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipException
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Les images des derniers jeux, d'un appareil à l'autre, si les parents gardent l'historique. Elles pèsent bien plus que le reste : elles n'entrent pas dans le fichier que l'on renvoie à
 * chaque échange. Chaque appareil met celles qu'il vient de prendre dans un petit paquet à part, envoyé une seule fois, et que lui seul écrit : `images-klemo-….1700.1800`, où
 * se lisent l'enfant et le moment du dernier jeu. Une version d'avant la 0.73 ne les regarde pas.
 */
class PicturePacks(private val children: suspend () -> List<ChildProfile>, private val history: GameHistory) {
    private class Pack(val file: CommonFile, val device: String, val child: Long, val last: Long)

    /** Un paquet à envoyer : les images de quelques jeux de [child]. */
    private class NewPack(val child: Long, val last: Long, val pictures: List<File>)

    /**
     * Range les paquets de [files] : ceux qui ne servent plus s'effacent, les images prises sur cet appareil ([device]) partent, celles des autres arrivent. [seen] : les paquets déjà lus.
     * [onRead] : un de plus, à ne plus relire.
     */
    suspend fun swap(folder: CommonFolder, files: List<CommonFile>, device: String, total: Shared, seen: Map<String, String>, nowMs: Long, onRead: suspend (CommonFile) -> Unit) {
        val since = maxOf(total.historyClearedAt, nowMs - GameHistory.KEPT_DAYS * SpacedReview.DAY_MS)
        // Trop vieux, d'un enfant effacé, ou d'avant que les parents n'effacent l'historique : n'importe quel appareil fait le ménage.
        val (useful, useless) = files.mapNotNull(::packOf).partition { it.last > since && total.homeOf(it.child) != null }
        for (pack in useless) folder.delete(pack.file.id)
        if (!history.isOn()) return

        val here = children()
        val mine = useful.filter { it.device == device }.sortedBy { it.last }
        val after = maxOf(since, mine.lastOrNull()?.last ?: 0L)
        val new = here.flatMap { child ->
            history.picturesSince(child, after).chunked(GAMES).map { games -> NewPack(child.createdAt, games.last().first, games.flatMap { it.second }) }
        }.sortedBy { it.last }.takeLast(MOST)
        for (pack in new) folder.write("$PREFIX$device.${pack.child}.${pack.last}", old = null, zipped(pack.pictures))
        for (pack in mine.dropLast((MOST - new.size).coerceAtLeast(0))) folder.delete(pack.file.id)

        for (pack in useful) {
            if (pack.device == device || seen[pack.file.id] == pack.file.print) continue
            val child = here.firstOrNull { it.createdAt == total.homeOf(pack.child) } ?: continue
            for ((name, jpeg) in unzipped(folder.read(pack.file))) history.receives(child, name, jpeg)
            onRead(pack.file)
        }
    }

    private fun packOf(file: CommonFile): Pack? {
        val (device, child, last) = file.name.takeIf { it.startsWith(PREFIX) }?.removePrefix(PREFIX)?.split(".")?.takeIf { it.size == 3 } ?: return null
        return Pack(file, device, child.toLongOrNull() ?: return null, last.toLongOrNull() ?: return null)
    }

    private fun zipped(pictures: List<File>): ByteArray {
        val bytes = ByteArrayOutputStream()
        ZipOutputStream(bytes).use { zip ->
            for (picture in pictures) {
                zip.putNextEntry(ZipEntry(picture.name))
                zip.write(picture.readBytes())
            }
        }
        return bytes.toByteArray()
    }

    /** Un paquet abîmé ne donne que ce qu'on a pu en lire. */
    private fun unzipped(bytes: ByteArray): List<Pair<String, ByteArray>> = buildList {
        try {
            ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
                for (entry in generateSequence { zip.nextEntry }) add(entry.name to zip.readUpTo(MOST_BYTES))
            }
        } catch (_: ZipException) {
        } catch (_: BackupFormatException) {
        }
    }

    companion object {
        const val PREFIX = "images-"

        /** Combien de paquets garde chaque appareil : à peu près les 120 jeux que l'on revoit. Les versions d'avant la 0.73 ne voient que les cent premiers fichiers du dossier. */
        const val MOST = 14

        /** Combien de jeux tiennent dans un paquet : trois mégaoctets au plus. */
        private const val GAMES = 30
        private const val MOST_BYTES = 2 * 1024 * 1024
    }
}
