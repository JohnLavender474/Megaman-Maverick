package com.maverick.game.engine

import com.badlogic.gdx.assets.AssetManager
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.OrderedMap
import com.badlogic.gdx.utils.Queue
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.camera.CameraController
import com.maverick.game.engine.camera.ICameraView
import com.maverick.game.engine.common.interfaces.Updatable
import com.maverick.game.engine.common.objects.GamePair
import com.maverick.game.engine.common.random.GameRandom
import com.maverick.game.engine.events.EventsManager
import com.maverick.game.engine.groups.GroupsSystem
import com.maverick.game.engine.assets.GameAssets
import com.maverick.game.engine.audio.MegaAudioManager
import com.maverick.game.engine.damage.SizeDamageTable
import com.maverick.game.engine.entities.EntityClassResolver
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.entities.contracts.AbstractEnemy
import com.maverick.game.engine.entities.items.ItemDef
import com.maverick.game.engine.levels.LevelState
import com.maverick.game.engine.players.MegaPlayers
import com.maverick.game.engine.players.WorldGravity
import com.maverick.game.engine.state.GameClock
import com.maverick.game.engine.state.GameSettings
import com.maverick.game.engine.state.GameState
import com.maverick.game.engine.state.SessionRules
import com.maverick.game.engine.titles.ITitleEntityRules

class MegaServices(
    val engine: GameEngine,
    val events: EventsManager,
    val assets: AssetManager,
    val gameAssets: GameAssets,
    val audio: MegaAudioManager,
    val gameState: GameState,
    val players: MegaPlayers,
    val gravity: WorldGravity,
    val levelState: LevelState,
    val clock: GameClock,
    val settings: GameSettings,
    val updatables: OrderedMap<String, Updatable>,
    val runQueue: Queue<() -> Unit>,
    val groups: GroupsSystem,
    val gameCamera: ICameraView,
    val cameraController: CameraController,
    val rules: SessionRules,
    val random: GameRandom,
    val entityClassResolver: EntityClassResolver,
    val titleEntityRules: ITitleEntityRules
) {

    val sizeDamage = SizeDamageTable(titleEntityRules)

    val enemyItemDrops = Array<GamePair<ItemDef, (AbstractEnemy) -> Number>>()
        .also { titleEntityRules.addEnemyItemDrops(it) }

    val enemyItemDropVetoes = Array<(AbstractEnemy, IGameEntity?) -> Boolean>()
        .also { titleEntityRules.addEnemyItemDropVetoes(it) }
}
