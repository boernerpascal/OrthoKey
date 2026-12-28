package com.orthokey.app

import android.graphics.*
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs

class KeyboardView(private val service: OrthoKeyService) : View(service) {

    enum class KeyboardMode { MAIN, SYMBOLS, EMOJI }
    private var mode = KeyboardMode.MAIN

    // -------------------------------------------------------------------------
    // Layouts
    // -------------------------------------------------------------------------
    private val mainRows = listOf(
        listOf("1","2","3","4","5","6","7","8","9","0"),
        listOf("q","w","e","r","t","z","u","i","o","p"),
        listOf("a","s","d","f","g","h","j","k","l"),
        listOf("SHIFT","y","x","c","v","b","n","m","⌫")
    )
    private val symbolRows = listOf(
        listOf("~","%","=","{","}","<",">","]","$","£"),
        listOf("1","2","3","4","5","6","7","8","9","0"),
        listOf("&","/",":",";","(",")","‐","+","€"),
        listOf("SYM2",".",",","?","!","'","\"","*","#","@","⌫")
    )
    private val symbolRows2 = listOf(
        listOf("^","[","|","\\","_","°","©","®","™","¥"),
        listOf("1","2","3","4","5","6","7","8","9","0"),
        listOf("±","×","÷","≤","≥","≠","∞","µ","§"),
        listOf("SYM2","\u201E","\u201C","«","»","…","¶","~","=","+","⌫")
    )
    private var isSymPage2 = false
    private val umlautPopups = mapOf(
        "a" to listOf("ä"), "s" to listOf("ß"),
        "u" to listOf("ü"), "o" to listOf("ö")
    )
    private val punktPopups = listOf("!", ",", ".", "?")

    // -------------------------------------------------------------------------
    // Skin tones — comprehensive Unicode list
    // -------------------------------------------------------------------------
    private val skinTones = listOf("🏻","🏼","🏽","🏾","🏿")
    private var defaultSkinTone = 0  // 0 = lightest (🏻)

    // Full list of emojis supporting skin tone modifiers per Unicode 15.1
    private val skinToneBase = setOf(
        // Hands & gestures
        "👋","🤚","🖐","✋","🖖","🫱","🫲","🫳","🫴","🫷","🫸","👌","🤌","🤏",
        "✌","🤞","🫰","🤟","🤘","🤙","🫵","👈","👉","👆","🖕","👇","☝","👍",
        "👎","✊","👊","🤛","🤜","👏","🙌","🫶","👐","🤲","🤝","🙏","✍","💅",
        "🤳","💪","🦵","🦶","👂","🦻","👃",
        // People
        "👶","🧒","👦","👧","🧑","👱","👱‍♂️","👱‍♀️","👨","🧔","🧔‍♂️","🧔‍♀️","👩","🧓","👴","👵",
        "🙍","🙎","🙅","🙆","💁","🙋","🧏","🙇","🤦","🤷",
        "💆","💇","🚶","🧍","🧎","🏃","💃","🕺",
        "🧖","🧗","🏋","🤸","⛹","🤺","🏊","🚣","🧘","🛀","🛌",
        "👮","🕵","💂","🥷","👷","🫅","🤴","👸","👰","🤵","🎅","🤶","🦸","🦹",
        "🧙","🧝","🧛","🧟","🧞","🧜","🧚",
        // Additional — only actual skin-tone supporting emojis
        "🫅","🤴","👸","👰","🤵","🎅","🤶",
        // ZWJ gender variants also support skin tone
        "🙍‍♂️",
        "🙍‍♀️",
        "🙎‍♂️",
        "🙎‍♀️",
        "🙅‍♂️",
        "🙅‍♀️",
        "🙆‍♂️",
        "🙆‍♀️",
        "💁‍♂️",
        "💁‍♀️",
        "🙋‍♂️",
        "🙋‍♀️",
        "🧏‍♂️",
        "🧏‍♀️",
        "🙇‍♂️",
        "🙇‍♀️",
        "🤦‍♂️",
        "🤦‍♀️",
        "🤷‍♂️",
        "🤷‍♀️",
        "🧖‍♂️",
        "🧖‍♀️",
        "🧗‍♂️",
        "🧗‍♀️",
        "🏋‍♂️",
        "🏋‍♀️",
        "🤸‍♂️",
        "🤸‍♀️",
        "⛹‍♂️",
        "⛹‍♀️",
        "🏊‍♂️",
        "🏊‍♀️",
        "🚣‍♂️",
        "🚣‍♀️",
        "🧘‍♂️",
        "🧘‍♀️",
        "🚶‍♂️",
        "🚶‍♀️",
        "🧎‍♂️",
        "🧎‍♀️",
        "🏃‍♂️",
        "🏃‍♀️",
        "👮‍♂️",
        "👮‍♀️",
        "🕵‍♂️",
        "🕵‍♀️",
        "💂‍♂️",
        "💂‍♀️",
        "👷‍♂️",
        "👷‍♀️",
        "👰‍♂️",
        "👰‍♀️",
        "🤵‍♂️",
        "🤵‍♀️",
        "🦸‍♂️",
        "🦸‍♀️",
        "🦹‍♂️",
        "🦹‍♀️",
        "🧙‍♂️",
        "🧙‍♀️",
        "🧝‍♂️",
        "🧝‍♀️",
        "🧛‍♂️",
        "🧛‍♀️",
        "🧜‍♂️",
        "🧜‍♀️",
        "🧚‍♂️",
        "🧚‍♀️",
        "🏋️‍♂️",
        "🏋️‍♀️",
        "⛹️‍♂️",
        "⛹️‍♀️",
        "🕵️‍♂️",
        "🕵️‍♀️"
    )

    private fun withSkinTone(emoji: String, toneIdx: Int): String {
        val tone = skinTones[toneIdx]
        val zwjIdx = emoji.indexOf('‍')
        return if (zwjIdx > 0) {
            // ZWJ sequence: strip any FE0F before the ZWJ, insert skin tone there
            val before = emoji.substring(0, zwjIdx).trimEnd('️')
            before + tone + emoji.substring(zwjIdx)
        } else {
            // Strip trailing FE0F (emoji variation selector) before appending skin tone
            emoji.trimEnd('️') + tone
        }
    }

    private fun skinToneVariants(emoji: String): List<String> {
        return skinTones.indices.map { withSkinTone(emoji, it) }
    }

    // -------------------------------------------------------------------------
    // Emoji data
    // -------------------------------------------------------------------------
    data class EmojiCategory(val icon: String, val name: String, val emojis: List<String>)

    private val emojiCategories = listOf(
        EmojiCategory("🕐","Zuletzt", emptyList()),
        EmojiCategory("😀","Smileys", listOf(
            "😀","😃","😄","😁","😆","😅","🤣","😂","🙂","🙃","🫠","😉","😊","😇","🥰","😍","🤩","😘","😗","😙",
            "😚","🥲","😋","😛","😜","🤪","😝","🤑","🤗","🫡","🤭","🫢","🫣","🤫","🤔","🫤","🤐","🤨","😐","😑",
            "😶","🫥","😏","😒","🙄","😬","🫨","🤥","🫦","😌","😔","😪","🤤","😴","🥱","😷","🤒","🤕","🤢","🤮",
            "🤧","🥵","🥶","🥴","😵","😵‍💫","🤯","🤠","🥳","🥸","😎","🤓","🧐","😕","😟","🙁","☹","😮","😯",
            "😲","😳","🥺","🥹","😦","😧","😨","😰","😥","😢","😭","😱","😖","😣","😞","😓","😩","😫","😤","😡",
            "😠","🤬","😈","👿","💀","☠","💩","🤡","👹","👺","👻","👽","👾","🤖",
            "😺","😸","😹","😻","😼","😽","🙀","😿","😾"
        )),
        EmojiCategory("👋","Menschen", listOf(
            "👋","🤚","🖐","✋","🖖","🫱","🫲","🫳","🫴","🫷","🫸","👌","🤌","🤏","✌","🤞","🫰","🤟","🤘","🤙",
            "👈","👉","👆","🖕","👇","☝","🫵","👍","👎","✊","👊","🤛","🤜","👏","🙌","🫶","👐","🤲","🤝","🙏",
            "✍","💅","🤳","💪","🦾","🦵","🦿","🦶","👂","🦻","👃","🫀","🫁","🧠","🦷","🦴","👀","👁","👅","👄",
            "🫦","💋","👶","🧒","👦","👧","🧑","👱","👱‍♂️","👱‍♀️","👨","🧔","🧔‍♂️","🧔‍♀️","👩","🧓","👴","👵",
            "🙍","🙍‍♂️","🙍‍♀️","🙎","🙎‍♂️","🙎‍♀️",
            "🙅","🙅‍♂️","🙅‍♀️","🙆","🙆‍♂️","🙆‍♀️",
            "💁","💁‍♂️","💁‍♀️","🙋","🙋‍♂️","🙋‍♀️",
            "🧏","🧏‍♂️","🧏‍♀️","🙇","🙇‍♂️","🙇‍♀️",
            "🤦","🤦‍♂️","🤦‍♀️","🤷","🤷‍♂️","🤷‍♀️",
            "🧖","🧖‍♂️","🧖‍♀️","🧗","🧗‍♂️","🧗‍♀️",
            "🏋","🏋️‍♂️","🏋️‍♀️","🤸","🤸‍♂️","🤸‍♀️",
            "⛹","⛹️‍♂️","⛹️‍♀️","🤺","🏊","🏊‍♂️","🏊‍♀️",
            "🚣","🚣‍♂️","🚣‍♀️","🧘","🧘‍♂️","🧘‍♀️",
            "🛀","🛌","🚶","🚶‍♂️","🚶‍♀️","🧍","🧎","🧎‍♂️","🧎‍♀️",
            "🏃","🏃‍♂️","🏃‍♀️","💃","🕺",
            "👮","👮‍♂️","👮‍♀️","🕵","🕵️‍♂️","🕵️‍♀️",
            "💂","💂‍♂️","💂‍♀️","🥷","👷","👷‍♂️","👷‍♀️",
            "🫅","🤴","👸","👰","👰‍♂️","👰‍♀️","🤵","🤵‍♂️","🤵‍♀️",
            "🎅","🤶","🦸","🦸‍♂️","🦸‍♀️","🦹","🦹‍♂️","🦹‍♀️",
            "🧙","🧙‍♂️","🧙‍♀️","🧝","🧝‍♂️","🧝‍♀️",
            "🧛","🧛‍♂️","🧛‍♀️","🧟","🧟‍♂️","🧟‍♀️",
            "🧞","🧞‍♂️","🧞‍♀️","🧜","🧜‍♂️","🧜‍♀️",
            "🧚","🧚‍♂️","🧚‍♀️",
            "👫","👬","👭","💏","💑","👨‍👩‍👦","👨‍👩‍👧","👪"
        )),
        EmojiCategory("🐶","Tiere", listOf(
            "🐶","🐱","🐭","🐹","🐰","🦊","🦝","🐻","🐼","🐨","🐯","🦁","🐮","🐷","🐸","🐵","🙈","🙉","🙊",
            "🐔","🐧","🐦","🦆","🦅","🦉","🦇","🐺","🐗","🐴","🦄","🫎","🐝","🪱","🐛","🦋","🐌","🐞","🐜",
            "🪲","🦟","🦗","🪳","🕷","🦂","🐢","🐍","🦎","🦖","🦕","🐙","🦑","🦐","🦞","🦀","🪸","🐡","🐠",
            "🐟","🐬","🐳","🐋","🦈","🐊","🐅","🐆","🦓","🦍","🦧","🦣","🐘","🦏","🦛","🦒","🫏","🦘","🦬",
            "🐃","🐂","🐄","🐎","🐖","🐏","🐑","🦙","🐐","🦌","🐕","🦮","🐕‍🦺","🐩","🐈","🐈‍⬛","🪶","🐓",
            "🦃","🦤","🦚","🦜","🦩","🦢","🕊","🐇","🦡","🦫","🦦","🦥","🐁","🐀","🐿","🦔","🐾","🐉","🐲"
        )),
        EmojiCategory("🍎","Essen", listOf(
            "🍇","🍈","🍉","🍊","🍋","🍌","🍍","🥭","🍎","🍏","🍐","🍑","🍒","🍓","🫐","🥝","🍅","🫒","🥥",
            "🥑","🍆","🥔","🥕","🌽","🌶","🫑","🥒","🥬","🥦","🧄","🧅","🍄","🥜","🫘","🌰","🍞","🥐","🥖",
            "🫓","🥨","🥯","🧀","🥚","🍳","🧈","🥞","🧇","🥓","🥩","🍗","🍖","🌭","🍔","🍟","🍕","🫔","🥪",
            "🥙","🧆","🌮","🌯","🥗","🥘","🫕","🥫","🍝","🍜","🍲","🍛","🍣","🍱","🥟","🦪","🍤","🍙","🍚",
            "🍘","🍥","🥮","🍢","🧁","🍰","🎂","🍮","🍭","🍬","🍫","🍿","🍩","🍪","🍯","🧃","🥤","🧋","🫖",
            "☕","🍵","🧉","🍺","🍻","🥂","🍷","🫗","🥃","🍸","🍹","🧊","🥄","🍴","🍽","🥢","🧂"
        )),
        EmojiCategory("🌍","Reise", listOf(
            "🚗","🚕","🚙","🚌","🚎","🏎","🚓","🚑","🚒","🚐","🛻","🚚","🚛","🚜","🏍","🛵","🛺","🚲","🛴",
            "🛹","🛼","⛽","🚨","🚥","🚦","🛑","🚧","⚓","🛟","⛵","🚤","🛥","🛳","⛴","🚢","✈","🛩","🛫",
            "🛬","🪂","💺","🚁","🚟","🚠","🚡","🛰","🚀","🛸","🪐","🌍","🌎","🌏","🌐","🗺","🧭","🏔","⛰",
            "🌋","🗻","🏕","🏖","🏜","🏝","🏞","🏟","🏛","🏗","🧱","🛖","🏘","🏚","🏠","🏡","🏢","🏣","🏤",
            "🏥","🏦","🏨","🏩","🏪","🏫","🏬","🏭","🏯","🏰","💒","🗼","🗽","⛪","🕌","🛕","🕍","⛩","🕋",
            "⛲","⛺","🌁","🌃","🏙","🌄","🌅","🌆","🌇","🌉","♨","🎠","🛝","🎡","🎢","🚂","🚃","🚄","🚅"
        )),
        EmojiCategory("⚽","Sport", listOf(
            "⚽","🏀","🏈","⚾","🥎","🎾","🏐","🏉","🥏","🎱","🏓","🏸","🏒","🥍","🏑","🏏","🪃","🥅","⛳",
            "🪁","🎣","🤿","🎽","🎿","🛷","🥌","🎯","🏹","🎮","🕹","🎲","🧩","🪆","♟","🃏","🀄","🎴","🎭",
            "🎨","🎪","🎤","🎧","🎼","🎵","🎶","🎹","🥁","🪘","🎷","🎺","🪗","🎸","🪕","🎻","🎬","🏆","🥇",
            "🥈","🥉","🏅","🎖","🏵","🎗","🎫","🎟","🤸","⛹","🤺","🏋","🤼","🤾","🏌","🏇","🧘","🏄","🏊",
            "🚣","🧗","🚵","🚴","🥊","🥋","⛷","🏂","🏋","🤸","⛹","🤾","🏌","🏇","🧘","🏄"
        )),
        EmojiCategory("💡","Objekte", listOf(
            "📱","💻","⌨","🖥","🖨","🖱","💽","💾","💿","📀","📷","📸","📹","🎥","📽","📞","☎","📟","📠","📺",
            "📻","🧭","⏱","⏰","🕰","⌚","📡","🔋","🪫","🔌","💡","🔦","🕯","🪔","🧯","💰","💴","💵","💸",
            "💳","🪙","💎","⚖","🔧","🪛","🔨","⚒","🛠","⛏","🪚","🔩","🪤","🧲","🔫","💣","🪓","🔪","🗡",
            "🛡","🔑","🗝","🔐","🔏","🔒","🔓","🚪","🪞","🪟","🛋","🪑","🚽","🪠","🚿","🛁","🧴","🪒","🧹",
            "🧺","🧻","🧼","🫧","🪣","🧽","🪤","🧰","🪜","🧲","🔭","🔬","🩺","🩻","💊","💉","🩹","🩼","🧬",
            "🧪","🧫","🛒","💬","💭","💤","🗺","🧿","🪬","💈","⚗","🔭","🔬","🕳"
        )),
        EmojiCategory("❤","Symbole", listOf(
            "❤","🧡","💛","💚","💙","🩵","💜","🖤","🩶","🤍","🤎","💔","❤‍🔥","❤‍🩹","❣","💕","💞","💓","💗","💖",
            "💘","💝","💟","☮","✝","☪","🕉","☸","✡","🔯","🕎","☯","☦","🛐","⛎","♈","♉","♊","♋","♌",
            "♍","♎","♏","♐","♑","♒","♓","⛔","🚫","📵","❗","❕","❓","❔","‼","⁉","🔴","🟠","🟡","🟢",
            "🔵","🟣","⚫","⚪","🟤","🔺","🔻","🔷","🔶","🔹","🔸","🔲","🔳","🟥","🟧","🟨","🟩","🟦","🟪",
            "⬛","⬜","🟫","🔈","🔉","🔊","📣","📢","🔔","🔕","🎵","🎶","🔇","🏁","🚩","🎌","🏴","🏳","🏳‍🌈",
            "🏳‍⚧","🏴‍☠","♻","✅","❎","🆗","🆙","🆕","🆓","🔝","⭕","🔱","⚜","🔰"
        )),
        EmojiCategory("🌙","Natur", listOf(
            "🌞","🌝","🌛","🌜","🌚","🌕","🌖","🌗","🌘","🌑","🌒","🌓","🌔","🌙","🌟","⭐","🌠","🌌","☀","⛅",
            "🌤","🌥","☁","🌦","🌧","⛈","🌩","🌨","❄","☃","⛄","🌬","💨","🌪","🌫","🌊","🌈","☔","⛱","⚡",
            "🔥","💧","🫧","⛰","🌋","🗻","🏔","🌾","💐","🌷","🌹","🥀","🪷","🌺","🌸","🌼","🌻","🍀","☘",
            "🍁","🍂","🍃","🪴","🌱","🌿","🌵","🌴","🌲","🌳","🪵","🪨","🐚","🪸","🦋","🐛","🐝","🪲","🐞",
            "🐜","🦟","🦗","🪳","🕷","🦂","🐢","🌮","🐍","🦎"
        ))
    )

    private val recentEmojis = mutableListOf<String>()
    private val PREFS_KEY    = "recent_emojis"
    private val MAX_RECENT   = 35
    private var emojiCategoryIndex = 1

    // Emoji scroll + fling
    private var emojiScrollOffset   = 0f
    private var emojiScrollVelocity = 0f
    private val FRICTION = 0.96f   // less friction = longer fling
    private var lastScrollY    = 0f
    private var lastScrollTime = 0L
    private val flingRunnable = object : Runnable {
        override fun run() {
            if (abs(emojiScrollVelocity) > 0.5f) {
                val maxScroll = maxScrollOffset(currentEmojiList())
                emojiScrollOffset = (emojiScrollOffset + emojiScrollVelocity).coerceIn(0f, maxScroll)
                emojiScrollVelocity *= FRICTION
                buildKeyRects(width, height); invalidate()
                postOnAnimation(this)  // sync to display refresh rate for smooth scroll
            }
        }
    }

    // Emoji skin tone popup
    private var emojiLongPressHandler = Handler(Looper.getMainLooper())
    private var emojiLongPressX = 0f
    private var emojiLongPressY = 0f
    private var emojiCurrentFingerX = 0f   // current finger x during drag
    private var emojiPopupBase  = ""
    private var emojiPopupRects = listOf<RectF>()
    private var emojiPopupOpts  = listOf<String>()
    private var showingEmojiPopup    = false
    private var isDraggingEmojiPopup = false
    private val EMOJI_LONG_MS = 280L

    // Auto-repeat for emoji delete
    private val deleteRepeatEmojiRunnable = object : Runnable {
        override fun run() { if (isHoldingDelete) { service.deleteEmojiChar(); deleteAutoRepeatFired = true; deleteHandler.postDelayed(this, 60) } }
    }

    // #4: best popup index based on finger x position (same logic as main keyboard)
    private fun bestEmojiPopupIdx(fingerX: Float): Int {
        if (emojiPopupRects.isEmpty()) return -1
        val idx = emojiPopupRects.indices.minByOrNull { abs(emojiPopupRects[it].centerX()-fingerX) } ?: return -1
        // Cancel path (B4): finger far outside the popup row commits nothing
        val r = emojiPopupRects[idx]
        val margin = r.width() * 1.5f
        return if (fingerX >= r.left - margin && fingerX <= r.right + margin) idx else -1
    }

    private var emojiTouchStartX   = 0f
    private var emojiTouchStartY   = 0f
    private var emojiTouchScrolling = false

    // Category slide animation
    private var catDragOffset    = 0f      // live drag offset during swipe
    private var catDragActive    = false   // true while finger is dragging horizontally
    private var catDragStartX    = 0f
    private var catDragNextIdx   = -1      // target category (pending, not yet switched)
    private var catSnapForward   = false   // true when snapping to next page
    private var catSlideOffset   = 0f      // current x offset of current page
    private var catSlideVelocity = 0f      // pixels per frame
    private var catSlideTarget   = 0f      // target (always 0 = settled)
    private var isCatSliding     = false
    private var catSlidePending  = -1      // next category index while animating
    private val CAT_SLIDE_FRICTION = 0.92f  // swipe snap speed (slower)
    private val catSlideRunnable = object : Runnable {
        override fun run() {
            if (!isCatSliding) return
            catSlideOffset += catSlideVelocity
            catSlideVelocity *= CAT_SLIDE_FRICTION
            val done = if (catSnapForward) abs(catSlideOffset) >= width.toFloat() * 0.98f
            else abs(catSlideOffset) < 1f || abs(catSlideVelocity) < 0.5f
            if (done) {
                isCatSliding = false
                if (catSnapForward && catDragNextIdx >= 0) {
                    emojiCategoryIndex = catDragNextIdx
                    emojiScrollOffset = 0f
                    catDragNextIdx = -1; catSnapForward = false
                    catSlideOffset = 0f; catSlideVelocity = 0f
                    buildKeyRects(width, height)
                } else {
                    catSlideOffset = 0f; catSlideVelocity = 0f
                }
            }
            invalidate()
            if (isCatSliding) postOnAnimation(this)
        }
    }

    private fun switchEmojiCategory(newIdx: Int) {
        if (newIdx == emojiCategoryIndex) return
        // Instant switch — no animation for tap
        emojiCategoryIndex = newIdx
        emojiScrollOffset = 0f
        catDragNextIdx = -1; catSnapForward = false
        catSlideOffset = 0f; catSlideVelocity = 0f; isCatSliding = false
        buildKeyRects(width, height); invalidate()
    }

    private val EMOJI_COLS = 7
    private var emojiRowHeight = 0f  // actual row height, smaller than cellSize for tighter spacing

    // -------------------------------------------------------------------------
    // Colors — #10: new HEX values
    // -------------------------------------------------------------------------
    private val rowColors = listOf(
        Color.parseColor("#173349"),  // Zahlenreihe
        Color.parseColor("#173349"),  // qwertz
        Color.parseColor("#607384"),  // asdfg
        Color.parseColor("#122546")   // yxcv + Hintergrund Leiste
    )
    private val spaceColor   = Color.parseColor("#5e6a84")
    private val fnKeyColor   = Color.parseColor("#3f4b65")
    private val gapColor     = Color.parseColor("#122546")

    // -------------------------------------------------------------------------
    // Rainbow
    // -------------------------------------------------------------------------
    private var rainbowIndex = 0
    private val rainbowColors: List<Int> by lazy {
        (0 until 30).map { i ->
            val h = i/30f; val h6 = h*6f; val x = 1f - Math.abs(h6%2f-1f)
            val (r,g,b) = when { h6<1->Triple(1f,x,0f); h6<2->Triple(x,1f,0f); h6<3->Triple(0f,1f,x); h6<4->Triple(0f,x,1f); h6<5->Triple(x,0f,1f); else->Triple(1f,0f,x) }
            (0xFF shl 24) or ((r*255).toInt() shl 16) or ((g*255).toInt() shl 8) or (b*255).toInt()
        }
    }

    // -------------------------------------------------------------------------
    // Typeface
    // -------------------------------------------------------------------------
    private val typefaceMain: Typeface by lazy {
        listOf("fonts/Gilroy-Light.ttf","fonts/gilroy_light.ttf","fonts/Gilroy-Regular.ttf")
            .firstNotNullOfOrNull { try { Typeface.createFromAsset(context.assets, it) } catch (e: Exception) { null } }
            ?: Typeface.create("sans-serif-light", Typeface.NORMAL)
    }
    private val typefaceBold: Typeface by lazy {
        listOf("fonts/Gilroy-ExtraBold.ttf","fonts/Gilroy-Extrabold.ttf","fonts/Gilroy-Bold.ttf")
            .firstNotNullOfOrNull { try { Typeface.createFromAsset(context.assets, it) } catch (e: Exception) { null } }
            ?: Typeface.create("sans-serif-medium", Typeface.BOLD)
    }

    // Paint
    private val paintText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE; textAlign = Paint.Align.CENTER
        style = Paint.Style.FILL_AND_STROKE
        strokeWidth = 2.2f   // #8: thicker
    }
    private val paintTextDim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#AACCDD"); textAlign = Paint.Align.CENTER
    }
    // #11: special paint for Enter, period, SYM — thicker and slightly larger
    private val paintTextAccent = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#CCDDEE"); textAlign = Paint.Align.CENTER
        style = Paint.Style.FILL_AND_STROKE; strokeWidth = 2.5f
    }
    private val paintRowBg   = Paint(Paint.ANTI_ALIAS_FLAG)
    private val paintPopupTxt = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textAlign = Paint.Align.CENTER }
    private val paintTapPopup    = Paint(Paint.ANTI_ALIAS_FLAG)
    private val paintTapPopupTxt = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textAlign = Paint.Align.CENTER }
    private val paintEmoji   = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val paintEmojiUi = Paint(Paint.ANTI_ALIAS_FLAG)
    private val paintEmojiTxt = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#AACCDD"); textAlign = Paint.Align.CENTER }
    // Reusable draw objects (C5: no per-frame allocations)
    private val paintGapBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = gapColor }
    private val paintFnBg  = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fnKeyColor }
    private val paintKeyFill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val paintShiftBg = Paint(Paint.ANTI_ALIAS_FLAG)
    private val paintShiftTxt = Paint(Paint.ANTI_ALIAS_FLAG)
    private val paintCapsDot = Paint(Paint.ANTI_ALIAS_FLAG)
    private val paintDynTxt = Paint(Paint.ANTI_ALIAS_FLAG)
    private val paintPopupDyn = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rectBuf = RectF()
    private val rectN = RectF()
    private val rectS = RectF()
    private val bgColorMain = Color.parseColor("#0D1520")
    private val colorShiftInactive = Color.parseColor("#AACCDD")
    private var typefaceApplied = false

    // -------------------------------------------------------------------------
    // Keyboard state
    // -------------------------------------------------------------------------
    private var isShifted = false
    private var isCapsLock = false
    private var lastShiftTapMs = 0L
    private var hideRowsDuringLongPress = false
    private var popupOptions: List<String> = emptyList()
    private var popupRects:   List<RectF>  = emptyList()
    private var isDraggingPopup = false
    // Popup1: immediate tap feedback (lower position, no neighbors)
    private val tapPopups = mutableMapOf<Int, Pair<KeyRect, RectF>>()   // pid → (key, popup1 rect)
    private var isHovering = false   // true once finger has moved to a different key
    private val hoverNeighborLabels = mutableSetOf<String>()  // keys whose text is hidden during hover
    // Popup2: long-press mode — show neighbors or umlaut suggestions
    private var showingPopup2 = false  // pid → (key, rect)
    // Legacy single refs for long-press popup alignment
    private var tapPopupKey:  KeyRect? = null
    private var tapPopupRect: RectF?   = null
    private val tapPopupHandler = Handler(Looper.getMainLooper())
    private val tapPopupDismiss = Runnable { tapPopupKey = null; tapPopupRect = null; tapPopups.clear(); invalidate() }

    // -------------------------------------------------------------------------
    // Geometry
    // -------------------------------------------------------------------------
    data class KeyRect(val label: String, val rect: RectF, val rowIndex: Int = 0)
    private var keyRects     = listOf<KeyRect>()
    private var rowTops      = listOf<Float>()
    private var rowHeightVal = 0f
    private var bottomBarTop = 0f
    private var bottomBarHeight = 0f
    private var emojiGridTop    = 0f
    private var emojiCellSize   = 0f

    // -------------------------------------------------------------------------
    // Touch state
    // -------------------------------------------------------------------------
    private data class PointerState(
        val startX: Float, val startY: Float, val startTime: Long,
        var currentX: Float, var currentY: Float,
        var consumed: Boolean = false, var swipeHandled: Boolean = false,
        var maxRightOffset: Float = 0f
    )
    private val pointers = mutableMapOf<Int, PointerState>()
    private val longPressHandler = Handler(Looper.getMainLooper())
    private var longPressPid = -1
    private var holdPid = -1          // pointer owning delete/space/enter holds
    private var swipeDeletePid = -1   // pointer that triggered swipe-delete repeat
    private var emojiGesturePid = -1  // pointer owning the current emoji-mode gesture
    private var longPressKeyField: KeyRect? = null
    private val LONG_MS  = 130L
    private val SWIPE_PX = 65f
    private val TAP_PX   = 20f

    private val deleteHandler = Handler(Looper.getMainLooper())
    private var isHoldingDelete = false
    private var deleteAutoRepeatFired = false  // suppress extra delete on lift after auto-repeat
    private var isHoldingSpace = false
    private var isHoldingEnter = false
    private var isHoldingSwipeDelete = false  // true while finger held after swipe-delete
    private var deleteSession = 0  // incremented each delete press to cancel stale repeats
    private var dispatchDownTime = 0L              // time of ACTION_DOWN in dispatchTouchEvent
    private var spaceSwiping = false          // true when space-hold-swipe is active
    private var spaceSwipeLastX = 0f
    private val CURSOR_STEP_PX = 40f         // px per cursor move step
    private val SIDE_PAD get() = 0  // full width keyboard
    private val deleteRepeatRunnable = object : Runnable {
        override fun run() { if (isHoldingDelete) { service.deleteChar(); deleteAutoRepeatFired = true; deleteHandler.postDelayed(this, 60) } }
    }

    private var swipeDeleteInterval = 600L
    private val deleteRepeatWordRunnable = object : Runnable {
        override fun run() {
            if (!isHoldingSwipeDelete) return
            service.deleteWord()
            swipeDeleteInterval = (swipeDeleteInterval - 80L).coerceAtLeast(150L)
            deleteHandler.postDelayed(this, swipeDeleteInterval)
        }
    }

    // Clear delete/space/enter hold state and their repeat callbacks (owner scoped by holdPid)
    private fun clearHoldStates() {
        isHoldingDelete=false; isHoldingSwipeDelete=false
        deleteHandler.removeCallbacks(deleteRepeatRunnable); deleteHandler.removeCallbacks(deleteRepeatWordRunnable)
        if (isHoldingSpace) { isHoldingSpace=false; spaceSwiping=false }
        if (isHoldingEnter) isHoldingEnter=false
        invalidate()
    }

    private val longPressRunnable = Runnable {
        val key = longPressKeyField ?: return@Runnable
        val opts = when {
            umlautPopups.containsKey(key.label.lowercase()) -> umlautPopups[key.label.lowercase()]!!
            key.label == "PUNKT" || key.label == "."       -> punktPopups
            else -> null  // regular key: show popup2 with neighbors
        }
        tapPopupHandler.removeCallbacks(tapPopupDismiss)
        // Upgrade tapPopup to popup2 position (higher) for long-press
        val upgradedRef = calcTapPopupRect(key)
        tapPopupRect = upgradedRef
        longPressPid.let { pid -> tapPopups[pid]?.let { tapPopups[pid] = Pair(it.first, upgradedRef) } }
        showingPopup2 = true; isHovering = true  // enables neighbor display
        // Hide neighbor key text (same as hover)
        hoverNeighborLabels.clear()
        val lprRows = if (mode==KeyboardMode.MAIN) mainRows else if (isSymPage2) symbolRows2 else symbolRows
        val lprRi = key.rowIndex
        if (lprRi < lprRows.size) {
            val lprRow = lprRows[lprRi]
            val lprKp = lprRow.indexOf(key.label).takeIf{it>=0} ?: lprRow.indexOf(key.label.lowercase()).takeIf{it>=0} ?: -1
            if (lprKp >= 0) {
                if (lprKp-1 >= 0) hoverNeighborLabels.add(lprRow[lprKp-1])
                if (lprKp+1 < lprRow.size) hoverNeighborLabels.add(lprRow[lprKp+1])
            }
        }
        if (opts == null) {
            // No umlaut opts — just show neighbors via popup2/hover mode
            pointers[longPressPid]?.consumed = true
            invalidate(); return@Runnable
        }
        val opts2 = opts
        popupOptions = opts; isDraggingPopup = true; hideRowsDuringLongPress = true
        rainbowIndex = (rainbowIndex + 1) % rainbowColors.size
        pointers[longPressPid]?.consumed = true
        buildPopupRects(key); invalidate()
    }

    // -------------------------------------------------------------------------
    // Init
    // -------------------------------------------------------------------------
    init {
        val prefs = context.getSharedPreferences("orthokey", android.content.Context.MODE_PRIVATE)
        val saved = prefs.getString(PREFS_KEY, "") ?: ""
        if (saved.isNotEmpty()) recentEmojis.addAll(saved.split("|").filter { it.isNotEmpty() })
        if (recentEmojis.isNotEmpty()) emojiCategoryIndex = 0
        defaultSkinTone = prefs.getInt("default_skin_tone", 0).coerceIn(0, skinTones.size - 1)
    }

    private fun saveRecentEmoji(emoji: String) {
        recentEmojis.remove(emoji); recentEmojis.add(0, emoji)
        while (recentEmojis.size > MAX_RECENT) recentEmojis.removeLast()
        context.getSharedPreferences("orthokey", android.content.Context.MODE_PRIVATE)
            .edit().putString(PREFS_KEY, recentEmojis.joinToString("|")).apply()
    }

    // -------------------------------------------------------------------------
    // Measure / Layout
    // -------------------------------------------------------------------------
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val desired = (w * 0.75f).toInt()
        val h = when (MeasureSpec.getMode(heightMeasureSpec)) {
            MeasureSpec.EXACTLY -> MeasureSpec.getSize(heightMeasureSpec)
            MeasureSpec.AT_MOST -> desired.coerceAtMost(MeasureSpec.getSize(heightMeasureSpec))
            else -> desired
        }
        setMeasuredDimension(w, h)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        if (!typefaceApplied) {
            paintText.typeface = typefaceMain; paintTextDim.typeface = typefaceMain
            paintTextAccent.typeface = typefaceBold
            paintPopupTxt.typeface = typefaceMain; paintTapPopupTxt.typeface = typefaceBold
            paintEmojiTxt.typeface = typefaceMain; typefaceApplied = true
        }
        buildKeyRects(w, h)
    }

    private fun buildKeyRects(w: Int, h: Int) {
        val rects = mutableListOf<KeyRect>()
        when (mode) {
            KeyboardMode.MAIN, KeyboardMode.SYMBOLS -> buildMainRects(rects, w, h)
            KeyboardMode.EMOJI -> buildEmojiRects(rects, w, h)
        }
        keyRects = rects
    }

    private fun buildMainRects(rects: MutableList<KeyRect>, w: Int, h: Int) {
        val rows = if (mode == KeyboardMode.MAIN) mainRows else if (isSymPage2) symbolRows2 else symbolRows
        val pad = SIDE_PAD.toFloat()  // horizontal padding (0 = full width)
        val kbW = w - pad * 2        // usable keyboard width
        bottomBarHeight = h * 0.20f; rowHeightVal = (h - bottomBarHeight) / rows.size
        val tops = mutableListOf<Float>()
        rows.forEachIndexed { ri, row ->
            val y = ri * rowHeightVal; tops += y
            if (row.any { it == "SHIFT" || it == "SYM2" }) {
                val fnW = kbW * 0.14f; val lw = (kbW - fnW*2) / row.count { it!="SHIFT"&&it!="⌫"&&it!="SYM2" }; var x = pad
                row.forEach { lbl -> val kw = if (lbl=="SHIFT"||lbl=="⌫"||lbl=="SYM2") fnW else lw; rects += KeyRect(lbl, RectF(x,y,x+kw,y+rowHeightVal),ri); x+=kw }
            } else {
                val kw = kbW/row.size
                row.forEachIndexed { ci,lbl -> rects += KeyRect(lbl, RectF(pad+ci*kw,y,pad+(ci+1)*kw,y+rowHeightVal),ri) }
            }
        }
        rowTops = tops; bottomBarTop = rows.size * rowHeightVal
        val fnW = kbW*0.13f; val midW = kbW/8f; val spW = kbW-fnW*2-midW*2; var fx = pad
        val keys = if (mode==KeyboardMode.MAIN) listOf("SYM" to fnW,"EMOJI" to midW,"SPACE" to spW,"PUNKT" to midW,"⏎" to fnW)
        else listOf("ABC" to fnW,"EMOJI" to midW,"SPACE" to spW,"PUNKT" to midW,"⏎" to fnW)
        keys.forEach { (lbl,kw) -> rects += KeyRect(lbl, RectF(fx,bottomBarTop,fx+kw,bottomBarTop+bottomBarHeight),99); fx+=kw }
    }

    private fun buildEmojiRects(rects: MutableList<KeyRect>, w: Int, h: Int) {
        bottomBarHeight = h * 0.15f; bottomBarTop = h - bottomBarHeight  // slightly larger
        emojiGridTop = 0f; emojiCellSize = w.toFloat() / EMOJI_COLS
        // Cap row height so tablets/landscape don't get giant emoji rows
        emojiRowHeight = minOf(emojiCellSize * 1.05f, 80f * resources.displayMetrics.density)
        val emojis = currentEmojiList()
        val visRows = ((bottomBarTop / emojiRowHeight) + 2).toInt()
        for (row in 0 until visRows) {
            for (col in 0 until EMOJI_COLS) {
                val idx = row*EMOJI_COLS+col; if (idx>=emojis.size) break
                val x = col*emojiCellSize; val y = emojiGridTop+row*emojiRowHeight-emojiScrollOffset
                rects += KeyRect(emojis[idx], RectF(x,y,x+emojiCellSize,y+emojiCellSize), row)
            }
        }
        val barBtnW = w*0.12f; val catW = (w-barBtnW*2)/emojiCategories.size
        rects += KeyRect("ABC", RectF(0f,bottomBarTop,barBtnW,h.toFloat()),99)
        emojiCategories.forEachIndexed { i,_ -> val x=barBtnW+i*catW; rects += KeyRect("ECAT_$i", RectF(x,bottomBarTop,x+catW,h.toFloat()),99) }
        rects += KeyRect("⌫", RectF(w-barBtnW,bottomBarTop,w.toFloat(),h.toFloat()),99)
    }

    private fun currentEmojiList() = if (emojiCategoryIndex==0) recentEmojis else emojiCategories.getOrNull(emojiCategoryIndex)?.emojis ?: emptyList()
    private fun maxScrollOffset(emojis: List<String>): Float {
        val totalRows = (emojis.size+EMOJI_COLS-1)/EMOJI_COLS
        return ((totalRows*emojiRowHeight)-(bottomBarTop-emojiGridTop)).coerceAtLeast(0f)
    }

    // -------------------------------------------------------------------------
    // Popup geometry — #6: popup overlaps key (appears slightly above, not fully)
    // -------------------------------------------------------------------------
    // Popup1: lower position (immediate tap feedback)
    private fun calcPopup1Rect(key: KeyRect): RectF {
        val popW = key.rect.width() * 1.3f; val popH = key.rect.height() * 1.1f
        val px = (key.rect.centerX() - popW/2f).coerceIn(0f, width-popW)
        val py = if (key.label=="PUNKT"||key.label==".") (key.rect.top - popH * 1.5f).coerceAtLeast(0f)
        else (key.rect.top - popH * 0.2f).coerceAtLeast(0f)
        return RectF(px, py, px+popW, py+popH)
    }
    // Popup2 / hover: higher position (long-press / hover with neighbors)
    private fun calcTapPopupRect(key: KeyRect): RectF {
        val out = RectF()
        calcTapPopupRectInto(key, out)
        return out
    }
    private fun calcTapPopupRectInto(key: KeyRect, out: RectF) {
        val popW = key.rect.width() * 1.3f; val popH = key.rect.height() * 1.1f
        val px = (key.rect.centerX() - popW/2f).coerceIn(0f, width-popW)
        // PUNKT: shift extra high so its popup matches option popup height
        val py = if (key.label=="PUNKT"||key.label==".") (key.rect.top - popH * 1.5f).coerceAtLeast(0f)
        else (key.rect.top - popH * 0.6f).coerceAtLeast(0f)
        out.set(px, py, px+popW, py+popH)
    }

    private fun buildPopupRects(key: KeyRect) {
        val pw = key.rect.width()*1.3f; val ph = key.rect.height()*1.1f
        val ref = tapPopupRect ?: calcTapPopupRect(key)
        // Store at HIGH position — shift applied during draw
        val sy = ref.top
        val isPunkt = key.label=="PUNKT"||key.label=="."
        if (isPunkt) {
            // Punkt options use same sy as ref (which is already shifted up via calcTapPopupRect)
            val syP = sy
            val lo = popupOptions.take(2); val ro = popupOptions.drop(3)
            val lr = mutableListOf<RectF>(); val rr = mutableListOf<RectF>()
            val step = key.rect.width()
            lo.reversed().forEachIndexed { i, _ ->
                val cx = ref.centerX() - step*(i+1)
                lr.add(0, RectF(cx-pw/2f, syP, cx+pw/2f, syP+ph))
            }
            ro.forEachIndexed { i, _ ->
                val cx = ref.centerX() + step*(i+1)
                rr.add(RectF(cx-pw/2f, syP, cx+pw/2f, syP+ph))
            }
            popupOptions = lo+ro; popupRects = lr+rr; return
        }
        // Regular keys: place options centered at neighbor key positions (overlapping like neighbors)
        // All options go LEFT of ref (umlaut is to the left of the key)
        val step = key.rect.width()
        // Go right if key is in left half of screen, left if in right half
        // Exception: s/ß always goes left (ß should appear left of s)
        val goRight = if (key.label.lowercase() == "s") false else ref.centerX() < width / 2f
        popupRects = popupOptions.mapIndexed { i, _ ->
            val cx = if (goRight) ref.centerX() + step*(i+1) else ref.centerX() - step*(i+1)
            RectF(cx-pw/2f, sy, cx+pw/2f, sy+ph)
        }
    }

    private fun buildEmojiPopupRects(x: Float, y: Float, opts: List<String>) {
        val pw = emojiCellSize*1.15f; val ph = emojiCellSize*1.15f; val g = 4f
        val totalW = opts.size*(pw+g)-g
        // Position: to the right of tap point if space, else center
        var sx = (x - totalW/2f).coerceIn(0f,(width-totalW).coerceAtLeast(0f))
        val sy = (y - ph - 8f).coerceAtLeast(0f)
        emojiPopupRects = opts.map { RectF(sx,sy,sx+pw,sy+ph).also { sx+=pw+g } }
        emojiPopupOpts = opts
    }

    // -------------------------------------------------------------------------
    // Draw
    // -------------------------------------------------------------------------
    override fun onDraw(canvas: Canvas) {
        canvas.drawColor(bgColorMain)
        when (mode) {
            KeyboardMode.MAIN, KeyboardMode.SYMBOLS -> drawMainMode(canvas, width.toFloat())
            KeyboardMode.EMOJI -> {
                val h = height.toFloat()
                val slideY = h * (1f - emojiSlideAnim)
                if (slideY > 0f) {
                    canvas.save()
                    canvas.clipRect(0f, slideY, width.toFloat(), h)
                    canvas.translate(0f, slideY)
                    drawEmojiMode(canvas, width.toFloat(), h)
                    canvas.restore()
                } else {
                    drawEmojiMode(canvas, width.toFloat(), h)
                }
            }
        }
    }

    private fun drawMainMode(canvas: Canvas, w: Float) {
        val rows = if (mode==KeyboardMode.MAIN) mainRows else if (isSymPage2) symbolRows2 else symbolRows
        val ts = rowHeightVal * 0.45f

        if (!hideRowsDuringLongPress) {
            rows.forEachIndexed { ri, _ ->
                val y = ri*rowHeightVal
                paintRowBg.color = if (mode==KeyboardMode.SYMBOLS) when(ri){0->rowColors[0];1->rowColors[1];2->rowColors[2];else->rowColors[3]} else rowColors[ri]
                canvas.drawRect(0f,y,w,y+rowHeightVal,paintRowBg)
                // No row dividers
            }
            // Bottom bar
            canvas.drawRect(0f,bottomBarTop,w,bottomBarTop+bottomBarHeight,paintGapBg)
            keyRects.filter { it.rowIndex==99 }.forEach { key ->
                val bg = if (key.label=="SPACE" || key.label=="⏎") null else paintFnBg
                if (bg != null) {
                    rectBuf.set(key.rect.left+3f,key.rect.top+3f,key.rect.right-3f,key.rect.bottom-3f)
                    canvas.drawRoundRect(rectBuf,8f,8f,bg)
                }
                // Enter: same press feedback as space
                if (key.label=="⏎") {
                    rectBuf.set(key.rect.left+3f,key.rect.top+3f,key.rect.right-3f,key.rect.bottom-3f)
                    val fillColor = if (isHoldingEnter) {
                        val rc = rainbowColors[rainbowIndex]
                        val rf=(rc shr 16 and 0xFF)*0.55f; val gf=(rc shr 8 and 0xFF)*0.55f; val bf=(rc and 0xFF)*0.55f
                        (0xFF shl 24) or (rf.toInt() shl 16) or (gf.toInt() shl 8) or bf.toInt()
                    } else fnKeyColor
                    paintKeyFill.color = fillColor
                    canvas.drawRoundRect(rectBuf, 8f, 8f, paintKeyFill)
                }
                // Space: normal=spaceColor, pressed=current rainbow darkened to 55%
                if (key.label=="SPACE") {
                    rectBuf.set(key.rect.left+3f,key.rect.top+3f,key.rect.right-3f,key.rect.bottom-3f)
                    val fillColor = if (isHoldingSpace) {
                        val rc = rainbowColors[rainbowIndex]
                        val rf=(rc shr 16 and 0xFF)*0.55f; val gf=(rc shr 8 and 0xFF)*0.55f; val bf=(rc and 0xFF)*0.55f
                        (0xFF shl 24) or (rf.toInt() shl 16) or (gf.toInt() shl 8) or bf.toInt()
                    } else spaceColor
                    paintKeyFill.color = fillColor
                    canvas.drawRoundRect(rectBuf, 8f, 8f, paintKeyFill)
                }
            }
        }

        keyRects.forEach { key ->
            if (hideRowsDuringLongPress) return@forEach
            // Shift active: handled via text color + thickness below
            val lbl = getDisplayLabel(key.label)
            val isFn = key.label in listOf("SHIFT","⌫","SYM","ABC","⏎","EMOJI","PUNKT","⬅","➡","SPACE","SYM2")

            // #11: Enter, Punkt, SYM get accentPaint (thicker+brighter)
            val isEnterOrPunkt = key.label in listOf("⏎","PUNKT")
            val isSym = key.label in listOf("SYM","ABC")
            val tp = when { isEnterOrPunkt -> paintTextAccent; isFn -> paintTextDim; else -> paintText }
            // SYM: use paintTextDim but slightly thicker stroke
            if (isSym) { paintTextDim.style=Paint.Style.FILL_AND_STROKE; paintTextDim.strokeWidth=1.4f } else { paintTextDim.style=Paint.Style.FILL; paintTextDim.strokeWidth=0f }
            tp.textSize = when {
                key.label=="SPACE" -> ts*0.6f
                key.label=="⏎" -> ts*1.8f   // big enter symbol
                key.label=="PUNKT" -> ts*0.88f
                isEnterOrPunkt||isSym -> ts*0.85f
                key.label=="SHIFT" -> ts*1.5f  // wider/bigger shift symbol
                key.label=="SYM2" -> ts*0.52f
                isFn -> ts*0.75f
                else -> ts
            }
            // FIX 6: Enter uses accent paint but thinner stroke
            if (key.label == "⏎") {
                paintTextAccent.strokeWidth = 1.2f
            } else if (isEnterOrPunkt) {
                paintTextAccent.strokeWidth = 2.5f
            }
            // FIX 5: Enter centered differently (large glyphs have different baseline)
            val yOff = if (key.label=="⏎") tp.textSize*0.15f else tp.textSize*0.35f
            // FIX 1: hide text of neighbor keys during hover
            val isNeighbor = key.label in hoverNeighborLabels || key.label.lowercase() in hoverNeighborLabels
            if (!isNeighbor) {
                // Shift key: color symbol with rainbow when active
                if (key.label=="SHIFT") {
                    if (isShifted) {
                        // Active: filled rounded background + white symbol
                        val rc = rainbowColors[rainbowIndex]
                        paintShiftBg.color = rc
                        val pad2 = key.rect.height() * 0.18f
                        rectBuf.set(key.rect.left+pad2, key.rect.top+pad2, key.rect.right-pad2, key.rect.bottom-pad2)
                        canvas.drawRoundRect(rectBuf, 10f, 10f, paintShiftBg)
                        paintShiftTxt.apply {
                            color = bgColorMain
                            textAlign = Paint.Align.CENTER; typeface = tp.typeface; textSize = tp.textSize
                            style = Paint.Style.FILL_AND_STROKE; strokeWidth = 2.2f; alpha = 255
                        }
                        canvas.drawText(lbl, key.rect.centerX(), key.rect.centerY()+yOff, paintShiftTxt)
                        // Caps lock indicator: small dot below symbol
                        if (isCapsLock) {
                            paintCapsDot.color = bgColorMain
                            canvas.drawCircle(key.rect.centerX(), key.rect.bottom - pad2*0.9f, pad2*0.28f, paintCapsDot)
                        }
                    } else {
                        paintShiftTxt.apply {
                            color = colorShiftInactive
                            textAlign = Paint.Align.CENTER; typeface = tp.typeface; textSize = tp.textSize
                            style = Paint.Style.FILL_AND_STROKE; strokeWidth = 2.2f; alpha = 255
                        }
                        canvas.drawText(lbl, key.rect.centerX(), key.rect.centerY()+yOff, paintShiftTxt)
                    }
                } else {
                    canvas.drawText(lbl, key.rect.centerX(), key.rect.centerY()+yOff, tp)
                }
            }
            // No hint labels
        }

        // Tap popups — one per active finger (multi-touch)
        val activePids = pointers.keys.toSet()
        tapPopups.filter { it.key in activePids && !isDraggingPopup }.forEach { (pid, pair) ->
            val (key, pr) = pair
            val lbl = getDisplayLabel(key.label)
            val skipLabels = listOf("SHIFT","⌫","SYM","ABC","⏎","EMOJI","SPACE")
            if (lbl.isNotEmpty() && key.label !in skipLabels) {
                val st = pointers[pid]
                val rc2 = rainbowColors[rainbowIndex]
                val r3=((rc2 shr 16 and 0xFF)*0.5).toInt(); val g3=((rc2 shr 8 and 0xFF)*0.5).toInt(); val b3=((rc2 and 0xFF)*0.5).toInt()
                val dimColor = (0xFF shl 24)or(r3 shl 16)or(g3 shl 8)or b3
                // Neighbor popups first (drawn behind main), then main popup on top
                // Neighbor popups: only during hover (not plain Popup1), skip number row
                if (!isDraggingPopup && isHovering && key.rowIndex != 0) {
                    val rows = if (mode==KeyboardMode.MAIN) mainRows else if (isSymPage2) symbolRows2 else symbolRows
                    val rowIdx = key.rowIndex
                    if (rowIdx < rows.size) {
                        val row = rows[rowIdx]
                        val keyPos = row.indexOf(key.label.lowercase().let{
                            if(isShifted&&mode==KeyboardMode.MAIN) key.label.lowercase() else key.label })
                            .takeIf{it>=0} ?: row.indexOf(key.label).takeIf{it>=0} ?: -1
                        val neighborOffsets = listOf(-1, 1)
                        neighborOffsets.forEach { offset ->
                            val nPos = keyPos + offset
                            if (nPos >= 0 && nPos < row.size) {
                                val nLabel = row[nPos]
                                if (nLabel !in skipLabels && nLabel != "SHIFT" && nLabel != "⌫") {
                                    val nKey = keyRects.firstOrNull { it.rowIndex == rowIdx && it.label == nLabel }
                                    if (nKey != null) {
                                        calcTapPopupRectInto(nKey, rectN)
                                        rectS.set(rectN.left, rectN.top + rectN.height()*0.18f, rectN.right, rectN.bottom + rectN.height()*0.18f)
                                        val nr = (rc2 shr 16 and 0xFF); val ng = (rc2 shr 8 and 0xFF); val nb = (rc2 and 0xFF)
                                        val neighborColor = (0x99 shl 24)or((nr/3) shl 16)or((ng/3) shl 8)or(nb/3)
                                        paintTapPopup.color = neighborColor
                                        canvas.drawRoundRect(rectS,12f,12f,paintTapPopup)
                                        paintDynTxt.apply { color = Color.WHITE; textAlign = Paint.Align.CENTER; typeface = paintTapPopupTxt.typeface; alpha = 153; textSize = rectS.height()*0.55f }
                                        canvas.drawText(getDisplayLabel(nLabel), rectS.centerX(), rectS.centerY()+rectS.height()*0.55f*0.35f, paintDynTxt)
                                    }
                                }
                            }
                        }
                    }
                }
                // Main popup drawn LAST so it's always on top of neighbors
                paintTapPopup.color = rc2
                canvas.drawRoundRect(pr,12f,12f,paintTapPopup)
                paintTapPopupTxt.textSize = pr.height()*0.55f
                canvas.drawText(lbl,pr.centerX(),pr.centerY()+paintTapPopupTxt.textSize*0.35f,paintTapPopupTxt)
                // tapPopupForLongPress drawn below, after hi is computed
            }
        }

        // Long press popup + tap popup (drawn together so selected is always on top)
        if (isDraggingPopup) {
            val tx = pointers.values.firstOrNull()?.currentX ?: -1f
            val rc = rainbowColors[rainbowIndex]
            val r2=((rc shr 16 and 0xFF)*0.5).toInt(); val g2=((rc shr 8 and 0xFF)*0.5).toInt(); val b2=((rc and 0xFF)*0.5).toInt()
            val dimBgColor = (0x80 shl 24)or(r2 shl 16)or(g2 shl 8)or b2
            val isPunktKey = longPressKeyField?.label.let{it=="PUNKT"||it=="."}
            val tapRef = tapPopupRect ?: longPressKeyField?.rect; val ok = longPressKeyField
            val lp = popupRects.indices.filter { tapRef!=null&&popupRects[it].centerX()<tapRef.left }
            val rp = popupRects.indices.filter { tapRef!=null&&popupRects[it].centerX()>tapRef.right }
            val hi = if (ok!=null&&tx>=0) when {
                tx<ok.rect.left&&lp.isNotEmpty()  -> lp.minByOrNull{Math.abs(popupRects[it].centerX()-tx)}?:-1
                tx>ok.rect.right&&rp.isNotEmpty() -> rp.minByOrNull{Math.abs(popupRects[it].centerX()-tx)}?:-1
                else -> -1 } else -1
            // hi==-1 means main key (tap popup) is selected; hi>=0 means option popup i is selected

            val ph0 = if (popupRects.isNotEmpty()) popupRects[0].height() else (tapPopupRect?.height() ?: 40f)
            val H1 = ph0 * 0.15f   // selected vertical shift (from stored HIGH position)
            val H2 = ph0 * 0.40f   // non-selected shift
            val H3 = ph0 * 0.62f   // ghost shift (Punkt only)

            val selCenterX = if (hi>=0) popupRects[hi].centerX()
            else (tapPopupRect?.centerX() ?: longPressKeyField?.rect?.centerX() ?: -1f)
            val kw = longPressKeyField?.rect?.width() ?: ph0

            // Build list of all items: (-1=tap popup) + (0..n = option popups)
            // Compute tier for each, then draw back-to-front
            data class PopupItem(val idx: Int, val rect: RectF, val label: String, val tier: Int)
            val items = mutableListOf<PopupItem>()

            // Tap popup item
            val tapPr = tapPopupRect
            if (tapPr != null && !isPunktKey) {
                val mainSelected = (hi == -1)
                items.add(PopupItem(-1, tapPr, getDisplayLabel(longPressKeyField?.label ?: ""), if(mainSelected) 0 else 1))
            } else if (tapPr != null && isPunktKey) {
                val dotDist = if (hi>=0) abs(tapPr.centerX()-selCenterX)/kw else 0f
                val tier = when { hi==-1->0; dotDist<=1.2f->1; else->2 }
                items.add(PopupItem(-1, tapPr, getDisplayLabel(longPressKeyField?.label ?: ""), tier))
            }
            // Option popup items
            popupRects.forEachIndexed { i, r ->
                val tier = if (isPunktKey) {
                    val dist = if (selCenterX<0) 1f else abs(r.centerX()-selCenterX)/kw
                    when { i==hi->0; dist<=1.2f->1; else->2 }
                } else { if (i==hi) 0 else 1 }
                items.add(PopupItem(i, r, popupOptions[i], tier))
            }

            // Sort: tier2 first (back), tier1 next, tier0 (selected) last (front)
            items.sortByDescending { it.tier }  // tier2 first, tier0 last

            items.forEach { item ->
                val displayLabel = if (isShifted && mode==KeyboardMode.MAIN && item.label.length==1 && item.label[0].isLetter()) item.label.uppercase() else item.label
                val yShift = when(item.tier) { 0->H1; 1->H2; else->H3 }
                rectBuf.set(item.rect.left, item.rect.top+yShift, item.rect.right, item.rect.bottom+yShift)
                when (item.tier) {
                    0 -> {  // Selected: full color, fully opaque, always on top
                        paintKeyFill.color = rc
                        canvas.drawRoundRect(rectBuf, 10f, 10f, paintKeyFill)
                        paintDynTxt.apply { color = Color.WHITE; textAlign = Paint.Align.CENTER; typeface = paintTapPopupTxt.typeface; alpha = 255; textSize = rectBuf.height()*0.55f }
                        canvas.drawText(displayLabel, rectBuf.centerX(), rectBuf.centerY()+rectBuf.height()*0.55f*0.35f, paintDynTxt)
                    }
                    1 -> {  // Dim: darker, semi-transparent
                        paintKeyFill.color = dimBgColor
                        canvas.drawRoundRect(rectBuf, 10f, 10f, paintKeyFill)
                        paintDynTxt.apply { color = Color.WHITE; textAlign = Paint.Align.CENTER; typeface = paintTapPopupTxt.typeface; alpha = 0xCC; textSize = rectBuf.height()*0.55f }
                        canvas.drawText(displayLabel, rectBuf.centerX(), rectBuf.centerY()+rectBuf.height()*0.55f*0.35f, paintDynTxt)
                    }
                    else -> {  // Ghost: no background, text only (Punkt tier3)
                        paintDynTxt.apply { color = Color.WHITE; textAlign = Paint.Align.CENTER; typeface = paintTapPopupTxt.typeface; alpha = 0x99; textSize = rectBuf.height()*0.55f }
                        canvas.drawText(displayLabel, rectBuf.centerX(), rectBuf.centerY()+rectBuf.height()*0.55f*0.35f, paintDynTxt)
                    }
                }
            }
        }
    }

    private fun drawEmojiMode(canvas: Canvas, w: Float, h: Float) {
        val emojis = currentEmojiList()
        canvas.save(); canvas.clipRect(0f,emojiGridTop,w,bottomBarTop)
        // Flat background
        paintEmojiUi.color = rowColors[0]
        canvas.drawRect(0f, emojiGridTop, w, bottomBarTop, paintEmojiUi)
        // Apply drag or slide offset
        val drawOffset = catDragOffset + catSlideOffset
        canvas.translate(drawOffset, 0f)
        paintEmoji.textSize = emojiCellSize*0.48f  // smaller emoji
        emojis.forEachIndexed { idx,emoji ->
            val col=idx%EMOJI_COLS; val row=idx/EMOJI_COLS
            val cx=col*emojiCellSize+emojiCellSize/2f
            val cy=emojiGridTop+row*emojiRowHeight-emojiScrollOffset+emojiRowHeight*0.72f
            if (cy<emojiGridTop-emojiRowHeight||cy>bottomBarTop+emojiRowHeight) return@forEachIndexed
            val display = if (emoji in skinToneBase) withSkinTone(emoji, defaultSkinTone) else emoji
            canvas.drawText(display,cx,cy,paintEmoji)
        }
        canvas.restore()
        // Draw adjacent page during drag/slide
        val adjOffset = catDragOffset + catSlideOffset
        if (abs(adjOffset) > 1f) {
            val adjIdx = if (catDragNextIdx >= 0) catDragNextIdx else -1
            if (adjIdx >= 0 && adjIdx != emojiCategoryIndex) {
                val adjEmojis = if (adjIdx==0) recentEmojis else emojiCategories.getOrNull(adjIdx)?.emojis ?: emptyList()
                val adjXOff = adjOffset + if(adjOffset<0) width.toFloat() else -width.toFloat()
                canvas.save(); canvas.clipRect(0f,emojiGridTop,width.toFloat(),bottomBarTop)
                canvas.translate(adjXOff, 0f)
                paintEmoji.textSize = emojiCellSize*0.48f
                adjEmojis.forEachIndexed { idx,emoji ->
                    val col=idx%EMOJI_COLS; val row=idx/EMOJI_COLS
                    val cx=col*emojiCellSize+emojiCellSize/2f
                    val cy=emojiGridTop+row*emojiRowHeight+emojiRowHeight*0.72f
                    if (cy<emojiGridTop-emojiRowHeight||cy>bottomBarTop+emojiRowHeight) return@forEachIndexed
                    val display = if (emoji in skinToneBase) withSkinTone(emoji, defaultSkinTone) else emoji
                    canvas.drawText(display,cx,cy,paintEmoji)
                }
                canvas.restore()
            }
        }

        // Bottom bar
        paintEmojiUi.color = Color.parseColor("#0f2333")
        canvas.drawRect(0f,bottomBarTop,w,h,paintEmojiUi)
        val barBtnW = w*0.12f; val catW = (w-barBtnW*2)/emojiCategories.size

        // ABC
        paintEmojiTxt.textSize = bottomBarHeight*0.32f
        canvas.drawText("ABC",barBtnW/2f,bottomBarTop+(h-bottomBarTop)/2f+paintEmojiTxt.textSize*0.35f,paintEmojiTxt)

        // Category tabs — #4: color-neutral, just emoji icon
        emojiCategories.forEachIndexed { i,cat ->
            val cx = barBtnW+i*catW+catW/2f; val cy = bottomBarTop+(h-bottomBarTop)/2f
            if (i==emojiCategoryIndex) {
                paintEmojiUi.color = Color.parseColor("#1a4060")
                canvas.drawRect(barBtnW+i*catW,bottomBarTop,barBtnW+(i+1)*catW,h,paintEmojiUi)
                paintEmojiUi.color = rainbowColors[rainbowIndex]
                canvas.drawRect(barBtnW+i*catW+2f,h-3f,barBtnW+(i+1)*catW-2f,h,paintEmojiUi)
            }
            paintEmoji.textSize = bottomBarHeight*0.42f
            // #4: dim non-selected tabs slightly
            paintEmoji.alpha = if (i==emojiCategoryIndex) 255 else 160
            canvas.drawText(cat.icon,cx,cy+paintEmoji.textSize*0.35f,paintEmoji)
            paintEmoji.alpha = 255
        }

        // Delete
        paintEmojiTxt.textSize = bottomBarHeight*0.38f
        canvas.drawText("⌫",w-barBtnW/2f,bottomBarTop+(h-bottomBarTop)/2f+paintEmojiTxt.textSize*0.35f,paintEmojiTxt)

        // Skin tone popup — swipe to select, like Punkt popup
        if (showingEmojiPopup && emojiPopupRects.isNotEmpty()) {
            val rc = rainbowColors[rainbowIndex]
            val r2=((rc shr 16 and 0xFF)*0.5).toInt(); val g2=((rc shr 8 and 0xFF)*0.5).toInt(); val b2=((rc and 0xFF)*0.5).toInt()
            val bgDim = (0xFF shl 24)or(r2 shl 16)or(g2 shl 8)or b2
            // Side popups only (no background box over the grid cell)
            val selI = bestEmojiPopupIdx(emojiCurrentFingerX)
            emojiPopupRects.forEachIndexed { i,r ->
                paintPopupDyn.color = if(i==selI) rc else bgDim
                canvas.drawRoundRect(r,10f,10f,paintPopupDyn)
                paintEmoji.textSize = r.height()*0.6f
                canvas.drawText(emojiPopupOpts[i],r.centerX(),r.centerY()+paintEmoji.textSize*0.35f,paintEmoji)
            }
        }
    }

    private fun getDisplayLabel(l: String) = when(l) {
        "SHIFT"->"⇧"; "SYM2"->if(isSymPage2)"1#!" else "=\\<"; "⌫"->"⌫"; "⏎"->"↵"
        "SYM"->"!#1"; "ABC"->"ABC"; "SPACE"->""; "EMOJI"->"☺"; "PUNKT"->"."
        else->if(isShifted&&mode==KeyboardMode.MAIN) l.uppercase() else l
    }

    // -------------------------------------------------------------------------
    // Touch — Main
    // -------------------------------------------------------------------------
    override fun dispatchTouchEvent(e: MotionEvent): Boolean {
        if (e.actionMasked == MotionEvent.ACTION_DOWN) {
            dispatchDownTime = System.currentTimeMillis()
            requestUnbufferedDispatch(e)
            // For edge keys: set popup immediately in dispatchTouchEvent (fires before onTouchEvent)
            // This eliminates the last remaining visual delay at screen edges
            if (mode != KeyboardMode.EMOJI) {
                val x = e.getX(0); val y = e.getY(0)
                val skipLabels = listOf("SHIFT","⌫","SYM","ABC","⏎","EMOJI","SPACE","PUNKT")
                val key = findKey(x, y)
                if (key != null && key.label !in skipLabels) {
                    val isEdgeKey = key.rect.left < 12f || key.rect.right > width - 12f
                    if (isEdgeKey && !isDraggingPopup) {
                        val pid = e.getPointerId(0)
                        val tpr = calcPopup1Rect(key)
                        tapPopups[pid] = Pair(key, tpr)
                        tapPopupKey = key; tapPopupRect = calcTapPopupRect(key)
                        tapPopupHandler.removeCallbacks(tapPopupDismiss)
                        invalidate()
                    }
                }
            }
        } else if (e.actionMasked == MotionEvent.ACTION_UP) {
            requestUnbufferedDispatch(e)
        }
        return super.dispatchTouchEvent(e)
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (mode==KeyboardMode.EMOJI) return handleEmojiTouch(e)
        val pi=e.actionIndex; val pid=e.getPointerId(pi)
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                val x=e.getX(pi); val y=e.getY(pi)
                pointers[pid] = PointerState(x,y,System.currentTimeMillis(),x,y)
                if (e.actionMasked==MotionEvent.ACTION_DOWN) {
                    // New gesture: fresh ownership state (prevents stale long-press refs)
                    holdPid=pid
                    longPressKeyField=null; longPressPid=-1
                }
                if (!isDraggingPopup) {
                    val key=findKey(x,y)
                    if (key!=null) {
                        val tpr=calcPopup1Rect(key)  // Popup1: lower, immediate
                        tapPopups[pid]=Pair(key,tpr)
                        // Shared popup refs belong to the primary (hold-owning) pointer only
                        if (pid==holdPid) { tapPopupKey=key;tapPopupRect=calcTapPopupRect(key) }
                        isHovering=false; showingPopup2=false
                        tapPopupHandler.removeCallbacks(tapPopupDismiss);invalidate()
                    }
                    if (e.actionMasked==MotionEvent.ACTION_DOWN) when {
                        key?.label=="⌫"->{isHoldingDelete=true;deleteAutoRepeatFired=false;deleteSession++;val s=deleteSession;deleteHandler.removeCallbacks(deleteRepeatRunnable);deleteHandler.postDelayed({if(isHoldingDelete&&deleteSession==s)deleteHandler.post(deleteRepeatRunnable)},500)}
                        key?.label=="SPACE"->{isHoldingSpace=true;spaceSwipeLastX=x;spaceSwiping=false;invalidate()}
                        key?.label=="⏎"->{isHoldingEnter=true;invalidate()}
                        key!=null&&key.label !in listOf("SHIFT","SYM2","⌫","SYM","ABC","⏎","EMOJI","SPACE","PUNKT",".")->{
                            longPressKeyField=key; longPressPid=pid
                            val elapsed = System.currentTimeMillis() - dispatchDownTime
                            longPressHandler.postDelayed(longPressRunnable, (LONG_MS - elapsed).coerceAtLeast(0L))
                        }
                        key!=null&&(key.label=="PUNKT"||key.label==".")->{
                            longPressKeyField=key; longPressPid=pid
                            val elapsed = System.currentTimeMillis() - dispatchDownTime
                            longPressHandler.postDelayed(longPressRunnable, (LONG_MS - elapsed).coerceAtLeast(0L))
                        }
                    }
                }
            }
            MotionEvent.ACTION_MOVE -> {
                for (i in 0 until e.pointerCount) {
                    val id=e.getPointerId(i); val st=pointers[id]?:continue
                    st.currentX=e.getX(i); st.currentY=e.getY(i)
                    val dx=st.currentX-st.startX; val dy=st.currentY-st.startY
                    if (abs(dx)>TAP_PX||abs(dy)>TAP_PX) {
                        if (abs(dx)>40f||abs(dy)>40f) longPressHandler.removeCallbacks(longPressRunnable)
                        if (!isDraggingPopup) {
                            // Hover — use Popup2 style (higher, with neighbors)
                            val hoveredKey = findKey(st.currentX, st.currentY)
                            if (hoveredKey != null && hoveredKey.label != tapPopupKey?.label &&
                                hoveredKey.label !in listOf("SHIFT","⌫","SYM","ABC","⏎","EMOJI","SPACE","PUNKT")) {
                                isHovering = true; showingPopup2 = true
                                val tpr = calcTapPopupRect(hoveredKey)  // Popup2: higher
                                tapPopups[id] = Pair(hoveredKey, tpr)
                                if (id==holdPid) { tapPopupKey = hoveredKey; tapPopupRect = tpr }
                                rainbowIndex = (rainbowIndex + 1) % rainbowColors.size
                                // Track neighbors to hide their text
                                hoverNeighborLabels.clear()
                                val rows2 = if (mode==KeyboardMode.MAIN) mainRows else if (isSymPage2) symbolRows2 else symbolRows
                                val ri2 = hoveredKey.rowIndex
                                if (ri2 < rows2.size) {
                                    val row2 = rows2[ri2]
                                    val kp2 = row2.indexOf(hoveredKey.label).takeIf{it>=0}
                                        ?: row2.indexOf(hoveredKey.label.lowercase()).takeIf{it>=0} ?: -1
                                    if (kp2 >= 0) {
                                        if (kp2-1 >= 0) hoverNeighborLabels.add(row2[kp2-1])
                                        if (kp2+1 < row2.size) hoverNeighborLabels.add(row2[kp2+1])
                                    }
                                }
                            } else if (hoveredKey == null) {
                                tapPopups.remove(id)
                                if (id==holdPid) { tapPopupKey = null; tapPopupRect = null }
                                hoverNeighborLabels.clear()
                            }
                        }
                    }
                    // Space swipe → move cursor (only the hold-owning pointer may drive it)
                    if (id==holdPid && isHoldingSpace && !spaceSwiping && abs(st.currentX - st.startX) > TAP_PX) {
                        spaceSwiping = true
                        st.consumed = true
                        spaceSwipeLastX = st.currentX
                    }
                    if (spaceSwiping && id==holdPid) {
                        val delta = st.currentX - spaceSwipeLastX
                        if (abs(delta) >= CURSOR_STEP_PX) {
                            val steps = (delta / CURSOR_STEP_PX).toInt()
                            val ic = service.currentInputConnection
                            if (ic != null) {
                                // Use getExtractedText to find cursor position and clamp to text bounds
                                val extracted = ic.getExtractedText(android.view.inputmethod.ExtractedTextRequest(), 0)
                                if (extracted != null && extracted.selectionStart >= 0 && extracted.text != null) {
                                    val textLen = extracted.text?.length ?: 0
                                    val curPos = extracted.startOffset + extracted.selectionStart
                                    val newPos = (curPos + steps).coerceIn(0, textLen)
                                    if (newPos != curPos) {
                                        ic.setSelection(newPos, newPos)
                                    }
                                }
                            }
                            spaceSwipeLastX += steps * CURSOR_STEP_PX
                        }
                        invalidate(); continue
                    }
                    if (dx>st.maxRightOffset) st.maxRightOffset=dx
                    if (isDraggingPopup){invalidate();continue}
                    if (!st.swipeHandled&&!st.consumed&&dx<-SWIPE_PX&&abs(dx)>abs(dy)*1.5f&&st.maxRightOffset<TAP_PX){
                        st.swipeHandled=true;st.consumed=true;tapPopups.clear();tapPopupKey=null;tapPopupRect=null
                        service.deleteWord()
                        // Start repeating word delete while finger stays held
                        isHoldingSwipeDelete=true; swipeDeletePid=id
                        swipeDeleteInterval = 600L
                        deleteHandler.postDelayed(deleteRepeatWordRunnable, 600)
                    }
                }
                invalidate()
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                val x=e.getX(pi); val y=e.getY(pi); val st=pointers.remove(pid)?:return true
                val isLastUp = e.actionMasked == MotionEvent.ACTION_UP

                // Per-pointer ownership: each lifted pointer cleans up only its own state,
                // so a first-lifted finger still commits its key and never cancels another
                // finger's hold or long-press.
                if (pid == longPressPid) longPressHandler.removeCallbacks(longPressRunnable)
                if (pid == holdPid) { clearHoldStates(); holdPid=-1 }
                if (pid == swipeDeletePid) {
                    isHoldingSwipeDelete=false; swipeDeletePid=-1
                    deleteHandler.removeCallbacks(deleteRepeatWordRunnable)
                }
                if (isDraggingPopup && pid == longPressPid) {
                    val key=longPressKeyField
                    if (key!=null) {
                        // Compute hi same way as draw: which option is highlighted?
                        val ref=tapPopupRect?:key.rect
                        val lp=popupRects.indices.filter{popupRects[it].centerX()<ref.left}
                        val rp=popupRects.indices.filter{popupRects[it].centerX()>ref.right}
                        val hi = when {
                            x<key.rect.left&&lp.isNotEmpty() -> lp.minByOrNull{abs(popupRects[it].centerX()-x)}?:-1
                            x>key.rect.right&&rp.isNotEmpty() -> rp.minByOrNull{abs(popupRects[it].centerX()-x)}?:-1
                            else -> -1
                        }
                        if (hi>=0) {
                            // Swiped to an option popup
                            val opt=popupOptions[hi]
                            service.commitText(if(isShifted) opt.uppercase() else opt)
                            if(isShifted&&!isCapsLock) isShifted=false
                        } else {
                            // No swipe: hi==-1 means base key is selected → commit base key
                            val lbl=getDisplayLabel(key.label)
                            service.commitText(if(isShifted&&mode==KeyboardMode.MAIN) lbl.uppercase() else lbl)
                            if(isShifted&&!isCapsLock) isShifted=false
                        }
                        rainbowIndex=(rainbowIndex+1)%rainbowColors.size
                    }
                    longPressKeyField=null; longPressPid=-1
                    closePopup(); tapPopupKey=null; tapPopupRect=null
                    invalidate()
                    return true
                }
                val skipPopup = listOf("SHIFT","⌫","SYM","ABC","⏎","EMOJI","SPACE","PUNKT")
                if (!st.consumed && !st.swipeHandled) {
                    val dx=abs(x-st.startX); val dy=abs(y-st.startY)
                    if (dx<TAP_PX&&dy<TAP_PX) {
                        val tappedKey = findKey(x,y)
                        if (tappedKey!=null) {
                            // C6: suppress the extra delete on lift when auto-repeat already fired
                            if (!(tappedKey.label=="⌫" && deleteAutoRepeatFired)) handleKeyPress(tappedKey.label)
                            // Edge key: keep popup visible for 80ms after lift
                            val isEdgeKey = tappedKey.label !in skipPopup &&
                                    (tappedKey.rect.left < 8f || tappedKey.rect.right > width - 8f)
                            if (isEdgeKey) {
                                tapPopupHandler.removeCallbacks(tapPopupDismiss)
                                tapPopupHandler.postDelayed(tapPopupDismiss, 80)
                                hoverNeighborLabels.clear(); isHovering=false; showingPopup2=false
                                invalidate()
                                return true
                            }
                        }
                    } else {
                        val hovered = findKey(x, y)
                        if (hovered != null && hovered.label !in skipPopup) {
                            handleKeyPress(hovered.label)
                        }
                    }
                } else if (!isDraggingPopup && longPressKeyField != null && !st.swipeHandled) {
                    val hovered = findKey(x, y)
                    val target = if (hovered != null && hovered.label !in skipPopup) hovered
                    else longPressKeyField!!
                    handleKeyPress(target.label)
                    longPressKeyField = null
                }
                if (pid == longPressPid) { longPressKeyField=null; longPressPid=-1 }
                // Dismiss popup immediately on finger lift
                tapPopups.remove(pid)
                if (isLastUp) {
                    hoverNeighborLabels.clear(); isHovering=false; showingPopup2=false
                    tapPopupHandler.removeCallbacks(tapPopupDismiss); tapPopupKey=null; tapPopupRect=null
                }
                invalidate()
            }
            MotionEvent.ACTION_CANCEL -> {
                longPressHandler.removeCallbacks(longPressRunnable)
                longPressKeyField=null; longPressPid=-1
                clearHoldStates(); holdPid=-1
                isHoldingSwipeDelete=false; swipeDeletePid=-1
                deleteAutoRepeatFired=false
                tapPopupHandler.removeCallbacks(tapPopupDismiss);tapPopupKey=null;tapPopupRect=null;tapPopups.clear();hoverNeighborLabels.clear();isHovering=false;showingPopup2=false
                pointers.clear();closePopup()
            }
        }
        return true
    }

    // -------------------------------------------------------------------------
    // Touch — Emoji
    // -------------------------------------------------------------------------
    private fun handleEmojiTouch(e: MotionEvent): Boolean {
        val pi=e.actionIndex
        val pid=e.getPointerId(pi)
        val x=e.getX(pi); val y=e.getY(pi)
        if (showingEmojiPopup) {
            when (e.actionMasked) {
                MotionEvent.ACTION_MOVE -> {
                    emojiCurrentFingerX = x  // FIX 3: track finger for live highlight
                    invalidate()
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                    // Only the gesture-owning finger commits/closes the popup; a secondary
                    // lift leaves it open for the owner.
                    if (pid == emojiGesturePid) {
                        val selIdx = bestEmojiPopupIdx(emojiCurrentFingerX)
                        if (selIdx >= 0) commitSkinTone(emojiPopupOpts[selIdx], selIdx)
                        showingEmojiPopup=false; isDraggingEmojiPopup=false
                        emojiTouchScrolling=false; emojiScrollVelocity=0f
                        emojiGesturePid=-1
                        invalidate()
                    }
                }
            }
            return true
        }
        when (e.actionMasked) {
            MotionEvent.ACTION_POINTER_DOWN -> {
                // #7: multi-touch - treat secondary pointer as a tap if not scrolling
                if (!emojiTouchScrolling&&!isDraggingEmojiPopup) handleEmojiTap(x,y)
            }
            MotionEvent.ACTION_DOWN -> {
                // C1: stop any running fling/slide by zeroing state (postOnAnimation runnables self-terminate)
                emojiScrollVelocity=0f; isCatSliding=false; catSlideOffset=0f; catSlideVelocity=0f
                emojiGesturePid=pid
                emojiTouchStartX=x; emojiTouchStartY=y; lastScrollY=y; lastScrollTime=System.currentTimeMillis(); emojiTouchScrolling=false
                if (y in emojiGridTop..bottomBarTop) {
                    emojiLongPressX=x; emojiLongPressY=y
                    val emoji=emojiAtCoord(x,y)
                    if (emoji!=null&&emoji in skinToneBase) {
                        emojiLongPressHandler.postDelayed({
                            if (!emojiTouchScrolling) {
                                // #4: show skin tone popup like main keyboard long-press
                                emojiPopupBase=emoji
                                emojiCurrentFingerX=emojiLongPressX
                                buildEmojiPopupRects(emojiLongPressX,emojiLongPressY,skinToneVariants(emoji))
                                showingEmojiPopup=true; isDraggingEmojiPopup=true
                                rainbowIndex=(rainbowIndex+1)%rainbowColors.size
                                invalidate()
                            }
                        }, EMOJI_LONG_MS)
                    }
                } else if (y>bottomBarTop) {
                    // Auto-repeat for delete in emoji mode
                    val barBtnW=width*0.12f
                    if (x>width-barBtnW) {
                        isHoldingDelete=true;deleteAutoRepeatFired=false;deleteSession++;val es=deleteSession
                        deleteHandler.removeCallbacks(deleteRepeatEmojiRunnable);deleteHandler.postDelayed({if(isHoldingDelete&&deleteSession==es)deleteHandler.post(deleteRepeatEmojiRunnable)},500)
                    }
                }
            }
            MotionEvent.ACTION_MOVE -> {
                if (isDraggingEmojiPopup) {
                    emojiCurrentFingerX = x  // track finger for popup highlight
                    invalidate(); return true
                }
                val totalDx = x - emojiTouchStartX
                val totalDy = y - emojiTouchStartY
                val dy = y - lastScrollY
                // Detect direction once
                if (!emojiTouchScrolling && !catDragActive && abs(totalDx) > TAP_PX) {
                    if (abs(totalDx) > abs(totalDy) * 0.8f) {
                        // Horizontal swipe — start category drag
                        catDragActive = true
                        catDragStartX = emojiTouchStartX
                        catDragNextIdx = if (totalDx < 0) (emojiCategoryIndex+1).coerceAtMost(emojiCategories.size-1)
                        else (emojiCategoryIndex-1).coerceAtLeast(0)
                        emojiLongPressHandler.removeCallbacksAndMessages(null)
                    } else {
                        emojiLongPressHandler.removeCallbacksAndMessages(null)
                    }
                }
                if (!emojiTouchScrolling && !catDragActive && abs(totalDy) > TAP_PX) {
                    emojiTouchScrolling = true
                    emojiLongPressHandler.removeCallbacksAndMessages(null)
                }
                if (catDragActive) {
                    catDragOffset = totalDx
                    invalidate(); lastScrollY=y; lastScrollTime=System.currentTimeMillis(); return true
                }
                if (emojiTouchScrolling) {
                    val now=System.currentTimeMillis(); val dt=(now-lastScrollTime).coerceAtLeast(1)
                    emojiScrollVelocity=-dy/dt*16f
                    emojiScrollOffset=(emojiScrollOffset-dy).coerceIn(0f,maxScrollOffset(currentEmojiList()))
                    buildKeyRects(width,height); invalidate()
                }
                lastScrollY=y; lastScrollTime=System.currentTimeMillis()
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                // Secondary finger lift: nothing to clean up (its tap was handled on POINTER_DOWN)
                if (pid != emojiGesturePid) return true
                emojiGesturePid=-1
                emojiLongPressHandler.removeCallbacksAndMessages(null)
                isHoldingDelete=false; deleteHandler.removeCallbacks(deleteRepeatEmojiRunnable)
                if (catDragActive) {
                    catDragActive = false
                    val threshold = if (System.currentTimeMillis()-lastScrollTime < 200) width*0.12f else width*0.28f
                    if ((abs(catDragOffset) > threshold || abs(catDragOffset) > width*0.1f && abs(x-emojiTouchStartX)/((System.currentTimeMillis()-lastScrollTime+1)) > 0.8f) && catDragNextIdx >= 0 && catDragNextIdx != emojiCategoryIndex) {
                        // Snap forward: current page continues sliding out, new page slides in
                        // catSlideOffset picks up from catDragOffset and continues to ±width
                        catSnapForward = true
                        catSlideOffset = catDragOffset  // start where drag left off
                        val snapDir = if (catDragOffset < 0) -1 else 1
                        val remaining = snapDir * width.toFloat() - catDragOffset
                        catSlideVelocity = remaining * (1f - CAT_SLIDE_FRICTION) * 1.2f  // spring toward target
                        isCatSliding = true
                        postOnAnimation(catSlideRunnable)
                    } else {
                        // Snap back: animate back to 0
                        catSnapForward = false
                        catSlideOffset = catDragOffset
                        catSlideVelocity = -catDragOffset * (1f - CAT_SLIDE_FRICTION) * 1.2f  // spring back to 0
                        isCatSliding = true
                        catDragNextIdx = -1
                        postOnAnimation(catSlideRunnable)
                    }
                    catDragOffset = 0f
                    invalidate(); return true
                }
                if (emojiTouchScrolling&&abs(emojiScrollVelocity)>1f) postOnAnimation(flingRunnable)
                if (!emojiTouchScrolling&&abs(x-emojiTouchStartX)<TAP_PX&&abs(y-emojiTouchStartY)<TAP_PX) handleEmojiTap(x,y)
            }
            MotionEvent.ACTION_CANCEL -> {
                emojiLongPressHandler.removeCallbacksAndMessages(null)
                isHoldingDelete=false; deleteHandler.removeCallbacks(deleteRepeatEmojiRunnable); deleteAutoRepeatFired=false
                emojiScrollVelocity=0f; isDraggingEmojiPopup=false; showingEmojiPopup=false
                isCatSliding=false; catSlideOffset=0f; catSlideVelocity=0f
                catDragActive=false; catDragOffset=0f; catDragNextIdx=-1; emojiGesturePid=-1; invalidate()
            }
        }
        return true
    }

    private fun handleEmojiTap(x: Float, y: Float) {
        if (y>bottomBarTop) {
            val barBtnW=width*0.12f; val catW=(width-barBtnW*2)/emojiCategories.size
            when {
                x<barBtnW -> switchMode(KeyboardMode.MAIN)
                x>width-barBtnW -> { if (!deleteAutoRepeatFired) service.deleteEmojiChar() }
                else -> {
                    val idx=((x-barBtnW)/catW).toInt().coerceIn(0,emojiCategories.size-1)
                    if (idx!=emojiCategoryIndex) switchEmojiCategory(idx)
                }
            }
        } else if (y in emojiGridTop..bottomBarTop) {
            val emoji=emojiAtCoord(x,y)?:return
            // #5: single tap sends the emoji with the current default skin tone (what's displayed)
            val toSend = if (emoji in skinToneBase) withSkinTone(emoji, defaultSkinTone) else emoji
            sendEmojiWithAutoSpace(toSend)
            rainbowIndex=(rainbowIndex+1)%rainbowColors.size; invalidate()
        }
    }

    private fun sendEmojiWithAutoSpace(toSend: String) {
        val ic = service.currentInputConnection
        // Auto-space logic: if text already ends with emoji (+space), keep emojis packed
        val before = ic?.getTextBeforeCursor(4, 0)?.toString() ?: ""
        // Use the shared emoji ranges so BMP emoji (⚡❤✨) pack like supplementary ones
        val lastIsEmoji = before.isNotEmpty() && (
                service.isEmojiAt(before, before.length) ||
                (before.last() == ' ' && before.length >= 2 && service.isEmojiAt(before, before.length - 1)))
        if (before.endsWith(" ") && lastIsEmoji) ic?.deleteSurroundingText(1, 0)
        service.commitText(toSend)
        // Add space after emoji
        service.commitText(" ")
        saveRecentEmoji(toSend)
    }

    private fun stripSkinTone(s: String): String {
        val sb = StringBuilder()
        var i = 0
        while (i < s.length) {
            val cp = s.codePointAt(i)
            if (cp !in 0x1F3FB..0x1F3FF) sb.appendCodePoint(cp)
            i += Character.charCount(cp)
        }
        return sb.toString()
    }

    // Commit a skin-tone variant: replace the base emoji if it sits right before the cursor,
    // otherwise append like a normal tap. Remembers the tone as the new default (B5).
    private fun commitSkinTone(chosen: String, toneIdx: Int) {
        defaultSkinTone = toneIdx.coerceIn(0, skinTones.size - 1)
        context.getSharedPreferences("orthokey", android.content.Context.MODE_PRIVATE)
            .edit().putInt("default_skin_tone", defaultSkinTone).apply()
        val ic = service.currentInputConnection
        val before = ic?.getTextBeforeCursor(8, 0)?.toString() ?: ""
        val base = emojiPopupBase
        val hadSpace = before.length > 1 && before.endsWith(" ")
        val core = if (hadSpace) before.dropLast(1) else before
        val bi = java.text.BreakIterator.getCharacterInstance()
        bi.setText(core)
        val end = core.length
        val start = bi.preceding(end).let { if (it == java.text.BreakIterator.DONE) 0 else it }
        val lastCluster = core.substring(start.coerceAtMost(end), end)
        if (lastCluster.isNotEmpty() && stripSkinTone(lastCluster) == stripSkinTone(base)) {
            // base emoji already in the text: replace it, keep one trailing space
            ic?.deleteSurroundingText((core.length - start) + (if (hadSpace) 1 else 0), 0)
            service.commitText(chosen)
            service.commitText(" ")
        } else {
            sendEmojiWithAutoSpace(chosen)
        }
        saveRecentEmoji(chosen)
        rainbowIndex = (rainbowIndex + 1) % rainbowColors.size
    }

    private fun emojiAtCoord(x: Float, y: Float): String? {
        val col=(x/emojiCellSize).toInt().coerceIn(0,EMOJI_COLS-1)
        val rh = if(emojiRowHeight>0f) emojiRowHeight else emojiCellSize  // for tap coord calc
        val row=((y-emojiGridTop+emojiScrollOffset)/rh).toInt()
        return currentEmojiList().getOrNull(row*EMOJI_COLS+col)
    }

    private fun closePopup() { popupOptions=emptyList();popupRects=emptyList();isDraggingPopup=false;hideRowsDuringLongPress=false;showingPopup2=false;isHovering=false;hoverNeighborLabels.clear();tapPopups.clear();tapPopupKey=null;tapPopupRect=null;invalidate() }

    private fun handleKeyPress(label: String) {
        when (label) {
            "⌫"     -> service.deleteChar()
            "⏎"     -> { service.sendEnter(); rainbowIndex=(rainbowIndex+1)%rainbowColors.size; isHoldingEnter=false; invalidate() }
            "SHIFT" -> {
                val now = System.currentTimeMillis()
                if (isShifted && now - lastShiftTapMs < 400) {
                    isCapsLock = true  // double-tap → caps lock
                } else if (isCapsLock) {
                    isCapsLock = false; isShifted = false
                } else {
                    isShifted = !isShifted
                    if (isShifted) rainbowIndex = (rainbowIndex+1) % rainbowColors.size
                }
                lastShiftTapMs = now; invalidate()
            }
            "SYM"   -> { isSymPage2=false; switchMode(KeyboardMode.SYMBOLS) }
            "ABC"   -> { isSymPage2=false; switchMode(KeyboardMode.MAIN) }
            "SPACE" -> { service.commitText(" "); rainbowIndex=(rainbowIndex+1)%rainbowColors.size; isHoldingSpace=false; if(mode==KeyboardMode.SYMBOLS) switchMode(KeyboardMode.MAIN) else invalidate() }
            "EMOJI" -> switchMode(KeyboardMode.EMOJI)
            "SYM2"  -> { isSymPage2=!isSymPage2; buildKeyRects(width,height); invalidate() }
            "PUNKT" -> { service.commitText("."); rainbowIndex=(rainbowIndex+1)%rainbowColors.size }
            else    -> { val txt=if(isShifted&&mode==KeyboardMode.MAIN)label.uppercase() else label; service.commitText(txt); rainbowIndex=(rainbowIndex+1)%rainbowColors.size; if(isShifted&&!isCapsLock){isShifted=false;invalidate()} else invalidate() }
        }
    }

    // Emoji slide animation — uses ValueAnimator for smooth Choreographer-synced frames
    private var emojiSlideAnim = 1f   // 0f=bottom (hidden), 1f=top (fully visible)
    private var emojiSlideAnimator: android.animation.ValueAnimator? = null
    private var pendingModeAfterClose: KeyboardMode? = null

    private fun switchMode(m: KeyboardMode) {
        emojiSlideAnimator?.cancel()
        if (m == KeyboardMode.EMOJI) {
            mode = m; emojiScrollOffset=0f; buildKeyRects(width,height)
            emojiSlideAnim = 0f
            emojiSlideAnimator = android.animation.ValueAnimator.ofFloat(0f, 1f).apply {
                duration = 320
                interpolator = android.view.animation.DecelerateInterpolator(1.8f)
                addUpdateListener { emojiSlideAnim = it.animatedValue as Float; invalidate() }
                start()
            }
        } else if (mode == KeyboardMode.EMOJI) {
            pendingModeAfterClose = m
            emojiSlideAnimator = android.animation.ValueAnimator.ofFloat(emojiSlideAnim, 0f).apply {
                duration = (280 * emojiSlideAnim).toLong().coerceAtLeast(100)
                interpolator = android.view.animation.AccelerateInterpolator(1.8f)
                addUpdateListener { emojiSlideAnim = it.animatedValue as Float; invalidate() }
                addListener(object : android.animation.AnimatorListenerAdapter() {
                    override fun onAnimationEnd(a: android.animation.Animator) {
                        val target = pendingModeAfterClose ?: KeyboardMode.MAIN
                        pendingModeAfterClose = null
                        mode = target; emojiScrollOffset=0f; buildKeyRects(width,height); invalidate()
                    }
                })
                start()
            }
        } else {
            mode=m; emojiScrollOffset=0f; buildKeyRects(width,height); invalidate()
        }
    }
    fun resetToMain() { if (mode != KeyboardMode.MAIN) switchMode(KeyboardMode.MAIN) }
    fun toggleSymbols() = switchMode(if(mode==KeyboardMode.SYMBOLS) KeyboardMode.MAIN else KeyboardMode.SYMBOLS)
    fun showEmojiMode() = switchMode(KeyboardMode.EMOJI)
    private fun findKey(x: Float, y: Float): KeyRect? {
        // Primary: exact hit
        keyRects.firstOrNull { it.rect.contains(x, y) }?.let { return it }
        // Find keys in the same row (y-match with generous tolerance)
        val rowCandidates = keyRects.filter { k ->
            y >= k.rect.top - 12f && y <= k.rect.bottom + 12f
        }
        if (rowCandidates.isEmpty()) return null
        // Left edge: return leftmost key in row
        if (x <= rowCandidates.minOf { it.rect.left } + 60f) {
            return rowCandidates.minByOrNull { it.rect.left }
        }
        // Right edge: return rightmost key in row
        if (x >= rowCandidates.maxOf { it.rect.right } - 60f) {
            return rowCandidates.maxByOrNull { it.rect.right }
        }
        // Nearest key by horizontal distance
        return rowCandidates.minByOrNull { k ->
            val cx = (k.rect.left + k.rect.right) / 2f
            Math.abs(cx - x)
        }
    }
}