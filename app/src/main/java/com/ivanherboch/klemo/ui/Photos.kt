package com.ivanherboch.klemo.ui

import android.content.res.Resources
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.content.photo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Photos gardées en mémoire, à 400 Ko chacune : largement de quoi couvrir une séance et l'accueil. */
private const val KEPT_PHOTOS = 40

private val decodedPhotos = LruCache<Int, ImageBitmap>(KEPT_PHOTOS)

private fun decodedPhoto(resources: Resources, @DrawableRes res: Int): ImageBitmap =
    decodedPhotos.get(res) ?: ImageBitmap.imageResource(resources, res).also { decodedPhotos.put(res, it) }

/** Lit une photo d'avance ; à appeler hors du fil de l'écran. */
internal fun preparePhoto(resources: Resources, @DrawableRes res: Int) {
    decodedPhoto(resources, res)
}

/** Photo prête à dessiner. Lue une seule fois : la revoir ne ralentit plus l'affichage de l'écran. */
@Composable
fun rememberPhoto(@DrawableRes res: Int): Painter {
    val resources = LocalContext.current.resources
    return remember(res) { BitmapPainter(decodedPhoto(resources, res)) }
}

/** Lit d'avance, hors du fil principal, les photos des mots qu'on verra juste après : la page suivante s'affiche sans à-coup. */
@Composable
fun PreloadPhotos(wordIds: List<String>) {
    val resources = LocalContext.current.resources
    LaunchedEffect(wordIds) {
        withContext(Dispatchers.Default) {
            for (id in wordIds) WordCatalog.byId[id]?.photo?.let { decodedPhoto(resources, it) }
        }
    }
}
