package fr.leboncoin.data.mapper

import fr.leboncoin.data.local.entity.AlbumEntity
import fr.leboncoin.data.local.model.AlbumWithFavorite
import fr.leboncoin.data.network.model.AlbumDto
import fr.leboncoin.domain.model.Album
import org.junit.Assert.assertEquals
import org.junit.Test

class AlbumMapperTest {

    @Test
    fun `maps a dto to an album entity`() {
        val dto = AlbumDto(
            id = 7,
            albumId = 3,
            title = "Sunrise",
            url = "https://example.com/albums/7.jpg",
            thumbnailUrl = "https://example.com/albums/7-thumbnail.jpg",
        )

        assertEquals(
            AlbumEntity(
                id = 7,
                albumGroupingId = 3,
                title = "Sunrise",
                url = "https://example.com/albums/7.jpg",
                thumbnailUrl = "https://example.com/albums/7-thumbnail.jpg",
            ),
            dto.toEntity(),
        )
    }

    @Test
    fun `maps a joined row to a domain album with the favorite flag`() {
        val entity = AlbumEntity(
            id = 7,
            albumGroupingId = 3,
            title = "Sunrise",
            url = "https://example.com/albums/7.jpg",
            thumbnailUrl = "https://example.com/albums/7-thumbnail.jpg",
        )

        assertEquals(
            Album(
                id = 7,
                albumGroupingId = 3,
                title = "Sunrise",
                url = "https://example.com/albums/7.jpg",
                thumbnailUrl = "https://example.com/albums/7-thumbnail.jpg",
                isFavorite = true,
            ),
            AlbumWithFavorite(album = entity, favoriteAlbumId = 7).toDomain(),
        )
        assertEquals(
            Album(
                id = 7,
                albumGroupingId = 3,
                title = "Sunrise",
                url = "https://example.com/albums/7.jpg",
                thumbnailUrl = "https://example.com/albums/7-thumbnail.jpg",
                isFavorite = false,
            ),
            AlbumWithFavorite(album = entity, favoriteAlbumId = null).toDomain(),
        )
    }
}
