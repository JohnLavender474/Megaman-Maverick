package com.maverick.game.engine.entities.items

import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.players.IPlayer
import com.maverick.game.engine.MegaServices
import com.maverick.game.engine.animations.AnimationDef
import com.maverick.game.engine.assets.ITextureAsset
import com.maverick.game.engine.entities.EntityKey

class ItemForm(val region: String, val animation: AnimationDef, val bodyWidth: Float, val bodyHeight: Float)

enum class ItemAnchor { BOTTOM, CENTER }

sealed class ItemGravity {

    data object World : ItemGravity()

    class Default(val gravity: Float) : ItemGravity()

    class Fixed(val gravity: Float) : ItemGravity()
}

sealed class ItemCullTimer {

    class Blinking(val seconds: Float, val blinkAfter: Float) : ItemCullTimer()

    data object FromSpawnProps : ItemCullTimer()
}

sealed class ItemLightKeys {

    data object FromDarknesses : ItemLightKeys()

    class FromSpawnProps(val lightsWhen: (MegaServices) -> Boolean) : ItemLightKeys()
}

class ItemLight(val radius: Int, val radiance: Float, val keys: ItemLightKeys)

class ItemDef(
    val name: String,
    val atlas: ITextureAsset,
    val large: ItemForm,
    val small: ItemForm? = null,
    val spriteSize: Float,
    val anchor: ItemAnchor = ItemAnchor.BOTTOM,
    val drawPriority: Int = 0,
    val gravity: ItemGravity = ItemGravity.World,
    val followsWorldGravity: Boolean = true,
    val cullsOutOfCamera: Boolean = true,
    val cullTimer: ItemCullTimer? = null,
    val sinksInSand: Boolean = false,
    val passesThrough: ((IGameEntity) -> Boolean)? = null,
    val light: ItemLight? = null,
    val canSpawn: ((MegaServices, Properties) -> Boolean)? = null,
    val onPlayerContact: (Item, IPlayer) -> Unit
) : EntityKey<Item> {

    override fun create(services: MegaServices) = Item(services, this)

    override fun toString() = "ItemDef($name)"
}
