package fr.leboncoin.domain.usecase

import fr.leboncoin.domain.model.RefreshResult
import fr.leboncoin.domain.repository.AlbumRepository

class RefreshAlbums(
    private val repository: AlbumRepository,
) {
    suspend operator fun invoke(): RefreshResult = repository.refresh()
}
