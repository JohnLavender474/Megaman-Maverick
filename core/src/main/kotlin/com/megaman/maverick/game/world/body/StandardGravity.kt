package com.megaman.maverick.game.world.body

import com.maverick.game.engine.world.body.Body
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.utils.GravityFrame

/**
 * Writes `physics.gravity`: [ground] while the body senses `FEET_ON_GROUND`, else [air], in tiles per second squared,
 * pointing away from `body.direction`. With [holdsSpeedIntoGround], it then calls [holdSpeedIntoGround]; a body with
 * `applyFrictionY` off needs it. Holds no state per body, so an entity class shares one instance. Put it in
 * `preProcess` under `ConstKeys.GRAVITY`, before each lambda that reads or overwrites the gravity.
 */
class StandardGravity(
    private val ground: Float,
    private val air: Float,
    private val holdsSpeedIntoGround: Boolean = false
) : (Body) -> Unit {

    override fun invoke(body: Body) {
        val gravity = if (body.isSensing(BodySense.FEET_ON_GROUND)) ground else air
        GravityFrame.velocityToWorld(
            direction = body.direction,
            localX = 0f,
            localY = -gravity * ConstVals.PPM,
            out = body.physics.gravity
        )
        if (holdsSpeedIntoGround) body.holdSpeedIntoGround()
    }
}
