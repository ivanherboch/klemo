package com.ivanherboch.klemo.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import com.ivanherboch.klemo.ui.DieArt
import com.ivanherboch.klemo.ui.DrumArt
import com.ivanherboch.klemo.ui.FitInside
import com.ivanherboch.klemo.ui.FittedLetter
import com.ivanherboch.klemo.ui.KlemoBlue
import com.ivanherboch.klemo.ui.KlemoCoral
import com.ivanherboch.klemo.ui.LearningText
import com.ivanherboch.klemo.ui.LocalCompactHeight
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
 * Les quatre mondes de l'accueil, en carré : les lettres et les sons, l'ardoise, les nombres et les jouets, l'imagier. Ils ne changent ni de nombre ni de place
 * d'une classe à l'autre ; ce qui s'ajoute avec l'âge se range derrière les lettres ([LettersShelf]).
 * La boîte à jouets se voit toujours dès l'accueil : à la place de l'ardoise en petite section, où l'on n'écrit pas encore ; ensuite sur la carte des nombres,
 * qui s'ouvre sur les deux ([NumbersShelf]).
 */
@Composable
internal fun HomeDoors(state: ChildHomeState, actions: HomeActions, modifier: Modifier = Modifier) {
    val writes = SessionMode.WRITING in state.level.modes
    Doors(
        listOf(
            listOf(
                Door(World.LETTERS, "Les lettres et les sons", { actions.onSelectSpace(ChildSpace.LETTERS) }) { LettersArt(state.letterStyle) },
                if (writes) {
                    Door(World.SLATE, "L'ardoise magique : écrire et dessiner, Léo reconnaît", actions.onOpenSlate) { SlateArt(initialOfName(state.activeProfile?.name.orEmpty()).letter, artSize()) }
                } else {
                    toyBox(actions)
                },
            ),
            listOf(
                if (writes) Door(World.NUMBERS, "Les nombres et la boîte à jouets", { actions.onSelectSpace(ChildSpace.NUMBERS) }) { NumbersAndToysArt() } else numbers(actions),
                Door(World.HOUSE, "L'imagier et le monde : animaux, nourriture, transports, nature…", { actions.onSelectSpace(ChildSpace.HOUSE) }) { ImagierArt(artSize()) },
            ),
        ),
        modifier,
    )
}

/** Derrière la carte des lettres, deux ou trois jeux selon la classe : l'abécédaire, puis le tambour des syllabes, les syllabes écrites, les mots. */
@Composable
internal fun LettersShelf(state: ChildHomeState, actions: HomeActions) {
    val modes = state.level.modes
    val style = state.letterStyle
    val preview = StepContent.previewForStep(state.activeTargetStep)
    val doors = buildList {
        add(alphabet(state, actions))
        if (SessionMode.EARS in modes) add(drum(actions))
        if (SessionMode.SYLLABLES in modes) add(
            Door(World.SYLLABLES, "Apprendre les syllabes", { actions.onOpenLessons(SessionMode.SYLLABLES) }) {
                SyllableArt(Progression.displayToken(preview.slideConsonant), Progression.displayToken(preview.slideVowel), style)
            },
        )
        if (SessionMode.WORDS in modes) add(
            Door(World.WORDS, "Apprendre les mots", { actions.onOpenLessons(SessionMode.WORDS) }) { WordCatalog.byId[preview.wordId]?.let { WordArt(it, style) } },
        )
    }
    Doors(if (LocalIsTwoPane.current) listOf(doors) else doors.map(::listOf), Modifier.fillMaxSize())
}

/** Derrière la carte des nombres, à partir de la moyenne section : les nombres et les formes, et la boîte à jouets. */
@Composable
internal fun NumbersShelf(actions: HomeActions) {
    val doors = listOf(numbers(actions), toyBox(actions))
    Doors(if (LocalIsTwoPane.current) listOf(doors) else doors.map(::listOf), Modifier.fillMaxSize())
}

private fun numbers(actions: HomeActions) = Door(World.NUMBERS, "Jouer avec les nombres et les formes", { actions.onOpenGame(SessionMode.NUMBERS) }) { NumbersArt(artSize()) }

private fun toyBox(actions: HomeActions) = Door(World.TOYS, "La boîte à jouets : construire, ranger, partager", { actions.onOpenGame(SessionMode.TOYS) }) { ToyBoxArt(artSize()) }

private fun alphabet(state: ChildHomeState, actions: HomeActions) = Door(World.LETTERS, "L'abécédaire", actions.onOpenAlphabet) { LettersArt(state.letterStyle) }

private fun drum(actions: HomeActions) = Door(World.EARS, "Jouer avec les syllabes à l'oreille", { actions.onOpenGame(SessionMode.EARS) }) { DrumArt(artSize()) }

@Composable
private fun artSize(): Modifier = Modifier.fillMaxSize(adaptive(phone = 0.84f, compact = 0.86f, tablet = 0.80f))

/** Les cartes se partagent toute la place, sans défilement. */
@Composable
private fun Doors(rows: List<List<Door>>, modifier: Modifier) {
    val gap = adaptive(phone = 14.dp, compact = 10.dp, tablet = 20.dp)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(gap)) {
        for (row in rows) {
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                for (door in row) {
                    ToyKey(
                        contentDescription = door.description,
                        onClick = door.onOpen,
                        color = door.world.tile,
                        shape = RoundedCornerShape(adaptive(phone = 36.dp, compact = 28.dp, tablet = 44.dp)),
                        rippleColor = Color.White,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    ) {
                        door.art()
                    }
                }
            }
        }
    }
}

/** Le gros dé et la boîte à jouets, côte à côte ou l'un sous l'autre : les deux jeux que la carte ouvre. */
@Composable
private fun NumbersAndToysArt() = FitInside(artSize()) {
    val sideBySide = LocalIsTwoPane.current
    Box(if (sideBySide) Modifier.size(width = 184.dp, height = 112.dp) else Modifier.size(width = 136.dp, height = 178.dp)) {
        ToyBoxArt(Modifier.size(112.dp).align(Alignment.BottomEnd))
        DieArt(Modifier.size(80.dp).align(if (sideBySide) Alignment.CenterStart else Alignment.TopStart))
    }
}

/** Trois cubes de bois : un grand A, puis b et c plus petits, empilés de travers comme dans une chambre d'enfant. */
@Composable
private fun LettersArt(style: LetterStyle) {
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

    val twoPane = LocalIsTwoPane.current
    FitInside(Modifier.fillMaxSize(adaptive(phone = 0.82f, compact = 0.84f, tablet = 0.78f))) {
        Box(if (twoPane) Modifier.size(width = 178.dp, height = 104.dp) else Modifier.size(width = 126.dp, height = 146.dp)) {
            Cube("a", 84.dp, x = if (twoPane) 2.dp else 0.dp, y = 4.dp, turn = -6f, color = Color.White, ink = LocalKlemo.current.text)
            Cube("b", 56.dp, x = if (twoPane) 86.dp else 68.dp, y = if (twoPane) 40.dp else 52.dp, turn = 9f, color = KlemoBlue, ink = Color.White)
            Cube("c", 50.dp, x = if (twoPane) 126.dp else 18.dp, y = if (twoPane) 2.dp else 92.dp, turn = -4f, color = KlemoCoral, ink = Color.White)
        }
    }
}

/** La consonne et la voyelle de l'étape, deux morceaux collés l'un à l'autre. */
@Composable
private fun SyllableArt(left: String, right: String, style: LetterStyle) {
    @Composable
    fun Piece(text: String, background: Color, ink: Color, shape: Shape) = Box(
        Modifier
            .card(background, shape = shape, depth = 5.dp)
            .padding(horizontal = 14.dp, vertical = if (style == LetterStyle.CURSIVE) 4.dp else 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        LearningText(text, style, 40.sp, color = ink, maxLines = 1)
    }

    FitInside(Modifier.fillMaxWidth(adaptive(phone = 0.84f, compact = 0.80f, tablet = 0.72f)).fillMaxHeight(adaptive(phone = 0.58f, compact = 0.66f, tablet = 0.5f))) {
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
            Piece(left, Color.White, LocalKlemo.current.text, RoundedCornerShape(topStart = 24.dp, topEnd = 6.dp, bottomEnd = 6.dp, bottomStart = 24.dp))
            Piece(right, KlemoBlue, Color.White, RoundedCornerShape(topStart = 6.dp, topEnd = 24.dp, bottomEnd = 24.dp, bottomStart = 6.dp))
        }
    }
}

/** Le mot de l'étape sous sa photo, une couleur par syllabe : exactement ce qu'on fait dans le jeu. */
@Composable
private fun WordArt(word: WordEntry, style: LetterStyle) {
    val sideBySide = LocalIsTwoPane.current && LocalCompactHeight.current
    val photo: @Composable () -> Unit = {
        word.photo?.let { Picture(it, Modifier.size(if (sideBySide) 76.dp else 112.dp)) }
    }
    val written: @Composable () -> Unit = {
        SyllableWordDisplay(word, style, fontSize = if (sideBySide) 24.sp else 31.sp, showArcs = !sideBySide)
    }
    FitInside(Modifier.fillMaxSize(0.84f)) {
        val paper = Modifier.card(shape = RoundedCornerShape(26.dp)).padding(horizontal = 16.dp, vertical = 10.dp)
        if (sideBySide) {
            Row(paper, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
}
