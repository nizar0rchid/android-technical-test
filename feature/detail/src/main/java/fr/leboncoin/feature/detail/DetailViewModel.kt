package fr.leboncoin.feature.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.leboncoin.core.analytics.AnalyticsEvent
import fr.leboncoin.core.analytics.AnalyticsScreen
import fr.leboncoin.core.analytics.AnalyticsTracker
import fr.leboncoin.domain.usecase.GetAlbum
import fr.leboncoin.domain.usecase.SetFavorite
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    getAlbum: GetAlbum,
    private val setFavoriteUseCase: SetFavorite,
    private val analyticsTracker: AnalyticsTracker,
) : ViewModel() {

    private val albumId = savedStateHandle.get<Int>(ALBUM_ID_ARGUMENT)
    private val favoriteError = MutableStateFlow(false)

    private val album = albumId?.let { id -> getAlbum(id) } ?: flowOf(null)

    init {
        // Only a well-formed detail destination counts as a detail screen view;
        // a missing album id (NotFound without a target) is not tracked.
        albumId?.let { id ->
            analyticsTracker.track(
                AnalyticsEvent.ScreenView(
                    screen = AnalyticsScreen.ALBUM_DETAIL,
                    albumId = id,
                ),
            )
        }
    }

    val uiState: StateFlow<DetailUiState> =
        combine(album, favoriteError) { album, favoriteError ->
            if (album == null) {
                DetailUiState.NotFound
            } else {
                DetailUiState.Content(
                    album = album,
                    favoriteError = favoriteError,
                )
            }
        }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MILLIS),
                initialValue = DetailUiState.Loading,
            )

    fun setFavorite(isFavorite: Boolean) {
        val albumId = albumId ?: return
        viewModelScope.launch {
            try {
                setFavoriteUseCase(albumId, isFavorite)
                favoriteError.value = false
                analyticsTracker.track(
                    AnalyticsEvent.FavoriteToggled(
                        albumId = albumId,
                        isFavorite = isFavorite,
                    ),
                )
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                favoriteError.value = true
            }
        }
    }

    fun dismissFavoriteError() {
        favoriteError.value = false
    }

    companion object {
        const val ALBUM_ID_ARGUMENT = "albumId"
        private const val SUBSCRIPTION_TIMEOUT_MILLIS = 5_000L
    }
}
