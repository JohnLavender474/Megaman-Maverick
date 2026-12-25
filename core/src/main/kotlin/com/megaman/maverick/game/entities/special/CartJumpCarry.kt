package com.megaman.maverick.game.entities.special

import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.isBehaviorActive
import com.maverick.game.engine.players.IPlayer
import com.maverick.game.engine.players.PlayerSlot
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.behaviors.BehaviorType
import com.megaman.maverick.game.entities.damaged
import com.megaman.maverick.game.entities.feetFixture
import com.megaman.maverick.game.levels.LevelState
import com.megaman.maverick.game.players.MegaPlayers
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.isSensing
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sign

class CartJumpCarry(
    private val cart: Cart,
    private val players: MegaPlayers,
    private val levelState: LevelState
) {

    companion object {
        private const val MAX_FORWARD_SPEED = 10f
    }

    private val standing = BooleanArray(players.capacity)
    private val carryVelocitiesX = FloatArray(players.capacity)

    fun reset() {
        standing.fill(false)
        carryVelocitiesX.fill(0f)
    }

    fun fastestCarrySpeed(): Float {
        var fastest = 0f
        for (index in carryVelocitiesX.indices) fastest = max(fastest, abs(carryVelocitiesX[index]))
        return fastest
    }

    fun update(delta: Float) {
        // The room transition moves the players itself. The reset also forgets who stood on the cart before the pan.
        if (levelState.roomTransition) {
            reset()
            return
        }

        for (index in carryVelocitiesX.indices) {
            val player = players.get(PlayerSlot(index))
            if (player == null || !players.isLive(player)) {
                standing[index] = false
                carryVelocitiesX[index] = 0f
                continue
            }

            val wasStanding = standing[index]
            standing[index] = cart.body.getBounds().overlaps(player.feetFixture.getShape())
            if (wasStanding && !standing[index]) carryVelocitiesX[index] = cart.body.physics.velocity.x

            if (carryVelocitiesX[index] == 0f) continue
            val ends = standing[index] || endsCarry(
                player = player,
                carryVelocityX = carryVelocitiesX[index]
            )
            if (ends) carryVelocitiesX[index] = 0f
            else carry(
                player = player,
                carryVelocityX = carryVelocitiesX[index],
                delta = delta
            )
        }
    }

    private fun endsCarry(player: IPlayer, carryVelocityX: Float): Boolean {
        val wallAhead =
            if (carryVelocityX > 0f) BodySense.SIDE_TOUCHING_BLOCK_RIGHT else BodySense.SIDE_TOUCHING_BLOCK_LEFT
        return player.damaged || player.body.isSensing(wallAhead) ||
            player.body.isSensing(BodySense.FEET_ON_GROUND) || player.body.isSensing(BodySense.IN_WATER) ||
            player.isBehaviorActive(BehaviorType.CLIMBING) || player.isBehaviorActive(BehaviorType.AIR_DASHING) ||
            player.isBehaviorActive(BehaviorType.WALL_SLIDING) || player.isBehaviorActive(BehaviorType.JETPACKING)
    }

    private fun carry(player: IPlayer, carryVelocityX: Float, delta: Float) {
        val direction = sign(carryVelocityX)
        val ownForwardSpeed = max(0f, player.body.physics.velocity.x * direction)
        val speed = min(abs(carryVelocityX), max(0f, MAX_FORWARD_SPEED * ConstVals.PPM - ownForwardSpeed))
        player.body.translate(
            x = speed * direction * delta,
            y = 0f
        )
    }
}
