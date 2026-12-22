package com.megaman.maverick.game

import com.badlogic.gdx.assets.AssetManager
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.utils.OrderedMap
import com.badlogic.gdx.utils.Queue
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.camera.CameraController
import com.maverick.game.engine.camera.CameraView
import com.maverick.game.engine.camera.ICameraView
import com.maverick.game.engine.common.interfaces.Updatable
import com.maverick.game.engine.common.random.GameRandom
import com.maverick.game.engine.common.random.SeededRandom
import com.maverick.game.engine.events.EventsManager
import com.maverick.game.engine.groups.GroupsSystem
import com.maverick.game.engine.world.container.SimpleGridWorldContainer
import com.megaman.maverick.game.audio.MegaAudioManager
import com.megaman.maverick.game.entities.EntityClassResolver
import com.megaman.maverick.game.levels.LevelState
import com.megaman.maverick.game.levels.MaverickLevels
import com.megaman.maverick.game.lights.LightSourceBatch
import com.megaman.maverick.game.pathfinding.PathServices
import com.megaman.maverick.game.players.MegaPlayers
import com.megaman.maverick.game.players.WorldGravity
import com.megaman.maverick.game.state.GameClock
import com.megaman.maverick.game.state.GameMode
import com.megaman.maverick.game.state.GameSettings
import com.megaman.maverick.game.state.GameState
import com.megaman.maverick.game.state.Performance
import com.megaman.maverick.game.state.SessionRules
import com.megaman.maverick.game.weather.StormLayers
import io.mockk.mockk
import java.util.Random

/**
 * @param gameCamera has no viewport by default: an `ABSTRACT` body at rest with the default `doUpdate` does not
 *   update. Give such a test a viewport.
 */
fun testServices(
    engine: GameEngine = mockk(relaxed = true),
    events: EventsManager = EventsManager(),
    lights: LightSourceBatch = LightSourceBatch(),
    assets: AssetManager = mockk(relaxed = true),
    audio: MegaAudioManager = mockk(relaxed = true),
    gameState: GameState = GameState(),
    players: MegaPlayers = MegaPlayers(),
    gravity: WorldGravity = WorldGravity(players),
    levelState: LevelState = LevelState().apply {
        currentLevel = MaverickLevels.TEST_1
        worldContainer = SimpleGridWorldContainer(ConstVals.PPM)
    },
    clock: GameClock = GameClock(),
    settings: GameSettings = GameSettings().apply { performance = Performance.MEDIUM },
    updatables: OrderedMap<String, Updatable> = OrderedMap(),
    runQueue: Queue<() -> Unit> = Queue(),
    groups: GroupsSystem = GroupsSystem(),
    gameCamera: ICameraView = CameraView(OrthographicCamera()),
    cameraController: CameraController = CameraController(OrthographicCamera()),
    rules: SessionRules = GameMode.SINGLE.rules,
    random: GameRandom = SeededRandom(Random(1L)),
    entityClassResolver: EntityClassResolver = EntityClassResolver(),
    stormLayers: StormLayers = StormLayers(),
    pathServices: PathServices = PathServices(mockk(relaxed = true))
) = MegaServices(
    engine,
    events,
    lights,
    assets,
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
    diagnostics = null,
    stormLayers = stormLayers,
    pathServices = pathServices
)
