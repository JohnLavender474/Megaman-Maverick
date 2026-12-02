package com.maverick.game.engine.levels

import com.badlogic.gdx.utils.OrderedSet
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.players.PlayerSlot
import com.maverick.game.engine.players.MegaPlayer
import com.maverick.game.engine.players.MegaPlayers
import com.maverick.game.engine.state.IGameStateListener
import com.maverick.game.engine.weapons.WeaponDef

class WeaponRewardListener(
    private val levelState: LevelState,
    private val players: MegaPlayers
) : IGameStateListener {

    companion object {
        const val TAG = "WeaponRewardListener"
    }

    override fun onAddLevelCompleted(level: LevelDefinition) {
        val slot0Player = players.get(PlayerSlot(0)) as? MegaPlayer
            ?: throw IllegalStateException("Slot 0 has no player to give the rewards of $level to")
        val character = slot0Player.character

        val levelRewards = character.loadout.rewardsFor(level)
        val rewards = if (levelRewards.isEmpty) null else OrderedSet<WeaponDef<*>>().apply {
            levelRewards.forEach { add(it) }
        }
        levelState.weaponsAttained = rewards
        GameLogger.debug(TAG, "onAddLevelCompleted(): level=$level, character=$character, rewards=$rewards")
    }
}
