package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AdCategoryOption
import com.example.data.AdModeOption
import com.example.data.AdTemplateOption
import com.example.data.StudioAssets
import com.example.ui.components.AiFirebaseNoticeBanner
import com.example.ui.components.GradientActionButton
import com.example.ui.components.StudioAsyncImage
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceHigh
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary
import com.example.ui.theme.StudioViolet
import com.example.viewmodel.AdMakerUiState

@Composable
fun AdMakerPane(
    state: AdMakerUiState,
    onUpdate: ((AdMakerUiState) -> AdMakerUiState) -> Unit,
    onPickProductImage: (Uri) -> Unit,
    onPickLogoImage: (Uri) -> Unit,
    onGenerateAd: () -> Unit,
    onSendToEditor: () -> Unit,
    modifier: Modifier = Modifier
) {
    val productPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) onPickProductImage(uri) }

    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) onPickLogoImage(uri) }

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
        item {
            AiFirebaseNoticeBanner(
                message = stringResource(R.string.notice_ai_firebase_required),
                compact = true
            )
        }

        // Ad Mode Selector
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Advertisement Mode", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdModeOption.entries.forEach { mode ->
                        FilterChip(
                            selected = state.mode == mode,
                            onClick = { onUpdate { it.copy(mode = mode) } },
                            label = { Text(mode.label, maxLines = 1) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
            }
        }

        // Category Selector
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Category", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdCategoryOption.entries.forEach { cat ->
                        FilterChip(
                            selected = state.category == cat,
                            onClick = { onUpdate { it.copy(category = cat) } },
                            label = { Text(cat.label, maxLines = 1) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
            }
        }

        // Brand, Product, Description, CTA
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
                    Text("Brand & Product Details", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
                    OutlinedTextField(
                        value = state.brandName,
                        onValueChange = { v -> onUpdate { it.copy(brandName = v) } },
                        label = { Text("Brand Name") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ad_brand_input")
                    )
                    OutlinedTextField(
                        value = state.productName,
                        onValueChange = { v -> onUpdate { it.copy(productName = v) } },
                        label = { Text("Product Name") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ad_product_input")
                    )
                    OutlinedTextField(
                        value = state.description,
                        onValueChange = { v -> onUpdate { it.copy(description = v) } },
                        label = { Text("Product Description / Key Benefits") },
                        minLines = 2,
                        maxLines = 4,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = state.callToAction,
                        onValueChange = { v -> onUpdate { it.copy(callToAction = v) } },
                        label = { Text("Call-to-Action Text") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Product Image & Logo Upload via Photo Picker
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = StudioSurface,
                    border = BorderStroke(1.dp, StudioBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StudioAsyncImage(
                            model = state.productImageUri?.let { Uri.parse(it) },
                            fallbackRes = StudioAssets.PROJ_PRODUCT_AD,
                            contentDescription = "Product image preview",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(80.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        OutlinedButton(
                            onClick = { productPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("ad_pick_product_button"),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Product Photo", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = StudioSurface,
                    border = BorderStroke(1.dp, StudioBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StudioAsyncImage(
                            model = state.logoImageUri?.let { Uri.parse(it) },
                            fallbackRes = StudioAssets.HERO_STUDIO,
                            contentDescription = "Brand logo preview",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(80.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        OutlinedButton(
                            onClick = { logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("ad_pick_logo_button"),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Brand Logo", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }
                    }
                }
            }
        }

        // Templates, Duration & Options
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
                    Text("Ad Template & Duration", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AdTemplateOption.entries.forEach { tpl ->
                            FilterChip(
                                selected = state.template == tpl,
                                onClick = { onUpdate { it.copy(template = tpl) } },
                                label = { Text(tpl.label, maxLines = 1) },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(5, 10, 15, 30).forEach { sec ->
                            FilterChip(
                                selected = state.durationSec == sec,
                                onClick = { onUpdate { it.copy(durationSec = sec) } },
                                label = { Text("${sec}s") },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = state.includeVoiceover,
                            onClick = { onUpdate { it.copy(includeVoiceover = !it.includeVoiceover) } },
                            label = { Text("VO") },
                            modifier = Modifier.weight(1f).height(48.dp)
                        )
                        FilterChip(
                            selected = state.includeMusic,
                            onClick = { onUpdate { it.copy(includeMusic = !it.includeMusic) } },
                            label = { Text("Music") },
                            modifier = Modifier.weight(1f).height(48.dp)
                        )
                        FilterChip(
                            selected = state.includeSfx,
                            onClick = { onUpdate { it.copy(includeSfx = !it.includeSfx) } },
                            label = { Text("SFX") },
                            modifier = Modifier.weight(1f).height(48.dp)
                        )
                        FilterChip(
                            selected = state.includeAnimatedText,
                            onClick = { onUpdate { it.copy(includeAnimatedText = !it.includeAnimatedText) } },
                            label = { Text("Text") },
                            modifier = Modifier.weight(1f).height(48.dp)
                        )
                    }
                }
            }
        }

        item {
            GradientActionButton(
                text = if (state.isGenerating) "Writing Ad with Gemini..." else "Generate Ad Script & Storyboard",
                onClick = onGenerateAd,
                enabled = !state.isGenerating,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("generate_ad_button"),
                icon = {
                    Icon(Icons.Rounded.Campaign, contentDescription = null, tint = StudioTextPrimary, modifier = Modifier.size(18.dp))
                }
            )
        }

        val res = state.result
        if (res != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = StudioSurfaceHigh,
                    border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.5f)),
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
                        Text(res.headline, style = MaterialTheme.typography.titleLarge, color = StudioTextPrimary)
                        Text(res.tagline, style = MaterialTheme.typography.bodyMedium, color = StudioCyan)

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = StudioSurface,
                            border = BorderStroke(1.dp, StudioBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = res.script,
                                style = MaterialTheme.typography.bodySmall,
                                color = StudioTextSecondary,
                                modifier = Modifier.padding(12.dp)
                            )
                        }

                        res.scenes.forEach { scene ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = StudioSurface,
                                border = BorderStroke(1.dp, StudioBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text("Beat ${scene.index} • ${scene.timeRange}", style = MaterialTheme.typography.labelMedium, color = StudioViolet)
                                    Text(scene.visualDescription, style = MaterialTheme.typography.bodyMedium, color = StudioTextPrimary)
                                    Text("VO: \"${scene.voiceoverLine}\"", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                                }
                            }
                        }

                        GradientActionButton(
                            text = "Send Storyboard to Video Editor",
                            onClick = onSendToEditor,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("send_ad_to_editor_button"),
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
