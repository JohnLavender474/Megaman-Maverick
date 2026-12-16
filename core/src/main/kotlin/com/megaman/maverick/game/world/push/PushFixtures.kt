package com.megaman.maverick.game.world.push

import com.maverick.game.engine.common.objects.PropertyKey
import com.maverick.game.engine.world.body.IFixture

const val FULL_PUSH_MIN_RATIO = 0.99f

private val PUSH_KIND = PropertyKey<PushKind>("push_kind")
private val FULL_PUSH_SPEED_X = PropertyKey<Float>("full_push_speed_x")

fun IFixture.setPushKind(kind: PushKind) {
    putProperty(PUSH_KIND, kind)
}

val IFixture.pushKind: PushKind?
    get() = getProperty(PUSH_KIND)

fun IFixture.setFullPushSpeedX(speed: Float) {
    putProperty(FULL_PUSH_SPEED_X, speed)
}

val IFixture.fullPushSpeedX: Float
    get() = getProperty(FULL_PUSH_SPEED_X) ?: 0f
