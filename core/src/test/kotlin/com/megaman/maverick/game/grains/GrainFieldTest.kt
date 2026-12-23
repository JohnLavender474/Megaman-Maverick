package com.megaman.maverick.game.grains

import com.maverick.game.engine.common.random.SeededRandom
import com.megaman.maverick.game.allocatedBytes
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.ints.shouldBeLessThan
import io.kotest.matchers.shouldBe

private const val STEP = 1f / 60f
private const val WIDTH = 64
private const val HEIGHT = 64
private const val BLOCK_LEFT = 20
private const val BLOCK_RIGHT = 40
private const val BLOCK_TOP = 12

private fun kickDef(vibrationChance: Float = 0f) = GrainKickDef(
    minSpeed = 16f,
    landingSpeed = 64f,
    carry = 0.6f,
    spread = 16f,
    minLift = 16f,
    maxLift = 56f,
    liftPerSpeed = 0.15f,
    landingMinSpeedX = 12f,
    landingMaxSpeedX = 48f,
    landingLiftBoost = 1.5f,
    vibrationChance = vibrationChance,
    vibrationSpeed = 12f
)

private val FLIGHT = GrainFlightDef(
    gravity = 320f,
    windPull = 2.5f,
    wallBounce = 0.3f,
    settleStep = 1f / 60f,
    maxSettleTicks = 2
)

private fun boxedBlock(capacity: Int = 400): GrainField {
    val field = GrainField(
        random = SeededRandom(21L),
        particleCapacity = capacity,
        shadesPerChunk = 3
    )
    field.reset(
        width = WIDTH,
        height = HEIGHT,
        shades = 5
    )
    val grid = field.grid
    for (x in 0 until WIDTH) grid.setSolid(
        x = x,
        y = 0
    )
    for (y in 0 until HEIGHT) {
        grid.setSolid(
            x = 0,
            y = y
        )
        grid.setSolid(
            x = WIDTH - 1,
            y = y
        )
    }
    for (y in 1 until BLOCK_TOP) for (x in BLOCK_LEFT until BLOCK_RIGHT) grid.addGrain(
        x = x,
        y = y,
        shade = 2
    )
    return field
}

private fun GrainField.grainAt(x: Int, y: Int) = GrainGrid.isGrain(
    grid.cellAt(
        x = x,
        y = y
    )
)

/** A toucher runs to and fro through the grains in the wind and lands on them, frame by frame. */
internal class KickedGrainFrames : Runnable {

    private val field = boxedBlock()
    private val kickDef = kickDef(vibrationChance = 0.15f)

    override fun run() {
        var kicked = 0
        for (frame in 0 until 240) {
            val runsRight = frame / 60 % 2 == 0
            val x = if (runsRight) 1f + frame % 60 else 60f - frame % 60
            kicked += field.kick(
                left = x,
                bottom = 1f,
                right = x + 4f,
                top = 8f,
                velocityX = if (runsRight) 60f else -60f,
                velocityY = if (frame % 20 == 0) -100f else 0f,
                def = kickDef
            )
            field.update(
                delta = STEP,
                windVelocityX = 30f,
                def = FLIGHT
            )
        }
        check(kicked > 0 && field.grid.grainCount > 0) { "The frames kick no grain, or no grain settles" }
    }
}

class GrainFieldTest : DescribeSpec({

    describe("a kick") {

        it("takes exactly the grains under the toucher and throws them up and ahead of its move") {
            listOf(1f, -1f).forEach { direction ->
                val field = boxedBlock()
                val kicked = field.kick(
                    left = 26f,
                    bottom = 5f,
                    right = 30f,
                    top = 20f,
                    velocityX = direction * 96f,
                    velocityY = 0f,
                    def = kickDef()
                )
                withClue("direction $direction") {
                    kicked shouldBe 4 * (BLOCK_TOP - 5)
                    field.particles.count shouldBe kicked
                    for (y in 1 until BLOCK_TOP) for (x in BLOCK_LEFT until BLOCK_RIGHT) field.grainAt(
                        x = x,
                        y = y
                    ) shouldBe (x !in 26 until 30 || y < 5)
                    for (i in 0 until field.particles.count) {
                        (field.particles.velocityX[i] * direction) shouldBeGreaterThan 0f
                        field.particles.velocityY[i] shouldBeGreaterThan 0f
                    }
                }
            }
        }

        it("takes nothing from a toucher that stands or walks slowly") {
            val field = boxedBlock()
            field.kick(
                left = 26f,
                bottom = 1f,
                right = 30f,
                top = 20f,
                velocityX = 0f,
                velocityY = 0f,
                def = kickDef()
            ) shouldBe 0
            field.kick(
                left = 26f,
                bottom = 1f,
                right = 30f,
                top = 20f,
                velocityX = 8f,
                velocityY = -20f,
                def = kickDef()
            ) shouldBe 0
            field.particles.count shouldBe 0
        }

        it("throws grains to both sides at a landing") {
            val field = boxedBlock()
            field.kick(
                left = 26f,
                bottom = 8f,
                right = 34f,
                top = 20f,
                velocityX = 0f,
                velocityY = -128f,
                def = kickDef()
            ) shouldBeGreaterThan 0
            val particles = field.particles
            val left = (0 until particles.count).count { particles.velocityX[it] < 0f }
            left shouldBeGreaterThan 0
            left shouldBeLessThan particles.count
        }

        it("leaves the grains in the grid while the flying grains are at capacity") {
            val field = boxedBlock(capacity = 10)
            val before = field.grid.grainCount
            field.kick(
                left = 26f,
                bottom = 1f,
                right = 30f,
                top = 20f,
                velocityX = 96f,
                velocityY = 0f,
                def = kickDef()
            ) shouldBe 10
            field.grid.grainCount shouldBe before - 10
        }

        it("shakes grains of the ring around the toucher loose") {
            val field = boxedBlock()
            field.kick(
                left = 26f,
                bottom = 5f,
                right = 30f,
                top = 20f,
                velocityX = 96f,
                velocityY = 0f,
                def = kickDef(vibrationChance = 1f)
            )
            field.grainAt(
                x = 25,
                y = 8
            ) shouldBe false
            field.grainAt(
                x = 30,
                y = 8
            ) shouldBe false
            field.grainAt(
                x = 27,
                y = 4
            ) shouldBe false
            field.grainAt(
                x = 24,
                y = 8
            ) shouldBe true
        }
    }

    describe("an update") {

        it("settles every kicked grain back into a closed box: none ends on a timer") {
            val field = boxedBlock()
            val total = field.grid.grainCount
            repeat(20) { step ->
                field.kick(
                    left = 20f + step,
                    bottom = 1f,
                    right = 24f + step,
                    top = 20f,
                    velocityX = 96f,
                    velocityY = 0f,
                    def = kickDef(vibrationChance = 0.2f)
                )
                field.update(
                    delta = STEP,
                    windVelocityX = 0f,
                    def = FLIGHT
                )
            }
            field.particles.count shouldBeGreaterThan 0
            repeat(Math.round(10f / STEP)) {
                field.update(
                    delta = STEP,
                    windVelocityX = 0f,
                    def = FLIGHT
                )
            }
            field.particles.count shouldBe 0
            field.grid.grainCount shouldBe total
        }

        it("makes no new objects while grains are kicked, fly and settle") {
            allocatedBytes(KickedGrainFrames::class) shouldBe 0L
        }
    }
})
