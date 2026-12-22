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

/**
 * Rôle d'un accent :
 * - [text] : texte, icône ou bordure posés sur une surface du thème (≥ 4,5:1) ;
 * - [fill] : couleur de remplissage d'un bouton principal ;
 * - [onFill] : texte posé sur ce remplissage (≥ 4,5:1).
 */
data class AccentRole(val text: Color, val fill: Color, val onFill: Color)

/**
 * Palette sémantique Klémo (style « mode enfant » de ChessDuck).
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

    /** Rôle correspondant à une couleur d'accent de base (or, vert, bleu, rouge) ; neutre si null. */
    fun role(accent: Color?): AccentRole = when (accent) {
        null -> neutralRole
        gold -> goldRole
        green -> greenRole
        blue -> blueRole
        red -> redRole
        else -> AccentRole(accent, accent, if (accent.luminance() > 0.4f) Color(0xFF1F3B57) else Color.White)
    }
}

/**
 * Échelle des rayons de coins Klémo : petits éléments, contrôles, conteneurs et cartes blanches (24 dp).
 */
object KlemoRadius {
    val S = 8.dp
    val M = 12.dp
    val L = 16.dp
    val Card = 24.dp
}

/** Palette principale de Klémo : ciel très doux, surfaces blanches, encre marine et or des clés. */
val KlemoSkyColors = KlemoColors(
    bg = Color(0xFFEBF6FF),
    surface = Color(0xFFFFFFFF),
    surfaceSubtle = Color(0xFFF4FAFF),
    surfaceHi = Color(0xFFD6ECFF),
    text = Color(0xFF1F3B57),
    muted = Color(0xFF4A6785),
    outline = Color(0xFF9CC9F0),
    outlineStrong = Color(0xFF4A6785),
    gold = Color(0xFFF59E0B),
    green = Color(0xFF237A36),
    blue = Color(0xFF0369A1),
    red = Color(0xFFD93829),
    select = Color(0xFFFF9F1C),
    goldRole = AccentRole(Color(0xFF8A5A00), Color(0xFFF59E0B), Color(0xFF1F3B57)),
    greenRole = AccentRole(Color(0xFF17602A), Color(0xFF237A36), Color.White),
    blueRole = AccentRole(Color(0xFF075985), Color(0xFF0369A1), Color.White),
    redRole = AccentRole(Color(0xFFA12A1E), Color(0xFFD93829), Color.White),
)

// Couleurs 3D des boutons pilules (face / tranche basse de 6 dp) : texte blanc ≥ 4,5:1 sur chaque face.
val KlemoBlue = Color(0xFF0369A1) to Color(0xFF024B73)
val KlemoOrange = Color(0xFFC2410C) to Color(0xFF8F300A)
val KlemoCoral = Color(0xFFD93829) to Color(0xFF9E281D)
val KlemoGreen = Color(0xFF237A36) to Color(0xFF175326)

// État désactivé des boutons pilules.
val KlemoPillDisabledFace = Color(0xFFDCEAF6)
val KlemoPillDisabledEdge = Color(0xFFC3D7EA)
val KlemoPillDisabledInk = Color(0xFF4A6785)

val LocalKlemo = staticCompositionLocalOf { KlemoSkyColors }

/** Police imposée à tous les textes (Fredoka par défaut dans Klémo). */
val LocalKlemoFont = staticCompositionLocalOf<FontFamily?> { null }

/**
 * Mise en page à deux colonnes (tablette ou téléphone en paysage) : source de vérité unique, calculée
 * une fois à la racine à partir de la taille de la fenêtre.
 */
val LocalIsTwoPane = staticCompositionLocalOf { false }

/** Règle unique : la fenêtre est nettement plus large que haute (tablette ou téléphone en paysage). */
fun isTwoPane(width: Dp, height: Dp): Boolean = width > height * 1.15f

/**
 * Paysage compact (téléphone tourné) : deux colonnes, mais moins de 480 dp de haut.
 */
val LocalCompactHeight = staticCompositionLocalOf { false }

fun isCompactHeight(height: Dp): Boolean = height < 480.dp

/** Police Fredoka (Google Fonts, licence OFL), en graisses variables. */
@OptIn(ExperimentalTextApi::class)
val Fredoka = FontFamily(
    Font(R.font.fredoka, FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
    Font(R.font.fredoka, FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
    Font(R.font.fredoka, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
    Font(R.font.fredoka, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
    Font(R.font.fredoka, FontWeight.Black, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
)

/** Chiffres tabulaires : compteurs et vitesses restent alignés. */
const val TNUM = "tnum"

/** Échelle typographique Material 3 de Klémo ; aucun texte sous 11 sp. */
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
    primaryContainer = c.goldRole.fill.copy(alpha = 0.18f).compositeOver(c.surface),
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

/** Thème Klémo : palette ciel lumineuse et police Fredoka partout. */
@Composable
fun KlemoTheme(
    colors: KlemoColors = KlemoSkyColors,
    font: FontFamily = Fredoka,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalKlemo provides colors, LocalKlemoFont provides font) {
        MaterialTheme(colorScheme = schemeOf(colors), typography = klemoTypography(font), content = content)
    }
}
