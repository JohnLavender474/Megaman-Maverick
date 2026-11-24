package com.megaman.maverick.game.entities

enum class EntityType(val packageSuffix: String) {
    BLOCK("blocks"),
    DECORATION("decorations"),
    EXPLOSION("explosions"),
    ENEMY("enemies"),
    BOSS("bosses"),
    HAZARD("hazards"),
    ITEM("items"),
    MEGAMAN("megaman"),
    PROJECTILE("projectiles"),
    SENSOR("sensors"),
    SPECIAL("special"),
    MOCK("mock"),
    OTHER("other"),
    ANIMATED_MOCK("animated_mocks")
}
