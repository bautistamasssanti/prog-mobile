package com.example.motorsportstats.functions

import com.example.motorsportstats.data.f1.weekend.RaceWeekend
import java.util.Locale

private const val FLAGS = "https://flagcdn.com/w640/"

// The names that the F1 API writes in its own way. Turkey is here because some devices call it Türkiye
private val countryCodes = Locale.getISOCountries()
    .associateBy { Locale("", it).getDisplayCountry(Locale.ENGLISH) } +
    mapOf("UK" to "gb", "USA" to "us", "UAE" to "ae", "Korea" to "kr", "Turkey" to "tr")

// Races named after a city or a region, not after the country
private val regionFlags = mapOf(
    // flagcdn.com only has regions of the USA and the UK
    "Barcelona" to "https://upload.wikimedia.org/wikipedia/commons/thumb/c/ce/Flag_of_Catalonia.svg/960px-Flag_of_Catalonia.svg.png",
    "Caesars Palace" to "${FLAGS}us-nv.png",
    "Dallas" to "${FLAGS}us-tx.png",
    "Detroit" to "${FLAGS}us-mi.png",
    "Indianapolis" to "${FLAGS}us-in.png",
    "Las Vegas" to "${FLAGS}us-nv.png",
    "Miami" to "${FLAGS}us-fl.png",
)

/** The flag of the region if the race is named after it, like Miami, or the flag of the country. */
fun getFlagUrl(race: RaceWeekend): String? =
    regionFlags.entries.firstOrNull { race.raceName.startsWith(it.key) }?.value
        ?: countryCodes[race.Circuit.Location.country]?.let { "$FLAGS${it.lowercase(Locale.ROOT)}.png" }
