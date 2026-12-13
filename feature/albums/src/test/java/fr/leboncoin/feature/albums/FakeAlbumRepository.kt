package fr.leboncoin.feature.albums

import fr.leboncoin.domain.model.Album
import fr.leboncoin.domain.model.RefreshResult
import fr.leboncoin.domain.repository.AlbumRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakeAlbumRepository(
    initialAlbums: List<Album> = emptyList(),
) : AlbumRepository {

    private val albums = MutableStateFlow(initialAlbums)

    var refreshResult: RefreshResult = RefreshResult.Success
    var albumsAfterSuccessfulRefresh: List<Album>? = null
    var refreshGate: CompletableDeferred<Unit>? = null
    var favoriteWriteError: Throwable? = null
    var refreshCount: Int = 0
        private set

    override fun observeAlbums(): Flow<List<Album>> = albums

    override fun observeAlbum(albumId: Int): Flow<Album?> =
        albums.map { current -> current.firstOrNull { it.id == albumId } }

    override suspend fun refresh(): RefreshResult {
        refreshCount++
        refreshGate?.await()
        val result = refreshResult
        if (result == RefreshResult.Success) {
            albumsAfterSuccessfulRefresh?.let { albums.value = it }
        }
        return result
    }

    override suspend fun setFavorite(albumId: Int, isFavorite: Boolean) {
        favoriteWriteError?.let { throw it }
        albums.update { current ->
            current.map { album ->
                if (album.id == albumId) album.copy(isFavorite = isFavorite) else album
            }
        }
    }

    fun updateAlbums(albums: List<Album>) {
        this.albums.value = albums
    }
}
