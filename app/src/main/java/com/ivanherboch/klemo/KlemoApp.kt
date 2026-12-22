package com.ivanherboch.klemo

import android.app.Application
import android.content.Context
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.ivanherboch.klemo.feature.VoiceLabViewModel
import com.ivanherboch.klemo.ui.Feedback
import com.ivanherboch.klemo.voice.AndroidVoice
import com.ivanherboch.klemo.voice.DataStoreVoiceReviewStore
import com.ivanherboch.klemo.voice.Voice
import com.ivanherboch.klemo.voice.VoiceReviewStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Conteneur de dépendances (injection manuelle, sans framework) : une seule instance de chaque service,
 * créée à la demande. Les ViewModels ne reçoivent que des interfaces ([Voice], [VoiceReviewStore]).
 */
class AppContainer(context: Context, val scope: CoroutineScope) {
    private val appContext = context.applicationContext
    private val voiceLazy = lazy { AndroidVoice(appContext) }
    val voice: Voice get() = voiceLazy.value
    val reviewStore: VoiceReviewStore by lazy { DataStoreVoiceReviewStore(appContext, scope) }
    private val feedbackLazy = lazy { Feedback(appContext) }
    val feedback: Feedback by feedbackLazy

    /** Libère la synthèse vocale et le lecteur audio en fin d'activité. */
    fun release() {
        if (voiceLazy.isInitialized()) voiceLazy.value.close()
        if (feedbackLazy.isInitialized()) feedbackLazy.value.close()
    }
}

class KlemoApp : Application() {
    /** Portée applicative : les écritures d'avis ne sont pas annulées à la fermeture d'une feuille. */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val container by lazy { AppContainer(this, scope) }
    val feedback get() = container.feedback
}

/** Fabrique unique des ViewModels de l'application, alimentée par l'[AppContainer]. */
object KlemoViewModels {
    private fun CreationExtras.container(): AppContainer =
        (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as KlemoApp).container

    val Factory: ViewModelProvider.Factory = viewModelFactory {
        initializer {
            val c = container()
            VoiceLabViewModel(c.voice, c.reviewStore)
        }
    }
}
