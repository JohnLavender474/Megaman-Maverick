package com.megaman.maverick.game.drawables.backgrounds

import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.maps.tiled.TiledMap
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.camera.CameraView
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.screens.levels.tiledmap.TiledMapLoadResult
import com.maverick.game.engine.systems.GameSystem
import com.maverick.game.engine.updatables.UpdatablesSystem
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.MegamanMaverickGame
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.special.SandstormZone
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.screens.levels.spawns.SpawnType
import com.megaman.maverick.game.smoketests.HeadlessHarness
import com.megaman.maverick.game.testServices
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk

private const val PPM = ConstVals.PPM.toFloat()
private const val CALM_REGION = "Desert/SunSky"
private const val STORM_ROOM = "storm"
private const val GUST_START = 4.5f
private const val U = 3
private const val V = 9

class DesertSunSkySmokeTest : DescribeSpec({

    lateinit var harness: HeadlessHarness
    lateinit var engine: GameEngine
    lateinit var services: MegaServices
    lateinit var sky: DesertSunSky

    beforeSpec { harness = HeadlessHarness() }

    afterSpec { harness.dispose() }

    beforeEach {
        engine = GameEngine(Array<GameSystem>().apply { add(UpdatablesSystem()) })
        val camera = OrthographicCamera(16f * PPM, 14f * PPM)
        camera.position.set(10f * PPM, 7f * PPM, 0f)
        services = testServices(
            engine = engine,
            assets = harness.assets,
            gameCamera = CameraView(camera)
        )
        services.levelState.tiledMapLoadResult = TiledMapLoadResult(TiledMap(), ObjectMap(), 60, 14, 32, 32)
        val game = mockk<MegamanMaverickGame>(relaxed = true)
        every { game.assets } returns harness.assets
        every { game.gameCamera } returns camera
        every { game.isPixelPerfect() } returns false
        sky = DesertSunSky(
            game = game,
            it = RectangleMapObject(0f, 0f, 16f * PPM, 14f * PPM)
        )
    }

    afterEach { engine.reset() }

    fun spawnZone(offset: Float) {
        val spawnProps = props(
            ConstKeys.BOUNDS pairTo GameRectangle(0f, 0f, 20f * PPM, 14f * PPM),
            ConstKeys.SPAWN_TYPE pairTo SpawnType.SPAWN_NOW,
            ConstKeys.ROOM pairTo STORM_ROOM,
            ConstKeys.PHASE pairTo offset
        )
        SandstormZone(services).spawn(spawnProps) shouldBe true
        engine.update(0f)
    }

    fun enterRoom(name: String) {
        val room = RectangleMapObject().apply { this.name = name }
        services.levelState.currentRoomSupplier = { room }
        services.events.submitEvent(Event(EventType.PLAYER_READY))
        services.events.run()
        engine.update(0f)
    }

    fun beginTransitionTo(name: String) {
        val room = RectangleMapObject().apply { this.name = name }
        services.events.submitEvent(
            Event(
                key = EventType.BEGIN_ROOM_TRANS,
                properties = props(ConstKeys.ROOM pairTo room)
            )
        )
        services.events.run()
        engine.update(0f)
    }

    fun regionName(texture: Texture, vertices: FloatArray): String {
        val names = listOf(
            TextureAsset.BACKGROUNDS_7.source to CALM_REGION,
            TextureAsset.SANDSTORM.source to DesertSunSky.STORM_1_REGION,
            TextureAsset.SANDSTORM.source to DesertSunSky.STORM_2_REGION,
            TextureAsset.SANDSTORM.source to DesertSunSky.CALM_HAZE_REGION
        )
        return names.single { (source, name) ->
            val region = harness.assets.get(source, TextureAtlas::class.java).findRegion(name)!!
            region.texture === texture && region.u == vertices[U] && region.v == vertices[V]
        }.second
    }

    /** The regions that the sky draws on their first frame, in draw order. */
    fun drawnRegions(): List<String> {
        val batch = mockk<Batch>(relaxed = true)
        val drawn = mutableListOf<String>()
        every { batch.draw(any<Texture>(), any<FloatArray>(), any(), any()) } answers {
            drawn.add(
                regionName(
                    texture = arg(0),
                    vertices = arg(1)
                )
            )
        }
        sky.update(0f)
        sky.draw(batch)
        return drawn
    }

    describe("the desert sun sky") {

        it("is the clear sky with no storm zone, and over a zone while the player is in another room") {
            drawnRegions() shouldBe listOf(CALM_REGION)
            spawnZone(offset = 0f)
            enterRoom("cave")
            drawnRegions() shouldBe listOf(CALM_REGION)
        }

        it("is the first storm sky with the haze over it in the calm of a storm room") {
            spawnZone(offset = 0f)
            enterRoom(STORM_ROOM)
            drawnRegions() shouldBe listOf(DesertSunSky.STORM_1_REGION, DesertSunSky.CALM_HAZE_REGION)
        }

        it("changes to the storm sky with the transition into a storm room, before the storm wakes") {
            spawnZone(offset = 0f)
            enterRoom("cave")
            beginTransitionTo(STORM_ROOM)
            drawnRegions() shouldBe listOf(DesertSunSky.STORM_1_REGION, DesertSunSky.CALM_HAZE_REGION)
        }

        it("is the second storm sky with the haze over it in the gust") {
            spawnZone(offset = GUST_START + 1f)
            enterRoom(STORM_ROOM)
            drawnRegions() shouldBe listOf(DesertSunSky.STORM_2_REGION, DesertSunSky.CALM_HAZE_REGION)
        }
    }
})
