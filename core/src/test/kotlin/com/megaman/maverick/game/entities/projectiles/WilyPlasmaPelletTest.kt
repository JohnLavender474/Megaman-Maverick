package com.megaman.maverick.game.entities.projectiles

import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.animations.AnimationsSystem
import com.maverick.game.engine.camera.CameraView
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.players.PlayerSlot
import com.maverick.game.engine.systems.GameSystem
import com.maverick.game.engine.updatables.UpdatablesSystem
import com.maverick.game.engine.world.WorldSystem
import com.maverick.game.engine.world.body.Fixture
import com.maverick.game.engine.world.container.SimpleGridWorldContainer
import com.maverick.game.engine.world.contacts.ContactRuleDispatcher
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.oneRegionAtlas
import com.megaman.maverick.game.players.MegaPlayers
import com.megaman.maverick.game.players.PlayerDamageNegotiator
import com.megaman.maverick.game.players.TestBodyPlayer
import com.megaman.maverick.game.players.WorldGravity
import com.megaman.maverick.game.state.GameMode
import com.megaman.maverick.game.testServices
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.setEntity
import com.megaman.maverick.game.world.collisions.MegaCollisionHandler
import com.megaman.maverick.game.world.contacts.MegaContactFilter
import com.megaman.maverick.game.world.contacts.megaContactRules
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.shouldBe
import io.mockk.clearAllMocks
import io.mockk.every
import io.mockk.mockk

private const val PPM = ConstVals.PPM.toFloat()
private const val STEP = 1f / 150f
private const val VIEW_SIZE = 64f
private const val PLAYER_X = 10f

class WilyPlasmaPelletTest : DescribeSpec({

    lateinit var engine: GameEngine
    lateinit var services: MegaServices
    lateinit var player: TestBodyPlayer

    fun step(cycles: Int = 1) = repeat(cycles) {
        engine.update(STEP)
        GameObjectPools.performNextReclaim()
    }

    fun steps(seconds: Float) = step(Math.ceil((seconds / STEP).toDouble()).toInt() + 1)

    beforeEach {
        val players = MegaPlayers()
        val gravity = WorldGravity(players)
        val worldContainer = SimpleGridWorldContainer(ConstVals.PPM)
        val worldSystem = WorldSystem(
            ppm = ConstVals.PPM,
            fixedStep = STEP,
            worldContainerSupplier = { worldContainer },
            contactListener = ContactRuleDispatcher(
                megaContactRules(
                    players = players,
                    gravity = gravity,
                    rules = GameMode.SINGLE.rules
                ) { _, _ -> false }
            ),
            collisionHandler = MegaCollisionHandler(),
            contactFilter = MegaContactFilter()
        )
        engine = GameEngine(Array<GameSystem>().apply {
            add(worldSystem)
            add(UpdatablesSystem())
            add(AnimationsSystem())
        })
        services = testServices(
            engine = engine,
            players = players,
            gravity = gravity,
            gameCamera = CameraView(
                OrthographicCamera().apply {
                    viewportWidth = VIEW_SIZE * PPM
                    viewportHeight = VIEW_SIZE * PPM
                }
            )
        )
        val atlas = oneRegionAtlas(
            width = 64,
            height = 16
        )
        every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
        MegaEntityFactory.init(services)

        player = TestBodyPlayer(services)
        player.body.setCenter(
            x = PLAYER_X * PPM,
            y = 0f
        )
        val damageable = Fixture(
            body = player.body,
            type = FixtureType.DAMAGEABLE,
            rawShape = GameRectangle(player.body)
        )
        damageable.setEntity(player)
        player.body.addFixture(damageable)
        players.register(
            slot = PlayerSlot(0),
            entity = player
        )
        engine.spawn(
            entity = player,
            spawnProps = props()
        ) shouldBe true
        step()
    }

    afterEach {
        engine.reset()
        MegaEntityFactory.reset()
        clearAllMocks(answers = false)
    }

    fun pellet(x: Float, y: Float, trajectory: Vector2): WilyPlasmaPellet {
        val pellet = MegaEntityFactory.fetch(WilyPlasmaPellet::class)!!
        pellet.spawn(
            props(
                ConstKeys.POSITION pairTo Vector2(x * PPM, y * PPM),
                ConstKeys.TRAJECTORY pairTo trajectory.scl(PPM)
            )
        ) shouldBe true
        return pellet
    }

    fun live(entity: IGameEntity) = entity.existenceState.liveAfterUpdate

    fun sprite(pellet: WilyPlasmaPellet, key: String): GameSprite {
        pellet.getComponent(SpritesComponent::class)!!.preProcess(0f)
        return pellet.getComponent(SpritesComponent::class)!!.sprites[key]
    }

    describe("a block") {
        it("does not stop the pellet") {
            Block(services).spawn(
                props(ConstKeys.BOUNDS pairTo GameRectangle(
                    x = -2f * PPM,
                    y = -6f * PPM,
                    width = 4f * PPM,
                    height = 4f * PPM
                ))
            ) shouldBe true
            step()
            val pellet = pellet(
                x = 0f,
                y = 0f,
                trajectory = Vector2(0f, -10f)
            )

            steps(1f)

            live(pellet).shouldBeTrue()
            pellet.bursting.shouldBeFalse()
            pellet.body.getCenter(Vector2()).y shouldBeLessThan -8f * PPM
        }
    }

    describe("a hit on a player") {
        it("takes 3 health, the same damage as an enemy Bullet") {
            val bullet = MegaEntityFactory.fetch(Bullet::class)!!
            bullet.spawn(
                props(
                    ConstKeys.POSITION pairTo Vector2(-20f * PPM, 0f),
                    ConstKeys.TRAJECTORY pairTo Vector2(),
                    "${ConstKeys.SPAWN}_${ConstKeys.RESIDUAL}" pairTo false
                )
            ) shouldBe true
            val before = player.getCurrentHealth()
            val pellet = pellet(
                x = PLAYER_X,
                y = 0f,
                trajectory = Vector2(0f, -10f)
            )

            step()

            player.getCurrentHealth() shouldBe before - 3
            val negotiator = PlayerDamageNegotiator(player)
            negotiator.get(pellet) shouldBe negotiator.get(bullet)
        }

        it("starts the burst: the pellet stops, hides its embers, and is removed when the burst ends") {
            val pellet = pellet(
                x = PLAYER_X,
                y = 0f,
                trajectory = Vector2(0f, -10f)
            )

            step()

            pellet.bursting.shouldBeTrue()
            live(pellet).shouldBeTrue()
            pellet.body.physics.velocity.isZero shouldBe true
            pellet.canDamage(player).shouldBeFalse()
            sprite(
                pellet = pellet,
                key = WilyPlasmaPellet.NEAR_EMBER
            ).hidden.shouldBeTrue()
            sprite(
                pellet = pellet,
                key = WilyPlasmaPellet.FAR_EMBER
            ).hidden.shouldBeTrue()

            steps(WilyPlasmaPellet.BURST_DUR)

            live(pellet).shouldBeFalse()
        }
    }

    describe("the camera cull") {
        it("starts the burst out of view, and removes the pellet when the burst ends") {
            val pellet = pellet(
                x = VIEW_SIZE,
                y = 0f,
                trajectory = Vector2(10f, 0f)
            )

            steps(0.05f)

            pellet.bursting.shouldBeTrue()
            live(pellet).shouldBeTrue()

            steps(WilyPlasmaPellet.BURST_DUR)

            live(pellet).shouldBeFalse()
        }

        it("does not start in view") {
            val pellet = pellet(
                x = 0f,
                y = 4f,
                trajectory = Vector2(1f, 0f)
            )

            steps(0.5f)

            pellet.bursting.shouldBeFalse()
            live(pellet).shouldBeTrue()
        }
    }

    describe("the embers") {
        it("sit 10 and 18 game px behind the ball along its velocity, on the 2 px grid, and show in flight") {
            val pellet = pellet(
                x = 0f,
                y = 4f,
                trajectory = Vector2(3f, -4f)
            )
            step()
            val center = pellet.body.getCenter(Vector2())

            val ball = sprite(
                pellet = pellet,
                key = WilyPlasmaPellet.TAG
            )
            val near = sprite(
                pellet = pellet,
                key = WilyPlasmaPellet.NEAR_EMBER
            )
            val far = sprite(
                pellet = pellet,
                key = WilyPlasmaPellet.FAR_EMBER
            )

            (ball.x + ball.width / 2f) shouldBe (center.x plusOrMinus 0.001f)
            (ball.y + ball.height / 2f) shouldBe (center.y plusOrMinus 0.001f)
            (near.x + near.width / 2f - center.x) shouldBe (-6f plusOrMinus 0.001f)
            (near.y + near.height / 2f - center.y) shouldBe (8f plusOrMinus 0.001f)
            (far.x + far.width / 2f - center.x) shouldBe (-10f plusOrMinus 0.001f)
            (far.y + far.height / 2f - center.y) shouldBe (14f plusOrMinus 0.001f)
            near.hidden.shouldBeFalse()
            far.hidden.shouldBeFalse()
        }
    }
})
