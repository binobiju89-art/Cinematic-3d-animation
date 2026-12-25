package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val title: String,
    val type: String,
    val aspectRatio: String,
    val resolution: String,
    val durationSec: Int,
    val thumbnailKey: String,
    val thumbnailUri: String? = null,
    val promptSummary: String = "",
    val styleName: String = "Realistic Cinematic",
    val clipsJson: String = "[]",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "history")
data class HistoryEntity(
    @PrimaryKey val id: String,
    val projectId: String? = null,
    val title: String,
    val kind: String,
    val status: String,
    val detail: String,
    val outputPath: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "audio_clips")
data class AudioClipEntity(
    @PrimaryKey val id: String,
    val title: String,
    val kind: String,
    val filePath: String,
    val durationMs: Long,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "daily_usage")
data class UsageEntity(
    @PrimaryKey val dateKey: String,
    val aiDraftsUsed: Int = 0,
    val videoJobsQueued: Int = 0,
    val adScriptsUsed: Int = 0,
    val audioRendersUsed: Int = 0,
    val exportsUsed: Int = 0
)

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(project: ProjectEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(projects: List<ProjectEntity>)

    @Update
    suspend fun update(project: ProjectEntity)

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface HistoryDao {
    @Query("SELECT * FROM history ORDER BY createdAt DESC LIMIT 100")
    fun observeAll(): Flow<List<HistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: HistoryEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(items: List<HistoryEntity>)

    @Query("DELETE FROM history WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM history")
    suspend fun clearAll()
}

@Dao
interface AudioClipDao {
    @Query("SELECT * FROM audio_clips ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<AudioClipEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(clip: AudioClipEntity)

    @Query("DELETE FROM audio_clips WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface UsageDao {
    @Query("SELECT * FROM daily_usage WHERE dateKey = :dateKey LIMIT 1")
    fun observeForDate(dateKey: String): Flow<UsageEntity?>

    @Query("SELECT * FROM daily_usage WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getForDate(dateKey: String): UsageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(usage: UsageEntity)
}

@Database(
    entities = [
        ProjectEntity::class,
        HistoryEntity::class,
        AudioClipEntity::class,
        UsageEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class StudioDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
    abstract fun historyDao(): HistoryDao
    abstract fun audioClipDao(): AudioClipDao
    abstract fun usageDao(): UsageDao

    companion object {
        @Volatile
        private var INSTANCE: StudioDatabase? = null

        fun getInstance(context: Context): StudioDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    StudioDatabase::class.java,
                    "cinematic_ai_studio.db"
                )
                    .addCallback(SeedCallback(context.applicationContext))
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }

    private class SeedCallback(private val appContext: Context) : Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            CoroutineScope(Dispatchers.IO).launch {
                val now = System.currentTimeMillis()
                val dayMs = 86_400_000L
                val instance = getInstance(appContext)
                instance.projectDao().insertAllIgnore(
                    listOf(
                        ProjectEntity(
                            id = "starter_neon_city",
                            title = "Neon Midnight Trailer",
                            type = ProjectType.VIDEO.name,
                            aspectRatio = AspectRatioOption.LANDSCAPE.name,
                            resolution = ResolutionOption.FHD_1080.name,
                            durationSec = 15,
                            thumbnailKey = "neon_city",
                            promptSummary = "Rainy futuristic metropolis boulevard, slow dolly in, anamorphic lens flare, moody reflections.",
                            styleName = VideoStyleOption.REALISTIC_CINEMATIC.label,
                            createdAt = now - dayMs,
                            updatedAt = now - 3_600_000L
                        ),
                        ProjectEntity(
                            id = "starter_product_ad",
                            title = "Aether Headphones Spot",
                            type = ProjectType.AD.name,
                            aspectRatio = AspectRatioOption.LANDSCAPE.name,
                            resolution = ResolutionOption.FHD_1080.name,
                            durationSec = 15,
                            thumbnailKey = "product_ad",
                            promptSummary = "Luxury matte-black studio headphones hovering over dark water ripples with cyan rim lighting.",
                            styleName = AdTemplateOption.CINEMATIC_SPOT.label,
                            createdAt = now - 2 * dayMs,
                            updatedAt = now - dayMs
                        ),
                        ProjectEntity(
                            id = "starter_fantasy",
                            title = "Crystal Archipelago Teaser",
                            type = ProjectType.EDITOR.name,
                            aspectRatio = AspectRatioOption.LANDSCAPE.name,
                            resolution = ResolutionOption.HD_720.name,
                            durationSec = 20,
                            thumbnailKey = "fantasy",
                            promptSummary = "Floating crystalline islands above twilight clouds with glowing sapphire waterfalls.",
                            styleName = VideoStyleOption.FANTASY.label,
                            createdAt = now - 4 * dayMs,
                            updatedAt = now - 2 * dayMs
                        )
                    )
                )
                instance.historyDao().insertAllIgnore(
                    listOf(
                        HistoryEntity(
                            id = "hist_starter_1",
                            projectId = "starter_neon_city",
                            title = "Neon Midnight Trailer — Sample Draft",
                            kind = "VIDEO_DRAFT",
                            status = "PROVIDER_REQUIRED",
                            detail = "Storyboard draft saved locally. Connect a video-generation backend to render MP4.",
                            createdAt = now - 3_600_000L
                        ),
                        HistoryEntity(
                            id = "hist_starter_2",
                            projectId = "starter_product_ad",
                            title = "Aether Headphones — Ad Script",
                            kind = "AD_SCRIPT",
                            status = "DRAFT_READY",
                            detail = "15s Cinematic Spotlight template ready for editing.",
                            createdAt = now - dayMs
                        )
                    )
                )
            }
        }
    }
}
