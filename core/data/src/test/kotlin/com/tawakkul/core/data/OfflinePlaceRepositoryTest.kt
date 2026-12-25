package com.tawakkul.core.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.tawakkul.core.datastore.PlaceDataSource
import com.tawakkul.core.prayertimes.Coordinates
import com.tawakkul.core.prayertimes.Place
import com.tawakkul.core.testing.Cities
import com.tawakkul.core.testing.FakeCityRepository
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class OfflinePlaceRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private var here: Coordinates? = null
    private var whileSearching: suspend () -> Unit = {}

    @Test
    fun staysEmptyWhenThePhoneCannotBeFound() = runTest {
        val places = places()

        assertFalse(places.locate())
        places.followThePhone()

        assertNull(places.place.first())
    }

    @Test
    fun neverLooksForThePhoneBeforeThePersonAsks() = runTest {
        val places = places()
        here = Amman

        places.followThePhone()

        assertNull(places.place.first())
    }

    @Test
    fun locatingNamesTheNearestCity() = runTest {
        val places = places()
        here = Amman

        assertTrue(places.locate())

        assertEquals(Place(Cities.Amman, Amman, chosenByHand = false), places.place.first())
    }

    @Test
    fun timesFollowATraveller() = runTest {
        val places = places()
        here = Amman
        places.locate()
        here = Coordinates(25.2, 55.3)

        places.followThePhone()

        assertEquals(Cities.Dubai, places.place.first()?.city)
    }

    @Test
    fun aShortWalkChangesNothing() = runTest {
        val places = places()
        here = Amman
        places.locate()
        here = Coordinates(31.96, 35.93)

        places.followThePhone()

        assertEquals(Amman, places.place.first()?.coordinates)
    }

    @Test
    fun aCityChosenByHandStaysUntilLocationIsAskedAgain() = runTest {
        val places = places()
        here = Amman
        places.choose(Cities.Riyadh)

        places.followThePhone()
        assertEquals(Place(Cities.Riyadh, Cities.Riyadh.coordinates, chosenByHand = true), places.place.first())

        places.locate()
        assertEquals(Cities.Amman, places.place.first()?.city)
    }

    @Test
    fun aCityChosenWhileSearchingStays() = runTest {
        val places = places()
        here = Amman
        whileSearching = { places.choose(Cities.Riyadh) }

        assertTrue(places.locate())

        assertEquals(Cities.Riyadh, places.place.first()?.city)
    }

    private fun TestScope.places() = OfflinePlaceRepository(
        PlaceDataSource(
            PreferenceDataStoreFactory.create(scope = backgroundScope) {
                File(folder.root, "place.preferences_pb")
            },
        ),
        FakeCityRepository(),
        locator = {
            whileSearching()
            here
        },
    )

    private companion object {
        val Amman = Coordinates(31.95, 35.91)
    }
}
