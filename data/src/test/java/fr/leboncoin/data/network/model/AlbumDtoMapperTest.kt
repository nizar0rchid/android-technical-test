package fr.leboncoin.data.network.model

import fr.leboncoin.domain.model.Album
import org.junit.Assert.assertEquals
import org.junit.Test

class AlbumDtoMapperTest {

    @Test
    fun `maps a dto to the domain album`() {
        val dto = AlbumDto(
            id = 7,
            albumId = 3,
            title = "Sunrise",
            url = "https://example.com/albums/7.jpg",
            thumbnailUrl = "https://example.com/albums/7-thumbnail.jpg",
        )

        val album = dto.toDomain()

        assertEquals(
            Album(
                id = 7,
                albumGroupingId = 3,
                title = "Sunrise",
                url = "https://example.com/albums/7.jpg",
                thumbnailUrl = "https://example.com/albums/7-thumbnail.jpg",
                isFavorite = false,
            ),
            album,
        )
    }
}
