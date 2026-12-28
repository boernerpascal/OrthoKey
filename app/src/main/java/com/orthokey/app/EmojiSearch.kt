package com.orthokey.app

import java.util.Locale

object EmojiSearch {
    fun searchableText(emoji: String, categoryName: String = ""): String {
        val text = StringBuilder(emoji)
        if (categoryName.isNotEmpty()) {
            text.append(' ').append(categoryName)
        }
        var offset = 0
        while (offset < emoji.length) {
            val codePoint = emoji.codePointAt(offset)
            val name: String? = Character.getName(codePoint)
            if (name != null) {
                text.append(' ').append(name)
            }
            offset += Character.charCount(codePoint)
        }
        return text.toString()
    }

    fun search(categories: List<Pair<String, List<String>>>, query: String): List<String> {
        if (query.isBlank()) return emptyList()

        val tokens = query.trim().split(Regex("\\s+"))
            .map { it.lowercase(Locale.ROOT) }
        val results = LinkedHashSet<String>()

        for ((categoryName, emojis) in categories) {
            for (emoji in emojis) {
                val searchable = searchableText(emoji, categoryName).lowercase(Locale.ROOT)
                if (tokens.all { searchable.contains(it) }) {
                    results.add(emoji)
                }
            }
        }
        return results.toList()
    }
}
