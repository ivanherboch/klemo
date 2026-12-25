package com.ivanherboch.klemo.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.ivanherboch.klemo.content.AVATAR_RES
import com.ivanherboch.klemo.data.ChildProfile
import com.ivanherboch.klemo.data.LetterStyle
import com.ivanherboch.klemo.ui.Avatar
import com.ivanherboch.klemo.ui.ChildBackButton
import com.ivanherboch.klemo.ui.ChildRepeatButton
import com.ivanherboch.klemo.ui.KlemoBlue
import com.ivanherboch.klemo.ui.KlemoGreen
import com.ivanherboch.klemo.ui.KlemoOrange
import com.ivanherboch.klemo.ui.LocalFeedback
import com.ivanherboch.klemo.ui.LocalKlemo
import com.ivanherboch.klemo.ui.PillShape
import com.ivanherboch.klemo.ui.ToyKey
import com.ivanherboch.klemo.ui.adaptive
import com.ivanherboch.klemo.ui.fontForStyle
import com.ivanherboch.klemo.ui.forHand
import com.ivanherboch.klemo.ui.formatForStyle

/** Barre de l'accueil : cadenas des parents · prénom de l'enfant · Réécouter. */
@Composable
internal fun MenuTopBar(
    state: ChildHomeState,
    parentNews: String?,
    actions: HomeActions,
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = forHand(Arrangement.spacedBy(8.dp)),
    ) {
        ParentLockButton(news = parentNews, onClick = actions.onOpenParents)
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            state.activeProfile?.let { NameTag(it, state.letterStyle, actions.onNameTap) }
        }
        ChildRepeatButton(mediaVolumeZero = state.mediaVolumeZero, onRepeat = actions.onRepeat)
    }
}

/** Le cadenas seul, quand il n'y a plus rien d'autre à toucher. */
@Composable
internal fun ParentCorner(onOpen: () -> Unit) = Row(Modifier.fillMaxWidth(), horizontalArrangement = forHand(Arrangement.Start)) { ParentLockButton(news = null, onClick = onOpen) }

/** Au-delà, le prénom prend la place du compagnon. */
private const val LONG_NAME = 10
private val AFTER_FIRST_PART = Regex("([- ])")

/** Les couleurs des lettres du menu et des syllabes, l'une après l'autre. */
private val NAME_INKS = listOf(KlemoOrange, KlemoBlue, Color(0xFF0F766E), Color(0xFF7A3FC0))

/**
 * Le prénom de l'enfant, comme son étiquette en classe : son compagnon, puis ses lettres en couleur, dans l'écriture choisie.
 * Un appui les nomme une à une ; jamais il ne change de profil.
 */
@Composable
private fun NameTag(profile: ChildProfile, style: LetterStyle, onClick: () -> Unit) {
    val height = adaptive(phone = 52.dp, tablet = 64.dp)
    // Un prénom long prend toute la place, et un prénom composé passe à la ligne : jamais de points de suspension ni de mot coupé.
    val long = profile.name.length > LONG_NAME
    val name = formatForStyle(profile.name, style).let { if (long) it.replaceFirst(AFTER_FIRST_PART, "$1\n") else it }
    ToyKey(
        contentDescription = "Ton prénom : ${profile.name}, touche pour entendre ses lettres",
        onClick = onClick,
        shape = PillShape,
        modifier = Modifier.height(height),
    ) {
        Row(
            Modifier.padding(start = if (long) 14.dp else 5.dp, end = adaptive(phone = 14.dp, tablet = 22.dp)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(adaptive(phone = 8.dp, tablet = 12.dp)),
        ) {
            if (!long && profile.avatarId in AVATAR_RES) Avatar(profile.avatarId, size = height - 10.dp)
            BasicText(
                buildAnnotatedString {
                    var ink = 0
                    for (letter in name) {
                        val color = NAME_INKS[ink % NAME_INKS.size]
                        withStyle(SpanStyle(color = color)) { append(letter) }
                        if (letter.isLetter()) ink++
                    }
                },
                style = TextStyle(
                    fontFamily = fontForStyle(style),
                    fontWeight = FontWeight.Bold,
                    letterSpacing = if (style == LetterStyle.CURSIVE || long) 0.sp else 1.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = if (style == LetterStyle.CURSIVE) TextUnit.Unspecified else 1.1.em,
                ),
                maxLines = if (long) 2 else 1,
                softWrap = false,
                autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = adaptive(phone = 28.sp, tablet = 34.sp), stepSize = 1.sp),
                // La cursive a de longues hampes et de longs jambages : elle occupe toute la hauteur de l'étiquette.
                modifier = Modifier.weight(1f, fill = false).heightIn(max = height),
            )
        }
    }
}

/**
 * Cadenas de l'Espace parents : un appui ouvre sa porte, qui demande un nombre qu'un enfant ne sait pas lire.
 * [news] : ce qui attend les parents ; une pastille verte le signale.
 */
@Composable
private fun ParentLockButton(news: String?, onClick: () -> Unit) {
    val c = LocalKlemo.current
    val fb = LocalFeedback.current
    Box(
        Modifier
            .size(adaptive(phone = 52.dp, tablet = 58.dp))
            .clip(CircleShape)
            .background(c.surface)
            .clickable(role = Role.Button, onClickLabel = "Ouvrir") {
                fb?.key()
                onClick()
            }
            .semantics { contentDescription = if (news != null) "Espace parents, $news" else "Espace parents" },
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Rounded.Lock, contentDescription = null, tint = c.muted, modifier = Modifier.size(adaptive(phone = 24.dp, tablet = 28.dp)))
        if (news != null) {
            Box(
                Modifier
                    .align(BiasAlignment(0.55f, -0.55f))
                    .size(adaptive(phone = 12.dp, tablet = 14.dp))
                    .clip(CircleShape)
                    .background(KlemoGreen),
            )
        }
    }
}

/** Barre de l'abécédaire et de l'imagier : retour, [play] pour jouer avec ce qu'on y voit, et Réécouter. */
@Composable
internal fun SpaceTopBar(state: ChildHomeState, onBack: () -> Unit, onRepeat: () -> Unit, backTo: String = "Retour au grand menu", play: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = forHand(Arrangement.SpaceBetween),
    ) {
        ChildBackButton(onClick = onBack, contentDescription = backTo)
        play()
        ChildRepeatButton(mediaVolumeZero = state.mediaVolumeZero, onRepeat = onRepeat)
    }
}
