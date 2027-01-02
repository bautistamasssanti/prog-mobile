package com.example.motorsportstats

import androidx.compose.ui.graphics.vector.PathParser
import com.example.motorsportstats.functions.Track
import com.example.motorsportstats.functions.TrackLayout
import com.example.motorsportstats.functions.getTrack
import com.example.motorsportstats.storage.readTracks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class TrackLayoutTest {
    private val tracks = readTracks(File("src/main/assets/tracks.json").readText())

    private fun track(circuit: String, season: Int, round: Int = 1) = getTrack(tracks.getValue(circuit), season, round, "since")!!
    private fun pathOf(circuit: String, number: Int) = tracks.getValue(circuit)[number - 1].path

    @Test fun `each race has the layout of its season`() {
        for ((race, number, years) in listOf(
            Triple("hockenheimring" to 2001, 3, "1992–2001"),
            Triple("hockenheimring" to 2002, 4, "2002–2019"),
            Triple("nurburgring" to 1985, 2, "1984–1985"),
            Triple("monza" to 1961, 2, "1955–1956, 1960–1961"), // with the oval
            Triple("monza" to 1959, 3, "1957–1959, 1962–1971"),
            Triple("kyalami" to 1970, 1, "1967–1985"),
            Triple("las_vegas" to 1982, 1, "1981–1982"),
            Triple("vegas" to 2024, 1, "since 2023"),
            Triple("albert_park" to 2024, 2, "since 2022"),
        )) assertEquals("$race", Track(pathOf(race.first, number), years), track(race.first, race.second))
    }

    @Test fun `bahrain used two in 2020`() {
        assertEquals(Track(pathOf("bahrain", 1), "2004–2009, since 2011"), track("bahrain", 2020, round = 15))
        assertEquals(Track(pathOf("bahrain", 3), "2020"), track("bahrain", 2020, round = 16))
    }

    @Test fun `a season out of the file has the newest one, without years`() {
        assertEquals(Track(pathOf("bahrain", 1), null), track("bahrain", 2050))
        assertEquals(Track(pathOf("hockenheimring", 4), null), track("hockenheimring", 2050))
        assertNull(getTrack(emptyList(), 2024, 1, "since"))
    }

    @Test fun `the file has every layout, and only one for each season`() {
        assertTrue(tracks.size >= 78 && tracks.values.sumOf { it.size } >= 160)
        for ((circuit, layouts) in tracks) {
            val seasons = layouts.filter { it.race == null }.flatMap(TrackLayout::years).flatMap { (first, last) -> first..last }
            assertEquals(circuit, seasons.distinct(), seasons)
        }
    }

    @Test fun `every line can be drawn`() {
        for (layout in tracks.values.flatten()) assertTrue(PathParser().parsePathString(layout.path).toNodes().size > 5)
    }
}
