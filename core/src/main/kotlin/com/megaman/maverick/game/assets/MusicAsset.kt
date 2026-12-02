package com.megaman.maverick.game.assets

import com.badlogic.gdx.audio.Music
import com.megaman.maverick.game.audio.MegaAudioManager

const val MUSIC_ASSET_PREFIX = "music/"

enum class MusicAsset(
    src: String,
    override val loop: Boolean = true,
    override val onCompletion: ((MegaAudioManager) -> Unit)? = null
) : IMusicAsset {
    MM3_GAME_OVER_MUSIC("MM3_GameOver.ogg"),
    MMX6_BOSS_FIGHT_MUSIC("MMX6_BossFight.ogg"),
    MMX6_D1000_MUSIC("MMX6_D1000.ogg"),
    MMX6_INTRO_STAGE_MUSIC("MMX6_IntroStage.ogg"),
    VINNYZ_VICTORY_MUSIC("vinnyz_stage_clear.ogg", loop = false);

    override val source = MUSIC_ASSET_PREFIX + src
    override val assClass = Music::class.java
}
