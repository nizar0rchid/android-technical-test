package fr.leboncoin.domain.model

data class Album(
    val id: Int,
    val albumGroupingId: Int,
    val title: String,
    val url: String,
    val thumbnailUrl: String,
    val isFavorite: Boolean = false,
)
