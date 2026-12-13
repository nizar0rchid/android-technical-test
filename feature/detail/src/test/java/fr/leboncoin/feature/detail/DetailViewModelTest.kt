package fr.leboncoin.feature.detail

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import fr.leboncoin.domain.usecase.GetAlbum
import fr.leboncoin.domain.usecase.SetFavorite
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class DetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `starts in loading before the album is observed`() = runTest {
        val repository = FakeAlbumRepository(listOf(album(7)))

        val viewModel = viewModel(repository, albumId = 7)

        assertEquals(DetailUiState.Loading, viewModel.uiState.value)
    }

    @Test
    fun `shows the cached album`() = runTest {
        val album = album(7)
        val repository = FakeAlbumRepository(listOf(album))

        val viewModel = viewModel(repository, albumId = 7)

        viewModel.uiState.test {
            assertEquals(DetailUiState.Loading, awaitItem())
            assertEquals(DetailUiState.Content(album), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `shows not found when the album is absent`() = runTest {
        val viewModel = viewModel(FakeAlbumRepository(), albumId = 7)

        viewModel.uiState.test {
            assertEquals(DetailUiState.Loading, awaitItem())
            assertEquals(DetailUiState.NotFound, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `shows not found when the saved state has no album id`() = runTest {
        val repository = FakeAlbumRepository(listOf(album(7)))

        val viewModel = viewModel(repository, albumId = null)

        viewModel.uiState.test {
            assertEquals(DetailUiState.Loading, awaitItem())
            assertEquals(DetailUiState.NotFound, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `favorite toggle writes through the repository and updates the album`() = runTest {
        val album = album(7)
        val repository = FakeAlbumRepository(listOf(album))
        val viewModel = viewModel(repository, albumId = 7)

        viewModel.uiState.test {
            assertEquals(DetailUiState.Loading, awaitItem())
            assertEquals(DetailUiState.Content(album), awaitItem())

            viewModel.setFavorite(true)

            assertEquals(
                DetailUiState.Content(album.copy(isFavorite = true)),
                awaitItem(),
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `favorite write failure keeps the album unchanged and exposes an error`() = runTest {
        val album = album(7)
        val repository = FakeAlbumRepository(listOf(album)).apply {
            favoriteWriteError = IOException("database unavailable")
        }
        val viewModel = viewModel(repository, albumId = 7)

        viewModel.uiState.test {
            assertEquals(DetailUiState.Loading, awaitItem())
            assertEquals(DetailUiState.Content(album), awaitItem())

            viewModel.setFavorite(true)

            assertEquals(
                DetailUiState.Content(album, favoriteError = true),
                awaitItem(),
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `dismissing the favorite error keeps the persisted favorite state`() = runTest {
        val album = album(7)
        val repository = FakeAlbumRepository(listOf(album)).apply {
            favoriteWriteError = IOException("database unavailable")
        }
        val viewModel = viewModel(repository, albumId = 7)

        viewModel.uiState.test {
            assertEquals(DetailUiState.Loading, awaitItem())
            assertEquals(DetailUiState.Content(album), awaitItem())

            viewModel.setFavorite(true)
            assertEquals(
                DetailUiState.Content(album, favoriteError = true),
                awaitItem(),
            )

            viewModel.dismissFavoriteError()

            assertEquals(DetailUiState.Content(album), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `repeated favorite writes converge on the persisted state`() = runTest {
        val album = album(7)
        val repository = FakeAlbumRepository(listOf(album))
        val viewModel = viewModel(repository, albumId = 7)

        viewModel.uiState.test {
            assertEquals(DetailUiState.Loading, awaitItem())
            assertEquals(DetailUiState.Content(album), awaitItem())

            viewModel.setFavorite(true)
            assertEquals(
                DetailUiState.Content(album.copy(isFavorite = true)),
                awaitItem(),
            )

            viewModel.setFavorite(true)
            advanceUntilIdle()

            assertEquals(
                DetailUiState.Content(album.copy(isFavorite = true)),
                viewModel.uiState.value,
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    private fun viewModel(
        repository: FakeAlbumRepository,
        albumId: Int?,
    ): DetailViewModel = DetailViewModel(
        savedStateHandle = if (albumId == null) {
            SavedStateHandle()
        } else {
            SavedStateHandle(mapOf(DetailViewModel.ALBUM_ID_ARGUMENT to albumId))
        },
        getAlbum = GetAlbum(repository),
        setFavoriteUseCase = SetFavorite(repository),
    )
}
