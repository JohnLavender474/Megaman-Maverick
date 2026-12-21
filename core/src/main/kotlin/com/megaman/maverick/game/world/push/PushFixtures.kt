package com.megaman.maverick.game.world.push

import com.maverick.game.engine.common.objects.PropertyKey
import com.maverick.game.engine.world.body.IFixture

private val PUSH_KIND = PropertyKey<PushKind>("push_kind")

fun IFixture.setPushKind(kind: PushKind) {
    putProperty(PUSH_KIND, kind)
}

val IFixture.pushKind: PushKind?
    get() = getProperty(PUSH_KIND)
