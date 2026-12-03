package com.megaman.lostmemories.entities.items

import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.megaman.lostmemories.assets.LostMemoriesTextureAsset
import com.maverick.game.engine.animations.AnimationDef
import com.maverick.game.engine.entities.items.ItemContacts
import com.maverick.game.engine.entities.items.ItemCullTimer
import com.maverick.game.engine.entities.items.ItemDef
import com.maverick.game.engine.entities.items.ItemForm
import com.maverick.game.engine.entities.items.ItemLight
import com.maverick.game.engine.entities.items.ItemLightKeys
import com.maverick.game.engine.events.EventType

object LostMemoriesItems {

    private const val LARGE_AMOUNT = 8
    private const val SMALL_AMOUNT = 4

    private val ENERGY_LIGHT = ItemLight(radius = 3, radiance = 1.25f, keys = ItemLightKeys.FromDarknesses)
    private val ENERGY_CULL_TIMER = ItemCullTimer.Blinking(seconds = 4f, blinkAfter = 3f)

    private fun energyItem(name: String, eventType: EventType) = ItemDef(
        name = name,
        atlas = LostMemoriesTextureAsset.ITEMS_1,
        large = ItemForm("$name/large", AnimationDef(2, 2, 0.15f, true), bodyWidth = 1f, bodyHeight = 0.75f),
        small = ItemForm("$name/small", AnimationDef(2, 2, 0.15f, true), bodyWidth = 0.5f, bodyHeight = 0.5f),
        spriteSize = 2f,
        drawPriority = 1,
        cullTimer = ENERGY_CULL_TIMER,
        light = ENERGY_LIGHT,
        onPlayerContact = ItemContacts.submitAmount(eventType, LARGE_AMOUNT, SMALL_AMOUNT)
    )

    val HEALTH_BULB = energyItem("HealthBulb", EventType.ADD_PLAYER_HEALTH)

    val WEAPON_ENERGY_BULB = energyItem("WeaponEnergyBulb", EventType.ADD_WEAPON_ENERGY)

    val LIFE = ItemDef(
        name = "Life",
        atlas = LostMemoriesTextureAsset.ITEMS_1,
        large = ItemForm("Life", AnimationDef(2, 1, 0.1f, true), bodyWidth = 1f, bodyHeight = 1f),
        spriteSize = 2f,
        onPlayerContact = ItemContacts.addLife
    )

    val ALL: Array<ItemDef> = gdxArrayOf(HEALTH_BULB, WEAPON_ENERGY_BULB, LIFE)
}
