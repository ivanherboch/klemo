package com.ivanherboch.klemo

import android.content.Intent
import android.content.IntentSender
import android.graphics.Color
import android.media.AudioManager
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.ivanherboch.klemo.ui.KlemoTheme
import com.ivanherboch.klemo.ui.LocalCompactHeight
import com.ivanherboch.klemo.ui.LocalFeedback
import com.ivanherboch.klemo.ui.LocalIsTablet
import com.ivanherboch.klemo.ui.LocalIsTwoPane
import com.ivanherboch.klemo.ui.isCompactHeight
import com.ivanherboch.klemo.ui.isTablet
import com.ivanherboch.klemo.ui.isTwoPane

/** Activité unique de Klémo : prépare la fenêtre, puis laisse la place à [KlemoRoot]. Les deux icônes du manifeste l'ouvrent. */
class KlemoActivity : ComponentActivity() {
    private val container get() = (application as KlemoApp).container

    /** L'enfant et ses réglages sont lus : le premier écran est prêt. */
    private var ready = false

    override fun onCreate(savedInstanceState: Bundle?) {
        val openedAt = SystemClock.uptimeMillis()
        // L'accueil remplace directement l'écran de lancement, sans page d'attente entre les deux. Jamais plus de [LONGEST_SPLASH_MS].
        installSplashScreen().setKeepOnScreenCondition { !ready && SystemClock.uptimeMillis() - openedAt < LONGEST_SPLASH_MS }
        container.warmUp()
        super.onCreate(savedInstanceState)
        // Les touches de volume règlent toujours la voix de Léo, jamais la sonnerie.
        volumeControlStream = AudioManager.STREAM_MUSIC
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        setContent {
            KlemoTheme {
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    CompositionLocalProvider(
                        LocalIsTwoPane provides isTwoPane(maxWidth, maxHeight),
                        LocalCompactHeight provides isCompactHeight(maxHeight),
                        LocalIsTablet provides isTablet(maxWidth, maxHeight),
                        LocalFeedback provides container.feedback,
                    ) {
                        KlemoRoot(container, onReady = { ready = true })
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        container.launcherIcon.onShown()
        container.sync.onShown(true)
    }

    override fun onStop() {
        if (!isChangingConfigurations) {
            container.launcherIcon.onLeft()
            container.sync.onShown(false)
        }
        super.onStop()
    }

    /** Tout ce que Klémo ouvre lui-même passe par ici : choix d'un fichier, installation d'une voix ou d'une mise à jour, partage. */
    @Deprecated("Remplacé par registerForActivityResult, qui passe lui aussi par ici")
    override fun startActivityForResult(intent: Intent, requestCode: Int, options: Bundle?) {
        @Suppress("DEPRECATION")
        super.startActivityForResult(intent, requestCode, options)
        container.parentDoor.onDetour()
    }

    /** L'écran où Google demande l'accord des parents. */
    @Deprecated("Remplacé par registerForActivityResult, qui passe lui aussi par ici")
    override fun startIntentSenderForResult(intent: IntentSender, requestCode: Int, fillInIntent: Intent?, flagsMask: Int, flagsValues: Int, extraFlags: Int, options: Bundle?) {
        @Suppress("DEPRECATION")
        super.startIntentSenderForResult(intent, requestCode, fillInIntent, flagsMask, flagsValues, extraFlags, options)
        container.parentDoor.onDetour()
    }

    override fun onDestroy() {
        if (isFinishing) container.release()
        super.onDestroy()
    }

    private companion object {
        const val LONGEST_SPLASH_MS = 2_000L
    }
}
