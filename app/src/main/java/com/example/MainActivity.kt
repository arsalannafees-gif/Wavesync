package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.auth.AuthScreen
import com.example.auth.signOut
import com.example.data.WaveSyncRepository
import com.example.data.model.Track
import com.example.data.model.UiState
import com.example.player.PlaybackEngineMode
import com.example.player.PlayerController
import com.example.ui.components.YouTubeEmbedPlayer
import com.example.ui.screens.MiniPlayerBar
import com.example.ui.screens.NowPlayingScreen
import com.example.ui.screens.PlaylistDetailScreen
import com.example.ui.screens.PlaylistsScreen
import com.example.ui.screens.SyncConfigScreen
import com.example.ui.theme.WaveSyncTheme
import com.example.ui.viewmodel.LibraryViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable
data object PlaylistsRoute

@Serializable
data class PlaylistDetailRoute(val playlistId: String)

@Serializable
data object SyncConfigRoute

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WaveSyncTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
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
        AuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        key(user.uid) {
            WaveSyncAuthenticatedApp(
                currentUserId = user.uid,
                userDisplayName = user.displayName,
                userEmail = user.email
            )
        }
    }
}

@Composable
private fun WaveSyncAuthenticatedApp(
    currentUserId: String,
    userDisplayName: String?,
    userEmail: String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val navController = rememberNavController()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: LibraryViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                LibraryViewModel(WaveSyncRepository(db), currentUserId)
            }
        }
    )

    val playerController = remember(context) { PlayerController(context.applicationContext) }
    DisposableEffect(playerController) {
        playerController.connect()
        onDispose { playerController.release() }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* Playback proceeds regardless; notification appears when granted */ }

    var askedNotificationOnce by rememberSaveable { mutableStateOf(false) }
    val requestNotificationIfNeeded = {
        if (!askedNotificationOnce && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                askedNotificationOnce = true
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val playlistsState by viewModel.playlistsState.collectAsStateWithLifecycle()
    val tracksState by viewModel.tracksState.collectAsStateWithLifecycle()
    val playerState by playerController.state.collectAsStateWithLifecycle()

    var isPlayerExpanded by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(userProfile?.audioBackendUrl) {
        playerController.updateAudioBackendTemplate(userProfile?.audioBackendUrl)
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val playQueue: (String, List<Track>, Int) -> Unit = { playlistTitle, tracks, index ->
        requestNotificationIfNeeded()
        playerController.playPlaylist(playlistTitle, tracks, index)
    }

    Scaffold(
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(
                    bottom = if (playerState.currentTrack != null && !isPlayerExpanded) 78.dp else 0.dp
                )
            )
        }
    ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            // Persistent hidden audio-only YouTube engine (stays alive when player collapses or screen locks)
            if (playerState.engineMode == PlaybackEngineMode.YOUTUBE_EMBED &&
                !playerState.activeYouTubeVideoId.isNullOrBlank()
            ) {
                YouTubeEmbedPlayer(
                    videoId = playerState.activeYouTubeVideoId!!,
                    isPlaying = playerState.isPlaying,
                    seekTriggerMs = playerState.seekTriggerMs,
                    onProgressUpdate = { pos, dur, stateCode ->
                        playerController.onYouTubeProgressUpdate(pos, dur, stateCode)
                    },
                    onEnded = { playerController.onTrackEnded() }
                )
            }

            NavHost(
                navController = navController,
                startDestination = PlaylistsRoute,
                modifier = Modifier.fillMaxSize()
            ) {
                composable<PlaylistsRoute> {
                    PlaylistsScreen(
                        playlistsState = playlistsState,
                        userDisplayName = userDisplayName,
                        hasActiveBackend = !userProfile?.audioBackendUrl.isNullOrBlank(),
                        bottomPaddingForMiniPlayer = playerState.currentTrack != null,
                        onOpenPlaylist = { playlist ->
                            viewModel.selectPlaylist(playlist.id)
                            navController.navigate(PlaylistDetailRoute(playlist.id))
                        },
                        onCreatePlaylist = { name, desc ->
                            viewModel.createPlaylist(name, desc)
                        },
                        onRenamePlaylist = { id, name, desc ->
                            viewModel.renamePlaylist(id, name, desc)
                        },
                        onDeletePlaylist = { id ->
                            viewModel.deletePlaylist(id)
                        },
                        onOpenSyncConfig = {
                            navController.navigate(SyncConfigRoute)
                        }
                    )
                }

                composable<PlaylistDetailRoute> { backStackEntry ->
                    val route: PlaylistDetailRoute = backStackEntry.toRoute()
                    LaunchedEffect(route.playlistId) {
                        viewModel.selectPlaylist(route.playlistId)
                    }
                    val allPlaylists = (playlistsState as? UiState.Success)?.data.orEmpty()
                    val playlist = allPlaylists.firstOrNull { it.id == route.playlistId }

                    PlaylistDetailScreen(
                        playlist = playlist,
                        tracksState = tracksState,
                        currentPlayingTrackId = playerState.currentTrack?.id,
                        isPlaying = playerState.isPlaying,
                        audioBackendTemplate = userProfile?.audioBackendUrl,
                        bottomPaddingForMiniPlayer = playerState.currentTrack != null,
                        onBack = { navController.popBackStack() },
                        onPlayTrack = { tracks, index ->
                            playQueue(playlist?.name ?: "Playlist", tracks, index)
                        },
                        onShufflePlay = { tracks ->
                            if (tracks.isNotEmpty()) {
                                if (!playerState.shuffleEnabled) {
                                    playerController.toggleShuffle()
                                }
                                playQueue(playlist?.name ?: "Playlist", tracks, tracks.indices.random())
                            }
                        },
                        onAddTrack = { title, artist, ytUrl, audioUrl, nextOrder ->
                            viewModel.addTrack(
                                playlistId = route.playlistId,
                                title = title,
                                artist = artist,
                                youtubeUrl = ytUrl,
                                audioUrl = audioUrl,
                                nextOrderIndex = nextOrder
                            )
                        },
                        onUpdateTrackAudioUrl = { trackId, audioUrl ->
                            viewModel.updateTrackAudioUrl(route.playlistId, trackId, audioUrl)
                        },
                        onDeleteTrack = { trackId ->
                            viewModel.deleteTrack(route.playlistId, trackId)
                        }
                    )
                }

                composable<SyncConfigRoute> {
                    SyncConfigScreen(
                        currentUserId = currentUserId,
                        userEmail = userEmail,
                        userProfile = userProfile,
                        onSaveBackendUrl = { url ->
                            viewModel.updateAudioBackendUrl(url)
                        },
                        onSignOut = {
                            signOut(
                                credentialManager = credentialManager,
                                scope = scope,
                                onBeforeSignOut = {
                                    isPlayerExpanded = false
                                    playerController.stopAndClear()
                                }
                            )
                        },
                        onBack = { navController.popBackStack() },
                        onShowMessage = { msg ->
                            scope.launch { snackbarHostState.showSnackbar(msg) }
                        }
                    )
                }
            }

            if (playerState.currentTrack != null && !isPlayerExpanded) {
                MiniPlayerBar(
                    playerState = playerState,
                    onExpand = { isPlayerExpanded = true },
                    onTogglePlayPause = { playerController.togglePlayPause() },
                    onSkipNext = { playerController.skipNext() },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }

            AnimatedVisibility(
                visible = isPlayerExpanded && playerState.currentTrack != null,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
            ) {
                NowPlayingScreen(
                    playerState = playerState,
                    onCollapse = { isPlayerExpanded = false },
                    onTogglePlayPause = { playerController.togglePlayPause() },
                    onSeekTo = { posMs -> playerController.seekTo(posMs) },
                    onSkipPrevious = { playerController.skipPrevious() },
                    onSkipNext = { playerController.skipNext() },
                    onToggleShuffle = { playerController.toggleShuffle() },
                    onToggleRepeatOne = { playerController.toggleRepeatOne() },
                    onSelectQueueIndex = { idx -> playerController.playIndex(idx) }
                )
            }
        }
    }
}