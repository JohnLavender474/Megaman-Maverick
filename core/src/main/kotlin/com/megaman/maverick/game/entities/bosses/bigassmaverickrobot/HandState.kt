package com.megaman.maverick.game.entities.bosses.bigassmaverickrobot

enum class HandState(val damager: Boolean, val platform: Boolean) {
    FOLLOW(damager = true, platform = false),
    MOVE_TO_ORIGIN(damager = true, platform = false),
    REVEAL_ORBS(damager = true, platform = false),
    IDLE(damager = false, platform = true),
    WIND_UP(damager = true, platform = false),
    LAUNCH(damager = true, platform = false),
    RECOIL(damager = true, platform = false),
    RISE(damager = true, platform = false),
    HANG(damager = true, platform = false),
    FALL(damager = true, platform = false),
    REST(damager = false, platform = true),
    CLAP_GATHER(damager = true, platform = false),
    CLAP_BUMP(damager = true, platform = false),
    CLAP_ALIGN(damager = true, platform = false),
    CLAP_LOCK(damager = true, platform = false),
    CLAP_CLOSE(damager = true, platform = false),
    CLAP_IMPACT(damager = true, platform = false),
    RETURN(damager = false, platform = true),
    DEFEATED(damager = false, platform = false)
}

enum class HandAttack { PUNCH, SLAM, PINCER_CLAP }
