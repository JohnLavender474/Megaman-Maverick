package com.maverick.game.engine.world.body

fun IBody.receiveFrictionXFrom(body: IBody) {
    if (physics.receiveFrictionX) physics.frictionOnSelf.x += body.physics.frictionToApply.x
}

fun IBody.receiveFrictionYFrom(body: IBody) {
    if (physics.receiveFrictionY) physics.frictionOnSelf.y += body.physics.frictionToApply.y
}
