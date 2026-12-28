package com.orthokey.app

data class EmojiCategory(
    val icon: String,
    val name: String,
    val emojis: List<String>
)

data class EmojiData(
    val categories: List<EmojiCategory> = emptyList(),
    val skinToneBase: Set<String> = emptySet()
) {
    companion object {
        val EMPTY = EmojiData()
    }
}
