package com.ivanherboch.klemo.content

/** Ce que montre une page de leçon : une syllabe ou un mot, jamais plus. */
sealed interface LessonCard {
    /** [example] : mot illustré où l'on entend la syllabe, quand le catalogue en a un qui convient. */
    data class Syllable(val syllable: SyllableOption, val example: WordEntry?) : LessonCard

    data class Word(val word: WordEntry) : LessonCard
}

/**
 * Petite leçon : deux ou trois syllabes, ou deux ou trois mots, que l'enfant découvre un par un avant de jouer
 * avec ceux-là seulement. [number] compte les leçons de l'étape sans s'arrêter à la dernière : un nouveau tour
 * commence alors ([round]), avec des jeux un peu plus difficiles.
 */
data class Lesson(val mode: SessionMode, val step: Int, val number: Int, val round: Int, val cards: List<LessonCard>) {
    /** Premier tour : deux choix, aucune lettre ni aucun mot de trop, et Léo lit avec l'enfant. */
    val isGentle: Boolean get() = round == 0
    val syllables: List<SyllableOption> get() = cards.filterIsInstance<LessonCard.Syllable>().map { it.syllable }
    val words: List<WordEntry> get() = cards.filterIsInstance<LessonCard.Word>().map { it.word }

    /** Les lettres et les sons de cette étape à connaître pour la lire. Une lettre muette ne se travaille pas seule : elle n'y est pas. */
    val newLetters: Set<String>
        get() = (syllables.flatMap { listOf(it.consonantId, it.vowelId) } + words.flatMap { it.graphemes }).filter { it in Progression.stepOf(step).graphemeIds && it != Progression.SILENT_H }.toSet()
}

/** Les modes où l'on apprend avant de jouer. */
val SessionMode.hasLessons: Boolean get() = this == SessionMode.SYLLABLES || this == SessionMode.WORDS

/** Toutes les leçons de syllabes et de mots, choisies à la main et vérifiées par `LessonsTest`. */
object Lessons {
    /** Nombre de leçons d'un tour complet. */
    fun count(mode: SessionMode, step: Int): Int = table(mode, step).size

    fun at(mode: SessionMode, step: Int, number: Int): Lesson {
        val lessons = table(mode, step)
        return Lesson(mode, Progression.safeStep(step), number, round = number / lessons.size, cards = lessons[number % lessons.size])
    }

    /** Le tour en cours, du début à la fin, pour choisir une leçon. */
    fun roundOf(lesson: Lesson): List<Lesson> {
        val size = count(lesson.mode, lesson.step)
        return List(size) { at(lesson.mode, lesson.step, lesson.round * size + it) }
    }

    /**
     * Leçon à proposer quand [done] sont faites, de la plus ancienne à la plus récente : la suivante qui reste à faire.
     * Le tour d'après, plus difficile, ne commence qu'une fois toutes celles de ce tour-ci faites, même choisies dans le désordre.
     */
    fun next(mode: SessionMode, step: Int, done: List<Int>): Lesson {
        val left = currentRound(mode, step, done) - done.toSet()
        return at(mode, step, left.firstOrNull { it > (done.lastOrNull() ?: -1) } ?: left.first())
    }

    /**
     * Leçons du tour en cours déjà faites, et les [ahead] prochaines : de quoi réviser sans rien montrer de trop loin. Puis toutes celles dont l'enfant a déjà travaillé
     * chaque lettre ([worked]) : beaucoup ne touchent que le bouton vert, et reverraient sinon les trois mêmes leçons jusqu'à l'étape suivante.
     */
    fun nearby(mode: SessionMode, step: Int, done: List<Int>, ahead: Int, worked: Set<String> = emptySet()): List<Lesson> {
        val (known, left) = currentRound(mode, step, done).partition { it in done }
        val later = left.drop(ahead).filter { at(mode, step, it).newLetters.all(worked::contains) }
        return (known + left.take(ahead) + later).map { at(mode, step, it) }
    }

    private fun currentRound(mode: SessionMode, step: Int, done: List<Int>): List<Int> {
        val size = count(mode, step)
        return generateSequence(0) { it + size }.map { start -> List(size) { start + it } }.first { !done.containsAll(it) }
    }

    private fun table(mode: SessionMode, step: Int): List<List<LessonCard>> {
        require(mode.hasLessons) { "Pas de leçon pour $mode" }
        return (if (mode == SessionMode.SYLLABLES) syllableLessons else wordLessons).getValue(Progression.safeStep(step))
    }

    private val syllableLessons: Map<Int, List<List<LessonCard>>> by lazy {
        SYLLABLE_LESSONS.mapValues { (_, lessons) ->
            lessons.map { lesson ->
                lesson.split(" ").map { written ->
                    LessonCard.Syllable(StepContent.syllableByWritten.getValue(written), SYLLABLE_EXAMPLES[written]?.let(WordCatalog.byId::getValue))
                }
            }
        }
    }

    private val wordLessons: Map<Int, List<List<LessonCard>>> by lazy {
        WORD_LESSONS.mapValues { (_, lessons) ->
            lessons.map { lesson -> lesson.split(" ").map { LessonCard.Word(WordCatalog.byId.getValue(it)) } }
        }
    }
}

/**
 * Syllabes de chaque étape, chacune une seule fois. Une leçon garde la même consonne et change la voyelle (ma, mi, mo),
 * ou l'inverse quand la voyelle est la nouveauté. Ne se retrouvent jamais ensemble : deux syllabes qui s'entendent pareil,
 * les sons « u » et « ou », les voyelles « é », « è » et « e », les consonnes sœurs (p et b, t et d, f et v, ch et j, s et z).
 */
private val SYLLABLE_LESSONS: Map<Int, List<String>> = mapOf(
    1 to listOf(
        "ma mi mo", "la li lo", "sa si so", "ra ri ro",
        "mu mé", "lu lé", "su sé", "ru ré",
        "al il ol", "ar or ir", "ur os",
    ),
    2 to listOf(
        "fa fi fo", "va vi vo", "na ni no", "cha chi cho", "ja ji jo", "za zi",
        "fu fé", "vu vé", "nu né", "chu ché", "ju jé", "zu zé",
        "fou lou chou", "vou rou", "mou jou sou", "nou zou",
        "le me se", "fe re che", "ve ne je",
        "our oul ouf",
    ),
    3 to listOf(
        "pa pi po", "ta ti to", "ba bi bo", "da di do",
        "pu pé", "tu té", "bu bé", "du dé",
        "ca cu", "ka ki", "ga gu",
        "pou dou kou", "tou gou", "bou cou",
        "pè lè sè", "tè mè", "dè rè", "bè tê",
    ),
    4 to listOf(
        "mon ton ron", "bon son", "pon lon",
        "roi moi toi", "poi voi", "foi loi",
        "man tan", "pan van", "ban lan", "ven ten", "den men lun",
        "pau mau sau", "bau fau", "beau seau", "peau veau",
        "pin lin vin", "fin min",
    ),
    5 to listOf(
        "mai lai fai", "rai pai vai", "nei pei", "rei vei net",
        "feu neu jeu", "peu veu",
        "qui que qua", "gui gue", "ça ço çu", "ci ce", "gi ge", "nez let",
    ),
    6 to listOf(
        "pain nain", "bain tein", "main pein",
        "foin coin", "loin soin",
        "bien rien chien", "lien tien",
        "gna gno", "gni gnon", "pha phi", "pho phu", "xi xa", "wi wa",
    ),
)

/** Mot illustré de chaque syllabe : les deux sons s'y suivent, et l'on entend bien la syllabe. */
private val SYLLABLE_EXAMPLES: Map<String, String> = mapOf(
    "ma" to "maman", "mi" to "ami", "mo" to "moto", "mu" to "mur",
    "la" to "lapin", "li" to "livre", "lo" to "velo", "lu" to "lune", "lé" to "telephone",
    "sa" to "sapin", "so" to "soleil",
    "ra" to "girafe", "ri" to "farine", "ro" to "robe", "ru" to "rue",
    "al" to "cheval", "ol" to "bol", "ur" to "mur", "os" to "os",
    "fa" to "famille", "fo" to "foret", "fu" to "fusee",
    "va" to "vache", "vé" to "velo",
    "na" to "banane", "no" to "kimono",
    "cha" to "chat", "che" to "cheval", "chou" to "chou",
    "ja" to "pyjama", "ju" to "jupe", "jou" to "joue", "zé" to "zero",
    "mou" to "mouton", "rou" to "roue", "our" to "ours", "oul" to "poule",
    "pa" to "papa", "pi" to "pigeon", "pu" to "pull", "pé" to "canape", "pou" to "poule",
    "ta" to "table", "to" to "moto", "tu" to "voiture", "té" to "telephone", "tê" to "tete",
    "ba" to "bateau", "bu" to "bus", "bé" to "bebe", "do" to "dos",
    "ca" to "camion", "cou" to "cou", "ka" to "kayak", "ki" to "kiwi", "rè" to "regle",
    "mon" to "montagne", "ton" to "mouton", "ron" to "citron", "lon" to "pantalon",
    "roi" to "roi", "toi" to "etoile", "poi" to "poire", "voi" to "voiture",
    "man" to "manteau", "tan" to "tante", "pan" to "pantalon", "ban" to "banc", "lan" to "langue",
    "ven" to "ventre", "den" to "dent", "peau" to "chapeau", "pin" to "lapin",
    "mai" to "maison", "rai" to "fraise", "nei" to "neige", "feu" to "feutre",
    "ci" to "citron", "gi" to "girafe", "nez" to "nez",
    "pain" to "pain", "main" to "main", "pein" to "peinture", "foin" to "foin", "chien" to "chien",
    "pho" to "telephone", "xi" to "taxi", "wi" to "kiwi",
)

/**
 * Mots de chaque étape, les plus simples d'abord. Dans une leçon, chaque mot commence par une lettre différente :
 * l'enfant les reconnaît sans avoir à tout déchiffrer. Lire des mots est un travail de CP, et le programme y demande de
 * « ne donner à lire que des mots déchiffrables » : chaque mot n'a que des lettres déjà apprises, dès l'étape 1. « Île » et
 * « or », trop courts et trop abstraits pour un débutant, n'y sont pas.
 */
private val WORD_LESSONS: Map<Int, List<String>> = mapOf(
    1 to listOf("lama mur sol", "salami ami rue", "mare rame os", "morse iris"),
    2 to listOf("velo lune mamie", "vache roue chou", "zero joue four", "cheval jus ours", "farine olive"),
    3 to listOf(
        "klemo papa moto", "bebe robe poule", "papi jupe sac", "koala pomme lit", "chat banane regle", "table livre dos",
        "kimono zebre bus", "canape botte tete", "gomme foret bol", "colle nappe bras", "frere gris", "cou pull",
    ),
    4 to listOf(
        "maman lapin bateau", "mouton sapin avion", "gateau camion roi", "voiture poire etoile", "chapeau lampe dent",
        "pantalon banc jambe", "manteau tableau oncle", "compote gant ventre", "tante noir blanc", "timbre jaune", "tempete brun",
    ),
    5 to listOf(
        "maison girafe fusee", "poisson chaise nez", "bonnet fraise garcon", "citron neige soeur", "pigeon rouge langue",
        "chemise luge bleu", "fromage trousse coeur", "pouce brosse violet", "chaussette feutre vert", "casquette rocher vague",
        "casque rose", "equerre orange",
    ),
    6 to listOf(
        "chien soleil taxi", "papillon train main", "kiwi fille stylo", "telephone pain montagne", "famille cahier wagon",
        "pyjama bille feuille", "oreille peinture kayak", "ceinture herbe", "portail foin",
    ),
)
