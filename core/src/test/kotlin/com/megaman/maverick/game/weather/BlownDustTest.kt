package com.megaman.maverick.game.weather

import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.random.SeededRandom
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstVals
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.floats.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk

private const val GRID = ConstVals.GAME_PX_PER_NES_PX
private const val STEP = 1f / 60f
private const val SLOW = 100f
private const val FAST = 300f
private const val ORIGIN = 1000f

private class DustDraw(val region: TextureRegion, val left: Float, val bottom: Float, val width: Float)

private fun dustKind(width: Float, speed: Float, height: Float = 8f, frameTime: Float = 0f) = BlownDustKind(
    width = width,
    height = height,
    minSpeed = speed,
    maxSpeed = speed,
    share = 1f,
    frameTime = frameTime
)

private fun dustDef(interval: Float, vararg kinds: BlownDustKind) = BlownDustDef(
    minInterval = interval,
    maxInterval = interval,
    minRiseSpeed = 0f,
    maxRiseSpeed = 0f,
    kinds = gdxArrayOf(*kinds)
)

class BlownDustTest : DescribeSpec({

    val band = GameRectangle(
        x = 0f,
        y = 0f,
        width = 400f,
        height = 200f
    )
    val slowFrames = gdxArrayOf(TextureRegion())
    val fastFrames = gdxArrayOf(TextureRegion(), TextureRegion())

    fun dust(vararg frames: Array<TextureRegion>, capacity: Int = 100) = BlownDust(
        random = SeededRandom(5L),
        capacity = capacity,
        frames = gdxArrayOf(*frames)
    )

    fun BlownDust.draws(): List<DustDraw> {
        val batch = mockk<Batch>(relaxed = true)
        val draws = mutableListOf<DustDraw>()
        every {
            batch.draw(any<TextureRegion>(), any(), any(), any(), any(), any(), any(), any(), any(), any())
        } answers {
            draws.add(
                DustDraw(
                    region = arg(0),
                    left = arg<Float>(1) - ORIGIN,
                    bottom = arg(2),
                    width = arg(5)
                )
            )
        }
        draw(
            batch = batch,
            originX = ORIGIN,
            originY = 0f
        )
        return draws
    }

    fun BlownDust.run(seconds: Float) = repeat(Math.round(seconds / STEP)) {
        update(
            delta = STEP,
            band = band
        )
    }

    describe("blown dust") {

        listOf(Facing.LEFT, Facing.RIGHT).forEach { wind ->
            it("comes in at the upwind edge of its band, blows across it and is gone past the other edge (wind $wind)") {
                val dust = dust(slowFrames)
                dust.reset(
                    def = dustDef(100f, dustKind(width = 16f, speed = FAST)),
                    wind = wind
                )
                dust.run(STEP)
                val start = dust.draws().single()
                if (wind == Facing.LEFT) start.left shouldBeGreaterThanOrEqual band.getMaxX() - FAST * STEP - GRID
                else start.left shouldBeLessThanOrEqual -16f + FAST * STEP

                dust.run(1f)
                (dust.draws().single().left - start.left) * wind.value shouldBeGreaterThan FAST - 2f * GRID

                dust.run(0.5f)
                dust.draws().shouldBeEmpty()
            }
        }

        it("fills its band in a warm-up, so that it does not have to blow in") {
            val dust = dust(slowFrames)
            dust.reset(
                def = dustDef(0.1f, dustKind(width = 16f, speed = SLOW)),
                wind = Facing.LEFT
            )
            dust.draws().shouldBeEmpty()
            dust.warmUp(
                seconds = 4.5f,
                band = band
            )
            val draws = dust.draws()
            draws.minOf { it.left } shouldBeLessThan 50f
            draws.maxOf { it.left } shouldBeGreaterThan 350f
        }

        it("stops at its capacity, and starts empty again at a reset") {
            val def = dustDef(0.05f, dustKind(width = 16f, speed = SLOW))
            val dust = dust(
                slowFrames,
                capacity = 5
            )
            dust.reset(
                def = def,
                wind = Facing.LEFT
            )
            dust.run(2f)
            dust.draws().size shouldBe 5
            dust.reset(
                def = def,
                wind = Facing.LEFT
            )
            dust.draws().shouldBeEmpty()
        }

        it("keeps the size, the speed and the frames of its kind for each piece while others leave") {
            val dust = dust(slowFrames, fastFrames)
            dust.reset(
                def = dustDef(
                    0.05f,
                    dustKind(width = 16f, speed = SLOW),
                    dustKind(width = 32f, speed = FAST, frameTime = 0.1f)
                ),
                wind = Facing.LEFT
            )
            dust.run(2f)
            var slowSeen = false
            val fastRegions = mutableSetOf<TextureRegion>()
            repeat(30) {
                val before = dust.draws()
                dust.run(STEP)
                val after = dust.draws()
                after.forEach { piece ->
                    withClue("width ${piece.width}") {
                        if (piece.width == 16f) {
                            slowSeen = true
                            piece.region shouldBe slowFrames[0]
                        } else {
                            piece.width shouldBe 32f
                            fastFrames.contains(piece.region, true) shouldBe true
                            fastRegions.add(piece.region)
                        }
                        val speed = if (piece.width == 16f) SLOW else FAST
                        val isNew = piece.left >= band.getMaxX() - speed * STEP - GRID
                        val moved = before.any { last ->
                            last.width == piece.width && last.bottom == piece.bottom &&
                                last.left - piece.left >= speed * STEP - GRID &&
                                last.left - piece.left <= speed * STEP + GRID
                        }
                        (isNew || moved) shouldBe true
                    }
                }
            }
            slowSeen shouldBe true
            fastRegions.size shouldBe 2
        }

        it("stays inside the height of its band, and has no piece of a kind that is taller") {
            val dust = dust(slowFrames, fastFrames)
            dust.reset(
                def = dustDef(
                    0.02f,
                    dustKind(width = 16f, speed = SLOW, height = 190f),
                    dustKind(width = 32f, speed = SLOW, height = 210f)
                ),
                wind = Facing.LEFT
            )
            dust.run(3f)
            val draws = dust.draws()
            draws.map { it.width }.distinct() shouldBe listOf(16f)
            draws.minOf { it.bottom } shouldBeGreaterThanOrEqual 0f
            draws.maxOf { it.bottom } shouldBeLessThanOrEqual 10f
        }

        it("refuses a def with another number of kinds than its frame lists") {
            shouldThrow<IllegalArgumentException> {
                dust(slowFrames, fastFrames).reset(
                    def = dustDef(1f, dustKind(width = 16f, speed = SLOW)),
                    wind = Facing.LEFT
                )
            }
        }
    }
})
