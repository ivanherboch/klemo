package com.ivanherboch.klemo.content

/**
 * Jeux de sons où l'on compare des mots entiers : même première syllabe, rime, syllabe enlevée ou changée, son caché dans un mot.
 * Léo nomme toujours les images avant la question : c'est le mot qu'il faut écouter, pas celui que l'enfant devine.
 */
internal class SoundGames(private val setup: GameSetup) {
    private val rng = setup.rng
    private val changes = setup.deck(SYLLABLE_CHANGES)
    private val heardIn = HEARD_IN.keys.toList()

    /** Le jour de la leçon, on ne cherche que parmi les trois instruments qu'on vient d'entendre. */
    private val noises = if (setup.skills.isKnown(Skill.HEAR_NOISE)) Noise.entries else Noise.INSTRUMENTS
    private val heard = setup.deck(noises)

    /** « Reconnaître les sons du quotidien » : un bruit, et des images dont aucune ne sonne presque pareil. */
    fun noise(id: String): Exercise {
        val right = heard.next()
        val wrong = noises.filterNot(right::soundsLike).shuffled(rng)
        return setup.pick(id, Skill.HEAR_NOISE, "Qu'est-ce qui fait ce bruit ?", "${right.told}.", right, wrong, stage = Face.NoiseBox, name = Noise::spoken) { it.face }.copy(noise = right)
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
        val wrong = OralWords.all.filter { it != change.from && it != change.right && it !in change.alsoClose }.shuffled(rng)
        return setup.photos(id, Skill.CHANGE_SYLLABLES, change.question, change.answer, change.right, wrong, stage = Face.Photo(change.from))
    }

    /** Une voyelle que l'on entend au milieu ou à la fin d'un mot, parmi les lettres [worked] de l'enfant. */
    fun hearSound(id: String, worked: List<String>): Exercise {
        val graphemeId = heardIn.filter { it in worked }.ifEmpty { heardIn }.random(rng)
        val sound = Progression.graphemeById.getValue(graphemeId).soundId
        val right = HEARD_IN.getValue(graphemeId).random(rng)
        val wrong = HEARD_IN.values.flatten().distinct().filter { sound !in StepContent.wordSoundIds(it) }.shuffled(rng).take(setup.cards(Skill.HEAR_SOUND) - 1)
        return Exercise.LetterPictureMatch(id, graphemeId, isInitial = false, right, (wrong + right).shuffled(rng))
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
    "ou" to listOf("chou", "cou"),
)

private val NASAL = setOf("in", "on", "an")

/** Voyelle et mots où on l'entend bien, ailleurs qu'au début. */
internal val HEARD_IN: Map<String, List<String>> = mapOf(
    "a" to listOf("chat", "papa", "lama", "sac"),
    "i" to listOf("lit", "taxi", "kiwi", "papi"),
    "o" to listOf("moto", "velo", "bateau", "chapeau"),
    "u" to listOf("jus", "mur", "bus", "fusee"),
    "é" to listOf("bebe", "canape", "nez", "fusee"),
    "ou" to listOf("mouton", "chou", "cou", "roue"),
)

/** Une syllabe enlevée, ajoutée ou changée, qui donne un autre mot connu. [alsoClose] : mots qui troubleraient la réponse. */
internal class SyllableChange(val from: String, val question: String, val right: String, val answer: String, val alsoClose: Set<String> = emptySet())

private fun removed(from: String, syllable: String, right: String, close: Set<String> = emptySet()) =
    SyllableChange(from, "Dans ${spoken(from)}, j'enlève « $syllable ». Quel mot reste-t-il ?", right, "${spoken(from).capitalized()} sans « $syllable », cela fait ${spoken(right)}.", close)

private fun changed(from: String, old: String, new: String, right: String, close: Set<String> = emptySet()) =
    SyllableChange(from, "Dans ${spoken(from)}, je change « $old » en « $new ». Quel mot est-ce que j'obtiens ?", right, "Avec « $new » à la place de « $old », ${spoken(from)} devient ${spoken(right)}.", close)

internal val SYLLABLE_CHANGES: List<SyllableChange> = listOf(
    removed("lapin", "la", "pain", setOf("sapin")),
    removed("sapin", "sa", "pain", setOf("lapin")),
    removed("chapeau", "peau", "chat"),
    changed("lapin", "la", "sa", "sapin", setOf("pain")),
    changed("sapin", "sa", "la", "lapin", setOf("pain")),
    changed("bateau", "bas", "gâ", "gateau", setOf("chapeau")),
    changed("gateau", "gâ", "bas", "bateau", setOf("chapeau")),
    changed("papa", "pas", "pie", "papi"),
    SyllableChange("chat", "Après chat, j'ajoute « peau ». Quel mot est-ce que j'obtiens ?", "chapeau", "Chat, et « peau », cela fait chapeau.", setOf("bateau", "gateau")),
    SyllableChange("pain", "Avant pain, j'ajoute « la ». Quel mot est-ce que j'obtiens ?", "lapin", "« La », et pain, cela fait lapin.", setOf("sapin")),
)
