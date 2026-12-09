package com.maverick.game.engine.common.extensions

import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.math.Vector3

fun Vector3.toVector2(out: Vector2) = out.set(x, y)

/** Rounds x and y to the nearest whole number, for drawing on whole world units; z stays as it is. */
fun Vector3.roundXYToWholeUnits(): Vector3 = set(MathUtils.round(x).toFloat(), MathUtils.round(y).toFloat(), z)
