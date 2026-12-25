package com.example.viewmodel

import com.example.data.AspectRatioOption
import com.example.data.ClipType
import com.example.data.ResolutionOption
import com.example.data.StudioAssets
import com.example.data.TimelineClip
import com.example.data.TransitionOption
import com.example.data.VideoFilterOption
import java.util.UUID

data class EditorUiState(
    val projectId: String? = null,
    val projectTitle: String = "Untitled Sequence",
    val aspectRatio: AspectRatioOption = AspectRatioOption.LANDSCAPE,
    val resolution: ResolutionOption = ResolutionOption.FHD_1080,
    val clips: List<TimelineClip> = defaultStarterClips(),
    val selectedClipId: String? = "clip_v1",
    val playheadMs: Long = 0L,
    val isPlaying: Boolean = false,
    val masterMuted: Boolean = false,
    val musicVolume: Float = 0.7f,
    val voiceVolume: Float = 1.0f,
    val undoStack: List<List<TimelineClip>> = emptyList(),
    val redoStack: List<List<TimelineClip>> = emptyList(),
    val lastSavedMessage: String? = null,
    val isExporting: Boolean = false
) {
    val totalDurationMs: Long
        get() = clips.maxOfOrNull { it.startMs + it.durationMs }?.coerceAtLeast(5000L) ?: 10_000L

    val selectedClip: TimelineClip?
        get() = clips.firstOrNull { it.id == selectedClipId } ?: clips.firstOrNull()

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    fun activeVisualClipAt(ms: Long): TimelineClip? {
        val visuals = clips.filter { it.type == ClipType.VIDEO }.sortedBy { it.startMs }
        return visuals.firstOrNull { ms in it.startMs until (it.startMs + it.durationMs) }
            ?: visuals.lastOrNull { it.startMs <= ms }
            ?: visuals.firstOrNull()
    }

    fun activeOverlayTextsAt(ms: Long): List<TimelineClip> {
        return clips.filter {
            (it.type == ClipType.TEXT || it.type == ClipType.STICKER) &&
                ms in it.startMs until (it.startMs + it.durationMs)
        }
    }
}

fun defaultStarterClips(): List<TimelineClip> = listOf(
    TimelineClip(
        id = "clip_v1",
        title = "Opening Shot",
        type = ClipType.VIDEO,
        startMs = 0L,
        durationMs = 5000L,
        fallbackDrawable = StudioAssets.PROJ_NEON_CITY,
        filter = VideoFilterOption.CINEMATIC,
        transition = TransitionOption.FADE
    ),
    TimelineClip(
        id = "clip_v2",
        title = "Product Hero",
        type = ClipType.VIDEO,
        startMs = 5000L,
        durationMs = 5000L,
        fallbackDrawable = StudioAssets.PROJ_PRODUCT_AD,
        filter = VideoFilterOption.NONE,
        transition = TransitionOption.DISSOLVE
    ),
    TimelineClip(
        id = "clip_v3",
        title = "Fantasy Outro",
        type = ClipType.VIDEO,
        startMs = 10000L,
        durationMs = 5000L,
        fallbackDrawable = StudioAssets.PROJ_FANTASY,
        filter = VideoFilterOption.VIBRANT,
        transition = TransitionOption.ZOOM
    ),
    TimelineClip(
        id = "clip_t1",
        title = "Main Title",
        type = ClipType.TEXT,
        startMs = 500L,
        durationMs = 4000L,
        textContent = "CINEMATIC AI STUDIO",
        isSubtitle = false
    ),
    TimelineClip(
        id = "clip_m1",
        title = "Midnight Horizon",
        type = ClipType.MUSIC,
        startMs = 0L,
        durationMs = 15000L,
        volume = 0.7f
    )
)

object TimelineOperations {
    fun pushHistory(state: EditorUiState, newClips: List<TimelineClip>): EditorUiState {
        val nextUndo = (state.undoStack + listOf(state.clips)).takeLast(25)
        return state.copy(
            clips = newClips,
            undoStack = nextUndo,
            redoStack = emptyList()
        )
    }

    fun splitAtPlayhead(state: EditorUiState): EditorUiState {
        val target = state.selectedClip ?: return state
        val splitPoint = state.playheadMs
        val localOffset = splitPoint - target.startMs
        val minPart = 500L
        val effectiveOffset = if (localOffset in minPart until (target.durationMs - minPart)) {
            localOffset
        } else {
            target.durationMs / 2L
        }
        if (target.durationMs < minPart * 2) return state

        val first = target.copy(durationMs = effectiveOffset)
        val second = target.copy(
            id = "clip_${UUID.randomUUID().toString().take(6)}",
            title = "${target.title} B",
            startMs = target.startMs + effectiveOffset,
            durationMs = target.durationMs - effectiveOffset
        )
        val updated = state.clips.flatMap { if (it.id == target.id) listOf(first, second) else listOf(it) }
        return pushHistory(state, updated).copy(selectedClipId = second.id)
    }

    fun trimSelected(state: EditorUiState, deltaStartMs: Long, deltaDurationMs: Long): EditorUiState {
        val target = state.selectedClip ?: return state
        val newStart = (target.startMs + deltaStartMs).coerceAtLeast(0L)
        val newDur = (target.durationMs + deltaDurationMs).coerceIn(500L, 60_000L)
        val updated = state.clips.map {
            if (it.id == target.id) it.copy(startMs = newStart, durationMs = newDur) else it
        }
        return pushHistory(state, updated)
    }

    fun deleteSelected(state: EditorUiState): EditorUiState {
        val targetId = state.selectedClipId ?: return state
        val remaining = state.clips.filterNot { it.id == targetId }
        val compacted = compactVideoTrack(remaining)
        return pushHistory(state, compacted).copy(
            selectedClipId = compacted.firstOrNull()?.id
        )
    }

    fun duplicateSelected(state: EditorUiState): EditorUiState {
        val target = state.selectedClip ?: return state
        val copy = target.copy(
            id = "clip_${UUID.randomUUID().toString().take(6)}",
            title = "${target.title} Copy",
            startMs = target.startMs + target.durationMs
        )
        val updated = state.clips + copy
        return pushHistory(state, updated).copy(selectedClipId = copy.id)
    }

    fun mergeWithNext(state: EditorUiState): EditorUiState {
        val target = state.selectedClip ?: return state
        val sameTrack = state.clips.filter { it.type == target.type }.sortedBy { it.startMs }
        val idx = sameTrack.indexOfFirst { it.id == target.id }
        if (idx < 0 || idx >= sameTrack.lastIndex) return state
        val next = sameTrack[idx + 1]
        val merged = target.copy(
            title = "${target.title} + ${next.title}".take(28),
            durationMs = (next.startMs + next.durationMs) - target.startMs
        )
        val updated = state.clips
            .filterNot { it.id == next.id }
            .map { if (it.id == target.id) merged else it }
        return pushHistory(state, updated).copy(selectedClipId = merged.id)
    }

    fun updateSelected(state: EditorUiState, transform: (TimelineClip) -> TimelineClip): EditorUiState {
        val target = state.selectedClip ?: return state
        val updated = state.clips.map { if (it.id == target.id) transform(it) else it }
        return pushHistory(state, updated)
    }

    fun appendClip(state: EditorUiState, clip: TimelineClip): EditorUiState {
        val updated = state.clips + clip
        return pushHistory(state, updated).copy(selectedClipId = clip.id)
    }

    private fun compactVideoTrack(clips: List<TimelineClip>): List<TimelineClip> {
        val videos = clips.filter { it.type == ClipType.VIDEO }.sortedBy { it.startMs }
        var cursor = 0L
        val repacked = videos.map {
            val moved = it.copy(startMs = cursor)
            cursor += it.durationMs
            moved
        }
        return clips.filterNot { it.type == ClipType.VIDEO } + repacked
    }
}
