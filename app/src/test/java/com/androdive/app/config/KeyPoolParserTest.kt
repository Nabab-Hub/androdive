package com.androdive.app.config

import org.junit.Assert.assertEquals
import org.junit.Test

class KeyPoolParserTest {

    private fun parseKeys(raw: String): List<String> =
        raw.split('\n', ',', ';')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()

    @Test
    fun `parses newline comma and semicolon separated keys`() {
        val raw = "key1\n key2 , key3;key1\n\n"
        assertEquals(listOf("key1", "key2", "key3"), parseKeys(raw))
    }

    @Test
    fun `returns empty list when input is blank`() {
        assertEquals(emptyList<String>(), parseKeys("   \n , ; "))
    }
}
