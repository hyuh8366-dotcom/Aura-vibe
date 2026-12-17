package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.cloud.CloudAlbumDoc
import com.example.data.cloud.CloudSyncRepository
import com.example.data.cloud.SavedTrackDoc
import com.example.data.cloud.UserProfileDoc
import com.example.data.model.AlbumWithTracks
import com.example.data.model.DownloadStatus
import com.example.data.model.TrackEntity
import com.example.data.model.TrackSource
import com.example.data.repository.MusicRepository
import com.example.player.PlaybackController
import com.example.player.PlaybackUiState
import com.example.ui.theme.SpicetifyThemePreset
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class HomeFilter {
    ALL,
    NEW_RELEASES,
    PHONE,
    OFFLINE
}

enum class LibraryFilter {
    ALL,
    ALBUMS,
    OFFLINE,
    PHONE,
    LIKED
}

sealed interface CloudSyncUiState {
    data object GuestLocalOnly : CloudSyncUiState
    data object Syncing : CloudSyncUiState
    data class Synced(val savedTracksCount: Int, val cloudAlbumsCount: Int) : CloudSyncUiState
    data class Error(val message: String) : CloudSyncUiState
}

@OptIn(FlowPreview::class)
class VibeAuraViewModel(
    appContext: Context,
    private val repository: MusicRepository,
    private val playbackController: PlaybackController,
    private val cloudSyncRepository: CloudSyncRepository?,
    val currentUserId: String?,
    val userDisplayName: String?,
    val userEmail: String?,
    val isGuestMode: Boolean
) : ViewModel() {

    private val prefs = appContext.applicationContext.getSharedPreferences("vibe_aura_prefs", Context.MODE_PRIVATE)

    val playbackState: StateFlow<PlaybackUiState> = playbackController.state

    val allTracks: StateFlow<List<TrackEntity>> = repository.allTracks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val likedTracks: StateFlow<List<TrackEntity>> = repository.likedTracks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloadedTracks: StateFlow<List<TrackEntity>> = repository.downloadedTracks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentlyPlayedTracks: StateFlow<List<TrackEntity>> = repository.recentlyPlayedTracks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val albumsWithTracks: StateFlow<List<AlbumWithTracks>> = repository.albumsWithTracks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _homeFilter = MutableStateFlow(HomeFilter.ALL)
    val homeFilter: StateFlow<HomeFilter> = _homeFilter.asStateFlow()

    private val _libraryFilter = MutableStateFlow(LibraryFilter.ALL)
    val libraryFilter: StateFlow<LibraryFilter> = _libraryFilter.asStateFlow()

    private val _libraryGridMode = MutableStateFlow(false)
    val libraryGridMode: StateFlow<Boolean> = _libraryGridMode.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedSearchCategory = MutableStateFlow<String?>(null)
    val selectedSearchCategory: StateFlow<String?> = _selectedSearchCategory.asStateFlow()

    private val _onlineSearchResults = MutableStateFlow<List<TrackEntity>>(emptyList())
    private val _isSearchingOnline = MutableStateFlow(false)
    val isSearchingOnline: StateFlow<Boolean> = _isSearchingOnline.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _themePreset = MutableStateFlow(loadSavedTheme())
    val themePreset: StateFlow<SpicetifyThemePreset> = _themePreset.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    val cloudSyncState: StateFlow<CloudSyncUiState> =
        if (cloudSyncRepository != null && !currentUserId.isNullOrBlank()) {
            combine(
                cloudSyncRepository.observeSavedTracks(currentUserId),
                cloudSyncRepository.observeCloudAlbums(currentUserId)
            ) { savedTracks, cloudAlbums ->
                repository.mergeCloudLibrary(savedTracks, cloudAlbums)
                CloudSyncUiState.Synced(
                    savedTracksCount = savedTracks.size,
                    cloudAlbumsCount = cloudAlbums.size
                ) as CloudSyncUiState
            }.catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w("VibeAuraVM", "Cloud sync stream error", rootError)
                emit(CloudSyncUiState.Error(rootError.localizedMessage ?: "تعذرت المزامنة السحابية"))
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = CloudSyncUiState.Syncing
            )
        } else {
            MutableStateFlow<CloudSyncUiState>(CloudSyncUiState.GuestLocalOnly).asStateFlow()
        }

    val filteredHomeTracks: StateFlow<List<TrackEntity>> = combine(allTracks, _homeFilter) { tracks, filter ->
        when (filter) {
            HomeFilter.ALL -> tracks
            HomeFilter.NEW_RELEASES -> tracks.filter {
                it.isNewRelease || it.sourceType == TrackSource.ONLINE_AUDIUS || it.sourceType == TrackSource.ONLINE_CATALOG
            }
            HomeFilter.PHONE -> tracks.filter { it.sourceType == TrackSource.PHONE_LOCAL }
            HomeFilter.OFFLINE -> tracks.filter { it.downloadStatus == DownloadStatus.DOWNLOADED }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredSearchTracks: StateFlow<List<TrackEntity>> = combine(
        allTracks,
        _onlineSearchResults,
        _searchQuery,
        _selectedSearchCategory
    ) { localTracks, onlineTracks, query, category ->
        val q = query.trim().lowercase()
        val localFiltered = localTracks.filter { track ->
            val matchesCategory = when (category) {
                null -> true
                "أغاني الهاتف" -> track.sourceType == TrackSource.PHONE_LOCAL
                "بدون نت" -> track.downloadStatus == DownloadStatus.DOWNLOADED
                else -> track.genre.contains(category, ignoreCase = true) ||
                    track.title.contains(category, ignoreCase = true)
            }
            val matchesQuery = q.isBlank() ||
                track.title.lowercase().contains(q) ||
                track.artist.lowercase().contains(q) ||
                track.genre.lowercase().contains(q)
            matchesCategory && matchesQuery
        }

        if (category == "أغاني الهاتف" || category == "بدون نت") {
            localFiltered
        } else {
            val seenUris = localFiltered.mapTo(HashSet()) { it.sourceUri }
            val extraOnline = onlineTracks.filter { it.sourceUri !in seenUris }
            localFiltered + extraOnline
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        playbackController.connect()
        refreshLibrary(silent = true)

        if (cloudSyncRepository != null && !currentUserId.isNullOrBlank()) {
            initializeAuthenticatedCloudSync(currentUserId, cloudSyncRepository)
        }

        viewModelScope.launch {
            allTracks.collect { tracks ->
                playbackController.syncTrackMetadata(tracks)
            }
        }

        // Debounced live multi-source global search (Audius + Internet Archive + Deezer + iTunes)
        viewModelScope.launch {
            combine(_searchQuery, _selectedSearchCategory) { q, cat -> q to cat }
                .debounce(320L)
                .distinctUntilChanged()
                .collectLatest { (q, cat) ->
                    val cleanQ = q.trim()
                    val queryTerm = when {
                        cleanQ.isNotEmpty() -> cleanQ
                        cat != null && cat != "أغاني الهاتف" && cat != "بدون نت" -> cat
                        else -> ""
                    }
                    if (queryTerm.isEmpty()) {
                        _onlineSearchResults.value = emptyList()
                        _isSearchingOnline.value = false
                        return@collectLatest
                    }
                    _isSearchingOnline.value = true
                    repository.searchOnlineTracks(queryTerm)
                        .onSuccess { results -> _onlineSearchResults.value = results }
                        .onFailure { _onlineSearchResults.value = emptyList() }
                    _isSearchingOnline.value = false
                }
        }
    }

    private fun initializeAuthenticatedCloudSync(
        uid: String,
        cloudRepo: CloudSyncRepository
    ) {
        viewModelScope.launch {
            val name = userDisplayName?.takeIf { it.isNotBlank() } ?: "مستمع Vibe Aura"
            cloudRepo.saveUserProfile(name, _themePreset.value.name)

            // Push any local liked songs and custom albums (e.g., created during Guest Mode) to Firestore
            val localLiked = repository.getLikedTracksSnapshot()
            localLiked.forEach { track ->
                cloudRepo.upsertSavedTrack(track)
            }
            val localAlbums = repository.getAlbumsSnapshot()
            localAlbums
                .filter { it.album.externalPlaylistId == null }
                .forEach { albumWithTracks ->
                    albumWithTracks.tracks.forEach { t -> cloudRepo.upsertSavedTrack(t) }
                    cloudRepo.upsertCloudAlbum(albumWithTracks)
                }
        }

        viewModelScope.launch {
            cloudRepo.observeUserProfile(uid)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    Log.w("VibeAuraVM", "Profile stream error", firestoreError ?: error)
                }
                .collect { profile: UserProfileDoc? ->
                    val cloudPreset = profile?.themePreset
                        ?.let { runCatching { SpicetifyThemePreset.valueOf(it) }.getOrNull() }
                    if (cloudPreset != null && cloudPreset != _themePreset.value) {
                        _themePreset.value = cloudPreset
                        prefs.edit().putString("theme_preset", cloudPreset.name).apply()
                    }
                }
        }
    }

    fun refreshLibrary(silent: Boolean = false) {
        if (_isSyncing.value) return
        viewModelScope.launch {
            _isSyncing.value = true
            val res = repository.syncAllSources()
            _isSyncing.value = false
            if (!silent) {
                val totalNew = res.newOnlineTracks + res.newPhoneTracks
                when {
                    totalNew > 0 -> emitMessage("تمت إضافة $totalNew أغنية جديدة تلقائياً")
                    res.onlineError != null -> emitMessage("تعمل المكتبة المحلية حالياً — تحقق من الإنترنت للتحديث")
                    else -> emitMessage("المكتبة محدثة بأحدث الأغاني")
                }
            }
        }
    }

    fun setThemePreset(preset: SpicetifyThemePreset) {
        _themePreset.value = preset
        prefs.edit().putString("theme_preset", preset.name).apply()
        val cloudRepo = cloudSyncRepository
        if (cloudRepo != null && !currentUserId.isNullOrBlank()) {
            viewModelScope.launch {
                val name = userDisplayName?.takeIf { it.isNotBlank() } ?: "مستمع Vibe Aura"
                cloudRepo.saveUserProfile(name, preset.name)
            }
        }
    }

    private fun loadSavedTheme(): SpicetifyThemePreset {
        val saved = prefs.getString("theme_preset", null)
        return saved?.let { runCatching { SpicetifyThemePreset.valueOf(it) }.getOrNull() }
            ?: SpicetifyThemePreset.SPOTIFY_GREEN
    }

    fun observeAlbum(albumId: Long): Flow<AlbumWithTracks?> = repository.observeAlbum(albumId)

    fun observeAlbumIdsForTrack(trackId: Long): Flow<List<Long>> =
        repository.observeAlbumIdsForTrack(trackId)

    fun setHomeFilter(filter: HomeFilter) {
        _homeFilter.value = filter
    }

    fun setLibraryFilter(filter: LibraryFilter) {
        _libraryFilter.value = filter
    }

    fun toggleLibraryGridMode() {
        _libraryGridMode.value = !_libraryGridMode.value
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectSearchCategory(category: String?) {
        _selectedSearchCategory.value = if (_selectedSearchCategory.value == category) null else category
    }

    fun playTrackList(tracks: List<TrackEntity>, startIndex: Int, contextLabel: String) {
        playbackController.playQueue(tracks, startIndex, contextLabel)
    }

    fun playAlbum(albumWithTracks: AlbumWithTracks, shuffle: Boolean = false) {
        val tracks = albumWithTracks.tracks
        if (tracks.isEmpty()) {
            emitMessage("الألبوم فارغ حالياً — أضف أغاني أولاً")
            return
        }
        val ordered = if (shuffle) tracks.shuffled() else tracks
        playbackController.playQueue(ordered, 0, albumWithTracks.album.name)
    }

    fun addToQueue(track: TrackEntity) {
        playbackController.addToQueue(track)
        emitMessage("تمت إضافة \"${track.title}\" إلى قائمة الانتظار")
    }

    fun togglePlayPause() = playbackController.togglePlayPause()

    fun seekTo(ms: Long) = playbackController.seekTo(ms)

    fun skipNext() = playbackController.skipNext()

    fun skipPrevious() = playbackController.skipPrevious()

    fun toggleShuffle() = playbackController.toggleShuffle()

    fun cycleRepeatMode() = playbackController.cycleRepeatMode()

    fun setPlaybackSpeed(speed: Float) = playbackController.setPlaybackSpeed(speed)

    fun setEqualizerEnabled(enabled: Boolean) = playbackController.setEqualizerEnabled(enabled)

    fun applyEqualizerPreset(presetIndex: Int) = playbackController.applyEqualizerPreset(presetIndex)

    fun setEqualizerBandLevel(bandIndex: Short, levelMb: Short) =
        playbackController.setEqualizerBandLevel(bandIndex, levelMb)

    fun setSleepTimerMinutes(minutes: Int) {
        playbackController.setSleepTimerMinutes(minutes)
        if (minutes > 0) {
            emitMessage("تم ضبط مؤقت النوم على $minutes دقيقة")
        } else {
            emitMessage("تم إيقاف مؤقت النوم")
        }
    }

    fun clearPlaybackError() = playbackController.clearError()

    fun toggleLike(track: TrackEntity) {
        viewModelScope.launch {
            val updated = repository.toggleLike(track)
            if (track.id == 0L) {
                _onlineSearchResults.value = _onlineSearchResults.value.map {
                    if (it.sourceUri == track.sourceUri) updated else it
                }
            }
            cloudSyncRepository?.let { cloudRepo ->
                if (!currentUserId.isNullOrBlank()) {
                    cloudRepo.upsertSavedTrack(updated)
                }
            }
        }
    }

    fun downloadTrack(track: TrackEntity) {
        viewModelScope.launch {
            repository.downloadTrack(track)
            emitMessage("بدأ تنزيل \"${track.title}\" للاستماع بدون نت")
        }
    }

    fun removeTrackDownload(track: TrackEntity) {
        viewModelScope.launch {
            if (track.id > 0L) {
                repository.removeTrackDownload(track.id)
                emitMessage("تمت إزالة الملف المنزّل لـ \"${track.title}\"")
            }
        }
    }

    fun downloadAlbum(albumWithTracks: AlbumWithTracks) {
        if (albumWithTracks.tracks.isEmpty()) {
            emitMessage("أضف أغاني للألبوم أولاً لتنزيله")
            return
        }
        viewModelScope.launch {
            repository.downloadAlbum(albumWithTracks.album.id)
            emitMessage("جاري تنزيل ألبوم \"${albumWithTracks.album.name}\" بدون نت")
        }
    }

    fun removeAlbumDownloads(albumWithTracks: AlbumWithTracks) {
        viewModelScope.launch {
            repository.removeAlbumDownloads(albumWithTracks.album.id)
            emitMessage("تمت إزالة تنزيلات الألبوم")
        }
    }

    fun createAlbum(
        name: String,
        description: String,
        coverUri: String?,
        defaultCoverKey: String,
        initialTrack: TrackEntity? = null,
        onCreated: (Long) -> Unit = {}
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val id = repository.createAlbum(name, description, coverUri, defaultCoverKey, initialTrack)
            emitMessage("تم إنشاء ألبوم \"$name\"")
            syncAlbumToCloudIfSignedIn(id)
            onCreated(id)
        }
    }

    fun addTrackToAlbum(albumId: Long, albumName: String, track: TrackEntity) {
        viewModelScope.launch {
            repository.addTrackToAlbum(albumId, track)
            emitMessage("تمت إضافة \"${track.title}\" إلى \"$albumName\"")
            syncAlbumToCloudIfSignedIn(albumId)
        }
    }

    fun addTracksToAlbum(albumId: Long, trackIds: List<Long>) {
        if (trackIds.isEmpty()) return
        viewModelScope.launch {
            repository.addTracksToAlbum(albumId, trackIds)
            emitMessage("تمت إضافة ${trackIds.size} أغاني إلى الألبوم")
            syncAlbumToCloudIfSignedIn(albumId)
        }
    }

    fun removeTrackFromAlbum(albumId: Long, track: TrackEntity) {
        viewModelScope.launch {
            repository.removeTrackFromAlbum(albumId, track.id)
            emitMessage("تمت إزالة \"${track.title}\" من الألبوم")
            syncAlbumToCloudIfSignedIn(albumId)
        }
    }

    fun deleteAlbum(albumId: Long, albumName: String) {
        viewModelScope.launch {
            val snapshot = repository.getAlbumSnapshot(albumId)
            repository.deleteAlbum(albumId)
            emitMessage("تم حذف ألبوم \"$albumName\"")
            if (cloudSyncRepository != null && !currentUserId.isNullOrBlank()) {
                cloudSyncRepository.deleteCloudAlbum(
                    albumName = snapshot?.album?.name ?: albumName,
                    externalPlaylistId = snapshot?.album?.externalPlaylistId,
                    localAlbumId = albumId
                )
            }
        }
    }

    fun deleteTrack(track: TrackEntity) {
        viewModelScope.launch {
            if (track.id > 0L) {
                repository.deleteTrack(track.id)
                emitMessage("تم حذف \"${track.title}\"")
                if (cloudSyncRepository != null && !currentUserId.isNullOrBlank()) {
                    cloudSyncRepository.deleteSavedTrack(track)
                }
            }
        }
    }

    private suspend fun syncAlbumToCloudIfSignedIn(albumId: Long) {
        val cloudRepo = cloudSyncRepository ?: return
        if (currentUserId.isNullOrBlank()) return
        val snapshot = repository.getAlbumSnapshot(albumId) ?: return
        snapshot.tracks.forEach { t -> cloudRepo.upsertSavedTrack(t) }
        cloudRepo.upsertCloudAlbum(snapshot)
    }

    fun importPhoneFiles(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val count = repository.importPhoneAudioFiles(uris)
            if (count > 0) {
                emitMessage("تمت إضافة $count أغنية من الهاتف بنجاح")
            } else {
                emitMessage("الأغاني المختارة موجودة بالفعل في مكتبتك")
            }
        }
    }

    fun importPhoneFolder(treeUri: Uri) {
        viewModelScope.launch {
            val count = repository.importPhoneAudioFolder(treeUri)
            if (count > 0) {
                emitMessage("تم ربط المجلد وإضافة $count أغنية (سيتم التحديث تلقائياً)")
            } else {
                emitMessage("تم ربط المجلد للمزامنة التلقائية")
            }
        }
    }

    fun addDirectUrlTrack(title: String, artist: String, url: String) {
        if (url.isBlank()) return
        viewModelScope.launch {
            repository.addDirectUrlTrack(title, artist, url)
            emitMessage("تمت إضافة الأغنية بنجاح — يمكنك تشغيلها أو تنزيلها")
        }
    }

    private fun emitMessage(msg: String) {
        _snackbarMessage.tryEmit(msg)
    }

    override fun onCleared() {
        playbackController.release()
        super.onCleared()
    }
}
