package com.ivanherboch.klemo

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Bundle
import android.os.Looper
import android.speech.tts.TextToSpeech
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ivanherboch.klemo.voice.AndroidVoice
import java.util.Locale
import kotlin.concurrent.thread
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.shadows.ShadowTextToSpeech

/** La vraie voix face à un moteur Android qui démarre lentement, manque, ou répond en retard. */
@RunWith(AndroidJUnit4::class)
class AndroidVoiceTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val audio = context.getSystemService(AudioManager::class.java)
    private val voice = AndroidVoice(context).apply {
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, 5, 0)
        prepare()
    }

    @After fun tearDown() = voice.close()

    private val engine get() = shadowOf(ShadowTextToSpeech.getLastTextToSpeechInstance())

    private fun frenchIsInstalled() =
        ShadowTextToSpeech.addVoice(android.speech.tts.Voice("fr-fr-local", Locale.FRANCE, 400, 200, false, emptySet()))

    private fun engineAnswers(status: Int = TextToSpeech.SUCCESS) = engine.onInitListener.onInit(status)

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    /** À l'ouverture, l'écran revérifie la voix avant que le moteur n'ait répondu : le bonjour de Léo ne doit pas se perdre. */
    @Test
    fun theGreetingWaitsForTheEngine() {
        voice.refreshStatus()
        assertNull("Rien n'est encore su des voix", voice.engineInfo.value.offlineFrenchAvailable)
        voice.speakInstruction("Bonjour Lina !")
        assertTrue(voice.speaking.value)
        assertNull(engine.lastSpokenText)

        frenchIsInstalled()
        engineAnswers()
        assertEquals("Bonjour Lina !", engine.lastSpokenText)
        assertEquals("fr-fr-local", voice.engineInfo.value.voiceName)
    }

    @Test
    fun aFailingEngineIsReportedAndNobodyWaitsForIt() {
        voice.speakInstruction("Bonjour Lina !")
        engineAnswers(TextToSpeech.ERROR)
        assertEquals(false, voice.engineInfo.value.offlineFrenchAvailable)
        assertFalse(voice.speaking.value)
    }

    /** Sans aucun moteur, Android répond avant même d'avoir rendu la main. */
    @Test
    @Config(shadows = [NoEngine::class])
    fun aPhoneWithoutEngineIsReportedToo() {
        assertEquals(false, voice.engineInfo.value.offlineFrenchAvailable)
        voice.speakInstruction("Bonjour Lina !")
        assertFalse(voice.speaking.value)
    }

    /** L'application fermée puis rouverte repart d'un moteur neuf, et suit de nouveau le volume. */
    @Test
    fun reopeningTheAppStartsAfresh() {
        frenchIsInstalled()
        engineAnswers()
        val first = engine
        voice.close()
        voice.prepare()
        assertNotSame(first, engine)
        voice.speakInstruction("Bonjour Lina !")
        assertNull("Le nouveau moteur n'est pas prêt", engine.lastSpokenText)
        engineAnswers()
        assertEquals("Bonjour Lina !", engine.lastSpokenText)

        audio.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0)
        context.sendBroadcast(Intent("android.media.VOLUME_CHANGED_ACTION"))
        idle()
        assertTrue(voice.engineInfo.value.mediaVolumeZero)
    }

    /** Le moteur répond depuis son propre fil : la fin d'une phrase coupée n'arrête pas la suivante. */
    @Test
    fun aLateAnswerDoesNotCutTheNextSentence() {
        voice.speakInstruction("Première phrase")
        voice.speakInstruction("Deuxième phrase")
        frenchIsInstalled()
        engineAnswers()
        val listener = engine.utteranceProgressListener
        thread { listener.onDone("1") }.join()
        assertTrue(voice.speaking.value)
        idle()
        assertFalse("Une fois tout dit, Léo se tait", voice.speaking.value)
    }

    /** Android met à jour ou arrête le moteur vocal en plein jeu : un neuf dit la phrase, et l'enfant n'en sait rien. */
    @Test
    @Config(shadows = [FragileEngine::class])
    fun anEngineStoppedByAndroidIsReplaced() {
        frenchIsInstalled()
        engineAnswers()
        val first = engine
        FragileEngine.stopped += first
        voice.speakInstruction("Où est le carré ?")
        assertNotSame(first, engine)
        assertTrue("Léo n'a pas fini", voice.speaking.value)
        engineAnswers()
        assertEquals("Où est le carré ?", engine.lastSpokenText)

        // Le neuf ne répond pas non plus : une seule fois, puis le jeu continue sans la voix.
        val second = engine
        FragileEngine.stopped += second
        voice.speakInstruction("Et le rond ?")
        val third = engine
        FragileEngine.stopped += third
        engineAnswers()
        assertSame(third, engine)
        assertFalse(voice.speaking.value)
    }

    /** Revenu dans l'application, on ne dit pas aux parents qu'il manque une voix. */
    @Test
    @Config(shadows = [FragileEngine::class])
    fun aStoppedEngineIsNotAMissingVoice() {
        frenchIsInstalled()
        engineAnswers()
        assertEquals(true, voice.engineInfo.value.offlineFrenchAvailable)
        val first = engine
        FragileEngine.stopped += first
        voice.refreshStatus()
        assertNull(voice.engineInfo.value.offlineFrenchAvailable)
        assertNotSame(first, engine)
        engineAnswers()
        assertEquals("fr-fr-local", voice.engineInfo.value.voiceName)
    }

    /** Un moteur qu'Android a arrêté : tout échoue, sans un mot. */
    @Implements(TextToSpeech::class)
    class FragileEngine : ShadowTextToSpeech() {
        @Implementation
        override fun speak(text: CharSequence?, queueMode: Int, params: Bundle?, utteranceId: String?): Int =
            if (this in stopped) TextToSpeech.ERROR else super.speak(text, queueMode, params, utteranceId)

        @Implementation
        override fun getVoices(): Set<android.speech.tts.Voice>? = if (this in stopped) null else super.getVoices()

        companion object {
            val stopped = mutableSetOf<ShadowTextToSpeech>()
        }
    }

    @Implements(TextToSpeech::class)
    class NoEngine : ShadowTextToSpeech() {
        @Implementation
        override fun __constructor__(context: Context?, listener: TextToSpeech.OnInitListener, engine: String?, packageName: String?, fallback: Boolean) {
            super.__constructor__(context, listener, engine, packageName, fallback)
            listener.onInit(TextToSpeech.ERROR)
        }
    }
}
