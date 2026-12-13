package fr.leboncoin.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import fr.leboncoin.data.local.entity.AlbumEntity
import fr.leboncoin.data.local.model.AlbumWithFavorite
import kotlinx.coroutines.flow.Flow

@Dao
interface AlbumDao {

    @Query(
        """
        SELECT albums.*, favorites.album_id IS NOT NULL AS is_favorite
        FROM albums
        LEFT JOIN favorites ON favorites.album_id = albums.id
        ORDER BY albums.id
        """,
    )
    fun observeAlbums(): Flow<List<AlbumWithFavorite>>

    @Query(
        """
        SELECT albums.*, favorites.album_id IS NOT NULL AS is_favorite
        FROM albums
        LEFT JOIN favorites ON favorites.album_id = albums.id
        WHERE albums.id = :albumId
        """,
    )
    fun observeAlbum(albumId: Int): Flow<AlbumWithFavorite?>

    @Query("SELECT id FROM albums")
    suspend fun getAlbumIds(): List<Int>

    @Query("SELECT EXISTS(SELECT 1 FROM albums WHERE id = :albumId)")
    suspend fun exists(albumId: Int): Boolean

    @Upsert
    suspend fun upsertAll(albums: List<AlbumEntity>)

    @Query("DELETE FROM albums WHERE id IN (:albumIds)")
    suspend fun deleteByIds(albumIds: List<Int>)
}
