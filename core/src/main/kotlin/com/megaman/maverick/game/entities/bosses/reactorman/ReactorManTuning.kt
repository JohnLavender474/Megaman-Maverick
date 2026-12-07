package com.megaman.maverick.game.entities.bosses.reactorman

import com.maverick.game.engine.common.extensions.gdxArrayOf

class ReactorManTuning(
    val gigaBeamDelayMin: Float,
    val gigaBeamDelayMax: Float,
    val chainSplitCount: Int,
    val chainSplitSpreadDeg: Float,
    val orbitBallCount: Int,
    val orbitFireInterval: Float,
    val shockwaveSpeed: Float
) {

    companion object {
        const val INIT_DUR = 1f
        const val STAND_MAX_DUR = 0.5f
        const val STAND_MIN_DUR = 0.25f
        const val STAND_THROW_DELAY = 0.5f
        const val CHARGE_FRAME_DUR = 0.12f
        const val CHARGE_DUR = 4 * CHARGE_FRAME_DUR
        const val WIND_UP_RAISE_DUR = 0.06f
        const val WIND_UP_DUR = 0.14f
        const val THROW_DUR = 0.28f
        const val STAND_THROW_DUR = CHARGE_DUR + WIND_UP_DUR + THROW_DUR
        const val STAND_THROW_TIME = CHARGE_DUR + WIND_UP_DUR
        const val STAND_THROW_TWO_DUR = 0.5f
        const val STAND_THROW_TWO_TIME = 0.3f
        const val RUN_DUR = 0.5f
        const val RUN_MIN_SPEED = 7.5f
        const val RUN_MAX_SPEED = 10f
        const val CYCLES_BEFORE_RUN = 2
        const val MIN_DIST_TO_TRIGGER_RUN = 4f
        const val RUN_CHANCE = 75f
        const val JUMP_IMPULSE = 16f
        const val JUMP_THROW_DUR = 0.26f
        const val JUMP_THROW_TIME = 0.08f
        const val JUMP_THROW_TWO_DUR = 0.5f
        const val JUMP_THROW_TWO_TIME = 0.2f
        const val GIGA_STAND_DUR = 0.25f
        const val GIGA_RISE_MAX_VEL = 10f
        const val GIGA_RISE_IMPULSE = 10f
        const val GIGA_STOP_RISING_IMPULSE = 5f
        const val GIGA_RISE_DUR = 0.5f
        // Phase 2 giga flight, in tiles from the floor he rose from: the body bottom moves between 2 and 4.5 tiles,
        // above a standing player. One wave is GIGA_FLIGHT_SPEED_X * GIGA_FLIGHT_PERIOD tiles long.
        const val GIGA_FLIGHT_BASE_HEIGHT = 3.25f
        const val GIGA_FLIGHT_AMPLITUDE = 1.25f
        const val GIGA_FLIGHT_PERIOD = 0.8f
        const val GIGA_FLIGHT_SPEED_X = 4f
        const val GIGA_FLIGHT_CATCH_UP = 6f
        const val GIGA_FLIGHT_EDGE_MARGIN = 1f
        const val GIGA_CHANCE_DELTA = 25f
        const val MIN_CYCLES_BEFORE_GIGA = 3
        const val GIGA_LASER_BEAMER_COUNT = 14
        const val BEAM_DELAY = 1f
        const val CHANGE_FACING_DELAY = 0.1f
        const val PROJ_SPEED = 14f
        const val PHASE_FLASH_FRAME_DUR = 0.08f
        const val PHASE_FLASH_DUR = 0.64f
        const val PHASE_SHAKE_DUR = 0.5f
        const val CHAIN_SPLIT_DELAY = 0.4f
        const val CHAIN_SPLIT_SPEED = 9f
        const val ORBIT_DUR = 1f
        const val ORBIT_END_DUR = 0.3f
        const val ORBIT_RADIUS = 1.5f
        const val ORBIT_SPEED_DEG = 360f
        const val ORBIT_FIRE_SPEED = 10f
        const val SLAM_CROUCH_DUR = 0.15f
        const val SLAM_CHARGE_DUR = 0.8f
        const val SLAM_PUNCH_DUR = 0.4f
        // The start of slam_punch frame 2, the impact flash (0.05 s + 0.05 s).
        const val SLAM_PUNCH_IMPACT_TIME = 0.1f
        const val SLAM_ATOMS_FRAME_DUR = 0.06f
        // Uneven on purpose: the glove glow flickers at random, not in an even pulse.
        val SLAM_GLOW_FRAME_DURS =
            gdxArrayOf(0.04f, 0.03f, 0.05f, 0.03f, 0.04f, 0.05f, 0.03f, 0.04f, 0.03f, 0.03f, 0.04f, 0.05f)
        const val SLAM_SHAKE_DUR = 0.3f
        const val SHAKE_INTERVAL = 0.1f
        const val SHAKE_X = 0.001f
        const val SHAKE_Y = 0.005f
        const val ART_CELL_SIZE = 48
        const val CHARGE_HOLD_X = 33
        const val CHARGE_HOLD_Y = 12
        const val WIND_UP_RAISE_HOLD_X = 32
        const val WIND_UP_RAISE_HOLD_Y = 9
        const val THROW_RELEASE_X = 27
        const val THROW_RELEASE_Y = 2
        const val JUMP_CHARGE_HOLD_X = 33
        const val JUMP_CHARGE_HOLD_Y = 10
        const val SLAM_FIST_X = 33
        const val SLAM_FIST_Y = 20
        const val SLAM_IMPACT_X = 8
        const val GRAVITY = -22.5f
        const val GROUND_GRAVITY = -0.15f

        val GIGA_LASER_BEAMS_ARRAYS = gdxArrayOf(
            gdxArrayOf(10, -1, 5, 8, 3, -1, 12, 2, 7, -1, 0, 1),
            gdxArrayOf(-1, 7, 0, 11, -1, 4, 9, -1, 2, 6, -1, 13),
            gdxArrayOf(5, 10, -1, 3, 8, -1, 13, 1, -1, 6, 11, -1),
            gdxArrayOf(9, -1, 2, 7, -1, 12, 5, -1, 0, 4, -1, 8),
            gdxArrayOf(-1, 6, 11, -1, 4, 9, 1, -1, 7, 12, -1, 3),
            gdxArrayOf(3, 8, -1, 13, 6, -1, 10, 2, -1, 5, 0, -1),
            gdxArrayOf(0, -1, 9, 4, -1, 7, 12, -1, 3, 6, -1, 11),
            gdxArrayOf(13, 5, -1, 10, 2, -1, 8, -1, 1, 7, -1, 4),
            gdxArrayOf(-1, 4, 11, -1, 7, 0, -1, 9, 3, -1, 12, 6),
            gdxArrayOf(6, -1, 13, 2, -1, 9, 5, -1, 11, 3, -1, 8),
            gdxArrayOf(2, 7, -1, 12, -1, 5, 10, -1, 0, 4, -1, 9),
            gdxArrayOf(-1, 10, 3, -1, 8, 1, -1, 6, 12, -1, 5, 0),
            gdxArrayOf(7, 12, -1, 5, -1, 0, 9, -1, 4, 11, -1, 2),
            gdxArrayOf(1, -1, 8, 4, -1, 11, 6, -1, 13, 3, -1, 10),
            gdxArrayOf(11, -1, 6, 2, -1, 9, 13, -1, 7, 0, -1, 5),
            gdxArrayOf(4, 9, -1, 1, -1, 12, 7, -1, 3, 10, -1, 6),
            gdxArrayOf(-1, 3, 10, -1, 6, 13, -1, 8, 2, -1, 5, 11),
            gdxArrayOf(8, -1, 1, 6, -1, 11, 4, -1, 9, 2, -1, 12),
            gdxArrayOf(10, -1, 5, 0, -1, 8, 13, -1, 7, 1, -1, 4)
        )

        val NORMAL = ReactorManTuning(
            gigaBeamDelayMin = 0.5f, gigaBeamDelayMax = 0.75f, chainSplitCount = 3, chainSplitSpreadDeg = 20f,
            orbitBallCount = 3, orbitFireInterval = 0.3f, shockwaveSpeed = 12f
        )
        val HARD = ReactorManTuning(
            gigaBeamDelayMin = 0.45f, gigaBeamDelayMax = 0.65f, chainSplitCount = 5, chainSplitSpreadDeg = 15f,
            orbitBallCount = 4, orbitFireInterval = 0.25f, shockwaveSpeed = 15f
        )

        fun of(hardMode: Boolean) = if (hardMode) HARD else NORMAL
    }
}
