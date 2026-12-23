package com.ivanherboch.klemo.feature

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.ripple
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
import com.ivanherboch.klemo.ui.LocalFeedback
import com.ivanherboch.klemo.ui.LocalIsTablet
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.ROOM_COLORS
import com.ivanherboch.klemo.ui.SunnyMeadowBackdrop
import com.ivanherboch.klemo.ui.SyllableKeyEvenBorder
import com.ivanherboch.klemo.ui.SyllableKeyOddBorder
import com.ivanherboch.klemo.ui.SyllableWordDisplay
import com.ivanherboch.klemo.ui.icons.VolumeUp
import com.ivanherboch.klemo.ui.icons.VpnKey
import com.ivanherboch.klemo.ui.rememberAnimationsEnabled
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Imagier parlant d'une pièce : une seule carte à la fois (zéro défilement),
 * monde ensoleillé de Léo, touches-syllabes 3D parlantes clairement séparées de la photo,
 * onde silencieuse d'invitation, bouton ludique « lire syllabe par syllabe puis le mot entier »,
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
    onSpeakWordBySyllables: ((WordEntry) -> Unit)? = null,
) {
    BackHandler(onBack = onBack)
    val c = LocalKlemo.current
    val rc = ROOM_COLORS.getValue(theme)
    val twoPane = LocalIsTwoPane.current
    val tablet = LocalIsTablet.current
    val animEnabled = rememberAnimationsEnabled()
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val word = state.currentWord ?: return
    val isDecodable = WordCatalog.isDecodableAt(word, state.unlockedStep)

    val bounceScale = remember(word.id) { Animatable(1f) }
    var dragX by remember(word.id) { mutableFloatStateOf(0f) }
    var highlightedSyl by remember(word.id) { mutableStateOf<Int?>(null) }
    var discoverySyl by remember(word.id) { mutableStateOf<Int?>(null) }
    val swipeThresholdPx = with(density) { 72.dp.toPx() }

    LaunchedEffect(highlightedSyl) {
        if (highlightedSyl != null) {
            delay(750L)
            highlightedSyl = null
        }
    }

    // Onde visuelle silencieuse à l'ouverture pour montrer que chaque touche-syllabe est indépendante.
    LaunchedEffect(word.id, animEnabled) {
        if (animEnabled && word.syllables.size >= 2 && state.readingSyllableIndex == null && onSpeakSyllable != null) {
            delay(420L)
            for (idx in word.syllables.indices) {
                if (state.readingSyllableIndex != null || highlightedSyl != null) break
                discoverySyl = idx
                delay(260L)
            }
            discoverySyl = null
        }
    }

    fun handlePhotoTap() {
        onSpeakWord(word)
        if (animEnabled) {
            scope.launch {
                bounceScale.snapTo(1f)
                bounceScale.animateTo(1.035f, tween(90))
                bounceScale.animateTo(1f, tween(130))
            }
        }
    }

    val activeSylIdx = state.readingSyllableIndex?.takeIf { it >= 0 } ?: highlightedSyl ?: discoverySyl
    val highlightAll = state.readingSyllableIndex == -1
    val cardMaxWidth = when {
        tablet && twoPane -> 1120.dp
        tablet -> 800.dp
        else -> 640.dp
    }

    Box(Modifier.fillMaxSize()) {
        SunnyMeadowBackdrop(Modifier.fillMaxSize())

        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = if (tablet) 24.dp else 14.dp, vertical = if (tablet) 14.dp else 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (tablet) 16.dp else 12.dp),
        ) {
            // Barre haute : retour discret · barre visuelle · Réécouter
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
                        .padding(horizontal = if (tablet) 20.dp else 14.dp, vertical = if (tablet) 12.dp else 10.dp)
                        .semantics(mergeDescendants = true) {
                            contentDescription = "Mot ${state.roomIndex + 1} sur ${state.roomWords.size}"
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (isDecodable) {
                        Icon(Icons.Rounded.VpnKey, contentDescription = null, tint = c.gold, modifier = Modifier.size(if (tablet) 24.dp else 20.dp))
                    }
                    ChildProgressBar(
                        progress = (state.roomIndex + 1).toFloat() / state.roomWords.size.coerceAtLeast(1),
                        fillColor = rc.border,
                        trackColor = rc.bg,
                        modifier = Modifier.width(if (tablet) 240.dp else 120.dp),
                        height = if (tablet) 12.dp else 10.dp,
                    )
                }
                ChildRepeatButton(
                    mediaVolumeZero = state.mediaVolumeZero,
                    onRepeat = onRepeat,
                )
            }

            val cardShape = RoundedCornerShape(if (tablet) 30.dp else KlemoRadius.Card)
            val picRes = PICTURE_RES[word.pictureKey]
            val cardSwipeMod = Modifier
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

            val syllableTapHandler: ((Int, String) -> Unit)? = onSpeakSyllable?.let { cb ->
                { idx, syl ->
                    discoverySyl = null
                    highlightedSyl = idx
                    cb(word, syl)
                }
            }

            val photoZone: @Composable (Modifier) -> Unit = { m ->
                Box(
                    m
                        .clip(RoundedCornerShape(if (tablet) 22.dp else KlemoRadius.L))
                        .background(Color.White)
                        .clickable(role = Role.Button) { handlePhotoTap() }
                        .semantics { contentDescription = "${word.spokenWithArticle}, touche la photo pour écouter le mot entier" },
                    contentAlignment = Alignment.Center,
                ) {
                    if (picRes != null) {
                        Image(
                            painterResource(picRes),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(0.90f),
                        )
                    }
                    // Pastille haut-parleur sur la photo (indique le clic mot entier)
                    Box(
                        Modifier
                            .align(Alignment.TopEnd)
                            .padding(if (tablet) 12.dp else 8.dp)
                            .size(if (tablet) 40.dp else 34.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFE0F2FE))
                            .border(2.dp, Color(0xFF38BDF8), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = null,
                            tint = Color(0xFF0369A1),
                            modifier = Modifier.size(if (tablet) 22.dp else 19.dp),
                        )
                    }
                }
            }

            val wordFontSize = when {
                tablet && word.syllables.size >= 4 -> 42.sp
                tablet -> 58.sp
                word.syllables.size >= 4 -> 32.sp
                word.syllables.size == 3 -> 38.sp
                else -> 44.sp
            }

            val wordAndControls: @Composable () -> Unit = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (tablet) 18.dp else 12.dp),
                ) {
                    SyllableWordDisplay(
                        word = word,
                        style = state.letterStyle,
                        fontSize = wordFontSize,
                        showArcs = true,
                        showArticle = true,
                        highlightedSyllableIndex = activeSylIdx,
                        highlightAll = highlightAll,
                        onSyllableTap = syllableTapHandler,
                    )
                    if (word.syllables.size >= 2 && onSpeakWordBySyllables != null) {
                        ReadBySyllablesButton(
                            syllableCount = word.syllables.size,
                            tablet = tablet,
                            onClick = {
                                discoverySyl = null
                                onSpeakWordBySyllables(word)
                            },
                        )
                    }
                }
            }

            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = cardMaxWidth),
            ) {
                if (twoPane) {
                    Row(
                        Modifier
                            .fillMaxSize()
                            .then(cardSwipeMod)
                            .padding(if (tablet) 28.dp else 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (tablet) 32.dp else 24.dp),
                    ) {
                        photoZone(Modifier.weight(1f).fillMaxHeight())
                        Box(Modifier.weight(1.1f), contentAlignment = Alignment.Center) {
                            wordAndControls()
                        }
                    }
                } else {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .then(cardSwipeMod)
                            .padding(if (tablet) 26.dp else 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        photoZone(Modifier.weight(1f).fillMaxWidth())
                        Box(Modifier.padding(top = if (tablet) 22.dp else 14.dp, bottom = 4.dp), contentAlignment = Alignment.Center) {
                            wordAndControls()
                        }
                    }
                }
                // Badge clé dorée en haut à gauche sur les mots que l'enfant peut déjà lire tout seul
                if (isDecodable) {
                    Box(
                        Modifier
                            .align(Alignment.TopStart)
                            .padding(if (tablet) 20.dp else 14.dp)
                            .size(if (tablet) 46.dp else 38.dp)
                            .shadow(2.dp, CircleShape)
                            .clip(CircleShape)
                            .background(Color(0xFFFEF3C7))
                            .border(2.dp, c.gold, CircleShape)
                            .semantics { contentDescription = "Mot déchiffrable avec tes clés" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.VpnKey, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(if (tablet) 26.dp else 22.dp))
                    }
                }
            }

            // Flèches précédent / suivant ≥ 64 dp (76 dp sur tablette)
            Row(
                Modifier
                    .fillMaxWidth()
                    .widthIn(max = if (tablet) 920.dp else 640.dp),
                horizontalArrangement = Arrangement.spacedBy(if (tablet) 20.dp else 14.dp),
            ) {
                KlemoPillButton(
                    label = "",
                    colors = KlemoGreen,
                    onClick = onPrev,
                    modifier = Modifier.weight(1f),
                    height = if (tablet) 76.dp else 66.dp,
                    icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    iconSize = if (tablet) 42.dp else 36.dp,
                    contentDescription = "Mot précédent",
                )
                KlemoPillButton(
                    label = "",
                    colors = KlemoGreen,
                    onClick = onNext,
                    modifier = Modifier.weight(1f),
                    height = if (tablet) 76.dp else 66.dp,
                    icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    iconSize = if (tablet) 42.dp else 36.dp,
                    contentDescription = "Mot suivant",
                )
            }
        }
    }
}

/** Bouton ludique sans texte déclenchant la lecture syllabe par syllabe puis du mot entier. */
@Composable
private fun ReadBySyllablesButton(
    syllableCount: Int,
    tablet: Boolean,
    onClick: () -> Unit,
) {
    val fb = LocalFeedback.current
    val animEnabled = rememberAnimationsEnabled()
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val depth = 4.dp
    val targetSink = if (pressed) depth else 0.dp
    val sink by animateDpAsState(targetSink, spring(stiffness = Spring.StiffnessHigh), label = "readSylSink")
    val effectiveSink = if (animEnabled) sink else targetSink
    val pill = RoundedCornerShape(50)
    val height = if (tablet) 56.dp else 48.dp
    val dots = syllableCount.coerceIn(2, 4)

    Box(Modifier.height(height)) {
        Box(
            Modifier
                .matchParentSize()
                .padding(top = depth)
                .shadow(2.dp, pill)
                .clip(pill)
                .background(Color(0xFFC2410C)),
        )
        Row(
            Modifier
                .height(height - depth)
                .offset(y = effectiveSink)
                .clip(pill)
                .background(Color(0xFFFFF7ED))
                .border(2.5.dp, Color(0xFFFB923C), pill)
                .clickable(
                    interactionSource = source,
                    indication = ripple(color = Color(0xFFFB923C)),
                    role = Role.Button,
                ) {
                    fb?.key()
                    onClick()
                }
                .padding(horizontal = if (tablet) 20.dp else 16.dp)
                .semantics(mergeDescendants = true) {
                    contentDescription = "Écouter syllabe par syllabe puis le mot entier"
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (tablet) 10.dp else 8.dp),
        ) {
            Icon(
                Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = null,
                tint = Color(0xFFC2410C),
                modifier = Modifier.size(if (tablet) 26.dp else 22.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                repeat(dots) { idx ->
                    val dotColor = if (idx % 2 == 0) SyllableKeyEvenBorder else SyllableKeyOddBorder
                    Box(
                        Modifier
                            .size(width = if (tablet) 20.dp else 16.dp, height = if (tablet) 12.dp else 10.dp)
                            .clip(RoundedCornerShape(50))
                            .background(dotColor),
                    )
                }
            }
        }
    }
}
