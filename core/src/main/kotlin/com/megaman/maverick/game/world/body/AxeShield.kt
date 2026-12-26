package com.megaman.maverick.game.world.body

import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.world.body.IFixture
import com.megaman.maverick.game.ConstKeys

/** True for the wooden shield that Mega Man holds with the Axe Swinger, and for no other shield. */
fun IFixture.isAxeShield() = getType() == FixtureType.SHIELD && isProperty(
    key = ConstKeys.AXE,
    value = true
)

/**
 * True while this projectile touches the raised wooden shield of [holder]. The contacts of one step come in no order that
 * a projectile can rely on: one that reaches the shield and the body in the same step asks this before it hurts.
 */
fun IBodyEntity.touchesAxeShieldOf(holder: Any): Boolean {
    val shields = (holder as? IBodyEntity)?.body?.fixtures?.get(FixtureType.SHIELD)?.orderedItems() ?: return false
    val shape = body.fixtures[FixtureType.PROJECTILE].first().getShape()
    for (i in 0 until shields.size) {
        val shield = shields[i]
        if (shield.isActive() && shield.isAxeShield() && shield.getShape().overlaps(shape)) return true
    }
    return false
}
