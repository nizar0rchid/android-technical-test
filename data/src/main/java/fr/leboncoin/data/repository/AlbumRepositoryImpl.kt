package fr.leboncoin.data.repository

import androidx.room.withTransaction
import fr.leboncoin.data.local.AlbumDatabase
import fr.leboncoin.data.local.entity.FavoriteEntity
import fr.leboncoin.data.mapper.toDomain
import fr.leboncoin.data.mapper.toEntity
import fr.leboncoin.data.network.api.AlbumApiService
import fr.leboncoin.domain.model.Album
import fr.leboncoin.domain.model.RefreshResult
import fr.leboncoin.domain.repository.AlbumRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AlbumRepositoryImpl @Inject constructor(
    private val apiService: AlbumApiService,
    private val database: AlbumDatabase,
) : AlbumRepository {

    override fun observeAlbums(): Flow<List<Album>> =
        database.albumDao().observeAlbums()
            .map { rows -> rows.map { row -> row.toDomain() } }
            .flowOn(Dispatchers.IO)

    override fun observeAlbum(albumId: Int): Flow<Album?> =
        database.albumDao().observeAlbum(albumId)
            .map { row -> row?.toDomain() }
            .flowOn(Dispatchers.IO)

    override suspend fun refresh(): RefreshResult = withContext(Dispatchers.IO) {
        try {
            val remoteAlbums = apiService.getAlbums()
            database.withTransaction {
                if (remoteAlbums.isNotEmpty()) {
                    database.albumDao().upsertAll(remoteAlbums.map { it.toEntity() })
                }

                val remoteIds = remoteAlbums.mapTo(mutableSetOf()) { it.id }
                val favoriteIds = database.favoriteDao().getFavoriteIds().toSet()
                database.albumDao()
                    .getAlbumIds()
                    .filter { id -> id !in remoteIds && id !in favoriteIds }
                    .chunked(DELETE_CHUNK_SIZE)
                    .forEach { ids -> database.albumDao().deleteByIds(ids) }
            }
            RefreshResult.Success
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            RefreshResult.Failure
        }
    }

    override suspend fun setFavorite(albumId: Int, isFavorite: Boolean) {
        database.withTransaction {
            if (!database.albumDao().exists(albumId)) return@withTransaction

            if (isFavorite) {
                database.favoriteDao().insert(
                    FavoriteEntity(
                        albumId = albumId,
                        favoritedAt = System.currentTimeMillis(),
                    ),
                )
            } else {
                database.favoriteDao().delete(albumId)
            }
        }
    }

    private companion object {
        const val DELETE_CHUNK_SIZE = 500
    }
}
