package com.megaman.maverick.game.assets

import com.badlogic.gdx.audio.Sound
import com.maverick.game.engine.assets.ISoundAsset
import com.maverick.game.engine.assets.SOUND_ASSET_PREFIX

enum class MaverickSoundAsset(
    src: String,
    override val seconds: Float,
    override val defaultAllowOverlap: Boolean = false,
    override val volume: Float = 1f
) : ISoundAsset {
    JUMP_SOUND("jump.ogg", 0.1f),
    CHILL_SHOOT_SOUND("chill_shoot.ogg", 0.2f),
    BEAM_OUT_SOUND("teleport_out.ogg", 1.35f),
    MEGAMAN_LAND_SOUND("megaman_land.ogg", 0.2f),
    SWIM_SOUND("swim.ogg", 0.25f),
    AIR_SHOOTER_SOUND("air_shooter.ogg", 1f),
    ATOMIC_FIRE_SOUND("atomic_fire.ogg", 1f),
    CRASH_BOMBER_SOUND("crash_bomber.ogg", 1f),
    MM1_VICTORY_SOUND("mm1_victory.ogg", 8f),
    MM2_VICTORY_SOUND("mm2_victory.ogg", 9f),
    MM3_ELECTRIC_SAW_SOUND("electric_saw.ogg", 1f),
    MM3_ELECTRIC_PULSE_SOUND("electric_pulse.ogg", 1f),
    SHOCK_WAVE_HIT_SOUND("shock_wave_hit.ogg", 0.25f),
    DISAPPEARING_BLOCK_SOUND("disappearing_block.ogg", 1f),
    BURST_SOUND("burst.ogg", 1f),
    TELEPORT_SOUND("teleport.ogg", 1f),
    FLOATING_PORTAL_SOUND("floating_portal.ogg", 1f),
    ALARM_SOUND("alarm.ogg", 1f),
    TIME_STOPPER_SOUND("time_stopper.ogg", 1f),
    CHOMP_SOUND("chomp.ogg", 1f),
    BLOOPITY_SOUND("bloopity.ogg", 1f),
    MM2_MECHA_DRAGON_SOUND("mecha_dragon.mp3", 1f),
    REACTOR_MONKEY_ROAR_SOUND("reactor_monkey_roar.ogg", 1f),
    TUBE_BEAM_FIRE_SOUND("tube_beam_fire.ogg", 1f),
    FLOATING_CAN_KNOCK_OFF_SOUND("floating_can_knock_off.ogg", 1f),
    BASSY_BLAST_SOUND("bassy_blast.ogg", 1f),
    CONVEYOR_LIFT_SOUND("conveyor_lift.ogg", 1f),
    JETPACK_SOUND("jetpack.ogg", 0.35f),
    MARIO_FIREBALL_SOUND("mario_fireball.ogg", 1f),
    FLAMETHROWER_SOUND("flamethrower.ogg", 2f),
    SHAKE_SOUND("shake.ogg", 1f),
    WHEE_SOUND("whee.ogg", 1f),
    WIND_1_SOUND("wind_1.ogg", 3f),
    WHIP_SOUND("whip.ogg", 1f),
    PROTO_SABRE_SOUND("proto_sabre.ogg", 1f),
    ASTEROID_EXPLODE_SOUND("asteroid_explode.ogg", 0.5f),
    SOLAR_BLAZE_SOUND("solar_blaze.ogg", 1f),
    BUTTON_SOUND("button.ogg", 1f),
    SPACE_LAZER_SOUND("space_lazer.ogg", 1f),
    REV_SOUND("rev.ogg", 0.75f, true),
    VOLT_SOUND("volt.ogg", 1f),
    POUND_SOUND("pound.ogg", 1f),
    BLACKHOLE_SOUND("blackhole.ogg", 0.35f),
    LASER_BEAM_SOUND("laser_beam.ogg", 1f),
    LASER_LOOP_SOUND("laser_loop.ogg", 0.4f, volume = 0.5f),
    PINK_BLOCK_EXPLODE_SOUND("pink_block_explode.ogg", 0.75f),
    SMB3_BUMP_SOUND("smb3_bump.ogg", 0.2f),
    SMB3_JUMP_SOUND("smb3_jump.ogg", 0.7f),
    SMB3_PLAYER_DOWN_SOUND("smb3_player_down.ogg", 3.25f),
    SMB3_THWOMP_SOUND("smb3_thwomp.ogg", 0.4f),
    SMB3_COIN_SOUND("smb3_coin.ogg", 0.9f),
    SMB3_BEANSTALK_SOUND("smb3_beanstalk.ogg", 1.10f);

    override val source = SOUND_ASSET_PREFIX + src
    override val assClass = Sound::class.java
}
