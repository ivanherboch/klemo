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
import java.time.Duration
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
import org.robolectric.shadows.ShadowMediaPlayer
import org.robolectric.shadows.ShadowTextToSpeech

/** La vraie voix : ses enregistrements, et pour un prénom qu'elle ne connaît pas, un moteur Android qui démarre lentement, manque, ou répond en retard. */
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

    /** Un prénom rare a déjà réveillé le moteur, qui a une voix française. */
    private fun startEngine() {
        voice.say("Zorglub !")
        frenchIsInstalled()
        engineAnswers()
    }

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    /** Ce qui est enregistré se joue sans réveiller la voix de l'appareil. */
    @Test
    fun recordingsPlayWithoutTheEngine() {
        val before = ShadowTextToSpeech.getLastTextToSpeechInstance()
        ShadowMediaPlayer.setMediaInfoProvider { ShadowMediaPlayer.MediaInfo(800, 0) }
        voice.say("Bravo !")
        assertTrue(voice.speaking.value)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1))
        assertFalse("L'enregistrement est fini", voice.speaking.value)
        assertSame("Le moteur n'a pas démarré", before, ShadowTextToSpeech.getLastTextToSpeechInstance())
        assertTrue(voice.knows("Lina"))
        assertFalse(voice.knows("Zorglub"))
    }

    /** Le lecteur se prépare de son côté : la phrase suivante, ou le silence, peut arriver avant qu'il soit prêt. */
    @Test
    fun aSentenceReplacedBeforeItIsReadyIsNeverHeard() {
        ShadowMediaPlayer.setMediaInfoProvider { ShadowMediaPlayer.MediaInfo(800, 100) }
        fun wait(ms: Long) = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms))
        voice.say("Bravo !")
        wait(50)
        voice.say("Super !")
        wait(60)
        assertTrue("La première n'a pas fini à la place de la seconde", voice.speaking.value)
        wait(800)
        assertTrue("La seconde dure jusqu'au bout", voice.speaking.value)
        wait(100)
        assertFalse(voice.speaking.value)
        voice.say("Bravo !")
        voice.stop()
        wait(1_000)
        assertFalse("Arrêtée avant d'être prête, elle ne repart pas", voice.speaking.value)
    }

    /** Un appareil qui ne saurait pas lire l'enregistrement laisse sa propre voix donner la consigne. */
    @Test
    fun anUnreadableRecordingIsSaidByTheEngine() {
        ShadowMediaPlayer.setMediaInfoProvider { throw IllegalStateException() }
        voice.say("Bravo !")
        frenchIsInstalled()
        engineAnswers()
        assertEquals("Bravo !", engine.lastSpokenText)
    }

    /** L'écran revérifie la voix avant que le moteur n'ait répondu : la phrase ne doit pas se perdre. */
    @Test
    fun theSentenceWaitsForTheEngine() {
        voice.say("Bonjour Zorglub !")
        voice.refreshStatus()
        assertNull("Rien n'est encore su des voix", voice.engineInfo.value.offlineFrenchAvailable)
        assertTrue(voice.speaking.value)
        assertNull(engine.lastSpokenText)

        frenchIsInstalled()
        engineAnswers()
        assertEquals("Bonjour Zorglub !", engine.lastSpokenText)
        assertEquals("fr-fr-local", voice.engineInfo.value.voiceName)
    }

    @Test
    fun aFailingEngineIsReportedAndNobodyWaitsForIt() {
        voice.say("Bonjour Zorglub !")
        engineAnswers(TextToSpeech.ERROR)
        assertEquals(false, voice.engineInfo.value.offlineFrenchAvailable)
        assertFalse(voice.speaking.value)
    }

    /** Sans aucun moteur, Android répond avant même d'avoir rendu la main. */
    @Test
    @Config(shadows = [NoEngine::class])
    fun aPhoneWithoutEngineIsReportedToo() {
        voice.say("Bonjour Zorglub !")
        assertEquals(false, voice.engineInfo.value.offlineFrenchAvailable)
        assertFalse(voice.speaking.value)
    }

    /** L'application fermée puis rouverte repart d'un moteur neuf, et suit de nouveau le volume. */
    @Test
    fun reopeningTheAppStartsAfresh() {
        startEngine()
        val first = engine
        voice.close()
        voice.prepare()
        voice.say("Bonjour Zorglub !")
        assertNotSame(first, engine)
        assertNull("Le nouveau moteur n'est pas prêt", engine.lastSpokenText)
        engineAnswers()
        assertEquals("Bonjour Zorglub !", engine.lastSpokenText)

        audio.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0)
        context.sendBroadcast(Intent("android.media.VOLUME_CHANGED_ACTION"))
        idle()
        assertTrue(voice.engineInfo.value.mediaVolumeZero)
    }

    /** Le moteur répond depuis son propre fil : la fin d'une phrase coupée n'arrête pas la suivante. */
    @Test
    fun aLateAnswerDoesNotCutTheNextSentence() {
        voice.say("Bonjour Zorglub !")
        voice.say("Bravo Zorglub !")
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
        startEngine()
        val first = engine
        FragileEngine.stopped += first
        voice.say("Où est Zorglub ?")
        assertNotSame(first, engine)
        assertTrue("Léo n'a pas fini", voice.speaking.value)
        engineAnswers()
        assertEquals("Où est Zorglub ?", engine.lastSpokenText)

        // Le neuf ne répond pas non plus : une seule fois, puis le jeu continue sans la voix.
        val second = engine
        FragileEngine.stopped += second
        voice.say("Zorglub !")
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
        startEngine()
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
