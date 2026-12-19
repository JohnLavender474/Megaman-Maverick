package com.megaman.maverick.game.entities.special

import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.entities.input
import com.maverick.game.engine.world.body.IFixture
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.controllers.MegaControllerButton
import com.megaman.maverick.game.players.asPlayer
import com.megaman.maverick.game.utils.VelocityAlteration
import com.megaman.maverick.game.utils.VelocityAlterationType
import com.megaman.maverick.game.world.body.getEntity

private const val SPRING_BOUNCE_IMPULSE = 25f

/** The bounce of a spring: the speed along [direction] is set, the other axis is kept; a player holding that way doubles it. */
fun springBounce(direction: Direction, fixture: IFixture): VelocityAlteration {
    val actionX: VelocityAlterationType
    val actionY: VelocityAlterationType
    if (direction.isVertical()) {
        actionX = VelocityAlterationType.ADD
        actionY = VelocityAlterationType.SET
    } else {
        actionX = VelocityAlterationType.SET
        actionY = VelocityAlterationType.ADD
    }
    val impulse = VelocityAlteration(actionX = actionX, actionY = actionY)
    when (direction) {
        Direction.UP -> impulse.forceY = SPRING_BOUNCE_IMPULSE * ConstVals.PPM
        Direction.DOWN -> impulse.forceY = -SPRING_BOUNCE_IMPULSE * ConstVals.PPM
        Direction.LEFT -> impulse.forceX = -SPRING_BOUNCE_IMPULSE * ConstVals.PPM
        Direction.RIGHT -> impulse.forceX = SPRING_BOUNCE_IMPULSE * ConstVals.PPM
    }
    val player = fixture.getEntity().asPlayer
    if (player != null) {
        val input = player.input
        when {
            (direction == Direction.UP && input.isPressed(MegaControllerButton.UP)) ||
                (direction == Direction.DOWN && input.isPressed(MegaControllerButton.DOWN)) ->
                impulse.forceY *= 2f

            (direction == Direction.LEFT && input.isPressed(MegaControllerButton.LEFT)) ||
                (direction == Direction.RIGHT && input.isPressed(MegaControllerButton.RIGHT)) ->
                impulse.forceX *= 2f
        }
    }
    return impulse
}
