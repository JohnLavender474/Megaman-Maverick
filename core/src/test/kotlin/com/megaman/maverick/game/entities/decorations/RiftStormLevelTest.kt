package com.megaman.maverick.game.entities.decorations

import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.weather.BlownDustDef
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.floats.shouldBeLessThanOrEqual
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain

private const val PPM = ConstVals.PPM.toFloat()

private fun BlownDustDef.minSpeed() = kinds[0].minSpeed

private fun BlownDustDef.maxSpeed() = kinds[0].maxSpeed

class RiftStormLevelTest : DescribeSpec({

    describe("the rift storm levels") {

        it("keep at level 4 the violent storm that the rifts had before the levels") {
            val level = RiftStormLevel.of(RiftStormLevel.MAX)
            RiftStormLevel.MAX shouldBe 4
            level.hazeRegionA shouldBe RiftBackdrop.RIFT_A
            level.hazeRegionB shouldBe RiftBackdrop.RIFT_B
            level.hazeFrameTime shouldBe 0.15f
            level.clusters.minInterval shouldBe 0.018f
            level.clusters.maxInterval shouldBe 0.034f
            level.clusters.minRiseSpeed shouldBe -14f
            level.clusters.maxRiseSpeed shouldBe 14f
            level.clusters.minSpeed() shouldBe 150f
            level.clusters.maxSpeed() shouldBe 260f
            level.denseClusters.minInterval shouldBe 0.009f
            level.denseClusters.maxInterval shouldBe 0.017f
            val clumps = level.clumps.shouldNotBeNull()
            clumps.minInterval shouldBe 0.45f
            clumps.maxInterval shouldBe 0.9f
            clumps.minSpeed() shouldBe 120f
            clumps.maxSpeed() shouldBe 190f
            val grains = level.grains.shouldNotBeNull()
            grains.minSpeedX shouldBe 13f * PPM
            grains.maxSpeedX shouldBe 17.5f * PPM
            grains.minBurstSpawnInterval shouldBe 0.008f
            grains.maxBurstSpawnInterval shouldBe 0.016f
            grains.maxStreakNesPx shouldBe 3
            grains.reach shouldBe 17.5f * PPM * 1.15f * 0.3f
        }

        it("draw the calm, hazy and dusty art at levels 0 to 2, and the storm haze at 3 and 4") {
            RiftStormLevel.of(0).hazeRegionA shouldBe "RiftCalmA"
            RiftStormLevel.of(0).hazeRegionB shouldBe "RiftCalmB"
            RiftStormLevel.of(1).hazeRegionA shouldBe "RiftHazyA"
            RiftStormLevel.of(1).hazeRegionB shouldBe "RiftHazyB"
            RiftStormLevel.of(2).hazeRegionA shouldBe "RiftDustyA"
            RiftStormLevel.of(2).hazeRegionB shouldBe "RiftDustyB"
            RiftStormLevel.of(3).hazeRegionA shouldBe RiftBackdrop.RIFT_A
            RiftStormLevel.of(3).hazeRegionB shouldBe RiftBackdrop.RIFT_B
        }

        it("blow faster, denser dust and faster haze with each level") {
            for (level in 1..RiftStormLevel.MAX) withClue("level ${level - 1} to $level") {
                val calmer = RiftStormLevel.of(level - 1)
                val stormier = RiftStormLevel.of(level)
                stormier.hazeFrameTime shouldBeLessThanOrEqual calmer.hazeFrameTime
                stormier.clusters.maxInterval shouldBeLessThan calmer.clusters.maxInterval
                stormier.clusters.minInterval shouldBeLessThan calmer.clusters.minInterval
                stormier.clusters.minSpeed() shouldBeGreaterThanOrEqual calmer.clusters.minSpeed()
                stormier.clusters.maxSpeed() shouldBeGreaterThanOrEqual calmer.clusters.maxSpeed()
                stormier.denseClusters.maxInterval shouldBe stormier.clusters.maxInterval / 2f
                val calmerClumps = calmer.clumps
                if (calmerClumps != null)
                    stormier.clumps.shouldNotBeNull().maxInterval shouldBeLessThanOrEqual calmerClumps.maxInterval
            }
            RiftStormLevel.of(0).hazeFrameTime shouldBeGreaterThan RiftStormLevel.of(RiftStormLevel.MAX).hazeFrameTime
        }

        it("blow no clumps at levels 0 and 1, and grains only at levels 3 and 4, faster at 4") {
            RiftStormLevel.of(0).clumps.shouldBeNull()
            RiftStormLevel.of(1).clumps.shouldBeNull()
            RiftStormLevel.of(2).clumps.shouldNotBeNull()
            for (level in 0..2) RiftStormLevel.of(level).grains.shouldBeNull()
            val level3 = RiftStormLevel.of(3).grains.shouldNotBeNull()
            val level4 = RiftStormLevel.of(4).grains.shouldNotBeNull()
            level3.maxSpeedX shouldBeLessThan level4.maxSpeedX
            level3.minSpeedX shouldBeLessThan level4.minSpeedX
            level3.maxBurstSpawnInterval shouldBeGreaterThan level4.maxBurstSpawnInterval
            level3.reach shouldBeLessThan level4.reach
        }

        it("shine the sun beams full at level 0, at 2/3 at 1, at 1/3 at 2, and not at 3 and 4") {
            (0..RiftStormLevel.MAX).map { RiftStormLevel.of(it).sunBeamDensityRow } shouldBe listOf(0, 1, 2, null, null)
        }

        it("read a rift's map value, with no value as level 4") {
            RiftStormLevel.ofMapValue(
                value = null,
                riftId = 7
            ).level shouldBe RiftStormLevel.MAX
            RiftStormLevel.ofMapValue(
                value = 1,
                riftId = 7
            ).level shouldBe 1
        }

        it("refuse a map value that is not an int from 0 to 4, and name the rift") {
            listOf(-1, 5, "2", 2f).forEach { value ->
                withClue("value $value") {
                    shouldThrow<IllegalArgumentException> {
                        RiftStormLevel.ofMapValue(
                            value = value,
                            riftId = 940
                        )
                    }.message shouldContain "id=940"
                }
            }
        }
    }
})
