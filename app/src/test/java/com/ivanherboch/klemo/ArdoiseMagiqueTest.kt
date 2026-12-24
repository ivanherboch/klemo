package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.AlphabetContent
import com.ivanherboch.klemo.content.Ink
import com.ivanherboch.klemo.content.InkReader
import com.ivanherboch.klemo.content.LetterStrokes
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SlateReading
import com.ivanherboch.klemo.content.StrokePoint
import com.ivanherboch.klemo.content.guess
import com.ivanherboch.klemo.content.mirrored
import com.ivanherboch.klemo.content.nameToWrite
import com.ivanherboch.klemo.content.spelledLetters
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.feature.slate.SlateViewModel
import com.ivanherboch.klemo.feature.slate.nameRows
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

internal val SLATE_READER by lazy { InkReader(File("src/main/res/raw/ink_reader.bin").readBytes()) }

/** Un tracé d'essai : [sign] ce que son auteur a voulu écrire (« - » : ni lettre ni chiffre), [scores] ce qu'en dit le modèle d'origine. */
internal class InkSample(val sign: String, val scores: Map<Int, Float>, val ink: Ink)

/** Vraies écritures d'adultes que le modèle n'a jamais vues (UJI Pen Characters, CC BY 4.0), et dessins de Quick, Draw! (CC BY 4.0). */
internal val INK_SAMPLES by lazy {
    File("src/test/resources/ink_samples.txt").readLines().map { line ->
        val (sign, scores, strokes) = line.split('|')
        InkSample(
            sign,
            scores.split(' ').associate { it.split(':').let { (i, p) -> i.toInt() to p.toFloat() } },
            strokes.split(';').map { stroke -> stroke.split(' ').map { it.split(',').let { (x, y) -> StrokePoint(x.toFloat() / 1000, y.toFloat() / 1000) } } },
        )
    }
}

/** Les tracés du modèle, un peu de travers : [tilt] penche les traits, comme une petite main. */
internal fun handwritten(sign: String, tilt: Float = 0.06f): Ink = LetterStrokes.strokesFor(sign).mapIndexed { i, stroke ->
    stroke.map { StrokePoint(it.x + tilt * (it.y - 0.5f) * (if (i % 2 == 0) 1 else -1), it.y + tilt * (it.x - 0.5f)) }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ArdoiseMagiqueTest {
    private val dispatcher = StandardTestDispatcher()
    private val voice = S1RecordingVoice()
    private val profiles = S1FakeProfiles()

    @Before fun setUp() = Dispatchers.setMain(dispatcher)

    @After fun tearDown() = Dispatchers.resetMain()

    private fun letter(sign: String) = AlphabetContent.byLetter.getValue(sign)

    // ---- Le lecteur ----

    @Test
    fun theReaderSaysTheSameAsTheModelItComesFrom() {
        for (sample in INK_SAMPLES) {
            val scores = SLATE_READER.scores(sample.ink)
            assertEquals(1f, scores.sum(), 0.001f)
            for ((sign, score) in sample.scores) assertEquals("${sample.sign}, signe $sign", score, scores[sign], 0.02f)
        }
    }

    /** Des écritures d'adultes : les capitales à boucles, que l'école n'enseigne pas en maternelle, ont le droit de ne pas être lues. Se tromper est bien pire que se taire. */
    @Test
    fun realHandwritingIsReadAndRarelyMisread() {
        val written = INK_SAMPLES.filter { it.sign != "-" }
        val read = written.map { it.sign to SLATE_READER.guess(it.ink).reading }
        val right = read.count { (sign, reading) -> (reading as? SlateReading.Letter)?.letter?.letter == sign || (reading as? SlateReading.Digit)?.digit?.toString() == sign }
        val silent = read.count { (_, reading) -> reading is SlateReading.Unsure || reading is SlateReading.Drawing }
        assertTrue("Lus : $right sur ${written.size}", right >= written.size * 0.8)
        assertTrue("Mal lus : ${written.size - right - silent} sur ${written.size}", written.size - right - silent <= written.size * 0.04)
    }

    @Test
    fun aDrawingIsNotReadAsALetter() {
        val drawings = INK_SAMPLES.filter { it.sign == "-" }
        val fooled = drawings.count { SLATE_READER.guess(it.ink).reading.let { reading -> reading is SlateReading.Letter || reading is SlateReading.Digit } }
        assertTrue("$fooled dessins sur ${drawings.size}", fooled <= drawings.size * 0.1)
    }

    @Test
    fun everyLetterAndDigitLearntOnTheTracingSlateIsRead() {
        for (letter in AlphabetContent.letters) {
            val reading = SLATE_READER.guess(LetterStrokes.strokesFor(letter.letter)).reading
            assertEquals(letter.letter, SlateReading.Letter(letter), reading)
        }
        for (accented in listOf("é" to "e", "è" to "e", "ê" to "e", "ç" to "c")) {
            assertEquals(accented.first, SlateReading.Letter(letter(accented.second)), SLATE_READER.guess(LetterStrokes.strokesFor(accented.first), letter(accented.second)).reading)
        }
        for (digit in 1..9) assertEquals(SlateReading.Digit(digit), SLATE_READER.guess(LetterStrokes.strokesFor("$digit")).reading)
    }

    @Test
    fun writingSmallOrInACornerChangesNothing() {
        for (sign in listOf("a", "r", "s", "k")) {
            val small = handwritten(sign).map { stroke -> stroke.map { StrokePoint(0.7f + it.x * 0.2f, 0.9f + it.y * 0.2f) } }
            assertEquals(SlateReading.Letter(letter(sign)), SLATE_READER.guess(small).reading)
        }
    }

    @Test
    fun aFingerRestingBesideTheLetterIsIgnored() {
        val crumb = listOf(StrokePoint(0.95f, 0.95f), StrokePoint(0.96f, 0.96f))
        assertEquals(SlateReading.Letter(letter("a")), SLATE_READER.guess(handwritten("a") + listOf(crumb)).reading)
    }

    @Test
    fun aLetterTurnedAroundIsRecognizedAsSuch() {
        for (sign in listOf("n", "s", "k", "f", "e")) {
            val reading = SLATE_READER.guess(LetterStrokes.strokesFor(sign).mirrored(), expected = letter(sign)).reading
            assertEquals(sign, SlateReading.Letter(letter(sign), mirrored = true), reading)
        }
    }

    @Test
    fun aLetterThatMayStillGrowIsNotReadAtOnce() {
        for (sign in listOf("i", "l", "f", "p", "c", "o", "v")) assertTrue(sign, !SLATE_READER.guess(LetterStrokes.strokesFor(sign)).settled)
        for (sign in listOf("a", "e", "m", "r")) assertTrue(sign, SLATE_READER.guess(LetterStrokes.strokesFor(sign)).settled)
        assertTrue("La lettre attendue est lue tout de suite", SLATE_READER.guess(LetterStrokes.strokesFor("l"), letter("l")).settled)
    }

    // ---- Le prénom ----

    @Test
    fun theNameKeepsItsAccentsToCopyAndItsPlainLettersToRead() {
        assertEquals(listOf("z", "o", "é", "a", "n", "a", "ë"), nameToWrite("Zoé-Anaë").map { it.shown })
        assertEquals(listOf("z", "o", "e", "a", "n", "a", "e"), nameToWrite("Zoé-Anaë").map { it.letter.letter })
        assertEquals("Un accent décomposé compte pour une seule lettre", listOf("z", "o", "é"), nameToWrite("Zoe\u0301").map { it.shown })
        assertEquals("oedipe", nameToWrite("Œdipe").joinToString("") { it.shown })
        assertTrue(nameToWrite("李").isEmpty())
        assertEquals("Un prénom qui tient reste sur une ligne", listOf(7), nameRows(nameToWrite("Zoé-Anaë")).map { it.size })
        assertEquals("Un prénom composé se coupe au trait d'union", listOf(4, 8), nameRows(nameToWrite("Jean-Baptiste")).map { it.size })
        assertEquals(listOf(6, 6), nameRows(nameToWrite("Maximilienne")).map { it.size })
        assertEquals(listOf("l", "e", "o"), spelledLetters("Léo").map { it.letter })
    }

    private fun spoken() = voice.plays.map { it.first.spoken }

    private fun TestScope.slate(name: String = "Lina"): SlateViewModel {
        profiles.list.value = listOf(ChildProfile(1L, name, "avatar_renard", 1000L, unlockedUpToStep = 1))
        val vm = SlateViewModel(profiles, S1FakeSettings(), voice, background = dispatcher) { SLATE_READER }
        backgroundScope.launch { vm.state.collect {} }
        vm.open()
        advanceUntilIdle()
        voice.plays.clear()
        return vm
    }

    private fun TestScope.write(vm: SlateViewModel, ink: Ink) {
        vm.onWriting()
        vm.onPause(ink)
        advanceUntilIdle()
    }

    @Test
    fun openingInvitesToWriteAndNamesTheFirstLetter() = runTest {
        val vm = SlateViewModel(profiles, S1FakeSettings(), voice, background = dispatcher) { SLATE_READER }
        backgroundScope.launch { vm.state.collect {} }
        vm.open()
        advanceUntilIdle()
        assertEquals("L'ardoise magique ! Écris une lettre, et je la lis. Pour ton prénom, commence par la lettre aile !", spoken().single())
        assertEquals("l", vm.state.value.next?.shown)
    }

    @Test
    fun aThreeYearOldWritesFreelyWithoutHavingToCopyAName() = runTest {
        val settings = S1FakeSettings().apply { setSchoolLevel(1L, SchoolLevel.PETITE) }
        val vm = SlateViewModel(profiles, settings, voice, background = dispatcher) { SLATE_READER }
        backgroundScope.launch { vm.state.collect {} }
        vm.open()
        advanceUntilIdle()
        assertTrue(vm.state.value.name.isEmpty())
        assertEquals("L'ardoise magique ! Écris une lettre, et je la lis.", spoken().single())
    }

    @Test
    fun theNameIsWrittenLetterByLetterThenCelebrated() = runTest {
        val vm = slate()
        val inks = listOf("l", "i", "n", "a").map { handwritten(it) }
        for (ink in inks) write(vm, ink)
        assertTrue(vm.state.value.nameDone)
        assertNull("La lettre est rangée : la place revient au bouton « encore »", vm.state.value.read)
        assertEquals("Les cases gardent l'écriture de l'enfant", inks, vm.state.value.written)
        assertEquals(
            listOf("C'est la lettre aile !", "Maintenant, la lettre i !", "C'est la lettre i !", "Maintenant, la lettre ène !", "C'est la lettre ène !", "Maintenant, la lettre a !", "C'est la lettre a !", "Bravo ! Tu as écrit ton prénom : Lina !"),
            spoken(),
        )
        vm.restartName()
        advanceUntilIdle()
        assertTrue(vm.state.value.written.isEmpty())
    }

    @Test
    fun anotherLetterIsReadWithItsWordAndLeavesTheNameAlone() = runTest {
        val vm = slate()
        val page = vm.state.value.page
        write(vm, handwritten("r"))
        assertEquals("C'est la lettre r, comme dans robe !", spoken().single())
        assertEquals("L'ardoise est propre pour la suite", page + 1, vm.state.value.page)
        assertTrue(vm.state.value.written.isEmpty())
        write(vm, LetterStrokes.strokesFor("h"))
        assertEquals("C'est la lettre hache, comme dans l'herbe !", spoken().last())
        write(vm, LetterStrokes.strokesFor("4"))
        assertEquals("C'est le chiffre 4 !", spoken().last())
    }

    @Test
    fun aChildWhoStopsBetweenTwoStrokesIsNotInterrupted() = runTest {
        val vm = slate("Eva")
        val strokes = LetterStrokes.strokesFor("e")
        for (count in 1..strokes.size) {
            vm.onWriting()
            vm.onPause(strokes.take(count))
            if (count < strokes.size) testScheduler.advanceTimeBy(3_500L)
        }
        assertEquals("Ni I, ni L, ni F : Léo attend la fin", emptyList<String>(), spoken())
        advanceUntilIdle()
        assertEquals("C'est la lettre euh !", spoken().first())
    }

    @Test
    fun writingAgainWhileLeoReadsKeepsTheInk() = runTest {
        val vm = slate("Eva")
        val page = vm.state.value.page
        voice.holdsSpeech = true
        vm.onWriting()
        vm.onPause(LetterStrokes.strokesFor("r"))
        testScheduler.advanceTimeBy(4_500L)
        assertNotNull(vm.state.value.read)
        vm.onWriting()
        voice.speakingState.value = false
        advanceUntilIdle()
        assertNull(vm.state.value.read)
        assertEquals("La lettre n'était pas finie : elle reste", page, vm.state.value.page)
    }

    @Test
    fun aLetterTurnedAroundIsShownOnceThenAccepted() = runTest {
        val vm = slate("Nina")
        val turned = LetterStrokes.strokesFor("n").mirrored().map { stroke -> stroke.map { it.copy(x = it.x + 1f) } }
        write(vm, turned)
        assertEquals("C'est la lettre ène ! Mais elle regarde de l'autre côté. Regarde la mienne !", spoken().single())
        assertEquals("Léo montre la lettre", 1, vm.state.value.shows)
        assertTrue(vm.state.value.written.isEmpty())
        write(vm, turned)
        assertEquals("Jamais bloqué", 1, vm.state.value.written.size)
    }

    @Test
    fun aDrawingStaysOnTheSlate() = runTest {
        val vm = slate()
        val page = vm.state.value.page
        val sun = INK_SAMPLES.filter { it.sign == "-" }.first { SLATE_READER.guess(it.ink).reading == SlateReading.Drawing }
        write(vm, sun.ink)
        assertTrue(spoken().single().startsWith("C'est joli !"))
        assertEquals(page, vm.state.value.page)
        assertEquals(SlateReading.Drawing, vm.state.value.read)
    }

    @Test
    fun leoNeverSaysThatAChildIsWrong() = runTest {
        val vm = slate("Zoé")
        for (sample in INK_SAMPLES.take(40)) write(vm, sample.ink)
        for (phrase in spoken()) for (word in listOf("faux", "non", "erreur", "raté", "mal ")) assertTrue(phrase, word !in phrase.lowercase())
    }

    @Test
    fun touchingLeoReadsWhatIsWrittenOrShowsTheNextLetter() = runTest {
        val vm = slate()
        vm.ask(emptyList())
        advanceUntilIdle()
        assertEquals("Pour ton prénom, écris la lettre aile. Ou une autre lettre, et je la lis !", spoken().last())
        assertEquals(1, vm.state.value.shows)
        vm.ask(LetterStrokes.strokesFor("i"))
        advanceUntilIdle()
        assertEquals("C'est la lettre i, comme dans île !", spoken().last())
    }

    @Test
    fun aDotIsNotAnAnswer() = runTest {
        val vm = slate()
        write(vm, listOf(listOf(StrokePoint(0.5f, 0.5f))))
        assertEquals(emptyList<String>(), spoken())
    }

    @Test
    fun aNameInAnotherAlphabetLeavesTheSlateFree() = runTest {
        val vm = slate("李")
        assertTrue(vm.state.value.name.isEmpty())
        assertTrue("Rien à fêter", !vm.state.value.nameDone)
        write(vm, LetterStrokes.strokesFor("m"))
        assertEquals("C'est la lettre aime, comme dans maison !", spoken().single())
    }
}
