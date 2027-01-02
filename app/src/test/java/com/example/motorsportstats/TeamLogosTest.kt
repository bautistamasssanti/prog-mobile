package com.example.motorsportstats

import com.example.motorsportstats.functions.getFilePage
import com.example.motorsportstats.functions.getTeamLogo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TeamLogosTest {
    @Test fun `a page with another picture has its logo`() {
        assertEquals("https://en.wikipedia.org/wiki/Special:FilePath/Logo_Team_Lotus_T128.jpg?width=500", getTeamLogo("Team_Lotus"))
        assertEquals("https://en.wikipedia.org/wiki/Special:FilePath/Scarab_badge.jpg?width=500", getTeamLogo("Scarab_%28constructor%29"))
    }

    @Test fun `a page with only photos has none`() {
        assertEquals("", getTeamLogo("Porsche_in_motorsport"))
        assertEquals("", getTeamLogo("%C3%89curie_Nationale_Belge"))
        assertEquals("", getTeamLogo("Écurie_Nationale_Belge"))
    }

    @Test fun `any other page keeps its picture`() {
        assertNull(getTeamLogo("Scuderia_Ferrari"))
        assertNull(getTeamLogo(""))
    }

    @Test fun `the page of a file, from any of its addresses`() {
        val page = "https://en.wikipedia.org/wiki/File:Logo.svg"
        assertEquals(page, getFilePage("https://en.wikipedia.org/wiki/Special:FilePath/Logo.svg?width=500"))
        assertEquals(page, getFilePage("https://upload.wikimedia.org/wikipedia/en/thumb/d/df/Logo.svg/330px-Logo.svg.png?utm_source=x"))
        assertEquals(page, getFilePage("https://upload.wikimedia.org/wikipedia/en/d/df/Logo.svg"))
    }
}
