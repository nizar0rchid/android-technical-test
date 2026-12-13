package fr.leboncoin.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import fr.leboncoin.data.local.AlbumDatabase
import fr.leboncoin.data.network.model.AlbumDto
import fr.leboncoin.domain.model.Album
import fr.leboncoin.domain.model.RefreshResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AlbumRepositoryTest {

    private val api = FakeAlbumApiService()
    private lateinit var database: AlbumDatabase
    private lateinit var repository: AlbumRepositoryImpl

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AlbumDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = AlbumRepositoryImpl(
            apiService = api,
            database = database,
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `refresh persists the remote snapshot for later reads`() = runTest {
        api.albums = listOf(dto(id = 2), dto(id = 1))

        assertEquals(RefreshResult.Success, repository.refresh())
        assertEquals(
            listOf(album(id = 1), album(id = 2)),
            repository.observeAlbums().first(),
        )
    }

    @Test
    fun `refresh prunes absent non-favorites and keeps favorited albums`() = runTest {
        api.albums = listOf(dto(id = 1), dto(id = 2), dto(id = 3))
        repository.refresh()
        repository.setFavorite(albumId = 2, isFavorite = true)

        api.albums = listOf(dto(id = 3), dto(id = 4))
        assertEquals(RefreshResult.Success, repository.refresh())

        assertEquals(
            listOf(
                album(id = 2, isFavorite = true),
                album(id = 3),
                album(id = 4),
            ),
            repository.observeAlbums().first(),
        )
    }

    @Test
    fun `observeAlbums emits cached content without waiting for a refresh`() = runTest {
        api.albums = listOf(dto(id = 1), dto(id = 2))
        repository.refresh()

        api.failure = IOException("offline")
        val restartedRepository = AlbumRepositoryImpl(
            apiService = api,
            database = database,
        )

        assertEquals(
            listOf(album(id = 1), album(id = 2)),
            restartedRepository.observeAlbums().first(),
        )
    }

    @Test
    fun `failed refresh keeps cached albums available to a new repository instance`() = runTest {
        api.albums = listOf(dto(id = 1), dto(id = 2))
        repository.refresh()

        api.failure = IOException("offline")
        val restartedRepository = AlbumRepositoryImpl(
            apiService = api,
            database = database,
        )

        assertEquals(RefreshResult.Failure, restartedRepository.refresh())
        assertEquals(
            listOf(album(id = 1), album(id = 2)),
            restartedRepository.observeAlbums().first(),
        )
    }

    @Test
    fun `favorites persist through refresh and toggles are idempotent`() = runTest {
        api.albums = listOf(dto(id = 1), dto(id = 2), dto(id = 3))
        repository.refresh()

        repository.setFavorite(albumId = 1, isFavorite = true)
        repository.setFavorite(albumId = 1, isFavorite = true)
        repository.setFavorite(albumId = 2, isFavorite = true)
        repository.setFavorite(albumId = 2, isFavorite = false)
        repository.setFavorite(albumId = 2, isFavorite = false)

        api.albums = listOf(dto(id = 2), dto(id = 3), dto(id = 4))
        assertEquals(RefreshResult.Success, repository.refresh())

        assertEquals(
            listOf(
                album(id = 1, isFavorite = true),
                album(id = 2),
                album(id = 3),
                album(id = 4),
            ),
            repository.observeAlbums().first(),
        )
    }

    @Test
    fun `an empty snapshot prunes non-favorites and keeps favorites`() = runTest {
        api.albums = listOf(dto(id = 1), dto(id = 2))
        repository.refresh()
        repository.setFavorite(albumId = 1, isFavorite = true)

        api.albums = emptyList()
        assertEquals(RefreshResult.Success, repository.refresh())

        assertEquals(
            listOf(album(id = 1, isFavorite = true)),
            repository.observeAlbums().first(),
        )
    }

    @Test
    fun `observeAlbum joins the favorite flag and returns null for a missing album`() = runTest {
        api.albums = listOf(dto(id = 1), dto(id = 2))
        repository.refresh()
        repository.setFavorite(albumId = 2, isFavorite = true)

        assertEquals(
            album(id = 2, isFavorite = true),
            repository.observeAlbum(2).first(),
        )
        assertNull(repository.observeAlbum(99).first())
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
