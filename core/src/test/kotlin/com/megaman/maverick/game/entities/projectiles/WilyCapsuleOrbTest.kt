package com.megaman.maverick.game.entities.projectiles

import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.audio.AudioComponent
import com.maverick.game.engine.camera.CameraView
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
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
import com.megaman.maverick.game.TestAtlas
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.entities.blocks.WilyArenaPlatform
import com.megaman.maverick.game.entities.projectiles.WilyCapsuleOrb.WilyCapsuleOrbState
import com.megaman.maverick.game.players.MegaPlayers
import com.megaman.maverick.game.players.TestBodyPlayer
import com.megaman.maverick.game.players.WorldGravity
import com.megaman.maverick.game.state.GameMode
import com.megaman.maverick.game.testServices
import com.megaman.maverick.game.testTexture
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.setEntity
import com.megaman.maverick.game.world.collisions.MegaCollisionHandler
import com.megaman.maverick.game.world.contacts.MegaContactFilter
import com.megaman.maverick.game.world.contacts.megaContactRules
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.shouldBe
import io.mockk.clearAllMocks
import io.mockk.every
import io.mockk.mockk

private const val PPM = ConstVals.PPM.toFloat()
private const val STEP = 1f / 150f
private const val VIEW_SIZE = 64f
private const val PLAYER_X = 10f
private const val FLY_OUT_SPEED = 12f
private const val LAUNCH_SPEED = 8f
private const val PAUSE = 0.75f

class WilyCapsuleOrbTest : DescribeSpec({

    lateinit var engine: GameEngine
    lateinit var services: MegaServices
    lateinit var player: TestBodyPlayer

    fun step(cycles: Int = 1) = repeat(cycles) {
        engine.update(STEP)
        GameObjectPools.performNextReclaim()
    }

    fun steps(seconds: Float) = step(Math.ceil((seconds / STEP).toDouble()).toInt())

    fun live(entity: IGameEntity) = entity.existenceState.liveAfterUpdate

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
        val texture = testTexture()
        val strip = AtlasRegion(texture, 0, 0, 720, 80)
        val flightStrip = AtlasRegion(texture, 0, 0, 256, 64)
        val atlas = TestAtlas { if (it == "${WilyCapsuleOrb.TAG}/flight") flightStrip else strip }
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

    fun orb(
        x: Float,
        y: Float,
        targetX: Float = x,
        targetY: Float = y,
        delay: Float = PAUSE,
        bounds: GameRectangle = GameRectangle(
            x = -VIEW_SIZE * PPM,
            y = -VIEW_SIZE * PPM,
            width = 2f * VIEW_SIZE * PPM,
            height = 2f * VIEW_SIZE * PPM
        ),
        steers: Boolean = false
    ): WilyCapsuleOrb {
        val orb = MegaEntityFactory.fetch(WilyCapsuleOrb::class)!!
        orb.spawn(
            props(
                ConstKeys.POSITION pairTo Vector2(x * PPM, y * PPM),
                ConstKeys.CULL_OUT_OF_BOUNDS pairTo false,
                ConstKeys.TARGET pairTo Vector2(targetX * PPM, targetY * PPM),
                ConstKeys.SPEED pairTo FLY_OUT_SPEED * PPM,
                ConstKeys.DELAY pairTo delay,
                ConstKeys.PLAYER pairTo player,
                "${ConstKeys.LAUNCH}_${ConstKeys.SPEED}" pairTo LAUNCH_SPEED * PPM,
                ConstKeys.BOUNDS pairTo bounds,
                WilyCapsuleOrb.STEERS_AROUND_PLATFORMS pairTo steers
            )
        ) shouldBe true
        return orb
    }

    fun platform(x: Float, y: Float, width: Float, height: Float) {
        MegaEntityFactory.fetch(WilyArenaPlatform::class)!!.spawn(
            props(ConstKeys.BOUNDS pairTo GameRectangle(
                x = x * PPM,
                y = y * PPM,
                width = width * PPM,
                height = height * PPM
            ))
        ) shouldBe true
    }

    fun launched(orb: WilyCapsuleOrb): WilyCapsuleOrb {
        var time = 0f
        while (orb.orbState != WilyCapsuleOrbState.FLYING && time < 1f) {
            step()
            time += STEP
        }
        orb.orbState shouldBe WilyCapsuleOrbState.FLYING
        return orb
    }

    fun headingDeg(orb: WilyCapsuleOrb) = orb.body.physics.velocity.angleDeg()

    fun turnDeg(from: Float, to: Float): Float {
        val diff = Math.abs(to - from) % 360f
        return minOf(diff, 360f - diff)
    }

    fun aimOffDeg(orb: WilyCapsuleOrb): Float {
        val aim = player.body.getCenter(Vector2()).sub(orb.body.getCenter(Vector2()))
        return turnDeg(
            from = headingDeg(orb),
            to = aim.angleDeg()
        )
    }

    /** Steps until the orb explodes or [maxSeconds]; the largest heading change of one step, at constant speed. */
    fun flyUntilExploded(orb: WilyCapsuleOrb, maxSeconds: Float, onStep: () -> Unit = {}): Float {
        var maxTurn = 0f
        var time = 0f
        while (orb.orbState == WilyCapsuleOrbState.FLYING && time < maxSeconds) {
            val before = headingDeg(orb)
            step()
            time += STEP
            if (orb.orbState != WilyCapsuleOrbState.FLYING) break
            orb.body.physics.velocity.len() shouldBe (LAUNCH_SPEED * PPM plusOrMinus 0.01f)
            maxTurn = maxOf(maxTurn, turnDeg(
                from = before,
                to = headingDeg(orb)
            ))
            onStep()
        }
        return maxTurn
    }

    fun sounds(orb: WilyCapsuleOrb): List<Any> {
        val requests = orb.getComponent(AudioComponent::class)!!.playSoundRequests
        return List(requests.size) { requests[it].source }
    }

    fun fixturesActive(orb: WilyCapsuleOrb): Boolean {
        var active = false
        orb.body.forEachFixture { if (it.isActive()) active = true }
        return active
    }

    describe("the flight") {
        it("flies out to its pause point, pauses its delay, then launches at the player at the launch speed") {
            val orb = orb(
                x = 0f,
                y = 6f,
                targetX = 4f,
                targetY = 6f
            )
            var flyOutTime = 0f
            while (orb.orbState == WilyCapsuleOrbState.FLYING_OUT && flyOutTime < 2f) {
                step()
                flyOutTime += STEP
            }
            orb.orbState shouldBe WilyCapsuleOrbState.PAUSING
            flyOutTime shouldBe ((4f / FLY_OUT_SPEED) plusOrMinus 2f * STEP)
            orb.body.getCenter(Vector2()).x shouldBe (4f * PPM plusOrMinus 0.01f)
            orb.launchPending.shouldBeTrue()

            steps(PAUSE - 2f * STEP)
            orb.orbState shouldBe WilyCapsuleOrbState.PAUSING
            orb.body.physics.velocity.isZero.shouldBeTrue()

            steps(3f * STEP)
            orb.orbState shouldBe WilyCapsuleOrbState.FLYING
            orb.launchPending.shouldBeFalse()
            val velocity = orb.body.physics.velocity
            velocity.len() shouldBe (LAUNCH_SPEED * PPM plusOrMinus 0.01f)
            val aim = player.body.getCenter(Vector2()).sub(orb.body.getCenter(Vector2()))
            val angle = velocity.angleDeg(aim)
            minOf(angle, 360f - angle) shouldBe (0f plusOrMinus 2f)
            sounds(orb) shouldContain SoundAsset.CAPSULE_ORB_STRIKE_SOUND
        }

        for ((velocity, index) in listOf(
            Vector2(1f, 0f) to 0,
            Vector2(1f, -0.41f) to 1,
            Vector2(-1f, 1f) to 2,
            Vector2(0.41f, 1f) to 3,
            Vector2(0f, -1f) to 4,
            Vector2(-1f, 0.15f) to 0
        )) it("draws a velocity of $velocity with the strip of ${WilyCapsuleOrb.FLIGHT_ANGLES[index]} degrees") {
            WilyCapsuleOrb.flightAngleIndex(
                vx = velocity.x,
                vy = velocity.y
            ) shouldBe index
        }
    }

    describe("the steering of a phase 2 orb") {
        val maxTurnPerStep = WilyCapsuleOrb.STEER_TURN_RATE * STEP + 0.01f

        it("heads at the player on a clear line, turning at most the turn rate") {
            val orb = launched(orb(
                x = 0f,
                y = 0f,
                delay = 0f,
                steers = true
            ))
            player.body.setCenter(
                x = 6f * PPM,
                y = 6f * PPM
            )
            val before = player.getCurrentHealth()
            var aimedAt = false

            val maxTurn = flyUntilExploded(
                orb = orb,
                maxSeconds = 2f
            ) { if (aimOffDeg(orb) < 2f) aimedAt = true }

            maxTurn shouldBeLessThan maxTurnPerStep
            maxTurn shouldBeGreaterThan 0.5f * maxTurnPerStep
            aimedAt.shouldBeTrue()
            player.getCurrentHealth() shouldBe before - 3
        }

        it("turns away from a platform in the way, within the turn rate, and still reaches the player") {
            platform(
                x = 4f,
                y = -0.5f,
                width = 2f,
                height = 1f
            )
            step()
            player.body.setCenter(
                x = 16f * PPM,
                y = 0f
            )
            val before = player.getCurrentHealth()
            val orb = launched(orb(
                x = 0f,
                y = 0f,
                delay = 0f,
                steers = true
            ))
            var maxAimOff = 0f

            val maxTurn = flyUntilExploded(
                orb = orb,
                maxSeconds = 3f
            ) { maxAimOff = maxOf(maxAimOff, aimOffDeg(orb)) }

            maxTurn shouldBeLessThan maxTurnPerStep
            maxAimOff shouldBeGreaterThan 10f
            player.getCurrentHealth() shouldBe before - 3
        }

        it("still hits a platform that it cannot turn away from in time") {
            platform(
                x = 2f,
                y = -3f,
                width = 2f,
                height = 6f
            )
            step()
            val before = player.getCurrentHealth()
            val orb = launched(orb(
                x = 0f,
                y = 0f,
                delay = 0f,
                steers = true
            ))
            val launchHeading = headingDeg(orb)
            var turned = 0f

            flyUntilExploded(
                orb = orb,
                maxSeconds = 1f
            ) {
                turned = turnDeg(
                    from = launchHeading,
                    to = headingDeg(orb)
                )
            }

            orb.orbState shouldBe WilyCapsuleOrbState.EXPLODING
            orb.body.getCenter(Vector2()).x shouldBe (1.5f * PPM plusOrMinus 0.3f * PPM)
            turned shouldBeGreaterThan 5f
            player.getCurrentHealth() shouldBe before
        }

        it("explodes in mid-air at the end of its lifetime") {
            player.body.setCenter(
                x = 40f * PPM,
                y = 0f
            )
            val orb = launched(orb(
                x = 0f,
                y = 0f,
                delay = 0f,
                steers = true
            ))

            steps(WilyCapsuleOrb.STEER_LIFETIME - 3f * STEP)
            orb.orbState shouldBe WilyCapsuleOrbState.FLYING
            sounds(orb) shouldNotContain SoundAsset.CAPSULE_ORB_EXPLOSION_SOUND

            steps(5f * STEP)
            orb.orbState shouldBe WilyCapsuleOrbState.EXPLODING
            orb.body.getCenter(Vector2()).x shouldBe
                (LAUNCH_SPEED * WilyCapsuleOrb.STEER_LIFETIME * PPM plusOrMinus PPM)
            sounds(orb) shouldContain SoundAsset.CAPSULE_ORB_EXPLOSION_SOUND
        }

        it("does not steer or expire without the phase 2 flag (phase 3 orbs)") {
            platform(
                x = 4f,
                y = -0.5f,
                width = 2f,
                height = 1f
            )
            step()
            player.body.setCenter(
                x = 40f * PPM,
                y = 0f
            )
            val orb = launched(orb(
                x = 0f,
                y = 0f,
                delay = 0f
            ))

            val maxTurn = flyUntilExploded(
                orb = orb,
                maxSeconds = 1f
            )

            maxTurn shouldBe 0f
            orb.orbState shouldBe WilyCapsuleOrbState.EXPLODING
            orb.body.getCenter(Vector2()).x shouldBe (3.5f * PPM plusOrMinus 0.3f * PPM)

            player.body.setCenter(
                x = -40f * PPM,
                y = 0f
            )
            val farOrb = launched(orb(
                x = 0f,
                y = 2f,
                delay = 0f
            ))
            steps(WilyCapsuleOrb.STEER_LIFETIME + 0.2f)
            farOrb.orbState shouldBe WilyCapsuleOrbState.FLYING
        }

        it("counts a graze of the orb's body as blocked, not only a hit of its center line") {
            fun hits(y: Float, radius: Float) = WilyCapsuleOrb.sweptCircleHitsBox(
                ax = 0f,
                ay = y,
                bx = 10f,
                by = y,
                radius = radius,
                minX = 4f,
                minY = -0.5f,
                maxX = 6f,
                maxY = 0.5f
            )
            hits(
                y = 0.9f,
                radius = 0.5f
            ).shouldBeTrue()
            hits(
                y = 1.1f,
                radius = 0.5f
            ).shouldBeFalse()
            hits(
                y = 0.9f,
                radius = 0f
            ).shouldBeFalse()
        }
    }

    describe("the explosion") {
        it("follows a hit on the player: it hurts only for its first 0.2 s and plays 0.45 s") {
            val before = player.getCurrentHealth()
            val orb = orb(
                x = PLAYER_X,
                y = 0f
            )

            step()

            player.getCurrentHealth() shouldBe before - 3
            orb.orbState shouldBe WilyCapsuleOrbState.EXPLODING
            orb.body.getWidth() shouldBe (2f * PPM plusOrMinus 0.01f)
            sounds(orb) shouldContain SoundAsset.CAPSULE_ORB_EXPLOSION_SOUND

            steps(WilyCapsuleOrb.EXPLOSION_DAMAGE_DURATION - 3f * STEP)
            orb.hurts.shouldBeTrue()
            fixturesActive(orb).shouldBeTrue()

            steps(3f * STEP)
            orb.hurts.shouldBeFalse()
            // The body's pre-process sets the fixtures at the start of the next step
            step()
            fixturesActive(orb).shouldBeFalse()
            live(orb).shouldBeTrue()

            steps(WilyCapsuleOrb.EXPLOSION_DURATION - WilyCapsuleOrb.EXPLOSION_DAMAGE_DURATION - 4f * STEP)
            live(orb).shouldBeTrue()

            steps(4f * STEP)
            live(orb).shouldBeFalse()
        }

        it("follows a hit on a block") {
            Block(services).spawn(
                props(ConstKeys.BOUNDS pairTo GameRectangle(
                    x = 4f * PPM,
                    y = -4f * PPM,
                    width = 2f * PPM,
                    height = 8f * PPM
                ))
            ) shouldBe true
            step()
            val before = player.getCurrentHealth()
            val orb = orb(
                x = 0f,
                y = 0f,
                delay = 0f
            )

            steps(1f)

            orb.orbState shouldBe WilyCapsuleOrbState.EXPLODING
            orb.body.getCenter(Vector2()).x shouldBe (3.5f * PPM plusOrMinus 0.5f * PPM)
            player.getCurrentHealth() shouldBe before
        }

        it("follows the exit of a launched orb from its bounds, after it flew in from a pause point outside them") {
            val bounds = GameRectangle(
                x = -3f * PPM,
                y = -3f * PPM,
                width = 6f * PPM,
                height = 6f * PPM
            )
            val orb = orb(
                x = -2f,
                y = 0f,
                targetX = -6f,
                targetY = 0f,
                bounds = bounds
            )

            steps(4f / FLY_OUT_SPEED + 0.1f)
            orb.orbState shouldBe WilyCapsuleOrbState.PAUSING

            steps(PAUSE + 2f * STEP)
            orb.orbState shouldBe WilyCapsuleOrbState.FLYING
            sounds(orb) shouldNotContain SoundAsset.CAPSULE_ORB_EXPLOSION_SOUND

            steps(9f / LAUNCH_SPEED)
            orb.orbState shouldBe WilyCapsuleOrbState.EXPLODING
            orb.body.getCenter(Vector2()).x shouldBe (3f * PPM plusOrMinus LAUNCH_SPEED * PPM * 2f * STEP)
            sounds(orb) shouldContain SoundAsset.CAPSULE_ORB_EXPLOSION_SOUND
        }

        it("follows a pop, where the orb is") {
            val orb = orb(
                x = 0f,
                y = 6f,
                targetX = 4f,
                targetY = 6f
            )
            step()
            val center = orb.body.getCenter(Vector2())

            orb.pop()

            orb.orbState shouldBe WilyCapsuleOrbState.EXPLODING
            orb.launchPending.shouldBeFalse()
            orb.body.getCenter(Vector2()).x shouldBe (center.x plusOrMinus 0.01f)
            steps(0.5f)
            orb.body.getCenter(Vector2()).x shouldBe (center.x plusOrMinus 0.01f)
        }
    }
})
