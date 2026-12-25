package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.AudioClipEntity
import com.example.data.AudioStudioTab
import com.example.data.MusicLoopPreset
import com.example.data.StudioAssets
import com.example.ui.components.AiFirebaseNoticeBanner
import com.example.ui.components.GradientActionButton
import com.example.ui.components.StudioBrandMark
import com.example.ui.components.formatTimecode
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioRose
import com.example.ui.theme.StudioRoseSoft
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceHigh
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary
import com.example.ui.theme.StudioViolet
import com.example.viewmodel.AudioStudioUiState

@Composable
fun AudioStudioScreen(
    state: AudioStudioUiState,
    audioClips: List<AudioClipEntity>,
    ttsReady: Boolean,
    isSpeaking: Boolean,
    isRecording: Boolean,
    playingId: String?,
    onTabSelected: (AudioStudioTab) -> Unit,
    onUpdateState: ((AudioStudioUiState) -> AudioStudioUiState) -> Unit,
    onSpeakTts: () -> Unit,
    onStopAudio: () -> Unit,
    onGenerateSampleScript: () -> Unit,
    onSuggestMusicMood: () -> Unit,
    onPlayMusicLoop: (MusicLoopPreset) -> Unit,
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onPlayClip: (AudioClipEntity) -> Unit,
    onImportAudio: (Uri, String) -> Unit,
    onDeleteClip: (String) -> Unit,
    onAddTrackToEditor: (String, String?, Long, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var micPermissionDenied by remember { mutableStateOf(false) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            micPermissionDenied = false
            onStartRecording()
        } else {
            micPermissionDenied = true
        }
    }

    val audioFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportAudio(uri, uri.lastPathSegment?.substringAfterLast('/') ?: "Imported Audio")
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = StudioViolet,
        unfocusedBorderColor = StudioBorder,
        focusedTextColor = StudioTextPrimary,
        unfocusedTextColor = StudioTextPrimary,
        focusedContainerColor = StudioSurface,
        unfocusedContainerColor = StudioSurface
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(StudioObsidian)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StudioBrandMark()
                OutlinedButton(
                    onClick = { audioFilePicker.launch(arrayOf("audio/*")) },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Import Audio")
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = StudioSurface,
                border = BorderStroke(1.dp, StudioBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AudioStudioTab.entries.forEach { tab ->
                        val selected = state.activeTab == tab
                        Surface(
                            onClick = { onTabSelected(tab) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) StudioViolet else StudioSurface,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("audio_tab_${tab.name.lowercase()}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) StudioTextPrimary else StudioTextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (state.activeTab) {
                AudioStudioTab.VOICE -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = StudioSurfaceHigh,
                            border = BorderStroke(1.dp, StudioBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("On-Device Text-to-Speech", style = MaterialTheme.typography.titleMedium, color = StudioTextPrimary)
                                    Text(
                                        text = if (ttsReady) "Engine Ready" else "Loading...",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (ttsReady) StudioEmerald else StudioTextSecondary
                                    )
                                }
                                OutlinedTextField(
                                    value = state.ttsScript,
                                    onValueChange = { v -> onUpdateState { it.copy(ttsScript = v) } },
                                    label = { Text("Voiceover Script") },
                                    minLines = 3,
                                    maxLines = 6,
                                    colors = fieldColors,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("voice_script_input")
                                )
                                Text("Voice Locale", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf("en-US" to "US English", "en-GB" to "UK English", "en-CA" to "Canadian", "en-IN" to "Indian English").forEach { (tag, label) ->
                                        FilterChip(
                                            selected = state.selectedLocaleTag == tag,
                                            onClick = { onUpdateState { it.copy(selectedLocaleTag = tag) } },
                                            label = { Text(label) },
                                            modifier = Modifier.height(48.dp)
                                        )
                                    }
                                }
                                Text("Pitch: ${String.format(java.util.Locale.US, "%.2f", state.pitch)}x", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                                Slider(
                                    value = state.pitch,
                                    onValueChange = { v -> onUpdateState { it.copy(pitch = v) } },
                                    valueRange = 0.6f..1.6f
                                )
                                Text("Speed: ${String.format(java.util.Locale.US, "%.2f", state.speechRate)}x", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                                Slider(
                                    value = state.speechRate,
                                    onValueChange = { v -> onUpdateState { it.copy(speechRate = v) } },
                                    valueRange = 0.5f..1.8f
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    GradientActionButton(
                                        text = if (isSpeaking) "Speaking..." else "Preview Voice",
                                        onClick = onSpeakTts,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("tts_preview_button"),
                                        icon = {
                                            Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = StudioTextPrimary, modifier = Modifier.size(18.dp))
                                        }
                                    )
                                    OutlinedButton(
                                        onClick = onStopAudio,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.height(50.dp)
                                    ) {
                                        Icon(Icons.Rounded.Stop, contentDescription = "Stop")
                                    }
                                }
                                OutlinedButton(
                                    onClick = { onAddTrackToEditor("VO Track", null, 8000L, true) },
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Attach Voiceover Marker to Editor")
                                }
                            }
                        }
                    }

                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = StudioSurface,
                            border = BorderStroke(1.dp, StudioBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AiFirebaseNoticeBanner(
                                    message = stringResource(R.string.notice_ai_firebase_required),
                                    compact = true
                                )
                                OutlinedTextField(
                                    value = state.aiTopicHint,
                                    onValueChange = { v -> onUpdateState { it.copy(aiTopicHint = v) } },
                                    label = { Text("Script Topic") },
                                    singleLine = true,
                                    colors = fieldColors,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedButton(
                                    onClick = onGenerateSampleScript,
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Generate Voiceover with Gemini")
                                }
                            }
                        }
                    }
                }

                AudioStudioTab.RECORD -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = StudioSurfaceHigh,
                            border = BorderStroke(1.dp, if (isRecording) StudioRose else StudioBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(84.dp)
                                        .clip(CircleShape)
                                        .background(if (isRecording) StudioRoseSoft else StudioSurface),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Mic,
                                        contentDescription = "Microphone status",
                                        tint = if (isRecording) StudioRose else StudioCyan,
                                        modifier = Modifier.size(40.dp)
                                    )
                                }
                                Text(
                                    text = if (isRecording) formatTimecode(state.recordingElapsedMs) else "Ready to Record",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = StudioTextPrimary
                                )
                                Text(
                                    text = if (isRecording) "Recording AAC (.m4a) locally..." else "Captures crisp studio voiceovers directly on device.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StudioTextSecondary
                                )

                                if (micPermissionDenied) {
                                    Text(
                                        text = "Microphone permission was denied. Enable it in Android Settings to record voiceovers.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = StudioRose
                                    )
                                }

                                Button(
                                    onClick = {
                                        if (isRecording) {
                                            onStopRecording()
                                        } else {
                                            val granted = ContextCompat.checkSelfPermission(
                                                context,
                                                Manifest.permission.RECORD_AUDIO
                                            ) == PackageManager.PERMISSION_GRANTED
                                            if (granted) onStartRecording()
                                            else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isRecording) StudioRose else StudioViolet
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("record_toggle_button")
                                ) {
                                    Icon(
                                        imageVector = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(if (isRecording) "Stop & Save Take" else "Start Recording")
                                }
                            }
                        }
                    }

                    item {
                        Text("Saved Takes & Imported Audio (${audioClips.size})", style = MaterialTheme.typography.titleMedium, color = StudioTextPrimary)
                    }

                    if (audioClips.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = StudioSurface,
                                border = BorderStroke(1.dp, StudioBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "No recordings yet. Tap Start Recording or Import Audio above.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StudioTextSecondary,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        items(audioClips, key = { it.id }) { clip ->
                            SavedAudioClipRow(
                                clip = clip,
                                isPlaying = playingId == clip.id,
                                onPlay = { if (playingId == clip.id) onStopAudio() else onPlayClip(clip) },
                                onAddToEditor = { onAddTrackToEditor(clip.title, clip.filePath, clip.durationMs, clip.kind == "RECORDING") },
                                onDelete = { onDeleteClip(clip.id) }
                            )
                        }
                    }
                }

                AudioStudioTab.MUSIC -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = StudioSurface,
                            border = BorderStroke(1.dp, StudioBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("Preview Volume: ${(state.previewVolume * 100).toInt()}%", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                                Slider(
                                    value = state.previewVolume,
                                    onValueChange = { v -> onUpdateState { it.copy(previewVolume = v) } }
                                )
                                AiFirebaseNoticeBanner(
                                    message = "AI music generation requires a connected cloud music provider. Built-in royalty-free synth loops play real audio locally.",
                                    compact = true
                                )
                                OutlinedTextField(
                                    value = state.musicMoodHint,
                                    onValueChange = { v -> onUpdateState { it.copy(musicMoodHint = v) } },
                                    label = { Text("Mood Prompt (for sample cue)") },
                                    singleLine = true,
                                    colors = fieldColors,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedButton(
                                    onClick = onSuggestMusicMood,
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Suggest Mood with Gemini")
                                }
                                if (state.musicMoodSuggestion.isNotBlank()) {
                                    Text(state.musicMoodSuggestion, style = MaterialTheme.typography.bodySmall, color = StudioCyan)
                                }
                            }
                        }
                    }

                    items(StudioAssets.MUSIC_LIBRARY, key = { it.id }) { preset ->
                        val playing = playingId == preset.id
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = StudioSurfaceHigh,
                            border = BorderStroke(1.dp, if (playing) StudioCyan else StudioBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(StudioViolet.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = StudioCyan)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(preset.title, style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary, maxLines = 1)
                                    Text("${preset.mood} • ${preset.bpm} BPM • ${preset.durationSec}s", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                                }
                                IconButton(
                                    onClick = { onPlayMusicLoop(preset) },
                                    modifier = Modifier.testTag("play_music_${preset.id}")
                                ) {
                                    Icon(
                                        imageVector = if (playing) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                        contentDescription = if (playing) "Stop loop" else "Play loop",
                                        tint = if (playing) StudioRose else StudioCyan
                                    )
                                }
                                IconButton(
                                    onClick = { onAddTrackToEditor(preset.title, null, preset.durationSec * 1000L, false) }
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Add to editor", tint = StudioEmerald)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedAudioClipRow(
    clip: AudioClipEntity,
    isPlaying: Boolean,
    onPlay: () -> Unit,
    onAddToEditor: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = StudioSurfaceHigh,
        border = BorderStroke(1.dp, if (isPlaying) StudioCyan else StudioBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = onPlay) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Stop playback" else "Play recording",
                    tint = if (isPlaying) StudioRose else StudioCyan
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(clip.title, style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${clip.kind} • ${formatTimecode(clip.durationMs)}", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
            }
            IconButton(onClick = onAddToEditor) {
                Icon(Icons.Rounded.Add, contentDescription = "Add to editor", tint = StudioEmerald)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.Delete, contentDescription = "Delete audio", tint = StudioRose)
            }
        }
    }
}
