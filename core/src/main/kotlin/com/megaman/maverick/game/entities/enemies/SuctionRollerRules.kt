package com.megaman.maverick.game.entities.enemies

import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Facing

internal enum class SuctionRollerOuterEdge { WRAP, FALL }

internal enum class SuctionRollerCeiling { PRESS, TURN, RELEASE }

/** Shared by SuctionRoller and SuctionRollerReach: a change here changes both the roller and its prediction. */
internal object SuctionRollerRules {

    fun faceOnFloor(facing: Facing, playerMin: Float, playerMax: Float, selfMin: Float, selfMax: Float) = when {
        playerMax < selfMin -> Facing.LEFT
        playerMin > selfMax -> Facing.RIGHT
        else -> facing
    }

    fun dropsAtWallTop(playerMax: Float, selfMin: Float) = playerMax < selfMin

    fun atOuterEdge(frame: Direction, gravity: Direction) =
        if (frame == gravity) SuctionRollerOuterEdge.FALL else SuctionRollerOuterEdge.WRAP

    fun atCeiling(frame: Direction, gravity: Direction, ceilingStandable: Boolean) = when {
        frame == Direction.UP && gravity == Direction.UP -> SuctionRollerCeiling.PRESS
        ceilingStandable -> SuctionRollerCeiling.TURN
        else -> SuctionRollerCeiling.RELEASE
    }

    fun facingAfterLetGo(facing: Facing, frame: Direction, gravity: Direction, fromClimb: Boolean) =
        if (gravity == frame.getOpposite() && !fromClimb) facing.opposite() else facing
}
