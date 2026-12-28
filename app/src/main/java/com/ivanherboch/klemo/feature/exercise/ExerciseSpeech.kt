package com.ivanherboch.klemo.feature.exercise

import com.ivanherboch.klemo.content.AlphabetContent
import com.ivanherboch.klemo.content.Board
import com.ivanherboch.klemo.content.Countable
import com.ivanherboch.klemo.content.Exercise
import com.ivanherboch.klemo.content.ExerciseSessionState
import com.ivanherboch.klemo.content.Noise
import com.ivanherboch.klemo.content.OralWords
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.Ride
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.Skill
import com.ivanherboch.klemo.content.SlateReading
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.content.capitalized
import com.ivanherboch.klemo.content.numberWord
import com.ivanherboch.klemo.content.spoken
import com.ivanherboch.klemo.content.syllableAmount
import com.ivanherboch.klemo.voice.SpeechSequence

/** Ce qui suit « Touche » ou « Trace » : « la lettre » aime, « le son » ou, et rien devant « deux aile ». */
private fun naming(graphemeId: String): String {
    val def = Progression.graphemeById.getValue(graphemeId)
    return when {
        def.isSingleLetter || (graphemeId in AlphabetContent.spelled && def.display.length == 1) -> " la lettre"
        graphemeId in AlphabetContent.spelled -> ""
        else -> " le son"
    }
}

/**
 * Consigne complète d'un exercice. Une relance ([reminder]) va droit à la question, sans renommer toutes les images.
 * [skipTour] : l'enfant connaît déjà ces images ; Léo pose sa question sans les renommer. [page] : celle où l'album est ouvert.
 */
internal suspend fun SpeechSequence.sayPrompt(
    ex: Exercise,
    reminder: Boolean,
    onHighlight: (String?) -> Unit,
    onSyllable: (Int?) -> Unit,
    onShow: () -> Unit = {},
    page: Int = 0,
    skipTour: Boolean = reminder,
) {
    when (ex) {
        is Exercise.LetterListenChoose -> {
            say("Touche" + naming(ex.graphemeId))
            sayName(ex.graphemeId)
        }
        is Exercise.LetterPictureMatch -> {
            // La question vient en dernier : c'est elle que l'enfant doit garder en tête.
            if (!skipTour) tourPictures(ex.choiceWordIds, onHighlight)
            val reference = ex.referenceWordId?.let(WordCatalog.byId::getValue)
            if (reference != null) {
                say(if (ex.isInitial) "Touche l'image qui commence comme ${reference.spoken}" else "Écoute le début de ${reference.spoken}. Dans quelle image est-ce que tu entends le même son ?")
            } else {
                say(if (ex.isInitial) "Touche l'image qui commence par" else "Touche l'image où tu entends")
                saySound(ex.graphemeId)
            }
        }
        is Exercise.LetterTrace -> {
            if (ex.graphemeId == Progression.SILENT_H) {
                say("Trace la lettre muette, hache !")
                return
            }
            say("Trace" + naming(ex.graphemeId))
            sayName(ex.graphemeId)
        }
        // La syllabe se découvre en glissant : la dire avant, ce serait lire à la place de l'enfant.
        is Exercise.SyllableSlideBlend -> say(if (ex.syllable.pieces[0].text.length > 1) "Fais glisser les lettres orange, et lis la syllabe !" else "Fais glisser la lettre orange, et lis la syllabe !")
        is Exercise.SyllableListenChoose -> {
            say("Touche")
            saySyllable(ex.target)
        }
        is Exercise.SyllableBuild -> {
            say("Touche les lettres pour fabriquer")
            saySyllable(ex.target)
        }
        is Exercise.WordBuildSyllables -> {
            say("Touche les morceaux pour fabriquer")
            sayBareWord(ex.wordId)
        }
        // Seul, l'enfant déchiffre : on ne lit jamais le mot avant lui. À deux, Léo dit les syllabes et l'enfant les réunit.
        is Exercise.WordMatchPicture -> if (ex.readAloud) {
            readSyllables(WordCatalog.byId.getValue(ex.wordId), onSyllable)
            say("Touche la bonne image !")
        } else {
            say("Lis le mot, puis touche la bonne image !")
        }
        is Exercise.WordListenChoose -> {
            say("Touche le mot")
            sayBareWord(ex.wordId)
        }
        is Exercise.WordOddOneOut -> {
            if (!skipTour) tourPictures(ex.choiceWordIds, onHighlight)
            if (!reminder) say("Deux mots commencent pareil.")
            say("Touche l'image qui ne commence pas pareil !")
        }
        // Léo montre d'abord, l'enfant refait ensuite.
        is Exercise.SyllableDrum -> {
            sayBareWord(ex.wordId)
            sayOralSyllables(ex.wordId, onSyllable)
            say("À toi ! Tape les syllabes sur le tambour.")
        }
        is Exercise.SyllableCount -> say("Combien de syllabes dans ${WordCatalog.byId.getValue(ex.wordId).spoken} ?")
        is Exercise.RobotWord -> {
            if (!skipTour) tourPictures(ex.choiceWordIds, onHighlight)
            if (!reminder) say("Écoute, je parle comme un robot :")
            sayOralSyllables(ex.wordId)
            say("Touche la bonne image !")
        }
        is Exercise.PickCard -> {
            if (!skipTour) tourCards(ex.names, onHighlight)
            ex.reference?.let {
                say("Écoute d'abord ce son.")
                playNoise(it)
            }
            ex.noise?.let { hearNoise(it) }
            say(ex.question)
        }
        is Exercise.Look -> {
            if (!reminder) {
                tourCards(ex.names, onHighlight, ex.noises)
                say(ex.moral)
            }
            say("Touche la flèche verte pour jouer !")
        }
        is Exercise.Recite -> say("${reciting(ex)} Touche le train !")
        is Exercise.DigitTrace -> say("Trace le chiffre ${numberWord(ex.digit)} !")
        is Exercise.LineTrace -> say("Trace ${ex.line.spoken}, ${ex.line.like} !")
        // Une relance vient d'un enfant qui hésite : Léo écrit devant lui.
        is Exercise.WriteSign -> if (ex.shown || reminder) sayShowing(ex, onShow) else say(ex.question)
        is Exercise.Arrange -> {
            say(ex.question)
            if (ex.board is Board.Plate && !reminder) say("Touche les ${ex.board.thing.many}.")
        }
        is Exercise.TouchLeo -> say("${ex.part.asked} Montre-moi !")
        is Exercise.Album -> {
            if (page == 0 && !reminder) say("Écoute mon histoire : ${ex.book.title}")
            sayPage(ex, page)
        }
    }
}

/** Léo raconte la page [page] ; à la première, il dit comment la tourner ; à la dernière, l'histoire passe à l'enfant et à l'adulte. */
internal suspend fun SpeechSequence.sayPage(ex: Exercise.Album, page: Int) {
    say(ex.book.told[page])
    if (page == 0) say("Touche la flèche verte pour tourner la page !")
    if (page == ex.book.told.lastIndex) say("Et maintenant, raconte cette histoire à un grand !")
}

private suspend fun SpeechSequence.hearNoise(noise: Noise) {
    say("Écoute bien !")
    playNoise(noise)
}

/** La pièce [piece] n'allait pas sur [spot] : Léo dit ce qu'il voit, puis ce qu'il faut chercher. Jamais « non », jamais « faux ». */
internal suspend fun SpeechSequence.sayMisplaced(ex: Exercise.Arrange, piece: Int, spot: Int) {
    ex.board.wrongSpot(spot).takeIf { it.isNotEmpty() }?.let { say(it) }
    ex.pieces[piece].sought.takeIf { it.isNotEmpty() }?.let { say(it) }
}

/** Léo écrit sous les yeux de l'enfant, puis lui passe la craie. [follow] : son tracé reste, il suffit de repasser dessus. */
private suspend fun SpeechSequence.sayShowing(ex: Exercise.WriteSign, onShow: () -> Unit, follow: Boolean = false) {
    say(ex.showing)
    onShow()
    say(if (follow) "Repasse dessus avec ton doigt !" else "À toi !")
}

/** Léo n'a pas lu ce qu'il attendait : il dit ce qu'il a vu, sans jamais dire « faux », et remontre. [onShow] : l'ardoise s'efface et Léo écrit. */
internal suspend fun SpeechSequence.sayMissed(ex: Exercise.WriteSign, reading: SlateReading, follow: Boolean, onShow: () -> Unit) {
    val seen = reading as? SlateReading.Sign
    when {
        seen == null -> say("Je n'arrive pas à bien voir.")
        seen.mirrored && seen.sign == ex.sign -> say("C'est bien ${ex.sign.spoken}, mais de l'autre côté !")
        else -> say("Je vois ${seen.sign.spoken}.")
    }
    sayShowing(ex, onShow, follow)
}

/** Après plusieurs essais, on passe à la suite : l'essai compte, et rien n'est jugé. */
internal suspend fun SpeechSequence.sayGoodTry() = say("Merci, tu as bien essayé ! On recommencera un autre jour.")

private val Exercise.Recite.isCountdown: Boolean get() = marks.mapNotNull { it.toIntOrNull() }.let { it.size > 1 && it.first() > it.last() }

/** « de deux en deux, » quand la comptine saute des nombres. */
private val Exercise.Recite.stride: String
    get() {
        val numbers = marks.mapNotNull { it.toIntOrNull() }
        val step = if (numbers.size < 2) 1 else numbers[1] - numbers[0]
        return if (step <= 1) "" else "de ${numberWord(step)} en ${numberWord(step)}, "
    }

private fun reciting(ex: Exercise.Recite): String = when (ex.recited) {
    Skill.WEEK -> "Dis avec moi les jours de la semaine."
    Skill.MONTHS -> "Dis avec moi les mois de l'année."
    else -> if (ex.isCountdown) "On compte à l'envers, de ${ex.items.first()} à ${ex.items.last()}." else "Compte avec moi, ${ex.stride}de ${ex.items.first()} à ${ex.items.last()}."
}

/** Ce que Léo dit quand le train est complet, après le dernier wagon. */
private fun recited(ex: Exercise.Recite): String = when (ex.recited) {
    Skill.WEEK -> "Et la semaine recommence !"
    Skill.MONTHS -> "Et l'année recommence !"
    else -> when {
        !ex.isCountdown -> "Bravo, tu as compté jusqu'à ${ex.items.last()} !"
        ex.marks.last() == "1" -> "Zéro ! Décollage !"
        else -> "Bravo, tu as compté à l'envers jusqu'à ${ex.items.last()} !"
    }
}

/** Le mot tel qu'il est écrit, sans son article. */
private suspend fun SpeechSequence.sayBareWord(wordId: String) {
    WordCatalog.byId[wordId]?.let { say(it.spoken) }
}

/**
 * 1re erreur : Léo dit ce que l'enfant a touché ([wrongId]), puis redonne juste ce qu'il faut réécouter. Jamais « non », jamais « faux ».
 * [onHighlight] : la carte dont il parle.
 */
internal suspend fun SpeechSequence.sayTryAgain(ex: Exercise, wrongId: String? = null, onSyllable: (Int?) -> Unit = {}, onHighlight: (String?) -> Unit = {}) {
    if (ex is Exercise.SyllableDrum) {
        say("Écoute bien !")
        sayOralSyllables(ex.wordId, onSyllable)
        say("À toi !")
        return
    }
    val seen = wrongId?.let(ex::seenAt)
    if (seen != null) {
        onHighlight(wrongId)
        say(seen)
        finish()
        onHighlight(null)
    }
    val again = if (seen == null) "Essaie encore !" else "On cherche encore !"
    if (ex !is Exercise.WordMatchPicture || ex.readAloud) {
        say(again)
        sayCue(ex)
        return
    }
    val word = WordCatalog.byId[ex.wordId]
    if (word != null && word.syllables.size >= 2) {
        say("$again Écoute le début :")
        sayWordTile(word.id, word.syllables.first())
        say("Touche les syllabes pour écouter la suite !")
    } else {
        say("$again Regarde bien les lettres.")
    }
}

/** Léo regarde l'assiette que l'enfant lui donne, ou ce qu'il a caché : il dit combien il y en a, ou, si l'enfant s'y reprend, il les compte avec lui ([slowly]). */
internal suspend fun SpeechSequence.sayHowMany(thing: Countable, given: Int, slowly: Boolean) {
    for (count in (if (slowly) 1 else given)..given) say(thing.amount(count))
}

/** 2e erreur : l'enfant comprend pourquoi un choix vient de disparaître. */
internal suspend fun SpeechSequence.sayFewerChoices(ex: Exercise) {
    when {
        ex is Exercise.WordMatchPicture && !ex.readAloud -> say("J'enlève une image. Touche chaque syllabe pour t'aider !")
        ex is Exercise.TouchLeo -> {
            say("Je t'aide : regarde les ronds.")
            sayCue(ex)
        }
        else -> {
            say("J'enlève un piège. Essaie encore !")
            sayCue(ex)
        }
    }
}

/** 3e erreur : Léo montre et dit la réponse. */
internal suspend fun SpeechSequence.sayAnswer(ex: Exercise, onSyllable: (Int?) -> Unit = {}) {
    say(if (ex is Exercise.SyllableDrum) "Écoute bien !" else "Regarde la bonne réponse !")
    when (ex) {
        is Exercise.LetterListenChoose -> sayName(ex.graphemeId)
        is Exercise.LetterPictureMatch -> sayWord(ex.correctWordId)
        is Exercise.SyllableListenChoose -> saySyllable(ex.target)
        is Exercise.SyllableBuild -> saySyllable(ex.target)
        is Exercise.WordBuildSyllables -> sayWord(ex.wordId)
        is Exercise.WordMatchPicture -> sayWord(ex.wordId)
        is Exercise.WordListenChoose -> sayBareWord(ex.wordId)
        is Exercise.WordOddOneOut -> sayWord(ex.oddWordId)
        is Exercise.SyllableCount -> {
            sayOralSyllables(ex.wordId)
            say("${syllableAmount(ex.wordId).capitalized()} !")
        }
        is Exercise.SyllableDrum -> {
            sayOralSyllables(ex.wordId, onSyllable)
            sayCounted(ex)
        }
        is Exercise.RobotWord -> sayBareWord(ex.wordId)
        is Exercise.PickCard -> say(ex.answer)
        is Exercise.TouchLeo -> say("${ex.part.shown}.")
        is Exercise.Arrange -> if (ex.board is Board.Plate) sayHowMany(ex.board.thing, ex.board.count, slowly = true) else say(ex.answer)
        is Exercise.LineTrace, is Exercise.LetterTrace, is Exercise.DigitTrace, is Exercise.SyllableSlideBlend,
        is Exercise.WriteSign, is Exercise.Recite, is Exercise.Look, is Exercise.Album,
        -> Unit
    }
}

/** Réussite : félicite puis redit ce qui vient d'être lu. [praise] n'est demandé que s'il est vraiment dit. */
internal suspend fun SpeechSequence.sayCorrect(ex: Exercise, praise: () -> String) {
    if (ex.targetWordId == WordCatalog.KLEMO_ID) {
        say("Incroyable ! Tu viens de lire Clémo, le nom de ton jeu !")
        return
    }
    if (ex is Exercise.SyllableSlideBlend) saySyllable(ex.syllable)
    if (ex is Exercise.SyllableDrum) {
        sayCounted(ex)
        return
    }
    if (ex is Exercise.Recite) {
        say(ex.items.last())
        say(recited(ex))
        return
    }
    if (ex is Exercise.Arrange && ex.board is Board.Plate) {
        say(ex.answer)
        return
    }
    say(praise())
    when (ex) {
        is Exercise.LetterListenChoose -> if (ex.withSound) sayHeard(ex.graphemeId)
        is Exercise.LetterTrace -> if (ex.withSound) sayHeard(ex.graphemeId)
        is Exercise.WordMatchPicture -> sayWord(ex.wordId)
        is Exercise.WordListenChoose -> sayWord(ex.wordId)
        is Exercise.WordBuildSyllables -> sayWord(ex.wordId)
        is Exercise.LetterPictureMatch -> sayWord(ex.correctWordId)
        is Exercise.WordOddOneOut -> sayWord(ex.oddWordId)
        is Exercise.SyllableCount -> say("${syllableAmount(ex.wordId).capitalized()} !")
        is Exercise.RobotWord -> sayBareWord(ex.wordId)
        is Exercise.PickCard -> say(ex.answer)
        is Exercise.DigitTrace -> say("C'est le chiffre ${numberWord(ex.digit)}.")
        is Exercise.LineTrace -> say("Tu as tracé ${ex.line.spoken}.")
        is Exercise.WriteSign -> say(ex.answer)
        is Exercise.Arrange -> {
            // Le train siffle avant de partir, et le bus démarre.
            if (ex.board is Board.Ranks || (ex.board as? Board.Wagon)?.ride == Ride.TRAIN) playNoise(Noise.TRAIN)
            if ((ex.board as? Board.Wagon)?.ride == Ride.BUS) playNoise(Noise.CAR)
            say(ex.answer)
        }
        // Le corps s'apprend sur soi : l'écran renvoie l'enfant à lui-même.
        is Exercise.TouchLeo -> say("${ex.part.shown}." + ex.part.yours?.let { " Et toi, montre $it !" }.orEmpty())
        else -> Unit
    }
}

/** Chaque syllabe a eu son coup : le mot entier, puis leur nombre. */
private suspend fun SpeechSequence.sayCounted(ex: Exercise.SyllableDrum) {
    sayBareWord(ex.wordId)
    say("${syllableAmount(ex.wordId).capitalized()} !")
}

/** Le son d'une lettre seule ; « ou » ou « ch » s'entendent déjà dans les mots de leurs jeux. */
private suspend fun SpeechSequence.sayHeard(graphemeId: String) {
    AlphabetContent.byLetter[graphemeId]?.let { say(it.heard) }
}

/** Rappel court de ce qu'il faut chercher, sans la consigne. */
private suspend fun SpeechSequence.sayCue(ex: Exercise) {
    when (ex) {
        is Exercise.LetterListenChoose -> sayName(ex.graphemeId)
        is Exercise.LetterPictureMatch -> {
            val reference = ex.referenceWordId?.let(WordCatalog.byId::getValue)
            if (reference != null) say("Comme ${if (ex.isInitial) "" else "au début de "}${reference.spoken}") else saySound(ex.graphemeId)
        }
        is Exercise.LetterTrace -> sayName(ex.graphemeId)
        is Exercise.SyllableSlideBlend -> saySyllable(ex.syllable)
        is Exercise.SyllableListenChoose -> saySyllable(ex.target)
        is Exercise.SyllableBuild -> saySyllable(ex.target)
        is Exercise.WordBuildSyllables -> sayBareWord(ex.wordId)
        is Exercise.WordListenChoose -> sayBareWord(ex.wordId)
        // Léo a déjà dit les syllabes : il les réunit pour l'enfant qui n'y est pas arrivé.
        is Exercise.WordMatchPicture -> if (ex.readAloud) sayWord(ex.wordId) else say("Lis doucement chaque syllabe.")
        is Exercise.WordOddOneOut -> say("Cherche celui qui ne commence pas pareil.")
        is Exercise.SyllableDrum, is Exercise.SyllableCount, is Exercise.RobotWord -> ex.targetWordId?.let { sayOralSyllables(it) }
        is Exercise.PickCard -> {
            ex.reference?.let { playNoise(it) }
            ex.noise?.let { playNoise(it) }
            say(ex.question)
        }
        is Exercise.DigitTrace -> say(numberWord(ex.digit))
        is Exercise.LineTrace -> say(ex.line.spoken)
        is Exercise.WriteSign -> say(ex.question)
        is Exercise.Look, is Exercise.Recite, is Exercise.Album -> Unit
        is Exercise.Arrange -> say(ex.question)
        is Exercise.TouchLeo -> say(ex.part.asked)
    }
}

/**
 * Phrase de fin de séance : le nom du jeu d'abord, puis ce que la séance a travaillé.
 * En maternelle, la séance s'arrête là : Léo dit au revoir au lieu de proposer la suite. Quand le temps de jeu est passé, il le dit aussi.
 */
internal fun celebrationPhrase(session: ExerciseSessionState, level: SchoolLevel): String {
    val bravo = listOfNotNull(bravoPhrase(session), afterScreen(session, level).takeUnless { session.isLast }).joinToString(" ")
    return when {
        session.isLast -> "$bravo $LAST_GAME"
        !session.canGoOn(level) -> "$bravo À bientôt !"
        session.lesson != null && !session.celebratedKlemo -> "$bravo $NEXT_LESSON"
        else -> bravo
    }
}

/** L'écran s'arrête là : en maternelle, Léo renvoie l'enfant aux vraies choses et aux vraies personnes. Au CP, seulement à la feuille. */
private fun afterScreen(session: ExerciseSessionState, level: SchoolLevel): String? = when {
    session.mode == SessionMode.WRITING -> ON_PAPER
    !level.isNursery -> null
    session.mode == SessionMode.EARS -> "Maintenant, écoute les bruits autour de toi !"
    session.mode == SessionMode.NUMBERS -> "Maintenant, compte tes doigts avec un grand !"
    session.mode == SessionMode.TOYS -> "Maintenant, joue avec tes vrais jouets !"
    else -> "Maintenant, raconte ton jeu à un grand !"
}

private fun bravoPhrase(session: ExerciseSessionState): String = when {
    session.celebratedKlemo -> "Bravo ! Tu sais lire Clémo, et tu as terminé ta séance !"
    session.lesson?.mode == SessionMode.SYLLABLES -> "Bravo ! Tu connais de nouvelles syllabes !"
    session.lesson?.mode == SessionMode.WORDS -> "Bravo ! Tu connais de nouveaux mots !"
    session.mode == SessionMode.EARS -> "Bravo ! Tu as de bonnes oreilles !"
    session.mode == SessionMode.NUMBERS -> "Bravo ! Tu connais bien les nombres et les formes !"
    session.mode == SessionMode.DISCOVER -> "Bravo ! Tu connais plein de choses !"
    session.mode == SessionMode.WRITING -> "Bravo ! Tu as bien écrit et bien dessiné !"
    session.mode == SessionMode.TOYS -> "Bravo ! Tu as de bonnes mains !"
    else -> "Bravo ! Tu as terminé ta séance !"
}

private const val LAST_GAME = "C'était le dernier jeu : j'ai sommeil ! Touche la maison."

/** La flèche verte qui donne l'assiette à Léo. */
internal const val WHEN_DONE = "Quand tu as fini, touche la flèche verte !"

/** « Le crayon et la feuille » restent le vrai travail : l'écran y prépare, il ne les remplace pas. */
private const val ON_PAPER = "Maintenant, essaie sur une feuille, avec un crayon !"
private const val NEXT_LESSON = "Pour continuer, touche la flèche verte !"
