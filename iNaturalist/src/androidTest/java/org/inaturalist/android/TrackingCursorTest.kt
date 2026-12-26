package org.inaturalist.android

import android.database.Cursor
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackingCursorTest {

    @Test
    fun closeReleasesUnderlyingCursor() {
        val resolver = InstrumentationRegistry.getInstrumentation().targetContext.contentResolver
        val cursor = resolver.query(
            Observation.CONTENT_URI,
            Observation.PROJECTION,
            null,
            null,
            Observation.DEFAULT_SORT_ORDER
        )
        assertNotNull(cursor)
        assertFalse("Fresh cursor should be open", cursor!!.isClosed)

        cursor.close()

        assertTrue(
            "Closing a TrackingCursor must close the underlying SQLiteCursor",
            cursor.isClosed
        )
    }

    @Test
    fun evictionClosesOldestCursorsWhenLimitExceeded() {
        val resolver = InstrumentationRegistry.getInstrumentation().targetContext.contentResolver
        val cursors = mutableListOf<Cursor>()
        try {
            repeat(105) {
                val cursor = resolver.query(
                    Observation.CONTENT_URI,
                    Observation.PROJECTION,
                    null,
                    null,
                    Observation.DEFAULT_SORT_ORDER
                )
                assertNotNull(cursor)
                cursors.add(cursor!!)
            }

            assertTrue(
                "Oldest cursor should be closed when TrackingCursor evicts past its 100-cursor cap",
                cursors.first().isClosed
            )
            assertFalse(
                "Most recently opened cursor must remain open after eviction",
                cursors.last().isClosed
            )
        } finally {
            cursors.forEach { cursor ->
                if (!cursor.isClosed) {
                    cursor.close()
                }
            }
        }
    }
}
