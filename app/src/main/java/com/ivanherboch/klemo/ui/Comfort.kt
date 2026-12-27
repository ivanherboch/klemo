package com.ivanherboch.klemo.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import com.ivanherboch.klemo.data.LetterStyle

/** Vrai si les parents ont demandé le confort de lecture pour l'enfant qui joue. */
val LocalReadingComfort = staticCompositionLocalOf { false }

/** L'espace en plus entre les lettres : la part d'une lettre qui aide un enfant dyslexique sans défaire le mot (Zorzi et ses collègues, 2012). */
private val ROOMY = 0.12.em

/** L'espace entre les lettres de [text]. En cursive, elles se tiennent, et une lettre seule n'a pas de voisine : rien n'y change. */
@Composable
@ReadOnlyComposable
internal fun letterSpacing(text: CharSequence, style: LetterStyle, usual: TextUnit = TextUnit.Unspecified): TextUnit =
    if (LocalReadingComfort.current && style != LetterStyle.CURSIVE && text.length > 1 && text.any(Char::isLetter)) ROOMY else usual

/** Pour ce qui n'est là que pour faire joli : les confettis, la promenade d'un jeu à l'autre, les petits bonds. Ce qui montre un geste ou une réponse bouge toujours. */
@Composable
internal fun rememberDecorEnabled(): Boolean = rememberAnimationsEnabled() && !LocalReadingComfort.current
