package com.ivanherboch.klemo

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.ivanherboch.klemo.ui.KlemoBlue
import com.ivanherboch.klemo.ui.KlemoColors
import com.ivanherboch.klemo.ui.KlemoCoral
import com.ivanherboch.klemo.ui.KlemoGreen
import com.ivanherboch.klemo.ui.KlemoOrange
import com.ivanherboch.klemo.ui.KlemoPillDisabledFace
import com.ivanherboch.klemo.ui.KlemoPillDisabledInk
import com.ivanherboch.klemo.ui.KlemoSkyColors
import com.ivanherboch.klemo.ui.ROOM_COLORS
import com.ivanherboch.klemo.ui.SyllableKeyActiveBg
import com.ivanherboch.klemo.ui.SyllableKeyActiveInk
import com.ivanherboch.klemo.ui.SyllableKeyEvenBg
import com.ivanherboch.klemo.ui.SyllableKeyEvenInk
import com.ivanherboch.klemo.ui.SyllableKeyOddBg
import com.ivanherboch.klemo.ui.SyllableKeyOddInk
import com.ivanherboch.klemo.ui.SyllableKeyOddSilent
import org.junit.Assert.assertTrue
import org.junit.Test

/** Contrastes WCAG 2.1 AA : palette Klémo, boutons 3D, touches-syllabes et 10 familles pastel de pièces. */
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
        palette("Klémo Ciel", KlemoSkyColors)
        val pills = mapOf(
            "bleu" to KlemoBlue,
            "orange" to KlemoOrange,
            "corail" to KlemoCoral,
            "vert" to KlemoGreen,
        )
        for ((name, pair) in pills) {
            check("Bouton 3D $name", Color.White, pair.first)
        }
        check("Bouton 3D désactivé", KlemoPillDisabledInk, KlemoPillDisabledFace)

        for ((theme, rc) in ROOM_COLORS) {
            check("Pièce ${theme.label} encre/fond", rc.ink, rc.bg)
            check("Pièce ${theme.label} encre/blanc", rc.ink, Color.White)
        }
        check("Touche-syllabe paire encre/fond", SyllableKeyEvenInk, SyllableKeyEvenBg)
        check("Touche-syllabe paire muette/fond", KlemoSkyColors.muted, SyllableKeyEvenBg)
        check("Touche-syllabe impaire encre/fond", SyllableKeyOddInk, SyllableKeyOddBg)
        check("Touche-syllabe impaire muette/fond", SyllableKeyOddSilent, SyllableKeyOddBg)
        check("Touche-syllabe active encre/fond", SyllableKeyActiveInk, SyllableKeyActiveBg)
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }
}
