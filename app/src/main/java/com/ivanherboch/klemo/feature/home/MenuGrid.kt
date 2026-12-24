package com.ivanherboch.klemo.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import com.ivanherboch.klemo.content.SchoolLevel
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.StepContent
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.content.WordEntry
import com.ivanherboch.klemo.content.photo
import com.ivanherboch.klemo.data.LetterStyle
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
import com.ivanherboch.klemo.ui.ToyKey
import com.ivanherboch.klemo.ui.World
import com.ivanherboch.klemo.ui.adaptive
import com.ivanherboch.klemo.ui.card

/**
 * De quatre à six énormes cartes de couleur (zéro défilement), celles de la classe de l'enfant : en moyenne section, rien à lire ;
 * les syllabes écrites arrivent en grande section et les mots au CP. Chacune montre ce qu'on y apprend, sans décor :
 * des lettres, un tambour, deux sons collés, un mot sous sa photo, un dé et des formes, son initiale à la craie, des photos de l'imagier. Sa couleur est celle de tous les écrans qu'elle ouvre.
 */
@Composable
internal fun MenuGrid(
    style: LetterStyle,
    level: SchoolLevel,
    step: Int,
    onOpenAlphabet: () -> Unit,
    onOpenGame: (SessionMode) -> Unit,
    onOpenLessons: (SessionMode) -> Unit,
    onOpenHouse: () -> Unit,
    onOpenSlate: () -> Unit,
    initial: String,
    modifier: Modifier = Modifier,
) {
    val preview = StepContent.previewForStep(step)
    val gap = adaptive(phone = 14.dp, compact = 10.dp, tablet = 20.dp)
    val art = Modifier.fillMaxSize(adaptive(phone = 0.84f, compact = 0.86f, tablet = 0.80f))
    val modes = level.modes
    val cards: List<@Composable RowScope.() -> Unit> = buildList {
        add { WorldCard(World.LETTERS, "Les lettres et l'abécédaire", onOpenAlphabet) { LettersArt(style) } }
        if (SessionMode.EARS in modes) add { WorldCard(World.EARS, "Jouer avec les syllabes à l'oreille", { onOpenGame(SessionMode.EARS) }) { DrumArt(art) } }
        if (SessionMode.SYLLABLES in modes) add {
            WorldCard(World.SYLLABLES, "Apprendre les syllabes", { onOpenLessons(SessionMode.SYLLABLES) }) {
                SyllableArt(Progression.displayToken(preview.slideConsonant), Progression.displayToken(preview.slideVowel), style)
            }
        }
        if (SessionMode.WORDS in modes) add {
            WorldCard(World.WORDS, "Apprendre les mots", { onOpenLessons(SessionMode.WORDS) }) {
                WordCatalog.byId[preview.wordId]?.let { WordArt(it, style) }
            }
        }
        add { WorldCard(World.NUMBERS, "Jouer avec les nombres et les formes", { onOpenGame(SessionMode.NUMBERS) }) { NumbersArt(art) } }
        // Juste avant l'imagier : les autres cartes gardent la place que l'enfant connaît.
        if (SessionMode.WRITING in modes) add { WorldCard(World.SLATE, "L'ardoise magique : écrire et dessiner, Léo reconnaît", onOpenSlate) { SlateArt(initial, art) } }
        // Avec un nombre impair de cartes, l'imagier prend toute la largeur : le vocabulaire est la priorité de la maternelle.
        val wide = size % 2 == 0 && LocalIsTwoPane.current
        add {
            WorldCard(World.HOUSE, "L'imagier et le monde : animaux, nourriture, transports, nature…", onOpenHouse) { ImagierArt(art, inOneRow = wide) }
        }
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(gap)) {
        for (row in cards.chunked(2)) {
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                for (card in row) card()
            }
        }
    }
}

@Composable
private fun RowScope.WorldCard(world: World, contentDescription: String, onClick: () -> Unit, content: @Composable BoxScope.() -> Unit) = ToyKey(
    contentDescription = contentDescription,
    onClick = onClick,
    color = world.tile,
    shape = RoundedCornerShape(adaptive(phone = 36.dp, compact = 28.dp, tablet = 44.dp)),
    rippleColor = Color.White,
    modifier = Modifier.weight(1f).fillMaxHeight(),
    content = content,
)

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
