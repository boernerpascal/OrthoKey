package com.orthokey.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object EmojiDataLoader {
    private const val ASSET_NAME = "emoji_data.json"

    fun load(context: Context): EmojiData {
        return try {
            val json = context.assets.open(ASSET_NAME).bufferedReader().use { it.readText() }
            parse(json)
        } catch (_: Exception) {
            EmojiData.EMPTY
        }
    }

    fun parse(json: String): EmojiData {
        return try {
            val root = JSONObject(json)
            val categories = mutableListOf<EmojiCategory>()
            root.optJSONArray("categories")?.let { categoryArray ->
                for (i in 0 until categoryArray.length()) {
                    val category = categoryArray.optJSONObject(i) ?: continue
                    val icon = category.opt("icon") as? String ?: continue
                    val name = category.opt("name") as? String ?: continue
                    val emojis = category.optJSONArray("emojis") ?: continue
                    categories.add(EmojiCategory(icon, name, parseStrings(emojis)))
                }
            }
            val skinToneBase = parseStrings(root.optJSONArray("skinToneBase")).toSet()
            EmojiData(categories, skinToneBase)
        } catch (_: Exception) {
            EmojiData.EMPTY
        }
    }

    private fun parseStrings(array: JSONArray?): List<String> {
        if (array == null) return emptyList()
        val values = mutableListOf<String>()
        for (i in 0 until array.length()) {
            val value = array.opt(i) as? String
            if (!value.isNullOrEmpty()) values.add(value)
        }
        return values
    }
}
