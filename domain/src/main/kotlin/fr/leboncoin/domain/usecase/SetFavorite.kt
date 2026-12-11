package fr.leboncoin.domain.usecase

import fr.leboncoin.domain.repository.AlbumRepository

class SetFavorite(
    private val repository: AlbumRepository,
) {
    suspend operator fun invoke(albumId: Int, isFavorite: Boolean) {
        repository.setFavorite(albumId, isFavorite)
    }
}
