package com.megaman.maverick.game.entities.decorations

import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.random.GameRandom
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.weather.DebrisPieces
import com.megaman.maverick.game.weather.fly
import kotlin.math.ceil

/**
 * The sand grains that the wind blows out of a [RiftBackdrop], in game px with y up. Grains start anywhere in the
 * rows of the rift's opening, fly downwind a short way and fade out at the end of [LIFE]. They land nowhere and build
 * nothing. They use the [LIGHT_SHADES] lightest grain shades.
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
    }

    val grains = DebrisPieces(CAPACITY)

    private var wind = Facing.LEFT
    private var timeToNextSpawn = 0f

    fun reset(wind: Facing) {
        this.wind = wind
        grains.clear()
        timeToNextSpawn = 0f
    }

    fun update(delta: Float, band: GameRectangle) {
        timeToNextSpawn -= delta
        while (timeToNextSpawn <= 0f) {
            spawnGrain(band)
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

    private fun spawnGrain(band: GameRectangle) {
        if (grains.count == grains.capacity) return
        grains.add(
            x = random.nextFloat(
                min = band.getX(),
                max = band.getMaxX()
            ),
            y = random.nextFloat(
                min = band.getY(),
                max = band.getMaxY()
            ),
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
