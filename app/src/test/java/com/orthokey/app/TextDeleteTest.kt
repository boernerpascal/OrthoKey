package com.orthokey.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TextDeleteTest {
    @Test
    fun plansWordDeletion() {
        assertEquals(TextDelete.Plan(5), TextDelete.planDeleteWord("hello"))
        assertEquals(TextDelete.Plan(6), TextDelete.planDeleteWord("hello "))
        assertEquals(TextDelete.Plan(5), TextDelete.planDeleteWord("hello world"))
        assertEquals(TextDelete.Plan(1), TextDelete.planDeleteWord("hello."))
        assertNull(TextDelete.planDeleteWord(""))
    }

    @Test
    fun preservesEmojiBoundariesDuringWordDeletion() {
        assertEquals(TextDelete.Plan(2), TextDelete.planDeleteWord("😀"))
        assertEquals(TextDelete.Plan(2), TextDelete.planDeleteWord("hello 😀"))
        assertEquals(TextDelete.Plan(3), TextDelete.planDeleteWord("test⚡ing"))
        assertEquals(TextDelete.Plan(3, commitText = " "), TextDelete.planDeleteWord("hi 😀 "))
    }

    @Test
    fun plansSingleClusterDeletion() {
        assertEquals(TextDelete.Plan(1), TextDelete.planDeleteChar("abc"))
        assertEquals(TextDelete.Plan(2), TextDelete.planDeleteChar("😀"))
        assertEquals(TextDelete.Plan(11), TextDelete.planDeleteChar("a👨‍👩‍👧‍👦"))
        assertNull(TextDelete.planDeleteChar(""))
    }

    @Test
    fun plansEmojiModeDeletion() {
        assertEquals(TextDelete.Plan(1), TextDelete.planDeleteEmojiChar("hello "))
        assertEquals(TextDelete.Plan(3, commitText = " "), TextDelete.planDeleteEmojiChar("😀 "))
        assertEquals(TextDelete.Plan(2), TextDelete.planDeleteEmojiChar("😀"))
        assertEquals(TextDelete.Plan(1), TextDelete.planDeleteEmojiChar("hello"))
        assertNull(TextDelete.planDeleteEmojiChar(""))
    }
}
