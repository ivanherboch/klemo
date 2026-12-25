package com.ivanherboch.klemo.voice

import java.io.ByteArrayOutputStream

/**
 * Range des paquets Opus de [PACKET_MS] ms dans un fichier Ogg, le seul emballage qu'Android sait lire.
 * Les enregistrements de Léo sont gardés sans emballage : mis bout à bout ici, plusieurs morceaux font un seul son, sans trou entre eux.
 */
internal object OggOpus {
    const val PACKET_MS = 20

    /** Un paquet de silence, en mono. */
    val SILENCE = byteArrayOf(0xF8.toByte(), 0xFF.toByte(), 0xFE.toByte())

    private const val SAMPLES_PER_PACKET = 48 * PACKET_MS

    /** Échantillons que le décodeur produit avant le premier son, et qu'il faut jeter. */
    private const val PRE_SKIP = 312
    private const val STREAM_ID = 1
    private const val FIRST_PAGE = 2
    private const val LAST_PAGE = 4

    /** Une page contient au plus 255 longueurs ; une seconde par page suffit, et le lecteur commence aussitôt. */
    private const val PACKETS_PER_PAGE = 50

    fun file(packets: List<ByteArray>): ByteArray {
        val out = ByteArrayOutputStream(packets.sumOf { it.size + 2 } + 200)
        var number = 0
        out.write(page(listOf(HEAD), samples = 0, flags = FIRST_PAGE, number = number++))
        out.write(page(listOf(TAGS), samples = 0, flags = 0, number = number++))
        val pages = packets.chunked(PACKETS_PER_PAGE)
        var samples = 0L
        pages.forEachIndexed { index, content ->
            samples += content.size * SAMPLES_PER_PACKET
            out.write(page(content, samples, flags = if (index == pages.lastIndex) LAST_PAGE else 0, number = number++))
        }
        return out.toByteArray()
    }

    private val HEAD = "OpusHead".toByteArray() + byteArrayOf(1, 1) + little(PRE_SKIP.toLong(), 2) + little(48_000, 4) + little(0, 2) + byteArrayOf(0)

    private val TAGS = "Klémo".toByteArray().let { "OpusTags".toByteArray() + little(it.size.toLong(), 4) + it + little(0, 4) }

    private fun little(value: Long, bytes: Int) = ByteArray(bytes) { (value shr (8 * it)).toByte() }

    private fun page(packets: List<ByteArray>, samples: Long, flags: Int, number: Int): ByteArray {
        // La longueur de chaque paquet, par tranches de 255 ; une tranche plus courte le termine.
        val lengths = packets.flatMap { packet -> List(packet.size / 255) { 255.toByte() } + (packet.size % 255).toByte() }
        val header = "OggS".toByteArray() + byteArrayOf(0, flags.toByte()) + little(samples, 8) + little(STREAM_ID.toLong(), 4) + little(number.toLong(), 4) +
            little(0, 4) + byteArrayOf(lengths.size.toByte()) + lengths.toByteArray()
        val page = ByteArrayOutputStream(header.size + packets.sumOf { it.size }).apply {
            write(header)
            packets.forEach { write(it) }
        }.toByteArray()
        little(checksum(page), 4).copyInto(page, CHECKSUM_AT)
        return page
    }

    private const val CHECKSUM_AT = 22

    /** La somme de contrôle d'Ogg : un CRC 32 lu du bit de poids fort au bit de poids faible. */
    private fun checksum(page: ByteArray): Long = page.fold(0) { crc, byte -> (crc shl 8) xor CRC[(crc ushr 24) xor (byte.toInt() and 0xFF)] }.toLong() and 0xFFFFFFFFL

    private val CRC = IntArray(256) { start ->
        (0 until 8).fold(start shl 24) { value, _ -> if (value < 0) (value shl 1) xor 0x04C11DB7 else value shl 1 }
    }
}
