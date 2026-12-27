package com.ivanherboch.klemo

import com.ivanherboch.klemo.content.AlphabetContent
import com.ivanherboch.klemo.content.CursiveStrokes
import com.ivanherboch.klemo.content.Form
import com.ivanherboch.klemo.content.Ink
import com.ivanherboch.klemo.content.InkReader
import com.ivanherboch.klemo.content.InkSign
import com.ivanherboch.klemo.content.LetterStrokes
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SlateReading
import com.ivanherboch.klemo.content.StrokePoint
import com.ivanherboch.klemo.content.guess
import com.ivanherboch.klemo.content.mirrored
import com.ivanherboch.klemo.content.model
import com.ivanherboch.klemo.content.nameToWrite
import com.ivanherboch.klemo.content.spelledLetters
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.feature.slate.PatientReader
import com.ivanherboch.klemo.feature.slate.SlateViewModel
import com.ivanherboch.klemo.feature.slate.nameRows
import java.io.File
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.math.cos
import kotlin.math.sin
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

internal val SLATE_READER by lazy { InkReader(File("src/main/res/raw/ink_reader.bin").readBytes()) }

/** Le même lecteur, sur l'horloge du test. */
internal val SLATE = PatientReader(EmptyCoroutineContext) { SLATE_READER }

/** « a », « 4 » ou « □ » : ce que l'on écrit sur l'ardoise. */
internal fun inkSign(text: String): InkSign = Form.entries.firstOrNull { it.sign == text }?.let(InkSign::Shape)
    ?: text.toIntOrNull()?.let(InkSign::Digit)
    ?: InkSign.Letter(AlphabetContent.byLetter.getValue(text.lowercase()))

internal fun seen(text: String, mirrored: Boolean = false, twin: String? = null) = SlateReading.Sign(inkSign(text), mirrored, twin?.let(::inkSign))

/**
 * Un tracé d'essai : [sign] ce que son auteur a voulu écrire (« A » en capitale, « a » en minuscule, « - » : ni lettre, ni chiffre, ni forme),
 * [scores] ce qu'en dit le modèle d'origine.
 */
internal class InkSample(val sign: String, val scores: Map<Int, Float>, val ink: Ink) {
    /** Léo a nommé le bon signe, seul ou avec celui qui lui ressemble ; un carré ou un rectangle se valent ici. */
    fun isReadBy(reading: SlateReading): Boolean = reading is SlateReading.Sign && !reading.mirrored && listOfNotNull(reading.sign, reading.twin).any {
        it == inkSign(sign) || (sign == Form.SQUARE.sign && it == InkSign.Shape(Form.RECTANGLE))
    }
}

/** Vraies écritures d'adultes que le modèle n'a jamais vues (UJI Pen Characters et Pen-Based Digits, CC BY 4.0), et dessins de Quick, Draw! (CC BY 4.0). */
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

/** Des signes que l'on trace pareil dans au moins une des écritures de l'école. */
private val SAME_IN_SOME_WRITING = listOf("il1", "s5", "z2", "g9q", "b6", "o○", "□▭", "uv", "17", "nh", "aq", "ft", "vy", "gy", "vr", "nm", "ec", "nu")

/** Les tracés du modèle, un peu de travers : [tilt] penche les traits, comme une petite main. */
internal fun handwritten(sign: String, tilt: Float = 0.06f): Ink = LetterStrokes.strokesFor(sign).mapIndexed { i, stroke ->
    stroke.map { StrokePoint(it.x + tilt * (it.y - 0.5f) * (if (i % 2 == 0) 1 else -1), it.y + tilt * (it.x - 0.5f)) }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ArdoiseMagiqueTest {
    private val dispatcher = StandardTestDispatcher()
    private val voice = FakeVoice()
    private val profiles = FakeProfiles()

    @Before fun setUp() = Dispatchers.setMain(dispatcher)

    @After fun tearDown() = Dispatchers.resetMain()

    // ---- Le lecteur ----

    @Test
    fun theReaderSaysTheSameAsTheModelItComesFrom() {
        for (sample in INK_SAMPLES) {
            val scores = SLATE_READER.scores(sample.ink)
            assertEquals(1f, scores.sum(), 0.001f)
            for ((sign, score) in sample.scores) assertEquals("${sample.sign}, signe $sign", score, scores[sign], 0.02f)
        }
    }

    private fun List<InkSample>.check(what: String, read: Double, wrong: Double, helped: Boolean = false) {
        val readings = associateWith { SLATE_READER.guess(it.ink, if (helped) inkSign(it.sign) else null).reading }
        val right = readings.count { (sample, reading) -> sample.isReadBy(reading) }
        val silent = readings.values.count { it !is SlateReading.Sign }
        assertTrue("$what, lus : $right sur $size", right >= size * read)
        assertTrue("$what, mal lus : ${size - right - silent} sur $size", size - right - silent <= size * wrong)
    }

    /** Se tromper est bien pire que se taire. */
    @Test
    fun realHandwritingIsReadInAnyWritingAndRarelyMisread() {
        val written = INK_SAMPLES.filter { it.sign != "-" }
        written.filter { it.sign[0].isUpperCase() }.check("Capitales", read = 0.85, wrong = 0.08)
        written.filter { it.sign[0].isLowerCase() }.check("Minuscules", read = 0.80, wrong = 0.10)
        written.filter { it.sign[0].isDigit() }.check("Chiffres", read = 0.85, wrong = 0.12)
        written.filter { sample -> Form.entries.any { it.sign == sample.sign } }.check("Formes", read = 0.85, wrong = 0.05)
    }

    /** Dans un exercice, Léo sait ce qu'il cherche : il est bien plus indulgent, sans accepter n'importe quoi. */
    @Test
    fun whatIsAskedIsRecognizedEvenWhenClumsy() {
        val written = INK_SAMPLES.filter { it.sign != "-" }
        written.check("Attendus", read = 0.95, wrong = 0.02, helped = true)
        val asked = (AlphabetContent.letters.map { it.letter } + (1..9).map { "$it" } + Form.entries.map { it.sign }).map(::inkSign)
        // Chaque tracé est présenté à la place de deux autres signes, à tour de rôle.
        val wrong = written.flatMapIndexed { i, sample ->
            val twins = SAME_IN_SOME_WRITING.filter { sample.sign.lowercase() in it }.joinToString("") + sample.sign.lowercase()
            List(2) { asked[(i * 2 + it) % asked.size] }.filter { it.model !in twins }.map { it to sample.ink }
        }
        val fooled = wrong.count { (ask, ink) -> (SLATE_READER.guess(ink, ask).reading as? SlateReading.Sign)?.let { it.sign == ask && !it.mirrored } == true }
        assertTrue("$fooled signes acceptés pour un autre, sur ${wrong.size}", fooled <= wrong.size * 0.03)
    }

    @Test
    fun aDrawingIsNotReadAsALetter() {
        val drawings = INK_SAMPLES.filter { it.sign == "-" }
        val fooled = drawings.count { SLATE_READER.guess(it.ink).reading is SlateReading.Sign }
        assertTrue("$fooled dessins sur ${drawings.size}", fooled <= drawings.size * 0.1)
    }

    @Test
    fun everythingLeoShowsIsRead() {
        for (letter in AlphabetContent.letters.map { it.letter }) {
            val reading = SLATE_READER.guess(LetterStrokes.strokesFor(letter)).reading as SlateReading.Sign
            assertEquals(letter, inkSign(letter), reading.sign)
            val twin = mapOf("o" to "○", "i" to "l")[letter] // Un disque se trace comme un O, un l minuscule comme un I.
            assertEquals(letter, twin?.let(::inkSign), reading.twin)
        }
        for (accented in listOf("é" to "e", "è" to "e", "ê" to "e", "ç" to "c")) {
            assertEquals(accented.first, seen(accented.second), SLATE_READER.guess(LetterStrokes.strokesFor(accented.first), inkSign(accented.second)).reading)
        }
        for (digit in 1..9) assertEquals(seen("$digit"), SLATE_READER.guess(LetterStrokes.strokesFor("$digit")).reading)
        for (form in Form.entries) assertEquals(seen(form.sign), SLATE_READER.guess(LetterStrokes.strokesFor(form.sign), InkSign.Shape(form)).reading)
        for (form in Form.entries - Form.DISC) assertEquals(seen(form.sign), SLATE_READER.guess(LetterStrokes.strokesFor(form.sign)).reading)
    }

    private fun Ink.turned(degrees: Int): Ink = Math.toRadians(degrees.toDouble()).let { angle ->
        val (c, s) = cos(angle).toFloat() to sin(angle).toFloat()
        map { stroke -> stroke.map { StrokePoint(it.x * c - it.y * s, it.x * s + it.y * c) } }
    }

    /** « Dans toutes les orientations » : un carré sur la pointe reste un carré. */
    @Test
    fun aShapeKeepsItsNameWhenItTurns() {
        for (form in listOf(Form.SQUARE, Form.RECTANGLE, Form.TRIANGLE)) for (degrees in 0..90 step 15) {
            val ink = LetterStrokes.strokesFor(form.sign).turned(degrees)
            assertEquals("$form, $degrees", seen(form.sign), SLATE_READER.guess(ink, InkSign.Shape(form)).reading)
        }
    }

    @Test
    fun aSquareAndARectangleAreToldApartGently() {
        fun box(height: Float): Ink = listOf(listOf(0f to 0f, 1f to 0f, 1f to height, 0f to height, 0f to 0f).map { (x, y) -> StrokePoint(x, y) })
        fun asked(form: Form, height: Float) = (SLATE_READER.guess(box(height), InkSign.Shape(form)).reading as SlateReading.Sign).sign
        assertEquals("Un carré un peu aplati", inkSign("□"), asked(Form.SQUARE, 0.7f))
        assertEquals("Le même suffit pour un rectangle", inkSign("▭"), asked(Form.RECTANGLE, 0.7f))
        assertEquals("Deux fois plus large que haut", inkSign("▭"), asked(Form.SQUARE, 0.5f))
        assertEquals("Quatre côtés pareils", inkSign("□"), asked(Form.RECTANGLE, 1f))
    }

    @Test
    fun writingSmallOrInACornerChangesNothing() {
        for (sign in listOf("a", "r", "s", "k")) {
            val small = handwritten(sign).map { stroke -> stroke.map { StrokePoint(0.7f + it.x * 0.2f, 0.9f + it.y * 0.2f) } }
            assertEquals(seen(sign), SLATE_READER.guess(small).reading)
        }
    }

    @Test
    fun aFingerRestingBesideTheLetterIsIgnored() {
        val crumb = listOf(StrokePoint(0.95f, 0.95f), StrokePoint(0.96f, 0.96f))
        assertEquals(seen("a"), SLATE_READER.guess(handwritten("a") + listOf(crumb)).reading)
    }

    @Test
    fun aLetterTurnedAroundIsRecognizedAsSuch() {
        for (sign in listOf("n", "s", "k", "f", "e")) {
            val reading = SLATE_READER.guess(LetterStrokes.strokesFor(sign).mirrored(), expected = inkSign(sign)).reading
            assertEquals(sign, seen(sign, mirrored = true), reading)
        }
    }

    /** « b » pour « d », « p » pour « q » : elles se ressemblent assez pour être acceptées, alors Léo regarde d'abord dans un miroir. */
    @Test
    fun aMirroredLetterIsNeverTakenForTheRightOne() {
        for (sign in listOf("b", "d", "p", "q", "s", "z", "c", "e", "f", "g", "k", "n", "r", "l", "j")) {
            assertEquals("« $sign » à l'endroit", seen(sign), SLATE_READER.guess(handwritten(sign), expected = inkSign(sign)).reading)
            val turned = SLATE_READER.guess(LetterStrokes.strokesFor(sign).mirrored(), expected = inkSign(sign)).reading
            assertEquals("« $sign » à l'envers", seen(sign, mirrored = true), turned)
        }
        for ((sign, twin) in listOf("b" to "d", "d" to "b", "p" to "q", "q" to "p")) {
            val reading = SLATE_READER.guess(CursiveStrokes.modelFor(sign).strokes.mirrored(), expected = inkSign(sign)).reading
            assertFalse("« $sign » en minuscule, retourné comme un « $twin »", reading == seen(sign))
        }
    }

    /** Ce qui est pareil dans un miroir n'est jamais dit à l'envers. */
    @Test
    fun aLetterWithoutASideIsNeverTurned() {
        for (sign in listOf("a", "h", "i", "m", "o", "t", "u", "v", "w", "x", "y", "8", "□", "△", "○")) {
            assertEquals(sign, false, (SLATE_READER.guess(LetterStrokes.strokesFor(sign).mirrored(), expected = inkSign(sign)).reading as SlateReading.Sign).mirrored)
        }
    }

    @Test
    fun aLetterThatMayStillGrowIsNotReadAtOnce() {
        for (sign in listOf("i", "l", "f", "p", "c", "o", "v")) assertTrue(sign, !SLATE_READER.guess(LetterStrokes.strokesFor(sign)).settled)
        for (sign in listOf("a", "e", "m", "r")) assertTrue(sign, SLATE_READER.guess(LetterStrokes.strokesFor(sign)).settled)
        assertTrue("La lettre attendue est lue tout de suite", SLATE_READER.guess(LetterStrokes.strokesFor("l"), inkSign("l")).settled)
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

    private fun spoken() = voice.heard.toList()

    private fun TestScope.slate(name: String = "Lina"): SlateViewModel {
        profiles.list.value = listOf(ChildProfile(1L, name, "avatar_renard", 1000L, unlockedUpToStep = 1))
        val vm = SlateViewModel(profiles, FakeSettings(), voice, SLATE)
        backgroundScope.launch { vm.state.collect {} }
        vm.open()
        advanceUntilIdle()
        voice.heard.clear()
        return vm
    }

    private fun TestScope.write(vm: SlateViewModel, ink: Ink) {
        vm.onWriting()
        vm.onPause(ink)
        advanceUntilIdle()
    }

    @Test
    fun openingInvitesToWriteAndNamesTheFirstLetter() = runTest {
        val vm = SlateViewModel(profiles, FakeSettings(), voice, SLATE)
        backgroundScope.launch { vm.state.collect {} }
        vm.open()
        advanceUntilIdle()
        assertEquals("L'ardoise magique ! Écris une lettre, ou dessine une forme : je la reconnais ! Pour ton prénom, commence par la lettre aile !", spoken().single())
        assertEquals("l", vm.state.value.next?.shown)
    }

    @Test
    fun aThreeYearOldWritesFreelyWithoutHavingToCopyAName() = runTest {
        val settings = FakeSettings().apply { setSchoolLevel(1L, SchoolLevel.PETITE) }
        val vm = SlateViewModel(profiles, settings, voice, SLATE)
        backgroundScope.launch { vm.state.collect {} }
        vm.open()
        advanceUntilIdle()
        assertTrue(vm.state.value.name.isEmpty())
        assertEquals("L'ardoise magique ! Écris une lettre, ou dessine une forme : je la reconnais !", spoken().single())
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
        assertEquals("C'est le chiffre quatre !", spoken().last())
    }

    @Test
    fun aShapeIsNamedAndTwoSignsThatLookAlikeAreBothNamed() = runTest {
        val vm = slate()
        write(vm, LetterStrokes.strokesFor("△"))
        assertEquals("C'est un triangle : il a trois côtés.", spoken().last())
        write(vm, LetterStrokes.strokesFor("□"))
        assertEquals("C'est un carré : ses quatre côtés sont pareils.", spoken().last())
        write(vm, LetterStrokes.strokesFor("○"))
        assertEquals("C'est la lettre eau, ou bien un disque : ils se ressemblent !", spoken().last())
    }

    /** Un « i » sans son point se lit comme un « l » minuscule : attendu, il va dans sa case. */
    @Test
    fun theNameCanBeWrittenInSmallLetters() = runTest {
        val vm = slate("Ali")
        for (small in listOf("a", "l", "i")) {
            val ink = INK_SAMPLES.first { it.sign == small && it.isReadBy(SLATE_READER.guess(it.ink, inkSign(small)).reading) }.ink
            write(vm, ink)
        }
        assertTrue("${spoken()}", vm.state.value.nameDone)
    }

    @Test
    fun aChildWhoStopsBetweenTwoStrokesIsNotInterrupted() = runTest {
        val vm = slate("Eva")
        val strokes = LetterStrokes.strokesFor("e")
        for (count in 1..strokes.size) {
            vm.onWriting()
            vm.onPause(strokes.take(count))
            if (count < strokes.size) testScheduler.advanceTimeBy(PatientReader.LONGEST_REST_MS - 400L)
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
        vm.ask(LetterStrokes.strokesFor("r"))
        advanceUntilIdle()
        assertEquals("C'est la lettre r, comme dans robe !", spoken().last())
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
