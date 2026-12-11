package fr.leboncoin.domain.usecase

import app.cash.turbine.test
import fr.leboncoin.domain.FakeAlbumRepository
import fr.leboncoin.domain.album
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ObserveAlbumsTest {

    @Test
    fun `emits the albums from the repository`() = runTest {
        val albums = listOf(album(1), album(2))
        val repository = FakeAlbumRepository(albums)

        ObserveAlbums(repository)().test {
            assertEquals(albums, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `emits updated albums when the catalog changes`() = runTest {
        val repository = FakeAlbumRepository(listOf(album(1)))

        ObserveAlbums(repository)().test {
            assertEquals(listOf(album(1)), awaitItem())
            repository.updateAlbums(listOf(album(1), album(2)))
            assertEquals(listOf(album(1), album(2)), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }
}
