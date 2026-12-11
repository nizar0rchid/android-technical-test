package fr.leboncoin.domain.usecase

import fr.leboncoin.domain.model.Album
import fr.leboncoin.domain.repository.AlbumRepository
import kotlinx.coroutines.flow.Flow

class GetAlbum(
    private val repository: AlbumRepository,
) {
    operator fun invoke(albumId: Int): Flow<Album?> = repository.observeAlbum(albumId)
}
