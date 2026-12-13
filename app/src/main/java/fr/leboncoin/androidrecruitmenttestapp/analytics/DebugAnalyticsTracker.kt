package fr.leboncoin.androidrecruitmenttestapp.analytics

import android.util.Log
import fr.leboncoin.androidrecruitmenttestapp.BuildConfig
import fr.leboncoin.core.analytics.AnalyticsEvent
import fr.leboncoin.core.analytics.AnalyticsTracker

/**
 * Debug-only analytics implementation.
 *
 * Holds no Activity or Context, persists nothing, and stays silent unless
 * [enabled] (the debug build by default). A real provider binding replaces
 * this class behind the same [AnalyticsTracker] seam without touching callers.
 */
class DebugAnalyticsTracker(
    private val enabled: Boolean = BuildConfig.DEBUG,
    private val logMessage: (tag: String, message: String) -> Unit = { tag, message ->
        Log.d(tag, message)
    },
) : AnalyticsTracker {

    override fun track(event: AnalyticsEvent) {
        if (!enabled) return
        logMessage(TAG, event.toLogMessage())
    }

    companion object {
        const val TAG = "Analytics"
    }
}

private fun AnalyticsEvent.toLogMessage(): String = when (this) {
    is AnalyticsEvent.ScreenView ->
        "screen_view screen=${screen.name} albumId=$albumId"

    is AnalyticsEvent.AlbumSelected ->
        "album_selected albumId=$albumId"

    is AnalyticsEvent.FavoriteToggled ->
        "favorite_toggled albumId=$albumId isFavorite=$isFavorite"
}
