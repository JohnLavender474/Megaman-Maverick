package com.megaman.maverick.game.drawables.fonts

/**
 * The text of an Int value for a text supplier: [buildText] runs again only when the value changes.
 * Keep [get] primitive: an `Any` or generic `T` parameter boxes the value on each per-frame call (a new `Integer`
 * above 127). Another value type gets its own sibling class.
 */
class CachedIntText(private val buildText: (Int) -> String) {

    private var text: String? = null
    private var textValue = 0

    fun get(value: Int): String {
        val current = text
        if (current != null && value == textValue) return current
        val built = buildText(value)
        text = built
        textValue = value
        return built
    }
}
