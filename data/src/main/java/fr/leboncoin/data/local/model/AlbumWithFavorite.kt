package fr.leboncoin.data.local.model

import androidx.room.ColumnInfo
import androidx.room.Embedded
import fr.leboncoin.data.local.entity.AlbumEntity

data class AlbumWithFavorite(
    @Embedded
    val album: AlbumEntity,
    @ColumnInfo(name = "favorite_album_id")
    val favoriteAlbumId: Int?,
)
