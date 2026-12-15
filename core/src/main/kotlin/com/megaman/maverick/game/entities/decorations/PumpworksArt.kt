package com.megaman.maverick.game.entities.decorations

/**
 * The pieces of the pumpworks art and the frame that each shows at a [PumpworksArt.frameAt] loop frame. The loop is two
 * bursts of the pumps: bank 0 waters in the first one, bank 1 in the second, and the pumps rest after each. Give a
 * piece by its [mapName] as the `region` of its map object; [regionName] is its atlas strip of [frames] frames. Do not
 * end a [regionName] in `_` and a number: the atlas reads that as a region index.
 */
enum class PumpworksArt(
    val mapName: String,
    val frames: Int,
    val priority: Int = -24,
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
    MIRROR(mapName = "mirror", frames = 22),
    BEAM(mapName = "beam", frames = 2, priority = -25),
    WATER(mapName = "water", frames = 4),
    SHADOW_WATER(mapName = "water_shadow", frames = 4, regionName = "water");

    val isWater: Boolean
        get() = this == WATER || this == SHADOW_WATER

    /** The frame of the strip at [loopFrame] for a piece of [bank], or null when the piece does not show. */
    fun frameAt(loopFrame: Int, bank: Int): Int? {
        val motion = motionAt(loopFrame)
        val phase = (loopFrame - bank * BURST_FRAMES + LOOP_FRAMES) % LOOP_FRAMES
        return when (this) {
            WHEEL -> motion
            SMALL_WHEEL -> motion % frames
            SPRAY_0, SPRAY_1, SPRAY_2, SPRAY_3 -> if (phase < RUN_FRAMES) phase else null
            LAMP -> if (phase < RUN_FRAMES) 1 else 0
            DAISY_0, DAISY_1, DAISY_2, CUP_0, CUP_1, CUP_2 -> flowerPose(phase)
            MIRROR -> if (phase in MIRROR_PHASES) phase - MIRROR_PHASES.first + 1 else 0
            BEAM -> when (phase) {
                BEAM_START -> 0
                in BEAM_HELD -> 1
                else -> null
            }
            WATER, SHADOW_WATER -> null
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
        private val MIRROR_PHASES = 8..28
        private const val BEAM_START = 12
        private val BEAM_HELD = 13..24

        fun motionAt(loopFrame: Int): Int {
            val burstFrame = loopFrame % BURST_FRAMES
            return if (burstFrame < RUN_FRAMES) burstFrame else 0
        }

        fun byMapName(mapName: String) = entries.firstOrNull { it.mapName == mapName }
    }
}
