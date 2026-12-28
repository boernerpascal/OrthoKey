package com.orthokey.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context

object ClipboardHelper {
    fun readPrimaryText(context: Context): String? {
        return try {
            val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return null
            val clip = clipboard.primaryClip ?: return null
            if (clip.itemCount == 0) return null
            clip.getItemAt(0).coerceToText(context)?.toString()?.takeIf { it.isNotEmpty() }
        } catch (_: Exception) {
            null
        }
    }

    fun writeText(context: Context, text: String?): Boolean {
        if (text.isNullOrEmpty()) return false
        return try {
            val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return false
            clipboard.setPrimaryClip(ClipData.newPlainText("OrthoKey", text))
            true
        } catch (_: Exception) {
            false
        }
    }
}
