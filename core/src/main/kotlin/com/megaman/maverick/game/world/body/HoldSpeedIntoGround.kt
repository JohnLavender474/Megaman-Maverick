package com.megaman.maverick.game.world.body

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.world.body.Body
import com.megaman.maverick.game.entities.utils.GravityFrame
import com.megaman.maverick.game.utils.GameObjectPools
import kotlin.math.abs

/**
 * The world finds contacts after the move and before the floor pushes the body back out, so a speed into the floor
 * lowers every fixture in the contact pass. With `applyFrictionY` off and a ground gravity, that speed grows with no
 * limit. On `FEET_ON_GROUND`, when the velocity does not point away from the floor, this sets the speed into the floor
 * to the lateral speed, so a body at rest stays at the floor and a walking body follows a slope of up to 45 degrees.
 * Call it in `preProcess`, after the lambda that sets the gravity.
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
