package com.megaman.maverick.game.events

import com.badlogic.gdx.utils.ObjectSet

/**
 * Adds to [out] each event type of [listed], a comma-separated list of event names such as a map prop. Case and spaces
 * do not matter, and blank entries are skipped. An unknown name throws, with [owner] (the map object and its prop) in
 * the message.
 */
fun readEventTypes(listed: String, owner: String, out: ObjectSet<in EventType>) {
    listed.split(",").forEach { name ->
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return@forEach
        val type = EventType.entries.firstOrNull { it.name == trimmed.uppercase() }
            ?: throw IllegalArgumentException("$owner lists an unknown event: '$trimmed'")
        out.add(type)
    }
}
