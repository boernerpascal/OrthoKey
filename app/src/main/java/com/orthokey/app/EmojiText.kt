package com.orthokey.app

/** Pure text/emoji helpers (no Android dependencies) so they can be unit-tested on the JVM. */
object EmojiText {

    // Emoji code points: supplementary emoji planes (bounded at 0x1FAFF — CJK Ext-B above is NOT
    // emoji), ZWJ, variation selectors, plus BMP emoji (misc technical/symbols/dingbats/arrows)
    fun isEmojiCodePoint(cp: Int): Boolean =
        cp in 0x1F000..0x1FAFF || cp == 0x200D || cp in 0xFE00..0xFE0F ||
        cp in 0x2300..0x23FF || cp in 0x25AA..0x25AB || cp == 0x25B6 || cp == 0x25C0 ||
        cp in 0x25FB..0x25FE || cp in 0x2600..0x27BF || cp in 0x2B00..0x2BFF ||
        cp == 0x3030 || cp == 0x303D || cp == 0x3297 || cp == 0x3299 ||
        cp == 0x00A9 || cp == 0x00AE || cp == 0x2122

    /** True if the code point ending at index `end` (exclusive) is an emoji. */
    fun isEmojiAt(s: String, end: Int): Boolean {
        if (end <= 0) return false
        return isEmojiCodePoint(Character.codePointBefore(s, end))
    }

    /** Appends a skin tone modifier to [emoji], inserting it before any ZWJ sequence. */
    fun withSkinTone(emoji: String, tone: String): String {
        val zwjIdx = emoji.indexOf('‍')
        return if (zwjIdx > 0) {
            val before = emoji.substring(0, zwjIdx).trimEnd('️')
            before + tone + emoji.substring(zwjIdx)
        } else {
            emoji.trimEnd('️') + tone
        }
    }

    /** Removes skin tone modifiers (U+1F3FB..U+1F3FF) from [s]. */
    fun stripSkinTone(s: String): String {
        val sb = StringBuilder()
        var i = 0
        while (i < s.length) {
            val cp = s.codePointAt(i)
            if (cp !in 0x1F3FB..0x1F3FF) sb.appendCodePoint(cp)
            i += Character.charCount(cp)
        }
        return sb.toString()
    }

    /** True if [before] ends with an emoji, optionally followed by one space. */
    fun lastIsEmojiBefore(before: String): Boolean =
        before.isNotEmpty() && (
                isEmojiAt(before, before.length) ||
                (before.last() == ' ' && before.length >= 2 && isEmojiAt(before, before.length - 1)))
}
