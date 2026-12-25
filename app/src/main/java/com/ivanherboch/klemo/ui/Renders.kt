package com.ivanherboch.klemo.ui

import android.content.res.Resources
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.res.imageResource
import java.util.concurrent.ConcurrentHashMap

/**
 * Les dessins modelés en 3D : Léo, le ciel, les objets des cartes et les paysages de l'accueil (`scripts/dessins`). Chacun est lu une seule fois, puis gardé ;
 * des paysages, bien plus grands, on ne garde que le dernier. Lisible de n'importe quel fil : l'application les prépare au démarrage, hors du fil de l'écran.
 */
internal object Renders {
    private lateinit var resources: Resources
    private val kept = ConcurrentHashMap<Int, ImageBitmap>()
    private var landscape: Pair<Int, ImageBitmap>? = null

    fun open(resources: Resources) {
        this.resources = resources
    }

    operator fun get(@DrawableRes res: Int): ImageBitmap = kept.getOrPut(res) { read(res) }

    @Synchronized
    fun landscape(@DrawableRes res: Int): ImageBitmap = landscape?.takeIf { it.first == res }?.second ?: read(res).also { landscape = res to it }

    // Avec ses copies réduites, une image reste nette même dessinée toute petite.
    private fun read(res: Int) = ImageBitmap.imageResource(resources, res).also { it.asAndroidBitmap().setHasMipMap(true) }
}

/** Dessine [image] dans le rectangle de coin ([x], [y]), au demi-pixel près. */
internal fun DrawScope.render(image: ImageBitmap, x: Float, y: Float, width: Float, height: Float, alpha: Float = 1f) = withTransform({
    translate(x, y)
    scale(width / image.width, height / image.height, Offset.Zero)
}) { drawImage(image, alpha = alpha) }

/** Un de ces dessins, en entier et sans le déformer, au milieu de la place donnée par [modifier]. */
@Composable
internal fun Render(@DrawableRes res: Int, modifier: Modifier = Modifier) = Canvas(modifier) {
    val image = Renders[res]
    val fit = minOf(size.width / image.width, size.height / image.height)
    render(image, (size.width - image.width * fit) / 2f, (size.height - image.height * fit) / 2f, image.width * fit, image.height * fit)
}
