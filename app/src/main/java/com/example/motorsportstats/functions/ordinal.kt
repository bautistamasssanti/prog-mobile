package com.example.motorsportstats.functions

/** 1st, 2nd, 3rd, 4th, 11th, 21st. */
fun ordinal(number: Int): String = "$number" + when {
    number % 100 in 11..13 -> "th"
    number % 10 == 1 -> "st"
    number % 10 == 2 -> "nd"
    number % 10 == 3 -> "rd"
    else -> "th"
}
