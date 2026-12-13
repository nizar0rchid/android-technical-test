package fr.leboncoin.feature.albums

import app.cash.turbine.test
import fr.leboncoin.core.analytics.AnalyticsEvent
import fr.leboncoin.core.analytics.AnalyticsScreen
import fr.leboncoin.core.analytics.AnalyticsTracker
import fr.leboncoin.core.analytics.NoOpAnalyticsTracker
import fr.leboncoin.domain.model.RefreshResult
import fr.leboncoin.domain.usecase.ObserveAlbums
import fr.leboncoin.domain.usecase.RefreshAlbums
import fr.leboncoin.domain.usecase.SetFavorite
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class AlbumsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `starts in loading before the first load completes`() = runTest {
        val viewModel = viewModel(FakeAlbumRepository())

        assertEquals(AlbumsUiState.Loading, viewModel.uiState.value)
    }

    @Test
    fun `shows content after a successful refresh`() = runTest {
        val albums = listOf(album(1), album(2))
        val viewModel = viewModel(FakeAlbumRepository(albums))

        viewModel.uiState.test {
            assertEquals(AlbumsUiState.Loading, awaitItem())
            assertEquals(AlbumsUiState.Content(albums), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `shows empty when the catalog is legitimately empty`() = runTest {
        val viewModel = viewModel(FakeAlbumRepository())

        viewModel.uiState.test {
            assertEquals(AlbumsUiState.Loading, awaitItem())
            assertEquals(AlbumsUiState.Empty(), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `shows error when the first refresh fails`() = runTest {
        val repository = FakeAlbumRepository().apply {
            refreshResult = RefreshResult.Failure
        }

        val viewModel = viewModel(repository)

        viewModel.uiState.test {
            assertEquals(AlbumsUiState.Loading, awaitItem())
            assertEquals(AlbumsUiState.Error, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `marks cached content stale when a refresh fails`() = runTest {
        val albums = listOf(album(1))
        val repository = FakeAlbumRepository(albums).apply {
            refreshResult = RefreshResult.Failure
        }

        val viewModel = viewModel(repository)
        advanceUntilIdle()

        viewModel.uiState.test {
            assertEquals(AlbumsUiState.Loading, awaitItem())
            assertEquals(
                AlbumsUiState.Content(albums, isStale = true),
                awaitItem(),
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `marks cached content refreshing while a refresh is in flight`() = runTest {
        val albums = listOf(album(1))
        val gate = CompletableDeferred<Unit>()
        val repository = FakeAlbumRepository(albums).apply {
            refreshGate = gate
        }

        val viewModel = viewModel(repository)

        viewModel.uiState.test {
            assertEquals(AlbumsUiState.Loading, awaitItem())
            assertEquals(
                AlbumsUiState.Content(albums, isRefreshing = true),
                awaitItem(),
            )

            gate.complete(Unit)
            assertEquals(AlbumsUiState.Content(albums), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `keeps cached content stale while retrying after a failed refresh`() = runTest {
        val albums = listOf(album(1))
        val repository = FakeAlbumRepository(albums).apply {
            refreshResult = RefreshResult.Failure
        }
        val viewModel = viewModel(repository)
        advanceUntilIdle()

        viewModel.uiState.test {
            assertEquals(AlbumsUiState.Loading, awaitItem())
            assertEquals(
                AlbumsUiState.Content(albums, isStale = true),
                awaitItem(),
            )

            val gate = CompletableDeferred<Unit>()
            repository.refreshGate = gate
            repository.refreshResult = RefreshResult.Success
            viewModel.refresh()

            assertEquals(
                AlbumsUiState.Content(
                    albums = albums,
                    isRefreshing = true,
                    isStale = true,
                ),
                awaitItem(),
            )

            gate.complete(Unit)
            assertEquals(AlbumsUiState.Content(albums), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `empty catalog can be refreshed without becoming loading`() = runTest {
        val repository = FakeAlbumRepository()
        val viewModel = viewModel(repository)
        advanceUntilIdle()

        viewModel.uiState.test {
            assertEquals(AlbumsUiState.Loading, awaitItem())
            assertEquals(AlbumsUiState.Empty(), awaitItem())

            val gate = CompletableDeferred<Unit>()
            repository.refreshGate = gate
            viewModel.refresh()

            assertEquals(
                AlbumsUiState.Empty(isRefreshing = true),
                awaitItem(),
            )

            gate.complete(Unit)
            assertEquals(AlbumsUiState.Empty(), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `retry recovers from error`() = runTest {
        val loaded = listOf(album(1))
        val repository = FakeAlbumRepository().apply {
            refreshResult = RefreshResult.Failure
        }
        val viewModel = viewModel(repository)
        val gate = CompletableDeferred<Unit>()

        viewModel.uiState.test {
            assertEquals(AlbumsUiState.Loading, awaitItem())
            assertEquals(AlbumsUiState.Error, awaitItem())

            repository.refreshGate = gate
            repository.refreshResult = RefreshResult.Success
            repository.albumsAfterSuccessfulRefresh = loaded
            viewModel.refresh()

            assertEquals(AlbumsUiState.Loading, awaitItem())
            gate.complete(Unit)
            assertEquals(AlbumsUiState.Content(loaded), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `refresh runs once across re-subscription`() = runTest {
        val repository = FakeAlbumRepository(listOf(album(1)))
        val viewModel = viewModel(repository)

        viewModel.uiState.test {
            awaitItem()
            cancelAndIgnoreRemainingEvents()
        }
        advanceUntilIdle()
        assertEquals(1, repository.refreshCount)

        viewModel.uiState.test {
            awaitItem()
            cancelAndIgnoreRemainingEvents()
        }
        advanceUntilIdle()
        assertEquals(1, repository.refreshCount)
    }

    @Test
    fun `favorite toggle writes through the repository and updates the list`() = runTest {
        val album = album(1)
        val repository = FakeAlbumRepository(listOf(album))
        val viewModel = viewModel(repository)

        viewModel.uiState.test {
            assertEquals(AlbumsUiState.Loading, awaitItem())
            assertEquals(AlbumsUiState.Content(listOf(album)), awaitItem())

            viewModel.setFavorite(album.id, true)

            assertEquals(
                AlbumsUiState.Content(listOf(album.copy(isFavorite = true))),
                awaitItem(),
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `favorite write failure keeps the list unchanged and exposes an error`() = runTest {
        val album = album(1)
        val repository = FakeAlbumRepository(listOf(album)).apply {
            favoriteWriteError = IOException("database unavailable")
        }
        val viewModel = viewModel(repository)

        viewModel.uiState.test {
            assertEquals(AlbumsUiState.Loading, awaitItem())
            assertEquals(AlbumsUiState.Content(listOf(album)), awaitItem())

            viewModel.setFavorite(album.id, true)

            assertEquals(
                AlbumsUiState.Content(listOf(album), favoriteError = true),
                awaitItem(),
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `dismissing the favorite error keeps the persisted favorite state`() = runTest {
        val album = album(1)
        val repository = FakeAlbumRepository(listOf(album)).apply {
            favoriteWriteError = IOException("database unavailable")
        }
        val viewModel = viewModel(repository)

        viewModel.uiState.test {
            assertEquals(AlbumsUiState.Loading, awaitItem())
            assertEquals(AlbumsUiState.Content(listOf(album)), awaitItem())

            viewModel.setFavorite(album.id, true)
            assertEquals(
                AlbumsUiState.Content(listOf(album), favoriteError = true),
                awaitItem(),
            )

            viewModel.dismissFavoriteError()

            assertEquals(AlbumsUiState.Content(listOf(album)), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `repeated favorite writes converge on the persisted state`() = runTest {
        val album = album(1)
        val repository = FakeAlbumRepository(listOf(album))
        val viewModel = viewModel(repository)

        viewModel.uiState.test {
            assertEquals(AlbumsUiState.Loading, awaitItem())
            assertEquals(AlbumsUiState.Content(listOf(album)), awaitItem())

            viewModel.setFavorite(album.id, true)
            assertEquals(
                AlbumsUiState.Content(listOf(album.copy(isFavorite = true))),
                awaitItem(),
            )

            viewModel.setFavorite(album.id, true)
            advanceUntilIdle()

            assertEquals(
                AlbumsUiState.Content(listOf(album.copy(isFavorite = true))),
                viewModel.uiState.value,
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `tracks the album list screen view on creation`() = runTest {
        val tracker = FakeAnalyticsTracker()
        viewModel(FakeAlbumRepository(listOf(album(1))), tracker)

        assertEquals(
            listOf(AnalyticsEvent.ScreenView(AnalyticsScreen.ALBUM_LIST)),
            tracker.events,
        )
    }

    @Test
    fun `tracks album selection`() = runTest {
        val tracker = FakeAnalyticsTracker()
        val viewModel = viewModel(FakeAlbumRepository(listOf(album(1))), tracker)

        viewModel.onAlbumSelected(1)

        assertEquals(
            AnalyticsEvent.AlbumSelected(albumId = 1),
            tracker.events.last(),
        )
    }

    @Test
    fun `tracks a successful favorite toggle`() = runTest {
        val album = album(1)
        val tracker = FakeAnalyticsTracker()
        val viewModel = viewModel(FakeAlbumRepository(listOf(album)), tracker)
        advanceUntilIdle()

        viewModel.setFavorite(album.id, isFavorite = true)
        advanceUntilIdle()

        assertEquals(
            listOf(
                AnalyticsEvent.ScreenView(AnalyticsScreen.ALBUM_LIST),
                AnalyticsEvent.FavoriteToggled(albumId = album.id, isFavorite = true),
            ),
            tracker.events,
        )
    }

    @Test
    fun `does not track a failed favorite toggle as a successful toggle`() = runTest {
        val album = album(1)
        val repository = FakeAlbumRepository(listOf(album)).apply {
            favoriteWriteError = IOException("database unavailable")
        }
        val tracker = FakeAnalyticsTracker()
        val viewModel = viewModel(repository, tracker)
        advanceUntilIdle()

        viewModel.setFavorite(album.id, isFavorite = true)
        advanceUntilIdle()

        assertEquals(
            listOf(AnalyticsEvent.ScreenView(AnalyticsScreen.ALBUM_LIST)),
            tracker.events,
        )
    }

    private fun viewModel(
        repository: FakeAlbumRepository,
        analyticsTracker: AnalyticsTracker = NoOpAnalyticsTracker,
    ): AlbumsViewModel =
        AlbumsViewModel(
            observeAlbums = ObserveAlbums(repository),
            refreshAlbums = RefreshAlbums(repository),
            setFavoriteUseCase = SetFavorite(repository),
            analyticsTracker = analyticsTracker,
        )
}
