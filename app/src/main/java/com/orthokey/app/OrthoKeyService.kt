package com.orthokey.app

import android.graphics.Color
import android.inputmethodservice.InputMethodService
import android.view.View
import android.view.WindowInsets
import android.view.inputmethod.EditorInfo
import android.widget.FrameLayout

class OrthoKeyService : InputMethodService() {

    private lateinit var keyboardView: KeyboardView


    override fun onCreate() {
        super.onCreate()
    }

    override fun onCreateInputView(): View {
        val wrapper = FrameLayout(this)
        keyboardView = KeyboardView(this)
        val params = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.WRAP_CONTENT
        )
        wrapper.addView(keyboardView, params)
        wrapper.setBackgroundColor(Color.parseColor("#0D1520"))
        // Android 15+ edge-to-edge: pad by the actual navigation-bar inset. Reads 0 when the
        // system already places the IME window above the nav area, and the real height
        // when an OEM extends the window into gesture/nav regions — no device hacks.
        // Only re-pad on change to avoid layout/insets feedback loops.
        wrapper.setOnApplyWindowInsetsListener { v, insets ->
            val bottom = insets.getInsets(WindowInsets.Type.navigationBars()).bottom
            if (v.paddingBottom != bottom) v.setPadding(0, 0, 0, bottom)
            insets
        }
        return wrapper
    }

    override fun onWindowShown() {
        super.onWindowShown()
        if (::keyboardView.isInitialized) keyboardView.resetToMain()
        window?.window?.setWindowAnimations(0)
    }

    override fun onEvaluateFullscreenMode(): Boolean = false
    override fun onCreateCandidatesView(): View? = null
    override fun onEvaluateInputViewShown(): Boolean = true

    fun commitText(text: String) { currentInputConnection?.commitText(text, 1) }

    // Returns true if the string ending at `end` contains an emoji sequence at that position
    internal fun isEmojiAt(s: String, end: Int): Boolean {
        if (end <= 0) return false
        return isEmojiCodePoint(Character.codePointBefore(s, end))
    }

    // Emoji code points: supplementary emoji planes (bounded at 0x1FAFF — CJK Ext-B above is NOT
    // emoji), ZWJ, variation selectors, plus BMP emoji (misc technical/symbols/dingbats/arrows)
    private fun isEmojiCodePoint(cp: Int): Boolean =
        cp in 0x1F000..0x1FAFF || cp == 0x200D || cp in 0xFE00..0xFE0F ||
        cp in 0x2300..0x23FF || cp in 0x25AA..0x25AB || cp == 0x25B6 || cp == 0x25C0 ||
        cp in 0x25FB..0x25FE || cp in 0x2600..0x27BF || cp in 0x2B00..0x2BFF ||
        cp == 0x3030 || cp == 0x303D || cp == 0x3297 || cp == 0x3299 ||
        cp == 0x00A9 || cp == 0x00AE || cp == 0x2122

    fun deleteWord() {
        val ic = currentInputConnection ?: return
        val separators = setOf(' ', '.', '?', ',', '!', '\n')
        val before = ic.getTextBeforeCursor(200, 0)?.toString() ?: return
        if (before.isEmpty()) return
        // If ends with space+emoji or bare emoji: delete only the emoji, preserve space
        val checkBefore = if (before.endsWith(" ") && before.length > 1) before.dropLast(1) else before
        if (isEmojiAt(checkBefore, checkBefore.length)) {
            val bi = java.text.BreakIterator.getCharacterInstance()
            bi.setText(checkBefore)
            val end = checkBefore.length
            val start = bi.preceding(end).let { if (it == java.text.BreakIterator.DONE) 0 else it }
            val spaceOffset = if (before.endsWith(" ")) 1 else 0
            ic.deleteSurroundingText(spaceOffset + (end - start), 0)
            if (spaceOffset > 0) ic.commitText(" ", 1)
            return
        }
        val trailingSpaces = if (before.last() == ' ') 1 else 0
        var leftCount = trailingSpaces
        var i = before.length - 1 - trailingSpaces
        // Stop at separator OR emoji boundary
        while (i >= 0 && before[i] !in separators && !isEmojiAt(before, i + 1)) { leftCount++; i-- }
        // Conventional word delete: left of the cursor only
        if (leftCount > 0) {
            ic.deleteSurroundingText(leftCount, 0)
        } else {
            ic.deleteSurroundingText(1, 0)
        }
    }

    fun deleteChar() {
        val ic = currentInputConnection ?: return
        // Window wide enough for long ZWJ sequences (family emoji = 11 UTF-16 units)
        val before = ic.getTextBeforeCursor(32, 0)?.toString() ?: run { ic.deleteSurroundingText(1, 0); return }
        if (before.isEmpty()) return
        // Use BreakIterator to delete exactly one user-perceived character (handles emoji sequences)
        val bi = java.text.BreakIterator.getCharacterInstance()
        bi.setText(before)
        var end = before.length
        var start = bi.preceding(end)
        if (start == java.text.BreakIterator.DONE) start = 0
        ic.deleteSurroundingText(end - start, 0)
    }

    fun deleteEmojiChar() {
        val ic = currentInputConnection ?: return
        val before = ic.getTextBeforeCursor(32, 0)?.toString() ?: run { ic.deleteSurroundingText(1, 0); return }
        if (before.isEmpty()) return
        // Only treat as emoji-delete when an emoji actually sits before a trailing space
        val hasTrailingSpace = before.length > 1 && before.endsWith(" ")
        val checkStr = if (hasTrailingSpace) before.dropLast(1) else before
        if (hasTrailingSpace && isEmojiAt(checkStr, checkStr.length)) {
            val bi = java.text.BreakIterator.getCharacterInstance()
            bi.setText(checkStr)
            val end = checkStr.length
            val start = bi.preceding(end).let { if (it == java.text.BreakIterator.DONE) 0 else it }
            // Delete the emoji cluster plus the trailing space, then restore the space
            ic.deleteSurroundingText(1 + (end - start), 0)
            ic.commitText(" ", 1)
        } else {
            // No emoji before the cursor: plain single-grapheme backspace
            deleteChar()
        }
    }

    fun sendEnter() {
        val ic = currentInputConnection ?: return
        val opts = currentInputEditorInfo?.imeOptions ?: 0
        val action = opts and EditorInfo.IME_MASK_ACTION
        if (action == EditorInfo.IME_ACTION_SEARCH || action == EditorInfo.IME_ACTION_GO
            || action == EditorInfo.IME_ACTION_NEXT || action == EditorInfo.IME_ACTION_SEND
            || action == EditorInfo.IME_ACTION_DONE || action == EditorInfo.IME_ACTION_PREVIOUS) {
            ic.performEditorAction(action)
        } else {
            val newline = "\n"
            ic.commitText(newline, 1)
        }
    }

    fun showEmojiMode() { keyboardView.showEmojiMode() }
    fun switchToSymbols() { keyboardView.toggleSymbols() }
}