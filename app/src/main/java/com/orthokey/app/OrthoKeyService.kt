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

    fun handleClipboardKey(): Boolean {
        val ic = currentInputConnection ?: return false
        val selected = ic.getSelectedText(0)?.toString()
        return if (!selected.isNullOrEmpty()) {
            ClipboardHelper.writeText(this, selected)
        } else {
            pasteClipboard()
        }
    }

    fun pasteClipboard(): Boolean {
        val ic = currentInputConnection ?: return false
        val text = ClipboardHelper.readPrimaryText(this)
        if (text.isNullOrEmpty()) return false
        return ic.commitText(text, 1)
    }

    fun copySelection(): Boolean {
        val ic = currentInputConnection ?: return false
        val selected = ic.getSelectedText(0)?.toString()
        if (selected.isNullOrEmpty()) return false
        return ClipboardHelper.writeText(this, selected)
    }

    fun deleteWord() {
        val ic = currentInputConnection ?: return
        val before = ic.getTextBeforeCursor(200, 0)?.toString() ?: return
        val plan = TextDelete.planDeleteWord(before) ?: return
        ic.deleteSurroundingText(plan.beforeUnits, plan.afterUnits)
        plan.commitText?.let { ic.commitText(it, 1) }
    }

    fun deleteChar() {
        val ic = currentInputConnection ?: return
        // Window wide enough for long ZWJ sequences (family emoji = 11 UTF-16 units)
        val before = ic.getTextBeforeCursor(32, 0)?.toString()
            ?: run { ic.deleteSurroundingText(1, 0); return }
        val plan = TextDelete.planDeleteChar(before) ?: return
        ic.deleteSurroundingText(plan.beforeUnits, plan.afterUnits)
    }

    fun deleteEmojiChar() {
        val ic = currentInputConnection ?: return
        val before = ic.getTextBeforeCursor(32, 0)?.toString()
            ?: run { ic.deleteSurroundingText(1, 0); return }
        val plan = TextDelete.planDeleteEmojiChar(before) ?: return
        ic.deleteSurroundingText(plan.beforeUnits, plan.afterUnits)
        plan.commitText?.let { ic.commitText(it, 1) }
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