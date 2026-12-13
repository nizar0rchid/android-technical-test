package fr.leboncoin.domain.usecase

import fr.leboncoin.domain.FakeAlbumRepository
import fr.leboncoin.domain.model.RefreshResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class RefreshAlbumsTest {

    @Test
    fun `returns success when the repository refresh succeeds`() = runTest {
        val repository = FakeAlbumRepository()
        repository.refreshResult = RefreshResult.Success

        val result = RefreshAlbums(repository)()

        assertEquals(RefreshResult.Success, result)
        assertEquals(1, repository.refreshCount)
    }

    @Test
    fun `returns failure when the repository refresh fails`() = runTest {
        val repository = FakeAlbumRepository()
        repository.refreshResult = RefreshResult.Failure

        val result = RefreshAlbums(repository)()

        assertEquals(RefreshResult.Failure, result)
        assertEquals(1, repository.refreshCount)
    }
}
