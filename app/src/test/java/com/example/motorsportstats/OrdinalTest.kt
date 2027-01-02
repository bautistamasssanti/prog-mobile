package com.example.motorsportstats

import com.example.motorsportstats.functions.ordinal
import org.junit.Assert.assertEquals
import org.junit.Test

class OrdinalTest {
    @Test fun `each number has its ending`() =
        assertEquals("1st 2nd 3rd 4th 11th 12th 13th 21st 22nd 23rd", listOf(1, 2, 3, 4, 11, 12, 13, 21, 22, 23).joinToString(" ") { ordinal(it) })
}
