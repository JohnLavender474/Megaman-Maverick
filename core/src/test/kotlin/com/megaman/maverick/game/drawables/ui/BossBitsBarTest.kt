package com.megaman.maverick.game.drawables.ui

import com.badlogic.gdx.assets.AssetManager
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion
import com.badlogic.gdx.utils.ObjectIntMap
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.TestAtlas
import com.megaman.maverick.game.screens.levels.stats.BossHealthHandler
import com.megaman.maverick.game.testTexture
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk

private data class Runs(val lowRegion: Int, val lowCount: Int, val highRegion: Int, val highCount: Int)

private data class DrawnBits(val standard: Int, val phase2: Int)

private fun runs(phase: Int, phases: Int, count: Int, max: Int = 30) =
    BossBitsBar.runs(phase, phases, count, max, BossBitRuns()).let {
        Runs(it.lowRegion, it.lowCount, it.highRegion, it.highCount)
    }

private class DeductedDrawnBits(val phase1Bits: Int, val phase2Bits: Int)

private fun drawnBits(phase: Int, count: Int, deductedBitsEnd: Int, deductedBitsShown: Boolean): DeductedDrawnBits {
    val phase1Texture = testTexture()
    val phase2Texture = testTexture()
    val atlasRegions = mapOf(
        ConstKeys.STANDARD to AtlasRegion(phase1Texture, 0, 0, 8, 2),
        BossBitsBar.PHASE_2_BITS to AtlasRegion(phase2Texture, 0, 0, 8, 2),
        ConstKeys.BLACK to AtlasRegion(testTexture(), 0, 0, 8, 2)
    )
    val atlas = TestAtlas { atlasRegions[it] }
    val assets = mockk<AssetManager>(relaxed = true)
    every { assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
    val regions = gdxArrayOf(ConstKeys.STANDARD, BossBitsBar.PHASE_2_BITS)
    val bar = BossBitsBar(
        assMan = assets,
        regionsByGroup = gdxArrayOf(regions),
        x = 0f,
        y = 0f,
        regionsSupplier = { regions },
        phaseSupplier = { phase },
        countSupplier = { count },
        maxSupplier = { 30 }
    )
    bar.init()
    bar.deductedBitsEnd = deductedBitsEnd
    bar.deductedBitsShown = deductedBitsShown
    val draws = ObjectIntMap<Texture>()
    val batch = mockk<Batch>()
    every { batch.draw(any<Texture>(), any<FloatArray>(), any(), any()) } answers {
        draws.getAndIncrement(firstArg(), 0, 1)
        Unit
    }
    bar.draw(batch)
    return DeductedDrawnBits(
        phase1Bits = draws.get(phase1Texture, 0),
        phase2Bits = draws.get(phase2Texture, 0)
    )
}

class BossBitsBarTest : DescribeSpec({

    describe("the deducted bits of a 2-phase boss") {
        it("in phase 1 blink red over black, then show the phase-2 bits after the blink") {
            val on = drawnBits(
                phase = 1,
                count = 20,
                deductedBitsEnd = 24,
                deductedBitsShown = true
            )
            on.phase1Bits shouldBe 24
            on.phase2Bits shouldBe 6
            val off = drawnBits(
                phase = 1,
                count = 20,
                deductedBitsEnd = 24,
                deductedBitsShown = false
            )
            off.phase1Bits shouldBe 20
            off.phase2Bits shouldBe 6
            val after = drawnBits(
                phase = 1,
                count = 20,
                deductedBitsEnd = 0,
                deductedBitsShown = false
            )
            after.phase1Bits shouldBe 20
            after.phase2Bits shouldBe 10
        }

        it("in phase 2 blink red over black, then show black") {
            val on = drawnBits(
                phase = 2,
                count = 20,
                deductedBitsEnd = 24,
                deductedBitsShown = true
            )
            on.phase2Bits shouldBe 24
            val off = drawnBits(
                phase = 2,
                count = 20,
                deductedBitsEnd = 24,
                deductedBitsShown = false
            )
            off.phase2Bits shouldBe 20
        }
    }

    describe("the bit runs of a 1-phase boss") {
        it("draw the health in the phase-1 region over black") {
            runs(phase = 1, phases = 1, count = 30) shouldBe Runs(0, 30, BossBitRuns.NO_REGION, 0)
            runs(phase = 1, phases = 1, count = 12) shouldBe Runs(0, 12, BossBitRuns.NO_REGION, 0)
            runs(phase = 1, phases = 1, count = 0) shouldBe Runs(0, 0, BossBitRuns.NO_REGION, 0)
        }
    }

    describe("the bit runs of a 2-phase boss") {
        it("fill the lost bits of phase 1 with the phase-2 region") {
            runs(phase = 1, phases = 2, count = 30) shouldBe Runs(0, 30, 1, 0)
            runs(phase = 1, phases = 2, count = 18) shouldBe Runs(0, 18, 1, 12)
            runs(phase = 1, phases = 2, count = 0) shouldBe Runs(0, 0, 1, 30)
        }

        it("draw the last phase over black") {
            runs(phase = 2, phases = 2, count = 30) shouldBe Runs(1, 30, BossBitRuns.NO_REGION, 0)
            runs(phase = 2, phases = 2, count = 9) shouldBe Runs(1, 9, BossBitRuns.NO_REGION, 0)
            runs(phase = 2, phases = 2, count = 0) shouldBe Runs(1, 0, BossBitRuns.NO_REGION, 0)
        }

        it("clamp a count outside 0 to max") {
            runs(phase = 1, phases = 2, count = 40) shouldBe Runs(0, 30, 1, 0)
            runs(phase = 1, phases = 2, count = -3) shouldBe Runs(0, 0, 1, 30)
        }
    }

    describe("the intro fill") {
        fun fill(phases: Int, max: Int = 30) = (0 until max * phases).map { bit ->
            val phase = BossHealthHandler.phaseAtFillBit(bit, max, phases)
            runs(phase, phases, BossHealthHandler.countAtFillBit(bit, max), max)
        }

        it("of a 2-phase boss fills the phase-2 color over black first, then the phase-1 color over it") {
            val steps = fill(phases = 2)
            steps.size shouldBe 60
            steps.take(30) shouldBe (1..30).map { Runs(1, it, BossBitRuns.NO_REGION, 0) }
            steps.drop(30) shouldBe (1..30).map { Runs(0, it, 1, 30 - it) }
        }

        it("of a 1-phase boss fills the phase-1 color over black, one bit at each step") {
            fill(phases = 1) shouldBe (1..30).map { Runs(0, it, BossBitRuns.NO_REGION, 0) }
        }
    }
    describe("the drawn bits") {
        it("follow the regions of the current health phase group after the phase count goes from 2 to 1") {
            val standard = testTexture()
            val phase2 = testTexture()
            val atlasRegions = mapOf(
                ConstKeys.STANDARD to AtlasRegion(standard, 0, 0, 8, 2),
                BossBitsBar.PHASE_2_BITS to AtlasRegion(phase2, 0, 0, 8, 2),
                ConstKeys.BLACK to AtlasRegion(testTexture(), 0, 0, 8, 2)
            )
            val atlas = TestAtlas { atlasRegions[it] }
            val assets = mockk<AssetManager>(relaxed = true)
            every { assets.get(any<String>(), TextureAtlas::class.java) } returns atlas

            val groups = gdxArrayOf(
                gdxArrayOf(ConstKeys.STANDARD, BossBitsBar.PHASE_2_BITS),
                gdxArrayOf(ConstKeys.STANDARD)
            )
            var group = 0
            var phase = 1
            var count = 18
            val bar = BossBitsBar(
                assMan = assets,
                regionsByGroup = groups,
                x = 0f,
                y = 0f,
                regionsSupplier = { groups[group] },
                phaseSupplier = { phase },
                countSupplier = { count },
                maxSupplier = { 30 }
            )
            bar.init()

            val drawn = mutableMapOf<Texture, Int>()
            val batch = mockk<Batch>(relaxed = true)
            every { batch.draw(any<Texture>(), any<FloatArray>(), any<Int>(), any<Int>()) } answers {
                val texture = firstArg<Texture>()
                drawn[texture] = (drawn[texture] ?: 0) + 1
            }

            fun draw(): DrawnBits {
                drawn.clear()
                bar.draw(batch)
                return DrawnBits(
                    standard = drawn[standard] ?: 0,
                    phase2 = drawn[phase2] ?: 0
                )
            }

            draw() shouldBe DrawnBits(
                standard = 18,
                phase2 = 12
            )
            phase = 2
            count = 10
            draw() shouldBe DrawnBits(
                standard = 0,
                phase2 = 10
            )
            group = 1
            phase = 1
            count = 18
            draw() shouldBe DrawnBits(
                standard = 18,
                phase2 = 0
            )
        }
    }
})
