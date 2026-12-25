package com.example.data

import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class StudioRepository(
    private val db: StudioDatabase,
    val preferences: StudioPreferences
) {
    private val projectDao = db.projectDao()
    private val historyDao = db.historyDao()
    private val audioClipDao = db.audioClipDao()
    private val usageDao = db.usageDao()

    val projects: Flow<List<ProjectEntity>> = projectDao.observeAll()
    val history: Flow<List<HistoryEntity>> = historyDao.observeAll()
    val audioClips: Flow<List<AudioClipEntity>> = audioClipDao.observeAll()

    fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun observeTodayUsage(): Flow<UsageEntity?> = usageDao.observeForDate(todayKey())

    suspend fun getProject(id: String): ProjectEntity? = projectDao.getById(id)

    suspend fun saveProject(project: ProjectEntity) {
        projectDao.upsert(project.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun createNewProject(
        title: String,
        type: ProjectType,
        aspectRatio: AspectRatioOption,
        resolution: ResolutionOption,
        durationSec: Int = 15,
        thumbnailKey: String = "hero",
        promptSummary: String = "",
        styleName: String = VideoStyleOption.REALISTIC_CINEMATIC.label,
        clips: List<TimelineClip> = emptyList()
    ): ProjectEntity {
        val entity = ProjectEntity(
            id = "proj_${UUID.randomUUID().toString().take(8)}",
            title = title.trim().ifBlank { "Untitled Project" },
            type = type.name,
            aspectRatio = aspectRatio.name,
            resolution = resolution.name,
            durationSec = durationSec,
            thumbnailKey = thumbnailKey,
            promptSummary = promptSummary,
            styleName = styleName,
            clipsJson = encodeClips(clips),
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        projectDao.upsert(entity)
        return entity
    }

    suspend fun renameProject(id: String, newTitle: String) {
        val existing = projectDao.getById(id) ?: return
        val clean = newTitle.trim()
        if (clean.isEmpty()) return
        projectDao.update(existing.copy(title = clean, updatedAt = System.currentTimeMillis()))
    }

    suspend fun duplicateProject(id: String): ProjectEntity? {
        val existing = projectDao.getById(id) ?: return null
        val copy = existing.copy(
            id = "proj_${UUID.randomUUID().toString().take(8)}",
            title = "${existing.title} Copy",
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        projectDao.upsert(copy)
        return copy
    }

    suspend fun deleteProject(id: String) = projectDao.deleteById(id)

    suspend fun recordHistory(
        title: String,
        kind: String,
        status: String,
        detail: String,
        projectId: String? = null,
        outputPath: String? = null
    ) {
        historyDao.insert(
            HistoryEntity(
                id = "hist_${UUID.randomUUID().toString().take(8)}",
                projectId = projectId,
                title = title,
                kind = kind,
                status = status,
                detail = detail,
                outputPath = outputPath,
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteHistory(id: String) = historyDao.deleteById(id)

    suspend fun clearHistory() = historyDao.clearAll()

    suspend fun saveAudioClip(clip: AudioClipEntity) = audioClipDao.upsert(clip)

    suspend fun deleteAudioClip(id: String) = audioClipDao.deleteById(id)

    suspend fun incrementUsage(
        aiDrafts: Int = 0,
        videoJobs: Int = 0,
        adScripts: Int = 0,
        audioRenders: Int = 0,
        exports: Int = 0
    ) {
        val key = todayKey()
        val current = usageDao.getForDate(key) ?: UsageEntity(dateKey = key)
        usageDao.upsert(
            current.copy(
                aiDraftsUsed = current.aiDraftsUsed + aiDrafts,
                videoJobsQueued = current.videoJobsQueued + videoJobs,
                adScriptsUsed = current.adScriptsUsed + adScripts,
                audioRendersUsed = current.audioRendersUsed + audioRenders,
                exportsUsed = current.exportsUsed + exports
            )
        )
    }

    companion object {
        fun encodeClips(clips: List<TimelineClip>): String {
            val arr = JSONArray()
            clips.forEach { clip ->
                val obj = JSONObject()
                obj.put("id", clip.id)
                obj.put("title", clip.title)
                obj.put("type", clip.type.name)
                obj.put("startMs", clip.startMs)
                obj.put("durationMs", clip.durationMs)
                clip.mediaUri?.let { obj.put("mediaUri", it) }
                clip.fallbackDrawable?.let { obj.put("fallbackDrawable", it) }
                obj.put("textContent", clip.textContent)
                obj.put("volume", clip.volume.toDouble())
                obj.put("speed", clip.speed.toDouble())
                obj.put("transition", clip.transition.name)
                obj.put("filter", clip.filter.name)
                obj.put("brightness", clip.brightness.toDouble())
                obj.put("contrast", clip.contrast.toDouble())
                obj.put("saturation", clip.saturation.toDouble())
                obj.put("rotationDeg", clip.rotationDeg.toDouble())
                obj.put("scale", clip.scale.toDouble())
                obj.put("isSubtitle", clip.isSubtitle)
                arr.put(obj)
            }
            return arr.toString()
        }

        fun decodeClips(json: String): List<TimelineClip> {
            return runCatching {
                val arr = JSONArray(json)
                (0 until arr.length()).map { idx ->
                    val o = arr.getJSONObject(idx)
                    TimelineClip(
                        id = o.optString("id", "clip_$idx"),
                        title = o.optString("title", "Clip ${idx + 1}"),
                        type = ClipType.entries.firstOrNull { it.name == o.optString("type") } ?: ClipType.VIDEO,
                        startMs = o.optLong("startMs", 0L),
                        durationMs = o.optLong("durationMs", 4000L).coerceAtLeast(500L),
                        mediaUri = o.optString("mediaUri").takeIf { it.isNotBlank() && it != "null" },
                        fallbackDrawable = if (o.has("fallbackDrawable")) o.optInt("fallbackDrawable") else null,
                        textContent = o.optString("textContent", ""),
                        volume = o.optDouble("volume", 1.0).toFloat(),
                        speed = o.optDouble("speed", 1.0).toFloat(),
                        transition = TransitionOption.entries.firstOrNull { it.name == o.optString("transition") } ?: TransitionOption.CUT,
                        filter = VideoFilterOption.entries.firstOrNull { it.name == o.optString("filter") } ?: VideoFilterOption.NONE,
                        brightness = o.optDouble("brightness", 0.0).toFloat(),
                        contrast = o.optDouble("contrast", 1.0).toFloat(),
                        saturation = o.optDouble("saturation", 1.0).toFloat(),
                        rotationDeg = o.optDouble("rotationDeg", 0.0).toFloat(),
                        scale = o.optDouble("scale", 1.0).toFloat(),
                        isSubtitle = o.optBoolean("isSubtitle", false)
                    )
                }
            }.getOrDefault(emptyList())
        }
    }
}
