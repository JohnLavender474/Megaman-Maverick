package com.megaman.maverick.game.entities.megamanx

object MegamanXValues {

    const val BODY_WIDTH = 1f
    const val BODY_HEIGHT = 1.5f

    const val SPRITE_SIZE = 3f

    const val WALK_START_SPEED = 1f
    const val WALK_START_TIME = 0.05f
    const val WALK_SPEED = 6f

    const val JUMP_SPEED = 14.1986f
    const val JUMP_GRAVITY = -42f
    const val FALL_GRAVITY = -60f
    const val GROUND_GRAVITY = -0.15f
    const val FALL_MAX = 15f
    const val CLAMP_X = 16f

    const val TIME_TO_HALF_CHARGE = 0.5f
    const val TIME_TO_FULL_CHARGE = 1.5f
    const val CHARGE_FLASH_TIME = 0.05f

    const val SHOT_SPEED = 15f
    const val HALF_SHOT_SPEED = 15f
    const val FULL_SHOT_SPEED = 18.75f

    const val SHOT_LIMIT = 4
    const val FULL_SHOT_LIMIT = 2

    const val SHOT_WAIT = 0.1f
    const val CHARGED_SHOT_WAIT = 0.25f

    const val SHOT_POSE_TIME = 0.333f
    const val HALF_SHOT_POSE_TIME = 0.4f
    const val FULL_SHOT_POSE_TIME = 0.5f

    const val SHOT_OFFSET_X = 0.75f
    const val SHOT_OFFSET_Y = 0.1f
    const val SHOT_OFFSET_Y_CLIMB = 0.45f
    const val SHOT_OFFSET_X_CROUCH = 0.125f

    const val WALL_GRAB_TIME = 0.1333f
    const val WALL_SLIDE_SPEED = 2.6953f
    const val WALL_KICK_SPEED = 12.4792f
    const val WALL_KICK_AWAY_SPEED = 5f
    const val WALL_KICK_LOCK_TIME = 0.1667f
    const val WALL_DELAY_AFTER_JUMP = 0.1667f
    const val PUSH_OFF_SPEED = 5f
    const val PUSH_OFF_TIME = 0.0667f

    const val AIR_DASH_HOVER_TIME = 0.1f
    const val AIR_DASH_TIME = 0.5f
    const val AIR_DASH_SPEED = 13f

    const val KNOCKBACK_X = 8f
    const val KNOCKBACK_Y = 5.9161f
    const val KNOCKBACK_DRAG = 6f

    const val DASH_START_DELAY = 0.0833f
    const val DASH_START_SPEED = 15f
    const val DASH_SPEED = 11f
    const val DASH_DECEL = 21.1f
    const val DASH_TIME = 0.5f
    const val DASH_END_FRAME_1 = 0.05f
    const val DASH_END_FRAME_2 = 0.0333f
    const val DASH_END_FRAME_3 = 0.1167f
    const val DASH_END_FRAME_4 = 0.0833f
    const val DASH_END_TIME = DASH_END_FRAME_1 + DASH_END_FRAME_2 + DASH_END_FRAME_3 + DASH_END_FRAME_4
    const val DASH_AIR_SPEED = 11f
    const val DASH_WALL_KICK_AWAY_SPEED = 11f
    const val AIR_DASH_FAST_START_SPEED = 16f

    const val CROUCH_HEIGHT = 1f
    const val CROUCH_FRAME_TIME = 0.05f

    const val CLIMB_SPEED = 5.625f
    const val CLIMB_FRAME_TIME = 0.0833f
    const val CLIMB_START_TIME = 0.1f
    const val CLIMB_FINISH_TIME = 0.1667f

    val SABRE_FLOOR_FRAME_TIMES = floatArrayOf(0.05f, 0.0333f, 0.0333f, 0.0333f, 0.05f, 0.0333f, 0.0333f)
    val SABRE_AIR_FRAME_TIMES = floatArrayOf(0.05f, 0.0333f, 0.05f, 0.0333f, 0.0333f, 0.0167f, 0.0167f, 0.0333f)
    val SABRE_WALL_FRAME_TIMES = floatArrayOf(0.0667f, 0.0167f, 0.0167f, 0.05f, 0.0167f, 0.0333f, 0.0333f)
    const val SABRE_FLOOR_JUMP_CANCEL_TIME = 0.1167f

    const val STUN_DUR = 0.25f
    const val STUN_IMPULSE_X = 2.5f
    const val STUN_IMPULSE_Y = 2f
}
