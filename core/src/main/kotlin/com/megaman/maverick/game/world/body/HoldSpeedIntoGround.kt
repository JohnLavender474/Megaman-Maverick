package com.megaman.maverick.game.world.body

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.world.body.Body
import com.megaman.maverick.game.entities.utils.GravityFrame
import com.megaman.maverick.game.utils.GameObjectPools
import kotlin.math.abs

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
 * - not on `FEET_ON_GROUND`: no change, so a fall keeps its speed;
 * - local y > 0 (moving away from the floor, for example a jump start): no change;
 * - else: local y becomes `-|local x|`. At rest, `[0, -40]` becomes `[0, 0]`; walking, `[3, -2]` becomes `[3, -3]`.
 *   The value replaces the old one, so it never builds up.
 *
 * Why `-|x|` and not 0: on a down slope of up to 45 degrees the floor drops at most `|x|` for each `x` of travel, so
 * the body moves down at least as fast and keeps `FEET_ON_GROUND`. With 0, a walking body would leave the slope and
 * fall in its air gravity. On flat ground the cost is a sink of `|x| * fixedStep` per step, which does not grow.
 *
 * `Body.process` still adds this step's gravity after the call; the next call resets it. Call it in `preProcess`.
 * The rule comes from `Met.holdOnGround()` (branch 078o, commit 79354e1b0).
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
