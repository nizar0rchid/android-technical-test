package fr.leboncoin.feature.albums

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.leboncoin.core.analytics.AnalyticsEvent
import fr.leboncoin.core.analytics.AnalyticsScreen
import fr.leboncoin.core.analytics.AnalyticsTracker
import fr.leboncoin.core.analytics.NoOpAnalyticsTracker
import fr.leboncoin.domain.model.Album
import fr.leboncoin.domain.model.RefreshResult
import fr.leboncoin.domain.usecase.ObserveAlbums
import fr.leboncoin.domain.usecase.RefreshAlbums
import fr.leboncoin.domain.usecase.SetFavorite
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AlbumsViewModel @Inject constructor(
    observeAlbums: ObserveAlbums,
    private val refreshAlbums: RefreshAlbums,
    private val setFavoriteUseCase: SetFavorite,
    private val analyticsTracker: AnalyticsTracker = NoOpAnalyticsTracker,
) : ViewModel() {

    private val refreshState = MutableStateFlow(RefreshState())
    private val favoriteError = MutableStateFlow(false)
    private var refreshJob: Job? = null

    val uiState: StateFlow<AlbumsUiState> =
        combine(observeAlbums(), refreshState, favoriteError) { albums, refresh, favoriteError ->
            resolveState(albums, refresh, favoriteError)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MILLIS),
            initialValue = AlbumsUiState.Loading,
        )

    init {
        analyticsTracker.track(AnalyticsEvent.ScreenView(AnalyticsScreen.ALBUM_LIST))
        refresh()
    }

    fun refresh() {
        if (refreshJob?.isActive == true) return
        refreshJob = viewModelScope.launch {
            refreshState.update { current -> current.copy(status = RefreshStatus.Refreshing) }

            val result = refreshAlbums()
            val succeeded = result == RefreshResult.Success
            refreshState.update { current ->
                current.copy(
                    status = if (succeeded) RefreshStatus.Success else RefreshStatus.Failure,
                    lastSucceeded = succeeded,
                    isStale = !succeeded,
                )
            }
        }
    }

    fun onAlbumSelected(albumId: Int) {
        analyticsTracker.track(AnalyticsEvent.AlbumSelected(albumId))
    }

    fun setFavorite(albumId: Int, isFavorite: Boolean) {
        viewModelScope.launch {
            try {
                setFavoriteUseCase(albumId, isFavorite)
                favoriteError.value = false
                analyticsTracker.track(
                    AnalyticsEvent.FavoriteToggled(
                        albumId = albumId,
                        isFavorite = isFavorite,
                    ),
                )
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                favoriteError.value = true
            }
        }
    }

    fun dismissFavoriteError() {
        favoriteError.value = false
    }

    private fun resolveState(
        albums: List<Album>,
        refresh: RefreshState,
        favoriteError: Boolean,
    ): AlbumsUiState = when {
        albums.isNotEmpty() -> AlbumsUiState.Content(
            albums = albums,
            isRefreshing = refresh.status == RefreshStatus.Refreshing,
            isStale = refresh.isStale,
            favoriteError = favoriteError,
        )
        refresh.status == RefreshStatus.Failure -> AlbumsUiState.Error
        refresh.status == RefreshStatus.Success -> AlbumsUiState.Empty()
        refresh.status == RefreshStatus.Refreshing && refresh.lastSucceeded ->
            AlbumsUiState.Empty(isRefreshing = true)
        else -> AlbumsUiState.Loading
    }

    private data class RefreshState(
        val status: RefreshStatus = RefreshStatus.Idle,
        val lastSucceeded: Boolean = false,
        val isStale: Boolean = false,
    )

    private enum class RefreshStatus {
        Idle,
        Refreshing,
        Success,
        Failure,
    }

    private companion object {
        const val SUBSCRIPTION_TIMEOUT_MILLIS = 5_000L
    }
}
