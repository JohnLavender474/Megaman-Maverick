package com.megaman.maverick.game.entities.megaman

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.world.body.IBody
import com.megaman.maverick.game.utils.extensions.getPositionPoint
import com.megaman.maverick.game.utils.misc.DirectionPositionMapper
import com.megaman.maverick.game.world.body.getBounds
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe

private const val NEAR_TOLERANCE = 0.01f

fun feetPoint(body: IBody, direction: Direction): Vector2 =
    Vector2(body.getBounds().getPositionPoint(DirectionPositionMapper.getInvertedPosition(direction)))

fun Vector2.toUpFrame(direction: Direction): Vector2 = Vector2(this).rotateDeg(-direction.rotation)

fun Vector2.shouldBeNear(expected: Vector2) {
    x shouldBe (expected.x plusOrMinus NEAR_TOLERANCE)
    y shouldBe (expected.y plusOrMinus NEAR_TOLERANCE)
}
