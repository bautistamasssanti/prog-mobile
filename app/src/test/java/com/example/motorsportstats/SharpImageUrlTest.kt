package com.example.motorsportstats

import com.example.motorsportstats.functions.getSharpImageUrl
import org.junit.Assert.assertEquals
import org.junit.Test

class SharpImageUrlTest {
    @Test fun `asks for the wikipedia thumbnail at 960 px`() = assertEquals(
        "https://upload.wikimedia.org/wikipedia/commons/thumb/3/36/Monaco.svg/960px-Monaco.svg.png?utm_source=x",
        getSharpImageUrl("https://upload.wikimedia.org/wikipedia/commons/thumb/3/36/Monaco.svg/330px-Monaco.svg.png?utm_source=x")
    )

    @Test fun `leaves any other address as it is`() {
        val original = "https://upload.wikimedia.org/wikipedia/commons/3/36/Monaco_100px-map.png"
        assertEquals(original, getSharpImageUrl(original))
        assertEquals("", getSharpImageUrl(""))
    }
}
