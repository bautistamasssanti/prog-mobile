package com.example.motorsportstats

import com.example.motorsportstats.data.f1.circuit.Location
import com.example.motorsportstats.functions.getFlagCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FlagCodeTest {
    private fun code(country: String, locality: String = "") = getFlagCode(Location(country = country, locality = locality))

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

    @Test fun `races in the USA have the flag of the state`() {
        val expected = mapOf(
            "Austin" to "us-tx", "California" to "us-ca", "Dallas" to "us-tx", "Detroit" to "us-mi", "Florida" to "us-fl",
            "Indianapolis" to "us-in", "Las Vegas" to "us-nv", "Miami" to "us-fl", "Nevada" to "us-nv",
            "New York State" to "us-ny", "Phoenix" to "us-az",
        )
        assertEquals(expected, expected.mapValues { code("USA", it.key) })
        assertEquals("us", code("USA", "Somewhere new"))
    }

    @Test fun `an unknown country has no flag`() {
        assertNull(code(""))
        assertNull(code("Atlantis"))
    }
}
