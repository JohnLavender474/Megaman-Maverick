package com.megaman.maverick.game.world.body

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.world.body.Body
import com.megaman.maverick.game.entities.utils.GravityFrame
import com.megaman.maverick.game.utils.GameObjectPools
import kotlin.math.abs

/**
 * Contacts are found after the move and before the floor pushes the body out, so a speed into the floor sinks every
 * fixture there. On the ground, this sets that speed to the lateral speed (0 at rest; a 45-degree slope is followed).
 */
fun Body.holdSpeedIntoGround() {
    if (!isSensing(BodySense.FEET_ON_GROUND)) return
    val local = GravityFrame.velocityToLocal(
        direction = direction,
        world = physics.velocity,
        out = GameObjectPools.fetch(Vector2::class)
    )
    if (local.y > 0f) return
    GravityFrame.velocityToWorld(
        direction = direction,
        localX = local.x,
        localY = -abs(local.x),
        out = physics.velocity
    )
}
