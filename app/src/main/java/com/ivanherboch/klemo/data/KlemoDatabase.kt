package com.ivanherboch.klemo.data

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.ColumnInfo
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
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.ivanherboch.klemo.content.Progression
import com.ivanherboch.klemo.content.SpacedReview
import kotlinx.coroutines.flow.Flow

/** Profil d'un enfant. [createdAt] le reconnaît d'un appareil à l'autre ; voir `Shared`. */
@Entity(tableName = "child_profiles")
data class ChildProfile(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val avatarId: String,
    val createdAt: Long,
    val unlockedUpToStep: Int = 1,
    /** L'enfant se sert de sa main gauche : ses écrans se rangent dans l'autre sens. */
    @ColumnInfo(defaultValue = "0") val leftHanded: Boolean = false,
    /** Le moment où les parents l'ont supprimé, zéro sinon : personne ne le voit plus, mais ils peuvent le récupérer pendant [KEPT_DAYS] jours. */
    @ColumnInfo(defaultValue = "0") val deletedAt: Long = 0L,
) {
    val isDeleted: Boolean get() = deletedAt != 0L

    /** Combien de jours les parents ont encore pour le récupérer. */
    fun daysLeft(nowMs: Long): Int = (KEPT_DAYS - (nowMs - deletedAt) / SpacedReview.DAY_MS).toInt().coerceIn(1, KEPT_DAYS)

    companion object {
        /** Assez pour s'apercevoir d'une erreur, même en revenant de vacances. */
        const val KEPT_DAYS = 30

        /** Trop tard pour revenir en arrière : l'enfant s'efface pour de bon. */
        fun isExpired(deletedAt: Long, nowMs: Long): Boolean = deletedAt <= nowMs - KEPT_DAYS * SpacedReview.DAY_MS
    }
}

/** Progression d'un graphème pour un profil donné (un son acquis le reste). */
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

/**
 * Où en est un enfant dans un savoir-faire (`Skill`), pour une classe donnée : changer de classe repart de la difficulté
 * normale de la nouvelle, et revenir en arrière retrouve l'ancienne. Une ligne n'existe que pour un jeu déjà rencontré.
 */
@Entity(
    tableName = "skill_progress",
    primaryKeys = ["profileId", "schoolLevel", "skillId"],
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
data class SkillProgress(
    val profileId: Long,
    val schoolLevel: String,
    val skillId: String,
    /** Rang dans `Difficulty` : 0 facile, 1 normal, 2 difficile. */
    val difficulty: Int = 1,
    val streak: Int = 0,
    val stumbles: Int = 0,
    val lastPlayedAt: Long = 0L,
    /** Issue des derniers jeux, une lettre chacun, du plus ancien au plus récent. */
    @ColumnInfo(defaultValue = "") val recent: String = "",
    /** Ce qui dit qu'un savoir-faire est acquis, et quand le revoir : voir `SkillState`. */
    @ColumnInfo(defaultValue = "0") val successDays: Int = 0,
    @ColumnInfo(defaultValue = "0") val lastSuccessDay: Long = 0L,
    @ColumnInfo(defaultValue = "0") val acquiredAt: Long = 0L,
    @ColumnInfo(defaultValue = "0") val reviewStage: Int = 0,
)

/** Le journal : une ligne par jeu terminé, les [RoomProgressRepository.MOST_GAMES] dernières, sur l'appareil. Il nourrit le bilan des parents et fait revenir ce qui fait hésiter. */
@Entity(
    tableName = "played_games",
    foreignKeys = [
        ForeignKey(
            entity = ChildProfile::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("profileId", "playedAt")],
)
data class PlayedGame(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val profileId: Long,
    val schoolLevel: String,
    val skillId: String,
    val playedAt: Long,
    val seconds: Int,
    /** Une lettre, comme dans [SkillProgress.recent] ; vide quand rien n'est jugé. */
    val outcome: String = "",
    val item: String = "",
    val mistaken: String = "",
)

/** Combien de fois un savoir-faire est au journal, leçons comprises ([times]) ou jeux jugés seulement ([judged]). */
data class GameCount(val skillId: String, val judged: Int, val times: Int)

@Dao
interface ProfileDao {
    @Query("SELECT * FROM child_profiles ORDER BY createdAt ASC, id ASC")
    fun observeAll(): Flow<List<ChildProfile>>

    @Query("SELECT * FROM child_profiles ORDER BY createdAt ASC, id ASC")
    suspend fun all(): List<ChildProfile>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(profile: ChildProfile): Long

    /** Ajoute l'enfant s'il est nouveau, ou met son profil à jour sans toucher à ses progrès, et rend son numéro. */
    @Transaction
    suspend fun save(profile: ChildProfile): Long {
        if (profile.id == 0L) return insert(profile)
        update(profile)
        return profile.id
    }

    @Update
    suspend fun update(profile: ChildProfile)

    @Query("UPDATE child_profiles SET name = :name, avatarId = :avatarId, leftHanded = :leftHanded WHERE id = :id")
    suspend fun edit(id: Long, name: String, avatarId: String, leftHanded: Boolean)

    @Query("UPDATE child_profiles SET unlockedUpToStep = :step WHERE id = :id")
    suspend fun setUnlockedStep(id: Long, step: Int)

    @Query("UPDATE child_profiles SET deletedAt = :at WHERE id = :id")
    suspend fun setDeleted(id: Long, at: Long)

    @Query("DELETE FROM child_profiles WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface ProgressDao {
    @Query("SELECT * FROM grapheme_progress WHERE profileId = :profileId")
    fun observeGraphemes(profileId: Long): Flow<List<GraphemeProgress>>

    @Query("SELECT * FROM word_progress WHERE profileId = :profileId")
    fun observeWords(profileId: Long): Flow<List<WordProgress>>

    @Query("SELECT * FROM skill_progress WHERE profileId = :profileId")
    fun observeSkills(profileId: Long): Flow<List<SkillProgress>>

    @Query("SELECT * FROM played_games WHERE profileId = :profileId AND playedAt >= :sinceMs ORDER BY playedAt ASC, id ASC")
    fun observeGames(profileId: Long, sinceMs: Long): Flow<List<PlayedGame>>

    @Query("SELECT skillId, SUM(outcome != '') AS judged, COUNT(*) AS times FROM played_games WHERE profileId = :profileId GROUP BY skillId")
    suspend fun countGames(profileId: Long): List<GameCount>

    @Query("SELECT * FROM played_games ORDER BY playedAt ASC, id ASC")
    suspend fun allGames(): List<PlayedGame>

    @Insert
    suspend fun insertGame(game: PlayedGame)

    @Insert
    suspend fun insertGames(items: List<PlayedGame>)

    /** Compté en jeux et non en jours : une tablette dont la date avance trop ne fait rien oublier. Les plus anciens partent d'abord, même arrivés hier d'un autre appareil. */
    @Query("DELETE FROM played_games WHERE playedAt <= (SELECT playedAt FROM played_games ORDER BY playedAt DESC LIMIT 1 OFFSET :keep)")
    suspend fun forgetGames(keep: Int)

    @Query("SELECT * FROM grapheme_progress")
    suspend fun allGraphemes(): List<GraphemeProgress>

    @Query("SELECT * FROM word_progress WHERE profileId = :profileId AND wordId = :wordId")
    suspend fun word(profileId: Long, wordId: String): WordProgress?

    @Query("SELECT * FROM word_progress")
    suspend fun allWords(): List<WordProgress>

    @Query("SELECT * FROM skill_progress")
    suspend fun allSkills(): List<SkillProgress>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGrapheme(progress: GraphemeProgress)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGraphemes(items: List<GraphemeProgress>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWord(progress: WordProgress)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWords(items: List<WordProgress>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSkill(progress: SkillProgress)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSkills(items: List<SkillProgress>)
}

/**
 * Base Room locale de Klémo. Les schémas sont exportés dans `app/schemas/`.
 * v2 (0.17.0) : ajoute `skill_progress`, sans toucher aux autres tables. v3 (0.25.0) : y ajoute `recent`.
 * v4 (0.27.0) : y ajoute ce qui dit qu'un savoir-faire est acquis, et crée le journal `played_games`. v5 (0.31.0) : la main de chaque enfant.
 * v6 (0.48.0) : un enfant supprimé reste quelque temps. v7 (0.57.0) : l'étape de lecture se compte sur douze, et plus sur six.
 */
@Database(
    entities = [ChildProfile::class, GraphemeProgress::class, WordProgress::class, SkillProgress::class, PlayedGame::class],
    version = 7,
    autoMigrations = [
        AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3), AutoMigration(from = 3, to = 4), AutoMigration(from = 4, to = 5), AutoMigration(from = 5, to = 6),
    ],
    exportSchema = true,
)
abstract class KlemoDatabase : RoomDatabase() {
    abstract fun profiles(): ProfileDao
    abstract fun progress(): ProgressDao

    companion object {
        fun create(context: Context): KlemoDatabase =
            Room.databaseBuilder(context.applicationContext, KlemoDatabase::class.java, "klemo.db").addMigrations(SIX_STEPS_TO_TWELVE).build()

        /** Voir [Progression.ofSix] : rien de ce que l'enfant lisait ne se referme. */
        internal val SIX_STEPS_TO_TWELVE = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val twelve = (1..Progression.OLD_LAST_STEP).joinToString(" ") { "WHEN $it THEN ${Progression.ofSix(it)}" }
                db.execSQL("UPDATE child_profiles SET unlockedUpToStep = CASE unlockedUpToStep $twelve ELSE unlockedUpToStep END")
            }
        }
    }
}
