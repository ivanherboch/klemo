package com.ivanherboch.klemo.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

/** Profil enfant stocké uniquement sur l'appareil (aucun compte ni cloud). */
@Entity(tableName = "child_profiles")
data class ChildProfile(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val avatarId: String,
    val createdAt: Long,
    val unlockedUpToStep: Int = 1,
)

/** Progression d'un graphème pour un profil donné (une clé gagnée n'est jamais retirée). */
@Entity(
    tableName = "grapheme_progress",
    primaryKeys = ["profileId", "graphemeId"],
    foreignKeys = [
        ForeignKey(
            entity = ChildProfile::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("profileId")],
)
data class GraphemeProgress(
    val profileId: Long,
    val graphemeId: String,
    val successDays: Int = 0,
    val lastSuccessDay: Long = 0L,
    val masteredAt: Long = 0L,
    val srsStage: Int = 0,
    val nextReviewAt: Long = 0L,
    val lastReviewedAt: Long = 0L,
)

/** Suivi de lecture d'un mot pour un profil donné. */
@Entity(
    tableName = "word_progress",
    primaryKeys = ["profileId", "wordId"],
    foreignKeys = [
        ForeignKey(
            entity = ChildProfile::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("profileId")],
)
data class WordProgress(
    val profileId: Long,
    val wordId: String,
    val readCount: Int = 0,
    val lastReadAt: Long = 0L,
)

@Dao
interface ProfileDao {
    @Query("SELECT * FROM child_profiles ORDER BY createdAt ASC, id ASC")
    fun observeAll(): Flow<List<ChildProfile>>

    @Query("SELECT * FROM child_profiles ORDER BY createdAt ASC, id ASC")
    suspend fun all(): List<ChildProfile>

    @Query("SELECT * FROM child_profiles WHERE id = :id")
    suspend fun byId(id: Long): ChildProfile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(profile: ChildProfile): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(profiles: List<ChildProfile>)

    @Query("UPDATE child_profiles SET name = :name, avatarId = :avatarId WHERE id = :id")
    suspend fun rename(id: Long, name: String, avatarId: String)

    @Query("UPDATE child_profiles SET unlockedUpToStep = :step WHERE id = :id")
    suspend fun setUnlockedStep(id: Long, step: Int)

    @Query("DELETE FROM child_profiles WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM child_profiles")
    suspend fun clear()
}

@Dao
interface ProgressDao {
    @Query("SELECT * FROM grapheme_progress WHERE profileId = :profileId")
    fun observeGraphemes(profileId: Long): Flow<List<GraphemeProgress>>

    @Query("SELECT * FROM word_progress WHERE profileId = :profileId")
    fun observeWords(profileId: Long): Flow<List<WordProgress>>

    @Query("SELECT * FROM grapheme_progress")
    suspend fun allGraphemes(): List<GraphemeProgress>

    @Query("SELECT * FROM word_progress WHERE profileId = :profileId AND wordId = :wordId")
    suspend fun word(profileId: Long, wordId: String): WordProgress?

    @Query("SELECT * FROM word_progress")
    suspend fun allWords(): List<WordProgress>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGrapheme(progress: GraphemeProgress)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGraphemes(items: List<GraphemeProgress>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWord(progress: WordProgress)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWords(items: List<WordProgress>)

    @Query("DELETE FROM grapheme_progress")
    suspend fun clearGraphemes()

    @Query("DELETE FROM word_progress")
    suspend fun clearWords()
}

/** Base Room locale de Klémo (v1). Les schémas sont exportés dans `app/schemas/`. */
@Database(
    entities = [ChildProfile::class, GraphemeProgress::class, WordProgress::class],
    version = 1,
    exportSchema = true,
)
abstract class KlemoDatabase : RoomDatabase() {
    abstract fun profiles(): ProfileDao
    abstract fun progress(): ProgressDao

    companion object {
        fun create(context: Context): KlemoDatabase =
            Room.databaseBuilder(context.applicationContext, KlemoDatabase::class.java, "klemo.db").build()
    }
}
