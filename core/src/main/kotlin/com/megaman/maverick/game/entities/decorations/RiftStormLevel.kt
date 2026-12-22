package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.special.SandstormCalmDust
import com.megaman.maverick.game.weather.BlownDustDef
import com.megaman.maverick.game.weather.BlownDustKind

/**
 * How hard the storm outside a [RiftBackdrop] blows, from 0 (calm, a clear sky) to [MAX] (a violent storm), and the
 * tunings of each level: the haze art and its frame time, the dust clusters and clumps, the sand grains, and the
 * strength of the [SunBeam]s that shine through the rift.
 *
 * @param hazeRegionA the haze art of a rift of shape A, in the `Sky/` regions of the Sandstorm atlas.
 * @param hazeRegionB the haze art of a rift of shape B.
 * @param clumps null where no clumps blow.
 * @param grains null where the wind blows no grains, and a rift with `grains=true` is refused.
 * @param sunBeamDensityRow the row of the sun beam art, 0 for full to 2 for sparse; null where the haze hides the sun.
 */
class RiftStormLevel private constructor(
    val level: Int,
    val hazeRegionA: String,
    val hazeRegionB: String,
    val hazeFrameTime: Float,
    val clusters: BlownDustDef,
    val denseClusters: BlownDustDef,
    val clumps: BlownDustDef?,
    val grains: RiftGrainTuning?,
    val sunBeamDensityRow: Int?
) {

    companion object {
        const val MAX = 4
        private const val CLUSTER_RISE_SPEED = 14f
        val CLUMP = BlownDustKind(
            width = SandstormCalmDust.CLUMP_SMALL.width,
            height = SandstormCalmDust.CLUMP_SMALL.height,
            minSpeed = 120f,
            maxSpeed = 190f,
            share = 1f,
            frameTime = SandstormCalmDust.CLUMP_SMALL.frameTime
        )
        private val CLUMPS = BlownDustDef(
            minInterval = 0.45f,
            maxInterval = 0.9f,
            minRiseSpeed = 0f,
            maxRiseSpeed = 0f,
            kinds = gdxArrayOf(CLUMP)
        )
        private val LEVELS = gdxArrayOf(
            level(
                level = 0,
                hazeRegionA = "RiftCalmA",
                hazeRegionB = "RiftCalmB",
                hazeFrameTime = 0.3f,
                minClusterInterval = 0.3f,
                maxClusterInterval = 0.5f,
                minClusterSpeed = 40f,
                maxClusterSpeed = 70f,
                clumps = null,
                grains = null,
                sunBeamDensityRow = 0
            ),
            level(
                level = 1,
                hazeRegionA = "RiftHazyA",
                hazeRegionB = "RiftHazyB",
                hazeFrameTime = 0.25f,
                minClusterInterval = 0.12f,
                maxClusterInterval = 0.2f,
                minClusterSpeed = 70f,
                maxClusterSpeed = 110f,
                clumps = null,
                grains = null,
                sunBeamDensityRow = 1
            ),
            level(
                level = 2,
                hazeRegionA = "RiftDustyA",
                hazeRegionB = "RiftDustyB",
                hazeFrameTime = 0.2f,
                minClusterInterval = 0.05f,
                maxClusterInterval = 0.09f,
                minClusterSpeed = 100f,
                maxClusterSpeed = 170f,
                clumps = BlownDustDef(
                    minInterval = 1.2f,
                    maxInterval = 2f,
                    minRiseSpeed = 0f,
                    maxRiseSpeed = 0f,
                    kinds = gdxArrayOf(CLUMP)
                ),
                grains = null,
                sunBeamDensityRow = 2
            ),
            level(
                level = 3,
                hazeRegionA = "RiftHazeA",
                hazeRegionB = "RiftHazeB",
                hazeFrameTime = 0.15f,
                minClusterInterval = 0.027f,
                maxClusterInterval = 0.051f,
                minClusterSpeed = 150f,
                maxClusterSpeed = 260f,
                clumps = CLUMPS,
                grains = RiftGrainTuning(
                    minSpeedX = 10f * ConstVals.PPM,
                    maxSpeedX = 14f * ConstVals.PPM,
                    minBurstSpawnInterval = 0.012f,
                    maxBurstSpawnInterval = 0.024f,
                    maxStreakNesPx = 2
                ),
                sunBeamDensityRow = null
            ),
            level(
                level = MAX,
                hazeRegionA = "RiftHazeA",
                hazeRegionB = "RiftHazeB",
                hazeFrameTime = 0.15f,
                minClusterInterval = 0.018f,
                maxClusterInterval = 0.034f,
                minClusterSpeed = 150f,
                maxClusterSpeed = 260f,
                clumps = CLUMPS,
                grains = RiftGrainTuning(
                    minSpeedX = 13f * ConstVals.PPM,
                    maxSpeedX = 17.5f * ConstVals.PPM,
                    minBurstSpawnInterval = 0.008f,
                    maxBurstSpawnInterval = 0.016f,
                    maxStreakNesPx = 3
                ),
                sunBeamDensityRow = null
            )
        )

        fun of(level: Int): RiftStormLevel = LEVELS[level]

        /**
         * @param value the `storm_level` of a rift's map object as the map gives it; null when the rift has none,
         * which means [MAX].
         */
        fun ofMapValue(value: Any?, riftId: Int?): RiftStormLevel {
            val level = value ?: MAX
            if (level !is Int || level < 0 || level > MAX) throw IllegalArgumentException(
                "${RiftBackdrop.TAG} (id=$riftId) has ${RiftBackdrop.STORM_LEVEL_KEY}=$value. Set it to an int from " +
                    "0 (calm) to $MAX (violent storm, the default)."
            )
            return LEVELS[level]
        }

        private fun level(
            level: Int,
            hazeRegionA: String,
            hazeRegionB: String,
            hazeFrameTime: Float,
            minClusterInterval: Float,
            maxClusterInterval: Float,
            minClusterSpeed: Float,
            maxClusterSpeed: Float,
            clumps: BlownDustDef?,
            grains: RiftGrainTuning?,
            sunBeamDensityRow: Int?
        ): RiftStormLevel {
            val cluster = BlownDustKind(
                width = SandstormCalmDust.CLUSTER.width,
                height = SandstormCalmDust.CLUSTER.height,
                minSpeed = minClusterSpeed,
                maxSpeed = maxClusterSpeed,
                share = 1f,
                frameTime = 0f
            )
            val kinds = Array<BlownDustKind>()
            repeat(SandstormCalmDust.CLUSTER_VARIANTS) { kinds.add(cluster) }
            return RiftStormLevel(
                level = level,
                hazeRegionA = hazeRegionA,
                hazeRegionB = hazeRegionB,
                hazeFrameTime = hazeFrameTime,
                clusters = BlownDustDef(
                    minInterval = minClusterInterval,
                    maxInterval = maxClusterInterval,
                    minRiseSpeed = -CLUSTER_RISE_SPEED,
                    maxRiseSpeed = CLUSTER_RISE_SPEED,
                    kinds = kinds
                ),
                denseClusters = BlownDustDef(
                    minInterval = minClusterInterval / 2f,
                    maxInterval = maxClusterInterval / 2f,
                    minRiseSpeed = -CLUSTER_RISE_SPEED,
                    maxRiseSpeed = CLUSTER_RISE_SPEED,
                    kinds = kinds
                ),
                clumps = clumps,
                grains = grains,
                sunBeamDensityRow = sunBeamDensityRow
            )
        }
    }
}
