package com.megaman.maverick.game.grains

import com.maverick.game.engine.common.random.GameRandom
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/**
 * The grains of one area, in cells with y up: the settled ones in [grid], the kicked ones in [particles]. A kick
 * turns each grain under the toucher into a flying grain, and shakes a few grains of the ring around it loose; a
 * flying grain settles back into the grid where it comes down. No grain ends on a timer: one ends only when it leaves
 * the grid.
 */
class GrainField(private val random: GameRandom, particleCapacity: Int, shadesPerChunk: Int) {

    val grid = GrainGrid()
    val particles = GrainParticles(particleCapacity)
    val shadeWindows = GrainShadeWindows(shadesPerChunk)

    private var settleTime = 0f

    fun reset(width: Int, height: Int, shades: Int) {
        grid.reset(
            width = width,
            height = height
        )
        particles.clear()
        shadeWindows.reset(
            grid = grid,
            shades = shades
        )
        settleTime = 0f
    }

    /**
     * Runs once per contact step, so a toucher that moves through the grains keeps kicking the ones it reaches. A
     * grain under the toucher while [particles] is full stays in the grid.
     *
     * @return the count of grains kicked from under the toucher
     */
    fun kick(
        left: Float,
        bottom: Float,
        right: Float,
        top: Float,
        velocityX: Float,
        velocityY: Float,
        def: GrainKickDef
    ): Int {
        val isLanding = velocityY < -def.landingSpeed
        if (!isLanding && abs(velocityX) < def.minSpeed) return 0
        val firstX = max(floor(left).toInt(), 0)
        val lastX = min(ceil(right).toInt(), grid.width) - 1
        val firstY = max(floor(bottom).toInt(), 0)
        val lastY = min(ceil(top).toInt(), grid.height) - 1
        if (firstX > lastX || firstY > lastY) return 0
        val centerX = (left + right) / 2f
        var kicked = 0
        for (y in firstY..lastY) for (x in firstX..lastX) {
            if (particles.isFull()) return kicked
            val shade = grid.removeGrain(
                x = x,
                y = y
            )
            if (shade < 0) continue
            val velocity = if (isLanding) landingSpeedX(
                x = x,
                centerX = centerX,
                def = def
            ) else velocityX * def.carry + random.nextFloat(
                min = -def.spread,
                max = def.spread
            )
            val lift = random.nextFloat(
                min = def.minLift,
                max = def.maxLift
            )
            particles.add(
                x = x + 0.5f,
                y = y + 0.5f,
                velocityX = velocity,
                velocityY = if (isLanding) lift * def.landingLiftBoost else lift + abs(velocityX) * def.liftPerSpeed,
                shade = shade
            )
            kicked++
        }
        shakeRing(
            firstX = firstX - 1,
            firstY = firstY - 1,
            lastX = lastX + 1,
            lastY = lastY + 1,
            def = def
        )
        return kicked
    }

    fun update(delta: Float, windVelocityX: Float, def: GrainFlightDef) {
        settleTime += delta
        var ticks = 0
        while (settleTime >= def.settleStep) {
            if (ticks == def.maxSettleTicks) {
                settleTime = 0f
                break
            }
            grid.settle(random)
            settleTime -= def.settleStep
            ticks++
        }
        particles.update(
            delta = delta,
            grid = grid,
            gravity = def.gravity,
            windVelocityX = windVelocityX,
            windPull = def.windPull,
            wallBounce = def.wallBounce
        )
        shadeWindows.refresh(grid)
    }

    private fun landingSpeedX(x: Int, centerX: Float, def: GrainKickDef): Float {
        val offset = x + 0.5f - centerX
        val side = when {
            offset > 0f -> 1f
            offset < 0f -> -1f
            random.nextBoolean() -> 1f
            else -> -1f
        }
        return side * random.nextFloat(
            min = def.landingMinSpeedX,
            max = def.landingMaxSpeedX
        )
    }

    private fun shakeRing(firstX: Int, firstY: Int, lastX: Int, lastY: Int, def: GrainKickDef) {
        for (y in firstY..lastY) for (x in firstX..lastX) {
            if (y != firstY && y != lastY && x != firstX && x != lastX) continue
            if (particles.isFull()) return
            if (!grid.isInside(
                    x = x,
                    y = y
                ) || !GrainGrid.isGrain(
                    grid.cellAt(
                        x = x,
                        y = y
                    )
                )
            ) continue
            if (random.nextFloat(
                    min = 0f,
                    max = 1f
                ) >= def.vibrationChance
            ) continue
            val shade = grid.removeGrain(
                x = x,
                y = y
            )
            particles.add(
                x = x + 0.5f,
                y = y + 0.5f,
                velocityX = random.nextFloat(
                    min = -def.vibrationSpeed,
                    max = def.vibrationSpeed
                ),
                velocityY = random.nextFloat(
                    min = 0f,
                    max = def.vibrationSpeed
                ),
                shade = shade
            )
        }
    }
}
