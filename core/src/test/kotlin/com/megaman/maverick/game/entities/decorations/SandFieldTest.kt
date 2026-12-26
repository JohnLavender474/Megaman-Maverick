package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.OrthographicCamera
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
import com.megaman.maverick.game.TestAtlas
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.state.PlayPhase
import com.megaman.maverick.game.entities.state.PlayPhaseComponent
import com.megaman.maverick.game.grains.GrainGrid
import com.megaman.maverick.game.grains.GrainPileBuilder
import com.megaman.maverick.game.players.MegaPlayers
import com.megaman.maverick.game.players.WorldGravity
import com.megaman.maverick.game.state.GameMode
import com.megaman.maverick.game.testServices
import com.megaman.maverick.game.testTexture
import com.megaman.maverick.game.utils.VelocityAlteration
import com.megaman.maverick.game.utils.VelocityAlterationType
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.Receivers
import com.megaman.maverick.game.world.body.setReceiver
import com.megaman.maverick.game.world.collisions.MegaCollisionHandler
import com.megaman.maverick.game.world.contacts.MegaContactFilter
import com.megaman.maverick.game.world.contacts.megaContactRules
import com.megaman.maverick.game.world.push.PushKind
import com.megaman.maverick.game.world.push.setPushKind
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.doubles.shouldBeLessThan as shouldBeLessThanDouble
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.ints.shouldBeLessThan
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk

private const val PPM = ConstVals.PPM.toFloat()
private const val STEP = 1f / 60f
private const val GRAIN = SandGrainArt.SIZE
private const val FIELD_LEFT = 2f * PPM
private const val FIELD_BOTTOM = 3f * PPM
private const val PILE_LEFT = 6f * PPM
private const val PILE_BOTTOM = 4f * PPM
private const val PILE_COLUMNS = 32
private const val PILE_ROWS = 12
private const val PILE_ID = 1324
private const val STORM_PUSH = 5.5f

private fun stubGrainAtlas(services: MegaServices) {
    val grain = AtlasRegion(testTexture(), 0, 0, 2 * SandGrainArt.COLORS, 2)
    val atlas = TestAtlas { name -> grain.takeIf { name == "Decor/grain" } }
    every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
}

private class FieldTestToucher(
    services: MegaServices,
    private val fixtureTypes: List<FixtureType>
) : MegaGameEntity(services), IBodyEntity, IPlayer {

    override fun init(vararg params: Any) {
        super.init()
        val body = Body(BodyType.DYNAMIC)
        body.setSize(PPM, 1.5f * PPM)
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        if (FixtureType.FEET in fixtureTypes) {
            val feet = Fixture(
                body = body,
                type = FixtureType.FEET,
                rawShape = GameRectangle().setSize(0.5f * PPM, 0.25f * PPM)
            )
            feet.offsetFromBodyAttachment.y = -0.75f * PPM
            body.addFixture(feet)
        }
        if (FixtureType.BODY in fixtureTypes)
            body.addFixture(
                Fixture(
                    body = body,
                    type = FixtureType.BODY,
                    rawShape = GameRectangle().setSize(PPM, 1.5f * PPM)
                )
            )
        addComponent(
            BodyComponentCreator.create(
                entity = this,
                body = body,
                doUpdate = { true }
            )
        )
        addComponent(PlayPhaseComponent(PlayPhase.PRE_PLAY))
    }

    override fun onSpawn(spawnProps: Properties) {
        super.onSpawn(spawnProps)
        val position = spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
        body.setPosition(position.x * PPM, position.y * PPM)
        body.physics.velocity.set(spawnProps.get(ConstKeys.VELOCITY, Vector2::class)!!).scl(PPM)
    }

    override fun getType() = EntityType.SPECIAL
}

private class FieldTestStormSource(services: MegaServices) : MegaGameEntity(services), IBodyEntity {

    private val alteration = VelocityAlteration(
        actionX = VelocityAlterationType.TRANSLATE,
        actionY = VelocityAlterationType.TRANSLATE
    )

    override fun init(vararg params: Any) {
        super.init()
        val body = Body(BodyType.ABSTRACT)
        body.physics.collisionOn = false
        body.physics.gravityOn = false
        val fixture = Fixture(
            body = body,
            type = FixtureType.FORCE,
            rawShape = GameRectangle()
        )
        fixture.setPushKind(PushKind.STORM)
        fixture.setReceiver(Receivers.VELOCITY_ALTERATION) { _, delta, _ ->
            alteration.forceX = -STORM_PUSH * PPM * delta
            alteration.forceY = 0f
            alteration
        }
        body.addFixture(fixture)
        body.preProcess.put(ConstKeys.DEFAULT) { (fixture.rawShape as GameRectangle).set(body) }
        addComponent(
            BodyComponentCreator.create(
                entity = this,
                body = body,
                doUpdate = { true }
            )
        )
    }

    override fun onSpawn(spawnProps: Properties) {
        super.onSpawn(spawnProps)
        body.set(spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!)
    }

    override fun getType() = EntityType.SPECIAL
}

private fun groundObject() = RectangleMapObject(5f * PPM, 3f * PPM, 4f * PPM, PPM)

private fun pileObject(ground: RectangleMapObject = groundObject()): RectangleMapObject {
    val pile = RectangleMapObject(PILE_LEFT, PILE_BOTTOM, PILE_COLUMNS * GRAIN, PILE_ROWS * GRAIN)
    pile.properties.put(ConstKeys.GROUND, ground)
    pile.properties.put(ConstKeys.ID, PILE_ID)
    return pile
}

private fun fieldProps(pile: RectangleMapObject? = pileObject(), bounds: GameRectangle? = null) = props(
    ConstKeys.BOUNDS pairTo (bounds ?: GameRectangle(FIELD_LEFT, FIELD_BOTTOM, 14f * PPM, 8f * PPM)),
    "${SandField.PILE_PREFIX}_1" pairTo pile
)

private fun seededPileGrains(): Int {
    val grid = GrainGrid()
    grid.reset(
        width = 14 * 16,
        height = 8 * 16
    )
    return GrainPileBuilder().build(
        grid = grid,
        random = SeededRandom(PILE_ID.toLong()),
        left = ((PILE_LEFT - FIELD_LEFT) / GRAIN).toInt(),
        bottom = ((PILE_BOTTOM - FIELD_BOTTOM) / GRAIN).toInt(),
        columns = PILE_COLUMNS,
        maxRows = PILE_ROWS,
        shades = SandGrainArt.COLORS,
        mounds = null,
        lean = null,
        roughness = null,
        def = SandField.PILE_DEF
    )
}

class SandFieldTest : DescribeSpec({

    lateinit var engine: GameEngine
    lateinit var services: MegaServices
    lateinit var players: MegaPlayers
    lateinit var camera: OrthographicCamera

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
            collisionHandler = MegaCollisionHandler { container },
            contactFilter = MegaContactFilter()
        )
        engine = GameEngine(Array<GameSystem>().apply {
            add(worldSystem)
            add(UpdatablesSystem())
        })
        camera = OrthographicCamera()
        camera.viewportWidth = 16f * PPM
        camera.viewportHeight = 14f * PPM
        camera.position.set(8f * PPM, 7f * PPM, 0f)
        services = testServices(
            engine = engine,
            players = players,
            gravity = gravity,
            gameCamera = CameraView(camera)
        )
        stubGrainAtlas(services)
    }

    afterEach {
        engine.reset()
    }

    fun step(seconds: Float) = repeat(Math.round(seconds / STEP)) { engine.update(STEP) }

    fun spawnField(): SandField {
        val field = SandField(services)
        field.spawn(fieldProps()) shouldBe true
        engine.update(0f)
        return field
    }

    fun spawnBlock(x: Float, y: Float, width: Float, height: Float) {
        val bounds = GameRectangle(x * PPM, y * PPM, width * PPM, height * PPM)
        Block(services).spawn(props(ConstKeys.BOUNDS pairTo bounds)) shouldBe true
    }

    fun spawnToucher(
        slot: Int?,
        x: Float,
        speedTiles: Float,
        fixtureTypes: List<FixtureType> = listOf(FixtureType.FEET, FixtureType.BODY)
    ): FieldTestToucher {
        val toucher = FieldTestToucher(
            services = services,
            fixtureTypes = fixtureTypes
        )
        if (slot != null) players.register(
            slot = PlayerSlot(slot),
            entity = toucher
        )
        toucher.spawn(
            props(
                ConstKeys.POSITION pairTo Vector2(x, PILE_BOTTOM / PPM),
                ConstKeys.VELOCITY pairTo Vector2(speedTiles, 0f)
            )
        ) shouldBe true
        engine.update(0f)
        return toucher
    }

    fun SandField.drawnGrains(fromX: Float = Float.NEGATIVE_INFINITY, toX: Float = Float.POSITIVE_INFINITY): Int {
        val batch = mockk<Batch>(relaxed = true)
        var rows = 0f
        every {
            batch.draw(any<TextureRegion>(), any(), any(), any(), any(), any(), any(), any(), any(), any())
        } answers {
            val x = arg<Float>(1)
            if (x >= fromX && x < toX) rows += arg<Float>(6) / GRAIN
        }
        getComponent(SpritesComponent::class)!!.sprites.values().first().draw(batch)
        return Math.round(rows)
    }

    fun SandField.meanGrainX(): Double {
        val batch = mockk<Batch>(relaxed = true)
        var rows = 0.0
        var moment = 0.0
        every {
            batch.draw(any<TextureRegion>(), any(), any(), any(), any(), any(), any(), any(), any(), any())
        } answers {
            val grains = arg<Float>(6) / GRAIN
            rows += grains
            moment += grains * arg<Float>(1)
        }
        getComponent(SpritesComponent::class)!!.sprites.values().first().draw(batch)
        return moment / rows
    }

    fun SandField.grainsOverPile() = drawnGrains(
        fromX = PILE_LEFT,
        toX = PILE_LEFT + PILE_COLUMNS * GRAIN
    )

    describe("a sand field") {

        it("draws the grains of its seeded pile at its spawn") {
            val full = seededPileGrains()
            full shouldBeGreaterThan 0
            val field = spawnField()
            field.drawnGrains() shouldBe full
            step(1f)
            field.drawnGrains() shouldBe full
        }

        it("draws only the grains near the camera view") {
            val field = spawnField()
            val left = field.drawnGrains(toX = PILE_LEFT + PPM)
            val right = field.drawnGrains(fromX = PILE_LEFT + PPM)
            camera.position.x = PILE_LEFT + PPM - 0.5f + camera.viewportWidth / 2f + GrainGrid.CHUNK * GRAIN
            field.drawnGrains(toX = PILE_LEFT + PPM) shouldBe 0
            field.drawnGrains(fromX = PILE_LEFT + PPM) shouldBeGreaterThan 0
            camera.position.x = PILE_LEFT + PPM - 0.5f - camera.viewportWidth / 2f
            field.drawnGrains(fromX = PILE_LEFT + PPM) shouldBe 0
            field.drawnGrains() shouldBe left
            right shouldBeGreaterThan 0
        }

        it("scatters where a player runs through, keeps every kicked grain on the blocks it touches, and is whole again at its next spawn") {
            val full = seededPileGrains()
            spawnBlock(
                x = 2f,
                y = 3f,
                width = 14f,
                height = 1f
            )
            spawnBlock(
                x = 2f,
                y = 4f,
                width = 0.5f,
                height = 7f
            )
            spawnBlock(
                x = 15.5f,
                y = 4f,
                width = 0.5f,
                height = 7f
            )
            val field = spawnField()
            val runner = spawnToucher(
                slot = 0,
                x = 3f,
                speedTiles = 6f
            )
            step(1.5f)
            runner.destroy()
            step(10f)
            field.grainsOverPile() shouldBeLessThan full * 3 / 4
            field.drawnGrains(fromX = PILE_LEFT + PILE_COLUMNS * GRAIN) shouldBeGreaterThan full / 4
            field.drawnGrains() shouldBe full
            field.destroy()
            engine.update(0f)
            field.spawn(fieldProps()) shouldBe true
            engine.update(0f)
            field.grainsOverPile() shouldBe full
        }

        it("loses the kicked grains that fall where no block has touched it") {
            val full = seededPileGrains()
            val field = spawnField()
            spawnToucher(
                slot = 0,
                x = 3f,
                speedTiles = 6f
            )
            step(5f)
            field.drawnGrains() shouldBeLessThan full
        }

        it("is kicked by the feet alone, and by the body alone") {
            listOf(FixtureType.FEET, FixtureType.BODY).forEach { type ->
                val full = seededPileGrains()
                val field = spawnField()
                val toucher = spawnToucher(
                    slot = 0,
                    x = 3f,
                    speedTiles = 6f,
                    fixtureTypes = listOf(type)
                )
                step(1f)
                withClue("$type") { field.grainsOverPile() shouldBeLessThan full }
                toucher.destroy()
                field.destroy()
                engine.update(0f)
                players.unregister(PlayerSlot(0))
            }
        }

        it("drifts its flying grains with the storm push that reaches its body") {
            fun meanXAfterRun(storm: Boolean): Double {
                spawnBlock(
                    x = 2f,
                    y = 3f,
                    width = 14f,
                    height = 1f
                )
                val field = spawnField()
                if (storm) FieldTestStormSource(services).spawn(
                    props(ConstKeys.BOUNDS pairTo GameRectangle(FIELD_LEFT, FIELD_BOTTOM, 14f * PPM, 8f * PPM))
                ) shouldBe true
                val runner = spawnToucher(
                    slot = 0,
                    x = 3f,
                    speedTiles = 6f
                )
                step(1f)
                runner.destroy()
                step(5f)
                val meanX = field.meanGrainX()
                engine.reset()
                players.unregister(PlayerSlot(0))
                return meanX
            }

            meanXAfterRun(storm = true) shouldBeLessThanDouble meanXAfterRun(storm = false)
        }

        it("is not kicked by an entity that is not a player, nor by a player that stands in it") {
            val full = seededPileGrains()
            val field = spawnField()
            spawnToucher(
                slot = null,
                x = 3f,
                speedTiles = 6f
            )
            spawnToucher(
                slot = 0,
                x = 7f,
                speedTiles = 0f
            )
            step(1f)
            field.drawnGrains() shouldBe full
        }
    }

    describe("a sand field with bad map data") {

        fun refuses(spawnProps: Properties) {
            val field = SandField(services)
            field.spawn(spawnProps)
            shouldThrow<IllegalArgumentException> { engine.update(0f) }
            MegaGameEntities.remove(field)
        }

        it("refuses a ground block whose top is not the bottom edge of its pile") {
            refuses(fieldProps(pileObject(RectangleMapObject(5f * PPM, 2f * PPM, 4f * PPM, PPM))))
        }

        it("refuses a pile with no ground block") {
            val pile = pileObject()
            pile.properties.remove(ConstKeys.GROUND)
            refuses(fieldProps(pile))
        }

        it("refuses a pile that reaches out of the field") {
            refuses(
                fieldProps(
                    bounds = GameRectangle(FIELD_LEFT, FIELD_BOTTOM, 5f * PPM, 8f * PPM)
                )
            )
        }

        it("refuses a field with no pile") {
            refuses(fieldProps(pile = null))
        }

        it("refuses bounds off the 8 NES px grid") {
            refuses(
                fieldProps(
                    bounds = GameRectangle(FIELD_LEFT + GRAIN, FIELD_BOTTOM, 14f * PPM, 8f * PPM)
                )
            )
        }
    }
})
