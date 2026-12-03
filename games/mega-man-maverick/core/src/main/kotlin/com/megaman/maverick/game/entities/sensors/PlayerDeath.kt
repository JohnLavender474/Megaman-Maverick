package com.megaman.maverick.game.entities.sensors

import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.interfaces.Updatable
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.players.forEach
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.ConstKeys
import com.maverick.game.engine.MegaServices
import com.maverick.game.engine.entities.EntityType
import com.maverick.game.engine.entities.contracts.MegaGameEntity
import com.maverick.game.engine.entities.depleteHealth
import com.maverick.game.engine.entities.invincible
import com.maverick.game.engine.world.body.getBounds

// Unlike `Death`, the `PlayerDeath` entity is NOT added to the world system and applies ONLY to Mega Man.
// Use this entity if it is guaranteed that ONLY Mega Man will ever make contact with this entity.
open class PlayerDeath(services: MegaServices) : MegaGameEntity(services), IBodyEntity, Updatable {

    companion object {
        const val TAG = "PlayerDeath"
    }

    private val bounds = GameRectangle()
    private var instant = false

    override fun init(vararg params: Any) {
        super.init()
        GameLogger.debug(TAG, "init()")
        addComponent(UpdatablesComponent({ delta -> update(delta) }))
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        val bounds = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!
        this.bounds.set(bounds)

        instant = spawnProps.getOrDefault(ConstKeys.INSTANT, false, Boolean::class)
    }

    override fun update(delta: Float) {
        players.forEach {
            if (it.existenceState.liveAfterUpdate && bounds.overlaps(it.body.getBounds()) && (instant || !it.invincible)) it.depleteHealth()
        }
    }

    override fun getType() = EntityType.SENSOR
}
