package com.example.data

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@Keep
@IgnoreExtraProperties
data class FirestoreProjectDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "Untitled Project",
    val type: String = ProjectType.EDITOR.name,
    val aspectRatio: String = AspectRatioOption.LANDSCAPE.name,
    val resolution: String = ResolutionOption.FHD_1080.name,
    val durationSec: Long = 15L,
    val thumbnailKey: String = "hero",
    val thumbnailUri: String? = null,
    val promptSummary: String = "",
    val styleName: String = VideoStyleOption.REALISTIC_CINEMATIC.label,
    val clips: List<Map<String, Any?>> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toProjectEntity(): ProjectEntity {
        val decodedClips = StudioFirestoreRepository.mapsToClips(clips)
        return ProjectEntity(
            id = id,
            title = title,
            type = type,
            aspectRatio = aspectRatio,
            resolution = resolution,
            durationSec = durationSec.toInt().coerceAtLeast(1),
            thumbnailKey = thumbnailKey,
            thumbnailUri = thumbnailUri,
            promptSummary = promptSummary,
            styleName = styleName,
            clipsJson = StudioRepository.encodeClips(decodedClips),
            createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
            updatedAt = updatedAt?.toDate()?.time ?: System.currentTimeMillis()
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreHistoryDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String? = null,
    val title: String = "",
    val kind: String = "",
    val status: String = "",
    val detail: String = "",
    val outputPath: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toHistoryEntity(): HistoryEntity = HistoryEntity(
        id = id,
        projectId = projectId,
        title = title,
        kind = kind,
        status = status,
        detail = detail,
        outputPath = outputPath,
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis()
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreAudioClipDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val kind: String = "RECORDING",
    val filePath: String = "",
    val durationMs: Long = 0L,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toAudioClipEntity(): AudioClipEntity = AudioClipEntity(
        id = id,
        title = title,
        kind = kind,
        filePath = filePath,
        durationMs = durationMs,
        notes = notes,
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis()
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreUsageDoc(
    @DocumentId val dateKey: String = "",
    val userId: String = "",
    val aiDraftsUsed: Long = 0L,
    val videoJobsQueued: Long = 0L,
    val adScriptsUsed: Long = 0L,
    val audioRendersUsed: Long = 0L,
    val exportsUsed: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toUsageEntity(): UsageEntity = UsageEntity(
        dateKey = dateKey,
        aiDraftsUsed = aiDraftsUsed.toInt().coerceAtLeast(0),
        videoJobsQueued = videoJobsQueued.toInt().coerceAtLeast(0),
        adScriptsUsed = adScriptsUsed.toInt().coerceAtLeast(0),
        audioRendersUsed = audioRendersUsed.toInt().coerceAtLeast(0),
        exportsUsed = exportsUsed.toInt().coerceAtLeast(0)
    )
}

class StudioFirestoreRepository(
    private val db: FirebaseFirestore,
    val preferences: StudioPreferences
) {
    constructor(context: Context, preferences: StudioPreferences) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        preferences = preferences
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun projectsRef(uid: String) =
        db.collection("users").document(uid).collection("projects")

    private fun historyRef(uid: String) =
        db.collection("users").document(uid).collection("history")

    private fun audioClipsRef(uid: String) =
        db.collection("users").document(uid).collection("audioClips")

    private fun usageRef(uid: String) =
        db.collection("users").document(uid).collection("usage")

    fun observeProjects(uid: String): Flow<List<ProjectEntity>> = flow {
        require(uid.isNotBlank()) { "UID must not be blank" }
        val path = "users/$uid/projects"
        emitAll(
            projectsRef(uid)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreProjectDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { it.toProjectEntity() }
                }
                .catch { error ->
                    logStreamError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeHistory(uid: String): Flow<List<HistoryEntity>> = flow {
        require(uid.isNotBlank()) { "UID must not be blank" }
        val path = "users/$uid/history"
        emitAll(
            historyRef(uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreHistoryDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { it.toHistoryEntity() }
                }
                .catch { error ->
                    logStreamError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeAudioClips(uid: String): Flow<List<AudioClipEntity>> = flow {
        require(uid.isNotBlank()) { "UID must not be blank" }
        val path = "users/$uid/audioClips"
        emitAll(
            audioClipsRef(uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreAudioClipDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { it.toAudioClipEntity() }
                }
                .catch { error ->
                    logStreamError(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeTodayUsage(uid: String): Flow<UsageEntity?> = flow {
        require(uid.isNotBlank()) { "UID must not be blank" }
        val dateKey = todayKey()
        val path = "users/$uid/usage/$dateKey"
        emitAll(
            usageRef(uid).document(dateKey)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        FirestoreUsageDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )?.toUsageEntity()
                }
                .catch { error ->
                    logStreamError(error, uid, OperationType.GET, path)
                    throw error
                }
        )
    }

    private fun logStreamError(
        error: Throwable,
        uid: String,
        operationType: OperationType,
        path: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }

    suspend fun createNewProject(
        title: String,
        type: ProjectType,
        aspectRatio: AspectRatioOption,
        resolution: ResolutionOption,
        durationSec: Int = 15,
        thumbnailKey: String = "hero",
        thumbnailUri: String? = null,
        promptSummary: String = "",
        styleName: String = VideoStyleOption.REALISTIC_CINEMATIC.label,
        clips: List<TimelineClip> = emptyList()
    ): Result<ProjectEntity> {
        val docId = "proj_${UUID.randomUUID().toString().take(12)}"
        var path = "users/unauthenticated/projects/$docId"
        return try {
            val uid = requireUserId()
            val ref = projectsRef(uid).document(docId)
            path = ref.path
            val safeTitle = title.trim().ifBlank { "Untitled Project" }.take(80)
            val safeDuration = durationSec.coerceIn(1, 3600)
            val safePrompt = promptSummary.take(4000)
            val safeStyle = styleName.take(100)
            val clipMaps = clipsToMaps(clips)

            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "title" to safeTitle,
                "type" to type.name,
                "aspectRatio" to aspectRatio.name,
                "resolution" to resolution.name,
                "durationSec" to safeDuration.toLong(),
                "thumbnailKey" to thumbnailKey.take(64),
                "thumbnailUri" to thumbnailUri?.takeIf { it.isNotBlank() }?.take(1024),
                "promptSummary" to safePrompt,
                "styleName" to safeStyle,
                "clips" to clipMaps,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            ref.set(payload).await()
            val now = System.currentTimeMillis()
            Result.success(
                ProjectEntity(
                    id = docId,
                    title = safeTitle,
                    type = type.name,
                    aspectRatio = aspectRatio.name,
                    resolution = resolution.name,
                    durationSec = safeDuration,
                    thumbnailKey = thumbnailKey.take(64),
                    thumbnailUri = thumbnailUri?.takeIf { it.isNotBlank() }?.take(1024),
                    promptSummary = safePrompt,
                    styleName = safeStyle,
                    clipsJson = StudioRepository.encodeClips(clips),
                    createdAt = now,
                    updatedAt = now
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveProjectChanges(
        id: String,
        title: String,
        aspectRatio: AspectRatioOption,
        resolution: ResolutionOption,
        durationSec: Int,
        thumbnailUri: String?,
        styleName: String,
        clips: List<TimelineClip>
    ): Result<Unit> {
        var path = "users/unauthenticated/projects/$id"
        return try {
            val uid = requireUserId()
            require(id.isNotBlank()) { "Project ID must not be blank" }
            val ref = projectsRef(uid).document(id)
            path = ref.path
            val snapshot = ref.get().await()
            if (!snapshot.exists()) {
                return createNewProject(
                    title = title,
                    type = ProjectType.EDITOR,
                    aspectRatio = aspectRatio,
                    resolution = resolution,
                    durationSec = durationSec,
                    thumbnailUri = thumbnailUri,
                    styleName = styleName,
                    clips = clips
                ).map { }
            }
            val updates = mutableMapOf<String, Any?>(
                "title" to title.trim().ifBlank { "Untitled Sequence" }.take(80),
                "aspectRatio" to aspectRatio.name,
                "resolution" to resolution.name,
                "durationSec" to durationSec.coerceIn(1, 3600).toLong(),
                "thumbnailUri" to thumbnailUri?.takeIf { it.isNotBlank() }?.take(1024),
                "styleName" to styleName.take(100),
                "clips" to clipsToMaps(clips),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun renameProject(id: String, newTitle: String): Result<Unit> {
        var path = "users/unauthenticated/projects/$id"
        return try {
            val uid = requireUserId()
            val clean = newTitle.trim().take(80)
            require(id.isNotBlank() && clean.isNotEmpty()) { "Valid project ID and title required" }
            val ref = projectsRef(uid).document(id)
            path = ref.path
            ref.update(
                mapOf(
                    "title" to clean,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun duplicateProject(source: ProjectEntity): Result<ProjectEntity> {
        val type = ProjectType.entries.firstOrNull { it.name == source.type } ?: ProjectType.EDITOR
        val aspect = AspectRatioOption.entries.firstOrNull { it.name == source.aspectRatio } ?: AspectRatioOption.LANDSCAPE
        val res = ResolutionOption.entries.firstOrNull { it.name == source.resolution } ?: ResolutionOption.FHD_1080
        return createNewProject(
            title = "${source.title.take(74)} Copy",
            type = type,
            aspectRatio = aspect,
            resolution = res,
            durationSec = source.durationSec,
            thumbnailKey = source.thumbnailKey,
            thumbnailUri = source.thumbnailUri,
            promptSummary = source.promptSummary,
            styleName = source.styleName,
            clips = StudioRepository.decodeClips(source.clipsJson)
        )
    }

    suspend fun deleteProject(id: String): Result<Unit> {
        var path = "users/unauthenticated/projects/$id"
        return try {
            val uid = requireUserId()
            require(id.isNotBlank()) { "Project ID must not be blank" }
            val ref = projectsRef(uid).document(id)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun recordHistory(
        title: String,
        kind: String,
        status: String,
        detail: String,
        projectId: String? = null,
        outputPath: String? = null
    ): Result<Unit> {
        val docId = "hist_${UUID.randomUUID().toString().take(12)}"
        var path = "users/unauthenticated/history/$docId"
        return try {
            val uid = requireUserId()
            val ref = historyRef(uid).document(docId)
            path = ref.path
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "projectId" to projectId?.takeIf { it.isNotBlank() }?.take(128),
                "title" to title.trim().ifBlank { "Studio Entry" }.take(120),
                "kind" to kind.take(40),
                "status" to status.take(40),
                "detail" to detail.take(2000),
                "outputPath" to outputPath?.takeIf { it.isNotBlank() }?.take(1024),
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteHistory(id: String): Result<Unit> {
        var path = "users/unauthenticated/history/$id"
        return try {
            val uid = requireUserId()
            val ref = historyRef(uid).document(id)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun clearHistory(): Result<Unit> {
        var path = "users/unauthenticated/history"
        return try {
            val uid = requireUserId()
            path = "users/$uid/history"
            val snapshot = historyRef(uid).get().await()
            if (!snapshot.isEmpty) {
                val batch = db.batch()
                snapshot.documents.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAudioClip(clip: AudioClipEntity): Result<Unit> {
        val docId = clip.id.ifBlank { "aud_${UUID.randomUUID().toString().take(12)}" }
        var path = "users/unauthenticated/audioClips/$docId"
        return try {
            val uid = requireUserId()
            val ref = audioClipsRef(uid).document(docId)
            path = ref.path
            val safeKind = clip.kind.takeIf { it in setOf("RECORDING", "IMPORTED", "VOICEOVER") } ?: "IMPORTED"
            val payload = mapOf(
                "userId" to uid,
                "title" to clip.title.trim().ifBlank { "Audio Clip" }.take(120),
                "kind" to safeKind,
                "filePath" to clip.filePath.take(1024),
                "durationMs" to clip.durationMs.coerceIn(0L, 3_600_000L),
                "notes" to clip.notes.take(500),
                "createdAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAudioClip(id: String): Result<Unit> {
        var path = "users/unauthenticated/audioClips/$id"
        return try {
            val uid = requireUserId()
            val ref = audioClipsRef(uid).document(id)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun incrementUsage(
        aiDrafts: Int = 0,
        videoJobs: Int = 0,
        adScripts: Int = 0,
        audioRenders: Int = 0,
        exports: Int = 0
    ): Result<Unit> {
        val dateKey = todayKey()
        var path = "users/unauthenticated/usage/$dateKey"
        return try {
            val uid = requireUserId()
            val ref = usageRef(uid).document(dateKey)
            path = ref.path
            val snapshot = ref.get().await()
            if (!snapshot.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "aiDraftsUsed" to aiDrafts.coerceAtLeast(0).toLong(),
                    "videoJobsQueued" to videoJobs.coerceAtLeast(0).toLong(),
                    "adScriptsUsed" to adScripts.coerceAtLeast(0).toLong(),
                    "audioRendersUsed" to audioRenders.coerceAtLeast(0).toLong(),
                    "exportsUsed" to exports.coerceAtLeast(0).toLong(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            } else {
                ref.update(
                    mapOf(
                        "aiDraftsUsed" to FieldValue.increment(aiDrafts.coerceAtLeast(0).toLong()),
                        "videoJobsQueued" to FieldValue.increment(videoJobs.coerceAtLeast(0).toLong()),
                        "adScriptsUsed" to FieldValue.increment(adScripts.coerceAtLeast(0).toLong()),
                        "audioRendersUsed" to FieldValue.increment(audioRenders.coerceAtLeast(0).toLong()),
                        "exportsUsed" to FieldValue.increment(exports.coerceAtLeast(0).toLong()),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    companion object {
        fun clipsToMaps(clips: List<TimelineClip>): List<Map<String, Any?>> =
            clips.take(100).map { clip ->
                mutableMapOf<String, Any?>(
                    "id" to clip.id,
                    "title" to clip.title.take(80),
                    "type" to clip.type.name,
                    "startMs" to clip.startMs,
                    "durationMs" to clip.durationMs,
                    "mediaUri" to clip.mediaUri,
                    "fallbackDrawable" to clip.fallbackDrawable?.toLong(),
                    "textContent" to clip.textContent.take(300),
                    "volume" to clip.volume.toDouble(),
                    "speed" to clip.speed.toDouble(),
                    "transition" to clip.transition.name,
                    "filter" to clip.filter.name,
                    "brightness" to clip.brightness.toDouble(),
                    "contrast" to clip.contrast.toDouble(),
                    "saturation" to clip.saturation.toDouble(),
                    "rotationDeg" to clip.rotationDeg.toDouble(),
                    "scale" to clip.scale.toDouble(),
                    "subtitleFlag" to clip.isSubtitle
                ).filterValues { it != null }
            }

        fun mapsToClips(list: List<Map<String, Any?>>): List<TimelineClip> =
            list.mapIndexed { idx, data ->
                TimelineClip(
                    id = data["id"] as? String ?: "clip_$idx",
                    title = data["title"] as? String ?: "Clip ${idx + 1}",
                    type = ClipType.entries.firstOrNull { it.name == (data["type"] as? String) } ?: ClipType.VIDEO,
                    startMs = (data["startMs"] as? Number)?.toLong() ?: 0L,
                    durationMs = ((data["durationMs"] as? Number)?.toLong() ?: 4000L).coerceAtLeast(500L),
                    mediaUri = data["mediaUri"] as? String,
                    fallbackDrawable = (data["fallbackDrawable"] as? Number)?.toInt(),
                    textContent = data["textContent"] as? String ?: "",
                    volume = (data["volume"] as? Number)?.toFloat() ?: 1f,
                    speed = (data["speed"] as? Number)?.toFloat() ?: 1f,
                    transition = TransitionOption.entries.firstOrNull { it.name == (data["transition"] as? String) } ?: TransitionOption.CUT,
                    filter = VideoFilterOption.entries.firstOrNull { it.name == (data["filter"] as? String) } ?: VideoFilterOption.NONE,
                    brightness = (data["brightness"] as? Number)?.toFloat() ?: 0f,
                    contrast = (data["contrast"] as? Number)?.toFloat() ?: 1f,
                    saturation = (data["saturation"] as? Number)?.toFloat() ?: 1f,
                    rotationDeg = (data["rotationDeg"] as? Number)?.toFloat() ?: 0f,
                    scale = (data["scale"] as? Number)?.toFloat() ?: 1f,
                    isSubtitle = (data["subtitleFlag"] as? Boolean) ?: false
                )
            }
    }
}
