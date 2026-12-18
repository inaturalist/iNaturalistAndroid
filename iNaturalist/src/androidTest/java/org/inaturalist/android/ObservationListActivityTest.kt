package org.inaturalist.android

import android.content.Intent
import android.database.Cursor
import android.widget.GridView
import android.widget.ListView
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertTrue
import org.junit.Test

class ObservationListActivityTest {

    @Test
    fun separateListAndGridCursorsRefreshSafelyAndCloseOnDestroy() {
        val targetContext = InstrumentationRegistry.getInstrumentation().targetContext
        val app = targetContext.applicationContext as INaturalistApp
        app.setShownOnboarding(true)

        val intent = Intent(targetContext, ObservationListActivity::class.java).apply {
            data = Observation.CONTENT_URI
        }

        var refreshedListCursor: Cursor? = null
        var refreshedGridCursor: Cursor? = null

        ActivityScenario.launch<ObservationListActivity>(intent).use { scenario ->
            scenario.onActivity { activity ->
                val listView = activity.findViewById<ListView>(R.id.list)
                val gridView = activity.findViewById<GridView>(R.id.grid)
                assertNotNull(listView)
                assertNotNull(gridView)

                val listAdapter = listView.adapter as? ObservationCursorAdapter
                val gridAdapter = gridView.adapter as? ObservationCursorAdapter
                assertNotNull("List adapter should be attached", listAdapter)
                assertNotNull("Grid adapter should be attached", gridAdapter)

                val initialListCursor = listAdapter!!.cursor
                val initialGridCursor = gridAdapter!!.cursor
                assertNotNull(initialListCursor)
                assertNotNull(initialGridCursor)
                assertNotSame(
                    "List and grid adapters must own independent cursors",
                    initialListCursor,
                    initialGridCursor
                )
                assertFalse(initialListCursor.isClosed)
                assertFalse(initialGridCursor.isClosed)

                listAdapter.refreshCursor()
                gridAdapter.refreshCursor()

                assertTrue(
                    "Refreshing list adapter must close its previous cursor",
                    initialListCursor.isClosed
                )
                assertTrue(
                    "Refreshing grid adapter must close its previous cursor",
                    initialGridCursor.isClosed
                )

                refreshedListCursor = listAdapter.cursor
                refreshedGridCursor = gridAdapter.cursor
                assertNotNull(refreshedListCursor)
                assertNotNull(refreshedGridCursor)
                assertFalse(refreshedListCursor!!.isClosed)
                assertFalse(refreshedGridCursor!!.isClosed)
            }
        }

        assertTrue(
            "Destroying ObservationListActivity must close the list adapter cursor",
            refreshedListCursor!!.isClosed
        )
        assertTrue(
            "Destroying ObservationListActivity must close the grid adapter cursor",
            refreshedGridCursor!!.isClosed
        )
    }
}
