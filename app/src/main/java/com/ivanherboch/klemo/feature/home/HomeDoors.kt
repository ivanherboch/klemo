package com.ivanherboch.klemo.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.StepContent
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.content.WordEntry
import com.ivanherboch.klemo.content.initialOfName
import com.ivanherboch.klemo.content.photo
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.ui.DrumArt
import com.ivanherboch.klemo.ui.FitEither
import com.ivanherboch.klemo.ui.FitInside
import com.ivanherboch.klemo.ui.FittedLetter
import com.ivanherboch.klemo.ui.KlemoBlue
import com.ivanherboch.klemo.ui.KlemoCoral
import com.ivanherboch.klemo.ui.LearningText
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.NumbersArt
import com.ivanherboch.klemo.ui.Picture
import com.ivanherboch.klemo.ui.SlateArt
import com.ivanherboch.klemo.ui.SyllableWordDisplay
import com.ivanherboch.klemo.ui.ToyBoxArt
import com.ivanherboch.klemo.ui.ToyKey
import com.ivanherboch.klemo.ui.World
import com.ivanherboch.klemo.ui.adaptive
import com.ivanherboch.klemo.ui.card

/** Une carte à pousser : la couleur du monde qu'elle ouvre, sa description pour TalkBack, et ce qu'on y fait, dessiné. */
private class Door(val world: World, val description: String, val onOpen: () -> Unit, val art: @Composable () -> Unit)

/**
 * Tout ce qu'on peut faire dans cette classe, une carte par activité : une touche, et elle s'ouvre. Rien ne se range derrière une autre carte.
 * Cinq cartes en petite section, six en moyenne, sept en grande section et au CP ; l'imagier ferme la marche et prend la place qui reste.
 */
@Composable
internal fun HomeDoors(state: ChildHomeState, actions: HomeActions, modifier: Modifier = Modifier) {
    val doors = homeDoors(state, actions)
    val columns = if (LocalIsTwoPane.current) (doors.size + 1) / 2 else 2
    val gap = adaptive(phone = 12.dp, compact = 10.dp, tablet = 20.dp)
    BoxWithConstraints(modifier) {
        val place = (maxWidth - gap * (columns - 1)) / columns
        Column(verticalArrangement = Arrangement.spacedBy(gap)) {
            for (row in doors.chunked(columns)) {
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(gap)) {
                    for (door in row) {
                        ToyKey(
                            contentDescription = door.description,
                            onClick = door.onOpen,
                            color = door.world.tile,
                            shape = RoundedCornerShape(adaptive(phone = 32.dp, compact = 26.dp, tablet = 44.dp)),
                            rippleColor = Color.White,
                            // La dernière carte va jusqu'au bout de la rangée.
                            modifier = (if (door === row.last()) Modifier.weight(1f) else Modifier.width(place)).fillMaxHeight(),
                        ) {
                            door.art()
                        }
                    }
                }
            }
        }
    }
}

/** Du côté des mots, puis de l'écriture, des nombres et des mains, et enfin du monde : le même ordre dans toutes les classes. */
@Composable
private fun homeDoors(state: ChildHomeState, actions: HomeActions): List<Door> {
    val style = state.letterStyle
    val preview = StepContent.previewForStep(state.activeTargetStep)
    return listOf(
        SessionMode.LETTERS to Door(World.LETTERS, "Les lettres : les écouter et les tracer", actions.onOpenAlphabet) { LettersArt(style, artSize()) },
        SessionMode.EARS to Door(World.EARS, "Jouer avec les syllabes à l'oreille", { actions.onOpenGame(SessionMode.EARS) }) { DrumArt(artSize()) },
        SessionMode.SYLLABLES to Door(World.SYLLABLES, "Apprendre les syllabes", { actions.onOpenLessons(SessionMode.SYLLABLES) }) {
            SyllableArt(Progression.displayToken(preview.slideConsonant), Progression.displayToken(preview.slideVowel), style, artSize())
        },
        SessionMode.WORDS to Door(World.WORDS, "Apprendre les mots", { actions.onOpenLessons(SessionMode.WORDS) }) { WordCatalog.byId[preview.wordId]?.let { WordArt(it, style, artSize()) } },
        SessionMode.WRITING to Door(World.SLATE, "L'ardoise magique : écrire et dessiner, Léo reconnaît", actions.onOpenSlate) { SlateArt(initialOfName(state.activeProfile?.name.orEmpty()).letter, artSize()) },
        SessionMode.NUMBERS to Door(World.NUMBERS, "Jouer avec les nombres et les formes", { actions.onOpenGame(SessionMode.NUMBERS) }) { NumbersArt(artSize()) },
        SessionMode.TOYS to Door(World.TOYS, "La boîte à jouets : construire, ranger, partager", { actions.onOpenGame(SessionMode.TOYS) }) { ToyBoxArt(artSize()) },
        SessionMode.DISCOVER to Door(World.HOUSE, "L'imagier et le monde : animaux, nourriture, transports, nature…", actions.onOpenImagier) { ImagierArt(artSize()) },
    ).mapNotNull { (mode, door) -> door.takeIf { mode in state.level.modes } }
}

@Composable
private fun artSize(): Modifier = Modifier.fillMaxSize(adaptive(phone = 0.84f, compact = 0.86f, tablet = 0.80f))

/** Trois cubes de bois : un grand A, puis b et c plus petits, empilés de travers comme dans une chambre d'enfant. */
@Composable
private fun LettersArt(style: LetterStyle, modifier: Modifier) {
    @Composable
    fun Cube(letter: String, side: Dp, x: Dp, y: Dp, turn: Float, color: Color, ink: Color) {
        val shape = RoundedCornerShape(side * 0.24f)
        FittedLetter(
            letter,
            style,
            Modifier
                .offset(x, y)
                .rotate(turn)
                .size(side)
                .card(color, shape = shape, depth = side * 0.09f)
                .padding(side * if (style == LetterStyle.CURSIVE) 0.06f else 0.17f),
            color = ink,
        )
    }

    FitEither(modifier) { wide ->
        Box(if (wide) Modifier.size(width = 178.dp, height = 104.dp) else Modifier.size(width = 126.dp, height = 146.dp)) {
            Cube("a", 84.dp, x = if (wide) 2.dp else 0.dp, y = 4.dp, turn = -6f, color = Color.White, ink = LocalKlemo.current.text)
            Cube("b", 56.dp, x = if (wide) 86.dp else 68.dp, y = if (wide) 40.dp else 52.dp, turn = 9f, color = KlemoBlue, ink = Color.White)
            Cube("c", 50.dp, x = if (wide) 126.dp else 18.dp, y = if (wide) 2.dp else 92.dp, turn = -4f, color = KlemoCoral, ink = Color.White)
        }
    }
}

/** La consonne et la voyelle de l'étape, deux morceaux collés l'un à l'autre. */
@Composable
private fun SyllableArt(left: String, right: String, style: LetterStyle, modifier: Modifier) {
    @Composable
    fun Piece(text: String, background: Color, ink: Color, shape: Shape) = Box(
        Modifier
            .card(background, shape = shape, depth = 5.dp)
            .padding(horizontal = 14.dp, vertical = if (style == LetterStyle.CURSIVE) 4.dp else 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        LearningText(text, style, 40.sp, color = ink, maxLines = 1)
    }

    FitInside(modifier) {
        Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
            Piece(left, Color.White, LocalKlemo.current.text, RoundedCornerShape(topStart = 24.dp, topEnd = 6.dp, bottomEnd = 6.dp, bottomStart = 24.dp))
            Piece(right, KlemoBlue, Color.White, RoundedCornerShape(topStart = 6.dp, topEnd = 24.dp, bottomEnd = 24.dp, bottomStart = 6.dp))
        }
    }
}

/** Le mot de l'étape et sa photo, une couleur par syllabe : exactement ce qu'on fait dans le jeu. */
@Composable
private fun WordArt(word: WordEntry, style: LetterStyle, modifier: Modifier) = FitEither(modifier) { wide ->
    val paper = Modifier.card(shape = RoundedCornerShape(26.dp)).padding(horizontal = 16.dp, vertical = 10.dp)
    val photo: @Composable () -> Unit = {
        word.photo?.let { Picture(it, Modifier.size(if (wide) 76.dp else 112.dp)) }
    }
    val written: @Composable () -> Unit = {
        SyllableWordDisplay(word, style, fontSize = if (wide) 30.sp else 31.sp, showArcs = !wide)
    }
    if (wide) {
        Row(paper, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            photo()
            written()
        }
    } else {
        Column(paper, horizontalAlignment = Alignment.CenterHorizontally) {
            photo()
            written()
        }
    }
}
