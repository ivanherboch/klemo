package com.ivanherboch.klemo.content

/**
 * Jeux de sons où l'on compare des mots entiers : même première syllabe, rime, syllabe enlevée ou changée, son caché dans un mot.
 * Léo nomme toujours les images avant la question : c'est le mot qu'il faut écouter, pas celui que l'enfant devine.
 */
internal class SoundGames(private val setup: GameSetup) {
    private val rng = setup.rng
    private val changes = setup.deck(Skill.CHANGE_SYLLABLES, SYLLABLE_CHANGES.filter { it.from <= setup.skills.difficulty(Skill.CHANGE_SYLLABLES) })
    private val twins = setup.deck(Skill.HEAR_SOUND, MINIMAL_PAIRS)
    private val heardIn = HEARD_IN.keys.toList()

    /** Le jour de la leçon, on ne cherche que parmi les trois instruments qu'on vient d'entendre. */
    private val noises = if (setup.skills.isKnown(Skill.HEAR_NOISE)) Noise.FAMILIAR else Noise.INSTRUMENTS
    private val heard = setup.deck(Skill.HEAR_NOISE, noises)
    private val contrasts = setup.deck(Skill.NUANCE, Noise.CONTRASTS)
    private val places = setup.deck(Skill.LOCATE_SOUND, SOUND_PLACES)

    /** « Reconnaître les sons du quotidien » : un bruit, et des images dont aucune ne sonne presque pareil. */
    fun noise(id: String): Exercise {
        val right = heard.next()
        val wrong = noises.filterNot(right::soundsLike).shuffled(rng)
        return setup.pick(id, Skill.HEAR_NOISE, "Qu'est-ce qui fait ce bruit ?", "${right.told}.", right, wrong, stage = Face.NoiseBox, name = Noise::spoken) { it.face }.copy(noise = right)
    }

    /** Une seule qualité du son change : sa force, sa hauteur, sa vitesse ou sa durée. « Fort » et « doux » dépendent du volume de l'appareil : un bruit ordinaire s'entend d'abord. */
    fun nuance(id: String): Exercise {
        val pair = contrasts.next().toList()
        val (right, wrong) = pair.shuffled(rng)
        return setup.pick(id, Skill.NUANCE, "Écoute bien ce son. Est-il ${pair[0].spoken}, ou ${pair[1].spoken} ?", "${right.told}.", right, listOf(wrong), stage = right.instrument?.let { Face.Instrument(it) }, name = Noise::spoken) { it.face }.copy(noise = right, reference = Noise.USUAL.takeIf { right == Noise.LOUD || right == Noise.SOFT })
    }

    /** « Coder » un son : dans quel morceau du mot l'entend-on ? */
    fun locateSound(id: String): Exercise {
        val (word, sound, at) = places.next()
        val syllables = OralWords.syllables(word)
        // Une voyelle se dit ; une consonne se cherche comme au début d'un mot-repère.
        val heard = WordCatalog.byId[sound]?.let { "le même son qu'au début de ${it.spoken}" } ?: "« $sound »"
        val rank = if (at == syllables.lastIndex) "dernier" else rankWord(at + 1)
        return setup.pick(
            id, Skill.LOCATE_SOUND, "${spoken(word).capitalized()} : ${syllables.joinToString(", ")}. Dans quel morceau est-ce que tu entends $heard ?", "${syllables.joinToString(", ").capitalized()} : on entend $heard dans le $rank morceau.",
            at, (syllables.indices - at).shuffled(rng), stage = Face.Photo(word),
        ) { Face.SoundPlace(syllables.size, it) }
    }

    /** « Comparer des mots selon le nombre de syllabes ». */
    fun longestWord(id: String): Exercise {
        val (few, many) = if (setup.skills.isEasy(Skill.COUNT_SYLLABLES)) listOf(1, OralWords.maxCount) else (1..OralWords.maxCount).shuffled(rng).take(2).sorted()
        val right = OralWords.byCount.getValue(many).random(rng)
        val wrong = OralWords.byCount.getValue(few).shuffled(rng)
        return setup.photos(id, Skill.COUNT_SYLLABLES, "Quel mot a le plus de syllabes ?", "${spoken(right).capitalized()} : ${syllableAmount(right)}.", right, wrong, named = true)
    }

    fun firstSyllable(id: String): Exercise {
        val (syllable, words) = SAME_START.entries.random(rng)
        val (model, right) = words.shuffled(rng)
        // « Sapin » à côté de « lapin » ne trouble que l'enfant à l'aise ; pour les autres, le début n'a rien de commun.
        val others = if (setup.skills.difficulty(Skill.FIRST_SYLLABLE) == Difficulty.HARD) (SAME_START - syllable).values.flatten() else FAR_STARTS
        val wrong = others.filter { initialOf(it) != initialOf(model) }.shuffled(rng)
        return setup.photos(
            id, Skill.FIRST_SYLLABLE, "Qu'est-ce qui commence comme ${spoken(model)} ?", "${spoken(model).capitalized()}, ${spoken(right)} : on entend « $syllable » au début.",
            right, wrong, stage = Face.Photo(model), named = true,
        )
    }

    fun rhyme(id: String): Exercise {
        val (ending, words) = RHYMES.entries.random(rng)
        val (model, right) = words.shuffled(rng)
        // Entre « in », « on » et « an », l'accent de la région peut tromper.
        val wrong = RHYMES.filterKeys { it != ending && !(it in NASAL && ending in NASAL) }.values.flatten().shuffled(rng)
        return setup.photos(
            id, Skill.RHYME, "Qu'est-ce qui rime avec ${spoken(model)} ?", "${spoken(model).capitalized()}, ${spoken(right)} : cela rime.",
            right, wrong, stage = Face.Photo(model), named = true,
        )
    }

    fun changeSyllable(id: String): Exercise {
        val change = changes.next()
        val wrong = OralWords.all.filter { it != change.start && it != change.right && it !in change.alsoClose }.shuffled(rng)
        return setup.photos(id, Skill.CHANGE_SYLLABLES, change.question, change.answer, change.right, wrong, stage = change.start?.let { Face.Photo(it) })
    }

    /**
     * Une voyelle ou une consonne que l'on entend au milieu ou à la fin d'un mot, parmi les lettres [worked] de l'enfant.
     * Une consonne ne se dit pas seule : on cherche le même son qu'au début d'un mot-repère, celui de l'abécédaire.
     */
    fun hearSound(id: String, worked: List<String>): Exercise {
        if (!setup.skills.isEasy(Skill.HEAR_SOUND) && rng.nextInt(3) == 0) return minimalPair(id)
        val graphemeId = heardIn.filter { it in worked }.ifEmpty { heardIn }.random(rng)
        val sound = Progression.graphemeById.getValue(graphemeId).soundId
        val right = HEARD_IN.getValue(graphemeId).random(rng)
        val wrong = HEARD_IN.values.flatten().distinct().filter { sound !in StepContent.wordSoundIds(it) }.shuffled(rng).take(setup.cards(Skill.HEAR_SOUND) - 1)
        val reference = if (Progression.graphemeById.getValue(graphemeId).isConsonant) StepContent.wordsStartingLike(graphemeId).first() else null
        return Exercise.LetterPictureMatch(id, graphemeId, isInitial = false, right, (wrong + right).shuffled(rng), reference)
    }

    /** Deux mots où un seul son change : « chou » et « joue ». Léo nomme les deux images, puis en redit une. */
    private fun minimalPair(id: String): Exercise {
        val (right, wrong) = twins.next().toList().shuffled(rng)
        return setup.pick(
            id, Skill.HEAR_SOUND, "Écoute bien. Où est ${right.told} ?", "C'est ${right.told}, et pas ${wrong.told}. Un seul son change.", right, listOf(wrong), name = Twin::told,
        ) { it.face }
    }

    private fun initialOf(wordId: String): Char = entry(wordId).initial
}

/** Première syllabe, écrite comme la voix la dit bien, et des mots qui la partagent, avec ou sans accent du sud. */
internal val SAME_START: Map<String, List<String>> = mapOf(
    "la" to listOf("lapin", "lama"),
    "pas" to listOf("papa", "papi", "papillon"),
    "cas" to listOf("canape", "camion", "cahier"),
    "sa" to listOf("salami", "sapin"),
    "ta" to listOf("tableau", "taxi"),
    "ma" to listOf("maman", "mamie"),
    "bas" to listOf("bateau", "banane"),
    "chat" to listOf("chapeau", "chat"),
)

/** Mots dont le début ne ressemble à aucun de ceux de [SAME_START]. */
internal val FAR_STARTS: List<String> = listOf("velo", "moto", "mouton", "poisson", "soleil", "bebe", "stylo", "citron", "fusee", "girafe")

/** Fin du mot et mots qui riment : aucun ne finit par un « e » que le sud prononce. */
internal val RHYMES: Map<String, List<String>> = mapOf(
    "eau" to listOf("chapeau", "bateau", "gateau", "manteau", "velo", "moto", "stylo"),
    "in" to listOf("lapin", "sapin", "pain", "main", "train"),
    "on" to listOf("mouton", "maison", "poisson", "camion", "avion", "pantalon", "papillon", "citron"),
    "an" to listOf("dent", "gant", "banc", "maman"),
    "é" to listOf("nez", "bebe", "canape"),
    "ou" to listOf("chou", "cou", "joue", "roue", "loup"),
)

private val NASAL = setOf("in", "on", "an")

/** Voyelles et consonnes, et des mots où on les entend bien ailleurs qu'au début. */
internal val HEARD_IN: Map<String, List<String>> = mapOf(
    "a" to listOf("chat", "papa", "lama", "sac"),
    "i" to listOf("lit", "taxi", "kiwi", "papi"),
    "o" to listOf("moto", "velo", "bateau", "chapeau"),
    "u" to listOf("jus", "mur", "bus", "fusee"),
    "é" to listOf("bebe", "canape", "nez", "fusee"),
    "ou" to listOf("mouton", "chou", "cou", "roue"),
    "l" to listOf("velo", "salami", "poule", "olive"),
    "m" to listOf("gomme", "pomme", "camion"),
    "n" to listOf("banane", "canape", "lune"),
    "s" to listOf("poisson", "bus", "ours", "brosse", "trousse", "garcon"),
    "r" to listOf("mur", "four", "poire"),
    "ch" to listOf("vache", "rocher", "niche", "ruche", "buche"),
    "v" to listOf("olive", "avion", "cheval"),
    "f" to listOf("girafe", "telephone", "xylophone", "oeuf", "coffre"),
)

/** Un mot, un son qui ne s'y entend qu'une fois, et le morceau où il se trouve : une voyelle, écrite comme la voix la dit, ou un mot qui commence par cette consonne. */
internal val SOUND_PLACES: List<Triple<String, String, Int>> = listOf(
    Triple("mouton", "ou", 0), Triple("mouton", "on", 1), Triple("lapin", "a", 0), Triple("lapin", "in", 1), Triple("sapin", "in", 1), Triple("velo", "é", 0), Triple("velo", "o", 1),
    Triple("chapeau", "a", 0), Triple("bateau", "o", 1), Triple("gateau", "a", 0), Triple("camion", "on", 1), Triple("avion", "a", 0), Triple("poisson", "on", 1), Triple("maison", "on", 1),
    Triple("papillon", "on", 2), Triple("pantalon", "a", 1), Triple("pantalon", "on", 2), Triple("salami", "i", 2), Triple("canape", "é", 2), Triple("pyjama", "i", 0),
    Triple("salami", "lune", 1), Triple("salami", "moto", 2), Triple("velo", "vache", 0), Triple("velo", "lune", 1), Triple("camion", "moto", 1), Triple("canape", "nez", 1), Triple("canape", "poule", 2),
    Triple("lapin", "poule", 1), Triple("chapeau", "poule", 1), Triple("bateau", "table", 1), Triple("mouton", "table", 1), Triple("cheval", "vache", 1), Triple("rocher", "chou", 1), Triple("poisson", "sac", 1),
    Triple("pantalon", "lune", 2), Triple("pyjama", "moto", 2), Triple("kimono", "nez", 2),
)

/** Un mot d'une paire, et son image. */
internal class Twin(val told: String, val face: Face)

private fun twin(wordId: String) = Twin(entry(wordId).spokenWithThe, Face.Photo(wordId))
private fun twin(sketch: Sketch, told: String) = Twin(told, Face.Drawing(sketch))

/** Des paires de mots où un seul son change, et des sons que l'on confond à l'oreille : ch et j, p et b, l et r, b et g, d et g, n et d. */
internal val MINIMAL_PAIRS: List<Pair<Twin, Twin>> = listOf(
    twin("chou") to twin("joue"),
    twin("poule") to twin(Sketch.SOLID_SPHERE, "la boule"),
    twin("loup") to twin("roue"),
    twin("bateau") to twin("gateau"),
    twin("dent") to twin("gant"),
    twin("nez") to twin(Sketch.DIE, "le dé"),
    twin("lapin") to twin("sapin"),
    twin("pain") to twin("main"),
)

/**
 * Une syllabe enlevée, ajoutée, changée ou déplacée, qui donne un autre mot connu. [start] : le mot de départ, s'il y en a un. [alsoClose] : mots qui troubleraient la réponse.
 * [from] : on enlève et on ajoute d'abord ; on change une syllabe ensuite, et on ne remet un mot à l'endroit que quand tout cela est facile.
 */
internal class SyllableChange(val start: String?, val question: String, val right: String, val answer: String, val alsoClose: Set<String> = emptySet(), val from: Difficulty = Difficulty.EASY)

/** [told] : le mot entier, quand il n'a pas d'image à montrer. */
private fun removed(told: String, syllable: String, right: String, close: Set<String> = emptySet(), start: String? = null) =
    SyllableChange(start, "Dans $told, j'enlève « $syllable ». Quel mot reste-t-il ?", right, "${told.capitalized()} sans « $syllable », cela fait ${spoken(right)}.", close)

private fun changed(from: String, old: String, new: String, right: String, close: Set<String> = emptySet()) =
    SyllableChange(from, "Dans ${spoken(from)}, je change « $old » en « $new ». Quel mot est-ce que j'obtiens ?", right, "Avec « $new » à la place de « $old », ${spoken(from)} devient ${spoken(right)}.", close, Difficulty.NORMAL)

/** « Permuter » : les deux syllabes à l'envers. L'image du mot n'est pas montrée : ce serait la réponse. */
private fun swapped(first: String, last: String, right: String, close: Set<String> = emptySet()) = SyllableChange(
    null, "J'ai mis les morceaux d'un mot à l'envers : « $last », « $first ». Quel mot est-ce, à l'endroit ?", right, "« ${first.capitalized()} », « $last » : c'est ${spoken(right)}.", close, Difficulty.HARD,
)

internal val SYLLABLE_CHANGES: List<SyllableChange> = listOf(
    removed("chapeau", "peau", "chat", start = "chapeau"),
    // Ce qui reste s'écrit et se dit comme dans le mot entier : « lapin » sans « la » ne donnait que le son de « pain ».
    removed("portemanteau", "porte", "manteau"),
    removed("autobus", "auto", "bus"),
    removed("chou-fleur", "fleur", "chou", setOf("joue", "cou")),
    changed("lapin", "la", "sa", "sapin", setOf("pain")),
    changed("sapin", "sa", "la", "lapin", setOf("pain")),
    changed("bateau", "bas", "gâ", "gateau", setOf("chapeau")),
    changed("gateau", "gâ", "bas", "bateau", setOf("chapeau")),
    changed("papa", "pas", "pie", "papi"),
    SyllableChange("chat", "Après chat, j'ajoute « peau ». Quel mot est-ce que j'obtiens ?", "chapeau", "Chat, et « peau », cela fait chapeau.", setOf("bateau", "gateau")),
    swapped("la", "pain", "lapin", setOf("pain", "sapin")),
    swapped("bas", "tôt", "bateau", setOf("gateau", "chapeau")),
    swapped("mou", "ton", "mouton"),
    swapped("chat", "peau", "chapeau", setOf("chat", "bateau", "gateau")),
)
