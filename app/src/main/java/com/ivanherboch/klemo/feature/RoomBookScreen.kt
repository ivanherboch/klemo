package com.ivanherboch.klemo.feature

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivanherboch.klemo.content.PICTURE_RES
import com.ivanherboch.klemo.content.ThemeId
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.content.WordEntry
import com.ivanherboch.klemo.ui.KlemoBlue
import com.ivanherboch.klemo.ui.KlemoGreen
import com.ivanherboch.klemo.ui.KlemoOrange
import com.ivanherboch.klemo.ui.KlemoPillButton
import com.ivanherboch.klemo.ui.KlemoRadius
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.ROOM_COLORS
import com.ivanherboch.klemo.ui.SyllableWordDisplay
import com.ivanherboch.klemo.ui.icons.VolumeUp
import com.ivanherboch.klemo.ui.icons.VpnKey

/**
 * Imagier parlant d'une pièce : une seule carte à la fois (zéro défilement),
 * carte photo réaliste type Montessori + article + mot syllabé (arcs + lettres muettes grisées/fines),
 * badge clé dorée si déchiffrable au niveau actuel du profil.
 */
@Composable
fun RoomBookScreen(
    theme: ThemeId,
    state: ChildHomeState,
    onBack: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSpeakWord: (WordEntry) -> Unit,
    onRepeat: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val c = LocalKlemo.current
    val rc = ROOM_COLORS.getValue(theme)
    val twoPane = LocalIsTwoPane.current
    val word = state.currentWord ?: return
    val isDecodable = WordCatalog.isDecodableAt(word, state.unlockedStep)

    Column(
        Modifier
            .fillMaxSize()
            .background(c.bg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Barre haute : retour (gauche) · compteur visuel (centre) · Réécouter ≥ 64 dp (droite)
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            KlemoPillButton(
                label = "",
                colors = KlemoOrange,
                onClick = onBack,
                modifier = Modifier.size(64.dp),
                height = 64.dp,
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Retour à la maison",
            )
            Row(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(c.surface)
                    .border(3.dp, rc.border, RoundedCornerShape(50))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (isDecodable) {
                    Icon(Icons.Rounded.VpnKey, contentDescription = null, tint = c.gold, modifier = Modifier.size(20.dp))
                }
                Text(
                    "${state.roomIndex + 1} / ${state.roomWords.size}",
                    color = rc.ink,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            KlemoPillButton(
                label = "",
                colors = KlemoBlue,
                onClick = onRepeat,
                modifier = Modifier.size(64.dp),
                height = 64.dp,
                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = "Réécouter",
            )
        }

        if (state.mediaVolumeZero) {
            VolumeZeroStrip()
        }

        val cardShape = RoundedCornerShape(KlemoRadius.Card)
        val picRes = PICTURE_RES[word.pictureKey]

        if (twoPane) {
            Row(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .shadow(6.dp, cardShape)
                    .clip(cardShape)
                    .background(c.surface)
                    .border(4.dp, rc.border, cardShape)
                    .clickable(role = Role.Button) { onSpeakWord(word) }
                    .semantics { contentDescription = "${word.spokenWithArticle}, touche pour écouter" }
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                Box(
                    Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(KlemoRadius.L)).background(Color.White),
                    contentAlignment = Alignment.Center,
                ) {
                    if (picRes != null) {
                        Image(
                            painterResource(picRes),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(0.92f),
                        )
                    }
                }
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    SyllableWordDisplay(
                        word = word,
                        style = state.letterStyle,
                        fontSize = 54.sp,
                        showArcs = true,
                        showArticle = true,
                    )
                }
            }
        } else {
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .shadow(6.dp, cardShape)
                    .clip(cardShape)
                    .background(c.surface)
                    .border(4.dp, rc.border, cardShape)
                    .clickable(role = Role.Button) { onSpeakWord(word) }
                    .semantics { contentDescription = "${word.spokenWithArticle}, touche pour écouter" }
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceEvenly,
            ) {
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(KlemoRadius.L))
                        .background(Color.White),
                    contentAlignment = Alignment.Center,
                ) {
                    if (picRes != null) {
                        Image(
                            painterResource(picRes),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(0.92f),
                        )
                    }
                }
                Box(Modifier.padding(top = 18.dp, bottom = 6.dp), contentAlignment = Alignment.Center) {
                    SyllableWordDisplay(
                        word = word,
                        style = state.letterStyle,
                        fontSize = 48.sp,
                        showArcs = true,
                        showArticle = true,
                    )
                }
            }
        }

        // Flèches précédent / suivant ≥ 64 dp
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            KlemoPillButton(
                label = "",
                colors = KlemoGreen,
                onClick = onPrev,
                modifier = Modifier.weight(1f),
                height = 66.dp,
                icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = "Mot précédent",
            )
            KlemoPillButton(
                label = "",
                colors = KlemoGreen,
                onClick = onNext,
                modifier = Modifier.weight(1f),
                height = 66.dp,
                icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Mot suivant",
            )
        }
    }
}
