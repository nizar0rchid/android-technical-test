package fr.leboncoin.feature.albums

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.leboncoin.domain.model.Album
import fr.leboncoin.domain.model.RefreshResult
import fr.leboncoin.domain.usecase.ObserveAlbums
import fr.leboncoin.domain.usecase.RefreshAlbums
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AlbumsViewModel @Inject constructor(
    observeAlbums: ObserveAlbums,
    private val refreshAlbums: RefreshAlbums,
) : ViewModel() {

    private val refreshStatus = MutableStateFlow(RefreshStatus.Idle)
    private var refreshJob: Job? = null

    val uiState: StateFlow<AlbumsUiState> =
        combine(observeAlbums(), refreshStatus) { albums, status ->
            resolveState(albums, status)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MILLIS),
            initialValue = AlbumsUiState.Loading,
        )

    init {
        refresh()
    }

    fun refresh() {
        if (refreshJob?.isActive == true) return
        refreshJob = viewModelScope.launch {
            refreshStatus.value = RefreshStatus.Refreshing
            refreshStatus.value = when (refreshAlbums()) {
                RefreshResult.Success -> RefreshStatus.Success
                RefreshResult.Failure -> RefreshStatus.Failure
            }
        }
    }

    private fun resolveState(albums: List<Album>, status: RefreshStatus): AlbumsUiState = when {
        albums.isNotEmpty() -> AlbumsUiState.Content(albums)
        status == RefreshStatus.Failure -> AlbumsUiState.Error
        status == RefreshStatus.Success -> AlbumsUiState.Empty
        else -> AlbumsUiState.Loading
    }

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
