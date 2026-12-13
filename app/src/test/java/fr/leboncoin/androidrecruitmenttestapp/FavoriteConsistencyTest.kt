package fr.leboncoin.androidrecruitmenttestapp

import androidx.lifecycle.SavedStateHandle
import fr.leboncoin.core.analytics.NoOpAnalyticsTracker
import fr.leboncoin.domain.model.Album
import fr.leboncoin.domain.usecase.GetAlbum
import fr.leboncoin.domain.usecase.ObserveAlbums
import fr.leboncoin.domain.usecase.RefreshAlbums
import fr.leboncoin.domain.usecase.SetFavorite
import fr.leboncoin.feature.albums.AlbumsUiState
import fr.leboncoin.feature.albums.AlbumsViewModel
import fr.leboncoin.feature.detail.DetailUiState
import fr.leboncoin.feature.detail.DetailViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FavoriteConsistencyTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `favorite changes from either screen converge on the shared persisted state`() = runTest {
        val album = album(1)
        val repository = FakeAlbumRepository(listOf(album))
        val albumsViewModel = AlbumsViewModel(
            observeAlbums = ObserveAlbums(repository),
            refreshAlbums = RefreshAlbums(repository),
            setFavoriteUseCase = SetFavorite(repository),
            analyticsTracker = NoOpAnalyticsTracker,
        )
        val detailViewModel = DetailViewModel(
            savedStateHandle = SavedStateHandle(
                mapOf(DetailViewModel.ALBUM_ID_ARGUMENT to album.id),
            ),
            getAlbum = GetAlbum(repository),
            setFavoriteUseCase = SetFavorite(repository),
            analyticsTracker = NoOpAnalyticsTracker,
        )

        backgroundScope.launch { albumsViewModel.uiState.collect { } }
        backgroundScope.launch { detailViewModel.uiState.collect { } }
        advanceUntilIdle()

        assertEquals(
            AlbumsUiState.Content(listOf(album)),
            albumsViewModel.uiState.value,
        )
        assertEquals(
            DetailUiState.Content(album),
            detailViewModel.uiState.value,
        )

        albumsViewModel.setFavorite(album.id, true)
        advanceUntilIdle()

        assertEquals(
            AlbumsUiState.Content(listOf(album.copy(isFavorite = true))),
            albumsViewModel.uiState.value,
        )
        assertEquals(
            DetailUiState.Content(album.copy(isFavorite = true)),
            detailViewModel.uiState.value,
        )

        detailViewModel.setFavorite(false)
        advanceUntilIdle()

        assertEquals(
            AlbumsUiState.Content(listOf(album)),
            albumsViewModel.uiState.value,
        )
        assertEquals(
            DetailUiState.Content(album),
            detailViewModel.uiState.value,
        )
    }

    private fun album(
        id: Int,
        isFavorite: Boolean = false,
    ) = Album(
        id = id,
        albumGroupingId = (id + 99) / 100,
        title = "Album $id",
        url = "https://example.com/albums/$id.jpg",
        thumbnailUrl = "https://example.com/albums/$id-thumbnail.jpg",
        isFavorite = isFavorite,
    )
}
