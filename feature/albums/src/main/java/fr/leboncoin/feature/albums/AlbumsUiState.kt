package fr.leboncoin.feature.albums

import fr.leboncoin.domain.model.Album

sealed interface AlbumsUiState {

    data object Loading : AlbumsUiState

    data class Content(
        val albums: List<Album>,
        val isRefreshing: Boolean = false,
        val isStale: Boolean = false,
        val favoriteError: Boolean = false,
    ) : AlbumsUiState

    data class Empty(val isRefreshing: Boolean = false) : AlbumsUiState

    data object Error : AlbumsUiState
}
