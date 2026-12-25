package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.LibraryTab
import com.example.data.StudioDestination
import com.example.data.StudioFirestoreRepository
import com.example.data.StudioPreferences
import com.example.firebase.AuthScreen
import com.example.firebase.configureAppCheck
import com.example.firebase.signOut
import com.example.ui.screens.AudioStudioScreen
import com.example.ui.screens.CreateScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.LibraryAndSettingsScreen
import com.example.ui.screens.VideoEditorScreen
import com.example.ui.theme.CinematicStudioTheme
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioNavy
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurfaceHigh
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary
import com.example.ui.theme.StudioVioletSoft
import com.example.viewmodel.StudioViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before any UI or Firebase calls.
        configureAppCheck(this, intent)

        setContent {
            CinematicStudioTheme {
                AppRoot()
            }
        }
    }
}

@Composable
private fun AppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = user.uid
        key(uid) {
            val appContext = context.applicationContext
            val studioViewModel: StudioViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val prefs = StudioPreferences(appContext)
                        val repo = StudioFirestoreRepository(appContext, prefs)
                        StudioViewModel(
                            appContext = appContext,
                            userId = uid,
                            repository = repo
                        )
                    }
                }
            )
            CinematicStudioApp(
                viewModel = studioViewModel,
                userEmail = user.email,
                onSignOut = {
                    signOut(
                        credentialManager = credentialManager,
                        scope = scope,
                        onSignOutComplete = { currentUser = null }
                    )
                }
            )
        }
    }
}

private data class NavMeta(
    val destination: StudioDestination,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val studioNavItems = listOf(
    NavMeta(StudioDestination.HOME, Icons.Rounded.Home, Icons.Outlined.Home),
    NavMeta(StudioDestination.CREATE, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    NavMeta(StudioDestination.EDITOR, Icons.Rounded.MovieCreation, Icons.Outlined.MovieCreation),
    NavMeta(StudioDestination.AUDIO, Icons.Rounded.GraphicEq, Icons.Outlined.GraphicEq),
    NavMeta(StudioDestination.PROJECTS, Icons.Rounded.FolderOpen, Icons.Outlined.FolderOpen)
)

@Composable
fun CinematicStudioApp(
    viewModel: StudioViewModel,
    userEmail: String? = null,
    onSignOut: () -> Unit = {}
) {
    val destination by viewModel.currentDestination.collectAsStateWithLifecycle()
    val createTab by viewModel.createTab.collectAsStateWithLifecycle()
    val libraryTab by viewModel.libraryTab.collectAsStateWithLifecycle()
    val videoState by viewModel.videoGenState.collectAsStateWithLifecycle()
    val adState by viewModel.adMakerState.collectAsStateWithLifecycle()
    val editorState by viewModel.editorState.collectAsStateWithLifecycle()
    val audioState by viewModel.audioState.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val audioClips by viewModel.audioClips.collectAsStateWithLifecycle()
    val usage by viewModel.todayUsage.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    val ttsReady by viewModel.audioEngine.ttsReady.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.audioEngine.isSpeaking.collectAsStateWithLifecycle()
    val isRecording by viewModel.audioEngine.isRecording.collectAsStateWithLifecycle()
    val playingId by viewModel.audioEngine.playingId.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showHelpDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    if (destination != StudioDestination.HOME) {
        BackHandler { viewModel.navigate(StudioDestination.HOME) }
    }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            containerColor = StudioSurfaceHigh,
            title = { Text("Help & Support", color = StudioTextPrimary) },
            text = {
                Column {
                    Text(
                        "• Live Gemini AI Logic: Prompt enhancement, video storyboards, ad scripts, voiceover lines, and music mood direction run directly on Gemini via Firebase AI Logic with App Check protection.",
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioTextSecondary
                    )
                    Text(
                        "\n• Cloud Firestore Sync: Projects, timeline clips, history, audio metadata, and daily usage quotas are saved privately to your Google account in Cloud Firestore.",
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioTextSecondary
                    )
                    Text(
                        "\n• Real Video Rendering (MP4): External video-generation providers (such as Veo via a server backend) are not connected yet. The Video Editor exports real composed PNG frames locally.",
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioTextSecondary
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showHelpDialog = false }) {
                    Text("Got it", color = StudioCyan)
                }
            }
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = StudioObsidian,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = StudioNavy) {
                        studioNavItems.forEach { item ->
                            val selected = destination == item.destination
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.navigate(item.destination) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.destination.label
                                    )
                                },
                                label = { Text(item.destination.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = StudioCyan,
                                    selectedTextColor = StudioTextPrimary,
                                    indicatorColor = StudioVioletSoft,
                                    unselectedIconColor = StudioTextSecondary,
                                    unselectedTextColor = StudioTextSecondary
                                ),
                                modifier = Modifier.testTag("nav_${item.destination.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = StudioNavy,
                        modifier = Modifier.windowInsetsPadding(WindowInsets(0, 0, 0, 0))
                    ) {
                        studioNavItems.forEach { item ->
                            val selected = destination == item.destination
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.navigate(item.destination) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.destination.label
                                    )
                                },
                                label = { Text(item.destination.label, maxLines = 1) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = StudioCyan,
                                    selectedTextColor = StudioTextPrimary,
                                    indicatorColor = StudioVioletSoft,
                                    unselectedIconColor = StudioTextSecondary,
                                    unselectedTextColor = StudioTextSecondary
                                )
                            )
                        }
                    }
                }

                when (destination) {
                    StudioDestination.HOME -> HomeDashboardScreen(
                        projects = projects,
                        usage = usage,
                        settings = settings,
                        onNewProject = viewModel::startFreshProject,
                        onOpenCreate = viewModel::openCreate,
                        onOpenEditor = { viewModel.navigate(StudioDestination.EDITOR) },
                        onOpenAudio = viewModel::openAudio,
                        onOpenLibrary = viewModel::openLibrary,
                        onOpenProject = viewModel::loadProjectIntoEditor,
                        onOpenHelp = { showHelpDialog = true },
                        modifier = Modifier.weight(1f)
                    )

                    StudioDestination.CREATE -> CreateScreen(
                        activeTab = createTab,
                        onTabSelected = viewModel::setCreateTab,
                        videoState = videoState,
                        onUpdateVideo = viewModel::updateVideoGen,
                        onAddReferenceImage = viewModel::addReferenceImage,
                        onRemoveReferenceImage = viewModel::removeReferenceImage,
                        onEnhancePrompt = viewModel::enhancePromptWithAi,
                        onGenerateVideoDraft = viewModel::generateVideoDraft,
                        onCancelVideoDraft = viewModel::cancelVideoGeneration,
                        onSaveVideoDraft = viewModel::saveVideoDraftAsProject,
                        adState = adState,
                        onUpdateAd = viewModel::updateAdMaker,
                        onPickProductImage = viewModel::setAdProductImage,
                        onPickLogoImage = viewModel::setAdLogoImage,
                        onGenerateAd = viewModel::generateAdPackage,
                        onSendAdToEditor = viewModel::sendAdToEditor,
                        onOpenProviderSettings = { viewModel.openLibrary(LibraryTab.SETTINGS) },
                        modifier = Modifier.weight(1f)
                    )

                    StudioDestination.EDITOR -> VideoEditorScreen(
                        state = editorState,
                        onTogglePlay = viewModel::toggleEditorPlayback,
                        onSeek = viewModel::seekEditor,
                        onSelectClip = viewModel::selectEditorClip,
                        onImportMedia = viewModel::importMediaToEditor,
                        onAddText = viewModel::addTextOverlay,
                        onAddSticker = viewModel::addSticker,
                        onSplit = viewModel::splitClip,
                        onTrimIn = viewModel::trimClipIn,
                        onTrimOut = viewModel::trimClipOut,
                        onDelete = viewModel::deleteClip,
                        onDuplicate = viewModel::duplicateClip,
                        onMerge = viewModel::mergeClip,
                        onUndo = viewModel::undoEditor,
                        onRedo = viewModel::redoEditor,
                        onSave = viewModel::saveEditorProject,
                        onExportFrame = viewModel::exportEditorFramePng,
                        onSetAspectRatio = viewModel::setAspectRatio,
                        onToggleMute = viewModel::toggleMasterMute,
                        onSetMusicVolume = viewModel::setMusicVolume,
                        onSetVoiceVolume = viewModel::setVoiceVolume,
                        onUpdateTitle = viewModel::updateEditorTitle,
                        onUpdateSelected = viewModel::updateSelectedClip,
                        modifier = Modifier.weight(1f)
                    )

                    StudioDestination.AUDIO -> AudioStudioScreen(
                        state = audioState,
                        audioClips = audioClips,
                        ttsReady = ttsReady,
                        isSpeaking = isSpeaking,
                        isRecording = isRecording,
                        playingId = playingId,
                        onTabSelected = viewModel::setAudioTab,
                        onUpdateState = viewModel::updateAudioState,
                        onSpeakTts = viewModel::previewTts,
                        onStopAudio = viewModel::stopAudio,
                        onGenerateSampleScript = viewModel::generateSampleVoiceoverScript,
                        onSuggestMusicMood = viewModel::suggestMusicMood,
                        onPlayMusicLoop = viewModel::playMusicLoop,
                        onStartRecording = viewModel::startVoiceRecording,
                        onStopRecording = viewModel::stopVoiceRecording,
                        onPlayClip = { viewModel.audioEngine.playAudioPath(it.id, it.filePath, audioState.previewVolume) },
                        onImportAudio = viewModel::importAudioFile,
                        onDeleteClip = viewModel::deleteAudioClip,
                        onAddTrackToEditor = viewModel::addAudioTrackToEditor,
                        modifier = Modifier.weight(1f)
                    )

                    StudioDestination.PROJECTS -> LibraryAndSettingsScreen(
                        activeTab = libraryTab,
                        projects = projects,
                        history = history,
                        usage = usage,
                        settings = settings,
                        onTabSelected = viewModel::setLibraryTab,
                        onNewProject = viewModel::startFreshProject,
                        onOpenProject = viewModel::loadProjectIntoEditor,
                        onRenameProject = viewModel::renameProject,
                        onDuplicateProject = viewModel::duplicateProject,
                        onDeleteProject = viewModel::deleteProject,
                        onDeleteHistory = viewModel::deleteHistoryItem,
                        onClearHistory = viewModel::clearHistory,
                        onUpdateAspect = viewModel::updateDefaultAspect,
                        onUpdateResolution = viewModel::updateDefaultResolution,
                        onUpdateDailyAiLimit = viewModel::updateDailyAiLimit,
                        onUpdateDailyVideoLimit = viewModel::updateDailyVideoLimit,
                        onUpdateAutoSave = viewModel::updateAutoSave,
                        onOpenHelp = { showHelpDialog = true },
                        userEmail = userEmail,
                        onSignOut = onSignOut,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
