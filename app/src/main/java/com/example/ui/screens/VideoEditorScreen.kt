package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Merge
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.AspectRatioOption
import com.example.data.ClipType
import com.example.data.StudioAssets
import com.example.data.TimelineClip
import com.example.data.TransitionOption
import com.example.data.VideoFilterOption
import com.example.ui.components.InfoNoteCard
import com.example.ui.components.buildComposeColorMatrix
import com.example.ui.components.formatTimecode
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioMagenta
import com.example.ui.theme.StudioNavy
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioRose
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceHigh
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary
import com.example.ui.theme.StudioViolet
import com.example.ui.theme.StudioVioletSoft
import com.example.viewmodel.EditorUiState

@Composable
fun VideoEditorScreen(
    state: EditorUiState,
    onTogglePlay: () -> Unit,
    onSeek: (Long) -> Unit,
    onSelectClip: (String) -> Unit,
    onImportMedia: (Uri, String) -> Unit,
    onAddText: (String, Boolean) -> Unit,
    onAddSticker: (String) -> Unit,
    onSplit: () -> Unit,
    onTrimIn: () -> Unit,
    onTrimOut: () -> Unit,
    onDelete: () -> Unit,
    onDuplicate: () -> Unit,
    onMerge: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onSave: () -> Unit,
    onExportFrame: () -> Unit,
    onSetAspectRatio: (AspectRatioOption) -> Unit,
    onToggleMute: () -> Unit,
    onSetMusicVolume: (Float) -> Unit,
    onSetVoiceVolume: (Float) -> Unit,
    onUpdateTitle: (String) -> Unit,
    onUpdateSelected: ((TimelineClip) -> TimelineClip) -> Unit,
    modifier: Modifier = Modifier
) {
    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onImportMedia(uri, "Imported Media")
    }

    var showTextDialog by remember { mutableStateOf(false) }
    var dialogIsSubtitle by remember { mutableStateOf(false) }
    var textDraft by remember { mutableStateOf("") }
    var activeToolGroup by remember { mutableStateOf("Edit") }

    val activeVisual = state.activeVisualClipAt(state.playheadMs)
    val activeOverlays = state.activeOverlayTextsAt(state.playheadMs)
    val selected = state.selectedClip

    if (showTextDialog) {
        AlertDialog(
            onDismissRequest = { showTextDialog = false },
            containerColor = StudioSurfaceHigh,
            title = { Text(if (dialogIsSubtitle) "Add Subtitle" else "Add Text Overlay", color = StudioTextPrimary) },
            text = {
                OutlinedTextField(
                    value = textDraft,
                    onValueChange = { textDraft = it },
                    label = { Text("Overlay text") },
                    singleLine = false,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onAddText(textDraft, dialogIsSubtitle)
                    textDraft = ""
                    showTextDialog = false
                }) { Text("Add", color = StudioCyan) }
            },
            dismissButton = {
                TextButton(onClick = { showTextDialog = false }) { Text("Cancel", color = StudioTextSecondary) }
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(StudioObsidian)
    ) {
        // Editor Top Bar
        Surface(
            color = StudioNavy,
            border = BorderStroke(1.dp, StudioBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onUndo, enabled = state.canUndo, modifier = Modifier.testTag("editor_undo_button")) {
                    Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo", tint = if (state.canUndo) StudioTextPrimary else StudioTextSecondary.copy(0.4f))
                }
                IconButton(onClick = onRedo, enabled = state.canRedo, modifier = Modifier.testTag("editor_redo_button")) {
                    Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo", tint = if (state.canRedo) StudioTextPrimary else StudioTextSecondary.copy(0.4f))
                }
                Text(
                    text = state.projectTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = StudioTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp)
                )
                IconButton(onClick = onSave, modifier = Modifier.testTag("editor_save_button")) {
                    Icon(Icons.Rounded.Save, contentDescription = "Save Project", tint = StudioCyan)
                }
                IconButton(onClick = onExportFrame, enabled = !state.isExporting, modifier = Modifier.testTag("editor_export_button")) {
                    if (state.isExporting) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = StudioViolet)
                    } else {
                        Icon(Icons.Rounded.Download, contentDescription = "Export PNG Frame", tint = StudioViolet)
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Live Preview Player
            item {
                val aspect = if (state.aspectRatio == AspectRatioOption.PORTRAIT) 4f / 3.6f else state.aspectRatio.ratio
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(aspect.coerceIn(0.8f, 1.85f))
                        .clip(RoundedCornerShape(18.dp))
                        .background(StudioSurface),
                    contentAlignment = Alignment.Center
                ) {
                    val colorFilter = activeVisual?.let {
                        ColorFilter.colorMatrix(
                            buildComposeColorMatrix(it.filter, it.brightness, it.contrast, it.saturation)
                        )
                    }
                    val previewPainter = if (LocalInspectionMode.current) {
                        painterResource(activeVisual?.fallbackDrawable ?: StudioAssets.PROJ_NEON_CITY)
                    } else null

                    AsyncImage(
                        model = activeVisual?.mediaUri?.let { Uri.parse(it) }
                            ?: (activeVisual?.fallbackDrawable ?: StudioAssets.PROJ_NEON_CITY),
                        contentDescription = "Video editor preview",
                        placeholder = previewPainter,
                        error = painterResource(StudioAssets.PROJ_NEON_CITY),
                        colorFilter = colorFilter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                rotationZ = activeVisual?.rotationDeg ?: 0f
                                val sc = activeVisual?.scale ?: 1f
                                scaleX = sc
                                scaleY = sc
                            }
                    )

                    // Active Text & Sticker Overlays
                    activeOverlays.forEach { ov ->
                        if (ov.type == ClipType.STICKER) {
                            Surface(
                                color = StudioViolet,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(14.dp)
                            ) {
                                Text(
                                    text = ov.textContent,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = StudioTextPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        } else {
                            Surface(
                                color = StudioObsidian.copy(alpha = 0.72f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .align(if (ov.isSubtitle) Alignment.BottomCenter else Alignment.Center)
                                    .padding(horizontal = 18.dp, vertical = 14.dp)
                            ) {
                                Text(
                                    text = ov.textContent,
                                    style = if (ov.isSubtitle) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleLarge,
                                    color = StudioTextPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    // Active timecode + filter badge
                    Surface(
                        color = StudioObsidian.copy(alpha = 0.78f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "${activeVisual?.filter?.label ?: "Original"} • ${state.aspectRatio.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioCyan,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Playback Transport & Scrubber
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(onClick = onTogglePlay, modifier = Modifier.testTag("editor_play_pause_button")) {
                            Icon(
                                imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (state.isPlaying) "Pause" else "Play",
                                tint = StudioCyan,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Text(
                            text = "${formatTimecode(state.playheadMs)} / ${formatTimecode(state.totalDurationMs)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = StudioTextPrimary
                        )
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = onToggleMute) {
                            Icon(
                                imageVector = if (state.masterMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = "Mute toggle",
                                tint = if (state.masterMuted) StudioRose else StudioTextSecondary
                            )
                        }
                    }
                    Slider(
                        value = state.playheadMs.toFloat(),
                        onValueChange = { onSeek(it.toLong()) },
                        valueRange = 0f..state.totalDurationMs.toFloat().coerceAtLeast(1000f),
                        colors = SliderDefaults.colors(thumbColor = StudioCyan, activeTrackColor = StudioViolet)
                    )
                }
            }

            // Multi-Track Timeline
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = StudioSurface,
                    border = BorderStroke(1.dp, StudioBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .padding(12.dp)
                            .horizontalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TimelineTrackRow(
                            label = "VIDEO",
                            accent = StudioViolet,
                            clips = state.clips.filter { it.type == ClipType.VIDEO },
                            selectedId = state.selectedClipId,
                            onSelect = onSelectClip
                        )
                        TimelineTrackRow(
                            label = "TEXT",
                            accent = StudioCyan,
                            clips = state.clips.filter { it.type == ClipType.TEXT || it.type == ClipType.STICKER },
                            selectedId = state.selectedClipId,
                            onSelect = onSelectClip
                        )
                        TimelineTrackRow(
                            label = "AUDIO",
                            accent = StudioEmerald,
                            clips = state.clips.filter { it.type == ClipType.MUSIC || it.type == ClipType.VOICEOVER },
                            selectedId = state.selectedClipId,
                            onSelect = onSelectClip
                        )
                    }
                }
            }

            // Tool Group Tabs
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Edit", "Color & FX", "Transform", "Overlays", "Audio").forEach { grp ->
                        FilterChip(
                            selected = activeToolGroup == grp,
                            onClick = { activeToolGroup = grp },
                            label = { Text(grp, maxLines = 1) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
            }

            // Active Tool Controls
            item {
                when (activeToolGroup) {
                    "Edit" -> {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = StudioSurfaceHigh,
                            border = BorderStroke(1.dp, StudioBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    EditorActionChip("Import", Icons.Rounded.AddPhotoAlternate) {
                                        mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    }
                                    EditorActionChip("Split", Icons.Rounded.ContentCut, onClick = onSplit)
                                    EditorActionChip("Merge", Icons.Rounded.Merge, onClick = onMerge)
                                    EditorActionChip("Copy", Icons.Rounded.ContentCopy, onClick = onDuplicate)
                                    EditorActionChip("Delete", Icons.Rounded.Delete, tint = StudioRose, onClick = onDelete)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(onClick = onTrimIn, modifier = Modifier.weight(1f).height(48.dp)) {
                                        Text("-0.5s Trim", maxLines = 1)
                                    }
                                    OutlinedButton(onClick = onTrimOut, modifier = Modifier.weight(1f).height(48.dp)) {
                                        Text("+0.5s Extend", maxLines = 1)
                                    }
                                }
                                Text("Speed: ${selected?.speed ?: 1f}x", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                                Slider(
                                    value = selected?.speed ?: 1f,
                                    onValueChange = { s -> onUpdateSelected { it.copy(speed = (s * 4).toInt() / 4f) } },
                                    valueRange = 0.25f..3.0f
                                )
                                Text("Transition", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    TransitionOption.entries.forEach { tr ->
                                        FilterChip(
                                            selected = selected?.transition == tr,
                                            onClick = { onUpdateSelected { it.copy(transition = tr) } },
                                            label = { Text(tr.label) },
                                            modifier = Modifier.height(48.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    "Color & FX" -> {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = StudioSurfaceHigh,
                            border = BorderStroke(1.dp, StudioBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("Filter Presets", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    VideoFilterOption.entries.forEach { f ->
                                        FilterChip(
                                            selected = selected?.filter == f,
                                            onClick = { onUpdateSelected { it.copy(filter = f) } },
                                            label = { Text(f.label, maxLines = 1) },
                                            modifier = Modifier.height(48.dp)
                                        )
                                    }
                                }
                                Text("Brightness", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                                Slider(
                                    value = selected?.brightness ?: 0f,
                                    onValueChange = { v -> onUpdateSelected { it.copy(brightness = v) } },
                                    valueRange = -1f..1f
                                )
                                Text("Contrast", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                                Slider(
                                    value = selected?.contrast ?: 1f,
                                    onValueChange = { v -> onUpdateSelected { it.copy(contrast = v) } },
                                    valueRange = 0.5f..1.8f
                                )
                                Text("Saturation", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                                Slider(
                                    value = selected?.saturation ?: 1f,
                                    onValueChange = { v -> onUpdateSelected { it.copy(saturation = v) } },
                                    valueRange = 0f..2f
                                )
                            }
                        }
                    }

                    "Transform" -> {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = StudioSurfaceHigh,
                            border = BorderStroke(1.dp, StudioBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Canvas Ratio", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AspectRatioOption.entries.forEach { r ->
                                        FilterChip(
                                            selected = state.aspectRatio == r,
                                            onClick = { onSetAspectRatio(r) },
                                            label = { Text(r.label) },
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        )
                                    }
                                }
                                Text("Crop / Zoom (${((selected?.scale ?: 1f) * 100).toInt()}%)", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                                Slider(
                                    value = selected?.scale ?: 1f,
                                    onValueChange = { v -> onUpdateSelected { it.copy(scale = v) } },
                                    valueRange = 0.8f..2.2f
                                )
                                OutlinedButton(
                                    onClick = { onUpdateSelected { it.copy(rotationDeg = (it.rotationDeg + 90f) % 360f) } },
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.RotateRight, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Rotate 90° (${selected?.rotationDeg?.toInt() ?: 0}°)")
                                }
                            }
                        }
                    }

                    "Overlays" -> {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = StudioSurfaceHigh,
                            border = BorderStroke(1.dp, StudioBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { dialogIsSubtitle = false; showTextDialog = true },
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.TextFields, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Add Text")
                                    }
                                    OutlinedButton(
                                        onClick = { dialogIsSubtitle = true; showTextDialog = true },
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Subtitles, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Subtitle")
                                    }
                                }
                                Text("Stickers", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    StudioAssets.STICKER_OPTIONS.forEach { stk ->
                                        FilterChip(
                                            selected = false,
                                            onClick = { onAddSticker(stk) },
                                            label = { Text(stk) },
                                            modifier = Modifier.height(48.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = StudioSurfaceHigh,
                            border = BorderStroke(1.dp, StudioBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("Music Track Volume (${(state.musicVolume * 100).toInt()}%)", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                                Slider(value = state.musicVolume, onValueChange = onSetMusicVolume)
                                Text("Voiceover Volume (${(state.voiceVolume * 100).toInt()}%)", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                                Slider(value = state.voiceVolume, onValueChange = onSetVoiceVolume)
                            }
                        }
                    }
                }
            }

            // Honest Export Note
            item {
                InfoNoteCard(
                    title = "Frame Export vs MP4 Rendering",
                    body = "Tap Export to save a real composed PNG frame (with filters, rotation & text overlays) to Pictures/CinematicAIStudio. Full H.264 MP4 video encoding requires connecting a backend rendering provider."
                )
            }
        }
    }
}

@Composable
private fun TimelineTrackRow(
    label: String,
    accent: androidx.compose.ui.graphics.Color,
    clips: List<TimelineClip>,
    selectedId: String?,
    onSelect: (String) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            modifier = Modifier.width(46.dp)
        )
        if (clips.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = StudioObsidian.copy(alpha = 0.6f),
                border = BorderStroke(1.dp, StudioBorder),
                modifier = Modifier
                    .width(220.dp)
                    .height(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("Empty track", style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary)
                }
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                clips.sortedBy { it.startMs }.forEach { clip ->
                    val isSelected = clip.id == selectedId
                    val widthDp = (clip.durationMs / 45f).coerceIn(88f, 220f).dp
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) accent.copy(alpha = 0.34f) else StudioSurfaceHigh,
                        border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) accent else StudioBorder),
                        modifier = Modifier
                            .width(widthDp)
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelect(clip.id) }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = clip.title,
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${String.format(java.util.Locale.US, "%.1f", clip.durationMs / 1000f)}s",
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioTextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorActionChip(
    label: String,
    icon: ImageVector,
    tint: androidx.compose.ui.graphics.Color = StudioCyan,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = StudioSurface,
        border = BorderStroke(1.dp, StudioBorder),
        modifier = Modifier.height(48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = StudioTextPrimary, maxLines = 1)
        }
    }
}
