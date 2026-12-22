package com.megaman.maverick.game.entities.decorations

/**
 * Below every other `PLAYGROUND` priority in the repo (the lowest is -23: [SunBeam] and the flowers), so that each
 * entity draws over the pumpworks wheels. An entity that takes a priority this low or lower draws under them.
 */
const val PUMPWORKS_WHEEL_PRIORITY = -24
const val PUMPWORKS_BELT_PRIORITY = PUMPWORKS_WHEEL_PRIORITY - 1

/**
 * The pieces of the pumpworks art and the frame that each shows at a [PumpworksArt.frameAt] loop frame. The loop is two
 * bursts of the pumps: bank 0 waters in the first one, bank 1 in the second, and the pumps rest after each. Give a
 * piece by its [mapName] as the `region` of its map object; [regionName] is its atlas strip of [frames] frames. Do not
 * end a [regionName] in `_` and a number: the atlas reads that as a region index.
 */
enum class PumpworksArt(
    val mapName: String,
    val frames: Int,
    val priority: Int = PUMPWORKS_WHEEL_PRIORITY,
    val regionName: String = mapName,
    private val delay: Int = 0
) {
    WHEEL(mapName = "wheel", frames = 24),
    SMALL_WHEEL(mapName = "wheel_small", frames = 12),
    SPRAY_0(mapName = "spray0", frames = 24, priority = -22),
    SPRAY_1(mapName = "spray1", frames = 24, priority = -22),
    SPRAY_2(mapName = "spray2", frames = 24, priority = -22),
    SPRAY_3(mapName = "spray3", frames = 24, priority = -22),
    LAMP(mapName = "lamp", frames = 2),
    DAISY_0(mapName = "daisy0", frames = 11, priority = -23),
    DAISY_1(mapName = "daisy1", frames = 11, priority = -23, delay = 1),
    DAISY_2(mapName = "daisy2", frames = 11, priority = -23, delay = 2),
    CUP_0(mapName = "cup0", frames = 11, priority = -23),
    CUP_1(mapName = "cup1", frames = 11, priority = -23, delay = 1),
    CUP_2(mapName = "cup2", frames = 11, priority = -23, delay = 2),
    WATER(mapName = "water", frames = 4),
    SHADOW_WATER(mapName = "water_shadow", frames = 4, regionName = "water"),
    BELT(mapName = "belt", frames = 8, priority = PUMPWORKS_BELT_PRIORITY);

    val isWater: Boolean
        get() = this == WATER || this == SHADOW_WATER

    val fillsBounds: Boolean
        get() = isWater || this == BELT

    /**
     * The frame of the strip at [loopFrame] for a piece of [bank], or null when the piece does not show. A [BELT]
     * frame moves the tread to the right; a belt that runs to the left shows the frame mirrored in time.
     */
    fun frameAt(loopFrame: Int, bank: Int): Int? {
        val motion = motionAt(loopFrame)
        val phase = (loopFrame - bank * BURST_FRAMES + LOOP_FRAMES) % LOOP_FRAMES
        return when (this) {
            WHEEL -> motion
            SMALL_WHEEL -> motion % frames
            SPRAY_0, SPRAY_1, SPRAY_2, SPRAY_3 -> if (phase < RUN_FRAMES) phase else null
            LAMP -> if (phase < RUN_FRAMES) 1 else 0
            DAISY_0, DAISY_1, DAISY_2, CUP_0, CUP_1, CUP_2 -> flowerPose(phase)
            WATER, SHADOW_WATER -> null
            BELT -> motion % frames
        }
    }

    private fun flowerPose(phase: Int): Int {
        val since = (phase - FLOWER_LAG - delay + LOOP_FRAMES) % LOOP_FRAMES
        return when {
            since < FLOWER_RISE -> since
            since < FLOWER_DROOP_START -> FLOWER_OPEN
            since < FLOWER_DROOP_START + FLOWER_DROOP.size -> FLOWER_DROOP[since - FLOWER_DROOP_START]
            else -> 0
        }
    }

    companion object {
        const val LOOP_FRAMES = 72
        const val BANKS = 2
        private const val BURST_FRAMES = LOOP_FRAMES / BANKS
        private const val RUN_FRAMES = 24
        private const val FLOWER_LAG = 3
        private const val FLOWER_RISE = 11
        private const val FLOWER_DROOP_START = 29
        private const val FLOWER_OPEN = 9
        private val FLOWER_DROOP = intArrayOf(8, 9, 8, 4, 4, 3, 3, 2, 2, 1, 1, 0)

        fun motionAt(loopFrame: Int): Int {
            val burstFrame = loopFrame % BURST_FRAMES
            return if (burstFrame < RUN_FRAMES) burstFrame else 0
        }

        fun byMapName(mapName: String) = entries.firstOrNull { it.mapName == mapName }
    }
}
