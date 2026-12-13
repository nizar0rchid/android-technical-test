package fr.leboncoin.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import fr.leboncoin.data.local.dao.AlbumDao
import fr.leboncoin.data.local.dao.FavoriteDao
import fr.leboncoin.data.local.entity.AlbumEntity
import fr.leboncoin.data.local.entity.FavoriteEntity

@Database(
    entities = [AlbumEntity::class, FavoriteEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class AlbumDatabase : RoomDatabase() {

    abstract fun albumDao(): AlbumDao

    abstract fun favoriteDao(): FavoriteDao
}
