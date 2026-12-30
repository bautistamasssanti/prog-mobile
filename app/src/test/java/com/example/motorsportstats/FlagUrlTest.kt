package com.example.motorsportstats

import com.example.motorsportstats.data.f1.circuit.Circuit
import com.example.motorsportstats.data.f1.circuit.Location
import com.example.motorsportstats.data.f1.weekend.RaceWeekend
import com.example.motorsportstats.functions.getFlagUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FlagUrlTest {
    private fun race(country: String, locality: String = "", name: String = "") =
        RaceWeekend(raceName = name, Circuit = Circuit(Location = Location(country = country, locality = locality)))

    private fun code(country: String, locality: String = "", name: String = "") =
        getFlagUrl(race(country, locality, name))?.removePrefix("https://flagcdn.com/w640/")?.removeSuffix(".png")

    @Test fun `every country that has had a race has its flag`() {
        val expected = mapOf(
            "Argentina" to "ar", "Australia" to "au", "Austria" to "at", "Azerbaijan" to "az", "Bahrain" to "bh",
            "Belgium" to "be", "Brazil" to "br", "Canada" to "ca", "China" to "cn", "France" to "fr", "Germany" to "de",
            "Hungary" to "hu", "India" to "in", "Italy" to "it", "Japan" to "jp", "Korea" to "kr", "Malaysia" to "my",
            "Mexico" to "mx", "Monaco" to "mc", "Morocco" to "ma", "Netherlands" to "nl", "Portugal" to "pt",
            "Qatar" to "qa", "Russia" to "ru", "Saudi Arabia" to "sa", "Singapore" to "sg", "South Africa" to "za",
            "Spain" to "es", "Sweden" to "se", "Switzerland" to "ch", "Turkey" to "tr", "UAE" to "ae", "UK" to "gb", "USA" to "us",
        )
        assertEquals(34, expected.size)
        assertEquals(expected, expected.mapValues { code(it.key) })
    }

    @Test fun `a race named after the country has the flag of the country, wherever it is`() {
        assertEquals("es", code("Spain", "Madrid", "Spanish Grand Prix"))
        assertEquals("es", code("Spain", "Barcelona", "Spanish Grand Prix"))
        assertEquals("us", code("USA", "Austin", "United States Grand Prix"))
        assertEquals("us", code("USA", "California", "United States Grand Prix West"))
    }

    @Test fun `a race named after a city has the flag of its region`() {
        val catalonia = getFlagUrl(race("Spain", "Barcelona", "Barcelona Grand Prix")).orEmpty()
        assertTrue(catalonia, catalonia.endsWith("Flag_of_Catalonia.svg.png"))
        val expected = mapOf(
            "Miami Grand Prix" to "us-fl", "Las Vegas Grand Prix" to "us-nv", "Caesars Palace Grand Prix" to "us-nv",
            "Dallas Grand Prix" to "us-tx", "Detroit Grand Prix" to "us-mi", "Indianapolis 500" to "us-in",
        )
        assertEquals(expected, expected.mapValues { code("USA", name = it.key) })
    }

    @Test fun `an unknown country has no flag`() {
        assertNull(getFlagUrl(race("")))
        assertNull(getFlagUrl(race("Atlantis")))
    }
}
