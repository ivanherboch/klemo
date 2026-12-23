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
    val orderInStep: Int,
    val ipa: String,
    val isDigraph: Boolean,
    val exampleWordId: String,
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

/** Symboles phonétiques des voyelles, nasales comprises : le tilde est un signe à part. */
private const val VOWEL_IPA = "aɑeəɛiouyøœɔ"

/** Définition d'une des 6 étapes de la progression (alignée sur le guide Éduscol CP). */
data class StepDef(
    val number: Int,
    val title: String,
    val summary: String,
    val graphemeIds: List<String>,
    val toolWords: List<String>,
)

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
        StepDef(
            number = 1,
            title = "Premières clés",
            summary = "a, l, i, m, o, r, u, é, s (et e muet final)",
            graphemeIds = listOf("a", "l", "i", "m", "o", "r", "u", "é", "s"),
            toolWords = listOf("un", "une", "le", "la", "l'", "du", "de la", "de l'"),
        ),
        StepDef(
            number = 2,
            title = "Sons longs et ou",
            summary = "e, f, ou, n, ch, v, j, z",
            graphemeIds = listOf("e", "f", "ou", "n", "ch", "v", "j", "z"),
            toolWords = listOf("les", "des", "et", "est"),
        ),
        StepDef(
            number = 3,
            title = "La porte de Klémo",
            summary = "p, t, c dur, è/ê, d, k, b, g dur, doubles simples",
            graphemeIds = listOf("p", "t", "c", "è", "ê", "d", "k", "b", "g", "ll", "mm", "nn", "pp", "rr", "tt"),
            toolWords = listOf("dans", "sur", "avec", "il", "elle", "c'est"),
        ),
        StepDef(
            number = 4,
            title = "Sons du nez et oi",
            summary = "on/om, oi, an/am, au, in/im, en/em, eau, un",
            graphemeIds = listOf("on", "om", "oi", "an", "am", "au", "in", "im", "en", "em", "eau", "un"),
            toolWords = emptyList(),
        ),
        StepDef(
            number = 5,
            title = "Sons malins",
            summary = "ss, qu, s=[z], ai/ei, eu/œu, c/ç doux, er/ez/et, gu, g/ge doux, e=[ɛ]",
            graphemeIds = listOf("ss", "qu", "s:z", "ai", "ei", "eu", "œu", "c:s", "ç", "er:e", "ez:e", "et:è", "gu", "g:j", "ge", "e:è"),
            toolWords = emptyList(),
        ),
        StepDef(
            number = 6,
            title = "Grandes clés",
            summary = "h, gn, y, ph, ain/ein, ill/ail/eil/eill/euill, oin, ien, x, w",
            graphemeIds = listOf("h", "gn", "y", "y:j", "ph", "ain", "ein", "ill", "ail", "eil", "eill", "euill", "oin", "ien", "x", "w", "w:v"),
            toolWords = emptyList(),
        ),
    )

    val graphemes: List<GraphemeDef> = listOf(
        // Étape 1 (a, l, i, m, o, r, u, é, s — permet LA, LI, IL, AL, AMI et LAMA dès les 4 premiers sons)
        GraphemeDef("a", "a", "son_a", 1, 1, "a", false, "ami", "a"),
        GraphemeDef("l", "l", "son_l", 1, 2, "l", false, "lama", "aile"),
        GraphemeDef("i", "i", "son_i", 1, 3, "i", false, "iris", "i"),
        GraphemeDef("m", "m", "son_m", 1, 4, "m", false, "mare", "aime"),
        GraphemeDef("o", "o", "son_o", 1, 5, "o", false, "or", "eau"),
        GraphemeDef("r", "r", "son_r", 1, 6, "ʁ", false, "rue", "r"),
        GraphemeDef("u", "u", "son_u", 1, 7, "y", false, "mur", "u"),
        GraphemeDef("é", "é", "son_e_aigu", 1, 8, "e", false, "vélo", "hé"),
        GraphemeDef("s", "s", "son_s", 1, 9, "s", false, "sol", "s"),

        // Étape 2 (f loin de v ; ch loin de j ; n loin de m)
        GraphemeDef("e", "e", "son_e", 2, 1, "ə", false, "cheval", "euh"),
        GraphemeDef("f", "f", "son_f", 2, 2, "f", false, "four", "effe"),
        GraphemeDef("ou", "ou", "son_ou", 2, 3, "u", true, "ours", "où"),
        GraphemeDef("n", "n", "son_n", 2, 4, "n", false, "lune", "ène"),
        GraphemeDef("ch", "ch", "son_ch", 2, 5, "ʃ", true, "chou", "cheu"),
        GraphemeDef("v", "v", "son_v", 2, 6, "v", false, "vache", "vé"),
        GraphemeDef("j", "j", "son_j", 2, 7, "ʒ", false, "joue", "j'y"),
        GraphemeDef("z", "z", "son_z", 2, 8, "z", false, "zéro", "zède"),

        // Étape 3 (t loin de d ; d loin de b ; c dur loin de g dur ; Klémo à k)
        GraphemeDef("p", "p", "son_p", 3, 1, "p", false, "papa", "pé"),
        GraphemeDef("t", "t", "son_t", 3, 2, "t", false, "table", "thé"),
        GraphemeDef("c", "c", "son_k", 3, 3, "k", false, "canapé", "cé"),
        GraphemeDef("è", "è", "son_e_grave", 3, 4, "ɛ", false, "zèbre", "haie"),
        GraphemeDef("ê", "ê", "son_e_grave", 3, 5, "ɛ", false, "tête", "haie"),
        GraphemeDef("d", "d", "son_d", 3, 6, "d", false, "dos", "dé"),
        GraphemeDef("k", "k", "son_k", 3, 7, "k", false, "klémo", "cas"),
        GraphemeDef("b", "b", "son_b", 3, 8, "b", false, "bol", "bé"),
        GraphemeDef("g", "g", "son_g", 3, 9, "ɡ", false, "gomme", "gé"),
        GraphemeDef("ll", "ll", "son_l", 3, 10, "l", true, "colle", "aile"),
        GraphemeDef("mm", "mm", "son_m", 3, 11, "m", true, "pomme", "aime"),
        GraphemeDef("nn", "nn", "son_n", 3, 12, "n", true, "bonnet", "ène"),
        GraphemeDef("pp", "pp", "son_p", 3, 13, "p", true, "nappe", "pé"),
        GraphemeDef("rr", "rr", "son_r", 3, 14, "ʁ", true, "équerre", "r"),
        GraphemeDef("tt", "tt", "son_t", 3, 15, "t", true, "botte", "thé"),

        // Étape 4 (on séparé de an par oi ; in séparé de en)
        GraphemeDef("on", "on", "son_on", 4, 1, "ɔ̃", true, "mouton", "on"),
        GraphemeDef("om", "om", "son_on", 4, 2, "ɔ̃", true, "compote", "on"),
        GraphemeDef("oi", "oi", "son_oi", 4, 3, "wa", true, "poire", "oie"),
        GraphemeDef("an", "an", "son_an", 4, 4, "ɑ̃", true, "maman", "an"),
        GraphemeDef("am", "am", "son_an", 4, 5, "ɑ̃", true, "lampe", "an"),
        GraphemeDef("au", "au", "son_o", 4, 6, "o", true, "jaune", "eau"),
        GraphemeDef("in", "in", "son_in", 4, 7, "ɛ̃", true, "lapin", "hein"),
        GraphemeDef("im", "im", "son_in", 4, 8, "ɛ̃", true, "timbre", "hein"),
        GraphemeDef("en", "en", "son_an", 4, 9, "ɑ̃", true, "dent", "an"),
        GraphemeDef("em", "em", "son_an", 4, 10, "ɑ̃", true, "tempête", "an"),
        GraphemeDef("eau", "eau", "son_o", 4, 11, "o", true, "bateau", "eau"),
        GraphemeDef("un", "un", "son_un", 4, 12, "œ̃", true, "brun", "un"),

        // Étape 5
        GraphemeDef("ss", "ss", "son_s", 5, 1, "s", true, "poisson", "s"),
        GraphemeDef("qu", "qu", "son_k", 5, 2, "k", true, "casque", "keu"),
        GraphemeDef("s:z", "s", "son_z", 5, 3, "z", false, "maison", "zeu"),
        GraphemeDef("ai", "ai", "son_e_grave", 5, 4, "ɛ", true, "chaise", "haie"),
        GraphemeDef("ei", "ei", "son_e_grave", 5, 5, "ɛ", true, "neige", "haie"),
        GraphemeDef("eu", "eu", "son_eu", 5, 6, "ø", true, "bleu", "eux"),
        GraphemeDef("œu", "œu", "son_eu", 5, 7, "œ", true, "cœur", "eux"),
        GraphemeDef("c:s", "c", "son_s", 5, 8, "s", false, "citron", "s"),
        GraphemeDef("ç", "ç", "son_s", 5, 9, "s", false, "garçon", "s"),
        GraphemeDef("er:e", "er", "son_e_aigu", 5, 10, "e", true, "rocher", "hé"),
        GraphemeDef("ez:e", "ez", "son_e_aigu", 5, 11, "e", true, "nez", "hé"),
        GraphemeDef("et:è", "et", "son_e_grave", 5, 12, "ɛ", true, "bonnet", "haie"),
        GraphemeDef("gu", "gu", "son_g", 5, 13, "ɡ", true, "vague", "gueu"),
        GraphemeDef("g:j", "g", "son_j", 5, 14, "ʒ", false, "girafe", "jeu"),
        GraphemeDef("ge", "ge", "son_j", 5, 15, "ʒ", true, "pigeon", "jeu"),
        GraphemeDef("e:è", "e", "son_e_grave", 5, 16, "ɛ", false, "vert", "haie"),

        // Étape 6
        GraphemeDef("h", "h", "son_e", 6, 1, "", false, "herbe", "hache"),
        GraphemeDef("gn", "gn", "son_gn", 6, 2, "ɲ", true, "montagne", "gneux"),
        GraphemeDef("y", "y", "son_i", 6, 3, "i", false, "stylo", "i"),
        GraphemeDef("y:j", "y", "son_ill", 6, 4, "j", false, "kayak", "yeux"),
        GraphemeDef("ph", "ph", "son_f", 6, 5, "f", true, "téléphone", "effe"),
        GraphemeDef("ain", "ain", "son_in", 6, 6, "ɛ̃", true, "pain", "hein"),
        GraphemeDef("ein", "ein", "son_in", 6, 7, "ɛ̃", true, "peinture", "hein"),
        GraphemeDef("ill", "ill", "son_ill", 6, 8, "j", true, "papillon", "yeux"),
        GraphemeDef("ail", "ail", "son_ill", 6, 9, "aj", true, "portail", "aille"),
        GraphemeDef("eil", "eil", "son_ill", 6, 10, "ɛj", true, "soleil", "eille"),
        GraphemeDef("eill", "eill", "son_ill", 6, 11, "ɛj", true, "oreille", "eille"),
        GraphemeDef("euill", "euill", "son_ill", 6, 12, "œj", true, "feuille", "euille"),
        GraphemeDef("oin", "oin", "son_oin", 6, 13, "wɛ̃", true, "foin", "ouin"),
        GraphemeDef("ien", "ien", "son_in", 6, 14, "jɛ̃", true, "chien", "hien"),
        GraphemeDef("x", "x", "son_x", 6, 15, "ks", false, "taxi", "ixe"),
        GraphemeDef("w", "w", "son_w", 6, 16, "w", false, "kiwi", "double vé"),
        GraphemeDef("w:v", "w", "son_v", 6, 17, "v", false, "wagon", "vé"),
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

    val soundIds: List<String> = graphemes.map { it.soundId }.distinct()

    val toolWords: Set<String> = steps.flatMap { it.toolWords }.toSet()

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
