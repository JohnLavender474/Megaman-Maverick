package com.maverick.game.engine.world.body

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.interfaces.ICopyable
import com.maverick.game.engine.common.interfaces.Resettable

class PhysicsData(
    var gravity: Vector2 = Vector2(),
    var velocity: Vector2 = Vector2(),
    var velocityClamp: Vector2 = Vector2(Float.MAX_VALUE, Float.MAX_VALUE),
    var frictionToApply: Vector2 = Vector2(),
    var frictionOnSelf: Vector2 = Vector2(1f, 1f),
    var defaultFrictionOnSelf: Vector2 = Vector2(1f, 1f),
    var gravityOn: Boolean = true,
    /**
     * WorldSystem reads it at the insert of each cycle: a body with it off has no body cells (nothing resolves against
     * it, and it runs no resolve query), but its fixtures are in. A later change reaches the others the next cycle.
     */
    var collisionOn: Boolean = true,
    var applyFrictionX: Boolean = true,
    var applyFrictionY: Boolean = true,
    var receiveFrictionX: Boolean = true,
    var receiveFrictionY: Boolean = true
) : Resettable, ICopyable<PhysicsData> {

    override fun copy() =
        PhysicsData(
            Vector2(gravity),
            Vector2(velocity),
            Vector2(velocityClamp),
            Vector2(frictionToApply),
            Vector2(frictionOnSelf),
            Vector2(defaultFrictionOnSelf),
            gravityOn,
            collisionOn,
            applyFrictionX,
            applyFrictionY
        )

    override fun reset() {
        velocity.setZero()
        frictionOnSelf.set(defaultFrictionOnSelf)
    }

    override fun toString() =
        "PhysicsData(gravity=$gravity, velocity=$velocity, velocityClamp=$velocityClamp, " +
                "frictionToApply=$frictionToApply, frictionOnSelf=$frictionOnSelf, " +
                "defaultFrictionOnSelf=$defaultFrictionOnSelf, gravityOn=$gravityOn, " +
                "collisionOn=$collisionOn, applyFrictionX=$applyFrictionX, applyFrictionY=$applyFrictionY)"
}
