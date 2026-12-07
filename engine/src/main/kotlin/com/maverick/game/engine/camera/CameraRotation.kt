package com.maverick.game.engine.camera

import com.badlogic.gdx.graphics.Camera
import com.badlogic.gdx.math.Interpolation
import com.badlogic.gdx.math.MathUtils
import com.maverick.game.engine.common.enums.Direction

/** Not Resettable, so a respawn in a turned room keeps its smooth turn. */
class CameraRotation(var onFinished: (() -> Unit)? = null) : ICameraPart {

    enum class Part { HOLD_BEFORE, TURN, HOLD_AFTER }

    companion object {
        private val interpolation = Interpolation.smooth
    }

    var direction = Direction.UP
        private set

    var angle = 0f
        private set

    var rotating = false
        private set

    var part: Part? = null
        private set

    var partTime = 0f
        private set

    val sideways: Float
        get() {
            val end = if (direction.isHorizontal()) 1f else 0f
            return when (part) {
                null, Part.HOLD_AFTER -> end
                Part.HOLD_BEFORE -> startSideways
                Part.TURN ->
                    interpolation.apply(startSideways, end, MathUtils.clamp(blendTime / blendDuration, 0f, 1f))
            }
        }

    private var startSideways = 0f
    private var blendTime = 0f
    private var blendDuration = 0f

    private var startAngle = 0f
    private var endAngle = 0f
    private var duration = 0f
    private var holdBefore = 0f
    private var holdAfter = 0f

    override fun update(camera: Camera, delta: Float): Boolean {
        step(delta)
        return false
    }

    fun step(delta: Float) {
        var left = delta
        while (rotating && left > 0f) left = stepPart(left)
    }

    fun start(direction: Direction, time: Float, holdBefore: Float = 0f, holdAfter: Float = 0f) {
        if (rotating && direction == this.direction) return

        // TODO: a turn asked for during the hold after restarts the window, so a flash shows its fade in again from
        //  clear (accepted edge case, branch 183d PLAN.md step 1)
        if (part == Part.HOLD_AFTER) {
            part = null
            partTime = 0f
        }

        startSideways = sideways
        blendTime = 0f
        blendDuration = time - if (part == Part.TURN) partTime else 0f

        this.direction = direction
        this.holdBefore = holdBefore
        this.holdAfter = holdAfter

        startAngle = angle
        endAngle = startAngle + shortestRotation(startAngle, direction.rotation)
        duration = time
        rotating = true

        if (part == null) {
            part = if (holdBefore > 0f) Part.HOLD_BEFORE else Part.TURN
            partTime = 0f
        }
    }

    fun snap(direction: Direction) {
        this.direction = direction
        angle += direction.rotation - angle
        rotating = false
        part = null
        partTime = 0f
    }

    private fun stepPart(delta: Float): Float = when (part!!) {
        Part.HOLD_BEFORE -> {
            partTime += delta
            if (partTime < holdBefore) 0f else {
                val left = partTime - holdBefore
                part = Part.TURN
                partTime = 0f
                left
            }
        }

        Part.TURN -> {
            blendTime += delta
            partTime += delta
            val alpha = MathUtils.clamp(partTime / duration, 0f, 1f)
            angle += interpolation.apply(startAngle, endAngle, alpha) - angle
            if (!MathUtils.isEqual(alpha, 1f, 0.0001f)) 0f else {
                val left = maxOf(partTime - duration, 0f)
                if (holdAfter > 0f) {
                    part = Part.HOLD_AFTER
                    partTime = 0f
                    left
                } else {
                    finish()
                    0f
                }
            }
        }

        Part.HOLD_AFTER -> {
            partTime += delta
            if (partTime >= holdAfter) finish()
            0f
        }
    }

    private fun finish() {
        rotating = false
        part = null
        partTime = 0f
        onFinished?.invoke()
    }

    private fun shortestRotation(current: Float, target: Float): Float {
        var delta = (target - current) % 360
        if (delta < -180) delta += 360
        if (delta > 180) delta -= 360
        return delta
    }
}
