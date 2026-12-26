package com.megaman.maverick.game.screens.levels

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Graphics
import com.badlogic.gdx.assets.AssetManager
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.maps.MapLayer
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.maps.tiled.TiledMap
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.viewport.Viewport
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.drawables.fonts.BitmapFontHandle
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.EventsManager
import com.maverick.game.engine.events.IEventListener
import com.maverick.game.engine.players.PlayerSlot
import com.maverick.game.engine.screens.BaseScreen
import com.maverick.game.engine.screens.levels.tiledmap.ITiledMapLoader
import com.maverick.game.engine.screens.levels.tiledmap.TiledMapLoadResult
import com.maverick.game.engine.world.WorldSystem
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegamanMaverickGame
import com.megaman.maverick.game.entities.enemies.Met
import com.megaman.maverick.game.entities.state.CameraSubjectComponent
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.levels.MaverickLevels
import com.megaman.maverick.game.oneRegionAtlas
import com.megaman.maverick.game.players.TestHealthPlayer
import com.megaman.maverick.game.screens.ScreenEnum
import com.megaman.maverick.game.screens.levels.spawns.SpawnType
import com.megaman.maverick.game.spawns.SpawnerForEvent
import com.megaman.maverick.game.state.GameState
import com.megaman.maverick.game.testServices
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.spyk
import io.mockk.unmockkObject

private const val MENU = "MENU"
private const val MAP_TILES = 16

private fun layer(name: String, mapObject: RectangleMapObject) = MapLayer().also {
    it.name = name
    it.objects.add(mapObject)
}

private fun mapWithEventSpawner(): TiledMapLoadResult {
    val playerSpawn = RectangleMapObject(0f, 0f, 32f, 32f).also { it.name = "1" }
    val met = RectangleMapObject(64f, 0f, 32f, 32f).also {
        it.name = Met.TAG
        it.properties.put(ConstKeys.SPAWN_TYPE, SpawnType.SPAWN_EVENT)
        it.properties.put(ConstKeys.EVENTS, EventType.PLAYER_READY.name)
    }
    val map = TiledMap()
    map.layers.add(
        layer(
            name = ConstKeys.PLAYER,
            mapObject = playerSpawn
        )
    )
    map.layers.add(
        layer(
            name = ConstKeys.ENEMIES,
            mapObject = met
        )
    )
    return TiledMapLoadResult(
        map = map,
        layers = ObjectMap(),
        worldWidth = MAP_TILES,
        worldHeight = MAP_TILES,
        tileWidth = ConstVals.PPM,
        tileHeight = ConstVals.PPM
    )
}

private class LevelRig {
    val events = spyk(EventsManager())
    val game: MegamanMaverickGame
    val screen: MegaLevelScreen
    private val added = mutableListOf<IEventListener>()

    init {
        every { events.addListener(capture(added)) } answers { callOriginal() }

        val assets = mockk<AssetManager>(relaxed = true)
        every { assets.get(any<String>(), TextureAtlas::class.java) } returns oneRegionAtlas()
        val engine = mockk<GameEngine>(relaxed = true)
        every { engine.systems } returns Array()
        val viewport = mockk<Viewport>(relaxed = true)
        every { viewport.camera } returns OrthographicCamera()

        val session = MegamanMaverickGame()
        session.assets = assets
        session.events = events
        session.audio = mockk(relaxed = true)
        session.engine = engine
        session.gameState = GameState()
        session.batch = mockk(relaxed = true)
        session.levelState.currentLevel = MaverickLevels.TEST_1
        session.viewports.put(ConstKeys.UI, viewport)
        val services = testServices(
            engine = engine,
            events = events,
            assets = assets,
            players = session.players,
            levelState = session.levelState
        )
        val player = TestHealthPlayer(services)
        player.addComponent(
            CameraSubjectComponent(
                bounds = { GameRectangle(player.body) },
                position = { player.body.getCenter(Vector2()) }
            )
        )
        session.players.register(
            slot = PlayerSlot(0),
            entity = player
        )

        game = spyk(session)
        every { game.services } returns services
        every { game.drawables } returns ObjectMap()
        every { game.shapes } returns Array()
        every { game.bodyInterpolation } returns mockk(relaxed = true)
        every { game.getSystem(WorldSystem::class) } returns null

        screen = MegaLevelScreen(game)
        screen.mapLoader = object : ITiledMapLoader {
            override fun load(tmxSrc: String) = mapWithEventSpawner()
        }
        screen.screenOnCompletion = { MENU }
        screen.init()
        game.screens.put(ScreenEnum.LEVEL_SCREEN.name, screen)
        game.screens.put(MENU, object : BaseScreen() {})
        game.setCurrentScreen(MENU)
    }

    /** The order of MegamanMaverickGame.startLevel(), which needs a resolved launch: start, then reset the old screen. */
    fun startLevel(): SpawnerForEvent {
        added.clear()
        screen.start("level")
        game.setCurrentScreen(ScreenEnum.LEVEL_SCREEN.name)
        return added.filterIsInstance<SpawnerForEvent>().single()
    }

    fun endLevel() {
        events.submitEvent(Event(EventType.END_LEVEL))
        events.run()
    }
}

class MegaLevelScreenListenersTest : DescribeSpec({

    var oldGraphics: Graphics? = null

    beforeSpec {
        oldGraphics = Gdx.graphics
        Gdx.graphics = mockk(relaxed = true)
        mockkObject(BitmapFontHandle.Companion)
        every { BitmapFontHandle.loadFont(any(), any()) } returns mockk(relaxed = true)
    }

    afterSpec {
        unmockkObject(BitmapFontHandle.Companion)
        Gdx.graphics = oldGraphics
    }

    describe("the event spawners of a level") {
        it("listen while the level runs, also after the menu that started it is reset") {
            val rig = LevelRig()
            val spawner = rig.startLevel()
            rig.events.run()

            rig.events.isListener(spawner) shouldBe true
        }

        it("stop when the game leaves the level outside of the events run, as on a pause exit or a game over") {
            val rig = LevelRig()
            val spawner = rig.startLevel()

            rig.game.setCurrentScreen(MENU)

            rig.events.isListener(spawner) shouldBe false
        }

        it("stop at the next events run when END_LEVEL ends the level") {
            val rig = LevelRig()
            val spawner = rig.startLevel()

            rig.endLevel()
            rig.game.currentScreen shouldBe rig.game.screens.get(MENU)
            rig.events.run()

            rig.events.isListener(spawner) shouldBe false
        }

        it("of the next level keep listening, and only those") {
            val rig = LevelRig()
            val first = rig.startLevel()
            rig.endLevel()
            rig.events.run()

            val second = rig.startLevel()
            rig.events.run()

            rig.events.isListener(first) shouldBe false
            rig.events.isListener(second) shouldBe true
        }

        it("of the next level keep listening when it starts before the queued removals of the last one run") {
            val rig = LevelRig()
            val first = rig.startLevel()
            rig.endLevel()

            val second = rig.startLevel()
            rig.events.run()

            rig.events.isListener(first) shouldBe false
            rig.events.isListener(second) shouldBe true
        }
    }
})
