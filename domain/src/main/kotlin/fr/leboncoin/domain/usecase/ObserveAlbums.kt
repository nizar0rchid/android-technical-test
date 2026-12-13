package fr.leboncoin.domain.usecase

import fr.leboncoin.domain.model.Album
import fr.leboncoin.domain.repository.AlbumRepository
import kotlinx.coroutines.flow.Flow

class ObserveAlbums(
    private val repository: AlbumRepository,
) {
    operator fun invoke(): Flow<List<Album>> = repository.observeAlbums()
}
