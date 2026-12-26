package com.megaman.maverick.game.levels

import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.OrderedSet
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.players.IPlayer
import com.maverick.game.engine.screens.levels.tiledmap.TiledMapLoadResult
import com.maverick.game.engine.world.container.IWorldContainer
import com.megaman.maverick.game.entities.decorations.FloatingPoints.FloatingPointsType
import com.megaman.maverick.game.pathfinding.ground.GroundGraph
import com.megaman.maverick.game.weapons.WeaponDef

class LevelState {

    var currentLevel: LevelDefinition? = null
    var roomsSupplier: (() -> Array<RectangleMapObject>?)? = null
    var currentRoomSupplier: (() -> RectangleMapObject?)? = null
    // TODO: temporary path from the room exits to the path bot; the GoalSource of 178j reads the room exits and
    //  replaces this supplier, or 178j leaves bots out of the side exit rule and removes the push
    var roomExitSideSupplier: ((IPlayer) -> Direction?)? = null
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
        get() = currentLevel?.type == LevelType.EXTRA_LEVEL

    val isInTestLevel: Boolean
        get() = currentLevel?.type == LevelType.TEST_LEVEL

    val isInMarioLevel: Boolean
        get() = currentLevel!!.type == LevelType.MARIO_LEVEL

    val currentRoom: RectangleMapObject?
        get() = currentRoomSupplier?.invoke()

    fun resetFloatingPointsCombo() {
        timeSinceLastFloatingPoints = 0f
        lastFloatingPointsType = null
    }

    fun getRooms(out: Array<RectangleMapObject>): Array<RectangleMapObject> {
        val rooms = roomsSupplier?.invoke()
        if (rooms != null) out.addAll(rooms)
        return out
    }
}
