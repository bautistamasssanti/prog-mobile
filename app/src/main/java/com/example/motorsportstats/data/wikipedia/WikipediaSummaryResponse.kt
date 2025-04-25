package com.example.motorsportstats.data.wikipedia

data class WikipediaSummary(
    val type: String,
    val title: String,
    val displaytitle: String,
    val namespace: Namespace,
    val wikibase_item: String,
    val titles: Titles,
    val pageid: Int,
    val thumbnail: Thumbnail?,
    val originalimage: OriginalImage?,
    val lang: String,
    val dir: String,
    val revision: String,
    val tid: String,
    val timestamp: String,
    val description: String,
    val description_source: String,
    val content_urls: ContentUrls,
    val extract: String,
    val extract_html: String
)

data class Namespace(
    val id: Int,
    val text: String
)

data class Titles(
    val canonical: String,
    val normalized: String,
    val display: String
)

data class Thumbnail(
    val source: String,
    val width: Int,
    val height: Int
)

data class OriginalImage(
    val source: String,
    val width: Int,
    val height: Int
)

data class ContentUrls(
    val desktop: Desktop,
    val mobile: Mobile
)

data class Desktop(
    val page: String,
    val revisions: String,
    val edit: String,
    val talk: String
)

data class Mobile(
    val page: String,
    val revisions: String,
    val edit: String,
    val talk: String
)