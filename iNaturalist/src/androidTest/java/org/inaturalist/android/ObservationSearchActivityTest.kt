package org.inaturalist.android

import android.content.Intent
import android.database.Cursor
import android.widget.EditText
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONArray
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ObservationSearchActivityTest {

    private var hadCredentials = false
    private var previousCredentials: String? = null

    @Before
    fun ensureLoggedOutForOfflineSearchTests() {
        val prefs = (InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as INaturalistApp).prefs
        hadCredentials = prefs.contains("credentials")
        previousCredentials = prefs.getString("credentials", null)
        if (hadCredentials) {
            prefs.edit().remove("credentials").commit()
        }
    }

    @After
    fun restoreCredentials() {
        val prefs = (InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as INaturalistApp).prefs
        if (hadCredentials) {
            prefs.edit().putString("credentials", previousCredentials).commit()
        } else {
            prefs.edit().remove("credentials").commit()
        }
    }

    @Test
    fun destroyClosesOfflineSearchCursor() {
        var offlineCursor: Cursor? = null

        ActivityScenario.launch(ObservationSearchActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                assertNull(
                    "Adapter should not be initialized before the user enters a query",
                    activity.listView.adapter
                )

                val searchInput = activity.supportActionBar
                    ?.customView
                    ?.findViewById<EditText>(R.id.search_text)
                assertNotNull(searchInput)
                searchInput!!.setText("oak")

                val adapter = activity.listView.adapter
                assertTrue(
                    "Logged-out search should use ObservationCursorAdapter",
                    adapter is ObservationCursorAdapter
                )
                offlineCursor = (adapter as ObservationCursorAdapter).cursor
                assertNotNull(offlineCursor)
                assertFalse(
                    "Offline search cursor should be open while activity is active",
                    offlineCursor!!.isClosed
                )
            }
        }

        assertNotNull(offlineCursor)
        assertTrue(
            "Offline search cursor must be closed when ObservationSearchActivity is destroyed",
            offlineCursor!!.isClosed
        )
    }

    @Test
    fun onlineResultsClosePreviousOfflineCursorAndAllowSubsequentOfflineSearch() {
        var firstOfflineCursor: Cursor? = null
        var secondOfflineCursor: Cursor? = null

        ActivityScenario.launch(ObservationSearchActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val searchInput = activity.supportActionBar
                    ?.customView
                    ?.findViewById<EditText>(R.id.search_text)
                assertNotNull(searchInput)
                searchInput!!.setText("oak")

                val firstAdapter = activity.listView.adapter
                assertTrue(firstAdapter is ObservationCursorAdapter)
                firstOfflineCursor = (firstAdapter as ObservationCursorAdapter).cursor
                assertNotNull(firstOfflineCursor)
                assertFalse(firstOfflineCursor!!.isClosed)

                val resultIntent = Intent(INaturalistService.USER_SEARCH_OBSERVATIONS_RESULT).apply {
                    putExtra(INaturalistService.QUERY, "")
                    putExtra(
                        INaturalistService.USER_SEARCH_OBSERVATIONS_RESULT,
                        SerializableJSONArray(JSONArray())
                    )
                }
                LocalBroadcastManager.getInstance(activity).sendBroadcastSync(resultIntent)
            }

            InstrumentationRegistry.getInstrumentation().waitForIdleSync()

            scenario.onActivity { activity ->
                assertTrue(
                    "Switching to online results should replace adapter with UserObservationAdapter",
                    activity.listView.adapter is UserObservationAdapter
                )
                assertTrue(
                    "Switching to online results must close the previous offline cursor",
                    firstOfflineCursor!!.isClosed
                )

                val searchInput = activity.supportActionBar
                    ?.customView
                    ?.findViewById<EditText>(R.id.search_text)
                assertNotNull(searchInput)
                searchInput!!.setText("pine")

                val secondAdapter = activity.listView.adapter
                assertTrue(
                    "Returning to offline search should attach a new ObservationCursorAdapter",
                    secondAdapter is ObservationCursorAdapter
                )
                secondOfflineCursor = (secondAdapter as ObservationCursorAdapter).cursor
                assertNotNull(secondOfflineCursor)
                assertNotSame(firstOfflineCursor, secondOfflineCursor)
                assertFalse(
                    "Subsequent offline search must use a fresh open cursor",
                    secondOfflineCursor!!.isClosed
                )
            }
        }

        assertNotNull(secondOfflineCursor)
        assertTrue(
            "Subsequent offline search cursor must be closed when activity is destroyed",
            secondOfflineCursor!!.isClosed
        )
    }
}
