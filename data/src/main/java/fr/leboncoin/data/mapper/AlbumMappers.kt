package fr.leboncoin.data.mapper

import fr.leboncoin.data.local.entity.AlbumEntity
import fr.leboncoin.data.local.model.AlbumWithFavorite
import fr.leboncoin.data.network.model.AlbumDto
import fr.leboncoin.domain.model.Album

fun AlbumDto.toEntity(): AlbumEntity = AlbumEntity(
    id = id,
    albumGroupingId = albumId,
    title = title,
    url = url,
    thumbnailUrl = thumbnailUrl,
)

fun AlbumWithFavorite.toDomain(): Album = Album(
    id = album.id,
    albumGroupingId = album.albumGroupingId,
    title = album.title,
    url = album.url,
    thumbnailUrl = album.thumbnailUrl,
    isFavorite = favoriteAlbumId != null,
)
