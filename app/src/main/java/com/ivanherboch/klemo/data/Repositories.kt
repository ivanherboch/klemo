package com.ivanherboch.klemo.data

import kotlinx.coroutines.flow.Flow

/** Dépôt des profils enfants (testable avec un faux). */
interface ProfileRepository {
    val profiles: Flow<List<ChildProfile>>
    suspend fun create(name: String, avatarId: String, nowMs: Long = System.currentTimeMillis()): Long
    suspend fun rename(id: Long, name: String, avatarId: String)
    suspend fun setUnlockedStep(id: Long, step: Int)
    suspend fun delete(id: Long)
}

/** Dépôt de progression par profil (testable avec un faux). */
interface ProgressRepository {
    fun observeGraphemes(profileId: Long): Flow<List<GraphemeProgress>>
    fun observeWords(profileId: Long): Flow<List<WordProgress>>
    suspend fun saveGrapheme(progress: GraphemeProgress)
    suspend fun markWordRead(profileId: Long, wordId: String, nowMs: Long = System.currentTimeMillis())
}

class RoomProfileRepository(private val db: KlemoDatabase) : ProfileRepository {
    override val profiles: Flow<List<ChildProfile>> = db.profiles().observeAll()

    override suspend fun create(name: String, avatarId: String, nowMs: Long): Long =
        db.profiles().insert(ChildProfile(name = name.trim(), avatarId = avatarId, createdAt = nowMs, unlockedUpToStep = 1))

    override suspend fun rename(id: Long, name: String, avatarId: String) =
        db.profiles().rename(id, name.trim(), avatarId)

    override suspend fun setUnlockedStep(id: Long, step: Int) =
        db.profiles().setUnlockedStep(id, step.coerceIn(1, 6))

    override suspend fun delete(id: Long) = db.profiles().deleteById(id)
}

class RoomProgressRepository(private val db: KlemoDatabase) : ProgressRepository {
    override fun observeGraphemes(profileId: Long): Flow<List<GraphemeProgress>> =
        db.progress().observeGraphemes(profileId)

    override fun observeWords(profileId: Long): Flow<List<WordProgress>> =
        db.progress().observeWords(profileId)

    override suspend fun saveGrapheme(progress: GraphemeProgress) =
        db.progress().upsertGrapheme(progress)

    override suspend fun markWordRead(profileId: Long, wordId: String, nowMs: Long) {
        val current = db.progress().allWords().firstOrNull { it.profileId == profileId && it.wordId == wordId }
        val next = WordProgress(
            profileId = profileId,
            wordId = wordId,
            readCount = (current?.readCount ?: 0) + 1,
            lastReadAt = nowMs,
        )
        db.progress().upsertWord(next)
    }
}
