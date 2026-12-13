package fr.leboncoin.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey
    @ColumnInfo(name = "album_id")
    val albumId: Int,
    @ColumnInfo(name = "favorited_at")
    val favoritedAt: Long,
)
