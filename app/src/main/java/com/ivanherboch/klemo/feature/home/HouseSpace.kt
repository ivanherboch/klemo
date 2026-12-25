package com.ivanherboch.klemo.feature.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivanherboch.klemo.content.ROOM_RES
import com.ivanherboch.klemo.content.ThemeId
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.ui.ChildScreen
import com.ivanherboch.klemo.ui.FitInside
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.Picture
import com.ivanherboch.klemo.ui.PlayPill
import com.ivanherboch.klemo.ui.ROOM_COLORS
import com.ivanherboch.klemo.ui.ToyKey
import com.ivanherboch.klemo.ui.World
import com.ivanherboch.klemo.ui.adaptive
import com.ivanherboch.klemo.ui.card
import com.ivanherboch.klemo.ui.land

/** L'imagier s'ouvre sur ses dix familles de mots ; le bouton vert joue avec elles. */
@Composable
fun ImagierScreen(state: ChildHomeState, onBack: () -> Unit, onRepeat: () -> Unit, onPlay: () -> Unit, onOpenRoom: (ThemeId) -> Unit) {
    BackHandler(onBack = onBack)
    ChildScreen(land = World.HOUSE.land(), distant = true, gap = adaptive(phone = 10.dp, compact = 6.dp, tablet = 14.dp)) {
        SpaceTopBar(state, onBack, onRepeat) { PlayPill("Jouer avec les images du monde", onPlay) }
        Rooms(state.unlockedStep, onOpenRoom, Modifier.weight(1f).fillMaxWidth())
    }
}

/** Dix familles de mots : 2 colonnes en portrait, 5 en paysage, toutes visibles sans défilement. */
@Composable
private fun Rooms(unlockedStep: Int, onOpenRoom: (ThemeId) -> Unit, modifier: Modifier) {
    val twoPane = LocalIsTwoPane.current
    val gap = adaptive(phone = if (twoPane) 10.dp else 8.dp, tablet = 16.dp)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(gap)) {
        for (row in ThemeId.entries.chunked(if (twoPane) 5 else 2)) {
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                for (theme in row) {
                    val words = WordCatalog.wordsByTheme(theme)
                    val readable = words.count { WordCatalog.isDecodableAt(it, unlockedStep) }
                    RoomCard(
                        theme = theme,
                        contentDescription = "${theme.spokenRoom}, $readable mots lisibles sur ${words.size}",
                        onClick = { onOpenRoom(theme) },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
            }
        }
    }
}

/** Les familles les plus parlantes pour un enfant qui ne lit pas encore. */
private val IMAGIER_SAMPLES = listOf(ThemeId.ANIMAUX, ThemeId.NOURRITURE, ThemeId.TRANSPORTS, ThemeId.NATURE)

/** L'imagier en petit : quatre de ses cartes, telles qu'on les retrouve sur l'écran qui s'ouvre, en ligne si la place est large. */
@Composable
internal fun ImagierArt(modifier: Modifier = Modifier) = BoxWithConstraints(modifier) {
    val inLine = maxWidth > maxHeight * 1.8f
    FitInside {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (row in IMAGIER_SAMPLES.chunked(if (inLine) 4 else 2)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (theme in row) {
                        val paper = ROOM_COLORS.getValue(theme).tile
                        // Des vignettes bordées de blanc, posées un peu de travers comme des autocollants.
                        Box(Modifier.rotate(if (IMAGIER_SAMPLES.indexOf(theme) % 3 == 0) -4f else 4f).size(78.dp).card(shape = RoundedCornerShape(20.dp)).padding(5.dp)) {
                            Box(Modifier.fillMaxSize().clip(RoundedCornerShape(15.dp)).background(paper).padding(4.dp)) {
                                ROOM_RES[theme]?.let { Picture(it, Modifier.fillMaxSize(), paper = paper) }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Nom d'une famille de mots, écrit normalement : il s'adresse à l'adulte qui accompagne, pas à l'enfant. */
@Composable
internal fun RoomName(theme: ThemeId, fontSize: TextUnit, modifier: Modifier = Modifier) = Text(
    theme.label,
    color = LocalKlemo.current.text,
    fontSize = fontSize,
    lineHeight = fontSize * 1.15f,
    fontWeight = FontWeight.SemiBold,
    textAlign = TextAlign.Center,
    maxLines = 1,
    modifier = modifier,
)

/** Une pièce : sa photo posée sur un papier à sa couleur, la même que derrière son imagier, et son nom pour l'adulte. */
@Composable
private fun RoomCard(theme: ThemeId, contentDescription: String, onClick: () -> Unit, modifier: Modifier) {
    val paper = ROOM_COLORS.getValue(theme).tile
    ToyKey(
        contentDescription = contentDescription,
        onClick = onClick,
        color = paper,
        shape = RoundedCornerShape(adaptive(phone = 28.dp, tablet = 36.dp)),
        rippleColor = Color.White,
        contentPadding = adaptive(phone = 8.dp, tablet = 14.dp),
        modifier = modifier,
    ) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            ROOM_RES[theme]?.let { Picture(it, Modifier.weight(1f).fillMaxWidth(), paper = paper) }
            RoomName(theme, fontSize = adaptive(phone = 17.sp, compact = 16.sp, tablet = 24.sp), modifier = Modifier.padding(top = 2.dp))
        }
    }
}
