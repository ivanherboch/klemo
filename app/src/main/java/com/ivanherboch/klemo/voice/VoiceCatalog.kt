package com.ivanherboch.klemo.voice

import com.ivanherboch.klemo.content.AlphabetContent
import com.ivanherboch.klemo.content.GraphemeDef
import com.ivanherboch.klemo.content.Noise
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.Sounding
import com.ivanherboch.klemo.content.StepContent
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.review.ItemReview
import com.ivanherboch.klemo.review.Judgeable

/** Les listes du banc d'écoute. */
enum class VoiceCategory(val label: String) {
    SOUND("Lettres et sons"),
    SYLLABLE("Syllabes"),
    WORD("Mots"),
    NOISE("Bruits"),
}

/**
 * Ce qu'on écoute et qu'on juge au banc d'écoute. [written] (ce qui est affiché) et [spoken] (ce que Léo dit) sont séparés : « lo » se dit « lot », « pull » se dit « pule ».
 * [id] range l'avis donné : il ne change jamais. [expected] : ce que Léo doit dire ; nul quand ce qui est écrit suffit. [noise] : un bruit à reconnaître, et non une parole.
 */
data class VoiceItem(
    val id: String,
    val category: VoiceCategory,
    val written: String,
    val spoken: String,
    val expected: Expected? = null,
    val noise: Noise? = null,
)

/**
 * Ce que Léo doit dire, écrit pour un adulte, et pourquoi : « deux l », épelé. « ll » pourrait aussi se lire « l » : sans cela, on ne sait pas ce qu'on juge.
 */
data class Expected(val said: String, val why: String = "") {
    /** Les guillemets ne se séparent pas de ce qu'ils entourent, même dans une case étroite. */
    val quoted: String get() = "«\u00A0$said\u00A0»"

    override fun toString(): String = if (why.isEmpty()) quoted else "$quoted, $why"
}

/**
 * Un enregistrement à juger, avec tout ce qu'il sert à dire : « so », « sau » et « seau » s'entendent pareil, un seul avis suffit.
 * [print] : son empreinte, qui change quand il est refait.
 */
data class BenchSound(val items: List<VoiceItem>, override val print: Int? = null) : Judgeable {
    override val id: String get() = items.first().id
    override val ids: List<String> get() = items.map { it.id }
    val spoken: String get() = items.first().spoken
    val noise: Noise? get() = items.first().noise

    /** Ce qu'il faut écrire dans la liste [category], puis les autres écritures du même son. */
    fun written(category: VoiceCategory? = null): List<String> = from(category).map { it.written }.distinctBy { it.lowercase() }

    /** Ce que Léo doit dire, pour la première de ces écritures. */
    fun expected(category: VoiceCategory? = null): Expected? = from(category).first().expected

    private fun from(category: VoiceCategory?) = items.sortedBy { if (it.category == category) 0 else 1 }

    operator fun contains(category: VoiceCategory): Boolean = items.any { it.category == category }

    /** Un avis d'avant les empreintes porte sur le son d'aujourd'hui. */
    override fun isNewerThan(review: ItemReview): Boolean = if (noise != null) review.print != print else review.print != null && print != null && review.print != print

    companion object {
        /** [items] rangés par enregistrement ; [print] donne l'empreinte de ce qui se dit. Celle d'un bruit est son [take]. */
        fun of(items: List<VoiceItem>, print: (String) -> Int?): List<BenchSound> =
            items.groupBy { if (it.noise != null) it.id else print(it.spoken) ?: it.spoken }.map { (key, same) -> BenchSound(same, same.first().noise?.take ?: key as? Int) }
    }
}

/** Ce qu'on peut juger au banc d'écoute : chaque lettre, son, syllabe et mot, exactement comme l'enfant l'entend. */
object VoiceCatalog {
    /** Les 26 lettres par leur nom, puis les groupes de lettres : un seul de ceux qui s'entendent pareil. */
    val sounds: List<VoiceItem> = (
        AlphabetContent.letters.map { VoiceItem("lettre_${it.letter}", VoiceCategory.SOUND, it.letter, it.spokenName, ExpectedSounds.name(it.letter)) } +
            Progression.graphemes.map { VoiceItem("son_${it.id}", VoiceCategory.SOUND, it.display, it.spokenName, ExpectedSounds.of(it)) }
        ).distinctBy { it.spoken }

    val syllables: List<VoiceItem> = StepContent.syllableByWritten.values.map {
        VoiceItem("syl_${it.written}", VoiceCategory.SYLLABLE, it.written, it.spoken, ExpectedSounds.syllables[it.written])
    }

    val words: List<VoiceItem> = WordCatalog.everyWord.map { word ->
        VoiceItem("mot_${word.id}", VoiceCategory.WORD, word.written, word.spoken)
    }

    /** Aucune machine ne remplace une oreille : les bruits se font écouter en premier. */
    val noises: List<VoiceItem> = Noise.entries.map { VoiceItem("bruit_${it.name.lowercase()}", VoiceCategory.NOISE, it.spoken, it.spoken, Expected(it.spoken, if (it == Noise.USUAL || it == Noise.DRUM_USUAL) "${it.playedOn}, ni fort ni doux" else it.playedOn), it) }

    /** « fort » s'entend sur deux instruments : dire lequel, sinon on ne sait pas ce qu'on juge. */
    private val Noise.playedOn: String
        get() = when (instrument.takeIf { this !in Noise.FAMILIAR }) {
            Sounding.WOOD_BLOCK -> "au bloc de bois"
            Sounding.FLUTE -> "à la flûte"
            Sounding.DRUM -> "au tambour"
            Sounding.TRUMPET -> "à la trompette"
            else -> "un bruit"
        }

    val all: List<VoiceItem> = sounds + syllables + words + noises
}

/** Une lettre se dit par son nom, deux consonnes s'épellent, et les autres groupes de lettres se disent par leur son ([spokenName]). */
private object ExpectedSounds {
    private val names: Map<String, String> = mapOf(
        "a" to "a", "b" to "bé", "c" to "cé", "d" to "dé", "e" to "euh", "f" to "effe", "g" to "gé", "h" to "hache", "i" to "i", "j" to "ji", "k" to "ka", "l" to "elle",
        "m" to "emme", "n" to "enne", "o" to "o", "p" to "pé", "q" to "ku", "r" to "erre", "s" to "esse", "t" to "té", "u" to "u", "v" to "vé", "w" to "double vé",
        "x" to "ixe", "y" to "i grec", "z" to "zède", "ç" to "c cédille",
    )

    /** Les sons qui ne s'entendent pas comme ils s'écrivent. Une consonne ne se dit pas seule : un « eu » la porte. */
    private val sounds: Map<String, String> = mapOf(
        "ch" to "cheu", "qu" to "keu", "s:z" to "zeu", "gu" to "gueu", "g:j" to "jeu", "ge" to "jeu", "gn" to "gneu", "y:j" to "yeu", "ill" to "yeu", "oi" to "oua",
        "ail" to "aille", "eil" to "eille", "eill" to "eille", "euill" to "euille",
    )

    /** Les syllabes qu'on peut lire de deux façons ; les autres se lisent comme elles s'écrivent. */
    val syllables: Map<String, Expected> = mapOf(
        "gu" to Expected("gu", "comme dans légume"),
        "gui" to Expected("gui", "comme dans guitare"),
        "gna" to Expected("gna", "comme dans baignade"),
        "gno" to Expected("gno", "comme dans agneau"),
        "gnon" to Expected("gnon", "comme dans mignon"),
        "wa" to Expected("oua", "comme dans watt"),
        "wi" to Expected("oui", "comme dans kiwi"),
        "xa" to Expected("ksa", "comme dans taxation"),
        "xi" to Expected("ksi", "comme dans taxi"),
        "os" to Expected("oss", "comme un os"),
        "mail" to Expected("maille", "comme dans émail"),
        "com" to Expected("con", "comme dans compote"),
        "bom" to Expected("bon", "comme dans bombe"),
        "tim" to Expected("tin", "comme dans timbre"),
        "sim" to Expected("sin", "comme dans simple"),
        "lam" to Expected("lan", "comme dans lampe"),
        "jam" to Expected("jan", "comme dans jambe"),
        "tem" to Expected("tan", "comme dans tempête"),
        "rem" to Expected("ran", "comme dans remplir"),
        "den" to Expected("dan", "comme dans dent"),
        "men" to Expected("man", "comme dans menton"),
        "ten" to Expected("tan", "comme dans tente"),
        "ven" to Expected("van", "comme dans vent"),
    )

    fun name(letter: String) = Expected(names.getValue(letter), "nom de la lettre")

    fun of(def: GraphemeDef): Expected = when {
        def.id in AlphabetContent.byLetter || (def.id in AlphabetContent.spelled && def.display in names) -> name(def.display)
        def.id in AlphabetContent.spelled -> Expected(if (def.display.toSet().size == 1) "deux ${def.display.first()}" else def.display.toList().joinToString(", "), "épelé")
        else -> {
            val example = WordCatalog.all.filter { def.id in it.graphemes }.minByOrNull { it.written.length }
            Expected(sounds[def.id] ?: def.display, if (example == null) "" else "comme dans ${example.written}")
        }
    }
}
