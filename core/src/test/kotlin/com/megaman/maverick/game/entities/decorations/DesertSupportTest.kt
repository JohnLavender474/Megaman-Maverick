package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.camera.CameraView
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.random.SeededRandom
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.players.IPlayer
import com.maverick.game.engine.players.PlayerSlot
import com.maverick.game.engine.systems.GameSystem
import com.maverick.game.engine.updatables.UpdatablesSystem
import com.maverick.game.engine.world.WorldSystem
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.maverick.game.engine.world.contacts.ContactRuleDispatcher
import com.maverick.game.engine.world.container.SimpleGridWorldContainer
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.state.PlayPhase
import com.megaman.maverick.game.entities.state.PlayPhaseComponent
import com.megaman.maverick.game.players.MegaPlayers
import com.megaman.maverick.game.players.WorldGravity
import com.megaman.maverick.game.state.GameMode
import com.megaman.maverick.game.testServices
import com.megaman.maverick.game.utils.OwnedArray
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.collisions.MegaCollisionHandler
import com.megaman.maverick.game.world.contacts.MegaContactFilter
import com.megaman.maverick.game.world.contacts.megaContactRules
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.ints.shouldBeInRange
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import java.util.Random

private const val PPM = ConstVals.PPM.toFloat()
private const val STEP = 1f / 60f
private const val TILE_PX = 32

private val STRIPS = mapOf(
    "top_post" to (1 to 1), "top_single" to (1 to 1), "top_beam" to (1 to 1), "knee" to (1 to 1),
    "post_a" to (1 to 1), "post_b" to (1 to 1), "post_c" to (1 to 1), "foot" to (1 to 1),
    "brace_w2" to (2 to 1), "brace_w3" to (3 to 2), "brace_w4" to (4 to 3), "bracket" to (5 to 6)
)

private fun stubSupportAtlas(services: MegaServices) {
    val texture = mockk<Texture>(relaxed = true)
    every { texture.width } returns 4096
    every { texture.height } returns 4096
    val atlas = mockk<TextureAtlas>()
    var row = 0
    STRIPS.forEach { (name, size) ->
        val (wide, high) = size
        every { atlas.findRegion("Supports/$name") } returns
            AtlasRegion(texture, 0, row, 3 * wide * TILE_PX, high * TILE_PX)
        row += high * TILE_PX
    }
    every { atlas.findRegion("Supports/dust") } returns AtlasRegion(texture, 0, row, 64, 16)
    every { atlas.findRegion("Supports/splinter") } returns AtlasRegion(texture, 0, row + 16, 64, 16)
    every { atlas.regions } returns Array()
    every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
}

private class SupportTestFeet(services: MegaServices) : MegaGameEntity(services), IBodyEntity, IPlayer {

    override fun init(vararg params: Any) {
        super.init()
        val body = Body(BodyType.DYNAMIC)
        body.setSize(PPM, 1.5f * PPM)
        val feet = Fixture(body, FixtureType.FEET, GameRectangle().setSize(0.5f * PPM, 0.25f * PPM))
        feet.offsetFromBodyAttachment.y = -0.75f * PPM
        body.addFixture(feet)
        addComponent(BodyComponentCreator.create(this, body, doUpdate = { true }))
        addComponent(PlayPhaseComponent(PlayPhase.PRE_PLAY))
    }

    override fun onSpawn(spawnProps: Properties) {
        super.onSpawn(spawnProps)
        standAt(spawnProps.get(ConstKeys.POSITION, Vector2::class)!!.y)
    }

    fun standAt(bottomTiles: Float) {
        body.setPosition(5.5f * PPM, bottomTiles * PPM)
    }

    override fun getType() = EntityType.SPECIAL
}

private fun piecesOf(tilesWide: Int, tilesHigh: Int, seed: Int = 0): List<String> {
    val out = OwnedArray { DesertSupportPiece() }
    DesertSupportLayout.frame(
        tilesWide = tilesWide,
        tilesHigh = tilesHigh,
        seed = seed,
        out = out
    )
    return List(out.size) { i ->
        val piece = out[i]
        val flip = if (piece.flipX) " flip" else ""
        "${piece.art.regionName} ${(piece.x / PPM)},${(piece.y / PPM)}$flip"
    }
}

class DesertSupportTest : DescribeSpec({

    describe("the layout of a frame") {

        it("puts a post pair with an X brace under a 2 x 3 frame") {
            piecesOf(2, 3).map { it.replace("post_b", "post_a") } shouldBe listOf(
                "brace_w2 0.0,1.0",
                "top_post 0.0,2.0",
                "post_a 0.0,1.0",
                "foot 0.0,0.0 flip",
                "top_post 1.0,2.0 flip",
                "post_a 1.0,1.0 flip",
                "foot 1.0,0.0"
            )
        }

        it("gives a 4 x 3 frame a beam and knee braces and no X brace, for which its posts are too short") {
            piecesOf(4, 3).filter { !it.startsWith("post_") } shouldBe listOf(
                "top_post 0.0,2.0",
                "foot 0.0,0.0 flip",
                "top_post 3.0,2.0 flip",
                "foot 3.0,0.0",
                "top_beam 1.0,2.0",
                "top_beam 2.0,2.0 flip",
                "knee 0.5,2.0",
                "knee 2.5,2.0 flip"
            )
        }

        it("puts the X brace one tile under the top, behind the columns, in a 3 x 4 and a 4 x 5 frame") {
            piecesOf(3, 4).first() shouldBe "brace_w3 0.0,1.0"
            piecesOf(4, 5).first() shouldBe "brace_w4 0.0,1.0"
            piecesOf(4, 5).count { it.startsWith("post_") } shouldBe 6
        }

        it("makes a 1-wide frame a single top, its posts and a foot") {
            piecesOf(1, 3).map { it.substringBefore(" ") }.map { if (it.startsWith("post_")) "post" else it } shouldBe
                listOf("top_single", "post", "foot")
        }

        it("varies the posts with the seed, and never uses the sister plank post in a 2-wide frame") {
            val tall = (0 until 3).map { seed -> piecesOf(1, 5, seed) }
            tall.toSet().size shouldBe 3
            (0 until 6).forEach { seed -> piecesOf(2, 6, seed).none { it.startsWith("post_c") } shouldBe true }
        }

        it("refuses a frame wider than the braces or lower than 2 tiles") {
            shouldThrow<IllegalArgumentException> { piecesOf(5, 4) }
            shouldThrow<IllegalArgumentException> { piecesOf(2, 1) }
        }
    }

    describe("the creak") {

        fun frame4x5(): OwnedArray<DesertSupportPiece> {
            val out = OwnedArray { DesertSupportPiece() }
            DesertSupportLayout.frame(
                tilesWide = 4,
                tilesHigh = 5,
                seed = 0,
                out = out
            )
            return out
        }

        fun DesertSupportCreak.bowing(pieces: OwnedArray<DesertSupportPiece>) =
            (0 until pieces.size).count { frameOf(pieces[it]) != 0 }

        it("bows some pieces, not all, once, at a landing") {
            val pieces = frame4x5()
            val creak = DesertSupportCreak(SeededRandom(Random(3L)))
            creak.reset(0f)
            creak.land(
                pieces = pieces,
                originX = 0f,
                originY = 0f
            ) shouldBe true
            creak.update(DesertSupportCreak.FRAME_TIME * 1.5f)
            creak.bowing(pieces) shouldBeInRange 1..pieces.size - 1
            creak.update(DesertSupportCreak.CREAK_DURATION)
            creak.bowing(pieces) shouldBe 0
        }

        it("does nothing at a landing within the cooldown, and creaks again at a landing after it") {
            val pieces = frame4x5()
            val creak = DesertSupportCreak(SeededRandom(Random(5L)))
            creak.reset(0f)
            creak.land(
                pieces = pieces,
                originX = 0f,
                originY = 0f
            ) shouldBe true
            creak.update(DesertSupportCreak.COOLDOWN / 2f)
            val bits = creak.bits.count
            creak.land(
                pieces = pieces,
                originX = 0f,
                originY = 0f
            ) shouldBe false
            creak.isCreaking shouldBe false
            creak.bits.count shouldBe bits
            creak.update(DesertSupportCreak.COOLDOWN / 2f)
            creak.land(
                pieces = pieces,
                originX = 0f,
                originY = 0f
            ) shouldBe true
            creak.isCreaking shouldBe true
        }

        it("drops a few bits of dust or splinters from the bowing pieces, and each one ends") {
            val pieces = frame4x5()
            val creak = DesertSupportCreak(SeededRandom(Random(7L)))
            creak.reset(0f)
            creak.land(
                pieces = pieces,
                originX = 10f * PPM,
                originY = 2f * PPM
            )
            creak.bits.count shouldBeInRange DesertSupportCreak.MIN_BITS..DesertSupportCreak.MAX_BITS
            for (i in 0 until creak.bits.count) {
                val x = creak.bits.x[i]
                val y = creak.bits.y[i]
                val fromBowingPiece = (0 until pieces.size).any { p ->
                    val piece = pieces[p]
                    piece.creaks && x >= 10f * PPM + piece.x && x <= 10f * PPM + piece.x + piece.art.width &&
                        y >= 2f * PPM + piece.y && y <= 2f * PPM + piece.y + piece.art.height
                }
                withClue("bit $i at $x, $y") { fromBowingPiece shouldBe true }
            }
            repeat(Math.round(DesertSupportCreak.SPLINTER_LIFE / STEP) + 1) { creak.update(STEP) }
            creak.bits.count shouldBe 0
        }

        it("ends a splinter at the floor under the support before its life ends") {
            val pieces = frame4x5()
            val creak = DesertSupportCreak(SeededRandom(Random(7L)))
            creak.reset(2f * PPM)
            creak.land(
                pieces = pieces,
                originX = 0f,
                originY = 2f * PPM
            )
            repeat(Math.round(0.5f / STEP)) { creak.update(STEP) }
            creak.bits.count shouldBe 0
        }
    }

    describe("a support in the world") {

        lateinit var engine: GameEngine
        lateinit var services: MegaServices
        lateinit var players: MegaPlayers

        beforeEach {
            players = MegaPlayers(2)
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
            stubSupportAtlas(services)
        }

        afterEach {
            engine.reset()
        }

        fun step(seconds: Float) = repeat(Math.round(seconds / STEP)) { engine.update(STEP) }

        fun blockRef() = RectangleMapObject(5f * PPM, 4f * PPM, 2f * PPM, PPM)

        fun spawnSupport(vararg extra: Pair<String, Any>): DesertSupport {
            val support = DesertSupport(services)
            val spawnProps = props(
                ConstKeys.BOUNDS pairTo GameRectangle(5f * PPM, PPM, 2f * PPM, 3f * PPM),
                ConstKeys.BLOCK pairTo blockRef()
            )
            extra.forEach { (key, value) -> spawnProps.put(key, value) }
            support.spawn(spawnProps) shouldBe true
            engine.update(0f)
            return support
        }

        fun spawnFeet(slot: Int?, bottomTiles: Float): SupportTestFeet {
            val feet = SupportTestFeet(services)
            if (slot != null) players.register(PlayerSlot(slot), feet)
            feet.spawn(props(ConstKeys.POSITION pairTo Vector2(0f, bottomTiles))) shouldBe true
            engine.update(0f)
            return feet
        }

        fun DesertSupport.bowFrames(): List<Int> {
            val batch = mockk<Batch>(relaxed = true)
            val frames = ArrayList<Int>()
            every {
                batch.draw(any<TextureRegion>(), any(), any(), any(), any(), any(), any(), any(), any(), any())
            } answers {
                val region = firstArg<TextureRegion>()
                frames.add(region.regionX / region.regionWidth)
            }
            getComponent(SpritesComponent::class)!!.sprites.values().first().draw(batch)
            return frames
        }

        it("creaks when a player lands on the block that it holds, and not again while the player stands") {
            val support = spawnSupport()
            val player = spawnFeet(
                slot = 0,
                bottomTiles = 7f
            )
            step(0.1f)
            support.bowFrames().all { it == 0 } shouldBe true
            player.standAt(5f)
            engine.update(STEP)
            step(DesertSupportCreak.FRAME_TIME)
            support.bowFrames().count { it != 0 } shouldBeGreaterThan 0
            var bowsLater = 0
            repeat(Math.round(3f / STEP)) {
                engine.update(STEP)
                if (it * STEP > DesertSupportCreak.CREAK_DURATION) bowsLater += support.bowFrames().count { f -> f != 0 }
            }
            bowsLater shouldBe 0
        }

        it("does not creak for the feet of an entity that is not a player") {
            val support = spawnSupport()
            val other = spawnFeet(
                slot = null,
                bottomTiles = 7f
            )
            step(0.1f)
            other.standAt(5f)
            engine.update(STEP)
            step(DesertSupportCreak.FRAME_TIME)
            support.bowFrames().count { it != 0 } shouldBe 0
        }

        it("draws the bracket as one piece, mirrored when its wall is at its right, and only at 5 x 6 tiles") {
            listOf(false to 1f, true to -1f).forEach { (wallOnRight, scaleX) ->
                val bracket = DesertSupport(services)
                bracket.spawn(
                    props(
                        ConstKeys.BOUNDS pairTo GameRectangle(3f * PPM, -2f * PPM, 5f * PPM, 6f * PPM),
                        ConstKeys.TYPE pairTo DesertSupport.BRACKET,
                        ConstKeys.FLIP pairTo wallOnRight,
                        ConstKeys.BLOCK pairTo blockRef()
                    )
                ) shouldBe true
                engine.update(0f)
                val batch = mockk<Batch>(relaxed = true)
                val scales = ArrayList<Float>()
                every {
                    batch.draw(any<TextureRegion>(), any(), any(), any(), any(), any(), any(), any(), any(), any())
                } answers { scales.add(arg(7)) }
                bracket.getComponent(SpritesComponent::class)!!.sprites.values().first().draw(batch)
                scales shouldBe listOf(scaleX)
                bracket.destroy()
            }
            val wrongSize = DesertSupport(services)
            wrongSize.spawn(
                props(
                    ConstKeys.BOUNDS pairTo GameRectangle(3f * PPM, PPM, 5f * PPM, 3f * PPM),
                    ConstKeys.TYPE pairTo DesertSupport.BRACKET,
                    ConstKeys.BLOCK pairTo blockRef()
                )
            )
            shouldThrow<IllegalArgumentException> { engine.update(0f) }
            MegaGameEntities.remove(wrongSize)
        }

        it("refuses a block whose underside is not on its top edge") {
            val support = DesertSupport(services)
            support.spawn(
                props(
                    ConstKeys.BOUNDS pairTo GameRectangle(5f * PPM, PPM, 2f * PPM, 2f * PPM),
                    ConstKeys.BLOCK pairTo blockRef()
                )
            )
            shouldThrow<IllegalArgumentException> { engine.update(0f) }
            MegaGameEntities.remove(support)
        }
    }
})
