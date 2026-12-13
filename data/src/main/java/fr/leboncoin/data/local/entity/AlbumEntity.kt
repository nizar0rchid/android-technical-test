package fr.leboncoin.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "albums")
data class AlbumEntity(
    @PrimaryKey
    val id: Int,
    @ColumnInfo(name = "album_grouping_id")
    val albumGroupingId: Int,
    val title: String,
    val url: String,
    @ColumnInfo(name = "thumbnail_url")
    val thumbnailUrl: String,
)
