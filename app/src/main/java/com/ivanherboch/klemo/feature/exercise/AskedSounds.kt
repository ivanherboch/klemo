package com.ivanherboch.klemo.feature.exercise

import com.ivanherboch.klemo.content.Noise
import com.ivanherboch.klemo.content.SyllableOption
import com.ivanherboch.klemo.content.WordCatalog
import com.ivanherboch.klemo.content.WordTileAudio
import com.ivanherboch.klemo.content.soundAlone
import com.ivanherboch.klemo.voice.Talk
import com.ivanherboch.klemo.voice.Voice
import com.ivanherboch.klemo.voice.nameOf

/**
 * Les petits sons que l'enfant demande en touchant une lettre, une syllabe, un mot ou une carte. Ils remplacent ce que Léo disait, mais ne coupent jamais une consigne
 * ([isListening]) ; redemandés, ils ne bégaient pas : Léo montre plutôt la suite ([moveOn], voir [Talk.again]).
 */
class AskedSounds(
    private val voice: Voice,
    private val talk: Talk,
    private val isListening: () -> Boolean,
    private val moveOn: () -> Unit,
) {
    /** Une lettre de la séance, touchée à la fin : son nom. */
    fun letterName(graphemeId: String) = again("letter_$graphemeId") { nameOf(graphemeId)?.let(voice::say) }

    /** Un morceau de syllabe que l'enfant touche : la voyelle se fait entendre, la consonne attend la syllabe entière. */
    fun syllablePiece(graphemeId: String) = again("piece_$graphemeId") { pieceOnce(graphemeId) }

    fun syllable(syllable: SyllableOption) = again(syllable) { voice.say(syllable.spoken) }

    /** Prononce une syllabe précise à l'intérieur d'un mot en respectant les règles contextuelles vérifiées. */
    fun wordSyllable(wordId: String, syllable: String) = again(wordId to syllable.lowercase()) { tileOnce(wordId, syllable) }

    /** Dans les jeux d'oreille ([alone]), le mot est dit sans article : « un » compterait pour une syllabe de plus. */
    fun word(wordId: String, alone: Boolean) {
        val word = WordCatalog.byId[wordId] ?: return
        again(word) { voice.say(if (alone) word.spoken else word.spokenWithArticle) }
    }

    /** Un instrument touché dans la petite leçon, ou la boîte à bruits. */
    fun noise(noise: Noise) = again(noise) { voice.play(noise) }

    /** Une carte trouvée ou montrée, avec sa phrase. */
    fun answer(answer: String) = again(answer) { voice.say(answer) }

    // ---- Ce qui fait avancer le jeu s'entend toujours ----

    fun pieceOnce(graphemeId: String) = once { soundAlone(graphemeId)?.let(voice::say) }

    fun tileOnce(wordId: String?, tile: String) = once { WordTileAudio.heard(wordId, tile)?.let(voice::say) }

    fun textOnce(text: String) = once { voice.say(text) }

    private fun once(sound: () -> Unit) {
        if (isListening()) return
        talk.hush()
        sound()
    }

    private fun again(what: Any, sound: () -> Unit) {
        if (isListening()) return
        talk.again(what, moveOn) {
            talk.hush()
            sound()
        }
    }
}
