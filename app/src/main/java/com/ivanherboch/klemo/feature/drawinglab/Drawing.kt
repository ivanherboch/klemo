package com.ivanherboch.klemo.feature.drawinglab

import android.annotation.SuppressLint
import android.content.res.Resources
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import com.ivanherboch.klemo.review.Judgeable
import java.util.zip.CRC32

/** Les pages du banc des dessins : quatre lots à regarder, puis tous les dessins, pour en retrouver un ou revoir un avis. */
enum class DrawingPage(val label: String) {
    WORDS("Mots"),
    THINGS("Objets"),
    SCENES("Scènes"),
    GAMES("Jeux"),
    SEARCH("Chercher"),
}

/**
 * Un dessin à juger, tel que l'enfant le voit : une carte ou un décor entier, jamais un morceau d'image.
 * [names] : ce qu'il doit faire reconnaître ; [about] : d'où il vient, si son nom ne suffit pas. [files] : ses images, sauf celles qui se jugent déjà seules.
 * [prepare] : lit d'avance ce qu'il montre ; [art] le dessine, en vignette ou en grand.
 */
@Immutable
class Drawing(
    override val id: String,
    val page: DrawingPage,
    val names: List<String>,
    val about: String? = null,
    val files: List<Int> = emptyList(),
    override val print: Int = 0,
    val prepare: (Resources) -> Unit = {},
    val art: @Composable (modifier: Modifier, large: Boolean) -> Unit = { _, _ -> },
) : Judgeable {
    val name: String get() = names.first()
}

/** L'empreinte d'une image : elle change dès que son fichier est refait. */
@SuppressLint("ResourceType")
internal fun Resources.fingerprint(@DrawableRes res: Int): Int = openRawResource(res).use { file -> CRC32().apply { update(file.readBytes()) }.value.toInt() }
