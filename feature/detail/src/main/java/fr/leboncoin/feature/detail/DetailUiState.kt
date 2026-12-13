package fr.leboncoin.feature.detail

import fr.leboncoin.domain.model.Album

sealed interface DetailUiState {

    data object Loading : DetailUiState

    data class Content(
        val album: Album,
        val favoriteError: Boolean = false,
    ) : DetailUiState

    data object NotFound : DetailUiState
}
