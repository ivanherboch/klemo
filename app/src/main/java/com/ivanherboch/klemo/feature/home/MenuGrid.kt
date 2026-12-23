package com.ivanherboch.klemo.feature.home

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivanherboch.klemo.R
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.StepContent
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.ui.KlemoKeyBg
import com.ivanherboch.klemo.ui.KlemoSuccessBg
import com.ivanherboch.klemo.ui.KlemoSuccessInk
import com.ivanherboch.klemo.ui.KlemoVowelBg
import com.ivanherboch.klemo.ui.LearningText
import com.ivanherboch.klemo.ui.LocalCompactHeight
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.Picture
import com.ivanherboch.klemo.ui.PillShape
import com.ivanherboch.klemo.ui.ToyKey
import com.ivanherboch.klemo.ui.adaptive
import com.ivanherboch.klemo.ui.card

/** Couleurs d'une carte-jouet du menu : dégradé de la face, bordure et tranche. */
private class ToyCardColors(val top: Color, val bottom: Color, val border: Color, val edge: Color)

private val LettersCard = ToyCardColors(Color(0xFFF2F9FF), Color(0xFFD6ECFF), Color(0xFF38BDF8), Color(0xFF0284C7))
private val SyllablesCard = ToyCardColors(Color(0xFFF2FFF6), Color(0xFFCCF7DA), Color(0xFF34D399), Color(0xFF15803D))
private val WordsCard = ToyCardColors(Color(0xFFFFF9F0), Color(0xFFFFE4C2), Color(0xFFFB923C), Color(0xFFC2410C))
private val HouseCard = ToyCardColors(Color(0xFFF0FDFA), Color(0xFFCCFBF1), Color(0xFF2DD4BF), Color(0xFF0F766E))

// Encres des petits aperçus : lettres, wagons et mots.
private val BlueInk = Color(0xFF1E3A8A)
private val GoldInk = Color(0xFF78350F)

/**
 * Grille 2 × 2 de 4 énormes cartes-jouets 3D illustrées (toujours 2 colonnes × 2 lignes, zéro défilement) :
 * 1. Lettres (abécédaire parlant & traçable + bouton jouer)
 * 2. Syllabes (train des wagons)
 * 3. Mots (livre magique)
 * 4. Maison (imagier des 10 pièces)
 */
@Composable
internal fun MenuGrid(
    state: ChildHomeState,
    onOpenAlphabet: () -> Unit,
    onStartDirectMode: (SessionMode) -> Unit,
    onOpenHouse: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = state.letterStyle
    val compact = LocalIsTwoPane.current && LocalCompactHeight.current
    val preview = StepContent.previewForStep(state.activeTargetStep)
    val previewSyllables = WordCatalog.byId[preview.wordId]?.syllables?.take(3).orEmpty()
    val gap = if (compact) 10.dp else adaptive(phone = 14.dp, tablet = 20.dp)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(gap)) {
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            ToyCard(LettersCard, "Les lettres et l'abécédaire", compact, onOpenAlphabet, Modifier.weight(1f).fillMaxHeight()) {
                PictureAndBadge(R.drawable.menu_letters, compact, compactSize = 84.dp, widthFraction = 0.84f) {
                    LetterCubesBadge(style, compact)
                }
            }
            ToyCard(SyllablesCard, "Jouer avec les syllabes", compact, { onStartDirectMode(SessionMode.SYLLABLES) }, Modifier.weight(1f).fillMaxHeight()) {
                PictureAndBadge(R.drawable.menu_syllables, compact, compactSize = 92.dp, widthFraction = 0.90f) {
                    SyllableWagonsBadge(
                        left = Progression.displayToken(preview.slideConsonant),
                        right = Progression.displayToken(preview.slideVowel),
                        style = style,
                        compact = compact,
                    )
                }
            }
        }
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            ToyCard(WordsCard, "Jouer avec les mots", compact, { onStartDirectMode(SessionMode.WORDS) }, Modifier.weight(1f).fillMaxHeight()) {
                PictureAndBadge(R.drawable.menu_words, compact, compactSize = 88.dp, widthFraction = 0.88f) {
                    WordCapsuleBadge(previewSyllables, style, compact)
                }
            }
            ToyCard(HouseCard, "La maison des dix pièces et l'imagier parlant", compact, onOpenHouse, Modifier.weight(1f).fillMaxHeight()) {
                Box(Modifier.fillMaxSize().padding(if (compact) 8.dp else 12.dp), contentAlignment = Alignment.Center) {
                    Picture(R.drawable.menu_house, Modifier.fillMaxSize(if (compact) 0.90f else 0.86f))
                }
            }
        }
    }
}

/** Carte-jouet 3D : coins très ronds, dégradé lumineux, reflet en haut et tranche épaisse qui s'enfonce. */
@Composable
private fun ToyCard(
    colors: ToyCardColors,
    contentDescription: String,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    ToyKey(
        contentDescription = contentDescription,
        edgeColor = colors.edge,
        border = BorderStroke(adaptive(phone = 3.dp, tablet = 3.5.dp), colors.border),
        face = Brush.verticalGradient(listOf(colors.top, colors.bottom)),
        shape = RoundedCornerShape(adaptive(phone = 28.dp, tablet = 32.dp)),
        depth = if (compact) 6.dp else adaptive(phone = 7.dp, tablet = 8.dp),
        rippleColor = Color.White,
        contentAlignment = Alignment.TopStart,
        onClick = onClick,
        modifier = modifier,
    ) {
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .fillMaxWidth()
                .height(adaptive(phone = 14.dp, tablet = 18.dp))
                .clip(PillShape)
                .background(Color.White.copy(alpha = 0.50f)),
        )
        content()
    }
}

/** Illustration et aperçu du contenu : l'un sous l'autre, ou côte à côte quand la hauteur manque. */
@Composable
private fun PictureAndBadge(
    @DrawableRes picture: Int,
    compact: Boolean,
    compactSize: Dp,
    widthFraction: Float,
    badge: @Composable () -> Unit,
) {
    if (compact) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        ) {
            Picture(picture, Modifier.size(compactSize))
            badge()
        }
    } else {
        Column(
            Modifier
                .fillMaxSize()
                .padding(vertical = adaptive(phone = 10.dp, tablet = 16.dp), horizontal = adaptive(phone = 8.dp, tablet = 14.dp)),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly,
        ) {
            Picture(picture, Modifier.weight(1f).fillMaxWidth(widthFraction))
            Spacer(Modifier.height(adaptive(phone = 4.dp, tablet = 8.dp)))
            badge()
        }
    }
}

/** Trois cubes a · b · c légèrement penchés. */
@Composable
private fun LetterCubesBadge(style: LetterStyle, compact: Boolean) {
    val size = if (compact) 30.dp else adaptive(phone = 36.dp, tablet = 48.dp)
    val fontSize = if (compact) 18.sp else adaptive(phone = 21.sp, tablet = 28.sp)
    val shape = RoundedCornerShape(adaptive(phone = 10.dp, tablet = 14.dp))

    @Composable
    fun Cube(letter: String, background: Color, ink: Color, angle: Float) = Box(
        Modifier
            .size(size)
            .graphicsLayer { rotationZ = angle }
            .card(background, ink.copy(alpha = 0.35f), borderWidth = 2.dp, elevation = 2.dp, shape = shape),
        contentAlignment = Alignment.Center,
    ) {
        LearningText(letter, style, fontSize, color = ink)
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else adaptive(phone = 6.dp, tablet = 10.dp)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Cube("a", KlemoVowelBg, BlueInk, angle = -6f)
        Cube("b", KlemoSuccessBg, KlemoSuccessInk, angle = 2f)
        Cube("c", KlemoKeyBg, GoldInk, angle = 6f)
    }
}

/** Deux petits wagons collés ensemble : la consonne et la voyelle de l'étape (sans aucune flèche mathématique sèche). */
@Composable
private fun SyllableWagonsBadge(left: String, right: String, style: LetterStyle, compact: Boolean) {
    val long = left.length >= 2 || right.length >= 2
    val fontSize = when {
        compact -> if (long) 18.sp else 22.sp
        long -> adaptive(phone = 22.sp, tablet = 28.sp)
        else -> adaptive(phone = 26.sp, tablet = 34.sp)
    }

    @Composable
    fun Wagon(text: String, background: Color, ink: Color, shape: Shape) = Box(
        Modifier
            .clip(shape)
            .background(background)
            .padding(
                horizontal = if (compact) 8.dp else adaptive(phone = 11.dp, tablet = 16.dp),
                vertical = if (compact) 3.dp else adaptive(phone = 4.dp, tablet = 6.dp),
            ),
        contentAlignment = Alignment.Center,
    ) {
        LearningText(text, style, fontSize, color = ink, maxLines = 1)
    }

    Row(
        Modifier
            .card(
                background = Color.White,
                borderColor = SyllablesCard.border,
                borderWidth = adaptive(phone = 2.dp, tablet = 2.5.dp),
                elevation = 2.dp,
                shape = RoundedCornerShape(adaptive(phone = 14.dp, tablet = 18.dp)),
            )
            .padding(adaptive(phone = 4.dp, tablet = 6.dp)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(adaptive(phone = 3.dp, tablet = 5.dp)),
    ) {
        Wagon(left, KlemoVowelBg, BlueInk, RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp, topEnd = 6.dp, bottomEnd = 6.dp))
        Wagon(right, KlemoKeyBg, GoldInk, RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 12.dp, bottomEnd = 12.dp))
    }
}

/** Capsule blanche affichant le mot de l'étape, syllabé en deux teintes contrastées. */
@Composable
private fun WordCapsuleBadge(syllables: List<String>, style: LetterStyle, compact: Boolean) {
    val c = LocalKlemo.current
    val fontSize = when {
        compact -> 18.sp
        syllables.size >= 3 -> adaptive(phone = 19.sp, tablet = 26.sp)
        else -> adaptive(phone = 23.sp, tablet = 30.sp)
    }
    Row(
        Modifier
            .card(
                background = Color.White,
                borderColor = WordsCard.border,
                borderWidth = adaptive(phone = 2.dp, tablet = 2.5.dp),
                elevation = 2.dp,
                shape = PillShape,
            )
            .padding(
                horizontal = if (compact) 10.dp else adaptive(phone = 14.dp, tablet = 20.dp),
                vertical = if (compact) 4.dp else adaptive(phone = 6.dp, tablet = 8.dp),
            ),
        horizontalArrangement = Arrangement.spacedBy(adaptive(phone = 3.dp, tablet = 5.dp)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        syllables.forEachIndexed { index, syllable ->
            LearningText(syllable, style, fontSize, color = if (index % 2 == 0) c.text else c.blue, maxLines = 1)
        }
    }
}
