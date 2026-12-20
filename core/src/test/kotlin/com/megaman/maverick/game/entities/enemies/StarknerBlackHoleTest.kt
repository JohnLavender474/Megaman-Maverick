package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.camera.CameraView
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.ProcessState
import com.maverick.game.engine.common.interfaces.IDirectional
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameCircle
import com.maverick.game.engine.entities.EntityExistenceState
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.locks.LocksComponent
import com.maverick.game.engine.players.IPlayer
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
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.enemies.Starkner.StarknerState
import com.megaman.maverick.game.entities.megaman.constants.MegamanValues
import com.megaman.maverick.game.entities.projectiles.Bullet
import com.megaman.maverick.game.entities.projectiles.StarknerShard
import com.megaman.maverick.game.locks.MegaLockGroup
import com.megaman.maverick.game.locks.MegaLockReason
import com.megaman.maverick.game.players.BlackHolePullLookComponent
import com.megaman.maverick.game.players.MegaPlayers
import com.megaman.maverick.game.players.WorldGravity
import com.megaman.maverick.game.players.registeredPlayer
import com.megaman.maverick.game.state.GameMode
import com.megaman.maverick.game.testServices
import com.megaman.maverick.game.utils.VelocityAlterator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.Receivers
import com.megaman.maverick.game.world.body.getCenter
import com.megaman.maverick.game.world.body.receiver
import com.megaman.maverick.game.world.collisions.MegaCollisionHandler
import com.megaman.maverick.game.world.contacts.MegaContactFilter
import com.megaman.maverick.game.world.contacts.megaContactRules
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import io.mockk.clearAllMocks
import io.mockk.every
import io.mockk.mockk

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
        val atlas = mockk<TextureAtlas>()
        every { atlas.findRegion(any()) } returns AtlasRegion(mockk<Texture>(relaxed = true), 0, 0, 64, 64)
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

    /** Moves a player body for [seconds] at [runSpeed] tiles/s away from the hole, under the hole's pull. */
    fun distanceAfter(hole: Starkner, startTiles: Float, runSpeed: Float, seconds: Float): Float {
        val player = registeredPlayer()
        player.body.setSize(PPM, 1.5f * PPM)
        player.body.setCenter((HOLE_X + startTiles) * PPM, HOLE_Y * PPM)
        val bodyFixture = Fixture(player.body, FixtureType.BODY)
        bodyFixture.putProperty(ConstKeys.ENTITY, player)
        val pull = fixture(hole, FixtureType.FORCE).receiver(Receivers.VELOCITY_ALTERATION)!!
        repeat(MathUtils.round(seconds / FRAME)) {
            player.body.translate(runSpeed * PPM * FRAME, 0f)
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

        it("pulls only while fully open, and never hurts on contact") {
            val hole = spawnBlackHole()
            runFor(0.1f)
            fixture(hole, FixtureType.FORCE).isActive() shouldBe false
            fixture(hole, FixtureType.DAMAGER).isActive() shouldBe false

            runFor(Starkner.BLACKHOLE_FADE_DUR)
            val pull = fixture(hole, FixtureType.FORCE)
            pull.isActive() shouldBe true
            (pull.getShape() as GameCircle).getRadius() shouldBe Starkner.BLACKHOLE_PULL_RANGE * PPM
            fixture(hole, FixtureType.DAMAGER).isActive() shouldBe false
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

        it("lets a player who runs away near the ring gain distance, and pulls in one who runs from 3 tiles") {
            val hole = spawnBlackHole()
            runFor(Starkner.BLACKHOLE_FADE_DUR + FRAME)
            val runSpeed = MegamanValues.RUN_MAX_SPEED * MegamanValues.RUN_1_SCALAR *
                MegamanValues.MOON_RUN_MAX_SPEED_SCALAR

            (distanceAfter(hole, 5f, runSpeed, 1f) > 5.5f) shouldBe true
            (distanceAfter(hole, 3f, runSpeed, 1f) < 3f) shouldBe true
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

        it("holds a player whose center reaches the core, with no control, and lets go when it closes") {
            val hole = spawnBlackHole()
            runFor(Starkner.BLACKHOLE_FADE_DUR + FRAME)
            val player = registeredPlayer()
            player.existenceState = EntityExistenceState.LIVE
            player.addComponent(LocksComponent(MegaLockGroup.entries.size))
            player.body.setSize(PPM, 1.5f * PPM)
            player.body.setCenter((HOLE_X + 0.5f) * PPM, HOLE_Y * PPM)
            val bodyFixture = Fixture(player.body, FixtureType.BODY)
            bodyFixture.putProperty(ConstKeys.ENTITY, player)
            val pull = fixture(hole, FixtureType.FORCE).receiver(Receivers.VELOCITY_ALTERATION)!!
            pull.invoke(bodyFixture, FRAME, ProcessState.CONTINUE)
            val locks = player.getComponent(LocksComponent::class)!!

            runFor(0.5f)
            locks.getLockGroup(MegaLockGroup.MOVEMENT).isLockedBy(MegaLockReason.BLACK_HOLE) shouldBe true
            locks.getLockGroup(MegaLockGroup.BEHAVIORS).isLockedBy(MegaLockReason.BLACK_HOLE) shouldBe true
            player.body.getCenter().dst(holeCenter()) shouldBe (0f plusOrMinus 0.01f)
            player.body.physics.gravityOn shouldBe false

            runFor(Starkner.BLACKHOLE_DUR)
            locks.getLockGroup(MegaLockGroup.MOVEMENT).isLocked() shouldBe false
            locks.getLockGroup(MegaLockGroup.BEHAVIORS).isLocked() shouldBe false
            player.body.physics.gravityOn shouldBe true
        }

        it("bends the look of a player in its pull by distance, and lets it ease back once the pull ends") {
            starknerBlackHoleLookStrength(0f) shouldBe 1f
            starknerBlackHoleLookStrength(Starkner.BLACKHOLE_PULL_RANGE / 2f) shouldBe 0.5f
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
            look.strength shouldBe (0.5f plusOrMinus 0.01f)
            repeat(30) { step ->
                player.body.beginStep(100 + step)
                pull.invoke(bodyFixture, FRAME, ProcessState.END)
                look.update(FRAME)
            }
            look.strength shouldBe 0f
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
