package com.megaman.lostmemories.assets

import com.badlogic.gdx.audio.Music
import com.maverick.game.engine.assets.IMusicAsset
import com.maverick.game.engine.assets.MUSIC_ASSET_PREFIX
import com.maverick.game.engine.audio.MegaAudioManager

enum class LostMemoriesMusicAsset(
    src: String,
    override val loop: Boolean = true,
    override val onCompletion: ((MegaAudioManager) -> Unit)? = null
) : IMusicAsset {
    MMX3_INTRO_STAGE_MUSIC("MMX3_IntroStage.ogg"),
    MMX6_GATE_STAGE_MUSIC("MMX6_Gate_Stage.ogg"),
    MMX5_BOSS_FIGHT_MUSIC("MMX5_BossFight.ogg"),
    MMX5_STAGE_SELECT_1_MUSIC("MMX5_StageSelect.ogg"),
    MMX3_ZERO_THEME_MUSIC("mmx3_zero_theme.ogg");

    override val source = MUSIC_ASSET_PREFIX + src
    override val assClass = Music::class.java
}
