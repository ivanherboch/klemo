package com.ivanherboch.klemo.feature.exercise

import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.Window
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.ivanherboch.klemo.content.ExerciseSessionState
import java.io.ByteArrayOutputStream
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

/**
 * Pour que les parents revoient les derniers jeux tels que l'enfant les a vus : une image une fois la question à l'écran, une autre une fois la réponse trouvée ou montrée.
 * [album] dit où ranger l'image, ou rien si les parents ne l'ont pas demandé. L'enfant ne voit rien, et rien n'attend.
 */
@Composable
internal fun KeepPictures(session: ExerciseSessionState, album: suspend (after: Boolean) -> ((jpeg: ByteArray) -> Unit)?) {
    val window = LocalActivity.current?.window ?: return
    LaunchedEffect(session.index, session.current, session.isSettled) {
        if (session.finished) return@LaunchedEffect
        val keep = album(session.isSettled) ?: return@LaunchedEffect
        delay(if (session.isSettled) ANSWER_MS else QUESTION_MS)
        window.picture()?.let(keep)
    }
}

/** L'écran en petit, hors du fil de l'écran ; nul s'il n'est pas encore dessiné, ou plus. */
private suspend fun Window.picture(): ByteArray? = withContext(Dispatchers.Default) {
    val (width, height) = peekDecorView()?.run { width to height } ?: return@withContext null
    val shrink = SHORT_SIDE.toFloat() / minOf(width, height).coerceAtLeast(1)
    val bitmap = Bitmap.createBitmap((width * shrink).toInt().coerceAtLeast(1), (height * shrink).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
    val copied = suspendCancellableCoroutine { copy ->
        try {
            PixelCopy.request(this@picture, bitmap, { copy.resume(it == PixelCopy.SUCCESS) }, Handler(Looper.getMainLooper()))
        } catch (_: IllegalArgumentException) {
            copy.resume(false)
        }
    }
    if (copied) ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.JPEG, QUALITY, it) }.toByteArray() else null
}

/** Le temps que les cartes arrivent et se posent. */
private const val QUESTION_MS = 1_200L

/** Le temps que la réponse s'éclaire : Léo ne passe jamais à la suite plus tôt. */
private const val ANSWER_MS = 500L

/** En points d'image, le petit côté : de quoi relire l'écran, en 50 Ko environ. */
private const val SHORT_SIDE = 480
private const val QUALITY = 75
