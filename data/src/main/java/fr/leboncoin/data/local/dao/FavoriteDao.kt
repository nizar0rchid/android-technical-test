package fr.leboncoin.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import fr.leboncoin.data.local.entity.FavoriteEntity

@Dao
interface FavoriteDao {

    @Query("SELECT album_id FROM favorites")
    suspend fun getFavoriteIds(): List<Int>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE album_id = :albumId")
    suspend fun delete(albumId: Int)
}
