package fr.leboncoin.domain.repository

import fr.leboncoin.domain.model.Album
import fr.leboncoin.domain.model.RefreshResult
import kotlinx.coroutines.flow.Flow

interface AlbumRepository {

    fun observeAlbums(): Flow<List<Album>>

    fun observeAlbum(albumId: Int): Flow<Album?>

    suspend fun refresh(): RefreshResult

    suspend fun setFavorite(albumId: Int, isFavorite: Boolean)
}
