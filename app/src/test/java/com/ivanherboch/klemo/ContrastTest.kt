package com.ivanherboch.klemo

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.ivanherboch.klemo.ui.KlemoBlue
import com.ivanherboch.klemo.ui.KlemoColors
import com.ivanherboch.klemo.ui.KlemoConsonant
import com.ivanherboch.klemo.ui.KlemoCoral
import com.ivanherboch.klemo.ui.KlemoGreen
import com.ivanherboch.klemo.ui.KlemoKeyBg
import com.ivanherboch.klemo.ui.KlemoKeyInk
import com.ivanherboch.klemo.ui.KlemoOrange
import com.ivanherboch.klemo.ui.KlemoPaperColors
import com.ivanherboch.klemo.ui.KlemoPeachBg
import com.ivanherboch.klemo.ui.KlemoPillDisabledFace
import com.ivanherboch.klemo.ui.KlemoPillDisabledInk
import com.ivanherboch.klemo.ui.KlemoSpeakBg
import com.ivanherboch.klemo.ui.KlemoSuccessBg
import com.ivanherboch.klemo.ui.KlemoSuccessInk
import com.ivanherboch.klemo.ui.KlemoVowelBg
import com.ivanherboch.klemo.ui.KlemoVowelInk
import com.ivanherboch.klemo.ui.ROOM_COLORS
import com.ivanherboch.klemo.ui.SyllableKeyActiveBg
import com.ivanherboch.klemo.ui.SyllableKeyActiveInk
import com.ivanherboch.klemo.ui.SyllableKeyEvenBg
import com.ivanherboch.klemo.ui.SyllableKeyEvenInk
import com.ivanherboch.klemo.ui.SyllableKeyOddBg
import com.ivanherboch.klemo.ui.SyllableKeyOddInk
import com.ivanherboch.klemo.ui.SyllableKeySilent
import com.ivanherboch.klemo.ui.World
import com.ivanherboch.klemo.ui.Outside
import com.ivanherboch.klemo.ui.landOf
import com.ivanherboch.klemo.content.Moment
import org.junit.Assert.assertTrue
import org.junit.Test

/** Contrastes WCAG 2.1 AA : palette Klémo, boutons, univers, touches-syllabes et 10 pièces. */
class ContrastTest {
    private val failures = ArrayList<String>()

    private fun contrast(a: Color, b: Color): Float {
        val la = a.luminance()
        val lb = b.luminance()
        return (maxOf(la, lb) + 0.05f) / (minOf(la, lb) + 0.05f)
    }

    private fun Color.over(bg: Color): Color = Color(
        red * alpha + bg.red * (1 - alpha),
        green * alpha + bg.green * (1 - alpha),
        blue * alpha + bg.blue * (1 - alpha),
        1f,
    )

    private fun check(name: String, fg: Color, bg: Color, min: Float = 4.5f) {
        val r = contrast(fg, bg)
        if (r < min) failures.add("$name : %.2f < %.1f".format(r, min))
    }

    private fun palette(tag: String, c: KlemoColors) {
        val surfaces = mapOf(
            "bg" to c.bg,
            "surface" to c.surface,
            "surfaceSubtle" to c.surfaceSubtle,
            "surfaceHi" to c.surfaceHi,
        )
        for ((sn, s) in surfaces) {
            check("$tag texte/$sn", c.text, s)
            check("$tag secondaire/$sn", c.muted, s)
            check("$tag bordure interactive/$sn", c.outlineStrong, s, 3f)
        }
        val roles = mapOf(
            "or" to c.goldRole,
            "vert" to c.greenRole,
            "bleu" to c.blueRole,
            "rouge" to c.redRole,
        )
        for ((rn, r) in roles) {
            for ((sn, s) in surfaces) check("$tag accent $rn/$sn", r.text, s)
            check("$tag $rn texte sur remplissage", r.onFill, r.fill)
            for ((sn, s) in surfaces.filterKeys { it != "surfaceHi" }) {
                check("$tag tonal $rn/$sn", r.text, r.fill.copy(alpha = 0.14f).over(s))
            }
        }
    }

    @Test
    fun klemoPaletteAndRoomsAndSyllableKeysMeetWcagAA() {
        val ink = KlemoPaperColors.text
        palette("Klémo", KlemoPaperColors)
        for ((name, color) in mapOf("bleu" to KlemoBlue, "orange" to KlemoOrange, "corail" to KlemoCoral, "vert" to KlemoGreen)) {
            check("Bouton $name", Color.White, color)
        }
        check("Bouton désactivé", KlemoPillDisabledInk, KlemoPillDisabledFace)

        for (world in World.entries) for (season in listOf(Moment.SPRING, Moment.SUMMER, Moment.AUTUMN, Moment.WINTER)) {
            val land = landOf(world, Outside(season))
            check("Pays $world ($season), encre/sol", ink, land.ground)
            // Les touches de la barre haute se détachent du ciel, la flèche verte du sol.
            check("Pays $world ($season), touche bleue/ciel", KlemoBlue, land.sky.first(), 2.8f)
            check("Pays $world ($season), flèche verte/sol", KlemoGreen, land.ground, 2.8f)
        }
        for (world in listOf(World.LETTERS, World.EARS, World.SYLLABLES, World.WORDS, World.HOUSE, World.NUMBERS, World.TOYS)) check("Carte $world, encre", ink, world.tile)
        for ((name, color) in mapOf("bleu" to KlemoBlue, "orange" to KlemoOrange)) {
            check("Carte des lettres, $name", color, World.LETTERS.tile, 3f)
        }
        for ((theme, room) in ROOM_COLORS) {
            check("Pièce ${theme.label}, avancée/blanc", room.accent, Color.White, 3f)
            check("Pièce ${theme.label}, encre/page", ink, room.page)
            check("Pièce ${theme.label}, nom/carte", ink, room.tile)
        }

        check("Réussite", KlemoSuccessInk, KlemoSuccessBg)
        check("À revoir", ink, KlemoPeachBg)
        check("Clé gagnée", KlemoKeyInk, KlemoKeyBg)
        check("Voyelle", KlemoVowelInk, KlemoVowelBg)
        check("Pastille haut-parleur", KlemoBlue, KlemoSpeakBg, 3f)
        check("Consonne à glisser (grande lettre)", ink, KlemoConsonant)

        check("Touche-syllabe paire", SyllableKeyEvenInk, SyllableKeyEvenBg)
        check("Touche-syllabe paire muette", SyllableKeySilent, SyllableKeyEvenBg)
        check("Touche-syllabe impaire", SyllableKeyOddInk, SyllableKeyOddBg)
        check("Touche-syllabe impaire muette", SyllableKeySilent, SyllableKeyOddBg)
        check("Touche-syllabe active", SyllableKeyActiveInk, SyllableKeyActiveBg)
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }
}
