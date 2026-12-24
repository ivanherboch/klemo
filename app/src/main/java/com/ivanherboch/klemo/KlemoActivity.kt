package com.ivanherboch.klemo

import android.content.Intent
import android.graphics.Color
import android.media.AudioManager
import android.os.Bundle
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

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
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
                        KlemoRoot(container)
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        container.launcherIcon.onShown()
    }

    override fun onStop() {
        if (!isChangingConfigurations) container.launcherIcon.onLeft()
        super.onStop()
    }

    /** Tout ce que Klémo ouvre lui-même passe par ici : choix d'un fichier, installation d'une voix ou d'une mise à jour, partage. */
    @Deprecated("Remplacé par registerForActivityResult, qui passe lui aussi par ici")
    override fun startActivityForResult(intent: Intent, requestCode: Int, options: Bundle?) {
        @Suppress("DEPRECATION")
        super.startActivityForResult(intent, requestCode, options)
        container.parentDoor.onDetour()
    }

    override fun onDestroy() {
        if (isFinishing) container.release()
        super.onDestroy()
    }
}
