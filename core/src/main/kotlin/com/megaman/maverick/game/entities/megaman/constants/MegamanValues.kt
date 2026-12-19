package com.megaman.maverick.game.entities.megaman.constants

import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.megaman.maverick.game.controllers.MegaControllerButton
import com.megaman.maverick.game.entities.megaman.components.MEGAMAN_BODY_HEIGHT
import com.megaman.maverick.game.pathfinding.ground.GroundMoveProfile

object MegamanValues {

    const val START_HEALTH = 14
    const val MAX_WEAPON_AMMO = 30

    const val SLIP_SLIDE_THRESHOLD = 0.25f

    const val CLAMP_X = 16f
    const val CLAMP_Y = 40f

    const val RUN_1_SCALAR = 0.75f
    const val RUN_1_TIME = 0.1f
    const val RUN_2_SCALAR = 0.9f
    const val RUN_2_TIME = 0.25f
    const val RUN_3_SCALAR = 1f

    const val POST_ACTION_MOMENTUM_DUR = 0.35f
    const val POST_ACTION_BURST_RESISTANCE = 16f

    const val RUN_MAX_SPEED = 6f
    const val RUN_IMPULSE = 40f
    const val ICE_RUN_IMPULSE = 15f
    const val WATER_RUN_MAX_SPEED_SCALAR = 0.5f
    const val MOON_RUN_MAX_SPEED_SCALAR = 0.75f

    const val WATER_GRAVITY_SCALAR = 0.5f
    const val SWIM_VEL_Y = 18f
    const val SWIM_TIMER = 0.25f

    const val JUMP_VEL = 25f
    const val WALL_JUMP_VEL = 20f
    const val WALL_JUMP_HORIZONTAL = 6f
    const val WALL_JUMP_IMPETUS_TIME = 0.1f
    const val WALL_SLIDE_FRICTION_TO_APPLY = 2.5f
    const val WALL_CLIMB_SPEED = 1.5625f

    const val GROUND_GRAVITY = -0.15f
    const val JUMP_GRAVITY = -30f
    const val FALL_GRAVITY = -75f
    const val ICE_GRAVITY = -112.5f
    const val WATER_GRAVITY = -37.5f
    const val WATER_ICE_GRAVITY = -75f

    const val AIR_DASH_MIN_TIME = 0.1f
    const val AIR_DASH_MAX_TIME = 0.25f
    const val RUSH_JET_AIR_DASH_MAX_TIME = 0.5f

    const val AIR_DASH_VEL = 10f
    const val AIR_DASH_END_BUMP = 2f
    const val WATER_AIR_DASH_VEL = 5f
    const val WATER_AIR_DASH_END_BUMP = 1f
    const val RUSH_JET_AIR_DASH_SCALAR = 1.25f

    const val JETPACK_Y_IMPULSE = 30f
    const val JETPACK_TIME_PER_BIT = 0.1f
    const val JETPACK_BIT_RECOVERY_DELAY = 0.5f
    const val JETPACK_BIT_RECOVERY_DUR = 0.1f

    const val SHIELD_GEM_DISTANCE_DELTA = 5f
    const val SHIELD_GEM_MAX_DIST = 10f
    const val SHIELD_GEM_LERP = 10f

    const val AXE_HOLD_TIME = 0.7f
    const val AXE_WINDUP_TIME = 0.1f
    const val AXE_IMPULSE_X_MIN = 4f
    const val AXE_IMPULSE_X_MAX = 12f
    const val AXE_IMPULSE_Y_MIN = 17f
    const val AXE_IMPULSE_Y_MAX = 23f
    const val AXE_SLOW_SCALAR = 0.5f
    const val AXE_PREVIEW_DELAY = 0.15f
    const val AXE_PREVIEW_MAX_DOTS = 32
    const val AXE_PREVIEW_DOT_SPACING = 0.5f
    const val AXE_PREVIEW_MAX_TIME = 2f
    const val AXE_PREVIEW_DOT_SIZE = 0.125f
    const val AXE_PREVIEW_FIRST_DOT_ALPHA = 1f
    const val AXE_PREVIEW_LAST_DOT_ALPHA = 0.35f

    const val GROUND_SLIDE_COOLDOWN = 0.075f
    const val GROUND_SLIDE_MIN_TIME = 0.2f
    const val GROUND_SLIDE_MAX_TIME = 0.5f
    const val GROUND_SLIDE_VEL = 10f
    const val WATER_GROUND_SLIDE_VEL = 6f

    const val CLIMB_VEL = 5f

    const val DAMAGE_DURATION = 0.5f
    const val DAMAGE_RECOVERY_TIME = 1.5f
    const val DAMAGE_FLASH_DURATION = 0.05f

    const val TIME_TO_HALFWAY_CHARGED = 0.75f
    const val TIME_TO_FULLY_CHARGED = 1.5f

    const val SHOOT_ANIM_TIME = 0.3f

    const val DMG_X = 8f
    const val DMG_Y = 5f

    const val UNDER_WATER_BUBBLE_DELAY = 2f
    const val TRAIL_SPRITE_DELAY = 0.1f

    const val BULLET_VEL = 12f
    const val ICE_CUBE_VEL = 12f
    const val MAGMA_WAVE_VEL = 10f
    const val MOON_SCYTHE_SPEED = 8f
    const val MAX_MOONS_BEFORE_SHOOT_AGAIN = 1
    const val MAX_MOON_SCYTHES = 4
    val MOON_SCYTHE_DEG_OFFSETS = gdxArrayOf(10f, 30f, 50f, 70f)

    const val BUTTON_TO_CROUCH_DELAY = 0.05f
    const val GROUND_SLIDE_TO_CROUCH_DELAY = 0.15f
    const val CROUCH_MAX_VEL = 1f

    const val STUN_DUR = 0.25f
    const val STUN_IMPULSE_X = 2.5f
    const val STUN_IMPULSE_Y = 2f

    const val WALLSLIDE_NOT_ALLOWED_DELAY = 0.1f

    const val HITS_TO_UNFREEZE = 3
    const val FROZEN_PUSH_DUR = 0.2f
    val BUTTONS_TO_UNFREEZE = gdxArrayOf(MegaControllerButton.B)

    val NEEDLE_ANGLES = gdxArrayOf(90f, 70f, 45f, 15f, 0f, 345f, 315f, 290f, 270f)
    val NEEDLE_X_OFFSETS = gdxArrayOf(-0.2f, -0.15f, -0.1f, -0.05f, 0f, 0.05f, 0.1f, 0.15f, 0.2f)
    const val NEEDLE_GRAV = -15f
    const val NEEDLE_IMPULSE = 15f
    const val NEEDLE_Y_OFFSET = 1f
    const val NEEDLE_SPIN_MEGAMAN_IMPULSE_Y = 20f
    const val NEEDLE_SPIN_WATER_SCALAR = 0.1f

    const val SHOOT_DOWN_IMPULSE_Y_CHARGED = 25f

    const val MAX_FALL_DRIFT_COLUMNS = 2

    val GROUND_MOVE_PROFILE = GroundMoveProfile(
        bodyHeight = MEGAMAN_BODY_HEIGHT,
        runSpeed = RUN_MAX_SPEED * RUN_1_SCALAR,
        fallAcceleration = -FALL_GRAVITY,
        maxFallDriftColumns = MAX_FALL_DRIFT_COLUMNS
    )
}
