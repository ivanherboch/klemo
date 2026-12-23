package com.ivanherboch.klemo.feature

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivanherboch.klemo.content.PICTURE_RES
import com.ivanherboch.klemo.content.ThemeId
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.content.WordEntry
import com.ivanherboch.klemo.ui.ChildBackButton
import com.ivanherboch.klemo.ui.ChildProgressBar
import com.ivanherboch.klemo.ui.ChildRepeatButton
import com.ivanherboch.klemo.ui.KlemoGreen
import com.ivanherboch.klemo.ui.KlemoPillButton
import com.ivanherboch.klemo.ui.KlemoRadius
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.ROOM_COLORS
import com.ivanherboch.klemo.ui.SunnyMeadowBackdrop
import com.ivanherboch.klemo.ui.SyllableWordDisplay
import com.ivanherboch.klemo.ui.icons.VolumeUp
import com.ivanherboch.klemo.ui.icons.VpnKey
import com.ivanherboch.klemo.ui.rememberAnimationsEnabled
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Imagier parlant d'une pièce : une seule carte à la fois (zéro défilement),
 * monde ensoleillé de Léo, toucher par syllabe pour entendre son découpage,
 * glisser gauche/droite ou flèches pour tourner les pages, badge clé dorée sur les mots déchiffrables.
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
    onSpeakSyllable: ((WordEntry, String) -> Unit)? = null,
) {
    BackHandler(onBack = onBack)
    val c = LocalKlemo.current
    val rc = ROOM_COLORS.getValue(theme)
    val twoPane = LocalIsTwoPane.current
    val animEnabled = rememberAnimationsEnabled()
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val word = state.currentWord ?: return
    val isDecodable = WordCatalog.isDecodableAt(word, state.unlockedStep)

    val bounceScale = remember(word.id) { Animatable(1f) }
    var dragX by remember(word.id) { mutableFloatStateOf(0f) }
    var highlightedSyl by remember(word.id) { mutableStateOf<Int?>(null) }
    val swipeThresholdPx = with(density) { 72.dp.toPx() }

    LaunchedEffect(highlightedSyl) {
        if (highlightedSyl != null) {
            delay(750L)
            highlightedSyl = null
        }
    }

    fun handleCardTap() {
        onSpeakWord(word)
        if (animEnabled) {
            scope.launch {
                bounceScale.snapTo(1f)
                bounceScale.animateTo(1.035f, tween(90))
                bounceScale.animateTo(1f, tween(130))
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        SunnyMeadowBackdrop(Modifier.fillMaxSize())

        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Barre haute : retour discret (64 dp) · barre visuelle · Réécouter ≥ 64 dp
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                ChildBackButton(
                    onClick = onBack,
                    contentDescription = "Retour à la maison",
                )
                Row(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(c.surface.copy(alpha = 0.94f))
                        .border(3.dp, rc.border, RoundedCornerShape(50))
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .semantics(mergeDescendants = true) {
                            contentDescription = "Mot ${state.roomIndex + 1} sur ${state.roomWords.size}"
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (isDecodable) {
                        Icon(Icons.Rounded.VpnKey, contentDescription = null, tint = c.gold, modifier = Modifier.size(20.dp))
                    }
                    ChildProgressBar(
                        progress = (state.roomIndex + 1).toFloat() / state.roomWords.size.coerceAtLeast(1),
                        fillColor = rc.border,
                        trackColor = rc.bg,
                        modifier = Modifier.width(120.dp),
                        height = 10.dp,
                    )
                }
                ChildRepeatButton(
                    mediaVolumeZero = state.mediaVolumeZero,
                    onRepeat = onRepeat,
                )
            }

            val cardShape = RoundedCornerShape(KlemoRadius.Card)
            val picRes = PICTURE_RES[word.pictureKey]
            val cardGestureMod = Modifier
                .graphicsLayer {
                    scaleX = bounceScale.value
                    scaleY = bounceScale.value
                    translationX = dragX * 0.35f
                }
                .shadow(6.dp, cardShape)
                .clip(cardShape)
                .background(c.surface)
                .border(4.dp, rc.border, cardShape)
                .pointerInput(word.id) {
                    detectHorizontalDragGestures(
                        onDragCancel = { dragX = 0f },
                        onDragEnd = {
                            when {
                                dragX <= -swipeThresholdPx -> onNext()
                                dragX >= swipeThresholdPx -> onPrev()
                            }
                            dragX = 0f
                        },
                        onHorizontalDrag = { change, amount ->
                            change.consume()
                            dragX += amount
                        },
                    )
                }
                .clickable(role = Role.Button) { handleCardTap() }
                .semantics { contentDescription = "${word.spokenWithArticle}, touche pour écouter" }

            val syllableTapHandler: ((Int, String) -> Unit)? = onSpeakSyllable?.let { cb ->
                { idx, syl ->
                    highlightedSyl = idx
                    cb(word, syl)
                }
            }

            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (twoPane) {
                    Row(
                        Modifier
                            .fillMaxSize()
                            .then(cardGestureMod)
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
                                highlightedSyllableIndex = highlightedSyl,
                                onSyllableTap = syllableTapHandler,
                            )
                        }
                    }
                } else {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .then(cardGestureMod)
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
                                highlightedSyllableIndex = highlightedSyl,
                                onSyllableTap = syllableTapHandler,
                            )
                        }
                    }
                }
                // Badge clé dorée en haut à gauche sur les mots que l'enfant peut déjà lire tout seul
                if (isDecodable) {
                    Box(
                        Modifier
                            .align(Alignment.TopStart)
                            .padding(14.dp)
                            .size(38.dp)
                            .shadow(2.dp, CircleShape)
                            .clip(CircleShape)
                            .background(Color(0xFFFEF3C7))
                            .border(2.dp, c.gold, CircleShape)
                            .semantics { contentDescription = "Mot déchiffrable avec tes clés" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.VpnKey, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(22.dp))
                    }
                }
                // Pastille haut-parleur discrète indiquant que la carte parle au toucher
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(14.dp)
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(rc.bg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = rc.ink, modifier = Modifier.size(20.dp))
                }
            }

            // Flèches précédent / suivant ≥ 64 dp avec grandes icônes lisibles
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                KlemoPillButton(
                    label = "",
                    colors = KlemoGreen,
                    onClick = onPrev,
                    modifier = Modifier.weight(1f),
                    height = 66.dp,
                    icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    iconSize = 36.dp,
                    contentDescription = "Mot précédent",
                )
                KlemoPillButton(
                    label = "",
                    colors = KlemoGreen,
                    onClick = onNext,
                    modifier = Modifier.weight(1f),
                    height = 66.dp,
                    icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    iconSize = 36.dp,
                    contentDescription = "Mot suivant",
                )
            }
        }
    }
}
