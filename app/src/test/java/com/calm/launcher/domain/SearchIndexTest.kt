package com.calm.launcher.domain

import com.calm.launcher.domain.usecase.SearchIndex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchIndexTest {
    private val apps = listOf("Chrome", "Google Maps", "WhatsApp", "YouTube", "Messages", "Calculator", "Camera", "Mail")
    private val index = SearchIndex(apps, { it })

    @Test fun exactMatchFirst() = assertEquals("Chrome", index.search("chrome").first())
    @Test fun wordPrefix() = assertEquals("Google Maps", index.search("maps").first())
    @Test fun initialsAbbreviation() = assertEquals("Google Maps", index.search("gm").first())
    @Test fun subsequence() = assertEquals("YouTube", index.search("yt").first())
    @Test fun typoTolerance() = assertEquals("Chrome", index.search("chorme").first())
    @Test fun emptyQueryGivesNothing() = assertTrue(index.search("  ").isEmpty())
    @Test fun noMatchGivesNothing() = assertTrue(index.search("zzzzqq").isEmpty())
    @Test fun diacriticsIgnored() = assertEquals(listOf("Café"), SearchIndex(listOf("Café"), { it }).search("cafe"))

    @Test fun usageBoostBreaksTies() {
        assertEquals("Mail", index.search("m").first())
        assertEquals("Messages", index.search("m", boost = { if (it == "Messages") 40 else 0 }).first())
    }

    @Test fun keywordsMatchSettingsStyleItems() {
        val i = SearchIndex(listOf("Wi-Fi" to "wireless internet", "Sound" to "volume"), { it.first }, { it.second }, extraIsKeywords = true)
        assertEquals("Wi-Fi", i.search("wireless").first().first)
    }
}
