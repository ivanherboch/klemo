package com.ivanherboch.klemo.feature.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.ivanherboch.klemo.ui.AutoText
import com.ivanherboch.klemo.ui.CubesArt
import com.ivanherboch.klemo.ui.EarArt
import com.ivanherboch.klemo.ui.FitEither
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.NumbersArt
import com.ivanherboch.klemo.ui.Picture
import com.ivanherboch.klemo.ui.PuzzleArt
import com.ivanherboch.klemo.ui.SlateArt
import com.ivanherboch.klemo.ui.SyllableWordDisplay
import com.ivanherboch.klemo.ui.ToyBoxArt
import com.ivanherboch.klemo.ui.ToyKey
import com.ivanherboch.klemo.ui.World
import com.ivanherboch.klemo.ui.adaptive
import com.ivanherboch.klemo.ui.card
import com.ivanherboch.klemo.ui.rememberAnimationsEnabled

/** Une carte à pousser : la couleur du monde qu'elle ouvre, ce qu'on y fait, écrit pour l'adulte et dessiné pour l'enfant, et sa description pour TalkBack. */
private class Door(val world: World, val name: String, val description: String, val onOpen: () -> Unit, val art: @Composable () -> Unit)

/**
 * Tout ce qu'on peut faire dans cette classe, une carte par activité : une touche, et elle s'ouvre. Rien ne se range derrière une autre carte.
 * Cinq cartes en petite section, six en moyenne, sept en grande section et au CP ; l'imagier ferme la marche et prend la place qui reste.
 */
@Composable
internal fun HomeDoors(state: ChildHomeState, actions: HomeActions, modifier: Modifier = Modifier) {
    val games = state.games
    val columns = if (LocalIsTwoPane.current) (games.size + 1) / 2 else 2
    val gap = adaptive(phone = 12.dp, compact = 10.dp, tablet = 20.dp)
    BoxWithConstraints(modifier) {
        val place = (maxWidth - gap * (columns - 1)) / columns
        Column(verticalArrangement = Arrangement.spacedBy(gap)) {
            for (row in games.chunked(columns)) {
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(gap)) {
                    for (mode in row) {
                        DoorCard(
                            door = doorTo(mode, state, actions),
                            named = mode == state.namedGame,
                            // La dernière carte va jusqu'au bout de la rangée.
                            modifier = (if (mode == row.last()) Modifier.weight(1f) else Modifier.width(place)).fillMaxHeight(),
                        )
                    }
                }
            }
        }
    }
}

/** [named] : Léo est en train de dire ce que c'est, et la carte se redresse comme dans les jeux. */
@Composable
private fun DoorCard(door: Door, named: Boolean, modifier: Modifier) {
    val animations = rememberAnimationsEnabled()
    val scale by animateFloatAsState(if (named && animations) 1.05f else 1f, label = "carteNommee")
    ToyKey(
        contentDescription = door.description,
        onClick = door.onOpen,
        color = door.world.tile,
        ring = LocalKlemo.current.select.takeIf { named },
        shape = RoundedCornerShape(adaptive(phone = 32.dp, compact = 26.dp, tablet = 44.dp)),
        rippleColor = Color.White,
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        },
    ) {
        val edge = adaptive(phone = 8.dp, compact = 6.dp, tablet = 14.dp)
        Column(Modifier.fillMaxSize().padding(horizontal = edge).padding(top = edge, bottom = edge), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { door.art() }
            AutoText(
                door.name,
                maxSize = adaptive(phone = 16.sp, compact = 14.sp, tablet = 28.sp),
                minSize = 11.sp,
                weight = FontWeight.SemiBold,
                align = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun doorTo(mode: SessionMode, state: ChildHomeState, actions: HomeActions): Door {
    val style = state.letterStyle
    val preview = StepContent.previewForStep(state.activeTargetStep)
    val play = { actions.onOpenGame(mode) }
    val learn = { actions.onOpenLessons(mode) }
    return when (mode) {
        SessionMode.GUIDED -> error("La séance du jour s'ouvre par la flèche verte : elle n'a pas de carte.")
        SessionMode.LETTERS -> Door(World.LETTERS, "Lettres", "Les lettres : les écouter et les tracer", actions.onOpenAlphabet) { CubesArt(style, artSize()) }
        SessionMode.EARS -> Door(World.EARS, "Écouter les sons", "Jouer avec les sons et les syllabes, à l'oreille", play) { EarArt(artSize()) }
        SessionMode.SYLLABLES -> Door(World.SYLLABLES, "Syllabes", "Apprendre les syllabes", learn) {
            PuzzleArt(Progression.displayToken(preview.slideConsonant), Progression.displayToken(preview.slideVowel), style, artSize())
        }
        SessionMode.WORDS -> Door(World.WORDS, "Mots", "Apprendre les mots", learn) { WordCatalog.byId[preview.wordId]?.let { WordArt(it, style, artSize()) } }
        SessionMode.WRITING -> Door(World.SLATE, "Écrire et dessiner", "L'ardoise magique : écrire et dessiner, Léo reconnaît", actions.onOpenSlate) {
            SlateArt(initialOfName(state.activeProfile?.name.orEmpty()).letter, artSize())
        }
        SessionMode.NUMBERS -> Door(World.NUMBERS, "Nombres et formes", "Jouer avec les nombres et les formes", play) { NumbersArt(artSize()) }
        SessionMode.TOYS -> Door(World.TOYS, "Trier et assembler", "La boîte à jouets : trier, assembler, ranger, partager", play) { ToyBoxArt(artSize()) }
        SessionMode.DISCOVER -> Door(World.HOUSE, "Le monde en images", "L'imagier et le monde : animaux, nourriture, transports, nature…", actions.onOpenImagier) { ImagierArt(artSize()) }
    }
}

@Composable
private fun artSize(): Modifier = Modifier.fillMaxSize(adaptive(phone = 0.90f, compact = 0.92f, tablet = 0.86f))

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
