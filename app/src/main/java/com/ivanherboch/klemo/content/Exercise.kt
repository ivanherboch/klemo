package com.ivanherboch.klemo.content

/** Modes d'activité jouables dans Klémo. */
enum class SessionMode(val spokenTitle: String) {
    GUIDED("Ta séance de lecture"),
    LETTERS("Les lettres et leurs sons"),
    SYLLABLES("Les syllabes"),
    WORDS("Les mots"),

    /** Jeux d'oreille : frapper, compter et réunir les syllabes d'un mot, sans rien lire. */
    EARS("Les jeux d'oreille"),

    /** Quantités, formes, motifs et longueurs. */
    NUMBERS("Les nombres et les formes"),

    /** Le vocabulaire, le vivant, le corps, les objets, l'espace et le temps. */
    DISCOVER("Le monde"),

    /** L'ardoise : écrire des lettres et des nombres, dessiner des formes. */
    WRITING("L'ardoise magique"),

    /** Avant quatre ans, à la place de l'ardoise : prendre, poser, encastrer, trier, enfiler. */
    TOYS("La boîte à jouets"),
}

/** Syllabe avec son texte affiché, ce que Léo dit pour bien la prononcer et les deux morceaux qu'elle assemble ([SyllablePiece]). */
data class SyllableOption(
    val written: String,
    val spoken: String,
    private val start: String,
    private val end: String,
) {
    val id: String get() = written
    val pieces: List<SyllablePiece> = listOf(SyllablePiece(start), SyllablePiece(end))
    val graphemes: List<String> get() = pieces.flatMap { it.graphemes }

    /** Ceux qui s'entendent, et que l'enfant travaille en la lisant. */
    val heard: List<String> get() = pieces.flatMap { it.heard }
}

/** Un morceau de syllabe : un graphème, ou plusieurs liés par un tiret (`b-r` dans « bra », `s:z-~e` dans « ose »). */
data class SyllablePiece(private val tokens: String) {
    val graphemes: List<String> = tokens.split("-")
    val heard: List<String> get() = graphemes.filterNot { it.startsWith("~") }
    val text: String get() = graphemes.joinToString("", transform = Progression::displayToken)

    /** Ce qu'on entend du morceau tout seul : une voyelle, son son ; une consonne attend la syllabe entière ([soundAlone]). */
    val alone: String? get() = heard.singleOrNull()?.let(::soundAlone)
}

/**
 * Les types d'exercices de Klémo (sans dépendance Android). Chacun dit ici tout ce qui le définit ; il ne lui manque que ses phrases (`ExerciseSpeech`) et son
 * écran (`ExerciseBody`), que le compilateur réclame pour un nouveau type.
 */
sealed interface Exercise {
    val id: String

    /** Savoir-faire que l'exercice fait travailler. */
    val practises: Skill

    /** Savoir-faire que l'exercice met à l'épreuve ; nul pour une leçon ou un geste, que Klémo ne juge pas. */
    val skill: Skill? get() = practises

    /** Les sons qu'une réussite fait progresser, et le mot qu'elle fait lire. */
    val targetGraphemeIds: List<String> get() = emptyList()
    val targetWordId: String? get() = null

    /** Quand il faut choisir : la bonne réponse, puis toutes celles qu'on peut toucher. */
    val answers: Pair<String, List<String>>? get() = null

    /** Tuiles attendues pour les exercices de construction, syllabes à frapper ou suite à réciter. */
    val expectedTiles: List<String>? get() = null

    /** Tuiles à prendre, pièges compris. */
    val tilePool: List<String> get() = emptyList()

    /** Rien à trouver : l'enfant regarde et écoute, puis touche la flèche verte. */
    val isOnlyHeard: Boolean get() = false

    /** Jeu d'oreille : l'enfant écoute les syllabes d'un mot, dit sans article, et rien n'est écrit. */
    val isEarGame: Boolean get() = false

    /** Les cartes que l'exercice montre, et les mots dont il montre la photo : ces images se préparent pendant l'exercice d'avant. */
    val faces: List<Face> get() = emptyList()
    val photoWordIds: List<String> get() = faces.flatMap { it.photoWordIds }

    /** Deux cartes au choix : une fois sur deux, le hasard y répond. */
    val isCoinToss: Boolean get() = answers?.second?.size == 2

    /** La question n'a que deux réponses possibles : la gauche ou la droite, plus ou moins, oui ou non. */
    val isTwoSided: Boolean get() = false

    /** Le hasard suffit à y répondre. En petite section, deux cartes sont la règle ; ensuite, elles ne prouvent quelque chose que si la question n'a que deux réponses. */
    fun isLuckyIn(level: SchoolLevel, difficulty: Difficulty): Boolean = level != SchoolLevel.PETITE && isCoinToss && (!isTwoSided || difficulty == Difficulty.EASY)

    /** Pour le journal : ce que l'enfant devait reconnaître, en un mot ; nul quand il n'y a rien à nommer. */
    val item: String? get() = answers?.first?.let(::named)

    /** Le nom de la carte [choiceId], s'il se compare à [item]. */
    fun named(choiceId: String): String? = null

    /** Le même exercice avec les seuls choix [ids] (ou les seules tuiles), dans le même ordre. */
    fun keeping(ids: Set<String>): Exercise = this

    /** Le même exercice sous un autre identifiant : il revient plus tard dans la séance. */
    fun withId(newId: String): Exercise

    /** Ce qui est demandé, quels que soient les pièges et l'ordre des cartes : deux exercices qui demandent la même chose sont une redite. */
    val asks: Any get() = (answers?.let { keeping(setOf(it.first)) } ?: this).withId("")

    /** [withSound] : une fois la lettre trouvée, Léo dit aussi le son qu'elle fait. */
    data class LetterListenChoose(
        override val id: String,
        val graphemeId: String,
        val choices: List<String>,
        val withSound: Boolean = false,
    ) : Exercise {
        override val practises get() = Skill.LETTER
        override val targetGraphemeIds: List<String> get() = listOf(graphemeId)
        override val answers get() = graphemeId to choices
        override fun named(choiceId: String) = letterLabel(choiceId)
        override fun keeping(ids: Set<String>) = copy(choices = choices.filter { it in ids })
        override fun withId(newId: String) = copy(id = newId)
    }

    data class LetterPictureMatch(
        override val id: String,
        val graphemeId: String,
        val isInitial: Boolean,
        val correctWordId: String,
        val choiceWordIds: List<String>,
        /** Mot qui commence par le même son : « commence comme maison ». Absent pour une voyelle, que Léo dit seule. */
        val referenceWordId: String? = null,
    ) : Exercise {
        override val practises get() = if (isInitial) Skill.FIRST_SOUND else Skill.HEAR_SOUND
        override val targetGraphemeIds: List<String> get() = listOf(graphemeId)
        override val answers get() = correctWordId to choiceWordIds
        override val photoWordIds get() = choiceWordIds
        override val item get() = letterLabel(graphemeId)
        override fun keeping(ids: Set<String>) = copy(choiceWordIds = choiceWordIds.filter { it in ids })
        override fun withId(newId: String) = copy(id = newId)
    }

    /** [withSound] : voir [LetterListenChoose]. [cursive] : en écriture cursive, voir [CursiveStrokes] ; sinon en capitales. */
    data class LetterTrace(
        override val id: String,
        val graphemeId: String,
        val withSound: Boolean = false,
        val cursive: Boolean = false,
    ) : Exercise {
        override val practises get() = Skill.TRACE_LETTER
        override val skill: Skill? get() = null
        override val targetGraphemeIds: List<String> get() = listOf(graphemeId)
        override fun withId(newId: String) = copy(id = newId)
    }

    data class SyllableSlideBlend(
        override val id: String,
        val syllable: SyllableOption,
    ) : Exercise {
        override val practises get() = Skill.SYLLABLE
        override val skill: Skill? get() = null
        override val targetGraphemeIds: List<String> get() = syllable.heard
        override fun withId(newId: String) = copy(id = newId)
    }

    data class SyllableListenChoose(
        override val id: String,
        val target: SyllableOption,
        val choices: List<SyllableOption>,
    ) : Exercise {
        override val practises get() = Skill.SYLLABLE
        override val targetGraphemeIds: List<String> get() = target.heard
        override val answers get() = target.id to choices.map { it.id }
        override fun named(choiceId: String) = choiceId
        override fun keeping(ids: Set<String>) = copy(choices = choices.filter { it.id in ids })
        override fun withId(newId: String) = copy(id = newId)
    }

    data class SyllableBuild(
        override val id: String,
        val target: SyllableOption,
        override val tilePool: List<String>,
    ) : Exercise {
        override val practises get() = Skill.WRITE_SYLLABLE
        override val targetGraphemeIds: List<String> get() = target.heard
        override val expectedTiles get() = target.pieces.map { it.text.lowercase() }
        override val item get() = target.written
        override val asks: Any get() = copy(id = "", tilePool = emptyList())
        override fun keeping(ids: Set<String>) = copy(tilePool = tilePool.filter { it.lowercase() in ids })
        override fun withId(newId: String) = copy(id = newId)
    }

    data class WordBuildSyllables(
        override val id: String,
        val wordId: String,
        override val tilePool: List<String>,
    ) : Exercise {
        override val practises get() = Skill.WRITE_WORD
        override val targetGraphemeIds: List<String> get() = readGraphemesOf(wordId)
        override val targetWordId: String get() = wordId
        override val expectedTiles get() = entry(wordId).syllables.map { it.lowercase() }
        override val photoWordIds get() = listOf(wordId)
        override val item get() = entry(wordId).written
        override val asks: Any get() = copy(id = "", tilePool = emptyList())
        override fun keeping(ids: Set<String>) = copy(tilePool = tilePool.filter { it.lowercase() in ids })
        override fun withId(newId: String) = copy(id = newId)
    }

    /** [readAloud] : Léo lit les syllabes avec l'enfant, qui n'a plus qu'à les réunir ; aucune lettre n'est alors créditée. */
    data class WordMatchPicture(
        override val id: String,
        val wordId: String,
        val choiceWordIds: List<String>,
        val readAloud: Boolean = false,
    ) : Exercise {
        override val practises get() = Skill.WORD
        override val targetGraphemeIds: List<String> get() = if (readAloud) emptyList() else readGraphemesOf(wordId)
        override val targetWordId: String get() = wordId
        override val answers get() = wordId to choiceWordIds
        override val photoWordIds get() = choiceWordIds
        override fun named(choiceId: String) = entry(choiceId).written

        /** Avec moins d'images, Léo lit aussi le mot avec l'enfant. */
        override fun keeping(ids: Set<String>) = copy(choiceWordIds = choiceWordIds.filter { it in ids }, readAloud = true)
        override fun withId(newId: String) = copy(id = newId)
    }

    /** Une image, le mot dit par Léo, et deux ou trois mots écrits : l'enfant reconnaît le bon sans tout déchiffrer. */
    data class WordListenChoose(
        override val id: String,
        val wordId: String,
        val choiceWordIds: List<String>,
    ) : Exercise {
        override val practises get() = Skill.WORD
        override val targetWordId: String get() = wordId
        override val answers get() = wordId to choiceWordIds
        override val photoWordIds get() = listOf(wordId)
        override fun named(choiceId: String) = entry(choiceId).written
        override fun keeping(ids: Set<String>) = copy(choiceWordIds = choiceWordIds.filter { it in ids })
        override fun withId(newId: String) = copy(id = newId)
    }

    /** Trois images, jamais moins : il en faut deux qui commencent pareil pour trouver l'intrus. */
    data class WordOddOneOut(
        override val id: String,
        val sharedGraphemeId: String,
        val oddWordId: String,
        val choiceWordIds: List<String>,
    ) : Exercise {
        override val practises get() = Skill.FIRST_SOUND
        override val targetGraphemeIds: List<String> get() = listOf(sharedGraphemeId)
        override val answers get() = oddWordId to choiceWordIds
        override val photoWordIds get() = choiceWordIds
        override fun withId(newId: String) = copy(id = newId)
    }

    /** Premiers tracés, avant les lettres. */
    data class LineTrace(
        override val id: String,
        val line: Line,
    ) : Exercise {
        override val practises get() = Skill.TRACE_LINES
        override val skill: Skill? get() = null
        override fun withId(newId: String) = copy(id = newId)
    }

    /** Frapper les syllabes sur le tambour, une par une, et s'arrêter quand le mot est fini. [practised] : en petite section, frapper suffit ; ensuite, c'est pour compter. */
    data class SyllableDrum(
        override val id: String,
        val wordId: String,
        val practised: Skill = Skill.COUNT_SYLLABLES,
    ) : Exercise {
        override val practises get() = practised
        override val skill: Skill? get() = null
        override val targetWordId: String get() = wordId
        override val expectedTiles get() = OralWords.syllables(wordId)
        override val isEarGame get() = true
        override val photoWordIds get() = listOf(wordId)
        override fun withId(newId: String) = copy(id = newId)
    }

    /** « Combien de syllabes ? » : une carte par réponse, avec autant de ronds que de syllabes. */
    data class SyllableCount(
        override val id: String,
        val wordId: String,
        val choices: List<Int>,
    ) : Exercise {
        override val practises get() = Skill.COUNT_SYLLABLES
        override val targetWordId: String get() = wordId
        override val answers get() = OralWords.count(wordId).toString() to choices.map { it.toString() }
        override val isEarGame get() = true
        override val photoWordIds get() = listOf(wordId)
        override fun named(choiceId: String) = if (choiceId == "1") "1 syllabe" else "$choiceId syllabes"
        override fun keeping(ids: Set<String>) = copy(choices = choices.filter { it.toString() in ids })
        override fun withId(newId: String) = copy(id = newId)
    }

    /** Léo parle comme un robot, « mo, to » : l'enfant réunit les syllabes et touche l'image. */
    data class RobotWord(
        override val id: String,
        val wordId: String,
        val choiceWordIds: List<String>,
    ) : Exercise {
        override val practises get() = Skill.JOIN_SYLLABLES
        override val targetWordId: String get() = wordId
        override val answers get() = wordId to choiceWordIds
        override val isEarGame get() = true
        override val photoWordIds get() = choiceWordIds
        override fun keeping(ids: Set<String>) = copy(choiceWordIds = choiceWordIds.filter { it in ids })
        override fun withId(newId: String) = copy(id = newId)
    }

    /**
     * Une question de Léo, avec une grande image ([stage]) s'il en faut une, et deux ou trois cartes dont une seule convient.
     * Tous les jeux de nombres, de formes et du monde passent par là : l'enfant n'a qu'un seul geste à connaître.
     * [answer] : la phrase entière, dite à la réussite comme à la correction.
     * [names] : ce que montrent les cartes, dit par Léo avant la question quand il faut écouter les mots ; vide sinon.
     * [noise] : le bruit à écouter avant la question. [reference] : un bruit ordinaire entendu juste avant, pour savoir ce que « fort » ou « doux » veut dire.
     * [help] : l'image qui remplace [stage] après une erreur, plus facile à comprendre. [ending] : ce qu'elle devient une fois la réponse trouvée ou montrée.
     * [showsLeftHand] : une main gauche, dessinée sous les cartes, de son côté, donne un repère.
     */
    data class PickCard(
        override val id: String,
        override val skill: Skill,
        val question: String,
        val answer: String,
        val cards: List<Face>,
        val right: Int,
        val stage: Face? = null,
        val names: List<String> = emptyList(),
        val noise: Noise? = null,
        val reference: Noise? = null,
        val help: Face? = null,
        val ending: Face? = null,
        override val isTwoSided: Boolean = false,
        val showsLeftHand: Boolean = false,
    ) : Exercise {
        override val practises get() = skill
        override val answers get() = right.toString() to cards.indices.map { it.toString() }
        override val faces get() = cards + listOfNotNull(stage, help, ending)
        override fun named(choiceId: String) = cards.getOrNull(choiceId.toInt())?.nameIn(skill)

        /** La grande image, d'après le nombre d'erreurs et selon que la réponse est connue. */
        fun stageAfter(mistakes: Int, isSettled: Boolean): Face? = ending.takeIf { isSettled } ?: help.takeIf { mistakes > 0 } ?: stage
        override fun keeping(ids: Set<String>): Exercise {
            val kept = cards.indices.filter { it.toString() in ids }
            return copy(cards = kept.map(cards::get), right = kept.indexOf(right), names = kept.mapNotNull(names::getOrNull))
        }
        override fun withId(newId: String) = copy(id = newId)
    }

    /**
     * La petite leçon avant un jeu : Léo nomme chaque carte ([names]), puis dit ce qu'il faut retenir ([moral]).
     * Rien à trouver : l'enfant réécoute les cartes qu'il veut, puis touche la flèche verte. [noises] : le bruit de chaque carte, s'il y en a.
     */
    data class Look(
        override val id: String,
        val taught: Skill,
        val cards: List<Face>,
        val names: List<String>,
        val moral: String,
        val noises: List<Noise> = emptyList(),
    ) : Exercise {
        override val practises get() = taught
        override val skill: Skill? get() = null
        override val isOnlyHeard get() = true
        override val faces get() = cards
        override fun withId(newId: String) = copy(id = newId)
    }

    /** Réciter les nombres, les jours ou les mois : chaque appui ajoute un wagon et dit la suite. Impossible de se tromper. */
    data class Recite(
        override val id: String,
        val recited: Skill,
        val items: List<String>,
        /** Ce qui est écrit sur chaque wagon : un nombre en chiffres, ou rien. */
        val marks: List<String> = emptyList(),
    ) : Exercise {
        override val practises get() = recited
        override val skill: Skill? get() = null
        override val expectedTiles get() = items
        override fun withId(newId: String) = copy(id = newId)
    }

    data class DigitTrace(
        override val id: String,
        val digit: Int,
    ) : Exercise {
        override val practises get() = Skill.TRACE_DIGIT
        override val skill: Skill? get() = null
        override fun withId(newId: String) = copy(id = newId)
    }

    /**
     * Écrire ou dessiner sur l'ardoise, sans tracé à suivre : Léo lit dès que l'enfant s'arrête. Il peut mal lire : rien n'est donc jugé.
     * [question] : ce qu'il faut écrire, ou compter puis écrire. [showing] : ce que dit Léo quand il l'écrit sous les yeux de l'enfant,
     * d'emblée si [shown], sinon seulement s'il hésite ou s'il n'y arrive pas. [answer] : ce qu'on retient, à la réussite.
     */
    data class WriteSign(
        override val id: String,
        val sign: InkSign,
        val written: Skill,
        val question: String,
        val showing: String,
        val answer: String,
        val shown: Boolean,
        val stage: Face? = null,
        val cursive: Boolean = false,
    ) : Exercise {
        override val practises get() = written
        override val skill: Skill? get() = null
        override val faces get() = listOfNotNull(stage)
        override fun withId(newId: String) = copy(id = newId)
    }

    /**
     * Prendre chaque pièce et la poser à sa place sur [board], en la faisant glisser ou en deux appuis. Une pièce mal posée revient,
     * et Léo dit pourquoi ; après deux erreurs, une main montre où elle va. L'enfant finit donc toujours tout seul.
     * Pour donner une quantité, il décide lui-même qu'il a fini ([Board.isHandedOver]).
     */
    data class Arrange(
        override val id: String,
        val arranged: Skill,
        val board: Board,
        val pieces: List<Piece>,
        val question: String,
        val answer: String,
    ) : Exercise {
        override val practises get() = arranged

        /** Cacher des billes prépare la question d'après : c'est elle qui dit si l'enfant a compris. */
        override val skill get() = arranged.takeUnless { it.isGesture || board is Board.Cup }
        override val faces get() = pieces.map { it.face }
        override val photoWordIds get() = super.photoWordIds + (board as? Board.Share)?.guests.orEmpty() + listOfNotNull((board as? Board.Line)?.wordId)

        /** Une seule pièce : ce qui est demandé, c'est sa place. */
        override val asks: Any get() = Triple(arranged, board.asks, pieces.singleOrNull()?.fits)
        override fun withId(newId: String) = copy(id = newId)

        /** Pièces à poser pour finir. Il reste des voyageurs sur le quai : on en prend juste ce qu'il faut. */
        val goal: Int
            get() = when {
                board is Board.Plate -> board.count
                board is Board.Cup -> board.count
                board.isShared -> pieces.size
                else -> minOf(pieces.size, board.spots)
            }

        /** Une place encore libre. Les perles s'enfilent dans l'ordre : seule la suivante l'est. */
        fun isFree(spot: Int, placed: Map<Int, Int>): Boolean = when {
            spot !in 0 until board.spots -> false
            board.isShared -> true
            board is Board.Thread -> spot == placed.size
            else -> spot !in placed.values
        }

        /** Cette place va à cette pièce ; dans un partage, une assiette n'en prend pas plus que sa part. */
        fun accepts(piece: Int, spot: Int, placed: Map<Int, Int>): Boolean =
            spot in pieces[piece].fits && (board !is Board.Share || placed.values.count { it == spot } < board.each)

        /** Ce que Léo dit de la pièce qui vient d'être posée, ou reprise ; il compte ce qui se compte, et nomme le reste. */
        fun said(piece: Int, placed: Map<Int, Int>): String = when (board) {
            is Board.Wagon -> if (placed.size == 1) "un voyageur" else "${numberWord(placed.size)} voyageurs"
            is Board.Plate -> amount(board.thing, placed.size)
            is Board.Cup -> amount(board.thing, placed.size)
            is Board.Share -> placed.getValue(piece).let { spot -> "${board.thing.amount(placed.values.count { it == spot })} pour ${entry(board.guests[spot]).spokenWithThe}" }
            else -> pieces[piece].said
        }

        private fun amount(thing: Countable, count: Int) = if (count == 0) "" else thing.amount(count)

        /** Une place libre qui va à cette pièce, s'il en reste une. */
        fun spotFor(piece: Int, placed: Map<Int, Int>): Int? = pieces[piece].fits.sorted().firstOrNull { isFree(it, placed) && accepts(piece, it, placed) }

        /** Le geste à montrer à l'enfant qui s'est trompé avec [piece] : cette pièce et sa place ; dans un collier, la perle qui vient maintenant. */
        fun wayFor(piece: Int, placed: Map<Int, Int>): Pair<Int, Int>? {
            val next = placed.size
            if (board is Board.Thread) return pieces.indices.firstOrNull { it !in placed && next in pieces[it].fits }?.let { it to next }
            return if (piece in placed) null else spotFor(piece, placed)?.let { piece to it }
        }
    }

    /** « Où sont mes oreilles ? » : l'enfant montre une partie du corps sur Léo lui-même. */
    data class TouchLeo(
        override val id: String,
        val part: LeoPart,
    ) : Exercise {
        override val practises get() = Skill.BODY

        /** Tout Léo se touche : après deux erreurs, il ne reste que deux ronds. */
        override val answers get() = part.name to LeoPart.entries.map { it.name }
        override fun named(choiceId: String) = LeoPart.valueOf(choiceId).spoken.substringAfter(' ')
        override fun withId(newId: String) = copy(id = newId)
    }

    /** Un album de Léo, qu'on écoute page par page ; la question vient après. Rien à trouver. */
    data class Album(
        override val id: String,
        val book: Book,
    ) : Exercise {
        override val practises get() = Skill.STORY
        override val skill: Skill? get() = null
        override val isOnlyHeard get() = true
        override fun withId(newId: String) = copy(id = newId)
    }
}

/** L'enfant y écrit ou y dessine au doigt : Klémo ne garde jamais son geste. */
internal val Exercise.isDrawn: Boolean get() = this is Exercise.LetterTrace || this is Exercise.DigitTrace || this is Exercise.LineTrace || this is Exercise.WriteSign

private val Face.photoWordIds: List<String>
    get() = when (this) {
        is Face.Photo -> listOf(wordId)
        is Face.Group -> listOfNotNull(thing?.wordId)
        is Face.HiddenBox -> listOf(thing.wordId)
        is Face.Shares -> listOf(thing.wordId)
        is Face.Queue -> wordIds
        is Face.Balance -> listOf(heavy, light)
        is Face.Crowd -> wordIds
        is Face.Step -> tale.pictures.getOrNull(rank)?.photoWordIds.orEmpty()
        is Face.Framed -> image.photoWordIds
        is Face.Chart -> things.map { it.wordId }
        else -> emptyList()
    }

/** Graphèmes entendus d'un mot (lettres muettes et accents secondaires exclus). */
private fun readGraphemesOf(wordId: String): List<String> =
    WordCatalog.byId.getValue(wordId).graphemes.filter { !it.startsWith("~") && it in Progression.graphemeById }
