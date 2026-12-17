package com.megaman.maverick.game.entities.decorations

import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.random.GameRandom
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.weather.DebrisPieces
import com.megaman.maverick.game.weather.fly
import kotlin.math.ceil
import kotlin.math.sqrt

/**
 * The sand grains that the wind blows out of a [RiftBackdrop], in game px with y up. Grains start along the mouth of
 * the rift, a polyline drawn along its open crack, at most [MOUTH_SPREAD] off the line; they fly downwind a short way
 * and fade out at the end of [LIFE]. They land nowhere and build nothing. They use the [LIGHT_SHADES] lightest grain
 * shades.
 */
class RiftSandGrains(private val random: GameRandom) {

    companion object {
        const val CAPACITY = 24
        const val LIFE = 0.6f
        const val MAX_START_AGE = 0.3f
        const val MIN_SPAWN_INTERVAL = 0.03f
        const val MAX_SPAWN_INTERVAL = 0.065f
        const val MIN_SPEED_X = 2.5f * ConstVals.PPM
        const val MAX_SPEED_X = 4.5f * ConstVals.PPM
        const val MIN_SPEED_Y = -0.6f * ConstVals.PPM
        const val MAX_SPEED_Y = 0.3f * ConstVals.PPM
        const val SINK = 1f * ConstVals.PPM
        const val FADE_STEPS = 4
        const val LIGHT_SHADES = 3
        const val FIRST_SHADE = SandGrainArt.COLORS - LIGHT_SHADES
        const val MOUTH_SPREAD = SandGrainArt.SIZE
    }

    val grains = DebrisPieces(CAPACITY)

    private var wind = Facing.LEFT
    private var timeToNextSpawn = 0f
    private var mouth = FloatArray(0)
    private var mouthLengths = FloatArray(0)
    private var mouthVertices = 0

    fun reset(wind: Facing, mouth: FloatArray) {
        val vertices = mouth.size / 2
        require(vertices >= 2 && mouth.size % 2 == 0) {
            "A rift mouth needs at least 2 vertices as x, y pairs, but has ${mouth.size} values."
        }
        if (this.mouth.size < mouth.size) {
            this.mouth = FloatArray(mouth.size)
            mouthLengths = FloatArray(vertices)
        }
        mouth.copyInto(this.mouth)
        mouthVertices = vertices
        mouthLengths[0] = 0f
        for (v in 1 until vertices) mouthLengths[v] = mouthLengths[v - 1] + segmentLength(v - 1)
        require(mouthLengths[vertices - 1] > 0f) { "A rift mouth needs a length, but all its vertices are at one point." }
        this.wind = wind
        grains.clear()
        timeToNextSpawn = 0f
    }

    fun update(delta: Float) {
        timeToNextSpawn -= delta
        while (timeToNextSpawn <= 0f) {
            spawnGrain()
            timeToNextSpawn += random.nextFloat(
                min = MIN_SPAWN_INTERVAL,
                max = MAX_SPAWN_INTERVAL
            )
        }
        grains.advanceTime(delta)
        var i = 0
        while (i < grains.count) {
            grains.velocityY[i] -= SINK * delta
            grains.fly(
                i = i,
                delta = delta
            )
            if (grains.time[i] >= LIFE) grains.remove(i) else i++
        }
    }

    fun alphaOf(i: Int): Float {
        val left = 1f - grains.time[i] / LIFE
        return ceil(left * FADE_STEPS) / FADE_STEPS
    }

    private fun segmentLength(start: Int): Float {
        val dx = mouth[start * 2 + 2] - mouth[start * 2]
        val dy = mouth[start * 2 + 3] - mouth[start * 2 + 1]
        return sqrt(dx * dx + dy * dy)
    }

    private fun spawnGrain() {
        if (grains.count == grains.capacity) return
        val distance = random.nextFloat(
            min = 0f,
            max = mouthLengths[mouthVertices - 1]
        )
        var start = 0
        while (start < mouthVertices - 2 && mouthLengths[start + 1] < distance) start++
        val length = mouthLengths[start + 1] - mouthLengths[start]
        if (length <= 0f) return
        val along = (distance - mouthLengths[start]) / length
        val dx = mouth[start * 2 + 2] - mouth[start * 2]
        val dy = mouth[start * 2 + 3] - mouth[start * 2 + 1]
        val offset = random.nextFloat(
            min = -MOUTH_SPREAD,
            max = MOUTH_SPREAD
        )
        grains.add(
            x = mouth[start * 2] + dx * along - dy / length * offset,
            y = mouth[start * 2 + 1] + dy * along + dx / length * offset,
            velocityX = wind.value * random.nextFloat(
                min = MIN_SPEED_X,
                max = MAX_SPEED_X
            ),
            velocityY = random.nextFloat(
                min = MIN_SPEED_Y,
                max = MAX_SPEED_Y
            ),
            variant = random.nextInt(
                min = FIRST_SHADE,
                maxInclusive = SandGrainArt.COLORS - 1
            ).toByte()
        )
        grains.time[grains.count - 1] = random.nextFloat(
            min = 0f,
            max = MAX_START_AGE
        )
    }
}
