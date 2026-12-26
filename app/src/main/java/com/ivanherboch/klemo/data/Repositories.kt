package com.ivanherboch.klemo.data

import com.ivanherboch.klemo.content.Progression
import kotlinx.coroutines.flow.Flow

/** Dépôt des profils enfants (testable avec un faux). */
interface ProfileRepository {
    val profiles: Flow<List<ChildProfile>>
    suspend fun create(name: String, avatarId: String, leftHanded: Boolean, nowMs: Long = System.currentTimeMillis()): Long
    suspend fun edit(id: Long, name: String, avatarId: String, leftHanded: Boolean)
    suspend fun setUnlockedStep(id: Long, step: Int)
    suspend fun delete(id: Long)
}

/** Dépôt de progression par profil (testable avec un faux). */
interface ProgressRepository {
    fun observeGraphemes(profileId: Long): Flow<List<GraphemeProgress>>
    fun observeWords(profileId: Long): Flow<List<WordProgress>>
    fun observeSkills(profileId: Long): Flow<List<SkillProgress>>
    /** Les jeux de l'enfant depuis [sinceMs], du plus ancien au plus récent. */
    fun observeGames(profileId: Long, sinceMs: Long): Flow<List<PlayedGame>>

    /** Combien de fois l'enfant a joué à chaque savoir-faire. */
    suspend fun timesPlayed(profileId: Long): List<GameCount>
    suspend fun saveGrapheme(progress: GraphemeProgress)

    /** Ajoute un jeu au journal, qui n'en garde que les [RoomProgressRepository.MOST_GAMES] derniers. */
    suspend fun saveGame(game: PlayedGame)
    suspend fun saveSkill(progress: SkillProgress)
    suspend fun markWordRead(profileId: Long, wordId: String, nowMs: Long = System.currentTimeMillis())
}

/** [onDeleted] : l'enfant, reconnu par la date de création de son profil, s'efface aussi des autres appareils. */
class RoomProfileRepository(private val db: KlemoDatabase, private val onDeleted: suspend (createdAt: Long) -> Unit = {}) : ProfileRepository {
    override val profiles: Flow<List<ChildProfile>> = db.profiles().observeAll()

    override suspend fun create(name: String, avatarId: String, leftHanded: Boolean, nowMs: Long): Long =
        db.profiles().insert(ChildProfile(name = name.trim(), avatarId = avatarId, createdAt = nowMs, leftHanded = leftHanded))

    override suspend fun edit(id: Long, name: String, avatarId: String, leftHanded: Boolean) =
        db.profiles().edit(id, name.trim(), avatarId, leftHanded)

    override suspend fun setUnlockedStep(id: Long, step: Int) =
        db.profiles().setUnlockedStep(id, Progression.safeStep(step))

    override suspend fun delete(id: Long) {
        val child = db.profiles().all().firstOrNull { it.id == id } ?: return
        onDeleted(child.createdAt)
        db.profiles().deleteById(id)
    }
}

class RoomProgressRepository(private val db: KlemoDatabase) : ProgressRepository {
    override fun observeGraphemes(profileId: Long): Flow<List<GraphemeProgress>> =
        db.progress().observeGraphemes(profileId)

    override fun observeWords(profileId: Long): Flow<List<WordProgress>> =
        db.progress().observeWords(profileId)

    override fun observeSkills(profileId: Long): Flow<List<SkillProgress>> =
        db.progress().observeSkills(profileId)

    override fun observeGames(profileId: Long, sinceMs: Long): Flow<List<PlayedGame>> = db.progress().observeGames(profileId, sinceMs)

    override suspend fun timesPlayed(profileId: Long): List<GameCount> = db.progress().countGames(profileId)

    override suspend fun saveGame(game: PlayedGame) {
        db.progress().insertGame(game)
        db.progress().forgetGames(keep = MOST_GAMES)
    }

    override suspend fun saveGrapheme(progress: GraphemeProgress) =
        db.progress().upsertGrapheme(progress)

    override suspend fun saveSkill(progress: SkillProgress) =
        db.progress().upsertSkill(progress)

    override suspend fun markWordRead(profileId: Long, wordId: String, nowMs: Long) {
        val current = db.progress().word(profileId, wordId) ?: WordProgress(profileId, wordId)
        db.progress().upsertWord(current.copy(readCount = current.readCount + 1, lastReadAt = nowMs))
    }

    companion object {
        /** Bien plus d'un an de jeu pour un enfant, et quelques mégaoctets au plus. */
        const val MOST_GAMES = 20_000
    }
}
