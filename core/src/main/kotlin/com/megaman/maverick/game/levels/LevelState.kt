package com.megaman.maverick.game.levels

import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.OrderedSet
import com.maverick.game.engine.screens.levels.tiledmap.TiledMapLoadResult
import com.maverick.game.engine.world.container.IWorldContainer
import com.megaman.maverick.game.entities.decorations.FloatingPoints.FloatingPointsType
import com.megaman.maverick.game.pathfinding.ground.GroundGraph
import com.megaman.maverick.game.weapons.WeaponDef

class LevelState(private val levelRegistry: ILevelRegistry) {

    var currentLevel: LevelDefinition? = null
    var roomsSupplier: (() -> Array<RectangleMapObject>?)? = null
    var currentRoomSupplier: (() -> RectangleMapObject?)? = null
    var worldContainer: IWorldContainer? = null
    var tiledMapLoadResult: TiledMapLoadResult? = null
    var groundGraph: GroundGraph? = null
    var roomTransition = false
    var megamanBeam = false
    var megamanBeamCenter: Vector2? = null
    var coins = 0
    var levelPoints = 0
    var timeSinceLastFloatingPoints = 0f
    var lastFloatingPointsType: FloatingPointsType? = null
    var weaponsAttained: OrderedSet<WeaponDef<*>>? = null

    val isInExtraLevel: Boolean
        get() {
            val level = currentLevel ?: return false
            return levelRegistry.isExtraLevel(level)
        }

    val isInTestLevel: Boolean
        get() {
            val level = currentLevel ?: return false
            return levelRegistry.isTestLevel(level)
        }

    val isInMarioLevel: Boolean
        get() = levelRegistry.usesMarioRules(currentLevel!!)

    val currentRoom: RectangleMapObject?
        get() = currentRoomSupplier?.invoke()

    fun getRooms(out: Array<RectangleMapObject>): Array<RectangleMapObject> {
        val rooms = roomsSupplier?.invoke()
        if (rooms != null) out.addAll(rooms)
        return out
    }
}
