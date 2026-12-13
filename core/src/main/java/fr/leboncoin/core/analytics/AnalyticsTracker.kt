package fr.leboncoin.core.analytics

/**
 * Cross-cutting analytics port.
 *
 * Implementations must not persist events and must not retain an Activity
 * (or any other Android UI context) for the lifetime of the tracker.
 * The app module provides the production implementation; tests fake it.
 */
interface AnalyticsTracker {

    fun track(event: AnalyticsEvent)
}

/** No-op tracker used as a safe default and in previews/tests that do not assert events. */
object NoOpAnalyticsTracker : AnalyticsTracker {

    override fun track(event: AnalyticsEvent) = Unit
}

sealed interface AnalyticsEvent {

    /** A screen became visible. [albumId] is set for album-scoped screens such as detail. */
    data class ScreenView(
        val screen: AnalyticsScreen,
        val albumId: Int? = null,
    ) : AnalyticsEvent

    /** The user selected an album in the list. */
    data class AlbumSelected(
        val albumId: Int,
    ) : AnalyticsEvent

    /** A favorite toggle was persisted successfully. Failed writes are not tracked as toggles. */
    data class FavoriteToggled(
        val albumId: Int,
        val isFavorite: Boolean,
    ) : AnalyticsEvent
}

enum class AnalyticsScreen {
    ALBUM_LIST,
    ALBUM_DETAIL,
}
