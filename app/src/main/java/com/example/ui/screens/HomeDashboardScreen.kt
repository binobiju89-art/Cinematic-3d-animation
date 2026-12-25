package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AudioStudioTab
import com.example.data.CreateTab
import com.example.data.LibraryTab
import com.example.data.ProjectEntity
import com.example.data.StudioAssets
import com.example.data.StudioDestination
import com.example.data.StudioSettings
import com.example.data.UsageEntity
import com.example.data.VideoInputMode
import com.example.ui.components.AiFirebaseNoticeBanner
import com.example.ui.components.GradientActionButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioAsyncImage
import com.example.ui.components.StudioBrandMark
import com.example.ui.components.formatDateShort
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioBlueSoft
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCardGlowGradient
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioHeroOverlay
import com.example.ui.theme.StudioMagenta
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioRose
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceHigh
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary
import com.example.ui.theme.StudioViolet
import com.example.ui.theme.StudioVioletSoft

private data class StudioToolItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color,
    val onClick: () -> Unit
)

@Composable
fun HomeDashboardScreen(
    projects: List<ProjectEntity>,
    usage: UsageEntity?,
    settings: StudioSettings,
    onNewProject: () -> Unit,
    onOpenCreate: (CreateTab, VideoInputMode?) -> Unit,
    onOpenEditor: () -> Unit,
    onOpenAudio: (AudioStudioTab) -> Unit,
    onOpenLibrary: (LibraryTab) -> Unit,
    onOpenProject: (ProjectEntity) -> Unit,
    onOpenHelp: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tools = listOf(
        StudioToolItem("ai_video", "AI Video Gen", "Prompt & style drafts", Icons.Rounded.AutoAwesome, StudioViolet) {
            onOpenCreate(CreateTab.VIDEO_GEN, VideoInputMode.TEXT_TO_VIDEO)
        },
        StudioToolItem("ai_ad", "AI Ad Maker", "Scripts & storyboards", Icons.Rounded.Campaign, StudioCyan) {
            onOpenCreate(CreateTab.AD_MAKER, null)
        },
        StudioToolItem("img_to_vid", "Image to Video", "Photo motion briefs", Icons.Rounded.Image, StudioMagenta) {
            onOpenCreate(CreateTab.VIDEO_GEN, VideoInputMode.IMAGE_TO_VIDEO)
        },
        StudioToolItem("txt_to_vid", "Text to Video", "Scene-by-scene draft", Icons.Rounded.TextFields, StudioEmerald) {
            onOpenCreate(CreateTab.VIDEO_GEN, VideoInputMode.TEXT_TO_VIDEO)
        },
        StudioToolItem("video_editor", "Video Editor", "Multi-track timeline", Icons.Rounded.MovieCreation, StudioAmber) {
            onOpenEditor()
        },
        StudioToolItem("voice_studio", "Voice Studio", "Device TTS & scripts", Icons.Rounded.GraphicEq, StudioCyan) {
            onOpenAudio(AudioStudioTab.VOICE)
        },
        StudioToolItem("music_studio", "Music Studio", "Synth loops & tracks", Icons.Rounded.MusicNote, StudioViolet) {
            onOpenAudio(AudioStudioTab.MUSIC)
        },
        StudioToolItem("rec_studio", "Recording", "Mic voiceover takes", Icons.Rounded.Mic, StudioRose) {
            onOpenAudio(AudioStudioTab.RECORD)
        },
        StudioToolItem("my_projects", "My Projects", "Cloud synced", Icons.Rounded.FolderOpen, StudioEmerald) {
            onOpenLibrary(LibraryTab.PROJECTS)
        },
        StudioToolItem("history", "Video History", "Drafts & exports", Icons.Rounded.History, StudioAmber) {
            onOpenLibrary(LibraryTab.HISTORY)
        },
        StudioToolItem("settings", "Settings", "Quota & providers", Icons.Rounded.Settings, StudioTextSecondary) {
            onOpenLibrary(LibraryTab.SETTINGS)
        },
        StudioToolItem("help", "Help & Support", "Setup & guides", Icons.AutoMirrored.Rounded.HelpOutline, StudioCyan) {
            onOpenHelp()
        }
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(StudioObsidian),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Brand Top Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StudioBrandMark()
                StatusPill(text = "Local Mode", isPositive = false)
            }
        }

        // Cinematic Hero Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, StudioBorder),
                color = StudioSurface
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 10f)
                ) {
                    StudioAsyncImage(
                        model = null,
                        fallbackRes = StudioAssets.HERO_STUDIO,
                        contentDescription = stringResource(R.string.cd_hero_banner),
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(StudioHeroOverlay)
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = StudioVioletSoft.copy(alpha = 0.9f),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, StudioViolet.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Videocam,
                                    contentDescription = null,
                                    tint = StudioCyan,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "CREATIVE SUITE • FREE LOCAL MODE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioTextPrimary
                                )
                            }
                        }
                        Text(
                            text = "Direct bold visuals, ads & soundscapes.",
                            style = MaterialTheme.typography.headlineMedium,
                            color = StudioTextPrimary,
                            maxLines = 2
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GradientActionButton(
                                text = "New Project",
                                onClick = onNewProject,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_new_project_button"),
                                icon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        tint = StudioTextPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            )
                            Surface(
                                onClick = onOpenEditor,
                                shape = RoundedCornerShape(14.dp),
                                color = StudioSurfaceHigh.copy(alpha = 0.92f),
                                border = BorderStroke(1.dp, StudioBorder),
                                modifier = Modifier
                                    .height(50.dp)
                                    .testTag("home_open_editor_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MovieCreation,
                                        contentDescription = null,
                                        tint = StudioCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Editor",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = StudioTextPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Honest Firebase / Sample Notice
        item {
            AiFirebaseNoticeBanner(
                message = stringResource(R.string.notice_ai_firebase_required) + " " +
                    stringResource(R.string.notice_local_storage),
                compact = true
            )
        }

        // Studio Tools Grid (2-column pairs for clean responsiveness)
        item {
            SectionHeader(title = "Studio Tools")
        }

        items(tools.chunked(2)) { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { tool ->
                    StudioToolCard(
                        item = tool,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
        }

        // Recent Projects Carousel
        item {
            SectionHeader(
                title = "Recent Projects",
                actionLabel = "See All",
                onActionClick = { onOpenLibrary(LibraryTab.PROJECTS) }
            )
        }

        if (projects.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = StudioSurface,
                    border = BorderStroke(1.dp, StudioBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FolderOpen,
                            contentDescription = null,
                            tint = StudioViolet,
                            modifier = Modifier.size(32.dp)
                        )
                        Text("No projects yet", style = MaterialTheme.typography.titleMedium, color = StudioTextPrimary)
                        Text(
                            "Tap New Project to start building your first timeline cut.",
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioTextSecondary
                        )
                    }
                }
            }
        } else {
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(end = 8.dp)
                ) {
                    items(projects.take(6), key = { it.id }) { proj ->
                        RecentProjectCard(
                            project = proj,
                            onClick = { onOpenProject(proj) }
                        )
                    }
                }
            }
        }

        // Free Usage Summary Strip
        item {
            val aiUsed = usage?.aiDraftsUsed ?: 0
            val aiLimit = settings.dailyAiDraftLimit.coerceAtLeast(1)
            val ratio = (aiUsed.toFloat() / aiLimit).coerceIn(0f, 1f)
            Surface(
                onClick = { onOpenLibrary(LibraryTab.USAGE) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_usage_card"),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, StudioBorder),
                color = Color.Transparent
            ) {
                Column(
                    modifier = Modifier
                        .background(StudioCardGlowGradient)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Free Daily Quota",
                                style = MaterialTheme.typography.titleMedium,
                                color = StudioTextPrimary
                            )
                            Text(
                                text = "No hidden fees • No auto subscriptions",
                                style = MaterialTheme.typography.bodySmall,
                                color = StudioTextSecondary
                            )
                        }
                        Text(
                            text = "$aiUsed / $aiLimit drafts",
                            style = MaterialTheme.typography.labelMedium,
                            color = StudioCyan
                        )
                    }
                    LinearProgressIndicator(
                        progress = { ratio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(99.dp)),
                        color = StudioViolet,
                        trackColor = StudioBlueSoft
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioToolCard(
    item: StudioToolItem,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = item.onClick,
        shape = RoundedCornerShape(16.dp),
        color = StudioSurface,
        border = BorderStroke(1.dp, StudioBorder),
        modifier = modifier
            .height(82.dp)
            .testTag("tool_${item.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(item.tint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = item.title,
                    tint = item.tint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = StudioTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun RecentProjectCard(
    project: ProjectEntity,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .width(210.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("recent_project_${project.id}"),
        shape = RoundedCornerShape(18.dp),
        color = StudioSurface,
        border = BorderStroke(1.dp, StudioBorder)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(118.dp)
            ) {
                StudioAsyncImage(
                    model = project.thumbnailUri,
                    fallbackRes = StudioAssets.drawableForKey(project.thumbnailKey),
                    contentDescription = project.title,
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    color = StudioObsidian.copy(alpha = 0.8f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                ) {
                    Text(
                        text = "${project.durationSec}s • ${project.resolution.removePrefix("HD_").removePrefix("FHD_")}p",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioCyan,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = project.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = StudioTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${project.type} • ${formatDateShort(project.createdAt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioTextSecondary,
                    maxLines = 1
                )
            }
        }
    }
}
