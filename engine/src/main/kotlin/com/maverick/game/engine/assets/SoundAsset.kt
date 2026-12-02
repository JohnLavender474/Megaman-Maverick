package com.megaman.maverick.game.assets

import com.badlogic.gdx.audio.Sound

const val SOUND_ASSET_PREFIX = "sounds/"

enum class SoundAsset(
    src: String,
    override val seconds: Float,
    override val defaultAllowOverlap: Boolean = false,
    override val volume: Float = 1f
) : ISoundAsset {
    LIFE_SOUND("1up.ogg", 1f),
    DINK_SOUND("dink.ogg", 0.05f),
    ERROR_SOUND("error.ogg", 0.3f),
    THUMP_SOUND("thump.ogg", 0.1f),
    WHOOSH_SOUND("whoosh.ogg", 0.8f),
    PAUSE_SOUND("pause_menu.ogg", 0.25f),
    EXPLOSION_1_SOUND("explosion1.ogg", 1.5f),
    EXPLOSION_2_SOUND("explosion2.ogg", 0.8f),
    ENERGY_FILL_SOUND("energy_fill_mm9.ogg", 0.1f, true),
    SELECT_PING_SOUND("select_ping.ogg", 0.65f),
    ENEMY_BULLET_SOUND("enemy_shoot.ogg", 0.25f),
    ENEMY_DAMAGE_SOUND("enemy_damage.ogg", 0.5f),
    CHARGED_SHOT_EXPLODE_SOUND("enemy_damage.ogg", 0.5f, true),
    MEGAMAN_DAMAGE_SOUND("megaman_damage.ogg", 0.4f),
    DEFEAT_SOUND("megaman_defeat.ogg", 2f),
    BOSS_DOOR_SOUND("boss_door.ogg", 1f),
    CURSOR_MOVE_BLOOP_SOUND("cursor_move_bloop.ogg", 0.25f),
    SPLASH_SOUND("water_splash.ogg", 1f),
    BEAM_SOUND("beam_in.ogg", 1f),
    MEGA_BUSTER_CHARGING_SOUND("buster_charging_fadeout.ogg", 4.5f),
    MEGA_BUSTER_BULLET_SHOT_SOUND("buster_bullet_shot.ogg", 0.2f),
    MEGA_BUSTER_CHARGED_SHOT_SOUND("buster_charged_shot_v2.ogg", 1.2f),
    BLAST_1_SOUND("blast1.ogg", 1f),
    BLAST_2_SOUND("blast2.ogg", 1f),
    LIFT_OFF_SOUND("liftoff.ogg", 2f),
    QUAKE_SOUND("quake.mp3", 1f),
    ICE_SHARD_1_SOUND("ice_shard_1.ogg", 1f),
    ICE_SHARD_2_SOUND("ice_shard_2.ogg", 1f),
    WHIP_V2_SOUND("whip_v2.ogg", 1f),
    BRUSH_SOUND("brush.ogg", 1f),
    CURRENCY_PICKUP_SOUND("currency_pickup.ogg", 1f),
    ONE_UP_SOUND("one_up.ogg", 1f),
    ELECTRIC_1_SOUND("electric_1.ogg", 1f),
    ELECTRIC_2_SOUND("electric_2.ogg", 2f),
    DIG_SOUND("dig.ogg", 0.25f),
    JET_SOUND("jet.ogg", 1f),
    SMB3_KICK_SOUND("smb3_kick.ogg", 0.2f),
    SMB3_PIPE_SOUND("smb3_pipe.ogg", 0.75f);

    override val source = SOUND_ASSET_PREFIX + src
    override val assClass = Sound::class.java
}
