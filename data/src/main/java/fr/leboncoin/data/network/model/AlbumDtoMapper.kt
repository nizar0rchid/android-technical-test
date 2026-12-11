package fr.leboncoin.data.network.model

import fr.leboncoin.domain.model.Album

fun AlbumDto.toDomain(): Album = Album(
    id = id,
    albumGroupingId = albumId,
    title = title,
    url = url,
    thumbnailUrl = thumbnailUrl,
)
