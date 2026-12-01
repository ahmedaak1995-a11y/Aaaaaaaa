package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.UserPreferencesStore
import com.example.data.model.QasidaCatalogSource
import com.example.data.model.QasidaFilterMode
import com.example.data.model.QasidaPlaylist
import com.example.data.model.QasidaVideo
import com.example.data.remote.BasimKarbalaeiYouTubeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PlayerAction {
    PLAY,
    PAUSE,
    SEEK_TO,
    RELOAD_NOCOOKIE
}

data class PlayerCommand(
    val seq: Long = 0L,
    val action: PlayerAction,
    val seekSeconds: Float = 0f
)

data class QasidasUiState(
    val videos: List<QasidaVideo> = emptyList(),
    val playlists: List<QasidaPlaylist> = emptyList(),
    val favorites: List<QasidaVideo> = emptyList(),
    val activeFilter: QasidaFilterMode = QasidaFilterMode.ALL_UPLOADS,
    val selectedPlaylist: QasidaPlaylist? = null,
    val searchQuery: String = "",
    val activeRemoteSearchQuery: String? = null,
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val isPlaylistsLoading: Boolean = false,
    val hasMorePages: Boolean = false,
    val catalogSource: QasidaCatalogSource = QasidaCatalogSource.OFFICIAL_CHANNEL_LIVE,
    val errorMessage: String? = null,
    // Persistent In-App Player State
    val currentQasida: QasidaVideo? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val currentPositionSec: Float = 0f,
    val durationSec: Float = 0f,
    val autoPlayNext: Boolean = true,
    val repeatOne: Boolean = false,
    val isPlayerExpanded: Boolean = false,
    val playerError: String? = null,
    val playerCommand: PlayerCommand? = null
) {
    val displayedVideos: List<QasidaVideo>
        get() {
            val base = when (activeFilter) {
                QasidaFilterMode.FAVORITES -> favorites
                QasidaFilterMode.ALL_UPLOADS, QasidaFilterMode.PLAYLISTS -> videos
            }
            val q = searchQuery.trim()
            return if (q.isBlank() || activeRemoteSearchQuery == q) {
                base
            } else {
                base.filter {
                    it.title.contains(q, ignoreCase = true) ||
                        it.subtitle.contains(q, ignoreCase = true)
                }
            }
        }
}

class QasidasViewModel(
    private val repository: BasimKarbalaeiYouTubeRepository,
    private val prefsStore: UserPreferencesStore,
    private val onStartQasidaPlayback: () -> Unit
) : ViewModel() {

    private var continuationToken: String? = null
    private var apiKey: String? = null
    private var clientVersion: String? = null
    private var commandSeq: Long = 0L

    private val internalState = MutableStateFlow(QasidasUiState())

    val uiState: StateFlow<QasidasUiState> = combine(
        internalState,
        prefsStore.preferencesFlow
    ) { state, prefs ->
        state.copy(favorites = prefs.favoriteQasidas)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = QasidasUiState()
    )

    init {
        loadInitialChannelCatalog()
    }

    fun loadInitialChannelCatalog() {
        viewModelScope.launch {
            internalState.update {
                it.copy(
                    isLoading = true,
                    errorMessage = null,
                    selectedPlaylist = null,
                    activeRemoteSearchQuery = null
                )
            }
            val page = repository.fetchChannelVideos()
            continuationToken = page.continuationToken
            apiKey = page.innertubeApiKey
            clientVersion = page.clientVersion

            internalState.update {
                it.copy(
                    videos = page.videos,
                    isLoading = false,
                    hasMorePages = !page.continuationToken.isNullOrBlank(),
                    catalogSource = page.source,
                    errorMessage = if (page.source == QasidaCatalogSource.OFFLINE_VERIFIED_FALLBACK) {
                        "تعذر الاتصال المباشر بيوتيوب حالياً، تم عرض المختارات الموثقة"
                    } else null
                )
            }
        }
    }

    fun loadMoreVideos() {
        val token = continuationToken ?: return
        val current = internalState.value
        if (current.isLoadingMore || current.isLoading) return

        viewModelScope.launch {
            internalState.update { it.copy(isLoadingMore = true) }
            repository.fetchNextVideosPage(
                continuationToken = token,
                apiKey = apiKey,
                clientVersion = clientVersion,
                playlistTitle = current.selectedPlaylist?.title,
                source = current.catalogSource
            ).onSuccess { nextPage ->
                continuationToken = nextPage.continuationToken
                internalState.update { st ->
                    val existingIds = st.videos.map { it.videoId }.toHashSet()
                    val merged = st.videos + nextPage.videos.filterNot { it.videoId in existingIds }
                    st.copy(
                        videos = merged,
                        isLoadingMore = false,
                        hasMorePages = !nextPage.continuationToken.isNullOrBlank()
                    )
                }
            }.onFailure {
                internalState.update { st -> st.copy(isLoadingMore = false) }
            }
        }
    }

    fun setFilterMode(mode: QasidaFilterMode) {
        internalState.update { it.copy(activeFilter = mode, errorMessage = null) }
        if (mode == QasidaFilterMode.PLAYLISTS && internalState.value.playlists.isEmpty()) {
            loadPlaylists()
        } else if (mode == QasidaFilterMode.ALL_UPLOADS &&
            (internalState.value.selectedPlaylist != null || internalState.value.activeRemoteSearchQuery != null)
        ) {
            loadInitialChannelCatalog()
        }
    }

    fun loadPlaylists() {
        viewModelScope.launch {
            internalState.update { it.copy(isPlaylistsLoading = true, errorMessage = null) }
            repository.fetchChannelPlaylists()
                .onSuccess { list ->
                    internalState.update {
                        it.copy(playlists = list, isPlaylistsLoading = false)
                    }
                }
                .onFailure {
                    internalState.update {
                        it.copy(
                            isPlaylistsLoading = false,
                            errorMessage = "تعذر تحميل قوائم التشغيل الرسمية"
                        )
                    }
                }
        }
    }

    fun openPlaylist(playlist: QasidaPlaylist) {
        viewModelScope.launch {
            internalState.update {
                it.copy(
                    selectedPlaylist = playlist,
                    isLoading = true,
                    errorMessage = null,
                    activeRemoteSearchQuery = null
                )
            }
            repository.fetchPlaylistVideos(playlist)
                .onSuccess { page ->
                    continuationToken = page.continuationToken
                    apiKey = page.innertubeApiKey ?: apiKey
                    clientVersion = page.clientVersion ?: clientVersion
                    internalState.update {
                        it.copy(
                            videos = page.videos,
                            isLoading = false,
                            hasMorePages = !page.continuationToken.isNullOrBlank(),
                            catalogSource = page.source
                        )
                    }
                }
                .onFailure {
                    internalState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "تعذر فتح قائمة التشغيل"
                        )
                    }
                }
        }
    }

    fun clearSelectedPlaylist() {
        internalState.update {
            it.copy(
                selectedPlaylist = null,
                errorMessage = null
            )
        }
        if (internalState.value.playlists.isEmpty()) {
            loadPlaylists()
        }
    }

    fun updateSearchQuery(query: String) {
        internalState.update { it.copy(searchQuery = query) }
        if (query.isBlank() && internalState.value.activeRemoteSearchQuery != null) {
            loadInitialChannelCatalog()
        }
    }

    fun searchOfficialChannelRemote() {
        val q = internalState.value.searchQuery.trim()
        if (q.isBlank()) {
            loadInitialChannelCatalog()
            return
        }
        viewModelScope.launch {
            internalState.update {
                it.copy(
                    activeFilter = QasidaFilterMode.ALL_UPLOADS,
                    selectedPlaylist = null,
                    isLoading = true,
                    errorMessage = null
                )
            }
            repository.searchOfficialChannel(q)
                .onSuccess { page ->
                    continuationToken = page.continuationToken
                    apiKey = page.innertubeApiKey ?: apiKey
                    clientVersion = page.clientVersion ?: clientVersion
                    internalState.update {
                        it.copy(
                            videos = page.videos,
                            activeRemoteSearchQuery = q,
                            isLoading = false,
                            hasMorePages = !page.continuationToken.isNullOrBlank(),
                            catalogSource = page.source
                        )
                    }
                }
                .onFailure {
                    internalState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "تعذر البحث في القناة الرسمية الآن"
                        )
                    }
                }
        }
    }

    fun toggleFavorite(video: QasidaVideo) {
        viewModelScope.launch {
            prefsStore.toggleFavoriteQasida(video)
        }
    }

    fun playQasida(video: QasidaVideo, expandPlayer: Boolean = true) {
        onStartQasidaPlayback()
        internalState.update {
            it.copy(
                currentQasida = video,
                isPlaying = true,
                isBuffering = true,
                currentPositionSec = 0f,
                durationSec = 0f,
                playerError = null,
                isPlayerExpanded = expandPlayer
            )
        }
    }

    fun togglePlayPause() {
        val current = internalState.value
        if (current.currentQasida == null) return
        val nextAction = if (current.isPlaying) PlayerAction.PAUSE else PlayerAction.PLAY
        if (nextAction == PlayerAction.PLAY) {
            onStartQasidaPlayback()
        }
        internalState.update {
            it.copy(
                playerCommand = PlayerCommand(++commandSeq, nextAction)
            )
        }
    }

    fun seekTo(seconds: Float) {
        internalState.update {
            it.copy(
                currentPositionSec = seconds,
                playerCommand = PlayerCommand(++commandSeq, PlayerAction.SEEK_TO, seconds)
            )
        }
    }

    fun reloadWithNoCookieEmbed() {
        internalState.update {
            it.copy(
                playerError = null,
                isBuffering = true,
                playerCommand = PlayerCommand(++commandSeq, PlayerAction.RELOAD_NOCOOKIE)
            )
        }
    }

    fun playNextQasida() {
        val st = uiState.value
        val queue = st.displayedVideos.ifEmpty { st.videos }
        if (queue.isEmpty()) return
        val curIdx = queue.indexOfFirst { it.videoId == st.currentQasida?.videoId }
        val next = if (curIdx >= 0 && curIdx + 1 < queue.size) {
            queue[curIdx + 1]
        } else {
            queue.first()
        }
        playQasida(next, expandPlayer = st.isPlayerExpanded)
    }

    fun playPreviousQasida() {
        val st = uiState.value
        val queue = st.displayedVideos.ifEmpty { st.videos }
        if (queue.isEmpty()) return
        val curIdx = queue.indexOfFirst { it.videoId == st.currentQasida?.videoId }
        val prev = if (curIdx > 0) {
            queue[curIdx - 1]
        } else {
            queue.last()
        }
        playQasida(prev, expandPlayer = st.isPlayerExpanded)
    }

    fun setPlayerExpanded(expanded: Boolean) {
        internalState.update { it.copy(isPlayerExpanded = expanded) }
    }

    fun toggleAutoPlayNext() {
        internalState.update { it.copy(autoPlayNext = !it.autoPlayNext) }
    }

    fun toggleRepeatOne() {
        internalState.update { it.copy(repeatOne = !it.repeatOne) }
    }

    fun stopAndDismissPlayer() {
        internalState.update {
            it.copy(
                currentQasida = null,
                isPlaying = false,
                isBuffering = false,
                isPlayerExpanded = false,
                playerError = null
            )
        }
    }

    fun onWebPlayerStateChanged(stateCode: Int) {
        // YT.PlayerState: -1 unstarted, 0 ended, 1 playing, 2 paused, 3 buffering, 5 cued
        when (stateCode) {
            1 -> internalState.update { it.copy(isPlaying = true, isBuffering = false, playerError = null) }
            2 -> internalState.update { it.copy(isPlaying = false, isBuffering = false) }
            3 -> internalState.update { it.copy(isBuffering = true) }
            0 -> {
                val st = internalState.value
                if (st.repeatOne && st.currentQasida != null) {
                    seekTo(0f)
                    internalState.update {
                        it.copy(playerCommand = PlayerCommand(++commandSeq, PlayerAction.PLAY))
                    }
                } else if (st.autoPlayNext) {
                    playNextQasida()
                } else {
                    internalState.update { it.copy(isPlaying = false, isBuffering = false) }
                }
            }
        }
    }

    fun onWebPlayerProgress(currentSec: Float, durationSec: Float) {
        internalState.update {
            it.copy(
                currentPositionSec = currentSec.coerceAtLeast(0f),
                durationSec = durationSec.coerceAtLeast(0f)
            )
        }
    }

    fun onWebPlayerError(errorCode: Int) {
        val msg = when (errorCode) {
            101, 150, 153 -> "يتطلب هذا الإصدار وضع التضمين البديل، اضغط لإعادة التحميل داخل التطبيق"
            2, 5 -> "تعذر تشغيل هذا المقطع داخل المشغل حالياً"
            else -> "تأكد من الاتصال بالإنترنت ثم أعد المحاولة"
        }
        internalState.update {
            it.copy(
                isPlaying = false,
                isBuffering = false,
                playerError = msg
            )
        }
    }
}
