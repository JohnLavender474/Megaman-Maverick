package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.camera.CameraView
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.ProcessState
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.interfaces.IDirectional
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameCircle
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.EntityExistenceState
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.IEventListener
import com.maverick.game.engine.players.IPlayer
import com.maverick.game.engine.players.PlayerSlot
import com.maverick.game.engine.points.PointsSystem
import com.maverick.game.engine.systems.GameSystem
import com.maverick.game.engine.updatables.UpdatablesSystem
import com.maverick.game.engine.world.WorldSystem
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.maverick.game.engine.world.body.IFixture
import com.maverick.game.engine.world.contacts.ContactRuleDispatcher
import com.maverick.game.engine.world.container.SimpleGridWorldContainer
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.enemies.Starkner.StarknerState
import com.megaman.maverick.game.entities.megaman.constants.MegamanValues
import com.megaman.maverick.game.entities.projectiles.Bullet
import com.megaman.maverick.game.entities.projectiles.StarknerShard
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.events.PlayerEventKeys
import com.megaman.maverick.game.oneRegionAtlas
import com.megaman.maverick.game.players.BlackHolePullLookComponent
import com.megaman.maverick.game.players.MegaPlayers
import com.megaman.maverick.game.players.SecondPlayerEntity
import com.megaman.maverick.game.players.WorldGravity
import com.megaman.maverick.game.players.nonPlayer
import com.megaman.maverick.game.players.registeredPlayer
import com.megaman.maverick.game.state.GameMode
import com.megaman.maverick.game.testServices
import com.megaman.maverick.game.utils.VelocityAlterator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.Receivers
import com.megaman.maverick.game.world.body.getBody
import com.megaman.maverick.game.world.body.getCenter
import com.megaman.maverick.game.world.body.receiver
import com.megaman.maverick.game.world.collisions.MegaCollisionHandler
import com.megaman.maverick.game.world.contacts.MegaContactFilter
import com.megaman.maverick.game.world.contacts.megaContactRules
import com.megaman.maverick.game.world.contacts.rules.ForceRule
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import io.mockk.clearAllMocks
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify

private const val FRAME = 1f / 60f
private const val PPM = ConstVals.PPM.toFloat()
private const val HOLE_X = 8f
private const val HOLE_Y = 6f

class StarknerBlackHoleTest : DescribeSpec({

    lateinit var engine: GameEngine
    lateinit var services: MegaServices

    beforeEach {
        val players = mockk<MegaPlayers>(relaxed = true)
        val container = SimpleGridWorldContainer(ConstVals.PPM)
        val world = WorldSystem(
            ppm = ConstVals.PPM,
            fixedStep = 1f / 150f,
            worldContainerSupplier = { container },
            contactListener = ContactRuleDispatcher(
                megaContactRules(players, WorldGravity(players), GameMode.SINGLE.rules) { _, _ -> false }
            ),
            collisionHandler = MegaCollisionHandler(),
            contactFilter = MegaContactFilter()
        )
        engine = GameEngine(Array<GameSystem>().apply {
            add(world)
            add(PointsSystem())
            add(UpdatablesSystem())
        })
        val camera = OrthographicCamera().apply {
            viewportWidth = 16f * PPM
            viewportHeight = 14f * PPM
            position.set(8f * PPM, 6f * PPM, 0f)
        }
        services = testServices(engine = engine, players = players, gameCamera = CameraView(camera))
        services.levelState.worldContainer = container
        val atlas = oneRegionAtlas()
        every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
        val target = mockk<IPlayer>(relaxed = true, moreInterfaces = arrayOf(IDirectional::class))
        every { (target as IDirectional).direction } returns Direction.UP
        every { target.getComponent(BodyComponent::class) } returns BodyComponent(Body(BodyType.ABSTRACT))
        every { target.existenceState } returns EntityExistenceState.UNSPAWNED
        every { services.players.targetFor(any()) } returns target
        MegaEntityFactory.init(services)
    }

    afterEach {
        engine.reset()
        MegaEntityFactory.reset()
        val left = Array<MegaGameEntity>()
        EntityType.entries.forEach { type -> MegaGameEntities.getOfType(type).forEach { left.add(it) } }
        left.forEach { MegaGameEntities.remove(it) }
        clearAllMocks(answers = false)
    }

    fun spawnBlackHole(vararg extra: Pair<Any, Any?>): Starkner {
        val starkner = Starkner(services)
        val spawnProps = props(
            ConstKeys.ID pairTo 9,
            ConstKeys.POSITION pairTo Vector2(HOLE_X * PPM, HOLE_Y * PPM),
            ConstKeys.STATE pairTo StarknerState.BLACKHOLE
        )
        extra.forEach { (key, value) -> spawnProps.put(key, value) }
        starkner.spawn(spawnProps) shouldBe true
        engine.update(0f)
        return starkner
    }

    fun runFor(seconds: Float) = repeat(MathUtils.round(seconds / FRAME)) { engine.update(FRAME) }

    fun fixture(starkner: Starkner, type: FixtureType): IFixture = starkner.body.getFixtures(Array(), type).first()

    fun holeCenter() = Vector2(HOLE_X * PPM, HOLE_Y * PPM)

    fun openBlackHole(): Starkner {
        val hole = spawnBlackHole()
        runFor(Starkner.BLACKHOLE_FADE_DUR + FRAME)
        return hole
    }

    fun pullOf(hole: Starkner) = fixture(hole, FixtureType.FORCE).receiver(Receivers.VELOCITY_ALTERATION)!!

    /** Gives [entity] a 1 x 1.5 tile body centered at ([x], [y]) tiles, and returns its BODY fixture. */
    fun bodyFixtureAt(entity: SecondPlayerEntity, x: Float, y: Float): IFixture {
        entity.body.setSize(PPM, 1.5f * PPM)
        entity.body.setCenter(x * PPM, y * PPM)
        val bodyFixture = Fixture(entity.body, FixtureType.BODY)
        bodyFixture.putProperty(ConstKeys.ENTITY, entity)
        return bodyFixture
    }

    fun pullFor(hole: Starkner, bodyFixture: IFixture, seconds: Float) = repeat(MathUtils.round(seconds / FRAME)) {
        VelocityAlterator.alterate(
            body = bodyFixture.getBody(),
            alteration = pullOf(hole).invoke(bodyFixture, FRAME, ProcessState.CONTINUE)
        )
        engine.update(FRAME)
        services.events.run()
    }

    fun livePlayer() = registeredPlayer().also { it.existenceState = EntityExistenceState.LIVE }

    fun takeRequests(): Array<Event> {
        val requests = Array<Event>()
        services.events.addListener(object : IEventListener {
            override val eventKeyMask = objectSetOf<Any>(EventType.PLAYER_IN_BLACK_HOLE)
            override fun onEvent(event: Event) {
                requests.add(event)
            }
        })
        return requests
    }

    /** The move of one frame at the pull of [tiles] tiles, in game px. */
    fun pullStep(tiles: Float) = starknerBlackHolePullSpeed(tiles) * PPM * FRAME

    /** Runs a player body for [seconds] at [runSpeed] tiles/s away from the hole, under the hole's pull. */
    fun distanceAfter(hole: Starkner, startTiles: Float, runSpeed: Float, seconds: Float): Float {
        val player = registeredPlayer()
        player.body.setSize(PPM, 1.5f * PPM)
        player.body.setCenter((HOLE_X + startTiles) * PPM, HOLE_Y * PPM)
        val bodyFixture = Fixture(player.body, FixtureType.BODY)
        bodyFixture.putProperty(ConstKeys.ENTITY, player)
        val pull = fixture(hole, FixtureType.FORCE).receiver(Receivers.VELOCITY_ALTERATION)!!
        repeat(MathUtils.round(seconds / FRAME)) {
            player.body.physics.velocity.x = runSpeed * PPM
            player.body.translate(player.body.physics.velocity.x * FRAME, 0f)
            VelocityAlterator.alterate(player.body, pull.invoke(bodyFixture, FRAME, ProcessState.CONTINUE))
        }
        return player.body.getCenter().dst(holeCenter()) / PPM
    }

    describe("the black hole") {
        it("lasts 3 s with its fade in and fade out") {
            val hole = spawnBlackHole()
            runFor(Starkner.BLACKHOLE_DUR - 0.1f)
            hole.existenceState shouldBe EntityExistenceState.LIVE

            runFor(0.15f)
            engine.update(0f)
            hole.existenceState shouldBe EntityExistenceState.UNSPAWNED
        }

        it("lives as long as its blackhole_duration map property says, as a map string state") {
            val hole = spawnBlackHole(
                ConstKeys.STATE to "blackhole",
                Starkner.BLACKHOLE_DURATION_KEY to 10f
            )
            runFor(Starkner.BLACKHOLE_DUR + 2f)
            hole.existenceState shouldBe EntityExistenceState.LIVE
            fixture(hole, FixtureType.FORCE).isActive() shouldBe true

            runFor(10f - Starkner.BLACKHOLE_DUR - 2f + 0.1f)
            engine.update(0f)
            hole.existenceState shouldBe EntityExistenceState.UNSPAWNED
        }

        it("throws for a blackhole_duration shorter than its fade in and fade out") {
            shouldThrow<IllegalArgumentException> {
                spawnBlackHole(Starkner.BLACKHOLE_DURATION_KEY to Starkner.BLACKHOLE_FADE_DUR)
                engine.update(0f)
            }
        }

        it("pulls and hurts only while fully open, and hurts out to the edge of its swirl") {
            val hole = spawnBlackHole()
            runFor(0.1f)
            fixture(hole, FixtureType.FORCE).isActive() shouldBe false
            fixture(hole, FixtureType.DAMAGER).isActive() shouldBe false

            runFor(Starkner.BLACKHOLE_FADE_DUR)
            fixture(hole, FixtureType.FORCE).isActive() shouldBe true
            val damager = fixture(hole, FixtureType.DAMAGER)
            damager.isActive() shouldBe true
            (damager.getShape() as GameCircle).getRadius() shouldBe Starkner.BLACKHOLE_DAMAGE_RADIUS * PPM
            hole.invincible shouldBe true

            runFor(Starkner.BLACKHOLE_DUR - 2f * Starkner.BLACKHOLE_FADE_DUR)
            fixture(hole, FixtureType.FORCE).isActive() shouldBe false
        }

        it("pulls harder the closer it is, and not at all beyond its range") {
            var last = Float.MAX_VALUE
            for (tenths in 0 until 60) {
                val speed = starknerBlackHolePullSpeed(tenths / 10f)
                (speed < last) shouldBe true
                (speed > 0f) shouldBe true
                last = speed
            }
            starknerBlackHolePullSpeed(Starkner.BLACKHOLE_PULL_RANGE) shouldBe 0f
            starknerBlackHolePullSpeed(Starkner.BLACKHOLE_PULL_RANGE + 2f) shouldBe 0f
        }

        it("lets a player who runs away escape: by the escape speed near the core, faster where the pull is weak") {
            val hole = spawnBlackHole()
            runFor(Starkner.BLACKHOLE_FADE_DUR + FRAME)
            val runSpeed = MegamanValues.RUN_MAX_SPEED

            distanceAfter(hole, 0.5f, runSpeed, 1f) shouldBe (0.5f + Starkner.BLACKHOLE_ESCAPE_SPEED plusOrMinus 0.01f)
            (distanceAfter(hole, 5.4f, runSpeed, 1f) > 5.4f + 3f) shouldBe true
            (distanceAfter(hole, 3f, 0f, 0.5f) < 2.5f) shouldBe true
            distanceAfter(hole, 3f, 0f, 2f) shouldBe (0f plusOrMinus 0.01f)
            distanceAfter(hole, Starkner.BLACKHOLE_PULL_RANGE + 0.5f, 0f, 1f) shouldBe
                (Starkner.BLACKHOLE_PULL_RANGE + 0.5f plusOrMinus 0.001f)
        }

        it("pulls a player whose body overlaps the drawn ring while its center is outside") {
            val hole = spawnBlackHole()
            runFor(Starkner.BLACKHOLE_FADE_DUR + FRAME)
            val start = Starkner.BLACKHOLE_PULL_RANGE + 0.3f

            (distanceAfter(hole, start, 0f, 0.5f) < start - 0.5f) shouldBe true
        }

        it("pulls a falling player under it into the core, where the core's damager reaches him") {
            val hole = spawnBlackHole()
            runFor(Starkner.BLACKHOLE_FADE_DUR + FRAME)
            val player = registeredPlayer()
            player.body.setSize(PPM, 1.5f * PPM)
            player.body.setCenter(HOLE_X * PPM, (HOLE_Y - 2.5f) * PPM)
            val bodyFixture = Fixture(player.body, FixtureType.BODY)
            bodyFixture.putProperty(ConstKeys.ENTITY, player)
            val pull = fixture(hole, FixtureType.FORCE).receiver(Receivers.VELOCITY_ALTERATION)!!
            val velocity = player.body.physics.velocity
            repeat(MathUtils.round(1.5f / FRAME)) {
                velocity.y = maxOf(velocity.y + MegamanValues.FALL_GRAVITY * PPM * FRAME, -MegamanValues.CLAMP_Y * PPM)
                player.body.translate(velocity.x * FRAME, velocity.y * FRAME)
                VelocityAlterator.alterate(player.body, pull.invoke(bodyFixture, FRAME, ProcessState.CONTINUE))
            }

            (player.body.getCenter().dst(holeCenter()) < Starkner.BLACKHOLE_CORE_RADIUS * PPM) shouldBe true
        }

        it("asks the level to take a player who stays in its core, after the take time and again until taken") {
            val hole = openBlackHole()
            val requests = takeRequests()
            val player = livePlayer()
            val bodyFixture = bodyFixtureAt(
                entity = player,
                x = HOLE_X,
                y = HOLE_Y
            )

            pullFor(
                hole = hole,
                bodyFixture = bodyFixture,
                seconds = Starkner.BLACKHOLE_TAKE_TIME - 2f * FRAME
            )
            requests.size shouldBe 0

            pullFor(
                hole = hole,
                bodyFixture = bodyFixture,
                seconds = 4f * FRAME
            )
            requests.size shouldBe 1
            requests.first().getProperty(PlayerEventKeys.SLOT) shouldBe PlayerSlot(0)

            pullFor(
                hole = hole,
                bodyFixture = bodyFixture,
                seconds = Starkner.BLACKHOLE_TAKE_TIME
            )
            requests.size shouldBe 2
        }

        it("counts the time in the core from zero again for a player who left it") {
            val hole = openBlackHole()
            val requests = takeRequests()
            val player = livePlayer()
            val bodyFixture = bodyFixtureAt(
                entity = player,
                x = HOLE_X,
                y = HOLE_Y
            )
            pullFor(
                hole = hole,
                bodyFixture = bodyFixture,
                seconds = Starkner.BLACKHOLE_TAKE_TIME - 3f * FRAME
            )
            player.body.setCenter(
                x = (HOLE_X + 3f) * PPM,
                y = HOLE_Y * PPM
            )
            pullFor(
                hole = hole,
                bodyFixture = bodyFixture,
                seconds = FRAME
            )
            player.body.setCenter(holeCenter())

            pullFor(
                hole = hole,
                bodyFixture = bodyFixture,
                seconds = Starkner.BLACKHOLE_TAKE_TIME - 3f * FRAME
            )

            requests.size shouldBe 0
            pullFor(
                hole = hole,
                bodyFixture = bodyFixture,
                seconds = 5f * FRAME
            )
            requests.size shouldBe 1
        }

        it("asks for every player in its core at once, also for one who came in later") {
            val hole = openBlackHole()
            val requests = takeRequests()
            val firstFixture = bodyFixtureAt(
                entity = livePlayer(),
                x = HOLE_X,
                y = HOLE_Y
            )
            pullFor(
                hole = hole,
                bodyFixture = firstFixture,
                seconds = Starkner.BLACKHOLE_TAKE_TIME / 2f
            )
            val secondFixture = bodyFixtureAt(
                entity = livePlayer(),
                x = HOLE_X,
                y = HOLE_Y
            )
            pullOf(hole).invoke(secondFixture, FRAME, ProcessState.CONTINUE)

            pullFor(
                hole = hole,
                bodyFixture = firstFixture,
                seconds = Starkner.BLACKHOLE_TAKE_TIME / 2f + 2f * FRAME
            )

            requests.size shouldBe 2
        }

        it("fades out when the level took the player, and then pulls no more") {
            val hole = spawnBlackHole(Starkner.BLACKHOLE_DURATION_KEY to 100f)
            runFor(Starkner.BLACKHOLE_FADE_DUR + FRAME)
            val requests = takeRequests()
            val player = livePlayer()
            val bodyFixture = bodyFixtureAt(
                entity = player,
                x = HOLE_X,
                y = HOLE_Y
            )
            pullFor(
                hole = hole,
                bodyFixture = bodyFixture,
                seconds = Starkner.BLACKHOLE_TAKE_TIME + 2f * FRAME
            )

            requests.first().getProperty(PlayerEventKeys.ON_TAKEN)!!.invoke()
            runFor(2f * FRAME)
            hole.existenceState shouldBe EntityExistenceState.LIVE
            fixture(
                starkner = hole,
                type = FixtureType.FORCE
            ).isActive() shouldBe false

            runFor(Starkner.BLACKHOLE_FADE_DUR)
            engine.update(0f)
            hole.existenceState shouldBe EntityExistenceState.UNSPAWNED
        }

        it("shows the ring at its pull range only while it is open") {
            val hole = spawnBlackHole()
            val sprites = hole.getComponent(SpritesComponent::class)!!
            fun ring() = (0 until Starkner.AURA_DOTS).map { sprites.sprites["aura_$it"] }

            runFor(Starkner.BLACKHOLE_FADE_DUR / 2f)
            sprites.preProcess(FRAME)
            ring().all { it.hidden } shouldBe true

            runFor(Starkner.BLACKHOLE_FADE_DUR)
            sprites.preProcess(FRAME)
            ring().forEach { dot ->
                dot.hidden shouldBe false
                holeCenter().dst(dot.x + dot.width / 2f, dot.y + dot.height / 2f) shouldBe
                    (Starkner.BLACKHOLE_PULL_RANGE * PPM plusOrMinus 2f)
            }

            runFor(Starkner.BLACKHOLE_DUR - 2f * Starkner.BLACKHOLE_FADE_DUR)
            hole.existenceState shouldBe EntityExistenceState.LIVE
            sprites.preProcess(FRAME)
            ring().all { it.hidden } shouldBe true
        }

        it("turns its look into a tear in place within the tear range, fully in the core") {
            starknerBlackHoleLookTear(0f) shouldBe 1f
            starknerBlackHoleLookTear(Starkner.BLACKHOLE_CORE_RADIUS) shouldBe 1f
            val middle = (Starkner.BLACKHOLE_CORE_RADIUS + Starkner.BLACKHOLE_LOOK_TEAR_RANGE) / 2f
            starknerBlackHoleLookTear(middle) shouldBe (0.5f plusOrMinus 0.001f)
            starknerBlackHoleLookTear(Starkner.BLACKHOLE_LOOK_TEAR_RANGE) shouldBe 0f
            starknerBlackHoleLookTear(4f) shouldBe 0f
        }

        it("bends the look of a player in its pull by distance, and lets it ease back once the pull ends") {
            starknerBlackHoleLookStrength(0f) shouldBe 1f
            starknerBlackHoleLookStrength(Starkner.BLACKHOLE_CORE_RADIUS) shouldBe 1f
            val midway = (Starkner.BLACKHOLE_PULL_RANGE + Starkner.BLACKHOLE_CORE_RADIUS) / 2f
            starknerBlackHoleLookStrength(midway) shouldBe (0.5f plusOrMinus 0.0001f)
            starknerBlackHoleLookStrength(Starkner.BLACKHOLE_PULL_RANGE) shouldBe 0f
            val hole = spawnBlackHole()
            runFor(Starkner.BLACKHOLE_FADE_DUR + FRAME)
            val player = registeredPlayer()
            player.body.setSize(PPM, 1.5f * PPM)
            player.body.setCenter((HOLE_X + 3f) * PPM, HOLE_Y * PPM)
            val look = BlackHolePullLookComponent(player.body)
            player.addComponent(look)
            val bodyFixture = Fixture(player.body, FixtureType.BODY)
            bodyFixture.putProperty(ConstKeys.ENTITY, player)
            val pull = fixture(hole, FixtureType.FORCE).receiver(Receivers.VELOCITY_ALTERATION)!!
            repeat(10) { step ->
                player.body.beginStep(step)
                pull.invoke(bodyFixture, FRAME, ProcessState.CONTINUE)
                look.update(FRAME)
            }
            // (6 - 3) / (6 - 0.9375): the center of the player is 3 tiles from the hole's.
            look.strength shouldBe (0.5926f plusOrMinus 0.01f)
            repeat(30) { step ->
                player.body.beginStep(100 + step)
                pull.invoke(bodyFixture, FRAME, ProcessState.END)
                look.update(FRAME)
            }
            look.strength shouldBe 0f
        }

        it("pulls at 2 tiles/s just inside its range, 12 at its center, and with the square of the distance between") {
            starknerBlackHolePullSpeed(0f) shouldBe (Starkner.BLACKHOLE_PULL_MAX_SPEED plusOrMinus 0.0001f)
            starknerBlackHolePullSpeed(3f) shouldBe (4.5f plusOrMinus 0.0001f)
            starknerBlackHolePullSpeed(4.5f) shouldBe (2.625f plusOrMinus 0.0001f)
            starknerBlackHolePullSpeed(5.999f) shouldBe (Starkner.BLACKHOLE_PULL_RING_SPEED plusOrMinus 0.001f)
        }

        it("measures the pull from the nearest point of the player's body, not from its center") {
            val hole = openBlackHole()
            val player = registeredPlayer()
            val bodyFixture = bodyFixtureAt(player, HOLE_X + 3f, HOLE_Y)

            VelocityAlterator.alterate(player.body, pullOf(hole).invoke(bodyFixture, FRAME, ProcessState.CONTINUE))

            // The near side of the body is 2.5 tiles from the hole's center, the body's own center 3.
            player.body.getCenter().x shouldBe ((HOLE_X + 3f) * PPM - pullStep(2.5f) plusOrMinus 0.001f)
            player.body.getCenter().y shouldBe (HOLE_Y * PPM plusOrMinus 0.001f)
        }

        it("cancels a jump away and undoes its move, keeps a run away, and pulls a run away less by the escape speed") {
            val hole = openBlackHole()
            val pull = pullOf(hole)
            val jumper = registeredPlayer()
            val jumperFixture = bodyFixtureAt(jumper, HOLE_X, HOLE_Y + 3f)
            jumper.body.physics.velocity.set(2f * PPM, 5f * PPM)
            val runner = registeredPlayer()
            val runnerFixture = bodyFixtureAt(runner, HOLE_X + 3f, HOLE_Y)
            runner.body.physics.velocity.set(5f * PPM, 0f)
            val walker = registeredPlayer()
            val walkerFixture = bodyFixtureAt(walker, HOLE_X - 3f, HOLE_Y)
            walker.body.physics.velocity.set(5f * PPM, 0f)

            VelocityAlterator.alterate(jumper.body, pull.invoke(jumperFixture, FRAME, ProcessState.CONTINUE))
            VelocityAlterator.alterate(runner.body, pull.invoke(runnerFixture, FRAME, ProcessState.CONTINUE))
            VelocityAlterator.alterate(walker.body, pull.invoke(walkerFixture, FRAME, ProcessState.CONTINUE))

            jumper.body.physics.velocity.x shouldBe (2f * PPM plusOrMinus 0.001f)
            jumper.body.physics.velocity.y shouldBe (0f plusOrMinus 0.001f)
            // The bottom of the jumper's body is 2.25 tiles above the hole's center.
            jumper.body.getCenter().y shouldBe
                ((HOLE_Y + 3f) * PPM - 5f * PPM * FRAME - pullStep(2.25f) plusOrMinus 0.001f)
            runner.body.physics.velocity.x shouldBe (5f * PPM plusOrMinus 0.001f)
            (pullStep(2.5f) > (5f - Starkner.BLACKHOLE_ESCAPE_SPEED) * PPM * FRAME) shouldBe true
            runner.body.getCenter().x shouldBe
                ((HOLE_X + 3f) * PPM - (5f - Starkner.BLACKHOLE_ESCAPE_SPEED) * PPM * FRAME plusOrMinus 0.001f)
            walker.body.physics.velocity.x shouldBe (5f * PPM plusOrMinus 0.001f)
            walker.body.getCenter().x shouldBe ((HOLE_X - 3f) * PPM + pullStep(2.5f) plusOrMinus 0.001f)
        }

        it("never pulls a player past its center, and leaves one at the center where he is") {
            val hole = openBlackHole()
            val pull = pullOf(hole)
            val player = registeredPlayer()
            val bodyFixture = bodyFixtureAt(player, HOLE_X + 0.05f, HOLE_Y)

            VelocityAlterator.alterate(player.body, pull.invoke(bodyFixture, FRAME, ProcessState.CONTINUE))
            player.body.getCenter().x shouldBe (HOLE_X * PPM plusOrMinus 0.001f)
            player.body.getCenter().y shouldBe (HOLE_Y * PPM plusOrMinus 0.001f)

            player.body.setCenter(holeCenter())
            val atCenter = pull.invoke(bodyFixture, FRAME, ProcessState.CONTINUE)
            atCenter.forceX shouldBe (0f plusOrMinus 0.0001f)
            atCenter.forceY shouldBe (0f plusOrMinus 0.0001f)
        }

        it("keeps a standing player in its core at the center against gravity, without turning gravity off") {
            val hole = openBlackHole()
            val pull = pullOf(hole)
            val player = registeredPlayer()
            val bodyFixture = bodyFixtureAt(player, HOLE_X, HOLE_Y)
            val velocity = player.body.physics.velocity
            repeat(MathUtils.round(1f / FRAME)) {
                velocity.y = maxOf(velocity.y + MegamanValues.FALL_GRAVITY * PPM * FRAME, -MegamanValues.CLAMP_Y * PPM)
                player.body.translate(velocity.x * FRAME, velocity.y * FRAME)
                VelocityAlterator.alterate(player.body, pull.invoke(bodyFixture, FRAME, ProcessState.CONTINUE))
            }

            player.body.getCenter().dst(holeCenter()) shouldBe (0f plusOrMinus 0.01f * PPM)
            player.body.physics.gravityOn shouldBe true
        }

        it("does not pull or stop a player whose contact ends, nor a body that is not a player") {
            val hole = openBlackHole()
            val pull = pullOf(hole)
            val player = registeredPlayer()
            val playerFixture = bodyFixtureAt(player, HOLE_X + 3f, HOLE_Y)
            player.body.physics.velocity.set(5f * PPM, 0f)
            val other = nonPlayer()
            val otherFixture = bodyFixtureAt(other, HOLE_X + 3f, HOLE_Y)
            other.body.physics.velocity.set(5f * PPM, 0f)

            val ended = pull.invoke(playerFixture, FRAME, ProcessState.END)
            ended.forceX shouldBe 0f
            ended.forceY shouldBe 0f
            player.body.physics.velocity.x shouldBe 5f * PPM
            val ignored = pull.invoke(otherFixture, FRAME, ProcessState.CONTINUE)
            ignored.forceX shouldBe 0f
            ignored.forceY shouldBe 0f
            other.body.physics.velocity.x shouldBe 5f * PPM

            (pull.invoke(playerFixture, FRAME, ProcessState.CONTINUE).forceX < 0f) shouldBe true
        }

        it("pulls two players at once, each by his own distance and his own escape, as the force rule applies each") {
            val hole = openBlackHole()
            val force = fixture(hole, FixtureType.FORCE)
            val rule = ForceRule(receiverNeedsPushComponent = false)
            val first = registeredPlayer()
            val firstFixture = bodyFixtureAt(first, HOLE_X + 3f, HOLE_Y)
            val second = registeredPlayer()
            val secondFixture = bodyFixtureAt(second, HOLE_X, HOLE_Y - 4f)
            second.body.physics.velocity.set(0f, -5f * PPM)

            rule.onContinue(firstFixture, force, FRAME)
            rule.onContinue(secondFixture, force, FRAME)

            first.body.getCenter().x shouldBe ((HOLE_X + 3f) * PPM - pullStep(2.5f) plusOrMinus 0.001f)
            first.body.getCenter().y shouldBe (HOLE_Y * PPM plusOrMinus 0.001f)
            second.body.physics.velocity.y shouldBe (0f plusOrMinus 0.001f)
            second.body.getCenter().x shouldBe (HOLE_X * PPM plusOrMinus 0.001f)
            // The top of the second body is 3.25 tiles below the hole's center.
            second.body.getCenter().y shouldBe
                ((HOLE_Y - 4f) * PPM + 5f * PPM * FRAME + pullStep(3.25f) plusOrMinus 0.001f)

            repeat(MathUtils.round(2f / FRAME)) {
                rule.onContinue(firstFixture, force, FRAME)
                rule.onContinue(secondFixture, force, FRAME)
            }
            first.body.getCenter().dst(holeCenter()) shouldBe (0f plusOrMinus 0.01f * PPM)
            second.body.getCenter().dst(holeCenter()) shouldBe (0f plusOrMinus 0.01f * PPM)
        }

        it("is the only one that pulls a player when it is the nearest of two open black holes, in either order") {
            val near = openBlackHole()
            val far = spawnBlackHole(
                ConstKeys.ID to 10,
                ConstKeys.POSITION to Vector2((HOLE_X + 5f) * PPM, HOLE_Y * PPM)
            )
            runFor(Starkner.BLACKHOLE_FADE_DUR + FRAME)
            fixture(near, FixtureType.FORCE).isActive() shouldBe true
            fixture(far, FixtureType.FORCE).isActive() shouldBe true

            listOf(listOf(near, far), listOf(far, near)).forEach { holes ->
                val player = registeredPlayer()
                val bodyFixture = bodyFixtureAt(player, HOLE_X + 2f, HOLE_Y)
                holes.forEach { hole ->
                    VelocityAlterator.alterate(
                        player.body, pullOf(hole).invoke(bodyFixture, FRAME, ProcessState.CONTINUE)
                    )
                }
                // The near side of the body is 1.5 tiles from the near hole, and 2.5 from the far one.
                player.body.getCenter().x shouldBe ((HOLE_X + 2f) * PPM - pullStep(1.5f) plusOrMinus 0.001f)
            }
        }

        it("lets a player run out of two open black holes at once") {
            val near = openBlackHole()
            val far = spawnBlackHole(
                ConstKeys.ID to 10,
                ConstKeys.POSITION to Vector2((HOLE_X + 2f) * PPM, HOLE_Y * PPM)
            )
            runFor(Starkner.BLACKHOLE_FADE_DUR + FRAME)
            val player = registeredPlayer()
            val bodyFixture = bodyFixtureAt(player, HOLE_X - 1f, HOLE_Y)
            player.body.physics.velocity.x = -MegamanValues.RUN_MAX_SPEED * PPM

            repeat(60) {
                player.body.translate(player.body.physics.velocity.x * FRAME, 0f)
                VelocityAlterator.alterate(
                    player.body, pullOf(far).invoke(bodyFixture, FRAME, ProcessState.CONTINUE)
                )
                VelocityAlterator.alterate(
                    player.body, pullOf(near).invoke(bodyFixture, FRAME, ProcessState.CONTINUE)
                )
            }

            (player.body.getCenter().x <= (HOLE_X - 1f - Starkner.BLACKHOLE_ESCAPE_SPEED) * PPM + 0.5f) shouldBe true
        }

        it("takes over a player when a nearer black hole ends") {
            val near = spawnBlackHole()
            val far = spawnBlackHole(
                ConstKeys.ID to 10,
                ConstKeys.POSITION to Vector2((HOLE_X + 5f) * PPM, HOLE_Y * PPM),
                Starkner.BLACKHOLE_DURATION_KEY to 10f
            )
            runFor(Starkner.BLACKHOLE_FADE_DUR + FRAME)
            val player = registeredPlayer()
            val bodyFixture = bodyFixtureAt(player, HOLE_X + 2f, HOLE_Y)
            pullOf(far).invoke(bodyFixture, FRAME, ProcessState.CONTINUE).forceX shouldBe 0f

            runFor(Starkner.BLACKHOLE_DUR)

            near.existenceState.liveAfterUpdate shouldBe false
            (pullOf(far).invoke(bodyFixture, FRAME, ProcessState.CONTINUE).forceX > 0f) shouldBe true
        }

        it("stops the shared loop sound only when the last black hole ends") {
            val first = spawnBlackHole()
            val last = spawnBlackHole(
                ConstKeys.ID to 10,
                Starkner.BLACKHOLE_DURATION_KEY to 5f
            )
            val loop = SoundAsset.STARKNER_BLACKHOLE_LOOP_SOUND

            runFor(Starkner.BLACKHOLE_DUR + 0.1f)
            engine.update(0f)
            first.existenceState shouldBe EntityExistenceState.UNSPAWNED
            last.existenceState shouldBe EntityExistenceState.LIVE
            verify(exactly = 0) { services.audio.stopSound(loop) }

            runFor(2f)
            engine.update(0f)
            last.existenceState shouldBe EntityExistenceState.UNSPAWNED
            verify(exactly = 1) { services.audio.stopSound(loop) }
        }

        it("bends the look of each of two players in its pull by his own distance") {
            val hole = openBlackHole()
            val pull = pullOf(hole)
            val first = registeredPlayer()
            val firstFixture = bodyFixtureAt(first, HOLE_X + 3f, HOLE_Y)
            val firstLook = BlackHolePullLookComponent(first.body)
            first.addComponent(firstLook)
            val second = registeredPlayer()
            val secondFixture = bodyFixtureAt(second, HOLE_X, HOLE_Y - 4f)
            val secondLook = BlackHolePullLookComponent(second.body)
            second.addComponent(secondLook)

            repeat(10) { step ->
                first.body.beginStep(step)
                second.body.beginStep(step)
                pull.invoke(firstFixture, FRAME, ProcessState.CONTINUE)
                pull.invoke(secondFixture, FRAME, ProcessState.CONTINUE)
                firstLook.update(FRAME)
                secondLook.update(FRAME)
            }

            firstLook.strength shouldBe (starknerBlackHoleLookStrength(3f) plusOrMinus 0.001f)
            secondLook.strength shouldBe (starknerBlackHoleLookStrength(4f) plusOrMinus 0.001f)
        }

        it("bends a player shot that flies past toward it, and destroys the shot at the core") {
            spawnBlackHole()
            runFor(Starkner.BLACKHOLE_FADE_DUR + FRAME)
            val startY = (HOLE_Y + 1.5f) * PPM
            val bullet = MegaEntityFactory.fetch(Bullet::class)!!
            bullet.spawn(
                props(
                    ConstKeys.OWNER pairTo registeredPlayer(),
                    ConstKeys.POSITION pairTo Vector2((HOLE_X - 4f) * PPM, startY),
                    ConstKeys.TRAJECTORY pairTo Vector2(8f * PPM, 0f),
                    "${ConstKeys.SPAWN}_${ConstKeys.RESIDUAL}" pairTo false
                )
            ) shouldBe true
            engine.update(0f)

            var lowest = bullet.body.getCenter().y
            var steps = 0
            while (bullet.existenceState.liveAfterUpdate) {
                engine.update(FRAME)
                lowest = minOf(lowest, bullet.body.getCenter().y)
                (bullet.body.getCenter().x < (HOLE_X + 1f) * PPM) shouldBe true
                steps++
                (steps < 120) shouldBe true
            }

            (lowest < startY - 0.5f * PPM) shouldBe true
            (bullet.body.getCenter().dst(holeCenter()) <= Starkner.BLACKHOLE_CORE_RADIUS * PPM + 8f) shouldBe true
        }

        it("draws in and absorbs the red star's shards") {
            spawnBlackHole()
            runFor(Starkner.BLACKHOLE_FADE_DUR + FRAME)
            val shard = MegaEntityFactory.fetch(StarknerShard::class)!!
            shard.spawn(
                props(
                    ConstKeys.POSITION pairTo Vector2((HOLE_X + 2f) * PPM, HOLE_Y * PPM),
                    ConstKeys.TRAJECTORY pairTo Vector2()
                )
            ) shouldBe true
            engine.update(0f)

            runFor(1.5f)

            shard.existenceState.liveAfterUpdate shouldBe false
        }
    }
})
