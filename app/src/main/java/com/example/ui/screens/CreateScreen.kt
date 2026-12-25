package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.CreateTab
import com.example.ui.components.StudioBrandMark
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary
import com.example.ui.theme.StudioViolet
import com.example.viewmodel.AdMakerUiState
import com.example.viewmodel.VideoGenUiState

@Composable
fun CreateScreen(
    activeTab: CreateTab,
    onTabSelected: (CreateTab) -> Unit,
    videoState: VideoGenUiState,
    onUpdateVideo: ((VideoGenUiState) -> VideoGenUiState) -> Unit,
    onAddReferenceImage: (Uri) -> Unit,
    onRemoveReferenceImage: (String) -> Unit,
    onEnhancePrompt: () -> Unit,
    onGenerateVideoDraft: () -> Unit,
    onCancelVideoDraft: () -> Unit,
    onSaveVideoDraft: (Boolean) -> Unit,
    adState: AdMakerUiState,
    onUpdateAd: ((AdMakerUiState) -> AdMakerUiState) -> Unit,
    onPickProductImage: (Uri) -> Unit,
    onPickLogoImage: (Uri) -> Unit,
    onGenerateAd: () -> Unit,
    onSendAdToEditor: () -> Unit,
    onOpenProviderSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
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
                Text(
                    text = "AI CREATE",
                    style = MaterialTheme.typography.labelMedium,
                    color = StudioTextSecondary
                )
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
                    CreateTab.entries.forEach { tab ->
                        val selected = tab == activeTab
                        Surface(
                            onClick = { onTabSelected(tab) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) StudioViolet else StudioSurface,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("create_tab_${tab.name.lowercase()}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) StudioTextPrimary else StudioTextSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        when (activeTab) {
            CreateTab.VIDEO_GEN -> VideoGeneratorPane(
                state = videoState,
                onUpdate = onUpdateVideo,
                onAddReferenceImage = onAddReferenceImage,
                onRemoveReferenceImage = onRemoveReferenceImage,
                onEnhancePrompt = onEnhancePrompt,
                onGenerateDraft = onGenerateVideoDraft,
                onCancel = onCancelVideoDraft,
                onSaveDraft = onSaveVideoDraft,
                onOpenProviderSettings = onOpenProviderSettings,
                modifier = Modifier.weight(1f)
            )

            CreateTab.AD_MAKER -> AdMakerPane(
                state = adState,
                onUpdate = onUpdateAd,
                onPickProductImage = onPickProductImage,
                onPickLogoImage = onPickLogoImage,
                onGenerateAd = onGenerateAd,
                onSendToEditor = onSendAdToEditor,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
