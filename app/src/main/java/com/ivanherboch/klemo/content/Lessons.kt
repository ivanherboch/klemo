package com.ivanherboch.klemo.content

import kotlin.random.Random

/** Ce que montre une page de leçon : une syllabe ou un mot, jamais plus. */
sealed interface LessonCard {
    /** [example] : mot illustré où l'on entend la syllabe, quand le catalogue en a un qui convient. */
    data class Syllable(val syllable: SyllableOption, val example: WordEntry?) : LessonCard

    data class Word(val word: WordEntry) : LessonCard
}

/**
 * Petite leçon : deux ou trois syllabes, ou deux ou trois mots, que l'enfant découvre un par un avant de jouer
 * avec ceux-là seulement. [number] : son rang dans l'étape, plus [Lessons.ROUND] chaque fois que l'enfant l'a déjà finie.
 */
data class Lesson(val mode: SessionMode, val step: Int, val number: Int, val cards: List<LessonCard>) {
    val rank: Int get() = number % Lessons.ROUND

    /** Jamais faite encore : deux choix, aucune lettre ni aucun mot de trop, et Léo lit avec l'enfant. Refaite, elle devient plus difficile, sans attendre les autres. */
    val isGentle: Boolean get() = number < Lessons.ROUND
    val syllables: List<SyllableOption> get() = cards.filterIsInstance<LessonCard.Syllable>().map { it.syllable }
    val words: List<WordEntry> get() = cards.filterIsInstance<LessonCard.Word>().map { it.word }

    /** Les lettres et les sons de cette étape à connaître pour la lire. Une lettre muette ne se travaille pas seule : elle n'y est pas. */
    val newLetters: Set<String>
        get() = (syllables.flatMap { it.graphemes } + words.flatMap { it.graphemes }).filter { it in Progression.stepOf(step).audible }.toSet()
}

/** Ce que ses cartes donnent à lire, comme le journal le nomme ([GameTrace.item]). */
private val Lesson.items: List<String> get() = syllables.map { it.written } + words.map { it.written }

/** Une leçon, de quoi la retrouver d'un écran à l'autre. */
data class LessonKey(val step: Int, val number: Int)

val Lesson.key: LessonKey get() = LessonKey(step, number)

/** Les modes où l'on apprend avant de jouer. */
val SessionMode.hasLessons: Boolean get() = this == SessionMode.SYLLABLES || this == SessionMode.WORDS

/** Toutes les leçons de syllabes et de mots, choisies à la main et vérifiées par `LessonsTest`. */
object Lessons {
    /** Ce qui sépare une leçon de la même, refaite : 3, puis 103, puis 203. Deux appareils qui l'ont faite chacun de leur côté ne la comptent ainsi qu'une fois. */
    const val ROUND = 100

    /** Nombre de leçons d'une étape. */
    fun count(mode: SessionMode, step: Int): Int = table(mode, step).size

    fun at(mode: SessionMode, step: Int, number: Int): Lesson = table(mode, step).let { Lesson(mode, Progression.safeStep(step), number, it[number % ROUND % it.size]) }

    /** Celles d'une étape, telles qu'on les découvre. */
    fun inStep(mode: SessionMode, step: Int): List<Lesson> = List(count(mode, step)) { at(mode, step, it) }

    /**
     * Celles que l'enfant peut lire : toute son étape ; ou, s'il suit le cahier de sons de sa classe, celles de toutes les étapes, sans les syllabes ni les mots que sa classe n'a pas vus.
     * Seule, une syllabe ou un mot ne ferait pas une leçon.
     */
    fun readable(mode: SessionMode, reading: Reading): List<Lesson> {
        if (!reading.followsClass) return inStep(mode, reading.step)
        return (1..Progression.LAST_STEP).flatMap { inStep(mode, it) }.map { it.readBy(reading) }.filter { it.cards.size > 1 }
    }

    /** La leçon [key], sans ce que l'enfant ne sait pas lire. */
    fun of(mode: SessionMode, key: LessonKey, reading: Reading): Lesson = at(mode, key.step, key.number).let { if (reading.followsClass) it.readBy(reading) else it }

    private fun Lesson.readBy(reading: Reading) = copy(
        cards = cards.filter {
            when (it) {
                is LessonCard.Syllable -> reading.reads(it.syllable)
                is LessonCard.Word -> reading.reads(it.word)
            }
        },
    )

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
        "ma mi mo", "la li lo", "sa si so", "ra ri ro", "mu mé", "lu lé", "su sé", "ru ré", "al il ol", "ar or ir", "ur os",
    ),
    2 to listOf(
        "fa fi fo", "va vi vo", "na ni no", "cha chi cho", "ja ji jo", "za zi", "fu fé", "vu vé", "nu né", "chu ché", "ju jé", "zu zé",
        "fou lou chou", "vou rou", "mou jou sou", "nou zou", "le me se", "fe re che", "ve ne je", "our oul ouf",
    ),
    3 to listOf(
        "pa pi po", "ta ti to", "pu pé", "tu té", "ca cu", "ka ki kou", "pou tou", "co cou",
    ),
    4 to listOf(
        "da di do", "ba bi bo", "du dé", "bu bé", "ga gu", "bou gou", "pè lè sè", "tè mè rè", "dou dè", "bè tê",
    ),
    5 to listOf(
        "bra bri bro", "tra tri trou", "cra cri cro", "pla pli plu", "gra gri gro", "cla clé clou", "bla blé blou", "fra fri frè", "olle omme otte",
        "appe anne arre",
    ),
    6 to listOf(
        "mon ton ron", "bon son", "pon lon", "roi moi toi", "poi voi", "foi loi", "pau mau sau", "bau fau", "beau seau", "peau veau", "pin lin vin",
        "fin min", "com bom", "tim sim",
    ),
    7 to listOf(
        "man tan", "pan van", "ban lan", "ven ten", "den men lun", "lam jam", "tem rem",
    ),
    8 to listOf(
        "mai lai fai", "rai pai vai", "nei pei", "rei vei", "feu neu jeu", "peu veu", "qui que qua", "gui gue", "sson sse", "ose ise use",
        "sœur cœur",
    ),
    9 to listOf(
        "ça ço çu", "ci ce", "gi ge", "gea geo geon", "nez let", "cher ter", "ler ner", "elle ette erre", "ec ef net",
    ),
    10 to listOf(
        "pain nain", "bain tein", "main pein", "foin coin", "loin soin", "bien rien chien", "lien tien", "gna gno", "gni gnon", "pha phi", "pho phu",
    ),
    11 to listOf(
        "fille bille", "mail rail tail", "leil teil", "veille reille", "feuille veuille", "py ly my", "ya yo",
    ),
    12 to listOf(
        "xi xa", "wi wa", "ha hi ho",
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
    "mou" to "mouton", "rou" to "roue", "trou" to "trousse", "ya" to "kayak", "our" to "ours", "oul" to "poule",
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
    "bra" to "bras", "gri" to "gris", "frè" to "frere", "olle" to "colle", "omme" to "pomme", "otte" to "botte", "appe" to "nappe",
    "com" to "compote", "tim" to "timbre", "lam" to "lampe", "jam" to "jambe", "tem" to "tempete",
    "sson" to "poisson", "ose" to "rose", "ise" to "chemise", "sœur" to "soeur", "cœur" to "coeur",
    "geon" to "pigeon", "cher" to "rocher", "ette" to "chaussette", "erre" to "equerre",
    "fille" to "fille", "bille" to "bille", "tail" to "portail", "leil" to "soleil", "reille" to "oreille", "feuille" to "feuille", "py" to "pyjama",
)

/**
 * Mots de chaque étape, les plus simples d'abord. Dans une leçon, chaque mot commence par une lettre différente :
 * l'enfant les reconnaît sans avoir à tout déchiffrer. Lire des mots est un travail de CP, et le programme y demande de
 * « ne donner à lire que des mots déchiffrables » : chaque mot n'a que des lettres déjà apprises, dès l'étape 1. « Île » et
 * « or », trop courts et trop abstraits pour un débutant, n'y sont pas.
 */
private val WORD_LESSONS: Map<Int, List<String>> = mapOf(
    1 to listOf(
        "lama mur sol", "salami mare rue", "mamie ami rame",
    ),
    2 to listOf(
        "velo lune", "vache roue chou", "zero joue four", "cheval jus ours", "farine olive",
    ),
    3 to listOf(
        "klemo papa moto", "poule chat jupe", "papi sac koala", "canape lit", "cou kimono",
    ),
    4 to listOf(
        "bebe robe", "tete banane", "dos bol", "foret bus",
    ),
    5 to listOf(
        "pomme livre table", "gomme botte nappe", "zebre frere colle", "regle bras", "pull gris",
    ),
    6 to listOf(
        "lapin bateau mouton", "sapin avion camion", "gateau roi voiture", "poire etoile chapeau", "tableau oncle compote", "noir jaune timbre",
    ),
    7 to listOf(
        "maman lampe dent", "jambe pantalon ventre", "manteau gant banc", "tante blanc", "tempete brun",
    ),
    8 to listOf(
        "maison poisson chaise", "fusee brosse coeur", "langue trousse chemise", "soeur vague feutre", "casque rose", "bleu fraise",
    ),
    9 to listOf(
        "girafe nez rocher", "garcon citron pouce", "bonnet luge pigeon", "neige fromage vert", "rouge chaussette equerre", "casquette orange violet",
    ),
    10 to listOf(
        "chien pain main", "train montagne foin", "telephone ceinture peinture",
    ),
    11 to listOf(
        "soleil fille papillon", "bille kayak feuille", "oreille pyjama stylo", "famille portail",
    ),
    12 to listOf(
        "taxi kiwi", "wagon cahier herbe",
    ),
)

/**
 * Les leçons ouvertes à l'enfant, chacune où il en est : à faire, ou à refaire en un peu plus difficile. [done] : pour chaque étape, les numéros de celles qu'il a faites,
 * de la plus ancienne à la plus récente. [alone] : ce qu'il a lu du premier coup avec la seule flèche verte, et quels jours ; voir [daysAlone].
 */
class LessonPath(mode: SessionMode, private val reading: Reading, private val done: Map<Int, List<Int>>, private val alone: Map<String, Set<Long>> = emptyMap()) {
    val lessons: List<Lesson> = Lessons.readable(mode, reading).map { it.copy(number = it.number + Lessons.ROUND * timesDone(it)) }

    private fun timesDone(lesson: Lesson): Int =
        (1 + (done[lesson.step].orEmpty().filter { it % Lessons.ROUND == lesson.number }.maxOfOrNull { it / Lessons.ROUND } ?: -1)).coerceAtLeast(if (isReadAlone(lesson)) 1 else 0)

    /** Une de ses cartes réussie du premier coup, deux jours différents : elle n'a plus à rester aussi douce qu'au premier tour. */
    private fun isReadAlone(lesson: Lesson): Boolean = lesson.items.flatMap { alone[it].orEmpty() }.distinct().size >= DAYS_READ_ALONE

    /** Celle à proposer : parmi les moins souvent faites, la suivante de la dernière. */
    fun next(): Lesson {
        val least = lessons.minOf { it.number / Lessons.ROUND }
        val left = lessons.filter { it.number / Lessons.ROUND == least }
        val last = if (reading.followsClass) null else done[reading.step]?.lastOrNull()
        return left.firstOrNull { it.rank > (last ?: -1) % Lessons.ROUND } ?: left.first()
    }

    /** De quoi choisir : [most] leçons au plus, celles qui entourent [lesson]. */
    fun around(lesson: Lesson, most: Int): List<Lesson> = (lessons.indexOf(lesson) - most / 2).coerceAtMost(lessons.size - most).coerceAtLeast(0).let { lessons.drop(it).take(most) }

    /**
     * Celles déjà faites, et les [ahead] prochaines : de quoi réviser sans rien montrer de trop loin. Puis toutes celles dont l'enfant a déjà travaillé
     * chaque lettre ([worked]) : beaucoup ne touchent que le bouton vert, et reverraient sinon les trois mêmes leçons jusqu'à l'étape suivante.
     */
    fun nearby(ahead: Int, worked: Set<String> = emptySet()): List<Lesson> {
        val (left, known) = lessons.partition { it.isGentle }
        return known + left.take(ahead) + left.drop(ahead).filter { worked.containsAll(it.newLetters) }
    }

    private companion object {
        const val DAYS_READ_ALONE = 2
    }
}

/** Leçons à venir que la séance « Jouer » peut déjà faire découvrir. */
private const val NEARBY_LESSONS = 3

/**
 * La leçon que révise la flèche verte : une de celles que l'enfant a déjà faites, des suivantes toutes proches ou de celles dont il connaît les lettres ([worked]).
 * Les séances varient ainsi sans rien montrer de trop loin. Qui ne touche que ce bouton ne finit jamais une leçon ([done]) : c'est son [journal] qui dit
 * laquelle il sait lire, sans quoi il garderait toujours deux cartes et la voix de Léo, et n'aurait jamais rien acquis.
 */
fun lessonToReview(mode: SessionMode, reading: Reading, done: Map<Int, List<Int>>, journal: List<GameTrace>, worked: Set<String>, rng: Random = Random.Default): Lesson =
    LessonPath(mode, reading, done, journal.daysAlone(if (mode == SessionMode.SYLLABLES) Skill.SYLLABLE else Skill.WORD)).nearby(NEARBY_LESSONS, worked).random(rng)
