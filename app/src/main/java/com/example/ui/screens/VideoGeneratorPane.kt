package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AspectRatioOption
import com.example.data.CameraMovementOption
import com.example.data.ResolutionOption
import com.example.data.StudioAssets
import com.example.data.VideoInputMode
import com.example.data.VideoStyleOption
import com.example.ui.components.AiFirebaseNoticeBanner
import com.example.ui.components.GradientActionButton
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioAsyncImage
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioAmberSoft
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioRose
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceHigh
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary
import com.example.ui.theme.StudioViolet
import com.example.ui.theme.StudioVioletSoft
import com.example.viewmodel.VideoGenUiState

@Composable
fun VideoGeneratorPane(
    state: VideoGenUiState,
    onUpdate: ((VideoGenUiState) -> VideoGenUiState) -> Unit,
    onAddReferenceImage: (Uri) -> Unit,
    onRemoveReferenceImage: (String) -> Unit,
    onEnhancePrompt: () -> Unit,
    onGenerateDraft: () -> Unit,
    onCancel: () -> Unit,
    onSaveDraft: (Boolean) -> Unit,
    onOpenProviderSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onAddReferenceImage(uri)
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = StudioViolet,
        unfocusedBorderColor = StudioBorder,
        focusedTextColor = StudioTextPrimary,
        unfocusedTextColor = StudioTextPrimary,
        focusedContainerColor = StudioSurface,
        unfocusedContainerColor = StudioSurface,
        focusedLabelColor = StudioCyan,
        unfocusedLabelColor = StudioTextSecondary
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Honest Provider Status Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = StudioAmberSoft,
                border = BorderStroke(1.dp, StudioAmber.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudOff,
                                contentDescription = "Video provider disconnected",
                                tint = StudioAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Video Provider Not Connected",
                                style = MaterialTheme.typography.titleSmall,
                                color = StudioTextPrimary
                            )
                        }
                        StatusPill(text = "Draft Only")
                    }
                    Text(
                        text = stringResource(R.string.notice_video_provider_missing),
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioTextSecondary
                    )
                    TextButton(
                        onClick = onOpenProviderSettings,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("View API Setup Status", color = StudioCyan)
                    }
                }
            }
        }

        // Mode Toggle: Text to Video / Image to Video
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VideoInputMode.entries.forEach { mode ->
                    val selected = state.inputMode == mode
                    FilterChip(
                        selected = selected,
                        onClick = { onUpdate { it.copy(inputMode = mode) } },
                        label = { Text(mode.label, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = StudioVioletSoft,
                            selectedLabelColor = StudioTextPrimary,
                            containerColor = StudioSurface,
                            labelColor = StudioTextSecondary
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .weight(1f)
                            .testTag("videogen_mode_${mode.name.lowercase()}")
                    )
                }
            }
        }

        // Prompt Input + Enhance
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
                        Text("Video Prompt", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
                        OutlinedButton(
                            onClick = onEnhancePrompt,
                            enabled = !state.isEnhancing,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, StudioViolet),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = StudioCyan),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("enhance_prompt_button")
                        ) {
                            if (state.isEnhancing) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = StudioCyan)
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                            Text("Enhance with Gemini", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    OutlinedTextField(
                        value = state.prompt,
                        onValueChange = { v -> onUpdate { it.copy(prompt = v, errorMessage = null) } },
                        placeholder = { Text("Describe the shot, subject, lighting, mood...") },
                        minLines = 3,
                        maxLines = 5,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("videogen_prompt_input")
                    )

                    OutlinedTextField(
                        value = state.sceneDescription,
                        onValueChange = { v -> onUpdate { it.copy(sceneDescription = v) } },
                        label = { Text("Scene Description (Optional)") },
                        singleLine = false,
                        maxLines = 2,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = state.negativePrompt,
                        onValueChange = { v -> onUpdate { it.copy(negativePrompt = v) } },
                        label = { Text("Negative Prompt") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Reference Images (Zero-permission Android Photo Picker)
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = StudioSurface,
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Reference Images (${state.referenceImageUris.size}/4)", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
                            Text("Uses Android Photo Picker (no storage permission).", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                        }
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("pick_reference_image_button")
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Add")
                        }
                    }

                    if (state.referenceImageUris.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(state.referenceImageUris, key = { it }) { uriStr ->
                                Box(modifier = Modifier.size(84.dp)) {
                                    StudioAsyncImage(
                                        model = Uri.parse(uriStr),
                                        fallbackRes = StudioAssets.HERO_STUDIO,
                                        contentDescription = "Reference image",
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                    IconButton(
                                        onClick = { onRemoveReferenceImage(uriStr) },
                                        modifier = Modifier.align(Alignment.TopEnd)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(StudioObsidian.copy(alpha = 0.85f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Remove image", tint = StudioTextPrimary, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Video Style Selector (all 10 requested styles)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Video Style", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VideoStyleOption.entries.forEach { style ->
                        val selected = state.style == style
                        FilterChip(
                            selected = selected,
                            onClick = { onUpdate { it.copy(style = style) } },
                            label = { Text("${style.label} • ${style.tag}", maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = StudioVioletSoft,
                                selectedLabelColor = StudioTextPrimary,
                                containerColor = StudioSurface,
                                labelColor = StudioTextSecondary
                            ),
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
                AnimatedVisibility(visible = state.style == VideoStyleOption.CUSTOM) {
                    OutlinedTextField(
                        value = state.customStyleText,
                        onValueChange = { v -> onUpdate { it.copy(customStyleText = v) } },
                        label = { Text("Custom Style Description") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Duration, Aspect Ratio, Resolution
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = StudioSurface,
                border = BorderStroke(1.dp, StudioBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Format & Duration", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(5, 10, 15, 20, 30).forEach { sec ->
                            FilterChip(
                                selected = state.durationSec == sec,
                                onClick = { onUpdate { it.copy(durationSec = sec) } },
                                label = { Text("${sec}s") },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AspectRatioOption.entries.forEach { aspect ->
                            FilterChip(
                                selected = state.aspectRatio == aspect,
                                onClick = { onUpdate { it.copy(aspectRatio = aspect) } },
                                label = { Text(aspect.label) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ResolutionOption.entries.forEach { res ->
                            FilterChip(
                                selected = state.resolution == res,
                                onClick = { onUpdate { it.copy(resolution = res) } },
                                label = { Text(res.label) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            )
                        }
                    }
                }
            }
        }

        // Camera, Motion Intensity & Audio Toggles
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = StudioSurface,
                border = BorderStroke(1.dp, StudioBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Camera Movement", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CameraMovementOption.entries.forEach { cam ->
                            FilterChip(
                                selected = state.cameraMovement == cam,
                                onClick = { onUpdate { it.copy(cameraMovement = cam) } },
                                label = { Text(cam.label, maxLines = 1) },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Motion Intensity", style = MaterialTheme.typography.bodyMedium, color = StudioTextSecondary)
                        Text("${(state.motionIntensity * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = StudioCyan)
                    }
                    Slider(
                        value = state.motionIntensity,
                        onValueChange = { v -> onUpdate { it.copy(motionIntensity = v) } },
                        colors = SliderDefaults.colors(thumbColor = StudioCyan, activeTrackColor = StudioViolet)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Audio Track Enabled", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
                        Switch(
                            checked = state.audioEnabled,
                            onCheckedChange = { on -> onUpdate { it.copy(audioEnabled = on) } }
                        )
                    }
                    AnimatedVisibility(visible = state.audioEnabled) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = state.includeMusic,
                                onClick = { onUpdate { it.copy(includeMusic = !it.includeMusic) } },
                                label = { Text("Music") },
                                modifier = Modifier.height(48.dp).weight(1f)
                            )
                            FilterChip(
                                selected = state.includeSfx,
                                onClick = { onUpdate { it.copy(includeSfx = !it.includeSfx) } },
                                label = { Text("SFX") },
                                modifier = Modifier.height(48.dp).weight(1f)
                            )
                            FilterChip(
                                selected = state.includeVoiceover,
                                onClick = { onUpdate { it.copy(includeVoiceover = !it.includeVoiceover) } },
                                label = { Text("Voiceover") },
                                modifier = Modifier.height(48.dp).weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Error Message
        if (state.errorMessage != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = StudioRose.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, StudioRose.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = state.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioRose,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        // Generate / Cancel Actions + Progress
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GradientActionButton(
                        text = if (state.isGenerating) "Drafting..." else "Generate Storyboard Draft",
                        onClick = onGenerateDraft,
                        enabled = !state.isGenerating,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("generate_video_draft_button"),
                        icon = {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = StudioTextPrimary, modifier = Modifier.size(18.dp))
                        }
                    )
                    if (state.isGenerating) {
                        OutlinedButton(
                            onClick = onCancel,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, StudioRose),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = StudioRose),
                            modifier = Modifier
                                .height(50.dp)
                                .testTag("cancel_generation_button")
                        ) {
                            Icon(Icons.Rounded.Cancel, contentDescription = "Cancel", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Cancel")
                        }
                    }
                }

                AnimatedVisibility(visible = state.isGenerating || state.progress > 0f) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LinearProgressIndicator(
                            progress = { state.progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(99.dp)),
                            color = StudioCyan,
                            trackColor = StudioSurfaceHigh
                        )
                        Text(
                            text = state.progressLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioTextSecondary
                        )
                    }
                }
            }
        }

        // Draft Result Preview (never pretends a real MP4 was generated!)
        val draft = state.draftResult
        if (draft != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = StudioSurfaceHigh,
                    border = BorderStroke(1.dp, StudioViolet.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AiFirebaseNoticeBanner(
                            message = stringResource(R.string.notice_ai_firebase_required),
                            compact = true
                        )
                        Text("Storyboard Blueprint (No MP4 Rendered)", style = MaterialTheme.typography.titleMedium, color = StudioTextPrimary)
                        Text(draft.storyboardSummary, style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)

                        draft.scenes.forEach { scene ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = StudioSurface,
                                border = BorderStroke(1.dp, StudioBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = "Scene ${scene.index} • ${scene.timeRange}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = StudioCyan
                                    )
                                    Text(
                                        text = scene.visualDescription,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = StudioTextPrimary,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Camera: ${scene.cameraDirection}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = StudioTextSecondary
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onSaveDraft(false) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Save Draft")
                            }
                            GradientActionButton(
                                text = "Open in Editor",
                                onClick = { onSaveDraft(true) },
                                modifier = Modifier.weight(1f),
                                icon = {
                                    Icon(Icons.Rounded.MovieCreation, contentDescription = null, tint = StudioTextPrimary, modifier = Modifier.size(18.dp))
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
