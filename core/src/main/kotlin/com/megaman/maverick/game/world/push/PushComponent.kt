package com.megaman.maverick.game.world.push

import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.components.IGameComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.IBody

class PushComponent(private val body: IBody, private val scales: ObjectMap<PushKind, Float>) : IGameComponent {

    private val velocitiesX = FloatArray(PushKind.entries.size)
    private val stepSerials = IntArray(PushKind.entries.size) { Body.NO_STEP }

    fun scale(kind: PushKind): Float = scales.get(kind, kind.defaultScale)

    fun record(kind: PushKind, velocityX: Float) {
        val index = kind.ordinal
        if (stepSerials[index] != body.stepSerial) {
            stepSerials[index] = body.stepSerial
            velocitiesX[index] = 0f
        }
        velocitiesX[index] += velocityX
    }

    fun pushVelocityX(kind: PushKind): Float {
        val index = kind.ordinal
        return if (stepSerials[index] == body.stepSerial) velocitiesX[index] else 0f
    }

    override fun reset() {
        stepSerials.fill(Body.NO_STEP)
        velocitiesX.fill(0f)
    }
}
