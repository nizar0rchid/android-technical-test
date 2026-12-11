package fr.leboncoin.data.repository

import fr.leboncoin.data.network.model.AlbumDto
import fr.leboncoin.domain.model.Album
import fr.leboncoin.domain.model.RefreshResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.IOException

class NetworkAlbumRepositoryTest {

    private val api = FakeAlbumApiService()
    private val repository = NetworkAlbumRepository(api)

    @Test
    fun `refresh maps the remote snapshot into domain albums`() = runTest {
        api.albums = listOf(
            dto(id = 2, albumId = 1, title = "Second"),
            dto(id = 1, albumId = 1, title = "First"),
        )

        assertEquals(RefreshResult.Success, repository.refresh())
        assertEquals(
            listOf(
                album(id = 2, albumGroupingId = 1, title = "Second"),
                album(id = 1, albumGroupingId = 1, title = "First"),
            ),
            repository.observeAlbums().first(),
        )
    }

    @Test
    fun `refresh replaces the previous snapshot`() = runTest {
        api.albums = listOf(dto(id = 1), dto(id = 2))
        repository.refresh()

        api.albums = listOf(dto(id = 2))
        assertEquals(RefreshResult.Success, repository.refresh())

        assertEquals(
            listOf(album(id = 2)),
            repository.observeAlbums().first(),
        )
    }

    @Test
    fun `refresh returns failure and keeps the previous albums when the request fails`() = runTest {
        api.albums = listOf(dto(id = 1))
        repository.refresh()

        api.failure = IOException("offline")

        assertEquals(RefreshResult.Failure, repository.refresh())
        assertEquals(
            listOf(album(id = 1)),
            repository.observeAlbums().first(),
        )
    }

    @Test
    fun `refresh returns failure when there is no previous snapshot`() = runTest {
        api.failure = IOException("offline")

        assertEquals(RefreshResult.Failure, repository.refresh())
        assertEquals(emptyList<Album>(), repository.observeAlbums().first())
    }

    @Test
    fun `observeAlbum emits the matching album`() = runTest {
        api.albums = listOf(dto(id = 1), dto(id = 2))
        repository.refresh()

        assertEquals(album(id = 2), repository.observeAlbum(2).first())
    }

    @Test
    fun `observeAlbum emits null when the album is missing`() = runTest {
        api.albums = listOf(dto(id = 1))
        repository.refresh()

        assertNull(repository.observeAlbum(99).first())
    }

    @Test
    fun `setFavorite marks only the matching album`() = runTest {
        api.albums = listOf(dto(id = 1), dto(id = 2))
        repository.refresh()

        repository.setFavorite(albumId = 1, isFavorite = true)

        assertEquals(
            listOf(album(id = 1, isFavorite = true), album(id = 2)),
            repository.observeAlbums().first(),
        )
    }

    @Test
    fun `setFavorite is idempotent`() = runTest {
        api.albums = listOf(dto(id = 1))
        repository.refresh()

        repository.setFavorite(albumId = 1, isFavorite = true)
        repository.setFavorite(albumId = 1, isFavorite = true)

        assertEquals(
            listOf(album(id = 1, isFavorite = true)),
            repository.observeAlbums().first(),
        )
    }

    @Test
    fun `setFavorite ignores unknown albums`() = runTest {
        api.albums = listOf(dto(id = 1))
        repository.refresh()

        repository.setFavorite(albumId = 99, isFavorite = true)

        assertEquals(
            listOf(album(id = 1)),
            repository.observeAlbums().first(),
        )
    }

    private fun dto(
        id: Int,
        albumId: Int = (id + 99) / 100,
        title: String = "Album $id",
    ) = AlbumDto(
        id = id,
        albumId = albumId,
        title = title,
        url = "https://example.com/albums/$id.jpg",
        thumbnailUrl = "https://example.com/albums/$id-thumbnail.jpg",
    )

    private fun album(
        id: Int,
        albumGroupingId: Int = (id + 99) / 100,
        title: String = "Album $id",
        isFavorite: Boolean = false,
    ) = Album(
        id = id,
        albumGroupingId = albumGroupingId,
        title = title,
        url = "https://example.com/albums/$id.jpg",
        thumbnailUrl = "https://example.com/albums/$id-thumbnail.jpg",
        isFavorite = isFavorite,
    )
}
