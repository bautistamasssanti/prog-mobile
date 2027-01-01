package com.example.motorsportstats.data.wikipedia

/** Only what the app uses of the answer. */
data class WikipediaSummary(
    val thumbnail: Thumbnail?
)

data class Thumbnail(
    val source: String
)
