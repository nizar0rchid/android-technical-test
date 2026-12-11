package fr.leboncoin.domain.usecase

import fr.leboncoin.domain.FakeAlbumRepository
import fr.leboncoin.domain.album
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SetFavoriteTest {

    @Test
    fun `marks the album as favorite`() = runTest {
        val repository = FakeAlbumRepository(listOf(album(1)))

        SetFavorite(repository)(1, true)

        val stored = repository.observeAlbums().first().single()
        assertTrue(stored.isFavorite)
    }

    @Test
    fun `setting the same favorite twice keeps the album favorited`() = runTest {
        val repository = FakeAlbumRepository(listOf(album(1)))

        SetFavorite(repository)(1, true)
        SetFavorite(repository)(1, true)

        val stored = repository.observeAlbums().first().single()
        assertTrue(stored.isFavorite)
        assertEquals(1, repository.observeAlbums().first().size)
    }

    @Test
    fun `clears the favorite mark`() = runTest {
        val repository = FakeAlbumRepository(listOf(album(1, isFavorite = true)))

        SetFavorite(repository)(1, false)

        val stored = repository.observeAlbums().first().single()
        assertFalse(stored.isFavorite)
    }
}
