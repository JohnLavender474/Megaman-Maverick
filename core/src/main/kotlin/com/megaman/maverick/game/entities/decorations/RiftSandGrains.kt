package com.megaman.maverick.game.entities.decorations

import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.random.GameRandom
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.utils.OwnedArray
import com.megaman.maverick.game.weather.DebrisPieces
import com.megaman.maverick.game.weather.fly
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlin.math.sqrt

class RiftGrainTuning(
    val minSpeedX: Float,
    val maxSpeedX: Float,
    val minBurstSpawnInterval: Float,
    val maxBurstSpawnInterval: Float,
    val maxStreakNesPx: Int
) {
    val reach = maxSpeedX * RiftSandGrains.BURST_SPEED_SCALE * RiftSandGrains.LIFE
}

/**
 * The sand grains that a violent storm outside blows through a [RiftBackdrop], in game px with y up. Grains start
 * along the mouth of the rift, a polyline drawn along its open crack, at most [MOUTH_SPREAD] off the line; they fly
 * downwind a short way as streaks and fade out at the end of [LIFE], or end at once in a stop rect ([addStop], for
 * example a block that the rift's sensor has touched). They land nowhere and build nothing. They use the
 * [LIGHT_SHADES] lightest grain shades.
 *
 * The wind comes in a rhythm of its own, from the random that the owner passes in: bursts of dense, faster grains and
 * lulls of a few slow ones. No storm push reaches the rift's room. The speeds, the burst density and the streak length
 * come from the [RiftGrainTuning] of each [reset].
 */
class RiftSandGrains(private val random: GameRandom) {

    companion object {
        const val CAPACITY = 40
        const val LIFE = 0.3f
        const val MAX_START_AGE = 0.08f
        const val MIN_BURST_TIME = 0.5f
        const val MAX_BURST_TIME = 0.9f
        const val MIN_LULL_TIME = 0.8f
        const val MAX_LULL_TIME = 1.8f
        const val MIN_LULL_SPAWN_INTERVAL = 0.06f
        const val MAX_LULL_SPAWN_INTERVAL = 0.12f
        const val BURST_SPEED_SCALE = 1.15f
        const val MIN_SPEED_Y = -1.1875f * ConstVals.PPM
        const val MAX_SPEED_Y = 0.5f * ConstVals.PPM
        const val SINK = 2f * ConstVals.PPM
        const val STREAK_TIME = 1f / 90f
        const val FADE_STEPS = 4
        const val LIGHT_SHADES = 3
        const val FIRST_SHADE = SandGrainArt.COLORS - LIGHT_SHADES
        const val MOUTH_SPREAD = SandGrainArt.SIZE
    }

    val grains = DebrisPieces(CAPACITY)

    private var wind = Facing.LEFT
    private lateinit var tuning: RiftGrainTuning
    private var timeToNextSpawn = 0f
    private var inBurst = false
    private var phaseTimeLeft = 0f
    private var mouth = FloatArray(0)
    private var mouthLengths = FloatArray(0)
    private var mouthVertices = 0
    private val stops = OwnedArray { GameRectangle() }

    fun reset(wind: Facing, mouth: FloatArray, tuning: RiftGrainTuning) {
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
        require(mouthLengths[vertices - 1] > 0f) {
            "A rift mouth needs a length, but all its vertices are at one point."
        }
        this.wind = wind
        this.tuning = tuning
        grains.clear()
        stops.clear()
        timeToNextSpawn = 0f
        inBurst = random.nextBoolean()
        phaseTimeLeft = phaseTime()
    }

    fun update(delta: Float) {
        phaseTimeLeft -= delta
        while (phaseTimeLeft <= 0f) {
            inBurst = !inBurst
            phaseTimeLeft += phaseTime()
        }
        timeToNextSpawn -= delta
        while (timeToNextSpawn <= 0f) {
            spawnGrain()
            timeToNextSpawn += spawnInterval()
        }
        grains.advanceTime(delta)
        var i = 0
        while (i < grains.count) {
            grains.velocityY[i] -= SINK * delta
            grains.fly(
                i = i,
                delta = delta
            )
            if (grains.time[i] >= LIFE || isInStop(i)) grains.remove(i) else i++
        }
    }

    fun addStop(bounds: GameRectangle) {
        if (stops.any { it == bounds }) return
        stops.add().set(bounds)
    }

    fun alphaOf(i: Int): Float {
        val left = 1f - grains.time[i] / LIFE
        return ceil(left * FADE_STEPS) / FADE_STEPS
    }

    fun streakNesPxOf(i: Int) =
        (abs(grains.velocityX[i]) * STREAK_TIME / SandGrainArt.SIZE).roundToInt().coerceIn(
            minimumValue = 1,
            maximumValue = tuning.maxStreakNesPx
        )

    fun streakLeftOf(i: Int): Float {
        val half = SandGrainArt.SIZE / 2f
        return if (wind == Facing.LEFT) grains.x[i] - half
        else grains.x[i] + half - streakNesPxOf(i) * SandGrainArt.SIZE
    }

    private fun isInStop(i: Int) = stops.any {
        it.contains(
            x = grains.x[i],
            y = grains.y[i]
        )
    }

    private fun phaseTime() = if (inBurst) random.nextFloat(
        min = MIN_BURST_TIME,
        max = MAX_BURST_TIME
    ) else random.nextFloat(
        min = MIN_LULL_TIME,
        max = MAX_LULL_TIME
    )

    private fun spawnInterval() = if (inBurst) random.nextFloat(
        min = tuning.minBurstSpawnInterval,
        max = tuning.maxBurstSpawnInterval
    ) else random.nextFloat(
        min = MIN_LULL_SPAWN_INTERVAL,
        max = MAX_LULL_SPAWN_INTERVAL
    )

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
            velocityX = wind.value * (if (inBurst) BURST_SPEED_SCALE else 1f) * random.nextFloat(
                min = tuning.minSpeedX,
                max = tuning.maxSpeedX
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
