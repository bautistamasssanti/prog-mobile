package com.example.motorsportstats.functions

import java.net.URLDecoder

/** Only the Wikipedia pages whose picture is not a logo, or can't be seen. Several teams share a page. */
private val logoFiles = mapOf(
    "Alfa Romeo in Formula One" to "Alfa Romeo F1 Team Stake Logo.svg",
    "Alpine F1 Team" to "Alpine F1 Team Logo.svg",
    "Alta Car and Engineering Company" to "Alta badge.jpg",
    "Apollon (Formula One)" to "Apollon logo.gif",
    "ATS Wheels" to "Ats logo 2009.svg",
    "BMW" to "BMW 1963-1997 Logo.svg",
    "BMW in Formula One" to "BMW Sauber F1 Team logo.png",
    "Brawn GP" to "Brawn GP logo.svg",
    "Caterham F1" to "Caterham F1 Team logo (2014).svg",
    "Dallara" to "Dallara logo.svg",
    "Ferguson Research" to "Ferguson and Coventry Climax badges on the former's P99 Grand Prix car.jpg",
    "Gordini" to "Gordini Logo.svg",
    "Maserati" to "Maserati logo 2.svg",
    "Minardi" to "MinardiF1 logo ico.gif",
    "Scarab (constructor)" to "Scarab badge.jpg",
    "Scuderia Lancia" to "Lancia Corse HF - 2024 logo.png",
    "Team Lotus" to "Logo Team Lotus T128.jpg",
    "Team Penske" to "Team Penske logo.svg",
    "Theodore Racing" to "Theodore logo.png",
    "Toleman" to "Toleman badge, Race Retro Stoneleigh 2018.jpg",
    // Not free: Wikipedia has them as fair use. Check them before publishing the app.
    "Jordan Grand Prix" to "Jordan Grand Prix logo.png",
    "Scuderia Toro Rosso" to "Scuderia Toro Rosso logo.svg",
    "Racing Point Force India" to "Racing Point Force India logo.jpg",
    "Matra" to "Matra logo.gif",
    "Spyker F1" to "Spyker F1 Team logo.png",
    "Leyton House Racing" to "Leyton house logo.png",
    "Pacific Racing" to "Pacific Racing logo.png",
)

/** These pages only have a photo. */
private val pagesWithoutLogo = setOf(
    "Adams (constructor)", "Aston Butterworth", "Automobiles Martini", "Derrington-Francis", "Écurie Nationale Belge",
    "Eddie Kuzma", "Edgar Elder", "Emil Diedt", "English Racing Automobiles", "EuroBrun",
    "Gordon Schroeder", "JBW", "Kauhsen", "LEC Refrigeration Racing", "Merzario",
    "Meskowski", "Modena (racing team)", "Porsche in motorsport", "Rebaque", "Russ Snowberger",
    "Spirit Racing", "Wayne Ewing", "Wetteroth",
)

/** Null if the picture of the page is fine, and empty if there is no logo. */
fun getTeamLogo(page: String): String? {
    val title = URLDecoder.decode(page, "UTF-8").replace('_', ' ')
    if (title in pagesWithoutLogo) return ""
    return logoFiles[title]?.let { "https://en.wikipedia.org/wiki/Special:FilePath/${it.replace(' ', '_')}?width=500" }
}

/** Says who made the picture and its license. */
fun getFilePage(imageUrl: String): String {
    val path = imageUrl.substringBefore("?")
    val file = if ("/thumb/" in path) path.substringBeforeLast("/") else path // the last part is the size
    return "https://en.wikipedia.org/wiki/File:${file.substringAfterLast("/")}"
}
