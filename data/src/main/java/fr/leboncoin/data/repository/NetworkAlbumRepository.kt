package fr.leboncoin.data.repository

import fr.leboncoin.data.network.api.AlbumApiService
import fr.leboncoin.data.network.model.toDomain
import fr.leboncoin.domain.model.Album
import fr.leboncoin.domain.model.RefreshResult
import fr.leboncoin.domain.repository.AlbumRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NetworkAlbumRepository @Inject constructor(
    private val apiService: AlbumApiService,
) : AlbumRepository {

    private val albums = MutableStateFlow<List<Album>>(emptyList())

    override fun observeAlbums(): Flow<List<Album>> = albums

    override fun observeAlbum(albumId: Int): Flow<Album?> =
        albums.map { current -> current.firstOrNull { it.id == albumId } }

    override suspend fun refresh(): RefreshResult =
        try {
            albums.value = apiService.getAlbums().map { it.toDomain() }
            RefreshResult.Success
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            RefreshResult.Failure
        }

    override suspend fun setFavorite(albumId: Int, isFavorite: Boolean) {
        albums.update { current ->
            current.map { album ->
                if (album.id == albumId) album.copy(isFavorite = isFavorite) else album
            }
        }
    }
}
