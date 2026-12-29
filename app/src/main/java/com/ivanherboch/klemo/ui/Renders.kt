package com.ivanherboch.klemo.ui

import android.content.res.Resources
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.annotation.RawRes
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.res.imageResource
import com.ivanherboch.klemo.content.Face
import java.io.InputStream
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Dessins des exercices gardés en mémoire, à 850 Ko chacun avec leurs copies réduites : de quoi couvrir deux ou trois exercices. */
private const val KEPT_DRAWINGS = 24

/** Le pays de la flèche verte et un autre, de deux bandes chacun. */
private const val KEPT_STRIPS = 4

/** Une page de vignettes du banc des dessins, à deux bandes chacune ; dix fois moins lourdes qu'en vrai. */
private const val KEPT_MINIS = 24
private const val MINI = 4

/**
 * Les dessins modelés en 3D (`scripts/dessins`). Léo, le ciel et les objets des cartes de l'accueil sont lus une seule fois, puis gardés. Des paysages, bien plus
 * grands, on ne garde que le dernier ; des deux cents dessins des exercices, les derniers vus. Lisible de n'importe quel fil : l'application les prépare hors du
 * fil de l'écran.
 */
internal object Renders {
    private lateinit var resources: Resources
    private val kept = ConcurrentHashMap<Int, ImageBitmap>()
    private val recent = LruCache<Int, ImageBitmap>(KEPT_DRAWINGS)
    private var landscape: Pair<Int, ImageBitmap>? = null
    private val lands = LruCache<Int, ImageBitmap>(KEPT_STRIPS)
    private val minis = LruCache<Int, ImageBitmap>(KEPT_MINIS)

    fun open(resources: Resources) {
        this.resources = resources
    }

    operator fun get(@DrawableRes res: Int): ImageBitmap = kept.getOrPut(res) { read(res) }

    /** Un dessin d'exercice : un objet, une scène, une étape d'histoire. Voir [image]. */
    fun drawing(@DrawableRes res: Int): ImageBitmap = recent.get(res) ?: read(res).also { recent.put(res, it) }

    @Synchronized
    fun landscape(@DrawableRes res: Int): ImageBitmap = landscape?.takeIf { it.first == res }?.second ?: read(res).also { landscape = res to it }

    /** Une des deux bandes d'un pays des jeux. Voir [Land]. */
    fun land(@DrawableRes res: Int): ImageBitmap = lands.get(res) ?: read(res).also { lands.put(res, it) }

    /** Un paysage ou une bande, quatre fois moins large : assez pour une vignette, et toute une page tient en mémoire. */
    fun mini(@DrawableRes res: Int): ImageBitmap = minis.get(res) ?: BitmapFactory.decodeResource(resources, res, BitmapFactory.Options().apply { inSampleSize = MINI }).asImageBitmap().also { minis.put(res, it) }

    /** Un fichier rangé à côté des dessins : le mouvement calculé avec eux. */
    fun raw(@RawRes res: Int): InputStream = resources.openRawResource(res)

    // Avec ses copies réduites, une image reste nette même dessinée toute petite.
    private fun read(res: Int) = ImageBitmap.imageResource(resources, res).also { it.asAndroidBitmap().setHasMipMap(true) }
}

/** Dessine [image] dans le rectangle de coin ([x], [y]), au demi-pixel près. */
internal fun DrawScope.render(image: ImageBitmap, x: Float, y: Float, width: Float, height: Float, alpha: Float = 1f, filter: ColorFilter? = null) = withTransform({
    translate(x, y)
    scale(width / image.width, height / image.height, Offset.Zero)
}) { drawImage(image, alpha = alpha, colorFilter = filter) }

/** Un dessin d'exercice, sur le carré de côté [size] et de coin ([x], [y]). */
internal fun Square.picture(@DrawableRes res: Int, x: Float = 0f, y: Float = 0f, size: Float = 1f) {
    val corner = at(x, y)
    scope.render(Renders.drawing(res), corner.x, corner.y, size * side, size * side)
}

/** Un dessin d'exercice, au milieu de la place donnée par [modifier]. */
@Composable
internal fun Drawing(@DrawableRes res: Int, modifier: Modifier = Modifier) = Canvas(modifier) { inSquare { picture(res) } }

/** Lit d'avance, hors du fil principal, les dessins de [faces], qu'on verra juste après. */
@Composable
internal fun PreloadDrawings(faces: List<Face>) = LaunchedEffect(faces) {
    withContext(Dispatchers.Default) { for (face in faces) face.images.forEach(Renders::drawing) }
}

/** Un objet de l'accueil, en entier et sans le déformer, au milieu de la place donnée par [modifier]. */
@Composable
internal fun Render(@DrawableRes res: Int, modifier: Modifier = Modifier) = Canvas(modifier) {
    val image = Renders[res]
    val fit = minOf(size.width / image.width, size.height / image.height)
    render(image, (size.width - image.width * fit) / 2f, (size.height - image.height * fit) / 2f, image.width * fit, image.height * fit)
}
