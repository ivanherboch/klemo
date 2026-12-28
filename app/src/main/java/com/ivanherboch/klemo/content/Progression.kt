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

/** Une étape de la progression. */
data class StepDef(val number: Int, val graphemeIds: List<String>) {
    /** Ceux qui s'acquièrent : le « h » ne s'entend pas, donc ne se vérifie jamais. */
    val audible: List<String> get() = graphemeIds - Progression.SILENT_H
}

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
    "p" to "b",
    "k" to "g",
    "t" to "k",
    "f" to "s",
)

/** Deux lettres dont les sons se ressemblent, ou que l'on prend l'une pour l'autre. */
internal fun areClose(a: String, b: String): Boolean = CONFUSABLE_PAIRS.any { (x, y) -> (x == a && y == b) || (x == b && y == a) }

/**
 * Progression syllabique, d'après le guide Éduscol pour le CP : douze étapes de quatre à neuf graphèmes, environ trois semaines d'école chacune. Deux lettres ou deux sons proches
 * ([CONFUSABLE_PAIRS]) ne s'apprennent pas l'un après l'autre.
 *
 * Jusqu'à la 0.56, il n'y en avait que six. Un appareil resté sur une version plus ancienne compte toujours ainsi : voir [ofSix] et [toSix].
 */
object Progression {
    /** Seule lettre sans son : Léo la nomme, mais ne la fait jamais deviner à l'oreille. */
    const val SILENT_H = "h"

    const val LAST_STEP = 12

    val graphemes: List<GraphemeDef> = listOf(
        // Étape 1 : a, l, i, m : dès les quatre premiers sons, on lit « la », « il », « ami » et « lama »
        GraphemeDef("a", "a", "son_a", 1, "a", false, "a"),
        GraphemeDef("l", "l", "son_l", 1, "l", false, "aile"),
        GraphemeDef("i", "i", "son_i", 1, "i", false, "i"),
        GraphemeDef("m", "m", "son_m", 1, "m", false, "aime"),
        GraphemeDef("o", "o", "son_o", 1, "o", false, "eau"),
        GraphemeDef("r", "r", "son_r", 1, "ʁ", false, "r"),
        GraphemeDef("u", "u", "son_u", 1, "y", false, "u"),
        GraphemeDef("é", "é", "son_e_aigu", 1, "e", false, "hé"),
        GraphemeDef("s", "s", "son_s", 1, "s", false, "s"),

        // Étape 2 : f loin de v, ch loin de j, n après m ; « ou » tôt
        GraphemeDef("e", "e", "son_e", 2, "ə", false, "euh"),
        GraphemeDef("f", "f", "son_f", 2, "f", false, "effe"),
        GraphemeDef("ou", "ou", "son_ou", 2, "u", true, "où"),
        GraphemeDef("n", "n", "son_n", 2, "n", false, "ène"),
        GraphemeDef("ch", "ch", "son_ch", 2, "ʃ", true, "cheu"),
        GraphemeDef("v", "v", "son_v", 2, "v", false, "vé"),
        GraphemeDef("j", "j", "son_j", 2, "ʒ", false, "j'y"),
        GraphemeDef("z", "z", "son_z", 2, "z", false, "zède"),

        // Étape 3 : occlusives sourdes : p, t, c et k ; Klémo se lit
        GraphemeDef("p", "p", "son_p", 3, "p", false, "pé"),
        GraphemeDef("t", "t", "son_t", 3, "t", false, "thé"),
        GraphemeDef("c", "c", "son_k", 3, "k", false, "cé"),
        GraphemeDef("k", "k", "son_k", 3, "k", false, "cas"),

        // Étape 4 : occlusives sonores : d, g et b, une étape après p, t et c ; d loin de b
        GraphemeDef("d", "d", "son_d", 4, "d", false, "dé"),
        GraphemeDef("è", "è", "son_e_grave", 4, "ɛ", false, "haie"),
        GraphemeDef("g", "g", "son_g", 4, "ɡ", false, "gé"),
        GraphemeDef("ê", "ê", "son_e_grave", 4, "ɛ", false, "haie"),
        GraphemeDef("b", "b", "son_b", 4, "b", false, "bé"),

        // Étape 5 : consonnes doubles, et deux consonnes de suite : bra, tri, clou
        GraphemeDef("ll", "ll", "son_l", 5, "l", true, "aile"),
        GraphemeDef("mm", "mm", "son_m", 5, "m", true, "aime"),
        GraphemeDef("nn", "nn", "son_n", 5, "n", true, "ène"),
        GraphemeDef("pp", "pp", "son_p", 5, "p", true, "pé"),
        GraphemeDef("rr", "rr", "son_r", 5, "ʁ", true, "r"),
        GraphemeDef("tt", "tt", "son_t", 5, "t", true, "thé"),

        // Étape 6 : on, om, oi, au, eau, in, im
        GraphemeDef("on", "on", "son_on", 6, "ɔ̃", true, "on"),
        GraphemeDef("oi", "oi", "son_oi", 6, "wa", true, "oie"),
        GraphemeDef("om", "om", "son_on", 6, "ɔ̃", true, "on"),
        GraphemeDef("au", "au", "son_o", 6, "o", true, "eau"),
        GraphemeDef("in", "in", "son_in", 6, "ɛ̃", true, "hein"),
        GraphemeDef("eau", "eau", "son_o", 6, "o", true, "eau"),
        GraphemeDef("im", "im", "son_in", 6, "ɛ̃", true, "hein"),

        // Étape 7 : an, am, en, em, un : une étape après on et in
        GraphemeDef("an", "an", "son_an", 7, "ɑ̃", true, "an"),
        GraphemeDef("en", "en", "son_an", 7, "ɑ̃", true, "an"),
        GraphemeDef("am", "am", "son_an", 7, "ɑ̃", true, "an"),
        GraphemeDef("em", "em", "son_an", 7, "ɑ̃", true, "an"),
        GraphemeDef("un", "un", "son_un", 7, "œ̃", true, "un"),

        // Étape 8 : ss et s = z, qu, gu, ai, ei, eu, œu
        GraphemeDef("ss", "ss", "son_s", 8, "s", true, "s"),
        GraphemeDef("qu", "qu", "son_k", 8, "k", true, "keu"),
        GraphemeDef("ai", "ai", "son_e_grave", 8, "ɛ", true, "haie"),
        GraphemeDef("ei", "ei", "son_e_grave", 8, "ɛ", true, "haie"),
        GraphemeDef("eu", "eu", "son_eu", 8, "ø", true, "eux"),
        GraphemeDef("œu", "œu", "son_eu", 8, "œ", true, "eux"),
        GraphemeDef("gu", "gu", "son_g", 8, "ɡ", true, "gueu"),
        GraphemeDef("s:z", "s", "son_z", 8, "z", false, "zeu"),

        // Étape 9 : c et g doux, ç, ge, er, ez, et, e = è
        GraphemeDef("c:s", "c", "son_s", 9, "s", false, "s"),
        GraphemeDef("ç", "ç", "son_s", 9, "s", false, "s"),
        GraphemeDef("g:j", "g", "son_j", 9, "ʒ", false, "jeu"),
        GraphemeDef("ge", "ge", "son_j", 9, "ʒ", true, "jeu"),
        GraphemeDef("er:e", "er", "son_e_aigu", 9, "e", true, "hé"),
        GraphemeDef("ez:e", "ez", "son_e_aigu", 9, "e", true, "hé"),
        GraphemeDef("et:è", "et", "son_e_grave", 9, "ɛ", true, "haie"),
        GraphemeDef("e:è", "e", "son_e_grave", 9, "ɛ", false, "haie"),

        // Étape 10 : gn, ph, ain, ein, oin, ien
        GraphemeDef("gn", "gn", "son_gn", 10, "ɲ", true, "gneux"),
        GraphemeDef("ph", "ph", "son_f", 10, "f", true, "effe"),
        GraphemeDef("ain", "ain", "son_in", 10, "ɛ̃", true, "hein"),
        GraphemeDef("ein", "ein", "son_in", 10, "ɛ̃", true, "hein"),
        GraphemeDef("oin", "oin", "son_oin", 10, "wɛ̃", true, "ouin"),
        GraphemeDef("ien", "ien", "son_in", 10, "jɛ̃", true, "hien"),

        // Étape 11 : ill, ail, eil, euill et y
        GraphemeDef("ill", "ill", "son_ill", 11, "j", true, "yeux"),
        GraphemeDef("ail", "ail", "son_ill", 11, "aj", true, "aille"),
        GraphemeDef("eil", "eil", "son_ill", 11, "ɛj", true, "eille"),
        GraphemeDef("eill", "eill", "son_ill", 11, "ɛj", true, "eille"),
        GraphemeDef("euill", "euill", "son_ill", 11, "œj", true, "euille"),
        GraphemeDef("y", "y", "son_i", 11, "i", false, "i"),
        GraphemeDef("y:j", "y", "son_ill", 11, "j", false, "yeux"),

        // Étape 12 : lettres rares : h, x et w
        GraphemeDef("h", "h", "son_e", 12, "", false, "hache"),
        GraphemeDef("x", "x", "son_x", 12, "ks", false, "ixe"),
        GraphemeDef("w", "w", "son_w", 12, "w", false, "double vé"),
        GraphemeDef("w:v", "w", "son_v", 12, "v", false, "vé"),
    )

    val steps: List<StepDef> = graphemes.groupBy { it.step }.map { (number, sounds) -> StepDef(number, sounds.map { it.id }) }

    val graphemeById: Map<String, GraphemeDef> = graphemes.associateBy { it.id }

    /** Voyelle accentuée → la voyelle dont elle partage le son. Elle se lit dès le premier mot qui en a besoin ([accentStep]). */
    val accentedVowelBase: Map<String, String> = mapOf("î" to "i", "à" to "a", "â" to "a", "û" to "u")

    private val accentStep: Map<String, Int> = mapOf("î" to 1, "à" to 2, "û" to 4, "â" to 6)

    /** Étape à partir de laquelle chaque lettre muette, grisée, peut apparaître. */
    private val silentLetterStep: Map<String, Int> = mapOf("e" to 1, "s" to 2, "t" to 3, "c" to 3, "p" to 3, "d" to 4, "f" to 5, "h" to 12)

    /** Ramène un numéro d'étape dans les étapes existantes. */
    fun safeStep(step: Int): Int = step.coerceIn(1, LAST_STEP)

    fun stepOf(number: Int): StepDef = steps.first { it.number == number }

    /** Première étape où [token] peut se lire : un graphème, une voyelle accentuée, ou une lettre muette (`~t`). */
    fun graphemeStep(token: String): Int? = if (token.startsWith("~")) silentLetterStep[token.removePrefix("~")] else accentStep[token] ?: graphemeById[token]?.step

    /** Tout ce que l'on sait lire à l'étape [step]. */
    fun unlockedAt(step: Int): Set<String> = everyToken.filterTo(HashSet()) { checkNotNull(graphemeStep(it)) <= step }

    /** Tout ce que l'on sait lire quand on a étudié les graphèmes [studied] : avec eux, leurs accents, et les mêmes lettres quand elles sont muettes. Le « e » muet se lit toujours : il est gris. */
    fun unlockedWith(studied: Set<String>): Set<String> =
        studied + accentedVowelBase.filterValues { it in studied }.keys + silentLetterStep.keys.filter { it == "e" || it in studied }.map { "~$it" }

    private val everyToken: List<String> by lazy { graphemes.map { it.id } + accentStep.keys + silentLetterStep.keys.map { "~$it" } }

    /** Dernière des douze étapes que couvrait chacune des six d'avant la 0.57 : rien de ce que l'enfant lisait ne se referme. */
    private val LAST_OF_SIX = listOf(1, 2, 5, 7, 9, 12)

    val OLD_LAST_STEP = LAST_OF_SIX.size

    /** Une étape comptée sur six, comme avant la 0.57, parmi les douze d'aujourd'hui. */
    fun ofSix(old: Int): Int = LAST_OF_SIX[old.coerceIn(1, OLD_LAST_STEP) - 1]

    /** L'inverse, pour un appareil resté sur une version plus ancienne. */
    fun toSix(step: Int): Int = LAST_OF_SIX.indexOfFirst { safeStep(step) <= it } + 1

    fun displayToken(token: String): String = when {
        token.startsWith("~") -> token.removePrefix("~")
        else -> token.substringBefore(':')
    }
}
