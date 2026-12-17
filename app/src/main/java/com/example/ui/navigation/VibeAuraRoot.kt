package com.example.ui.navigation

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.data.model.DownloadStatus
import com.example.data.model.TrackEntity
import com.example.ui.auth.GoogleSignInButton
import com.example.ui.components.AddTrackToAlbumSheet
import com.example.ui.components.AddTracksToAlbumPickerSheet
import com.example.ui.components.CreateAlbumDialog
import com.example.ui.components.DirectUrlDialog
import com.example.ui.components.FullScreenNowPlayingSheet
import com.example.ui.components.ImportMusicSheet
import com.example.ui.components.SpotifyFloatingMiniPlayer
import com.example.ui.screens.AlbumDetailScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.theme.SpicetifyThemePreset
import com.example.ui.theme.SpotifyBlack
import com.example.ui.theme.SpotifyCard
import com.example.ui.theme.SpotifyCardElevated
import com.example.ui.theme.SpotifyDeepBlack
import com.example.ui.theme.SpotifyGray
import com.example.ui.theme.SpotifyWhite
import com.example.ui.theme.VibeAuraTheme
import com.example.ui.viewmodel.CloudSyncUiState
import com.example.ui.viewmodel.LibraryFilter
import com.example.ui.viewmodel.VibeAuraViewModel
import kotlinx.serialization.Serializable

@Serializable
object HomeRoute

@Serializable
object SearchRoute

@Serializable
object LibraryRoute

@Serializable
data class AlbumDetailRoute(val albumId: Long)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VibeAuraRoot(
    viewModel: VibeAuraViewModel,
    onGoogleSignInCompleted: () -> Unit,
    onSignOut: () -> Unit,
    onSwitchToGuest: () -> Unit
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val themePreset by viewModel.themePreset.collectAsStateWithLifecycle()
    val allTracks by viewModel.allTracks.collectAsStateWithLifecycle()
    val filteredHomeTracks by viewModel.filteredHomeTracks.collectAsStateWithLifecycle()
    val likedTracks by viewModel.likedTracks.collectAsStateWithLifecycle()
    val downloadedTracks by viewModel.downloadedTracks.collectAsStateWithLifecycle()
    val recentlyPlayed by viewModel.recentlyPlayedTracks.collectAsStateWithLifecycle()
    val albums by viewModel.albumsWithTracks.collectAsStateWithLifecycle()
    val homeFilter by viewModel.homeFilter.collectAsStateWithLifecycle()
    val libraryFilter by viewModel.libraryFilter.collectAsStateWithLifecycle()
    val isGridMode by viewModel.libraryGridMode.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedSearchCategory.collectAsStateWithLifecycle()
    val filteredSearchTracks by viewModel.filteredSearchTracks.collectAsStateWithLifecycle()
    val isSearchingOnline by viewModel.isSearchingOnline.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val cloudSyncState by viewModel.cloudSyncState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()

    var showNowPlaying by remember { mutableStateOf(false) }
    var showImportSheet by remember { mutableStateOf(false) }
    var showUrlDialog by remember { mutableStateOf(false) }
    var showCreateAlbumDialog by remember { mutableStateOf(false) }
    var showThemePickerSheet by remember { mutableStateOf(false) }
    var showAccountSheet by remember { mutableStateOf(false) }
    var accountErrorText by remember { mutableStateOf<String?>(null) }
    var pendingTrackForNewAlbum by remember { mutableStateOf<TrackEntity?>(null) }
    var trackForAlbumSheet by remember { mutableStateOf<TrackEntity?>(null) }
    var albumIdForBatchAdd by remember { mutableStateOf<Long?>(null) }
    var pickedAlbumCoverUri by remember { mutableStateOf<Uri?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { }
    )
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

    val pickAudioFilesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importPhoneFiles(uris)
        }
    }

    val pickAudioFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            viewModel.importPhoneFolder(treeUri)
        }
    }

    val pickCoverPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedAlbumCoverUri = uri
        }
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(playbackState.errorMessage) {
        val err = playbackState.errorMessage
        if (!err.isNullOrBlank()) {
            snackbarHostState.showSnackbar(err)
            viewModel.clearPlaybackError()
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val handleTrackDownloadClick: (TrackEntity) -> Unit = { track ->
        if (track.downloadStatus == DownloadStatus.DOWNLOADED) {
            viewModel.removeTrackDownload(track)
        } else {
            viewModel.downloadTrack(track)
        }
    }

    VibeAuraTheme(accentColor = themePreset.accent) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(SpotifyBlack)
        ) {
            Scaffold(
                containerColor = SpotifyBlack,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        SpotifyDeepBlack.copy(alpha = 0.94f),
                                        SpotifyDeepBlack
                                    )
                                )
                            )
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        if (playbackState.currentTrack != null) {
                            SpotifyFloatingMiniPlayer(
                                playbackState = playbackState,
                                onExpandClick = { showNowPlaying = true },
                                onTogglePlayPause = { viewModel.togglePlayPause() },
                                onToggleLike = { viewModel.toggleLike(it) }
                            )
                        }

                        NavigationBar(
                            containerColor = Color.Transparent,
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets(0, 0, 0, 0)
                        ) {
                            val homeSelected = currentDestination?.hasRoute<HomeRoute>() == true
                            val searchSelected = currentDestination?.hasRoute<SearchRoute>() == true
                            val librarySelected = currentDestination?.hasRoute<LibraryRoute>() == true ||
                                currentDestination?.hasRoute<AlbumDetailRoute>() == true

                            NavigationBarItem(
                                selected = homeSelected,
                                onClick = {
                                    navController.navigate(HomeRoute) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (homeSelected) Icons.Rounded.Home else Icons.Outlined.Home,
                                        contentDescription = "الرئيسية"
                                    )
                                },
                                label = { Text("الرئيسية") },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = SpotifyWhite,
                                    selectedTextColor = SpotifyWhite,
                                    unselectedIconColor = SpotifyGray,
                                    unselectedTextColor = SpotifyGray,
                                    indicatorColor = Color.Transparent
                                ),
                                modifier = Modifier.testTag("nav_home")
                            )

                            NavigationBarItem(
                                selected = searchSelected,
                                onClick = {
                                    navController.navigate(SearchRoute) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (searchSelected) Icons.Rounded.Search else Icons.Outlined.Search,
                                        contentDescription = "بحث"
                                    )
                                },
                                label = { Text("بحث") },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = SpotifyWhite,
                                    selectedTextColor = SpotifyWhite,
                                    unselectedIconColor = SpotifyGray,
                                    unselectedTextColor = SpotifyGray,
                                    indicatorColor = Color.Transparent
                                ),
                                modifier = Modifier.testTag("nav_search")
                            )

                            NavigationBarItem(
                                selected = librarySelected,
                                onClick = {
                                    navController.navigate(LibraryRoute) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (librarySelected) Icons.Rounded.LibraryMusic else Icons.Outlined.LibraryMusic,
                                        contentDescription = "مكتبتك"
                                    )
                                },
                                label = { Text("مكتبتك") },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = SpotifyWhite,
                                    selectedTextColor = SpotifyWhite,
                                    unselectedIconColor = SpotifyGray,
                                    unselectedTextColor = SpotifyGray,
                                    indicatorColor = Color.Transparent
                                ),
                                modifier = Modifier.testTag("nav_library")
                            )
                        }
                    }
                }
            ) { innerPadding ->
                val contentPad = PaddingValues(bottom = innerPadding.calculateBottomPadding())

                NavHost(
                    navController = navController,
                    startDestination = HomeRoute,
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.statusBars)
                ) {
                    composable<HomeRoute> {
                        HomeScreen(
                            tracks = filteredHomeTracks,
                            likedCount = likedTracks.size,
                            downloadedCount = downloadedTracks.size,
                            recentlyPlayed = recentlyPlayed,
                            albums = albums,
                            homeFilter = homeFilter,
                            isSyncing = isSyncing,
                            isGuestMode = viewModel.isGuestMode,
                            userDisplayName = viewModel.userDisplayName,
                            playbackState = playbackState,
                            bottomContentPadding = contentPad,
                            onSelectFilter = viewModel::setHomeFilter,
                            onRefreshSync = { viewModel.refreshLibrary(silent = false) },
                            onOpenAccountSheet = {
                                accountErrorText = null
                                showAccountSheet = true
                            },
                            onOpenThemePicker = { showThemePickerSheet = true },
                            onOpenImportSheet = { showImportSheet = true },
                            onOpenCreateAlbum = {
                                pendingTrackForNewAlbum = null
                                pickedAlbumCoverUri = null
                                showCreateAlbumDialog = true
                            },
                            onOpenAlbum = { albumId ->
                                navController.navigate(AlbumDetailRoute(albumId))
                            },
                            onOpenLikedCollection = {
                                viewModel.setLibraryFilter(LibraryFilter.LIKED)
                                navController.navigate(LibraryRoute) { launchSingleTop = true }
                            },
                            onOpenOfflineCollection = {
                                viewModel.setLibraryFilter(LibraryFilter.OFFLINE)
                                navController.navigate(LibraryRoute) { launchSingleTop = true }
                            },
                            onPlayTracks = viewModel::playTrackList,
                            onToggleLike = viewModel::toggleLike,
                            onDownloadTrack = handleTrackDownloadClick,
                            onAddToAlbum = { trackForAlbumSheet = it },
                            onAddToQueue = viewModel::addToQueue,
                            onDeleteTrack = viewModel::deleteTrack
                        )
                    }

                    composable<SearchRoute> {
                        SearchScreen(
                            query = searchQuery,
                            selectedCategory = selectedCategory,
                            isSearchingOnline = isSearchingOnline,
                            filteredTracks = filteredSearchTracks,
                            albums = albums,
                            playbackState = playbackState,
                            bottomContentPadding = contentPad,
                            onQueryChange = viewModel::setSearchQuery,
                            onSelectCategory = viewModel::selectSearchCategory,
                            onOpenImportSheet = { showImportSheet = true },
                            onOpenAlbum = { albumId ->
                                navController.navigate(AlbumDetailRoute(albumId))
                            },
                            onPlayTracks = viewModel::playTrackList,
                            onToggleLike = viewModel::toggleLike,
                            onDownloadTrack = handleTrackDownloadClick,
                            onAddToAlbum = { trackForAlbumSheet = it },
                            onAddToQueue = viewModel::addToQueue
                        )
                    }

                    composable<LibraryRoute> {
                        LibraryScreen(
                            allTracks = allTracks,
                            likedTracks = likedTracks,
                            downloadedTracks = downloadedTracks,
                            albums = albums,
                            libraryFilter = libraryFilter,
                            isGridMode = isGridMode,
                            playbackState = playbackState,
                            bottomContentPadding = contentPad,
                            userDisplayName = viewModel.userDisplayName,
                            onOpenAccountSheet = {
                                accountErrorText = null
                                showAccountSheet = true
                            },
                            onSelectFilter = viewModel::setLibraryFilter,
                            onToggleGridMode = viewModel::toggleLibraryGridMode,
                            onOpenImportSheet = { showImportSheet = true },
                            onOpenCreateAlbum = {
                                pendingTrackForNewAlbum = null
                                pickedAlbumCoverUri = null
                                showCreateAlbumDialog = true
                            },
                            onOpenAlbum = { albumId ->
                                navController.navigate(AlbumDetailRoute(albumId))
                            },
                            onPlayTracks = viewModel::playTrackList,
                            onToggleLike = viewModel::toggleLike,
                            onDownloadTrack = handleTrackDownloadClick,
                            onAddToAlbum = { trackForAlbumSheet = it },
                            onAddToQueue = viewModel::addToQueue,
                            onDeleteTrack = viewModel::deleteTrack
                        )
                    }

                    composable<AlbumDetailRoute> { backStackEntry ->
                        val route = backStackEntry.toRoute<AlbumDetailRoute>()
                        val albumFlow = remember(route.albumId) { viewModel.observeAlbum(route.albumId) }
                        val albumWithTracks by albumFlow.collectAsStateWithLifecycle(initialValue = null)

                        AlbumDetailScreen(
                            albumWithTracks = albumWithTracks,
                            playbackState = playbackState,
                            bottomContentPadding = contentPad,
                            onBack = { navController.popBackStack() },
                            onPlayAlbum = viewModel::playAlbum,
                            onTogglePlayPause = viewModel::togglePlayPause,
                            onPlayTrackInAlbum = viewModel::playTrackList,
                            onDownloadAlbum = viewModel::downloadAlbum,
                            onRemoveAlbumDownloads = viewModel::removeAlbumDownloads,
                            onAddSongsToAlbum = { albumIdForBatchAdd = route.albumId },
                            onDeleteAlbum = { item ->
                                viewModel.deleteAlbum(item.album.id, item.album.name)
                                navController.popBackStack()
                            },
                            onToggleLike = viewModel::toggleLike,
                            onDownloadTrack = handleTrackDownloadClick,
                            onAddTrackToOtherAlbum = { trackForAlbumSheet = it },
                            onAddToQueue = viewModel::addToQueue,
                            onRemoveTrackFromAlbum = { track ->
                                viewModel.removeTrackFromAlbum(route.albumId, track)
                            }
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = showNowPlaying && playbackState.currentTrack != null,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
            ) {
                FullScreenNowPlayingSheet(
                    playbackState = playbackState,
                    onDismiss = { showNowPlaying = false },
                    onTogglePlayPause = viewModel::togglePlayPause,
                    onSeekTo = viewModel::seekTo,
                    onSkipNext = viewModel::skipNext,
                    onSkipPrevious = viewModel::skipPrevious,
                    onToggleShuffle = viewModel::toggleShuffle,
                    onCycleRepeat = viewModel::cycleRepeatMode,
                    onToggleLike = viewModel::toggleLike,
                    onDownloadClick = handleTrackDownloadClick,
                    onAddToAlbumClick = { trackForAlbumSheet = it },
                    onSelectQueueItem = { index ->
                        viewModel.playTrackList(playbackState.queue, index, playbackState.contextLabel)
                    },
                    onSetSpeed = viewModel::setPlaybackSpeed,
                    onSetSleepTimer = viewModel::setSleepTimerMinutes,
                    onSetEqEnabled = viewModel::setEqualizerEnabled,
                    onSelectEqPreset = viewModel::applyEqualizerPreset,
                    onSetEqBand = viewModel::setEqualizerBandLevel
                )
            }
        }

        if (showAccountSheet) {
            ModalBottomSheet(
                onDismissRequest = { showAccountSheet = false },
                containerColor = SpotifyCard
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                        .padding(bottom = 28.dp)
                        .testTag("account_sheet")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(
                                imageVector = if (viewModel.isGuestMode) {
                                    Icons.Rounded.PersonOutline
                                } else {
                                    Icons.Rounded.AccountCircle
                                },
                                contentDescription = null,
                                tint = SpotifyDeepBlack,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (viewModel.isGuestMode) {
                                    "وضع الضيف (محلي)"
                                } else {
                                    viewModel.userDisplayName ?: "حساب Google"
                                },
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = SpotifyWhite
                            )
                            Text(
                                text = if (viewModel.isGuestMode) {
                                    "سجّل الدخول لحفظ مفضلتك وألبوماتك في السحابة"
                                } else {
                                    viewModel.userEmail.orEmpty()
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = SpotifyGray
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SpotifyCardElevated,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(14.dp)
                        ) {
                            val (statusIcon, statusText) = when (val s = cloudSyncState) {
                                CloudSyncUiState.GuestLocalOnly -> Icons.Rounded.PersonOutline to "البيانات محفوظة على هذا الجهاز فقط (وضع الضيف)"
                                CloudSyncUiState.Syncing -> Icons.Rounded.CloudSync to "جاري المزامنة مع السحابة..."
                                is CloudSyncUiState.Synced -> Icons.Rounded.CloudDone to "تمت المزامنة: ${s.savedTracksCount} أغنية و ${s.cloudAlbumsCount} ألبوم محفوظ"
                                is CloudSyncUiState.Error -> Icons.Rounded.CloudSync to "تنبيه المزامنة: ${s.message}"
                            }
                            Icon(
                                imageVector = statusIcon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = SpotifyWhite
                            )
                        }
                    }

                    if (!accountErrorText.isNullOrBlank()) {
                        Text(
                            text = accountErrorText!!,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    if (viewModel.isGuestMode) {
                        GoogleSignInButton(
                            text = "تسجيل الدخول بحساب Google لحفظ البيانات",
                            onAuthSuccess = {
                                accountErrorText = null
                                showAccountSheet = false
                                onGoogleSignInCompleted()
                            },
                            onAuthError = { msg -> accountErrorText = msg }
                        )
                    } else {
                        OutlinedButton(
                            onClick = {
                                showAccountSheet = false
                                onSwitchToGuest()
                            },
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.PersonOutline, contentDescription = null, tint = SpotifyWhite)
                            Spacer(Modifier.width(8.dp))
                            Text("التبديل إلى وضع الضيف", color = SpotifyWhite)
                        }

                        OutlinedButton(
                            onClick = {
                                showAccountSheet = false
                                onSignOut()
                            },
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("تسجيل الخروج", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }

        if (showThemePickerSheet) {
            ModalBottomSheet(
                onDismissRequest = { showThemePickerSheet = false },
                containerColor = SpotifyCard
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                        .padding(bottom = 24.dp)
                ) {
                    Text(
                        text = "ألوان Spicetify المخصصة",
                        style = MaterialTheme.typography.titleLarge,
                        color = SpotifyWhite
                    )
                    SpicetifyThemePreset.entries.forEach { preset ->
                        val selected = preset == themePreset
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.setThemePreset(preset)
                                    showThemePickerSheet = false
                                }
                                .padding(vertical = 10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(preset.accent)
                                )
                                Text(preset.label, color = SpotifyWhite)
                            }
                            if (selected) {
                                Icon(Icons.Rounded.Check, contentDescription = "محدد", tint = preset.accent)
                            }
                        }
                    }
                }
            }
        }

        if (showImportSheet) {
            ImportMusicSheet(
                onDismiss = { showImportSheet = false },
                onPickPhoneFiles = { pickAudioFilesLauncher.launch(arrayOf("audio/*")) },
                onPickPhoneFolder = { pickAudioFolderLauncher.launch(null) },
                onOpenUrlDialog = { showUrlDialog = true },
                onOpenCreateAlbum = {
                    pendingTrackForNewAlbum = null
                    pickedAlbumCoverUri = null
                    showCreateAlbumDialog = true
                }
            )
        }

        if (showUrlDialog) {
            DirectUrlDialog(
                onDismiss = { showUrlDialog = false },
                onConfirm = { title, artist, url ->
                    viewModel.addDirectUrlTrack(title, artist, url)
                    showUrlDialog = false
                }
            )
        }

        if (showCreateAlbumDialog) {
            CreateAlbumDialog(
                pickedCoverUri = pickedAlbumCoverUri,
                onPickCoverImage = {
                    pickCoverPhotoLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onDismiss = {
                    showCreateAlbumDialog = false
                    pendingTrackForNewAlbum = null
                },
                onConfirm = { name, desc, coverUri, coverKey ->
                    val initialTrack = pendingTrackForNewAlbum
                    viewModel.createAlbum(
                        name = name,
                        description = desc,
                        coverUri = coverUri,
                        defaultCoverKey = coverKey,
                        initialTrack = initialTrack
                    ) { newAlbumId ->
                        navController.navigate(AlbumDetailRoute(newAlbumId))
                    }
                    showCreateAlbumDialog = false
                    pendingTrackForNewAlbum = null
                    pickedAlbumCoverUri = null
                }
            )
        }

        trackForAlbumSheet?.let { track ->
            val existingAlbumIds by remember(track.id) {
                viewModel.observeAlbumIdsForTrack(track.id)
            }.collectAsStateWithLifecycle(initialValue = emptyList())

            AddTrackToAlbumSheet(
                track = track,
                albums = albums,
                existingAlbumIds = existingAlbumIds,
                onDismiss = { trackForAlbumSheet = null },
                onSelectAlbum = { albumItem ->
                    viewModel.addTrackToAlbum(albumItem.album.id, albumItem.album.name, track)
                },
                onCreateNewAlbum = {
                    pendingTrackForNewAlbum = track
                    pickedAlbumCoverUri = null
                    showCreateAlbumDialog = true
                }
            )
        }

        albumIdForBatchAdd?.let { targetAlbumId ->
            val targetAlbum = albums.firstOrNull { it.album.id == targetAlbumId }
            if (targetAlbum != null) {
                AddTracksToAlbumPickerSheet(
                    albumName = targetAlbum.album.name,
                    allTracks = allTracks,
                    alreadyInAlbumIds = targetAlbum.tracks.map { it.id }.toSet(),
                    onDismiss = { albumIdForBatchAdd = null },
                    onAddSelected = { selectedIds ->
                        viewModel.addTracksToAlbum(targetAlbumId, selectedIds)
                    }
                )
            }
        }
    }
}
