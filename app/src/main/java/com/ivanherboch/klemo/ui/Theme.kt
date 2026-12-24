package com.ivanherboch.klemo.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivanherboch.klemo.R
import com.ivanherboch.klemo.content.SessionMode
import com.ivanherboch.klemo.content.ThemeId
import com.ivanherboch.klemo.data.LetterStyle
import java.util.Locale

/**
 * Rôle d'un accent :
 * - [text] : texte, icône ou bordure posés sur une surface du thème (≥ 4,5:1) ;
 * - [fill] : couleur de remplissage d'un bouton principal ;
 * - [onFill] : texte posé sur ce remplissage (≥ 4,5:1).
 */
data class AccentRole(val text: Color, val fill: Color, val onFill: Color)

/** Une pièce de la maison : [tile] sur le plan de la maison, [page] derrière son imagier, [accent] pour son avancée. */
data class RoomColors(val tile: Color, val page: Color, val accent: Color)

/**
 * Palette sémantique Klémo.
 * Les couleurs de base [gold], [green], [blue], [red] servent aux éléments graphiques ;
 * tout texte d'accent passe par [goldText], [greenText]… ou par [role], qui garantissent le contraste WCAG AA.
 */
data class KlemoColors(
    val bg: Color,
    val surface: Color,
    val surfaceSubtle: Color,
    val surfaceHi: Color,
    val text: Color,
    val muted: Color,
    /** Bordures décoratives (cartes blanches). */
    val outline: Color,
    /** Bordures de composants interactifs (≥ 3:1 sur les surfaces). */
    val outlineStrong: Color,
    val gold: Color,
    val green: Color,
    val blue: Color,
    val red: Color,
    val select: Color,
    val goldRole: AccentRole,
    val greenRole: AccentRole,
    val blueRole: AccentRole,
    val redRole: AccentRole,
) {
    val goldText get() = goldRole.text
    val greenText get() = greenRole.text
    val blueText get() = blueRole.text
    val redText get() = redRole.text

    val neutralRole get() = AccentRole(text, surfaceHi, text)

    fun role(accent: Color?): AccentRole = when (accent) {
        null -> neutralRole
        gold -> goldRole
        green -> greenRole
        blue -> blueRole
        red -> redRole
        else -> AccentRole(accent, accent, if (accent.luminance() > 0.4f) Color(0xFF232A4D) else Color.White)
    }
}

/** Échelle des rayons de coins Klémo. */
object KlemoRadius {
    val M = 14.dp
    val L = 20.dp
    val Card = 32.dp
}

/**
 * Couleurs franches de jouets, fonds pâles, encre bleu nuit. Leur épaisseur et leur lumière viennent de `Relief.kt`, et de nulle part ailleurs.
 * Une bordure signale toujours un état (choisi, juste, à remplir), jamais une décoration.
 */
val KlemoPaperColors = KlemoColors(
    bg = Color(0xFFF1F4FB),
    surface = Color(0xFFFFFFFF),
    surfaceSubtle = Color(0xFFF6F8FD),
    surfaceHi = Color(0xFFE3E9F7),
    text = Color(0xFF232A4D),
    muted = Color(0xFF555E85),
    outline = Color(0xFFD2D9EB),
    outlineStrong = Color(0xFF6B749B),
    gold = Color(0xFFFFC940),
    green = Color(0xFF1E8449),
    blue = Color(0xFF2F62D9),
    red = Color(0xFFD6362B),
    select = Color(0xFFF07A24),
    goldRole = AccentRole(Color(0xFF765000), Color(0xFFFFC940), Color(0xFF232A4D)),
    greenRole = AccentRole(Color(0xFF12623A), Color(0xFF1E8449), Color.White),
    blueRole = AccentRole(Color(0xFF234CB0), Color(0xFF2F62D9), Color.White),
    redRole = AccentRole(Color(0xFF9F261D), Color(0xFFD6362B), Color.White),
)

/**
 * Un univers de jeu garde sa couleur de l'accueil jusqu'au dernier écran : l'enfant sait où il est sans lire.
 * [tile] : sa carte sur l'accueil ; [page] : le fond de ses écrans.
 */
enum class World(val tile: Color, val page: Color) {
    HOME(Color(0xFFFFFFFF), Color(0xFFF1F4FB)),
    /** La séance du bouton vert « Jouer ». */
    PLAY(Color(0xFF1E8449), Color(0xFFD9F1E3)),
    LETTERS(Color(0xFFFFC940), Color(0xFFFFEFC4)),
    SYLLABLES(Color(0xFFFF9C86), Color(0xFFFFE1D9)),
    WORDS(Color(0xFF8CC6F7), Color(0xFFD8ECFD)),
    HOUSE(Color(0xFFB9A6F3), Color(0xFFE8E2FD)),
    EARS(Color(0xFF74D0C8), Color(0xFFD5F2EF)),
    NUMBERS(Color(0xFFF8A5CB), Color(0xFFFDE3EF)),
    SLATE(Color(0xFFB4DC74), Color(0xFFE8F5D2)),
    /** Le même bleu que les mots du CP : ils ne se rangent pas sur la même étagère, et ne se voient jamais ensemble. */
    TOYS(Color(0xFF8CC6F7), Color(0xFFD8ECFD)),
}

val SessionMode.world: World
    get() = when (this) {
        SessionMode.GUIDED -> World.PLAY
        SessionMode.LETTERS -> World.LETTERS
        SessionMode.SYLLABLES -> World.SYLLABLES
        SessionMode.WORDS -> World.WORDS
        SessionMode.EARS -> World.EARS
        SessionMode.NUMBERS -> World.NUMBERS
        // Les jeux du monde s'ouvrent depuis l'imagier.
        SessionMode.DISCOVER -> World.HOUSE
        SessionMode.WRITING -> World.SLATE
        SessionMode.TOYS -> World.TOYS
    }

/** Les 10 pièces : chaque photo est teintée par sa carte, l'accent reste lisible sur le blanc (≥ 3:1, voir ContrastTest). */
val ROOM_COLORS: Map<ThemeId, RoomColors> = mapOf(
    ThemeId.ANIMAUX to RoomColors(Color(0xFFCBEDD5), Color(0xFFDDF4E4), Color(0xFF2B9457)),
    ThemeId.MAISON to RoomColors(Color(0xFFD0E2FC), Color(0xFFDFEBFD), Color(0xFF3B7BE0)),
    ThemeId.NOURRITURE to RoomColors(Color(0xFFFFDDBB), Color(0xFFFFEAD5), Color(0xFFD66A12)),
    ThemeId.CORPS to RoomColors(Color(0xFFFFD3D8), Color(0xFFFFE4E7), Color(0xFFDB4A5E)),
    ThemeId.VETEMENTS to RoomColors(Color(0xFFDDD4FB), Color(0xFFEAE4FD), Color(0xFF7C5FDB)),
    ThemeId.ECOLE to RoomColors(Color(0xFFFFE7A3), Color(0xFFFFF1C9), Color(0xFFA97800)),
    ThemeId.TRANSPORTS to RoomColors(Color(0xFFC7E9F8), Color(0xFFDBF1FB), Color(0xFF1C87B0)),
    ThemeId.NATURE to RoomColors(Color(0xFFDDEEB6), Color(0xFFEAF5D0), Color(0xFF64891A)),
    ThemeId.FAMILLE to RoomColors(Color(0xFFFAD2E7), Color(0xFFFCE3F0), Color(0xFFC94A8E)),
    ThemeId.COULEURS to RoomColors(Color(0xFFC3EEE5), Color(0xFFD9F5EF), Color(0xFF168A77)),
)

// Boutons : une couleur franche, une icône blanche (≥ 3:1) ou un libellé blanc (≥ 4,5:1). Le vert continue, le bleu est secondaire.
val KlemoBlue = Color(0xFF2F62D9)
val KlemoOrange = Color(0xFFC2480F)

/** Crayon de l'abécédaire : un orange franc, que l'enfant appelle bien « orange » (icône blanche ≥ 3:1). */
val KlemoPencil = Color(0xFFEA580C)
val KlemoCoral = Color(0xFFD6362B)
val KlemoGreen = Color(0xFF1E8449)

val KlemoPillDisabledFace = Color(0xFFDDE3F1)
val KlemoPillDisabledInk = Color(0xFF555E85)

// Teintes de la zone enfant : une couleur garde le même sens d'un écran à l'autre.

/** Réponse trouvée : fond et encre de la carte. */
val KlemoSuccessBg = Color(0xFFD9F1E3)
val KlemoSuccessInk = Color(0xFF12482B)

/** Clé gagnée. */
val KlemoKeyBg = Color(0xFFFFE08A)
val KlemoKeyInk = Color(0xFF6B4700)

/** « On peut toucher pour écouter » : pastilles haut-parleur. */
val KlemoSpeakBg = Color(0xFFE3EBFF)

/** Voyelle : toujours en bleu, face à la consonne encre ou orange. */
val KlemoVowelBg = Color(0xFFD6E2FF)
val KlemoVowelInk = Color(0xFF234CB0)

/** Consonne à glisser. */
val KlemoConsonant = Color(0xFFF07A24)

/** Morceaux à revoir. */
val KlemoPeachBg = Color(0xFFFFE3CF)

/** Voile bleu nuit derrière une question posée par-dessus l'écran. */
val KlemoVeil = Color(0x99232A4D)

val LocalKlemo = staticCompositionLocalOf { KlemoPaperColors }
val LocalKlemoFont = staticCompositionLocalOf<FontFamily?> { null }
val LocalIsTwoPane = staticCompositionLocalOf { false }
val LocalCompactHeight = staticCompositionLocalOf { false }
val LocalIsTablet = staticCompositionLocalOf { false }

fun isTwoPane(width: Dp, height: Dp): Boolean = width > height * 1.15f
fun isCompactHeight(height: Dp): Boolean = height < 480.dp
fun isTablet(width: Dp, height: Dp): Boolean = minOf(width, height) >= 600.dp

/** Police Outfit (Google Fonts, licence OFL) : dessin net, « a » et « g » d'écolier, « I » en simple bâton. */
@OptIn(ExperimentalTextApi::class)
val Outfit = FontFamily(
    Font(R.font.outfit, FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
    Font(R.font.outfit, FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
    Font(R.font.outfit, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
    Font(R.font.outfit, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
)

/** Cursive des classes françaises, avec ses boucles : Playwrite France Traditionnelle (Google Fonts, licence OFL). */
@OptIn(ExperimentalTextApi::class)
val PlaywriteFr = FontFamily(
    Font(R.font.playwrite_fr_trad, FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
    Font(R.font.playwrite_fr_trad, FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
    Font(R.font.playwrite_fr_trad, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
    Font(R.font.playwrite_fr_trad, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
)

/** Police associée à un style d'écriture pédagogique. */
fun fontForStyle(style: LetterStyle): FontFamily = when (style) {
    LetterStyle.CURSIVE -> PlaywriteFr
    else -> Outfit
}

/** Met en forme un texte d'apprentissage selon le style choisi (capitales, script, cursive). */
fun formatForStyle(text: String, style: LetterStyle): String = when (style) {
    LetterStyle.UPPERCASE -> text.uppercase(Locale.FRANCE)
    else -> text
}

const val TNUM = "tnum"

fun klemoTypography(font: FontFamily?): Typography {
    val f = font ?: FontFamily.Default
    fun s(size: Int, weight: FontWeight, line: Int) =
        TextStyle(fontFamily = f, fontSize = size.sp, fontWeight = weight, lineHeight = line.sp, fontFeatureSettings = TNUM)
    return Typography(
        displaySmall = s(28, FontWeight.Bold, 34),
        headlineSmall = s(22, FontWeight.Bold, 28),
        titleLarge = s(20, FontWeight.Bold, 26),
        titleMedium = s(16, FontWeight.SemiBold, 22),
        titleSmall = s(14, FontWeight.SemiBold, 20),
        bodyLarge = s(16, FontWeight.Normal, 24),
        bodyMedium = s(14, FontWeight.Normal, 20),
        bodySmall = s(12, FontWeight.Normal, 16),
        labelLarge = s(13, FontWeight.SemiBold, 18),
        labelMedium = s(12, FontWeight.Medium, 16),
        labelSmall = s(11, FontWeight.Medium, 14),
    )
}

private fun Color.compositeOver(bg: Color): Color {
    val a = alpha
    return Color(red * a + bg.red * (1 - a), green * a + bg.green * (1 - a), blue * a + bg.blue * (1 - a), 1f)
}

private fun schemeOf(c: KlemoColors): ColorScheme = lightColorScheme(
    primary = c.goldRole.fill,
    onPrimary = c.goldRole.onFill,
    primaryContainer = c.goldRole.fill.copy(alpha = 0.3f).compositeOver(c.surface),
    onPrimaryContainer = c.goldRole.text,
    secondary = c.blueRole.fill,
    onSecondary = c.blueRole.onFill,
    secondaryContainer = c.surfaceHi,
    onSecondaryContainer = c.text,
    tertiary = c.greenRole.fill,
    onTertiary = c.greenRole.onFill,
    error = c.redRole.fill,
    onError = c.redRole.onFill,
    background = c.bg,
    onBackground = c.text,
    surface = c.surface,
    onSurface = c.text,
    surfaceVariant = c.surfaceHi,
    onSurfaceVariant = c.muted,
    outline = c.outlineStrong,
    outlineVariant = c.outline,
    surfaceContainerLowest = c.bg,
    surfaceContainerLow = c.surfaceSubtle,
    surfaceContainer = c.surface,
    surfaceContainerHigh = c.surfaceHi,
    surfaceContainerHighest = c.surfaceHi,
    inverseSurface = c.text,
    inverseOnSurface = c.bg,
)

@Composable
fun KlemoTheme(
    colors: KlemoColors = KlemoPaperColors,
    font: FontFamily = Outfit,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalKlemo provides colors, LocalKlemoFont provides font) {
        MaterialTheme(colorScheme = schemeOf(colors), typography = klemoTypography(font), content = content)
    }
}
