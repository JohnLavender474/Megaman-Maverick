package com.megaman.maverick.game.world.push

import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.components.IGameComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.IBody

class PushComponent(private val body: IBody, scales: ObjectMap<PushKind, Float>) : IGameComponent {

    private val listed = BooleanArray(PushKind.entries.size) { scales.containsKey(PushKind.entries[it]) }
    private val listedScales = FloatArray(PushKind.entries.size) { scales.get(PushKind.entries[it], 0f) }
    private val sourceVelocitiesX = FloatArray(PushKind.entries.size)
    private val fullPushes = BooleanArray(PushKind.entries.size)
    private val activePushes = BooleanArray(PushKind.entries.size)
    private val stepSerials = IntArray(PushKind.entries.size) { Body.NO_STEP }

    fun lists(kind: PushKind) = listed[kind.ordinal]

    fun scale(kind: PushKind, default: Float = kind.defaultScale): Float =
        if (listed[kind.ordinal]) listedScales[kind.ordinal] else default

    fun setScale(kind: PushKind, scale: Float) {
        listed[kind.ordinal] = true
        listedScales[kind.ordinal] = scale
    }

    fun record(kind: PushKind, sourceVelocityX: Float, full: Boolean, active: Boolean) {
        val index = kind.ordinal
        if (stepSerials[index] != body.stepSerial) {
            stepSerials[index] = body.stepSerial
            sourceVelocitiesX[index] = 0f
            fullPushes[index] = false
            activePushes[index] = false
        }
        sourceVelocitiesX[index] += sourceVelocityX
        fullPushes[index] = fullPushes[index] || full
        activePushes[index] = activePushes[index] || active
    }

    /**
     * Reads only the contacts of the current step: in a body `preProcess` (after `beginStep`) it is always 0. Read it
     * in an updatable or a body `postProcess`.
     */
    fun pushVelocityX(kind: PushKind): Float {
        val scale = scale(kind)
        return if (scale != 0f && recordedThisStep(kind)) sourceVelocitiesX[kind.ordinal] * scale else 0f
    }

    /**
     * The sum of [pushVelocityX] over all kinds: the x speed of the moves that the pushes gave the body this step.
     * Reads only the current step, as [pushVelocityX].
     */
    fun pushVelocityXOfAllKinds(): Float {
        var sum = 0f
        for (index in 0 until PushKind.entries.size) sum += pushVelocityX(PushKind.entries[index])
        return sum
    }

    /**
     * The summed velocity of the sources before this body's scale, also at scale 0 for a listed kind. Reads only the
     * current step, as [pushVelocityX].
     */
    fun sourceVelocityX(kind: PushKind) = if (recordedThisStep(kind)) sourceVelocitiesX[kind.ordinal] else 0f

    /** Also true at scale 0. Reads only the current step, as [pushVelocityX]. */
    fun isPushedBy(kind: PushKind) = recordedThisStep(kind) && sourceVelocitiesX[kind.ordinal] != 0f

    /** Reads only the current step, as [pushVelocityX]. */
    fun isFullPush(kind: PushKind) = recordedThisStep(kind) && fullPushes[kind.ordinal]

    /**
     * A push from a source in its [PushHazardPhase.ACTIVE] phase, at any strength: also in a partial lee, but not in
     * the gust tail of a storm, whose push fades in the calm. A rise on the wind holds only while this is true.
     * Reads only the current step, as [pushVelocityX].
     */
    fun isActivePush(kind: PushKind) = isPushedBy(kind) && activePushes[kind.ordinal]

    private fun recordedThisStep(kind: PushKind) = stepSerials[kind.ordinal] == body.stepSerial

    override fun reset() {
        stepSerials.fill(Body.NO_STEP)
        sourceVelocitiesX.fill(0f)
        fullPushes.fill(false)
        activePushes.fill(false)
    }
}
