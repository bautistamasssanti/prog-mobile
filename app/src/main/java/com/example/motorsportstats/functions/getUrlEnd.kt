package com.example.motorsportstats.functions

fun getUrlEnd(
    url: String,
): String {
    return url
        .substringBeforeLast("?") // elimina query parameters
        .substringBeforeLast("#") // elimina fragments
        .trimEnd('/')             // elimina slash final en caso de haberlo
        .substringAfterLast("/")  // obtiene el segmento final
}