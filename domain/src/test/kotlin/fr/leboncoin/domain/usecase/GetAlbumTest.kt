package fr.leboncoin.domain.usecase

import app.cash.turbine.test
import fr.leboncoin.domain.FakeAlbumRepository
import fr.leboncoin.domain.album
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GetAlbumTest {

    @Test
    fun `emits the album with the requested id`() = runTest {
        val repository = FakeAlbumRepository(listOf(album(1), album(2)))

        GetAlbum(repository)(2).test {
            assertEquals(album(2), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `emits null when the album is missing`() = runTest {
        val repository = FakeAlbumRepository(listOf(album(1)))

        GetAlbum(repository)(99).test {
            assertNull(awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }
}
