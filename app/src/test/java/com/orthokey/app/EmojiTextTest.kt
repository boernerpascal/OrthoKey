package com.orthokey.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EmojiTextTest {
    @Test
    fun detectsSupplementaryAndBmpEmoji() {
        assertTrue(EmojiText.isEmojiAt("a😀", 3))
        assertTrue(EmojiText.isEmojiAt("⚡", 1))
        assertTrue(EmojiText.isEmojiAt("❤", 1))
        assertFalse(EmojiText.isEmojiAt("a", 1))
        assertFalse(EmojiText.isEmojiAt("\uD840\uDC00", 2))
    }

    @Test
    fun recognizesJoinersAndVariationSelectors() {
        assertTrue(EmojiText.isEmojiAt("a\u200D", 2))
        assertTrue(EmojiText.isEmojiAt("✌️", 2))
        assertFalse(EmojiText.isEmojiAt("", 0))
    }

    @Test
    fun appliesSkinToneToSimpleAndJoinedEmoji() {
        assertTrue(EmojiText.withSkinTone("👍", "🏽") == "👍🏽")
        assertTrue(EmojiText.withSkinTone("🙍‍♂️", "🏻") == "🙍🏻‍♂️")
        assertTrue(EmojiText.withSkinTone("✌️", "🏻") == "✌🏻")
    }

    @Test
    fun stripsSkinToneModifiers() {
        assertTrue(EmojiText.stripSkinTone("👍🏽") == "👍")
        assertTrue(EmojiText.stripSkinTone("🙍🏻‍♂️") == "🙍‍♂️")
    }

    @Test
    fun detectsEmojiBeforeCursorWithOptionalSpace() {
        assertTrue(EmojiText.lastIsEmojiBefore("😀"))
        assertTrue(EmojiText.lastIsEmojiBefore("😀 "))
        assertTrue(EmojiText.lastIsEmojiBefore("⚡ "))
        assertFalse(EmojiText.lastIsEmojiBefore("hello "))
        assertFalse(EmojiText.lastIsEmojiBefore(""))
    }
}
