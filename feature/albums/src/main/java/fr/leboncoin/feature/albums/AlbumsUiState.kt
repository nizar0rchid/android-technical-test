package fr.leboncoin.feature.albums

import fr.leboncoin.domain.model.Album

sealed interface AlbumsUiState {

    data object Loading : AlbumsUiState

    data class Content(val albums: List<Album>) : AlbumsUiState

    data object Empty : AlbumsUiState

    data object Error : AlbumsUiState
}
