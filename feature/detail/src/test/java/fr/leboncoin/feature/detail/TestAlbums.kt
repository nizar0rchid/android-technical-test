package fr.leboncoin.feature.detail

import fr.leboncoin.domain.model.Album

fun album(
    id: Int,
    isFavorite: Boolean = false,
) = Album(
    id = id,
    albumGroupingId = (id + 99) / 100,
    title = "Album $id",
    url = "https://example.com/albums/$id.jpg",
    thumbnailUrl = "https://example.com/albums/$id-thumbnail.jpg",
    isFavorite = isFavorite,
)
