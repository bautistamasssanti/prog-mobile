package com.example.motorsportstats.functions

private val thumbnailWidth = Regex("/\\d+px-")

/** Wikipedia only serves some widths (https://w.wiki/GHai); 960 px is one of them. */
fun getSharpImageUrl(url: String): String = url.replace(thumbnailWidth, "/960px-")
