package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.maps.objects.PolylineMapObject
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.camera.CameraView
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.EntityExistenceState
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.systems.GameSystem
import com.maverick.game.engine.updatables.UpdatablesSystem
import com.maverick.game.engine.world.WorldSystem
import com.maverick.game.engine.world.contacts.ContactRuleDispatcher
import com.maverick.game.engine.world.container.SimpleGridWorldContainer
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.entities.special.SandstormZone
import com.megaman.maverick.game.players.MegaPlayers
import com.megaman.maverick.game.players.WorldGravity
import com.megaman.maverick.game.screens.levels.spawns.SpawnType
import com.megaman.maverick.game.state.GameMode
import com.megaman.maverick.game.testServices
import com.megaman.maverick.game.world.collisions.MegaCollisionHandler
import com.megaman.maverick.game.world.contacts.MegaContactFilter
import com.megaman.maverick.game.world.contacts.megaContactRules
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.mockk.every
import io.mockk.mockk

private const val PPM = ConstVals.PPM.toFloat()
private const val STEP = 1f / 60f
private const val RIFT_LEFT = 6f * PPM
private const val RIFT_BOTTOM = 4f * PPM
private const val RIFT_WIDTH = 3f * PPM
private const val RIFT_HEIGHT = 2f * PPM

private fun stubSandstormAtlas(services: MegaServices) {
    val texture = mockk<Texture>(relaxed = true)
    every { texture.width } returns 256
    every { texture.height } returns 16
    val atlas = mockk<TextureAtlas>()
    every { atlas.findRegion(any()) } returns AtlasRegion(texture, 0, 0, 240, 16)
    every { atlas.regions } returns Array()
    every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
}

private fun mouthObject(vararg vertices: Float): PolylineMapObject {
    val mouth = PolylineMapObject(vertices)
    mouth.properties.put(ConstKeys.ID, 2)
    return mouth
}

private const val RIFT_ID = 940

private fun riftProps(grains: Boolean, mouth: PolylineMapObject?, stormLevel: Any? = null): Properties {
    val band = RectangleMapObject(RIFT_LEFT, RIFT_BOTTOM + 0.5f * PPM, RIFT_WIDTH, PPM)
    val spawnProps = props(
        ConstKeys.BOUNDS pairTo GameRectangle(RIFT_LEFT, RIFT_BOTTOM, RIFT_WIDTH, RIFT_HEIGHT),
        ConstKeys.REGION pairTo RiftBackdrop.RIFT_A,
        SpawnType.SPAWN_ROOM pairTo "room",
        RiftBackdrop.BAND_KEY pairTo band,
        RiftBackdrop.GRAINS_KEY pairTo grains
    )
    if (mouth != null) spawnProps.put(RiftBackdrop.MOUTH_KEY, mouth)
    if (stormLevel != null) spawnProps.put(RiftBackdrop.STORM_LEVEL_KEY, stormLevel)
    return spawnProps
}

private fun crackMouth() = mouthObject(
    RIFT_LEFT + 0.5f * PPM, RIFT_BOTTOM + 0.5f * PPM,
    RIFT_LEFT + 2.5f * PPM, RIFT_BOTTOM + 1.5f * PPM
)

class RiftBackdropTest : DescribeSpec({

    lateinit var engine: GameEngine
    lateinit var services: MegaServices

    beforeEach {
        val players = MegaPlayers(2)
        val gravity = WorldGravity(players)
        val container = SimpleGridWorldContainer(ConstVals.PPM)
        val worldSystem = WorldSystem(
            ppm = ConstVals.PPM,
            fixedStep = STEP,
            worldContainerSupplier = { container },
            contactListener = ContactRuleDispatcher(
                megaContactRules(players, gravity, GameMode.SINGLE.rules) { _, _ -> false }
            ),
            collisionHandler = MegaCollisionHandler(),
            contactFilter = MegaContactFilter()
        )
        engine = GameEngine(Array<GameSystem>().apply {
            add(worldSystem)
            add(UpdatablesSystem())
        })
        val camera = OrthographicCamera()
        camera.viewportWidth = 16f * PPM
        camera.viewportHeight = 14f * PPM
        camera.position.set(8f * PPM, 7f * PPM, 0f)
        services = testServices(
            engine = engine,
            players = players,
            gravity = gravity,
            gameCamera = CameraView(camera)
        )
        stubSandstormAtlas(services)
    }

    afterEach {
        engine.reset()
    }

    fun step(seconds: Float) = repeat(Math.round(seconds / STEP)) { engine.update(STEP) }

    fun RiftBackdrop.leftmostGrain(): Float {
        val batch = mockk<Batch>(relaxed = true)
        var leftmost = Float.MAX_VALUE
        every {
            batch.draw(any<TextureRegion>(), any(), any(), any(), any(), any(), any(), any(), any(), any())
        } answers {
            val left = arg<Float>(1)
            if (left < leftmost) leftmost = left
        }
        val sprites = getComponent(SpritesComponent::class)!!.sprites.values()
        for (sprite in sprites) if (sprite.priority == SandstormDecor.PRIORITY) sprite.draw(batch)
        return leftmost
    }

    fun blowGrains(blockRight: Float?): Float {
        if (blockRight != null) Block(services).spawn(
            props(ConstKeys.BOUNDS pairTo GameRectangle(blockRight - PPM, 0f, PPM, 12f * PPM))
        ) shouldBe true
        val rift = RiftBackdrop(services)
        rift.spawn(
            riftProps(
                grains = true,
                mouth = crackMouth()
            )
        ) shouldBe true
        engine.update(0f)
        step(RiftSandGrains.LIFE + 0.2f)
        var leftmost = Float.MAX_VALUE
        repeat(Math.round(3f / STEP)) { frame ->
            engine.update(STEP)
            if (frame % 3 == 0) {
                val left = rift.leftmostGrain()
                if (left < leftmost) leftmost = left
            }
        }
        return leftmost
    }

    describe("a rift backdrop") {

        it("needs no mouth when it blows no grains") {
            val rift = RiftBackdrop(services)
            rift.spawn(
                riftProps(
                    grains = false,
                    mouth = null
                )
            ) shouldBe true
            engine.update(0f)
            engine.update(STEP)
            rift.existenceState shouldBe EntityExistenceState.LIVE
        }

        it("shows at each storm level with no grains, and at levels 3 and 4 with grains") {
            for (level in 0..RiftStormLevel.MAX) withClue("level $level") {
                val rift = RiftBackdrop(services)
                rift.spawn(
                    riftProps(
                        grains = level >= 3,
                        mouth = crackMouth(),
                        stormLevel = level
                    )
                ) shouldBe true
                engine.update(0f)
                engine.update(STEP)
                rift.existenceState shouldBe EntityExistenceState.LIVE
            }
        }

        it("blows grains from a mouth inside its rect") {
            val rift = RiftBackdrop(services)
            rift.spawn(
                riftProps(
                    grains = true,
                    mouth = crackMouth()
                )
            ) shouldBe true
            engine.update(0f)
            engine.update(STEP)
            rift.existenceState shouldBe EntityExistenceState.LIVE
        }
    }

    describe("a rift backdrop in the draw order") {

        it("draws its backdrop and then its dust in front of the storm veil, behind the tiles") {
            val rift = RiftBackdrop(services)
            rift.spawn(
                riftProps(
                    grains = false,
                    mouth = null
                )
            ) shouldBe true
            engine.update(0f)

            val behindTiles = rift.getComponent(SpritesComponent::class)!!.sprites.values()
                .map { it.priority }
                .filter { it.section == DrawingSection.BACKGROUND }

            behindTiles.sorted() shouldBe listOf(RiftBackdrop.BACKDROP_PRIORITY, RiftBackdrop.DUST_PRIORITY)
            behindTiles.forEach { priority ->
                withClue("$priority") { (SandstormZone.VEIL_PRIORITY < priority) shouldBe true }
            }
        }
    }

    describe("a rift backdrop's grains and the blocks") {

        val blockRight = RIFT_LEFT - 2f * PPM

        it("blow past where no block is") {
            blowGrains(blockRight = null) shouldBeLessThan blockRight - 2f * SandGrainArt.SIZE
        }

        it("end in a block that its sensor touches") {
            blowGrains(blockRight = blockRight) shouldBeGreaterThanOrEqual blockRight - SandGrainArt.SIZE
        }
    }

    describe("a rift backdrop with bad map data") {

        fun refuses(spawnProps: Properties) {
            val rift = RiftBackdrop(services)
            spawnProps.put(ConstKeys.ID, RIFT_ID)
            rift.spawn(spawnProps)
            shouldThrow<IllegalArgumentException> { engine.update(0f) }.message shouldContain "id=$RIFT_ID"
            MegaGameEntities.remove(rift)
        }

        listOf(-1, 5).forEach { level ->
            it("refuses the storm level $level, outside 0 to 4") {
                refuses(
                    riftProps(
                        grains = false,
                        mouth = null,
                        stormLevel = level
                    )
                )
            }
        }

        (0..2).forEach { level ->
            it("refuses grains at storm level $level, where the wind blows none") {
                refuses(
                    riftProps(
                        grains = true,
                        mouth = crackMouth(),
                        stormLevel = level
                    )
                )
            }
        }

        it("refuses grains with no mouth") {
            refuses(
                riftProps(
                    grains = true,
                    mouth = null
                )
            )
        }

        it("refuses a mouth with a vertex outside its rect") {
            refuses(
                riftProps(
                    grains = true,
                    mouth = mouthObject(
                        RIFT_LEFT + 0.5f * PPM, RIFT_BOTTOM + 0.5f * PPM,
                        RIFT_LEFT + 4f * PPM, RIFT_BOTTOM + 1.5f * PPM
                    )
                )
            )
        }
    }
})
