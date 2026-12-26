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
import com.maverick.game.engine.common.interfaces.IDirectional
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.damage.IDamageableEntity
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.EntityExistenceState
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
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.enemies.Starkner.StarknerPhase
import com.megaman.maverick.game.entities.enemies.Starkner.StarknerState
import com.megaman.maverick.game.entities.enemies.starkner.starknerRicochetLaunch
import com.megaman.maverick.game.entities.hazards.StarknerGlitter
import com.megaman.maverick.game.entities.projectiles.Asteroid
import com.megaman.maverick.game.entities.projectiles.Bullet
import com.megaman.maverick.game.oneRegionAtlas
import com.megaman.maverick.game.players.MegaPlayers
import com.megaman.maverick.game.players.WorldGravity
import com.megaman.maverick.game.state.GameMode
import com.megaman.maverick.game.testServices
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.Receivers
import com.megaman.maverick.game.world.body.getCenter
import com.megaman.maverick.game.world.body.receiver
import com.megaman.maverick.game.world.collisions.MegaCollisionHandler
import com.megaman.maverick.game.world.contacts.MegaContactFilter
import com.megaman.maverick.game.world.contacts.megaContactRules
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import io.mockk.clearAllMocks
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlin.math.abs
import kotlin.math.sign

private const val FRAME = 1f / 60f
private const val PPM = ConstVals.PPM.toFloat()

class StarknerYellowMovesTest : DescribeSpec({

    lateinit var engine: GameEngine
    lateinit var services: MegaServices
    lateinit var playerBody: Body
    lateinit var camera: OrthographicCamera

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
            collisionHandler = MegaCollisionHandler { container },
            contactFilter = MegaContactFilter()
        )
        engine = GameEngine(Array<GameSystem>().apply {
            add(world)
            add(PointsSystem())
            add(UpdatablesSystem())
        })
        camera = OrthographicCamera().apply {
            viewportWidth = 400f * PPM
            viewportHeight = 400f * PPM
        }
        services = testServices(engine = engine, players = players, gameCamera = CameraView(camera))
        services.levelState.worldContainer = container
        val atlas = oneRegionAtlas()
        every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
        playerBody = Body(BodyType.ABSTRACT)
        playerBody.setSize(PPM, 1.5f * PPM)
        val target = mockk<IPlayer>(relaxed = true, moreInterfaces = arrayOf(IDirectional::class))
        every { (target as IDirectional).direction } returns Direction.UP
        every { target.getComponent(BodyComponent::class) } returns BodyComponent(playerBody)
        every { target.existenceState } returns EntityExistenceState.LIVE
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

    fun block(x: Float, y: Float, width: Float, height: Float) {
        Block(services).spawn(
            props(ConstKeys.BOUNDS pairTo GameRectangle(x * PPM, y * PPM, width * PPM, height * PPM))
        ) shouldBe true
    }

    fun room(width: Float, height: Float) {
        block(-1f, -1f, width + 2f, 1f)
        block(-1f, height, width + 2f, 1f)
        block(-1f, 0f, 1f, height)
        block(width, 0f, 1f, height)
    }

    fun spawn(moves: String, position: Vector2): Starkner {
        val starkner = Starkner(services)
        starkner.spawn(
            props(
                ConstKeys.ID pairTo 402,
                ConstKeys.POSITION pairTo position,
                ConstKeys.STATE pairTo StarknerState.YELLOW,
                ConstKeys.MOVES pairTo moves
            )
        ) shouldBe true
        engine.update(0f)
        return starkner
    }

    fun runUntil(starkner: Starkner, phase: StarknerPhase) {
        var steps = 0
        while (starkner.phase != phase) {
            engine.update(FRAME)
            steps++
            (steps < 2000) shouldBe true
        }
    }

    fun center(starkner: Starkner) = Vector2(starkner.body.getCenter())

    fun glitterCount() = MegaGameEntities.getOfTag(StarknerGlitter.TAG).size

    /** Shows a view of [width] x [height] tiles with its bottom left at (0, 0). */
    fun view(width: Float, height: Float) {
        camera.viewportWidth = width * PPM
        camera.viewportHeight = height * PPM
        camera.position.set(width * PPM / 2f, height * PPM / 2f, 0f)
    }

    /** The centers of the dash tell's dots that are drawn this frame, from the star outward. */
    fun dashTell(starkner: Starkner): List<Vector2> {
        val sprites = starkner.getComponent(SpritesComponent::class)!!
        sprites.preProcess(FRAME)
        return (0 until Starkner.DASH_TELL_DOTS)
            .map { sprites.sprites["dash_tell_$it"] }
            .filter { !it.hidden }
            .map { Vector2(it.x + it.width / 2f, it.y + it.height / 2f) }
    }

    describe("the ricochet") {
        it("launches 40 degrees off the horizontal, toward the player's side") {
            val from = Vector2(3f, 4f)
            val out = Vector2()
            listOf(
                Vector2(9f, 9f) to 40f,
                Vector2(-9f, 9f) to 140f,
                Vector2(-9f, -9f) to 220f,
                Vector2(9f, -9f) to 320f
            ).forEach { (target, degrees) ->
                starknerRicochetLaunch(
                    from = from,
                    target = target,
                    out = out
                )
                out.len() shouldBe (1f plusOrMinus 0.001f)
                out.angleDeg() shouldBe (degrees plusOrMinus 0.01f)
            }
        }

        it("shows its launch line only in the last 0.3 s of the wind-up, up to the camera edge") {
            view(12f, 8f)
            playerBody.setCenter(9f * PPM, 6f * PPM)
            val starkner = spawn(
                moves = "ricochet",
                position = Vector2(3f * PPM, 4f * PPM)
            )
            runUntil(starkner, StarknerPhase.TELEGRAPH)
            var steps = 0
            var tell = dashTell(starkner)
            while (tell.isEmpty()) {
                engine.update(FRAME)
                (steps++ < 100) shouldBe true
                tell = dashTell(starkner)
            }

            steps * FRAME shouldBe (Starkner.YELLOW_TELEGRAPH_DUR - Starkner.RICOCHET_TELL_TIME plusOrMinus 3f * FRAME)
            val spacing = Starkner.DASH_TELL_SPACING * 2f
            val direction = Vector2(1f, 0f).setAngleDeg(Starkner.RICOCHET_LAUNCH_DEGREES)
            (tell.size > 1) shouldBe true
            tell.forEach { dot ->
                abs(Vector2(dot).sub(center(starkner)).crs(direction)) shouldBe (0f plusOrMinus 2f)
                (dot.y <= 8f * PPM + 1f) shouldBe true
            }
            (tell.last().y + spacing * direction.y > 8f * PPM - 2f) shouldBe true

            runUntil(starkner, StarknerPhase.MOVE)
            repeat(10) {
                engine.update(FRAME)
                dashTell(starkner).size shouldBe 0
            }
        }

        it("flies through blocks, reflects only on the camera edges, stays in view, and brakes after 5 bounces") {
            val width = 12f
            val height = 8f
            camera.viewportWidth = width * PPM
            camera.viewportHeight = height * PPM
            camera.position.set(width * PPM / 2f, height * PPM / 2f, 0f)
            val wall = GameRectangle(5.5f * PPM, 0f, 1f * PPM, height * PPM)
            block(5.5f, 0f, 1f, height)
            playerBody.setCenter(9f * PPM, 1.5f * PPM)
            val starkner = spawn(
                moves = "ricochet",
                position = Vector2(3f * PPM, 6f * PPM)
            )
            runUntil(starkner, StarknerPhase.MOVE)
            val radius = 0.375f * PPM
            val frameStep = Starkner.RICOCHET_SPEED * PPM * FRAME
            var last = center(starkner)
            var lastStep: Vector2? = null
            var time = 0f
            val flipTimes = ArrayList<Float>()
            var maxGlitter = 0
            var crossedWall = false

            while (starkner.phase == StarknerPhase.MOVE) {
                engine.update(FRAME)
                time += FRAME
                val now = center(starkner)
                crossedWall = crossedWall || (last.x < wall.getX()) != (now.x < wall.getX())
                (now.x >= radius - frameStep && now.x <= width * PPM - radius + frameStep) shouldBe true
                (now.y >= radius - frameStep && now.y <= height * PPM - radius + frameStep) shouldBe true
                val step = Vector2(now).sub(last)
                val previous = lastStep
                if (previous != null) {
                    val flipsX = step.x != 0f && previous.x != 0f && sign(step.x) != sign(previous.x)
                    val flipsY = step.y != 0f && previous.y != 0f && sign(step.y) != sign(previous.y)
                    if (flipsX || flipsY) flipTimes.add(time)
                }
                if (step.len() > 0f) lastStep = step
                last = now
                maxGlitter = maxOf(maxGlitter, glitterCount())
            }

            crossedWall shouldBe true
            (flipTimes.size >= Starkner.RICOCHET_BOUNCES) shouldBe true
            val fifthBounce = flipTimes[Starkner.RICOCHET_BOUNCES - 1]
            (fifthBounce < Starkner.RICOCHET_MAX_TIME) shouldBe true
            time shouldBe ((fifthBounce + Starkner.RICOCHET_BRAKE_TIME) plusOrMinus 3f * FRAME)
            (maxGlitter > 0) shouldBe true
        }

        it("launches on the diagonal of its tell, also when the player crosses the star's height in the tell") {
            room(12f, 8f)
            playerBody.setCenter(9f * PPM, 4.5f * PPM)
            val starkner = spawn(
                moves = "ricochet",
                position = Vector2(3f * PPM, 4f * PPM)
            )
            runUntil(starkner, StarknerPhase.TELEGRAPH)
            val tellStart = Starkner.YELLOW_TELEGRAPH_DUR - Starkner.RICOCHET_TELL_TIME
            repeat(MathUtils.round(tellStart / FRAME) + 2) { engine.update(FRAME) }
            starkner.phase shouldBe StarknerPhase.TELEGRAPH

            playerBody.setCenter(9f * PPM, 1.5f * PPM)
            runUntil(starkner, StarknerPhase.MOVE)
            val start = center(starkner)
            engine.update(FRAME)
            val step = center(starkner).sub(start)

            (step.x > 0f) shouldBe true
            (step.y > 0f) shouldBe true
        }

        it("does not leave its tell to the black hole that reuses the pooled star") {
            room(12f, 8f)
            playerBody.setCenter(9f * PPM, 4.5f * PPM)
            val starkner = spawn(
                moves = "ricochet",
                position = Vector2(3f * PPM, 4f * PPM)
            )
            runUntil(starkner, StarknerPhase.TELEGRAPH)
            val sprites = starkner.getComponent(SpritesComponent::class)!!
            var steps = 0
            do {
                engine.update(FRAME)
                sprites.preProcess(FRAME)
                steps++
                (steps < 200) shouldBe true
            } while (sprites.sprites["dash_tell_0"].hidden)
            starkner.phase shouldBe StarknerPhase.TELEGRAPH
            starkner.destroy()
            engine.update(0f)

            starkner.spawn(
                props(
                    ConstKeys.ID pairTo 402,
                    ConstKeys.POSITION pairTo Vector2(3f * PPM, 4f * PPM),
                    ConstKeys.STATE pairTo StarknerState.BLACKHOLE
                )
            ) shouldBe true
            engine.update(0f)
            starkner.getComponent(SpritesComponent::class)!!.preProcess(FRAME)

            starkner.getComponent(SpritesComponent::class)!!.sprites["dash_tell_0"].hidden shouldBe true
        }
    }

    describe("the glitter") {
        it("is a damager that hangs for about 1 s, then is gone") {
            val glitter = MegaEntityFactory.fetch(StarknerGlitter::class)!!
            glitter.spawn(props(ConstKeys.POSITION pairTo Vector2(2f * PPM, 2f * PPM))) shouldBe true
            engine.update(0f)

            (glitter is IDamagerEntity) shouldBe true
            glitter.getDamageToMegaman() shouldBe StarknerGlitter.DAMAGE
            val damagers = Array<IFixture>()
            glitter.body.getFixtures(damagers, FixtureType.DAMAGER)
            damagers.size shouldBe 1

            repeat(MathUtils.round(0.95f / FRAME)) { engine.update(FRAME) }
            glitter.existenceState.liveNow shouldBe true

            repeat(MathUtils.round(0.1f / FRAME)) { engine.update(FRAME) }
            glitter.existenceState.liveNow shouldBe false
        }
    }

    describe("the twinkle") {
        val goneStart = Starkner.TWINKLE_SPARK_TIME
        val appearEnd = goneStart + Starkner.TWINKLE_SHRINK_TIME + Starkner.TWINKLE_GONE_TIME +
            Starkner.TWINKLE_APPEAR_TIME

        fun reappearSpot(starkner: Starkner): Vector2 {
            runUntil(starkner, StarknerPhase.MOVE)
            val vanish = center(starkner)
            var steps = 0
            while (center(starkner).epsilonEquals(vanish, 0.01f)) {
                engine.update(FRAME)
                steps++
                (steps * FRAME < appearEnd) shouldBe true
            }
            return center(starkner)
        }

        it("is neither damageable nor a damager while it is gone, and is both before and after") {
            room(12f, 8f)
            playerBody.setCenter(6f * PPM, 1.5f * PPM)
            val starkner = spawn(
                moves = "twinkle",
                position = Vector2(9f * PPM, 5f * PPM)
            )
            val bullet = Bullet(services)
            val damageable = mockk<IDamageableEntity>(relaxed = true)
            val sprites = starkner.getComponent(SpritesComponent::class)!!
            runUntil(starkner, StarknerPhase.MOVE)

            fun runFor(seconds: Float) = repeat(MathUtils.round(seconds / FRAME)) { engine.update(FRAME) }

            runFor(0.1f)
            starkner.canBeDamagedBy(bullet) shouldBe true
            starkner.canDamage(damageable) shouldBe true

            runFor(goneStart + Starkner.TWINKLE_SHRINK_TIME + Starkner.TWINKLE_GONE_TIME / 2f - 0.1f)
            starkner.canBeDamagedBy(bullet) shouldBe false
            starkner.canDamage(damageable) shouldBe false
            sprites.preProcess(FRAME)
            sprites.sprites[Starkner.TAG].hidden shouldBe true

            runFor(appearEnd - goneStart - Starkner.TWINKLE_SHRINK_TIME - Starkner.TWINKLE_GONE_TIME / 2f + 0.1f)
            starkner.canBeDamagedBy(bullet) shouldBe true
            starkner.canDamage(damageable) shouldBe true
        }

        it("reappears 2.5 tiles beside the player, on the side away from where it was") {
            room(12f, 8f)
            playerBody.setCenter(6f * PPM, 1.5f * PPM)
            val starkner = spawn(
                moves = "twinkle",
                position = Vector2(9f * PPM, 5f * PPM)
            )

            val spot = reappearSpot(starkner)

            spot.x shouldBe ((6f - Starkner.TWINKLE_SIDE_OFFSET) * PPM plusOrMinus 0.01f)
            spot.y shouldBe (1.5f * PPM plusOrMinus 0.01f)
        }

        it("reappears on the other side when a wall is in the way, never inside a block") {
            room(12f, 8f)
            playerBody.setCenter(1.5f * PPM, 1.5f * PPM)
            val starkner = spawn(
                moves = "twinkle",
                position = Vector2(8f * PPM, 5f * PPM)
            )

            val spot = reappearSpot(starkner)

            spot.x shouldBe ((1.5f + Starkner.TWINKLE_SIDE_OFFSET) * PPM plusOrMinus 0.01f)
            spot.y shouldBe (1.5f * PPM plusOrMinus 0.01f)
        }

        it("dashes through the player's spot after the hold") {
            room(16f, 8f)
            playerBody.setCenter(8f * PPM, 1.5f * PPM)
            val starkner = spawn(
                moves = "twinkle",
                position = Vector2(12f * PPM, 5f * PPM)
            )
            val spot = reappearSpot(starkner)
            var closest = Float.MAX_VALUE
            var last = spot

            while (starkner.phase == StarknerPhase.MOVE) {
                engine.update(FRAME)
                last = center(starkner)
                closest = minOf(closest, last.dst(playerBody.getCenter()))
            }

            (closest < 0.25f * PPM) shouldBe true
            (last.x > 8f * PPM + Starkner.TWINKLE_DASH_OVERSHOOT * PPM * 0.9f) shouldBe true
        }
    }

    describe("a move near the camera edge") {
        it("reappears in view in the twinkle, and ends the dash at the edge") {
            view(12f, 8f)
            playerBody.setCenter(1.5f * PPM, 1.5f * PPM)
            val starkner = spawn(
                moves = "twinkle",
                position = Vector2(8f * PPM, 5f * PPM)
            )
            runUntil(starkner, StarknerPhase.MOVE)
            val radius = starkner.body.getWidth() / 2f
            var last = center(starkner)
            var rightmostAfterJump = 0f
            while (starkner.phase == StarknerPhase.MOVE) {
                engine.update(FRAME)
                val now = center(starkner)
                (now.x >= radius - 0.01f) shouldBe true
                if (now.dst(last) > PPM) rightmostAfterJump = now.x
                last = now
            }

            rightmostAfterJump shouldBe ((1.5f + Starkner.TWINKLE_SIDE_OFFSET) * PPM plusOrMinus 0.01f)
            last.x shouldBe (radius plusOrMinus 0.01f)
        }

        it("keeps the star in the view in the homing, also when the player is out of it") {
            view(12f, 8f)
            playerBody.setCenter(16f * PPM, 4f * PPM)
            val starkner = spawn(
                moves = "homing",
                position = Vector2(6f * PPM, 4f * PPM)
            )
            runUntil(starkner, StarknerPhase.MOVE)
            val maxX = 12f * PPM - starkner.body.getWidth() / 2f
            var metEdge = false
            while (starkner.phase == StarknerPhase.MOVE) {
                engine.update(FRAME)
                val x = center(starkner).x
                (x <= maxX + 0.01f) shouldBe true
                metEdge = metEdge || x >= maxX - 0.01f
            }

            metEdge shouldBe true
        }
    }

    describe("the twinkle's tell") {
        it("runs through the player to the end of the dash, in the hold only") {
            playerBody.setCenter(6f * PPM, 1.5f * PPM)
            val starkner = spawn(
                moves = "twinkle",
                position = Vector2(9f * PPM, 5f * PPM)
            )
            runUntil(starkner, StarknerPhase.MOVE)
            val holdStart = Starkner.TWINKLE_SPARK_TIME + Starkner.TWINKLE_SHRINK_TIME +
                Starkner.TWINKLE_GONE_TIME + Starkner.TWINKLE_APPEAR_TIME
            var time = 0f
            var firstShown: Float? = null
            var lastShown = 0f
            while (starkner.phase == StarknerPhase.MOVE) {
                engine.update(FRAME)
                time += FRAME
                val tell = dashTell(starkner)
                if (tell.isEmpty()) continue
                if (firstShown == null) firstShown = time
                lastShown = time
                val start = center(starkner)
                tell.forEach { it.y shouldBe (start.y plusOrMinus 2f) }
                val length = (Starkner.TWINKLE_SIDE_OFFSET + Starkner.TWINKLE_DASH_OVERSHOOT) * PPM
                val end = tell.last().x - start.x
                (end <= length + 2f) shouldBe true
                (end > length - Starkner.DASH_TELL_SPACING * 2f - 2f) shouldBe true
            }

            firstShown!! shouldBe (holdStart plusOrMinus 5f * FRAME)
            (lastShown > holdStart + Starkner.TWINKLE_HOLD_TIME / 2f) shouldBe true
            (lastShown <= holdStart + Starkner.TWINKLE_HOLD_TIME + 5f * FRAME) shouldBe true
        }
    }

    describe("asteroids") {
        it("are smashed by a star they touch") {
            val starkner = spawn(
                moves = "homing",
                position = Vector2(5f * PPM, 5f * PPM)
            )
            val asteroid = mockk<Asteroid>(relaxed = true)
            every { asteroid.existenceState } returns EntityExistenceState.LIVE
            val asteroidFixture = Fixture(Body(BodyType.ABSTRACT), FixtureType.PROJECTILE)
            asteroidFixture.putProperty(ConstKeys.ENTITY, asteroid)
            val smasher = starkner.body.getFixtures(Array(), FixtureType.CONSUMER).first { consumer ->
                consumer.receiver(Receivers.FILTER)!!.invoke(asteroidFixture)
            }

            smasher.receiver(Receivers.CONSUMER)!!.invoke(ProcessState.BEGIN, asteroidFixture)

            verify(exactly = 1) { asteroid.explodeAndDie() }
        }

        it("do not hurt a star") {
            val starkner = spawn(
                moves = "homing",
                position = Vector2(5f * PPM, 5f * PPM)
            )
            runUntil(starkner, StarknerPhase.MOVE)
            val asteroid = mockk<Asteroid>(relaxed = true)
            every { asteroid.owner } returns null

            starkner.canBeDamagedBy(Bullet(services)) shouldBe true
            starkner.canBeDamagedBy(asteroid) shouldBe false
        }
    }

    describe("the homing") {
        it("flies straight through the blocks to a player inside a closed box") {
            block(6f, 7.5f, 4f, 0.5f)
            block(6f, 11f, 4f, 0.5f)
            block(6f, 8f, 0.5f, 3f)
            block(9.5f, 8f, 0.5f, 3f)
            playerBody.setCenter(8f * PPM, 8.75f * PPM)
            val starkner = spawn(
                moves = "homing",
                position = Vector2(8f * PPM, 3f * PPM)
            )
            runUntil(starkner, StarknerPhase.MOVE)
            var closest = Float.MAX_VALUE
            var steps = 0
            while (starkner.phase == StarknerPhase.MOVE) {
                engine.update(FRAME)
                closest = minOf(closest, center(starkner).dst(playerBody.getCenter()))
                steps++
                (steps < 2000) shouldBe true
            }

            (closest < 0.75f * PPM) shouldBe true
        }

        it("turns its heading no faster than the rate cap, overshoots a sidestep and curves back") {
            playerBody.setCenter(10f * PPM, 5f * PPM)
            val starkner = spawn(
                moves = "homing",
                position = Vector2(2f * PPM, 5f * PPM)
            )
            runUntil(starkner, StarknerPhase.MOVE)
            val maxTurn = Starkner.HOMING_TURN_DEGREES_PER_SEC * FRAME + 0.01f
            var last = center(starkner)
            var lastHeading: Float? = null
            var sidestepped = false
            var maxX = Float.MIN_VALUE
            var curvedBack = false

            while (starkner.phase == StarknerPhase.MOVE) {
                engine.update(FRAME)
                val now = center(starkner)
                val step = Vector2(now).sub(last)
                last = now
                if (step.len() < 0.01f) continue
                val heading = step.angleDeg()
                val previous = lastHeading
                if (previous != null) {
                    var turn = abs(heading - previous)
                    if (turn > 180f) turn = 360f - turn
                    (turn <= maxTurn) shouldBe true
                }
                lastHeading = heading
                if (!sidestepped && now.dst(playerBody.getCenter()) < 1.5f * PPM) {
                    playerBody.setCenter(10f * PPM, 2f * PPM)
                    sidestepped = true
                }
                if (sidestepped) {
                    maxX = maxOf(maxX, now.x)
                    if (step.x < 0f) curvedBack = true
                }
            }

            sidestepped shouldBe true
            (maxX > 10.5f * PPM) shouldBe true
            curvedBack shouldBe true
        }
    }
})
