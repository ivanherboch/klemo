package com.ivanherboch.klemo.voice

/** Les formes que prennent les lèvres quand on parle, dans l'ordre de `scripts/voix/levres.py`. À côté, ce qu'on prononce avec. */
enum class LipShape {
    REST,

    /** p, b, m */
    CLOSED,

    /** f, v */
    BITTEN,

    /** a, an */
    AH,

    /** è, in */
    EH,

    /** é, i */
    EE,

    /** o de « pomme », eu de « fleur » */
    AW,

    /** o de « moto », on */
    OH,

    /** ou, u */
    OO,

    /** e, eu de « feu » */
    UH,

    /** ch, j */
    SH,

    /** s, z */
    SS,

    /** t, d, n, l */
    TONGUE,

    /** k, g, r */
    THROAT,
}

/** La forme des lèvres tout au long d'un son, de [STEP_MS] en [STEP_MS]. */
class Lips internal constructor(private val steps: ByteArray) {
    val size: Int get() = steps.size

    /** Avant le premier son et après le dernier, la bouche est au repos. */
    operator fun get(step: Int): LipShape = if (step in steps.indices) SHAPES[steps[step].toInt()] else LipShape.REST

    companion object {
        const val STEP_MS = OggOpus.PACKET_MS
        private val SHAPES = LipShape.entries

        /** Pour un prénom rare, dit par la voix de l'appareil : les lèvres suivent les lettres, faute d'avoir écouté le son. */
        fun spelling(text: String): Lips {
            val steps = mutableListOf<Byte>()
            var rest = text.lowercase()
            while (rest.isNotEmpty()) {
                val (letters, shape) = SPELLED.firstNotNullOfOrNull { (pattern, shape) -> pattern.matchAt(rest, 0)?.let { it.value to shape } } ?: (rest.take(1) to LipShape.REST)
                repeat(if (shape in VOWELS) VOWEL_STEPS else CONSONANT_STEPS) { steps += shape.ordinal.toByte() }
                rest = rest.drop(letters.length)
            }
            return Lips(steps.toByteArray())
        }

        private val VOWELS = setOf(LipShape.AH, LipShape.EH, LipShape.EE, LipShape.AW, LipShape.OH, LipShape.OO, LipShape.UH)
        private const val VOWEL_STEPS = 7
        private const val CONSONANT_STEPS = 4

        /** Les groupes de lettres d'abord, puis les lettres seules. */
        private val SPELLED = listOf(
            "ou|oo|u|û|ü" to LipShape.OO, "eau|au|on|om|ô" to LipShape.OH, "ph|f|v|w" to LipShape.BITTEN, "ch|sh|j|g(?=[eéiy])" to LipShape.SH,
            "ai|ei|in|è|ê|ë" to LipShape.EH, "eu|œu|e" to LipShape.UH, "a|à|â" to LipShape.AH, "é|i|î|ï|y" to LipShape.EE, "o|ö" to LipShape.AW,
            "b+|m+|p+" to LipShape.CLOSED, "s+|z+|ç|x|c(?=[eéiy])" to LipShape.SS, "t+|d+|n+|l+" to LipShape.TONGUE, "[ckqgrh]+" to LipShape.THROAT,
        ).map { (pattern, shape) -> Regex(pattern) to shape }
    }
}

/**
 * Les lèvres de tous les enregistrements, lues dans [FILE] : pour chacun, dans l'ordre de la liste des textes, une suite d'octets fermée par [END].
 * Un octet dit une forme (quatre bits), puis combien de pas elle dure, moins un.
 */
internal class LipTracks(private val bytes: ByteArray) {
    private val starts = buildList {
        add(0)
        bytes.forEachIndexed { index, byte -> if (byte == END) add(index + 1) }
    }.toIntArray()

    val count: Int get() = starts.size - 1

    /** Les lèvres du son numéro [rank], sur exactement [steps] pas ; au repos s'il manque quelque chose. */
    fun read(rank: Int, steps: Int): ByteArray {
        val out = ByteArray(steps)
        var at = starts.getOrNull(rank) ?: return out
        var step = 0
        while (at < bytes.size && bytes[at] != END) {
            val run = bytes[at++].toInt() and 0xFF
            repeat((run and 0xF) + 1) { if (step < steps) out[step++] = (run shr 4).toByte() }
        }
        return out
    }

    companion object {
        const val FILE = "voix/levres.bin"
        private const val END = 0xFF.toByte()
    }
}
