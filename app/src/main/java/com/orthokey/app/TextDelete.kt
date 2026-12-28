package com.orthokey.app

/** Pure delete-planning logic (no Android dependencies) so it can be unit-tested on the JVM.
 *  The InputMethodService only executes the returned plans. */
object TextDelete {

    /** Remove [beforeUnits] UTF-16 units before the cursor and [afterUnits] after it,
     *  then optionally insert [commitText] at the cursor. */
    data class Plan(val beforeUnits: Int, val afterUnits: Int = 0, val commitText: String? = null)

    private val separators = setOf(' ', '.', '?', ',', '!', '\n')

    private fun clusterStart(s: String): Int {
        val bi = java.text.BreakIterator.getCharacterInstance()
        bi.setText(s)
        val start = bi.preceding(s.length)
        return if (start == java.text.BreakIterator.DONE) 0 else start
    }

    /** Plan for deleteWord(): conventional left-of-cursor word delete with emoji protection. */
    fun planDeleteWord(before: String): Plan? {
        if (before.isEmpty()) return null
        val checkBefore = if (before.endsWith(" ") && before.length > 1) before.dropLast(1) else before
        if (EmojiText.isEmojiAt(checkBefore, checkBefore.length)) {
            // Ends with emoji (optionally + space): delete only the emoji cluster (+space), keep space
            val spaceOffset = if (before.endsWith(" ")) 1 else 0
            val len = checkBefore.length - clusterStart(checkBefore)
            return Plan(spaceOffset + len, 0, if (spaceOffset > 0) " " else null)
        }
        val trailingSpaces = if (before.last() == ' ') 1 else 0
        var leftCount = trailingSpaces
        var i = before.length - 1 - trailingSpaces
        while (i >= 0 && before[i] !in separators && !EmojiText.isEmojiAt(before, i + 1)) {
            leftCount++; i--
        }
        return if (leftCount > 0) Plan(leftCount) else Plan(1)
    }

    /** Plan for deleteChar(): delete exactly one user-perceived character (grapheme cluster). */
    fun planDeleteChar(before: String): Plan? {
        if (before.isEmpty()) return null
        return Plan(before.length - clusterStart(before))
    }

    /** Plan for deleteEmojiChar(): emoji-mode backspace — an emoji cluster before a trailing
     *  space is removed and the space restored; otherwise plain single-cluster backspace. */
    fun planDeleteEmojiChar(before: String): Plan? {
        if (before.isEmpty()) return null
        val hasTrailingSpace = before.length > 1 && before.endsWith(" ")
        val checkStr = if (hasTrailingSpace) before.dropLast(1) else before
        if (hasTrailingSpace && EmojiText.isEmojiAt(checkStr, checkStr.length)) {
            val len = checkStr.length - clusterStart(checkStr)
            return Plan(1 + len, 0, " ")
        }
        return planDeleteChar(before)
    }
}
