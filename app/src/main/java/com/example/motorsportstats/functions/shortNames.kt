package com.example.motorsportstats.functions

import com.example.motorsportstats.data.f1.Driver

/** The surname by id, with the initial if another one has the same. */
fun Collection<Driver>.shortNames(): Map<String, String> {
    val repeated = distinctBy { it.driverId }.groupingBy { it.familyName }.eachCount().filterValues { it > 1 }
    return associate { it.driverId to if (it.familyName in repeated) "${it.givenName.take(1)}. ${it.familyName}" else it.familyName }
}
