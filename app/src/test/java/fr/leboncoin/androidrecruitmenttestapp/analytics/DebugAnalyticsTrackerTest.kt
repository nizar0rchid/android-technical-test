package fr.leboncoin.androidrecruitmenttestapp.analytics

import fr.leboncoin.core.analytics.AnalyticsEvent
import fr.leboncoin.core.analytics.AnalyticsScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DebugAnalyticsTrackerTest {

    @Test
    fun `logs events when enabled`() {
        val logs = mutableListOf<Pair<String, String>>()
        val tracker = DebugAnalyticsTracker(enabled = true) { tag, message ->
            logs += tag to message
        }

        tracker.track(AnalyticsEvent.ScreenView(AnalyticsScreen.ALBUM_LIST))
        tracker.track(AnalyticsEvent.AlbumSelected(albumId = 7))
        tracker.track(
            AnalyticsEvent.FavoriteToggled(albumId = 7, isFavorite = true),
        )

        assertEquals(
            listOf(
                "screen_view screen=ALBUM_LIST albumId=null",
                "album_selected albumId=7",
                "favorite_toggled albumId=7 isFavorite=true",
            ),
            logs.map { (_, message) -> message },
        )
        assertTrue(logs.all { (tag, _) -> tag == DebugAnalyticsTracker.TAG })
    }

    @Test
    fun `does not log when disabled`() {
        val logs = mutableListOf<Pair<String, String>>()
        val tracker = DebugAnalyticsTracker(enabled = false) { tag, message ->
            logs += tag to message
        }

        tracker.track(AnalyticsEvent.AlbumSelected(albumId = 7))

        assertTrue(logs.isEmpty())
    }
}
