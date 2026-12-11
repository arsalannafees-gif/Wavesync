package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.auth.EmailAuthHelper
import com.example.auth.attemptAutoSignIn
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOut
import com.example.data.WaveSyncRepository
import com.example.data.model.Playlist
import com.example.data.model.UiState
import com.example.player.PlaybackEngineMode
import com.example.player.PlayerController
import com.example.ui.components.FullNowPlayingSheet
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.YouTubeEmbedPlayer
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.PlaylistDetailScreen
import com.example.ui.screens.PlaylistsScreen
import com.example.ui.theme.WaveSyncTheme
import com.example.ui.viewmodel.LibraryViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WaveSyncTheme {
                WaveSyncApp()
            }
        }
    }
}

@Composable
fun WaveSyncApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }
    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var authInfo by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        if (currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onUnauthenticated = { },
                scope = scope
            )
        }
    }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            isSigningIn = isSigningIn,
            errorMessage = authError,
            infoMessage = authInfo,
            onClearMessages = {
                authError = null
                authInfo = null
            },
            onEmailSignInClick = { email, password ->
                scope.launch {
                    isSigningIn = true
                    authError = null
                    authInfo = null
                    EmailAuthHelper.signInWithEmail(email, password)
                        .onSuccess { signedInUser ->
                            currentUser = signedInUser
                        }
                        .onFailure { err ->
                            authError = err.message ?: "Sign-in failed."
                        }
                    isSigningIn = false
                }
            },
            onEmailSignUpClick = { displayName, email, password ->
                scope.launch {
                    isSigningIn = true
                    authError = null
                    authInfo = null
                    EmailAuthHelper.signUpWithEmail(displayName, email, password)
                        .onSuccess { createdUser ->
                            currentUser = createdUser
                        }
                        .onFailure { err ->
                            authError = err.message ?: "Could not create account."
                        }
                    isSigningIn = false
                }
            },
            onResetPasswordClick = { email ->
                scope.launch {
                    isSigningIn = true
                    authError = null
                    authInfo = null
                    EmailAuthHelper.sendPasswordResetEmail(email)
                        .onSuccess {
                            authInfo = "Password reset link sent to ${email.trim()}. Check your inbox."
                        }
                        .onFailure { err ->
                            authError = err.message ?: "Could not send reset email."
                        }
                    isSigningIn = false
                }
            },
            onGoogleSignInClick = {
                isSigningIn = true
                authError = null
                authInfo = null
                onGoogleSignInClicked(
                    context = context,
                    credentialManager = credentialManager,
                    onAuthSuccess = {
                        isSigningIn = false
                        currentUser = Firebase.auth.currentUser
                    },
                    onAuthError = { msg ->
                        isSigningIn = false
                        authError = msg
                    },
                    scope = scope,
                    onAuthCancelled = {
                        isSigningIn = false
                    }
                )
            }
        )
    } else {
        AuthenticatedWaveSyncShell(
            user = user,
            snackbarHostState = snackbarHostState,
            onSignOut = {
                signOut(
                    credentialManager = credentialManager,
                    scope = scope,
                    onSignOutComplete = {
                        currentUser = null
                    }
                )
            }
        )
    }
}

@Composable
private fun AuthenticatedWaveSyncShell(
    user: FirebaseUser,
    snackbarHostState: SnackbarHostState,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val repository = remember(context) { WaveSyncRepository(context) }

    val libraryViewModel: LibraryViewModel = viewModel(
        key = "library_${user.uid}",
        factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return LibraryViewModel(repository, user.uid) as T
            }
        }
    )

    val playerController = remember(user.uid) {
        PlayerController(context).apply { connect() }
    }

    DisposableEffect(playerController) {
        onDispose {
            playerController.release()
        }
    }

    val playlistsState by libraryViewModel.playlistsState.collectAsState()
    val playlistPreviewMeta by libraryViewModel.playlistPreviewMeta.collectAsState()
    val tracksState by libraryViewModel.tracksState.collectAsState()
    val userProfile by libraryViewModel.userProfile.collectAsState()
    val playerState by playerController.state.collectAsState()

    LaunchedEffect(userProfile?.audioBackendUrl) {
        playerController.updateAudioBackendTemplate(userProfile?.audioBackendUrl)
    }

    LaunchedEffect(libraryViewModel) {
        libraryViewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(playerState.playbackError) {
        val err = playerState.playbackError
        if (!err.isNullOrBlank()) {
            snackbarHostState.showSnackbar(err)
        }
    }

    var openedPlaylistId by rememberSaveable { mutableStateOf<String?>(null) }
    var isPlayerExpanded by rememberSaveable { mutableStateOf(false) }

    val openedPlaylist: Playlist? = remember(playlistsState, openedPlaylistId) {
        val list = (playlistsState as? UiState.Success)?.data ?: emptyList()
        list.firstOrNull { it.id == openedPlaylistId }
    }

    LaunchedEffect(openedPlaylistId) {
        libraryViewModel.selectPlaylist(openedPlaylistId)
    }

    BackHandler(enabled = isPlayerExpanded || openedPlaylistId != null) {
        when {
            isPlayerExpanded -> isPlayerExpanded = false
            openedPlaylistId != null -> openedPlaylistId = null
        }
    }

    val hasMiniPlayer = playerState.currentTrack != null

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            if (openedPlaylistId == null) {
                PlaylistsScreen(
                    playlistsState = playlistsState,
                    playlistPreviewMeta = playlistPreviewMeta,
                    userDisplayName = user.displayName,
                    userEmail = user.email,
                    bottomPaddingForMiniPlayer = hasMiniPlayer,
                    onOpenPlaylist = { playlist ->
                        openedPlaylistId = playlist.id
                    },
                    onCreatePlaylist = { name, desc ->
                        libraryViewModel.createPlaylist(name, desc)
                    },
                    onRenamePlaylist = { id, name, desc ->
                        libraryViewModel.renamePlaylist(id, name, desc)
                    },
                    onDeletePlaylist = { id ->
                        libraryViewModel.deletePlaylist(id)
                    },
                    onSignOut = {
                        playerController.stopAndClear()
                        onSignOut()
                    }
                )
            } else {
                PlaylistDetailScreen(
                    playlist = openedPlaylist,
                    tracksState = tracksState,
                    currentPlayingTrackId = playerState.currentTrack?.id,
                    isPlaying = playerState.isPlaying,
                    bottomPaddingForMiniPlayer = hasMiniPlayer,
                    onBack = { openedPlaylistId = null },
                    onPlayTrack = { tracks, index ->
                        playerController.playPlaylist(
                            playlistName = openedPlaylist?.name ?: "Playlist",
                            tracks = tracks,
                            startIndex = index
                        )
                    },
                    onShufflePlay = { tracks ->
                        val shuffled = tracks.shuffled()
                        playerController.playPlaylist(
                            playlistName = openedPlaylist?.name ?: "Playlist",
                            tracks = shuffled,
                            startIndex = 0
                        )
                    },
                    onToggleFavorite = { track ->
                        libraryViewModel.toggleFavorite(track) { isFav ->
                            playerController.updateTrackFavoriteInQueue(track.id, isFav)
                        }
                    },
                    onAddTrack = { title, artist, ytUrl, audioUrl, nextOrder ->
                        val pid = openedPlaylistId ?: return@PlaylistDetailScreen
                        libraryViewModel.addTrack(pid, title, artist, ytUrl, audioUrl, nextOrder)
                    },
                    onDeleteTrack = { trackId ->
                        val pid = openedPlaylistId ?: return@PlaylistDetailScreen
                        libraryViewModel.deleteTrack(pid, trackId)
                    }
                )
            }

            if (playerState.engineMode == PlaybackEngineMode.YOUTUBE_EMBED &&
                !playerState.activeYouTubeVideoId.isNullOrBlank()
            ) {
                YouTubeEmbedPlayer(
                    videoId = playerState.activeYouTubeVideoId!!,
                    isPlaying = playerState.isPlaying,
                    seekTriggerMs = playerState.seekTriggerMs,
                    onProgressUpdate = { posSec, durSec, stateCode ->
                        playerController.onYouTubeProgressUpdate(posSec, durSec, stateCode)
                    },
                    onEnded = { playerController.onTrackEnded() },
                    onError = { code -> playerController.onYouTubeError(code) }
                )
            }

            if (hasMiniPlayer && !isPlayerExpanded) {
                MiniPlayerBar(
                    playerState = playerState,
                    onExpand = { isPlayerExpanded = true },
                    onTogglePlayPause = { playerController.togglePlayPause() },
                    onSkipNext = { playerController.skipNext() },
                    onToggleFavorite = { track ->
                        libraryViewModel.toggleFavorite(track) { isFav ->
                            playerController.updateTrackFavoriteInQueue(track.id, isFav)
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                )
            }

            AnimatedVisibility(
                visible = hasMiniPlayer && isPlayerExpanded,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it })
            ) {
                FullNowPlayingSheet(
                    playerState = playerState,
                    onCollapse = { isPlayerExpanded = false },
                    onTogglePlayPause = { playerController.togglePlayPause() },
                    onSeekTo = { posMs -> playerController.seekTo(posMs) },
                    onSkipPrevious = { playerController.skipPrevious() },
                    onSkipNext = { playerController.skipNext() },
                    onToggleShuffle = { playerController.toggleShuffle() },
                    onToggleRepeatOne = { playerController.toggleRepeatOne() },
                    onToggleFavorite = { track ->
                        libraryViewModel.toggleFavorite(track) { isFav ->
                            playerController.updateTrackFavoriteInQueue(track.id, isFav)
                        }
                    },
                    onSelectQueueIndex = { idx -> playerController.playIndex(idx) },
                    onMoveQueueItem = { from, to -> playerController.moveQueueItem(from, to) },
                    onRemoveQueueItem = { idx -> playerController.removeFromQueue(idx) }
                )
            }
        }
    }
}
