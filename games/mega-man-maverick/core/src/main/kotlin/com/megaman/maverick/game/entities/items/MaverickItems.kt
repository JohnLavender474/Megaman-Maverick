package com.megaman.maverick.game.entities.items

import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.ConstKeys
import com.maverick.game.engine.animations.AnimationDef
import com.megaman.maverick.game.assets.MaverickSoundAsset
import com.megaman.maverick.game.assets.MaverickTextureAsset
import com.megaman.maverick.game.entities.blocks.FeetRiseSinkBlock
import com.maverick.game.engine.events.EventType
import com.maverick.game.engine.events.PlayerEventKeys
import com.maverick.game.engine.state.MegaHealthTank
import com.maverick.game.engine.state.MegaHeartTank
import com.maverick.game.engine.entities.items.ItemAnchor
import com.maverick.game.engine.entities.items.ItemContacts
import com.maverick.game.engine.entities.items.ItemCullTimer
import com.maverick.game.engine.entities.items.ItemDef
import com.maverick.game.engine.entities.items.ItemForm
import com.maverick.game.engine.entities.items.ItemGravity
import com.maverick.game.engine.entities.items.ItemLight
import com.maverick.game.engine.entities.items.ItemLightKeys

object MaverickItems {

    private const val LARGE_AMOUNT = 8
    private const val SMALL_AMOUNT = 4

    private val ENERGY_LIGHT = ItemLight(radius = 3, radiance = 1.25f, keys = ItemLightKeys.FromDarknesses)
    private val ENERGY_CULL_TIMER = ItemCullTimer.Blinking(seconds = 4f, blinkAfter = 3f)

    private fun energyItem(name: String, eventType: EventType) = ItemDef(
        name = name,
        atlas = MaverickTextureAsset.ITEMS_1,
        large = ItemForm("$name/large", AnimationDef(2, 2, 0.15f, true), bodyWidth = 1f, bodyHeight = 0.75f),
        small = ItemForm("$name/small", AnimationDef(2, 2, 0.15f, true), bodyWidth = 0.5f, bodyHeight = 0.5f),
        spriteSize = 2f,
        drawPriority = 1,
        cullTimer = ENERGY_CULL_TIMER,
        light = ENERGY_LIGHT,
        onPlayerContact = ItemContacts.submitAmount(eventType, LARGE_AMOUNT, SMALL_AMOUNT)
    )

    private fun heartTankOf(value: Any) = when (value) {
        is MegaHeartTank -> value
        is String -> MegaHeartTank.valueOf(value.uppercase())
        else -> throw IllegalArgumentException("Invalid heart tank value: $value")
    }

    private fun healthTankOf(value: Any?) = MegaHealthTank.valueOf((value as String).uppercase())

    val HEALTH_BULB = energyItem("HealthBulb", EventType.ADD_PLAYER_HEALTH)

    val WEAPON_ENERGY_BULB = energyItem("WeaponEnergyBulb", EventType.ADD_WEAPON_ENERGY)

    val SCREW = energyItem("Screw", EventType.ADD_CURRENCY)

    val LIFE = ItemDef(
        name = "Life",
        atlas = MaverickTextureAsset.ITEMS_1,
        large = ItemForm("Life", AnimationDef(2, 1, 0.1f, true), bodyWidth = 1f, bodyHeight = 1f),
        spriteSize = 2f,
        onPlayerContact = ItemContacts.addLife
    )

    val HEART_TANK = ItemDef(
        name = "HeartTank",
        atlas = MaverickTextureAsset.ITEMS_1,
        large = ItemForm("HeartTank", AnimationDef(1, 2, 0.15f, true), bodyWidth = 1f, bodyHeight = 1f),
        spriteSize = 2f,
        drawPriority = 10,
        sinksInSand = true,
        // TODO: a tank that lands on an InfernoChainPlatform (a FeetRiseSinkBlock subclass) falls through it. The live
        //  tank in InfernoMan rests on a plain block, so this does not happen (see ticket #315)
        passesThrough = { it is FeetRiseSinkBlock },
        light = ItemLight(
            radius = 5,
            radiance = 1.25f,
            keys = ItemLightKeys.FromSpawnProps { it.levelState.currentLevel!!.heartTanksGiveLight }
        ),
        canSpawn = { services, spawnProps ->
            !services.gameState.containsHeartTank(heartTankOf(spawnProps.get(ConstKeys.VALUE)!!))
        },
        onPlayerContact = { item, player ->
            item.services.events.submitEvent(
                Event(
                    EventType.ATTAIN_HEART_TANK,
                    props(ConstKeys.VALUE pairTo heartTankOf(item.value!!), PlayerEventKeys.SLOT pairTo player.slot)
                )
            )
        }
    )

    val HEALTH_TANK = ItemDef(
        name = "HealthTank",
        atlas = MaverickTextureAsset.ITEMS_1,
        large = ItemForm("HealthTank", AnimationDef(1, 2, 0.15f, true), bodyWidth = 1f, bodyHeight = 1.25f),
        spriteSize = 2f,
        drawPriority = 10,
        gravity = ItemGravity.Fixed(22.5f),
        canSpawn = { services, spawnProps ->
            !services.gameState.containsHealthTank(healthTankOf(spawnProps.get(ConstKeys.VALUE)))
        },
        onPlayerContact = { item, player ->
            item.services.events.submitEvent(
                Event(
                    EventType.ATTAIN_HEALTH_TANK,
                    props(ConstKeys.VALUE pairTo healthTankOf(item.value), PlayerEventKeys.SLOT pairTo player.slot)
                )
            )
        }
    )

    val COIN = ItemDef(
        name = "Coin",
        atlas = MaverickTextureAsset.SMB3_ITEMS,
        large = ItemForm("coin", AnimationDef(2, 2, 0.1f, true), bodyWidth = 1f, bodyHeight = 1f),
        spriteSize = 1f,
        anchor = ItemAnchor.CENTER,
        gravity = ItemGravity.Default(0f),
        followsWorldGravity = false,
        cullsOutOfCamera = false,
        cullTimer = ItemCullTimer.FromSpawnProps,
        onPlayerContact = { item, _ ->
            item.services.levelState.coins += 1
            item.services.audio.playSound(MaverickSoundAsset.SMB3_COIN_SOUND, false)
        }
    )

    val ALL: Array<ItemDef> =
        gdxArrayOf(HEALTH_BULB, WEAPON_ENERGY_BULB, SCREW, LIFE, HEART_TANK, HEALTH_TANK, COIN)
}
