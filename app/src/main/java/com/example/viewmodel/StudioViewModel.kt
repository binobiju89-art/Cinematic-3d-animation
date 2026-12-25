package com.example.viewmodel

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.StudioAudioEngine
import com.example.data.AdCategoryOption
import com.example.data.AdModeOption
import com.example.data.AdPackageResult
import com.example.data.AdTemplateOption
import com.example.data.AiRepository
import com.example.data.AspectRatioOption
import com.example.data.AudioClipEntity
import com.example.data.AudioStudioTab
import com.example.data.CameraMovementOption
import com.example.data.ClipType
import com.example.data.CreateTab
import com.example.data.FirebaseAiRepository
import com.example.data.HistoryEntity
import com.example.data.LibraryTab
import com.example.data.MusicLoopPreset
import com.example.data.ProjectEntity
import com.example.data.ProjectType
import com.example.data.ResolutionOption
import com.example.data.StudioAssets
import com.example.data.StudioDestination
import com.example.data.StudioFirestoreRepository
import com.example.data.StudioPreferences
import com.example.data.StudioRepository
import com.example.data.StudioSettings
import com.example.data.TimelineClip
import com.example.data.TransitionOption
import com.example.data.UsageEntity
import com.example.data.VideoDraftResult
import com.example.data.VideoFilterOption
import com.example.data.VideoInputMode
import com.example.data.VideoStyleOption
import com.example.editor.FrameExporter
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

private const val TAG = "StudioViewModel"

data class VideoGenUiState(
    val inputMode: VideoInputMode = VideoInputMode.TEXT_TO_VIDEO,
    val prompt: String = "",
    val negativePrompt: String = "blurry, watermark, jitter, flicker, low contrast",
    val sceneDescription: String = "",
    val referenceImageUris: List<String> = emptyList(),
    val style: VideoStyleOption = VideoStyleOption.REALISTIC_CINEMATIC,
    val customStyleText: String = "",
    val durationSec: Int = 10,
    val aspectRatio: AspectRatioOption = AspectRatioOption.LANDSCAPE,
    val resolution: ResolutionOption = ResolutionOption.FHD_1080,
    val audioEnabled: Boolean = true,
    val includeMusic: Boolean = true,
    val includeSfx: Boolean = true,
    val includeVoiceover: Boolean = false,
    val cameraMovement: CameraMovementOption = CameraMovementOption.DOLLY_IN,
    val motionIntensity: Float = 0.55f,
    val isGenerating: Boolean = false,
    val isEnhancing: Boolean = false,
    val progress: Float = 0f,
    val progressLabel: String = "",
    val draftResult: VideoDraftResult? = null,
    val errorMessage: String? = null
)

data class AdMakerUiState(
    val mode: AdModeOption = AdModeOption.PRODUCT_PHOTO_AD,
    val category: AdCategoryOption = AdCategoryOption.TECHNOLOGY,
    val brandName: String = "",
    val productName: String = "",
    val description: String = "",
    val callToAction: String = "Shop Now",
    val productImageUri: String? = null,
    val logoImageUri: String? = null,
    val template: AdTemplateOption = AdTemplateOption.HOOK_REVEAL_CTA,
    val durationSec: Int = 15,
    val includeVoiceover: Boolean = true,
    val includeMusic: Boolean = true,
    val includeSfx: Boolean = true,
    val includeAnimatedText: Boolean = true,
    val isGenerating: Boolean = false,
    val result: AdPackageResult? = null,
    val errorMessage: String? = null
)

data class AudioStudioUiState(
    val activeTab: AudioStudioTab = AudioStudioTab.VOICE,
    val ttsScript: String = "Welcome to Cinematic AI Studio. Craft bold stories, dynamic ads, and layered soundscapes.",
    val selectedLocaleTag: String = "en-US",
    val pitch: Float = 1.0f,
    val speechRate: Float = 1.0f,
    val aiTopicHint: String = "",
    val musicMoodHint: String = "",
    val musicMoodSuggestion: String = "",
    val recordingElapsedMs: Long = 0L,
    val previewVolume: Float = 0.75f
)

class StudioViewModel(
    private val appContext: Context,
    private val userId: String,
    private val repository: StudioFirestoreRepository,
    val aiRepository: AiRepository = FirebaseAiRepository()
) : ViewModel() {
    private val prefs: StudioPreferences = repository.preferences
    val audioEngine = StudioAudioEngine(appContext)

    private val _currentDestination = MutableStateFlow(StudioDestination.HOME)
    val currentDestination: StateFlow<StudioDestination> = _currentDestination.asStateFlow()

    private val _createTab = MutableStateFlow(CreateTab.VIDEO_GEN)
    val createTab: StateFlow<CreateTab> = _createTab.asStateFlow()

    private val _libraryTab = MutableStateFlow(LibraryTab.PROJECTS)
    val libraryTab: StateFlow<LibraryTab> = _libraryTab.asStateFlow()

    private val _videoGenState = MutableStateFlow(VideoGenUiState())
    val videoGenState: StateFlow<VideoGenUiState> = _videoGenState.asStateFlow()

    private val _adMakerState = MutableStateFlow(AdMakerUiState())
    val adMakerState: StateFlow<AdMakerUiState> = _adMakerState.asStateFlow()

    private val _editorState = MutableStateFlow(EditorUiState())
    val editorState: StateFlow<EditorUiState> = _editorState.asStateFlow()

    private val _audioState = MutableStateFlow(AudioStudioUiState())
    val audioState: StateFlow<AudioStudioUiState> = _audioState.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    val projects: StateFlow<List<ProjectEntity>> = repository.observeProjects(userId)
        .catch { error ->
            handleFlowError(error, "projects")
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val history: StateFlow<List<HistoryEntity>> = repository.observeHistory(userId)
        .catch { error ->
            handleFlowError(error, "history")
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val audioClips: StateFlow<List<AudioClipEntity>> = repository.observeAudioClips(userId)
        .catch { error ->
            handleFlowError(error, "audio clips")
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todayUsage: StateFlow<UsageEntity?> = repository.observeTodayUsage(userId)
        .catch { error ->
            handleFlowError(error, "usage quota")
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val settings: StateFlow<StudioSettings> = prefs.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StudioSettings())

    private var videoDraftJob: Job? = null
    private var playbackJob: Job? = null
    private var recordTimerJob: Job? = null

    private fun handleFlowError(error: Throwable, label: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        Log.e(TAG, "Failed observing $label", root)
        emitMessage("Sync error ($label): ${root.localizedMessage ?: "Permission or network issue"}")
    }

    fun navigate(destination: StudioDestination) {
        _currentDestination.value = destination
    }

    fun openCreate(tab: CreateTab, inputMode: VideoInputMode? = null) {
        _createTab.value = tab
        if (inputMode != null) {
            _videoGenState.update { it.copy(inputMode = inputMode) }
        }
        _currentDestination.value = StudioDestination.CREATE
    }

    fun openAudio(tab: AudioStudioTab) {
        _audioState.update { it.copy(activeTab = tab) }
        _currentDestination.value = StudioDestination.AUDIO
    }

    fun openLibrary(tab: LibraryTab) {
        _libraryTab.value = tab
        _currentDestination.value = StudioDestination.PROJECTS
    }

    fun setCreateTab(tab: CreateTab) { _createTab.value = tab }
    fun setLibraryTab(tab: LibraryTab) { _libraryTab.value = tab }
    fun setAudioTab(tab: AudioStudioTab) { _audioState.update { it.copy(activeTab = tab) } }

    fun emitMessage(msg: String) {
        _snackbarMessage.tryEmit(msg)
    }

    // --- Video Generator Actions ---
    fun updateVideoGen(transform: (VideoGenUiState) -> VideoGenUiState) {
        _videoGenState.update(transform)
    }

    fun addReferenceImage(uri: Uri) {
        tryPersistReadPermission(uri)
        _videoGenState.update { state ->
            state.copy(referenceImageUris = (state.referenceImageUris + uri.toString()).distinct().take(4))
        }
    }

    fun removeReferenceImage(uriStr: String) {
        _videoGenState.update { state ->
            state.copy(referenceImageUris = state.referenceImageUris.filterNot { it == uriStr })
        }
    }

    fun enhancePromptWithAi() {
        val current = _videoGenState.value
        if (current.isEnhancing) return
        viewModelScope.launch {
            _videoGenState.update { it.copy(isEnhancing = true, errorMessage = null) }
            try {
                val enhanced = aiRepository.enhanceVideoPrompt(
                    prompt = current.prompt,
                    style = current.style,
                    camera = current.cameraMovement,
                    sceneDescription = current.sceneDescription
                )
                _videoGenState.update { it.copy(prompt = enhanced, isEnhancing = false) }
                repository.incrementUsage(aiDrafts = 1)
                emitMessage("Prompt enhanced with Gemini AI Logic.")
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Prompt enhancement timed out", e)
                _videoGenState.update { it.copy(isEnhancing = false, errorMessage = "Gemini timed out. Please try again.") }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Prompt enhancement failed", e)
                _videoGenState.update {
                    it.copy(isEnhancing = false, errorMessage = e.localizedMessage ?: "Failed to enhance prompt.")
                }
            }
        }
    }

    fun generateVideoDraft() {
        val state = _videoGenState.value
        if (state.prompt.isBlank() && state.referenceImageUris.isEmpty()) {
            _videoGenState.update { it.copy(errorMessage = "Enter a prompt or pick a reference image first.") }
            return
        }
        val limit = settings.value.dailyVideoJobLimit
        val used = todayUsage.value?.videoJobsQueued ?: 0
        if (used >= limit) {
            _videoGenState.update { it.copy(errorMessage = "Daily draft quota ($limit/$limit) reached. Adjust in Usage.") }
            return
        }
        videoDraftJob?.cancel()
        videoDraftJob = viewModelScope.launch {
            _videoGenState.update {
                it.copy(isGenerating = true, progress = 0.2f, progressLabel = "Drafting storyboard with Gemini...", errorMessage = null)
            }
            try {
                val result = aiRepository.buildVideoDraftPackage(
                    prompt = state.prompt,
                    negativePrompt = state.negativePrompt,
                    style = state.style,
                    durationSec = state.durationSec,
                    aspectRatio = state.aspectRatio,
                    camera = state.cameraMovement,
                    motionIntensity = state.motionIntensity,
                    sceneDescription = state.sceneDescription
                )
                _videoGenState.update {
                    it.copy(
                        isGenerating = false,
                        progress = 1f,
                        progressLabel = "Gemini storyboard ready — external MP4 renderer not connected",
                        draftResult = result
                    )
                }
                repository.incrementUsage(aiDrafts = 1, videoJobs = 1)
                repository.recordHistory(
                    title = state.prompt.take(40).ifBlank { "Image-to-Video Draft" },
                    kind = "VIDEO_DRAFT",
                    status = "PROVIDER_REQUIRED",
                    detail = "Storyboard drafted via Gemini AI Logic. Connect a backend video provider to render real MP4."
                )
                emitMessage("Gemini storyboard ready. Real MP4 requires an external video provider.")
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Video storyboard timed out", e)
                _videoGenState.update {
                    it.copy(isGenerating = false, progress = 0f, errorMessage = "Gemini timed out. Please try again.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Video storyboard failed", e)
                _videoGenState.update {
                    it.copy(
                        isGenerating = false,
                        progress = 0f,
                        errorMessage = e.localizedMessage ?: "Failed to generate storyboard."
                    )
                }
            }
        }
    }

    fun cancelVideoGeneration() {
        videoDraftJob?.cancel()
        videoDraftJob = null
        _videoGenState.update {
            it.copy(isGenerating = false, progress = 0f, progressLabel = "Cancelled")
        }
        emitMessage("Draft job cancelled.")
    }

    fun saveVideoDraftAsProject(openInEditor: Boolean) {
        val state = _videoGenState.value
        val draft = state.draftResult ?: return
        viewModelScope.launch {
            val sceneDuration = ((state.durationSec * 1000L) / draft.scenes.size.coerceAtLeast(1)).coerceAtLeast(2000L)
            val clips = draft.scenes.mapIndexed { idx, scene ->
                TimelineClip(
                    id = "clip_${UUID.randomUUID().toString().take(6)}",
                    title = "Scene ${scene.index}",
                    type = ClipType.VIDEO,
                    startMs = idx * sceneDuration,
                    durationMs = sceneDuration,
                    mediaUri = state.referenceImageUris.getOrNull(idx % state.referenceImageUris.size.coerceAtLeast(1)),
                    fallbackDrawable = when (idx % 3) {
                        0 -> StudioAssets.PROJ_NEON_CITY
                        1 -> StudioAssets.PROJ_FANTASY
                        else -> StudioAssets.PROJ_PRODUCT_AD
                    },
                    textContent = scene.overlayText,
                    transition = if (idx == 0) TransitionOption.FADE else TransitionOption.DISSOLVE
                )
            }
            val result = repository.createNewProject(
                title = state.prompt.trim().take(28).ifBlank { "AI Video Draft" },
                type = ProjectType.VIDEO,
                aspectRatio = state.aspectRatio,
                resolution = state.resolution,
                durationSec = state.durationSec,
                thumbnailKey = "neon_city",
                promptSummary = draft.enhancedPrompt,
                styleName = if (state.style == VideoStyleOption.CUSTOM && state.customStyleText.isNotBlank()) state.customStyleText else state.style.label,
                clips = clips
            )
            result.onSuccess { saved ->
                emitMessage("Saved to Cloud Firestore: ${saved.title}")
                if (openInEditor) loadProjectIntoEditor(saved)
            }.onFailure { err ->
                emitMessage("Failed to save project: ${err.localizedMessage ?: "error"}")
            }
        }
    }

    // --- AI Ad Maker Actions ---
    fun updateAdMaker(transform: (AdMakerUiState) -> AdMakerUiState) {
        _adMakerState.update(transform)
    }

    fun setAdProductImage(uri: Uri) {
        tryPersistReadPermission(uri)
        _adMakerState.update { it.copy(productImageUri = uri.toString()) }
    }

    fun setAdLogoImage(uri: Uri) {
        tryPersistReadPermission(uri)
        _adMakerState.update { it.copy(logoImageUri = uri.toString()) }
    }

    fun generateAdPackage() {
        val state = _adMakerState.value
        if (state.isGenerating) return
        viewModelScope.launch {
            _adMakerState.update { it.copy(isGenerating = true, errorMessage = null) }
            try {
                val res = aiRepository.generateAdPackage(
                    brandName = state.brandName,
                    productName = state.productName,
                    description = state.description,
                    mode = state.mode,
                    category = state.category,
                    template = state.template,
                    durationSec = state.durationSec,
                    callToAction = state.callToAction
                )
                _adMakerState.update { it.copy(isGenerating = false, result = res) }
                repository.incrementUsage(aiDrafts = 1, adScripts = 1)
                repository.recordHistory(
                    title = "${state.productName.ifBlank { "Product" }} — ${state.durationSec}s Ad",
                    kind = "AD_SCRIPT",
                    status = "DRAFT_READY",
                    detail = "Ad script & storyboard drafted via Gemini AI Logic (${state.template.label})."
                )
                emitMessage("Gemini ad script & storyboard ready.")
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Ad generation timed out", e)
                _adMakerState.update { it.copy(isGenerating = false, errorMessage = "Gemini timed out. Please try again.") }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Ad generation failed", e)
                _adMakerState.update {
                    it.copy(isGenerating = false, errorMessage = e.localizedMessage ?: "Failed to generate ad package.")
                }
            }
        }
    }

    fun sendAdToEditor() {
        val state = _adMakerState.value
        val ad = state.result ?: return
        viewModelScope.launch {
            val sliceMs = ((state.durationSec * 1000L) / ad.scenes.size.coerceAtLeast(1)).coerceAtLeast(1500L)
            val visualClips = ad.scenes.mapIndexed { idx, scene ->
                TimelineClip(
                    id = "clip_${UUID.randomUUID().toString().take(6)}",
                    title = "Ad Scene ${scene.index}",
                    type = ClipType.VIDEO,
                    startMs = idx * sliceMs,
                    durationMs = sliceMs,
                    mediaUri = state.productImageUri,
                    fallbackDrawable = StudioAssets.PROJ_PRODUCT_AD,
                    transition = if (idx == 0) TransitionOption.FADE else TransitionOption.SLIDE,
                    filter = VideoFilterOption.CINEMATIC
                )
            }
            val textClips = ad.scenes.mapIndexedNotNull { idx, scene ->
                scene.overlayText.takeIf { it.isNotBlank() }?.let { txt ->
                    TimelineClip(
                        id = "txt_${UUID.randomUUID().toString().take(6)}",
                        title = "Overlay ${scene.index}",
                        type = ClipType.TEXT,
                        startMs = idx * sliceMs + 200L,
                        durationMs = (sliceMs - 400L).coerceAtLeast(800L),
                        textContent = txt
                    )
                }
            }
            val result = repository.createNewProject(
                title = "${state.brandName.ifBlank { "Brand" }} ${state.productName.ifBlank { "Ad" }}".trim(),
                type = ProjectType.AD,
                aspectRatio = AspectRatioOption.PORTRAIT,
                resolution = ResolutionOption.FHD_1080,
                durationSec = state.durationSec,
                thumbnailKey = "product_ad",
                promptSummary = ad.tagline,
                styleName = state.template.label,
                clips = visualClips + textClips
            )
            result.onSuccess { loadProjectIntoEditor(it) }
                .onFailure { emitMessage("Failed to create ad project: ${it.localizedMessage ?: "error"}") }
        }
    }

    // --- Editor Actions ---
    fun loadProjectIntoEditor(project: ProjectEntity) {
        val decoded = StudioRepository.decodeClips(project.clipsJson)
        val clips = if (decoded.isNotEmpty()) decoded else listOf(
            TimelineClip(
                id = "clip_${UUID.randomUUID().toString().take(6)}",
                title = project.title.take(18),
                type = ClipType.VIDEO,
                startMs = 0L,
                durationMs = (project.durationSec * 1000L).coerceAtLeast(5000L),
                mediaUri = project.thumbnailUri,
                fallbackDrawable = StudioAssets.drawableForKey(project.thumbnailKey)
            )
        )
        _editorState.value = EditorUiState(
            projectId = project.id,
            projectTitle = project.title,
            aspectRatio = AspectRatioOption.entries.firstOrNull { it.name == project.aspectRatio } ?: AspectRatioOption.LANDSCAPE,
            resolution = ResolutionOption.entries.firstOrNull { it.name == project.resolution } ?: ResolutionOption.FHD_1080,
            clips = clips,
            selectedClipId = clips.firstOrNull()?.id
        )
        _currentDestination.value = StudioDestination.EDITOR
    }

    fun startFreshProject() {
        viewModelScope.launch {
            val s = settings.value
            val result = repository.createNewProject(
                title = "Studio Cut ${(projects.value.size + 1)}",
                type = ProjectType.EDITOR,
                aspectRatio = s.defaultAspectRatio,
                resolution = s.defaultResolution,
                durationSec = 15,
                thumbnailKey = "hero",
                clips = defaultStarterClips()
            )
            result.onSuccess { created ->
                loadProjectIntoEditor(created)
                emitMessage("New project created in Cloud Firestore.")
            }.onFailure { err ->
                emitMessage("Could not create project: ${err.localizedMessage ?: "error"}")
            }
        }
    }

    fun toggleEditorPlayback() {
        val currentlyPlaying = _editorState.value.isPlaying
        if (currentlyPlaying) {
            playbackJob?.cancel()
            _editorState.update { it.copy(isPlaying = false) }
        } else {
            _editorState.update { it.copy(isPlaying = true) }
            playbackJob?.cancel()
            playbackJob = viewModelScope.launch {
                while (true) {
                    delay(50L)
                    _editorState.update { st ->
                        val step = (50f * (st.selectedClip?.speed ?: 1f)).toLong().coerceAtLeast(15L)
                        val next = st.playheadMs + step
                        if (next >= st.totalDurationMs) st.copy(playheadMs = 0L) else st.copy(playheadMs = next)
                    }
                }
            }
        }
    }

    fun seekEditor(ms: Long) {
        _editorState.update { it.copy(playheadMs = ms.coerceIn(0L, it.totalDurationMs)) }
    }

    fun selectEditorClip(id: String) {
        _editorState.update { it.copy(selectedClipId = id) }
    }

    fun importMediaToEditor(uri: Uri, label: String) {
        tryPersistReadPermission(uri)
        _editorState.update { state ->
            val endOfVideos = state.clips.filter { it.type == ClipType.VIDEO }
                .maxOfOrNull { it.startMs + it.durationMs } ?: 0L
            val clip = TimelineClip(
                id = "clip_${UUID.randomUUID().toString().take(6)}",
                title = label,
                type = ClipType.VIDEO,
                startMs = endOfVideos,
                durationMs = 4500L,
                mediaUri = uri.toString(),
                transition = TransitionOption.FADE
            )
            TimelineOperations.appendClip(state, clip)
        }
        emitMessage("Media imported to Video track.")
    }

    fun addTextOverlay(text: String, isSubtitle: Boolean) {
        if (text.isBlank()) return
        _editorState.update { state ->
            val clip = TimelineClip(
                id = "txt_${UUID.randomUUID().toString().take(6)}",
                title = if (isSubtitle) "Subtitle" else "Title",
                type = ClipType.TEXT,
                startMs = state.playheadMs,
                durationMs = 3500L,
                textContent = text.trim(),
                isSubtitle = isSubtitle
            )
            TimelineOperations.appendClip(state, clip)
        }
        emitMessage(if (isSubtitle) "Subtitle added at playhead." else "Text overlay added.")
    }

    fun addSticker(stickerLabel: String) {
        _editorState.update { state ->
            val clip = TimelineClip(
                id = "stk_${UUID.randomUUID().toString().take(6)}",
                title = stickerLabel,
                type = ClipType.STICKER,
                startMs = state.playheadMs,
                durationMs = 3000L,
                textContent = stickerLabel
            )
            TimelineOperations.appendClip(state, clip)
        }
        emitMessage("Sticker '$stickerLabel' added.")
    }

    fun addAudioTrackToEditor(title: String, uri: String? = null, durationMs: Long = 8000L, isVoice: Boolean = false) {
        _editorState.update { state ->
            val clip = TimelineClip(
                id = "aud_${UUID.randomUUID().toString().take(6)}",
                title = title.take(20),
                type = if (isVoice) ClipType.VOICEOVER else ClipType.MUSIC,
                startMs = state.playheadMs,
                durationMs = durationMs.coerceAtLeast(2000L),
                mediaUri = uri,
                volume = if (isVoice) 1f else 0.7f
            )
            TimelineOperations.appendClip(state, clip)
        }
        emitMessage("Added '$title' to timeline.")
    }

    fun splitClip() = _editorState.update { TimelineOperations.splitAtPlayhead(it) }
    fun trimClipIn() = _editorState.update { TimelineOperations.trimSelected(it, 0L, -500L) }
    fun trimClipOut() = _editorState.update { TimelineOperations.trimSelected(it, 0L, 500L) }
    fun deleteClip() = _editorState.update { TimelineOperations.deleteSelected(it) }
    fun duplicateClip() = _editorState.update { TimelineOperations.duplicateSelected(it) }
    fun mergeClip() = _editorState.update { TimelineOperations.mergeWithNext(it) }
    fun setAspectRatio(ratio: AspectRatioOption) = _editorState.update { it.copy(aspectRatio = ratio) }
    fun toggleMasterMute() = _editorState.update { it.copy(masterMuted = !it.masterMuted) }
    fun setMusicVolume(v: Float) = _editorState.update { it.copy(musicVolume = v) }
    fun setVoiceVolume(v: Float) = _editorState.update { it.copy(voiceVolume = v) }
    fun updateEditorTitle(title: String) = _editorState.update { it.copy(projectTitle = title) }

    fun updateSelectedClip(transform: (TimelineClip) -> TimelineClip) {
        _editorState.update { TimelineOperations.updateSelected(it, transform) }
    }

    fun undoEditor() {
        _editorState.update { st ->
            val prev = st.undoStack.lastOrNull() ?: return@update st
            st.copy(
                clips = prev,
                undoStack = st.undoStack.dropLast(1),
                redoStack = st.redoStack + listOf(st.clips),
                selectedClipId = prev.firstOrNull()?.id
            )
        }
    }

    fun redoEditor() {
        _editorState.update { st ->
            val next = st.redoStack.lastOrNull() ?: return@update st
            st.copy(
                clips = next,
                redoStack = st.redoStack.dropLast(1),
                undoStack = st.undoStack + listOf(st.clips),
                selectedClipId = next.firstOrNull()?.id
            )
        }
    }

    fun saveEditorProject() {
        val st = _editorState.value
        viewModelScope.launch {
            val id = st.projectId
            val title = st.projectTitle.trim().ifBlank { "Untitled Sequence" }
            val thumbUri = st.clips.firstOrNull { it.type == ClipType.VIDEO }?.mediaUri
            val durationSec = (st.totalDurationMs / 1000L).toInt().coerceAtLeast(1)
            val styleName = st.selectedClip?.filter?.label ?: "Original"
            val result = if (id.isNullOrBlank()) {
                repository.createNewProject(
                    title = title,
                    type = ProjectType.EDITOR,
                    aspectRatio = st.aspectRatio,
                    resolution = st.resolution,
                    durationSec = durationSec,
                    thumbnailUri = thumbUri,
                    styleName = styleName,
                    clips = st.clips
                ).onSuccess { saved ->
                    _editorState.update { it.copy(projectId = saved.id, lastSavedMessage = "Synced to Cloud") }
                }.map { }
            } else {
                repository.saveProjectChanges(
                    id = id,
                    title = title,
                    aspectRatio = st.aspectRatio,
                    resolution = st.resolution,
                    durationSec = durationSec,
                    thumbnailUri = thumbUri,
                    styleName = styleName,
                    clips = st.clips
                ).onSuccess {
                    _editorState.update { it.copy(lastSavedMessage = "Synced to Cloud") }
                }
            }
            result.onSuccess {
                emitMessage("Project '$title' saved to Cloud Firestore.")
            }.onFailure { err ->
                emitMessage("Save failed: ${err.localizedMessage ?: "error"}")
            }
        }
    }

    fun exportEditorFramePng() {
        val st = _editorState.value
        if (st.isExporting) return
        viewModelScope.launch {
            _editorState.update { it.copy(isExporting = true) }
            val activeVideo = st.activeVisualClipAt(st.playheadMs)
            val overlay = st.activeOverlayTextsAt(st.playheadMs).firstOrNull()?.textContent.orEmpty()
            val res = FrameExporter.exportStillFramePng(
                context = appContext,
                projectTitle = st.projectTitle,
                aspectRatio = st.aspectRatio,
                activeClip = activeVideo,
                overlayText = overlay,
                fallbackResId = activeVideo?.fallbackDrawable ?: StudioAssets.PROJ_NEON_CITY
            )
            _editorState.update { it.copy(isExporting = false) }
            res.onSuccess { path ->
                repository.incrementUsage(exports = 1)
                repository.recordHistory(
                    title = "${st.projectTitle} — Frame Export",
                    kind = "FRAME_EXPORT",
                    status = "EXPORTED_PNG",
                    detail = "Saved composed PNG frame to $path. Full MP4 encoding requires a connected video backend.",
                    projectId = st.projectId,
                    outputPath = path
                )
                emitMessage("Exported composed PNG frame to $path")
            }.onFailure { err ->
                emitMessage("Export failed: ${err.localizedMessage ?: "unknown error"}")
            }
        }
    }

    // --- Audio Studio Actions ---
    fun updateAudioState(transform: (AudioStudioUiState) -> AudioStudioUiState) {
        _audioState.update(transform)
    }

    fun previewTts() {
        val st = _audioState.value
        val locale = Locale.forLanguageTag(st.selectedLocaleTag)
        val ok = audioEngine.speak(st.ttsScript, locale, st.pitch, st.speechRate)
        if (ok) {
            viewModelScope.launch { repository.incrementUsage(audioRenders = 1) }
        } else {
            emitMessage("Device Text-to-Speech is still initializing or unavailable.")
        }
    }

    fun stopAudio() {
        audioEngine.stopAllPlayback()
    }

    fun generateSampleVoiceoverScript() {
        viewModelScope.launch {
            val st = _audioState.value
            try {
                val script = aiRepository.generateVoiceoverScript(st.aiTopicHint, 15)
                _audioState.update { it.copy(ttsScript = script) }
                repository.incrementUsage(aiDrafts = 1)
                emitMessage("Voiceover script generated with Gemini AI Logic.")
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Voiceover script timed out", e)
                emitMessage("Gemini timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Voiceover script failed", e)
                emitMessage("Failed to generate script: ${e.localizedMessage ?: "error"}")
            }
        }
    }

    fun suggestMusicMood() {
        viewModelScope.launch {
            val hint = _audioState.value.musicMoodHint
            try {
                val suggestion = aiRepository.suggestMusicMood(hint)
                _audioState.update { it.copy(musicMoodSuggestion = suggestion) }
                repository.incrementUsage(aiDrafts = 1)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Music suggestion timed out", e)
                emitMessage("Gemini timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Music suggestion failed", e)
                emitMessage("Failed to suggest music mood: ${e.localizedMessage ?: "error"}")
            }
        }
    }

    fun playMusicLoop(preset: MusicLoopPreset) {
        audioEngine.playSynthPreset(preset, _audioState.value.previewVolume)
    }

    fun startVoiceRecording() {
        val res = audioEngine.startRecording()
        res.onSuccess {
            _audioState.update { it.copy(recordingElapsedMs = 0L) }
            recordTimerJob?.cancel()
            recordTimerJob = viewModelScope.launch {
                val started = System.currentTimeMillis()
                while (true) {
                    delay(100L)
                    _audioState.update { it.copy(recordingElapsedMs = System.currentTimeMillis() - started) }
                }
            }
        }.onFailure { err ->
            emitMessage("Could not start microphone: ${err.localizedMessage}")
        }
    }

    fun stopVoiceRecording() {
        recordTimerJob?.cancel()
        val result = audioEngine.stopRecording() ?: return
        val (file, durationMs) = result
        viewModelScope.launch {
            val clip = AudioClipEntity(
                id = "rec_${UUID.randomUUID().toString().take(8)}",
                title = "Voice Take ${(audioClips.value.size + 1)}",
                kind = "RECORDING",
                filePath = file.absolutePath,
                durationMs = durationMs,
                notes = "Recorded AAC m4a on device"
            )
            repository.saveAudioClip(clip)
            repository.recordHistory(
                title = clip.title,
                kind = "RECORDING",
                status = "SAVED_LOCAL",
                detail = "Saved ${(durationMs / 1000.0)}s voice recording locally.",
                outputPath = file.absolutePath
            )
            emitMessage("Saved recording: ${clip.title}")
        }
    }

    fun importAudioFile(uri: Uri, name: String) {
        tryPersistReadPermission(uri)
        viewModelScope.launch {
            val clip = AudioClipEntity(
                id = "aud_${UUID.randomUUID().toString().take(8)}",
                title = name.ifBlank { "Imported Audio" },
                kind = "IMPORTED",
                filePath = uri.toString(),
                durationMs = 10_000L,
                notes = "Imported via document picker"
            )
            repository.saveAudioClip(clip)
            emitMessage("Added audio clip: ${clip.title}")
        }
    }

    fun deleteAudioClip(id: String) {
        viewModelScope.launch { repository.deleteAudioClip(id) }
    }

    // --- Library & Settings Actions ---
    fun renameProject(id: String, name: String) {
        viewModelScope.launch {
            repository.renameProject(id, name)
                .onSuccess { emitMessage("Renamed project.") }
                .onFailure { emitMessage("Rename failed: ${it.localizedMessage ?: "error"}") }
        }
    }

    fun duplicateProject(id: String) {
        val source = projects.value.firstOrNull { it.id == id } ?: return
        viewModelScope.launch {
            repository.duplicateProject(source)
                .onSuccess { copy -> emitMessage("Duplicated as '${copy.title}'.") }
                .onFailure { emitMessage("Duplicate failed: ${it.localizedMessage ?: "error"}") }
        }
    }

    fun deleteProject(id: String) {
        viewModelScope.launch {
            repository.deleteProject(id)
                .onSuccess { emitMessage("Deleted project.") }
                .onFailure { emitMessage("Delete failed: ${it.localizedMessage ?: "error"}") }
        }
    }

    fun deleteHistoryItem(id: String) {
        viewModelScope.launch { repository.deleteHistory(id) }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
                .onSuccess { emitMessage("History cleared.") }
                .onFailure { emitMessage("Clear failed: ${it.localizedMessage ?: "error"}") }
        }
    }

    fun updateDefaultAspect(aspect: AspectRatioOption) {
        viewModelScope.launch { prefs.updateAspectRatio(aspect) }
    }

    fun updateDefaultResolution(res: ResolutionOption) {
        viewModelScope.launch { prefs.updateResolution(res) }
    }

    fun updateDailyAiLimit(limit: Int) {
        viewModelScope.launch { prefs.updateDailyAiLimit(limit) }
    }

    fun updateDailyVideoLimit(limit: Int) {
        viewModelScope.launch { prefs.updateDailyVideoLimit(limit) }
    }

    fun updateAutoSave(enabled: Boolean) {
        viewModelScope.launch { prefs.updateAutoSave(enabled) }
    }

    private fun tryPersistReadPermission(uri: Uri) {
        runCatching {
            appContext.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        playbackJob?.cancel()
        recordTimerJob?.cancel()
        videoDraftJob?.cancel()
        audioEngine.release()
    }
}
