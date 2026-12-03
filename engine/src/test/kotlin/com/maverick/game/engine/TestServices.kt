package com.maverick.game.engine

import com.badlogic.gdx.assets.AssetManager
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.utils.OrderedMap
import com.badlogic.gdx.utils.Queue
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.camera.CameraController
import com.maverick.game.engine.camera.CameraView
import com.maverick.game.engine.camera.ICameraView
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.interfaces.Updatable
import com.maverick.game.engine.common.random.GameRandom
import com.maverick.game.engine.common.random.SeededRandom
import com.maverick.game.engine.events.EventsManager
import com.maverick.game.engine.groups.GroupsSystem
import com.maverick.game.engine.assets.GameAssets
import com.maverick.game.engine.audio.MegaAudioManager
import com.maverick.game.engine.entities.EntityClassResolver
import com.maverick.game.engine.levels.LevelState
import com.maverick.game.engine.players.MegaPlayers
import com.maverick.game.engine.players.WorldGravity
import com.maverick.game.engine.state.GameClock
import com.maverick.game.engine.state.GameMode
import com.maverick.game.engine.state.GameSettings
import com.maverick.game.engine.state.GameState
import com.maverick.game.engine.state.Performance
import com.maverick.game.engine.state.SessionRules
import com.maverick.game.engine.titles.ITitleEntityRules
import com.maverick.game.engine.titles.TestGameTitle
import io.mockk.mockk
import java.util.Random

fun testServices(
    engine: GameEngine = mockk(relaxed = true),
    events: EventsManager = EventsManager(),
    assets: AssetManager = mockk(relaxed = true),
    gameAssets: GameAssets = GameAssets(TestGameTitle.assets),
    audio: MegaAudioManager = mockk(relaxed = true),
    gameState: GameState = GameState(TestGameTitle),
    players: MegaPlayers = MegaPlayers(),
    gravity: WorldGravity = WorldGravity(players),
    levelState: LevelState = LevelState(TestGameTitle).apply { currentLevel = TestGameTitle.TEST_LEVEL },
    clock: GameClock = GameClock(),
    settings: GameSettings = GameSettings().apply { performance = Performance.MEDIUM },
    updatables: OrderedMap<String, Updatable> = OrderedMap(),
    runQueue: Queue<() -> Unit> = Queue(),
    groups: GroupsSystem = GroupsSystem(),
    gameCamera: ICameraView = CameraView(OrthographicCamera()),
    cameraController: CameraController = CameraController(OrthographicCamera()),
    rules: SessionRules = GameMode.SINGLE.rules,
    random: GameRandom = SeededRandom(Random(1L)),
    entityClassResolver: EntityClassResolver =
        EntityClassResolver(gdxArrayOf(EntityClassResolver.ENGINE_PACKAGE_ROOT), TestGameTitle.itemDefs),
    titleEntityRules: ITitleEntityRules = TestGameTitle
) = MegaServices(
    engine,
    events,
    assets,
    gameAssets,
    audio,
    gameState,
    players,
    gravity,
    levelState,
    clock,
    settings,
    updatables,
    runQueue,
    groups,
    gameCamera,
    cameraController,
    rules,
    random,
    entityClassResolver,
    titleEntityRules
)
