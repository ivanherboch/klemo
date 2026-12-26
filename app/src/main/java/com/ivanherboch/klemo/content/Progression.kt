package com.ivanherboch.klemo.content

/**
 * Les 10 thèmes (champs lexicaux) de Klémo, associés chacun à une pièce de la maison.
 * Aucune dépendance Android.
 */
enum class ThemeId(
    val id: String,
    val label: String,
    val spokenRoom: String,
) {
    ANIMAUX("animaux", "Animaux", "Le jardin des animaux"),
    MAISON("maison", "Maison", "Le salon"),
    NOURRITURE("nourriture", "Nourriture", "La cuisine"),
    CORPS("corps", "Corps", "La salle de bain"),
    VETEMENTS("vetements", "Vêtements", "La chambre"),
    ECOLE("ecole", "École", "Le bureau"),
    TRANSPORTS("transports", "Transports", "Le garage"),
    NATURE("nature", "Nature", "Le parc"),
    FAMILLE("famille", "Famille", "Le séjour"),
    COULEURS("couleurs", "Couleurs", "L'atelier des couleurs"),
}

/** Définition d'un graphème (une lettre ou un groupe de lettres insécable). */
data class GraphemeDef(
    val id: String,
    val display: String,
    val soundId: String,
    val step: Int,
    val ipa: String,
    val isDigraph: Boolean,
    val spoken: String,
) {
    /** Vrai pour une lettre simple non contextuelle (permet des consignes naturelles « la lettre r »). */
    val isSingleLetter: Boolean get() = !isDigraph && ':' !in id && id != "ç"

    /**
     * Une consonne ne se prononce pas seule : Léo la nomme (« la lettre m »), ou dit une syllabe ou un mot où on l'entend.
     * Une voyelle, elle, porte son propre son.
     */
    val isConsonant: Boolean get() = ipa.none { it in VOWEL_IPA }
}

/**
 * Ce qu'on entend du graphème [id] tout seul : une voyelle, son son. Une consonne n'en a pas qu'on puisse dire seule :
 * entendre « aime, a » avant « ma » ferait croire à l'enfant que M et A se lisent « aima ».
 */
fun soundAlone(id: String): String? = Progression.graphemeById[id]?.takeUnless { it.isConsonant }?.spoken

/** Symboles phonétiques des voyelles, nasales comprises : le tilde est un signe à part. */
private const val VOWEL_IPA = "aɑeəɛiouyøœɔ"

/** Définition d'une des 6 étapes de la progression (alignée sur le guide Éduscol CP). */
data class StepDef(val number: Int, val graphemeIds: List<String>)

/** Paires de lettres/sons proches à garder séparées dans l'ordre d'apprentissage. */
val CONFUSABLE_PAIRS: List<Pair<String, String>> = listOf(
    "b" to "d",
    "p" to "q",
    "m" to "n",
    "f" to "v",
    "ch" to "j",
    "on" to "an",
    "t" to "d",
    "c" to "g",
    "s" to "z",
)

/**
 * Progression syllabique complète en 6 étapes, vérifiée d'après le guide Éduscol CP :
 * - Étape 1 : voyelles simples entrelacées avec consonnes longues + `e` muet final (13 mots).
 * - Étape 2 : autres consonnes longues, `e = [ə]`, `ou` avancé tôt, `ch`, lettres muettes `e/s/z`.
 * - Étape 3 : occlusives, `è/ê`, `c/k/g` durs, consonnes doubles simples, groupes `CCV`, **Klémo !**
 * - Étape 4 : voyelles nasales (`on/an/in/en/un`), `oi`, `au/eau`, règle `m` devant `m, b, p`.
 * - Étape 5 : `ss`, `qu`, `s=[z]`, `ai/ei`, `eu/œu`, `c/g` doux, `ç`, `er/ez/et`, `e=[ɛ]` fermé.
 * - Étape 6 : `h` muet, `gn`, `y`, `ph`, `ain/ein`, `ill/ail/eil/eill/euill`, `oin`, `ien`, `x`, `w`.
 */
object Progression {
    /** Seule lettre sans son : Léo la nomme, mais ne la fait jamais deviner à l'oreille. */
    const val SILENT_H = "h"

    const val LAST_STEP = 6

    val steps: List<StepDef> = listOf(
        StepDef(1, listOf("a", "l", "i", "m", "o", "r", "u", "é", "s")),
        StepDef(2, listOf("e", "f", "ou", "n", "ch", "v", "j", "z")),
        StepDef(3, listOf("p", "t", "c", "è", "ê", "d", "k", "b", "g", "ll", "mm", "nn", "pp", "rr", "tt")),
        StepDef(4, listOf("on", "om", "oi", "an", "am", "au", "in", "im", "en", "em", "eau", "un")),
        StepDef(5, listOf("ss", "qu", "s:z", "ai", "ei", "eu", "œu", "c:s", "ç", "er:e", "ez:e", "et:è", "gu", "g:j", "ge", "e:è")),
        StepDef(6, listOf("h", "gn", "y", "y:j", "ph", "ain", "ein", "ill", "ail", "eil", "eill", "euill", "oin", "ien", "x", "w", "w:v")),
    )

    val graphemes: List<GraphemeDef> = listOf(
        // Étape 1 (a, l, i, m, o, r, u, é, s — permet LA, LI, IL, AL, AMI et LAMA dès les 4 premiers sons)
        GraphemeDef("a", "a", "son_a", 1, "a", false, "a"),
        GraphemeDef("l", "l", "son_l", 1, "l", false, "aile"),
        GraphemeDef("i", "i", "son_i", 1, "i", false, "i"),
        GraphemeDef("m", "m", "son_m", 1, "m", false, "aime"),
        GraphemeDef("o", "o", "son_o", 1, "o", false, "eau"),
        GraphemeDef("r", "r", "son_r", 1, "ʁ", false, "r"),
        GraphemeDef("u", "u", "son_u", 1, "y", false, "u"),
        GraphemeDef("é", "é", "son_e_aigu", 1, "e", false, "hé"),
        GraphemeDef("s", "s", "son_s", 1, "s", false, "s"),

        // Étape 2 (f loin de v ; ch loin de j ; n loin de m)
        GraphemeDef("e", "e", "son_e", 2, "ə", false, "euh"),
        GraphemeDef("f", "f", "son_f", 2, "f", false, "effe"),
        GraphemeDef("ou", "ou", "son_ou", 2, "u", true, "où"),
        GraphemeDef("n", "n", "son_n", 2, "n", false, "ène"),
        GraphemeDef("ch", "ch", "son_ch", 2, "ʃ", true, "cheu"),
        GraphemeDef("v", "v", "son_v", 2, "v", false, "vé"),
        GraphemeDef("j", "j", "son_j", 2, "ʒ", false, "j'y"),
        GraphemeDef("z", "z", "son_z", 2, "z", false, "zède"),

        // Étape 3 (t loin de d ; d loin de b ; c dur loin de g dur ; Klémo à k)
        GraphemeDef("p", "p", "son_p", 3, "p", false, "pé"),
        GraphemeDef("t", "t", "son_t", 3, "t", false, "thé"),
        GraphemeDef("c", "c", "son_k", 3, "k", false, "cé"),
        GraphemeDef("è", "è", "son_e_grave", 3, "ɛ", false, "haie"),
        GraphemeDef("ê", "ê", "son_e_grave", 3, "ɛ", false, "haie"),
        GraphemeDef("d", "d", "son_d", 3, "d", false, "dé"),
        GraphemeDef("k", "k", "son_k", 3, "k", false, "cas"),
        GraphemeDef("b", "b", "son_b", 3, "b", false, "bé"),
        GraphemeDef("g", "g", "son_g", 3, "ɡ", false, "gé"),
        GraphemeDef("ll", "ll", "son_l", 3, "l", true, "aile"),
        GraphemeDef("mm", "mm", "son_m", 3, "m", true, "aime"),
        GraphemeDef("nn", "nn", "son_n", 3, "n", true, "ène"),
        GraphemeDef("pp", "pp", "son_p", 3, "p", true, "pé"),
        GraphemeDef("rr", "rr", "son_r", 3, "ʁ", true, "r"),
        GraphemeDef("tt", "tt", "son_t", 3, "t", true, "thé"),

        // Étape 4 (on séparé de an par oi ; in séparé de en)
        GraphemeDef("on", "on", "son_on", 4, "ɔ̃", true, "on"),
        GraphemeDef("om", "om", "son_on", 4, "ɔ̃", true, "on"),
        GraphemeDef("oi", "oi", "son_oi", 4, "wa", true, "oie"),
        GraphemeDef("an", "an", "son_an", 4, "ɑ̃", true, "an"),
        GraphemeDef("am", "am", "son_an", 4, "ɑ̃", true, "an"),
        GraphemeDef("au", "au", "son_o", 4, "o", true, "eau"),
        GraphemeDef("in", "in", "son_in", 4, "ɛ̃", true, "hein"),
        GraphemeDef("im", "im", "son_in", 4, "ɛ̃", true, "hein"),
        GraphemeDef("en", "en", "son_an", 4, "ɑ̃", true, "an"),
        GraphemeDef("em", "em", "son_an", 4, "ɑ̃", true, "an"),
        GraphemeDef("eau", "eau", "son_o", 4, "o", true, "eau"),
        GraphemeDef("un", "un", "son_un", 4, "œ̃", true, "un"),

        // Étape 5
        GraphemeDef("ss", "ss", "son_s", 5, "s", true, "s"),
        GraphemeDef("qu", "qu", "son_k", 5, "k", true, "keu"),
        GraphemeDef("s:z", "s", "son_z", 5, "z", false, "zeu"),
        GraphemeDef("ai", "ai", "son_e_grave", 5, "ɛ", true, "haie"),
        GraphemeDef("ei", "ei", "son_e_grave", 5, "ɛ", true, "haie"),
        GraphemeDef("eu", "eu", "son_eu", 5, "ø", true, "eux"),
        GraphemeDef("œu", "œu", "son_eu", 5, "œ", true, "eux"),
        GraphemeDef("c:s", "c", "son_s", 5, "s", false, "s"),
        GraphemeDef("ç", "ç", "son_s", 5, "s", false, "s"),
        GraphemeDef("er:e", "er", "son_e_aigu", 5, "e", true, "hé"),
        GraphemeDef("ez:e", "ez", "son_e_aigu", 5, "e", true, "hé"),
        GraphemeDef("et:è", "et", "son_e_grave", 5, "ɛ", true, "haie"),
        GraphemeDef("gu", "gu", "son_g", 5, "ɡ", true, "gueu"),
        GraphemeDef("g:j", "g", "son_j", 5, "ʒ", false, "jeu"),
        GraphemeDef("ge", "ge", "son_j", 5, "ʒ", true, "jeu"),
        GraphemeDef("e:è", "e", "son_e_grave", 5, "ɛ", false, "haie"),

        // Étape 6
        GraphemeDef("h", "h", "son_e", 6, "", false, "hache"),
        GraphemeDef("gn", "gn", "son_gn", 6, "ɲ", true, "gneux"),
        GraphemeDef("y", "y", "son_i", 6, "i", false, "i"),
        GraphemeDef("y:j", "y", "son_ill", 6, "j", false, "yeux"),
        GraphemeDef("ph", "ph", "son_f", 6, "f", true, "effe"),
        GraphemeDef("ain", "ain", "son_in", 6, "ɛ̃", true, "hein"),
        GraphemeDef("ein", "ein", "son_in", 6, "ɛ̃", true, "hein"),
        GraphemeDef("ill", "ill", "son_ill", 6, "j", true, "yeux"),
        GraphemeDef("ail", "ail", "son_ill", 6, "aj", true, "aille"),
        GraphemeDef("eil", "eil", "son_ill", 6, "ɛj", true, "eille"),
        GraphemeDef("eill", "eill", "son_ill", 6, "ɛj", true, "eille"),
        GraphemeDef("euill", "euill", "son_ill", 6, "œj", true, "euille"),
        GraphemeDef("oin", "oin", "son_oin", 6, "wɛ̃", true, "ouin"),
        GraphemeDef("ien", "ien", "son_in", 6, "jɛ̃", true, "hien"),
        GraphemeDef("x", "x", "son_x", 6, "ks", false, "ixe"),
        GraphemeDef("w", "w", "son_w", 6, "w", false, "double vé"),
        GraphemeDef("w:v", "w", "son_v", 6, "v", false, "vé"),
    )

    val graphemeById: Map<String, GraphemeDef> = graphemes.associateBy { it.id }

    /** Accents secondaires rattachés au son de base et introduits avec le premier mot qui en a besoin. */
    val accentedVariantStep: Map<String, Int> = mapOf(
        "î" to 1,
        "û" to 2,
        "â" to 4,
        "ô" to 3,
        "à" to 3,
        "ï" to 4,
        "ù" to 5,
        "ë" to 6,
    )

    /** Voyelle de base dont chaque accent secondaire partage le son. */
    val accentedVowelBase: Map<String, String> = mapOf(
        "î" to "i",
        "ï" to "i",
        "û" to "u",
        "ù" to "u",
        "â" to "a",
        "à" to "a",
        "ô" to "o",
        "ë" to "e",
    )

    /** Étape à partir de laquelle chaque lettre muette grisée peut apparaître. */
    val silentLetterStep: Map<String, Int> = mapOf(
        "e" to 1,
        "s" to 2,
        "z" to 2,
        "t" to 3,
        "d" to 3,
        "p" to 3,
        "c" to 3,
        "g" to 3,
        "h" to 6,
        "x" to 6,
    )

    /** Ramène un numéro d'étape dans les étapes existantes. */
    fun safeStep(step: Int): Int = step.coerceIn(1, LAST_STEP)

    fun stepOf(number: Int): StepDef = steps.first { it.number == number }

    fun graphemeStep(token: String): Int? = when {
        token.startsWith("~") -> silentLetterStep[token.removePrefix("~")]
        token in accentedVariantStep -> accentedVariantStep[token]
        else -> graphemeById[token]?.step
    }

    fun displayToken(token: String): String = when {
        token.startsWith("~") -> token.removePrefix("~")
        else -> token.substringBefore(':')
    }
}
