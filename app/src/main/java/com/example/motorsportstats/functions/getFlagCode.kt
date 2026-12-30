package com.example.motorsportstats.functions

import com.example.motorsportstats.data.f1.circuit.Location
import java.util.Locale

// The names that the F1 API writes in its own way. Turkey is here because some devices call it Türkiye
private val countryCodes = Locale.getISOCountries()
    .associateBy { Locale("", it).getDisplayCountry(Locale.ENGLISH) } +
    mapOf("UK" to "gb", "USA" to "us", "UAE" to "ae", "Korea" to "kr", "Turkey" to "tr")

// The API gives a city or a state, depending on the circuit
private val stateCodes = mapOf(
    "Austin" to "tx",
    "California" to "ca",
    "Dallas" to "tx",
    "Detroit" to "mi",
    "Florida" to "fl",
    "Indianapolis" to "in",
    "Las Vegas" to "nv",
    "Miami" to "fl",
    "Nevada" to "nv",
    "New York State" to "ny",
    "Phoenix" to "az",
)

/** The code of the flag in flagcdn.com: the state in the USA, the country everywhere else. */
fun getFlagCode(location: Location): String? {
    val country = countryCodes[location.country]?.lowercase(Locale.ROOT) ?: return null
    val state = if (country == "us") stateCodes[location.locality] else null
    return if (state == null) country else "$country-$state"
}
