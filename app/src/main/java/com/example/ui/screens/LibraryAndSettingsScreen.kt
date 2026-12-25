package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AspectRatioOption
import com.example.data.HistoryEntity
import com.example.data.LibraryTab
import com.example.data.ProjectEntity
import com.example.data.ResolutionOption
import com.example.data.StudioAssets
import com.example.data.StudioSettings
import com.example.data.UsageEntity
import com.example.ui.components.InfoNoteCard
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioAsyncImage
import com.example.ui.components.StudioBrandMark
import com.example.ui.components.formatDateShort
import com.example.ui.theme.StudioBlueSoft
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioRose
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceHigh
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary
import com.example.ui.theme.StudioViolet

@Composable
fun LibraryAndSettingsScreen(
    activeTab: LibraryTab,
    projects: List<ProjectEntity>,
    history: List<HistoryEntity>,
    usage: UsageEntity?,
    settings: StudioSettings,
    onTabSelected: (LibraryTab) -> Unit,
    onNewProject: () -> Unit,
    onOpenProject: (ProjectEntity) -> Unit,
    onRenameProject: (String, String) -> Unit,
    onDuplicateProject: (String) -> Unit,
    onDeleteProject: (String) -> Unit,
    onDeleteHistory: (String) -> Unit,
    onClearHistory: () -> Unit,
    onUpdateAspect: (AspectRatioOption) -> Unit,
    onUpdateResolution: (ResolutionOption) -> Unit,
    onUpdateDailyAiLimit: (Int) -> Unit,
    onUpdateDailyVideoLimit: (Int) -> Unit,
    onUpdateAutoSave: (Boolean) -> Unit,
    onOpenHelp: () -> Unit,
    userEmail: String? = null,
    onSignOut: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var renameTarget by remember { mutableStateOf<ProjectEntity?>(null) }
    var renameText by remember { mutableStateOf("") }

    if (renameTarget != null) {
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = StudioSurfaceHigh,
            title = { Text("Rename Project", color = StudioTextPrimary) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = { Text("Project name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    renameTarget?.let { onRenameProject(it.id, renameText) }
                    renameTarget = null
                }) { Text("Save", color = StudioCyan) }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel", color = StudioTextSecondary) }
            }
        )
    }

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
                    onClick = onOpenHelp,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Help")
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LibraryTab.entries.forEach { tab ->
                    FilterChip(
                        selected = activeTab == tab,
                        onClick = { onTabSelected(tab) },
                        label = { Text(tab.label, maxLines = 1) },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("library_tab_${tab.name.lowercase()}")
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (activeTab) {
                LibraryTab.PROJECTS -> {
                    item {
                        InfoNoteCard(
                            title = "Local Device Storage",
                            body = stringResource(R.string.notice_local_storage)
                        )
                    }
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                placeholder = { Text("Search projects...") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                onClick = onNewProject,
                                shape = RoundedCornerShape(14.dp),
                                color = StudioViolet,
                                modifier = Modifier.size(52.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Add, contentDescription = "New Project", tint = StudioTextPrimary)
                                }
                            }
                        }
                    }

                    val filtered = projects.filter {
                        searchQuery.isBlank() || it.title.contains(searchQuery, ignoreCase = true) ||
                            it.type.contains(searchQuery, ignoreCase = true)
                    }

                    if (filtered.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = StudioSurface,
                                border = BorderStroke(1.dp, StudioBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = StudioViolet, modifier = Modifier.size(32.dp))
                                    Text("No matching projects", style = MaterialTheme.typography.titleMedium, color = StudioTextPrimary)
                                }
                            }
                        }
                    } else {
                        items(filtered, key = { it.id }) { proj ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = StudioSurfaceHigh,
                                border = BorderStroke(1.dp, StudioBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onOpenProject(proj) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    StudioAsyncImage(
                                        model = proj.thumbnailUri,
                                        fallbackRes = StudioAssets.drawableForKey(proj.thumbnailKey),
                                        contentDescription = proj.title,
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(proj.title, style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${proj.type} • ${proj.durationSec}s • ${formatDateShort(proj.updatedAt)}", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                                        Text(proj.styleName, style = MaterialTheme.typography.labelSmall, color = StudioCyan, maxLines = 1)
                                    }
                                    Row {
                                        IconButton(onClick = { renameTarget = proj; renameText = proj.title }) {
                                            Icon(Icons.Rounded.Edit, contentDescription = "Rename", tint = StudioTextSecondary, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { onDuplicateProject(proj.id) }) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate", tint = StudioCyan, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { onDeleteProject(proj.id) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = StudioRose, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                LibraryTab.HISTORY -> {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Draft & Export History (${history.size})", style = MaterialTheme.typography.titleMedium, color = StudioTextPrimary)
                            if (history.isNotEmpty()) {
                                TextButton(onClick = onClearHistory) {
                                    Text("Clear All", color = StudioRose)
                                }
                            }
                        }
                    }
                    if (history.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = StudioSurface,
                                border = BorderStroke(1.dp, StudioBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.History, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(28.dp))
                                    Text("History is empty", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
                                }
                            }
                        }
                    } else {
                        items(history, key = { it.id }) { item ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = StudioSurfaceHigh,
                                border = BorderStroke(1.dp, StudioBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(item.title, style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
                                        Text(item.detail, style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            StatusPill(
                                                text = item.status.replace('_', ' '),
                                                isPositive = item.status == "EXPORTED_PNG" || item.status == "SAVED_LOCAL"
                                            )
                                            Text(formatDateShort(item.createdAt), style = MaterialTheme.typography.labelSmall, color = StudioTextSecondary)
                                        }
                                    }
                                    IconButton(onClick = { onDeleteHistory(item.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Remove entry", tint = StudioRose, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                LibraryTab.USAGE -> {
                    item {
                        InfoNoteCard(
                            title = "Free-First Usage Model",
                            body = "No hidden charges, no automatic paid subscriptions, and no unlimited free video generation promises. Track your daily local draft quotas here."
                        )
                    }
                    item {
                        QuotaMetricCard("AI Prompt & Script Drafts", usage?.aiDraftsUsed ?: 0, settings.dailyAiDraftLimit, StudioViolet)
                    }
                    item {
                        QuotaMetricCard("Video Storyboard Draft Jobs", usage?.videoJobsQueued ?: 0, settings.dailyVideoJobLimit, StudioCyan)
                    }
                    item {
                        QuotaMetricCard("Composed Frame Exports (PNG)", usage?.exportsUsed ?: 0, settings.dailyExportLimit, StudioEmerald)
                    }
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = StudioSurface,
                            border = BorderStroke(1.dp, StudioBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("Adjust Daily Self-Limits", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
                                Text("AI Draft Limit: ${settings.dailyAiDraftLimit}/day", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                                Slider(
                                    value = settings.dailyAiDraftLimit.toFloat(),
                                    onValueChange = { onUpdateDailyAiLimit(it.toInt()) },
                                    valueRange = 5f..100f
                                )
                                Text("Video Draft Job Limit: ${settings.dailyVideoJobLimit}/day", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                                Slider(
                                    value = settings.dailyVideoJobLimit.toFloat(),
                                    onValueChange = { onUpdateDailyVideoLimit(it.toInt()) },
                                    valueRange = 1f..30f
                                )
                            }
                        }
                    }
                }

                LibraryTab.SETTINGS -> {
                    if (userEmail != null || onSignOut != null) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = StudioSurfaceHigh,
                                border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "Google Account",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = StudioCyan
                                        )
                                        Text(
                                            text = userEmail ?: "Signed in",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = StudioTextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (onSignOut != null) {
                                        OutlinedButton(
                                            onClick = onSignOut,
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("sign_out_button")
                                        ) {
                                            Text("Sign Out", color = StudioRose)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Text("Provider Connection Status", style = MaterialTheme.typography.titleMedium, color = StudioTextPrimary)
                    }
                    items(StudioAssets.VIDEO_PROVIDERS, key = { it.providerName }) { provider ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = StudioSurfaceHigh,
                            border = BorderStroke(1.dp, if (provider.isConfigured) StudioEmerald.copy(0.4f) else StudioBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(provider.providerName, style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary, modifier = Modifier.weight(1f))
                                    StatusPill(text = provider.statusText, isPositive = provider.isConfigured)
                                }
                                Text(provider.detail, style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                                Text("Required Secret: ${provider.requiredSecretName}", style = MaterialTheme.typography.labelSmall, color = StudioCyan)
                            }
                        }
                    }
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = StudioSurface,
                            border = BorderStroke(1.dp, StudioBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Studio Defaults", style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AspectRatioOption.entries.forEach { aspect ->
                                        FilterChip(
                                            selected = settings.defaultAspectRatio == aspect,
                                            onClick = { onUpdateAspect(aspect) },
                                            label = { Text(aspect.label) },
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ResolutionOption.entries.forEach { res ->
                                        FilterChip(
                                            selected = settings.defaultResolution == res,
                                            onClick = { onUpdateResolution(res) },
                                            label = { Text(res.label) },
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Auto-Save Editor Changes", style = MaterialTheme.typography.bodyMedium, color = StudioTextPrimary)
                                    Switch(checked = settings.autoSaveEditor, onCheckedChange = onUpdateAutoSave)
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
private fun QuotaMetricCard(
    title: String,
    used: Int,
    limit: Int,
    color: androidx.compose.ui.graphics.Color
) {
    val ratio = (used.toFloat() / limit.coerceAtLeast(1)).coerceIn(0f, 1f)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = StudioSurfaceHigh,
        border = BorderStroke(1.dp, StudioBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = StudioTextPrimary)
                Text("$used / $limit", style = MaterialTheme.typography.labelMedium, color = color)
            }
            LinearProgressIndicator(
                progress = { ratio },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(99.dp)),
                color = color,
                trackColor = StudioBlueSoft
            )
        }
    }
}
