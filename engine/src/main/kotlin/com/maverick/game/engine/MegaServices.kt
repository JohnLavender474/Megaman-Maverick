package com.megaman.maverick.game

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
import com.megaman.maverick.game.assets.GameAssets
import com.megaman.maverick.game.audio.MegaAudioManager
import com.megaman.maverick.game.damage.SizeDamageTable
import com.megaman.maverick.game.entities.EntityClassResolver
import com.megaman.maverick.game.entities.contracts.AbstractEnemy
import com.megaman.maverick.game.entities.items.ItemDef
import com.megaman.maverick.game.levels.LevelState
import com.megaman.maverick.game.players.MegaPlayers
import com.megaman.maverick.game.players.WorldGravity
import com.megaman.maverick.game.state.GameClock
import com.megaman.maverick.game.state.GameSettings
import com.megaman.maverick.game.state.GameState
import com.megaman.maverick.game.state.SessionRules
import com.megaman.maverick.game.titles.ITitleEntityRules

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
}
