package com.orthokey.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EmojiSearchTest {
    @Test
    fun searchableTextIncludesCategoryAndUnicodeNames() {
        val text = EmojiSearch.searchableText("😀", "Smileys")

        assertTrue(text.contains("😀"))
        assertTrue(text.contains("Smileys"))
        assertTrue(text.contains("GRINNING FACE"))
    }

    @Test
    fun searchMatchesUnicodeNamesAndCategoriesIgnoringCase() {
        val categories = listOf(
            "Smileys" to listOf("😀", "🔥"),
            "Food" to listOf("🍕")
        )

        assertEquals(listOf("😀"), EmojiSearch.search(categories, "grinning"))
        assertEquals(listOf("😀", "🔥"), EmojiSearch.search(categories, "SMILEYS"))
        assertEquals(listOf("🍕"), EmojiSearch.search(categories, "food"))
    }

    @Test
    fun searchRequiresEveryQueryToken() {
        val categories = listOf("Smileys" to listOf("😀", "🔥"))

        assertEquals(listOf("🔥"), EmojiSearch.search(categories, "smileys fire"))
        assertEquals(emptyList<String>(), EmojiSearch.search(categories, "smileys pizza"))
    }

    @Test
    fun searchSearchesAllCodePointsInEmojiSequences() {
        val categories = listOf("Technology" to listOf("👩‍💻"))

        assertEquals(listOf("👩‍💻"), EmojiSearch.search(categories, "woman computer"))
    }

    @Test
    fun searchDeduplicatesWhilePreservingCategoryAndEmojiOrder() {
        val categories = listOf(
            "First" to listOf("😀", "😐", "😀"),
            "Second" to listOf("😐", "😀", "🔥")
        )

        assertEquals(listOf("😀", "😐"), EmojiSearch.search(categories, "face"))
    }

    @Test
    fun searchReturnsEmptyForBlankQueries() {
        val categories = listOf("Smileys" to listOf("😀"))

        assertEquals(emptyList<String>(), EmojiSearch.search(categories, ""))
        assertEquals(emptyList<String>(), EmojiSearch.search(categories, "   "))
        assertEquals(emptyList<String>(), EmojiSearch.search(categories, "\t\n"))
    }

    @Test
    fun searchHandlesCodePointsWithoutCharacterNames() {
        val unnamed = "\uE000"
        val categories = listOf("Private" to listOf(unnamed))

        assertTrue(EmojiSearch.searchableText(unnamed, "Private").contains("Private"))
        assertEquals(listOf(unnamed), EmojiSearch.search(categories, "private"))
    }
}
