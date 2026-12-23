package com.megaman.maverick.game.world.body

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.world.body.Body
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.utils.GravityFrame
import com.megaman.maverick.game.utils.GameObjectPools
import kotlin.math.abs

private const val FLAT_TOP_TOLERANCE = 0.001f * ConstVals.PPM

internal const val HELD_SPEED_INTO_GROUND = "held_speed_into_ground"

/**
 * Keeps a grounded body's speed into the floor from growing, so that its fixtures are found where it is drawn.
 *
 * The problem: each world cycle moves the bodies, then finds the contacts, then pushes each body out of the blocks.
 * A collision moves the body but keeps its velocity. A body with `applyFrictionY` off and a ground gravity gains
 * `ground gravity * dt` into the floor each step, and nothing takes it away. In the contact pass, every fixture sits
 * `speed * fixedStep` under its resting place, and that grows each second: shields stop shots at their usual height,
 * hitboxes let shots through, and after a long rest the body falls through a thin floor.
 *
 * The rule, in the gravity frame of `direction` (local y points away from the floor):
 * - on `FEET_ON_GROUND`, local y > 0 (moving away from the floor, for example a jump start): no change;
 * - on `FEET_ON_GROUND`, else, when the body rests on the flat top of a feet block: local y becomes 0;
 * - on `FEET_ON_GROUND`, else: local y becomes `-|local x|`, for example `[3, -2]` becomes `[3, -3]`. The value
 *   replaces the old one, so it never builds up;
 * - the first step off the ground after a hold: a local y <= 0 becomes 0, so a body that walks or rolls off a ledge
 *   starts its fall level, not with a held `-|x|` (a 45-degree dive);
 * - else off the ground: no change, so a fall or a launch keeps its speed.
 *
 * Why 0 on a flat top: a speed of `-|x|` sinks the body as far as it walks in a step. At a flush seam its overlap with
 * the next block is then as tall as it is wide, so `StandardCollisionHandler` pushes it out sideways, as at a wall, and
 * it never crosses the seam (#605).
 *
 * Why `-|x|` elsewhere, although the feet touch a block:
 * - on a `GroundSlope`: on a down slope of up to 45 degrees the floor drops at most `|x|` for each `x` of travel, so
 *   the body moves down at least as fast and keeps `FEET_ON_GROUND`;
 * - in the air just over a floor: the feet sense the floor before the body reaches it, and with 0 the body would hover;
 * - against the side of a wall: feet as wide as the body sense the wall, and with 0 the body would hang on it.
 *
 * `Body.process` still adds this step's gravity after the call; the next call resets it. Call it in `preProcess`
 * every step, also off the ground. The body property [HELD_SPEED_INTO_GROUND] marks a hold; `BodyComponentCreator`
 * clears it on a body reset, so a pooled body's next spawn does not start with it.
 * The rule comes from `Met.holdOnGround()` (branch 078o, commit 79354e1b0).
 */
fun Body.holdSpeedIntoGround() {
    val grounded = isSensing(BodySense.FEET_ON_GROUND)
    if (!grounded && !isProperty(HELD_SPEED_INTO_GROUND, true)) return
    val local = GravityFrame.velocityToLocal(
        direction = direction,
        world = physics.velocity,
        out = GameObjectPools.fetch(Vector2::class)
    )
    if (!grounded) {
        removeProperty(HELD_SPEED_INTO_GROUND)
        if (local.y <= 0f) {
            GravityFrame.velocityToWorld(
                direction = direction,
                localX = local.x,
                localY = 0f,
                out = physics.velocity
            )
        }
        return
    }
    if (local.y > 0f) {
        removeProperty(HELD_SPEED_INTO_GROUND)
        return
    }
    GravityFrame.velocityToWorld(
        direction = direction,
        localX = local.x,
        localY = if (restsOnFlatTop()) 0f else -abs(local.x),
        out = physics.velocity
    )
    putProperty(HELD_SPEED_INTO_GROUND, true)
}

private fun Body.restsOnFlatTop(): Boolean {
    val bounds = GameObjectPools.fetch(GameRectangle::class)
    val bottom = GravityFrame.toLocal(
        direction = direction,
        world = getBounds(bounds),
        out = bounds
    ).getY()
    return getFeetBlocks().any { block ->
        val top = GravityFrame.toLocal(
            direction = direction,
            world = block.body.getBounds(bounds),
            out = bounds
        ).getMaxY()
        abs(bottom - top) <= FLAT_TOP_TOLERANCE
    }
}
