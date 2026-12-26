package com.megaman.maverick.game.entities.special

import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.camera.CameraView
import com.maverick.game.engine.behaviors.BehaviorsComponent
import com.maverick.game.engine.behaviors.BehaviorsSystem
import com.maverick.game.engine.behaviors.FunctionalBehaviorImpl
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.components.require
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.isBehaviorActive
import com.maverick.game.engine.locks.LocksComponent
import com.maverick.game.engine.locks.isLocked
import com.maverick.game.engine.locks.lock
import com.maverick.game.engine.locks.unlock
import com.maverick.game.engine.players.IPlayer
import com.maverick.game.engine.players.PlayerSlot
import com.maverick.game.engine.screens.levels.tiledmap.TiledMapLoadResult
import com.maverick.game.engine.systems.GameSystem
import com.maverick.game.engine.updatables.UpdatablesSystem
import com.maverick.game.engine.world.WorldSystem
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.contacts.ContactRuleDispatcher
import com.maverick.game.engine.world.container.SimpleGridWorldContainer
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.behaviors.BehaviorType
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.entities.contracts.AbstractProjectile
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.state.PlayPhase
import com.megaman.maverick.game.entities.state.PlayPhaseComponent
import com.megaman.maverick.game.locks.MegaLockGroup
import com.megaman.maverick.game.locks.MegaLockReason
import com.megaman.maverick.game.locks.behaviorsLockHook
import com.megaman.maverick.game.players.MegaPlayers
import com.megaman.maverick.game.players.WorldGravity
import com.megaman.maverick.game.state.GameMode
import com.megaman.maverick.game.state.Performance
import com.megaman.maverick.game.testServices
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.weather.tiledMap
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.BodyFixtureDef
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.setBodySense
import com.megaman.maverick.game.world.collisions.MegaCollisionHandler
import com.megaman.maverick.game.world.contacts.MegaContactFilter
import com.megaman.maverick.game.world.contacts.megaContactRules
import com.megaman.maverick.game.world.push.PushComponent
import com.megaman.maverick.game.world.push.PushKind
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.floats.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs

private const val PPM = ConstVals.PPM.toFloat()
private val STEP = Performance.MEDIUM.fixedStep
private const val ZONE_ID = 61
private const val GUST_START = 4.5f
private const val GUST_END = 7f
private const val LONG_GUST = 1000f

private const val SLIDE = "slide"

private class TornadoTestPlayer(services: MegaServices) : MegaGameEntity(services), IBodyEntity, IPlayer {

    var slideEnds = 0
    val slide = FunctionalBehaviorImpl(evaluate = { true }, end = { slideEnds++ })
    var dashHeld = false

    override fun init(vararg params: Any) {
        super.init()
        val body = Body(BodyType.DYNAMIC)
        body.setSize(PPM, 1.5f * PPM)
        addComponent(BodyComponentCreator.create(this, body, doUpdate = { true }))
        addComponent(BehaviorsComponent().apply {
            addBehavior(SLIDE, slide)
            addBehavior(
                key = BehaviorType.AIR_DASHING,
                behavior = FunctionalBehaviorImpl(
                    evaluate = { dashHeld },
                    act = {
                        body.physics.gravityOn = false
                        body.physics.velocity.set(10f * PPM, 0f)
                    },
                    end = { body.physics.gravityOn = true }
                )
            )
        })
        addComponent(LocksComponent(MegaLockGroup.entries.size, behaviorsLockHook(this)))
        addComponent(PlayPhaseComponent(PlayPhase.IN_PLAY))
    }

    override fun onSpawn(spawnProps: Properties) {
        super.onSpawn(spawnProps)
        val center = spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
        body.setCenter(center.x, center.y)
    }

    override fun getType() = EntityType.SPECIAL
}

private class TornadoTestDrifter(services: MegaServices) : MegaGameEntity(services), IBodyEntity {

    override fun init(vararg params: Any) {
        super.init()
        val body = Body(BodyType.DYNAMIC)
        body.setSize(PPM)
        addComponent(BodyComponentCreator.create(this, body, BodyFixtureDef.of(FixtureType.BODY), doUpdate = { true }))
        addComponent(PushComponent(body, objectMapOf(PushKind.STORM pairTo 1f)))
    }

    override fun onSpawn(spawnProps: Properties) {
        super.onSpawn(spawnProps)
        val center = spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
        body.setCenter(center.x, center.y)
        body.setBodySense(BodySense.FEET_ON_GROUND, true)
    }

    override fun getType() = EntityType.SPECIAL
}

private class TornadoTestShot(services: MegaServices) : AbstractProjectile(services) {

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(0.5f * PPM)
        return BodyComponentCreator.create(this, body)
    }

    override fun defineSpritesComponent() = SpritesComponent()

    override fun onSpawn(spawnProps: Properties) {
        super.onSpawn(spawnProps)
        val center = spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
        body.setCenter(center.x, center.y)
    }
}

class SandTornadoTest : DescribeSpec({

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
            collisionHandler = MegaCollisionHandler(),
            contactFilter = MegaContactFilter()
        )
        engine = GameEngine(Array<GameSystem>().apply {
            add(BehaviorsSystem())
            add(worldSystem)
            add(UpdatablesSystem())
        })
        camera = OrthographicCamera()
        services = testServices(engine = engine, players = players, gravity = gravity, gameCamera = CameraView(camera))
        stubStormAtlas(services)
        services.levelState.tiledMapLoadResult = TiledMapLoadResult(tiledMap(), ObjectMap(), 60, 14, 32, 32)
    }

    afterEach {
        engine.reset()
    }

    fun frame() {
        engine.update(STEP)
        services.events.run()
        GameObjectPools.performNextReclaim()
    }

    fun step(seconds: Float) = repeat(Math.round(seconds / STEP)) { frame() }

    fun stormRef() = RectangleMapObject(0f, 0f, 20f * PPM, 14f * PPM).apply {
        name = SandstormZone.TAG
        properties.put(ConstKeys.ID, ZONE_ID)
    }

    /** A zone that has spawned and woken in its room, at [offset] in its cycle. */
    fun spawnZone(offset: Float, vararg extra: Pair<String, Any>): SandstormZone {
        val zone = SandstormZone(services)
        val spawnProps = props(
            ConstKeys.ID pairTo ZONE_ID,
            ConstKeys.BOUNDS pairTo GameRectangle(0f, 0f, 20f * PPM, 14f * PPM),
            ConstKeys.PHASE pairTo offset
        ).asStormZone()
        extra.forEach { (key, value) -> spawnProps.put(key, value) }
        zone.spawn(spawnProps) shouldBe true
        engine.update(0f)
        wakeStormZones(services)
        return zone
    }

    /** A zone in a gust that outlasts the test, with no push: a gust tornado spawned in it is active at once. */
    fun stillGust() = spawnZone(offset = GUST_START + 0.5f, ConstKeys.GUST to LONG_GUST, ConstKeys.PUSH to 0f)

    fun spawnTornado(
        mode: String,
        x: Float = 10f,
        height: Float = 6f,
        withStorm: Boolean = true,
        onFloor: Boolean = true,
        extra: kotlin.Array<Pair<String, Any>> = emptyArray()
    ): SandTornado {
        if (onFloor) Block(services).spawn(props(ConstKeys.BOUNDS pairTo GameRectangle(x * PPM, 0f, 2f * PPM, PPM)))
        val tornado = SandTornado(services)
        val spawnProps = props(
            ConstKeys.BOUNDS pairTo GameRectangle(x * PPM, PPM, 2f * PPM, height * PPM),
            ConstKeys.MODE pairTo mode
        )
        if (withStorm) spawnProps.put(ConstKeys.STORM, stormRef())
        extra.forEach { (key, value) -> spawnProps.put(key, value) }
        tornado.spawn(spawnProps) shouldBe true
        return tornado
    }

    fun spawnPlayer(slot: Int, x: Float, y: Float): TornadoTestPlayer {
        val player = TornadoTestPlayer(services)
        players.register(PlayerSlot(slot), player)
        player.spawn(props(ConstKeys.POSITION pairTo Vector2(x * PPM, y * PPM))) shouldBe true
        return player
    }

    fun probe(x: Float = 11f, y: Float = 3f) = Body(BodyType.ABSTRACT).apply {
        setSize(PPM)
        setCenter(x * PPM, y * PPM)
    }

    fun SandTornado.isActive() = holdsBody(probe())

    fun SandTornado.columnX(): Float {
        val shapes = getComponent(DrawableShapesComponent::class)!!.debugShapeSuppliers
        return (shapes[0]() as GameRectangle).getX() / PPM
    }

    fun TornadoTestPlayer.riding() = isLocked(MegaLockGroup.MOVEMENT)

    fun TornadoTestPlayer.frameUntilFreed(maxSeconds: Float) {
        var frames = 0
        while (riding() && frames < Math.round(maxSeconds / STEP)) {
            frame()
            frames++
        }
        riding() shouldBe false
    }

    describe("the active state of each mode") {

        it("is active in the gust with mode gust and collapses 0.3 s after it") {
            spawnZone(offset = GUST_START - 0.2f)
            val tornado = spawnTornado(ConstKeys.GUST)
            frame()
            tornado.isActive() shouldBe false

            step(0.3f)
            tornado.isActive() shouldBe true

            step(GUST_END - GUST_START - 0.1f + 0.2f)
            withClue("0.2 s after the gust") { tornado.isActive() shouldBe true }

            step(0.2f)
            withClue("0.4 s after the gust") { tornado.isActive() shouldBe false }
        }

        it("is active from the gust start with mode storm, and gone once the dust has cleared") {
            spawnZone(offset = GUST_START - 0.2f)
            val tornado = spawnTornado(ConstKeys.STORM)
            frame()
            tornado.isActive() shouldBe false

            step(0.3f)
            tornado.isActive() shouldBe true

            step(GUST_END - GUST_START - 0.2f)
            withClue("0.1 s before the gust end") { tornado.isActive() shouldBe true }

            step(0.1f + 2f)
            withClue("2 s after the gust, past the dust tail and the collapse") { tornado.isActive() shouldBe false }
        }

        it("learns the phase of a zone that spawned before it, with no rise") {
            spawnZone(offset = GUST_START + 0.5f)
            step(0.5f)
            val gust = spawnTornado(ConstKeys.GUST)
            val storm = spawnTornado(ConstKeys.STORM, x = 4f)
            frame()

            gust.isActive() shouldBe true
            storm.holdsBody(probe(x = 5f)) shouldBe true
            gust.look.stage shouldBe SandTornadoLookStage.LOOP
            gust.look.tiles shouldBe 6
        }

        it("learns the calm of a zone that spawned before it, with no collapse") {
            spawnZone(offset = 1f)
            val tornado = spawnTornado(ConstKeys.GUST)
            frame()

            tornado.isActive() shouldBe false
            tornado.look.stage shouldBe SandTornadoLookStage.HIDDEN
        }

        it("learns the phase of a zone that spawns after it") {
            val gust = spawnTornado(ConstKeys.GUST)
            val storm = spawnTornado(ConstKeys.STORM, x = 4f)
            step(0.5f)
            gust.isActive() shouldBe false
            storm.holdsBody(probe(x = 5f)) shouldBe false

            spawnZone(offset = GUST_START + 0.5f)
            frame()

            gust.isActive() shouldBe true
            storm.holdsBody(probe(x = 5f)) shouldBe true
        }

        it("learns the phase of a zone that spawns in the same update, in either order") {
            spawnZone(offset = GUST_START + 0.5f)
            val afterZone = spawnTornado(ConstKeys.GUST)
            frame()
            afterZone.isActive() shouldBe true

            engine.reset()
            val beforeZone = spawnTornado(ConstKeys.GUST)
            spawnZone(offset = GUST_START + 0.5f)
            frame()
            beforeZone.isActive() shouldBe true
        }

        it("ignores the phase of another zone") {
            spawnZone(offset = GUST_START + 0.5f, ConstKeys.ID to ZONE_ID + 1)
            val tornado = spawnTornado(ConstKeys.GUST)
            step(0.5f)
            tornado.isActive() shouldBe false
        }

        for (mode in listOf("sometimes", ConstKeys.ALWAYS, ConstKeys.CALM)) {
            it("throws for mode $mode: only gust and storm are modes") {
                val tornado = spawnTornado(mode)
                shouldThrow<IllegalArgumentException> { frame() }
                MegaGameEntities.remove(tornado)
            }
        }

        it("throws with no storm") {
            val tornado = spawnTornado(ConstKeys.GUST, withStorm = false)
            shouldThrow<IllegalArgumentException> { frame() }
            MegaGameEntities.remove(tornado)
        }
    }

    describe("a player in the column") {

        it("rides up at the lift speed with gravity off and the moves locked, eased to the center") {
            stillGust()
            spawnTornado(ConstKeys.GUST)
            val player = spawnPlayer(0, x = 10.5f, y = 2f)
            frame()

            player.riding() shouldBe true
            player.isLocked(MegaLockGroup.BEHAVIORS) shouldBe true
            player.require(LocksComponent::class).getLockGroup(MegaLockGroup.MOVEMENT)
                .isLockedBy(MegaLockReason.SAND_TORNADO) shouldBe true
            player.body.physics.gravityOn shouldBe false
            player.body.physics.velocity.y shouldBe (10f * PPM plusOrMinus 0.01f)
            player.body.physics.velocity.x shouldBeGreaterThan 0f

            step(0.3f)
            player.body.getCenter(Vector2()).x / PPM shouldBe (11f plusOrMinus 0.1f)
        }

        it("ends a running behavior of the player at the catch, so the behavior is not active during the ride") {
            stillGust()
            spawnTornado(ConstKeys.GUST)
            val player = spawnPlayer(0, x = 10.5f, y = 2f)
            player.slide.update(STEP)
            player.isBehaviorActive(SLIDE) shouldBe true

            frame()

            player.riding() shouldBe true
            player.isBehaviorActive(SLIDE) shouldBe false
            player.slideEnds shouldBe 1
        }

        it("catches slow and fast falls at the top, sinks, then rises before flinging") {
            for ((slot, fallSpeed) in listOf(0.1f, 30f).withIndex()) {
                engine.reset()
                stillGust()
                spawnTornado(ConstKeys.GUST, height = 2f, extra = arrayOf("throw_y" to 4f))
                val player = spawnPlayer(slot, x = 11f, y = 2.95f)
                player.body.physics.velocity.y = -fallSpeed * PPM
                frame()
                player.riding() shouldBe true
                player.isLocked(MegaLockGroup.MOVEMENT) shouldBe true
                var lowest = player.body.getCenter(Vector2()).y / PPM
                var turned = false
                repeat(Math.round(1.5f / STEP)) {
                    if (player.riding()) {
                        frame()
                        val y = player.body.getCenter(Vector2()).y / PPM
                        lowest = minOf(lowest, y)
                        if (player.body.physics.velocity.y > 0f && player.riding()) turned = true
                        if (!turned) player.riding() shouldBe true
                    }
                }
                lowest shouldBeLessThan 2.1f
                lowest shouldBeGreaterThan 1f
                turned shouldBe true
                player.riding() shouldBe false
                player.body.physics.velocity.y shouldBeGreaterThan 0f
            }
        }

        it("adds 4 tiles/s to throw_y at the top 0.5 tile and frees the rider") {
            stillGust()
            spawnTornado(ConstKeys.GUST, extra = arrayOf("throw_y" to 4f))
            val player = spawnPlayer(0, x = 11f, y = 2f)
            frame()
            player.riding() shouldBe true

            player.frameUntilFreed(2f)

            player.isLocked(MegaLockGroup.BEHAVIORS) shouldBe false
            player.body.physics.gravityOn shouldBe true
            player.body.physics.velocity.x shouldBe (0f plusOrMinus 0.01f)
            player.body.physics.velocity.y shouldBe (8f * PPM plusOrMinus 0.01f)
            val centerY = player.body.getCenter(Vector2()).y / PPM
            centerY shouldBeGreaterThanOrEqual 6.5f
            centerY shouldBeLessThan 7f
        }

        it("reverses a top-entry fall when solid footing blocks the descent") {
            stillGust()
            spawnTornado(ConstKeys.GUST, extra = arrayOf("throw_y" to 4f))
            val player = spawnPlayer(0, x = 11f, y = 6.9f)
            player.body.physics.velocity.y = -2f * PPM
            frame()
            player.riding() shouldBe true

            player.body.physics.velocity.y = 0f
            player.body.setBodySense(BodySense.FEET_ON_GROUND, true)
            frame()

            player.riding() shouldBe true
            player.body.physics.velocity.y shouldBeGreaterThan 0f
            player.frameUntilFreed(0.2f)
            player.body.physics.velocity.y shouldBe (8f * PPM plusOrMinus 0.01f)
        }

        it("is flung with throw_y and freed when its head hits a block during the ride") {
            stillGust()
            spawnTornado(ConstKeys.GUST, extra = arrayOf("throw_y" to 4f))
            val player = spawnPlayer(0, x = 11f, y = 2f)
            frame()
            player.riding() shouldBe true

            player.body.setBodySense(BodySense.HEAD_TOUCHING_BLOCK, true)
            frame()

            player.riding() shouldBe false
            player.isLocked(MegaLockGroup.BEHAVIORS) shouldBe false
            player.body.physics.gravityOn shouldBe true
            player.body.physics.velocity.y shouldBe (4f * PPM plusOrMinus 0.01f)
            player.body.getCenter(Vector2()).y / PPM shouldBeLessThan 3f

            step(0.45f)
            withClue("inside the regrab delay") { player.riding() shouldBe false }
        }

        it("preserves existing horizontal velocity and friction on release") {
            stillGust()
            spawnTornado(ConstKeys.GUST, extra = arrayOf("throw_y" to 22f))
            val player = spawnPlayer(0, x = 11f, y = 6.4f)
            frame()
            player.riding() shouldBe true
            player.body.setCenter(11f * PPM, 6.6f * PPM)
            player.body.physics.velocity.x = 3f * PPM
            val initialX = player.body.physics.velocity.x

            // Tornado release runs after the physics step, which can apply ordinary friction.
            frame()

            player.riding() shouldBe false
            player.body.physics.velocity.x shouldBeGreaterThan 0f
            player.body.physics.velocity.x shouldBeLessThanOrEqual initialX
            player.body.physics.velocity.y shouldBe (26f * PPM plusOrMinus 0.01f)
            player.body.physics.applyFrictionX shouldBe true
        }

        it("is flung upward at 22 to 30 tiles/s at the top with no throw property") {
            stillGust()
            spawnTornado(ConstKeys.GUST)
            val player = spawnPlayer(0, x = 11f, y = 6.4f)
            frame()
            player.riding() shouldBe true
            player.frameUntilFreed(0.1f)

            val velocity = player.body.physics.velocity
            velocity.x shouldBe (0f plusOrMinus 0.01f)
            (velocity.y / PPM) shouldBeGreaterThanOrEqual 22f
            (velocity.y / PPM) shouldBeLessThanOrEqual 30f
            player.body.physics.applyFrictionX shouldBe true
        }

        it("lets a rider air dash out and delays recapture after the dash ends") {
            stillGust()
            spawnTornado(ConstKeys.GUST)
            val player = spawnPlayer(0, x = 11f, y = 2f)
            frame()
            player.riding() shouldBe true
            player.lock(
                group = MegaLockGroup.BEHAVIORS,
                reason = MegaLockReason.CAMERA_ROTATION
            )
            player.dashHeld = true
            frame()
            player.riding() shouldBe true
            player.unlock(
                group = MegaLockGroup.BEHAVIORS,
                reason = MegaLockReason.CAMERA_ROTATION
            )
            player.dashHeld = false
            frame()

            player.dashHeld = true
            frame()
            player.riding() shouldBe false
            player.isLocked(MegaLockGroup.BEHAVIORS) shouldBe false
            player.isBehaviorActive(BehaviorType.AIR_DASHING) shouldBe true
            player.body.physics.gravityOn shouldBe false
            player.body.physics.velocity.x / PPM shouldBeGreaterThan 9f
            player.body.physics.velocity.y shouldBe 0f
            step(0.15f)
            player.body.getCenter(Vector2()).x / PPM shouldBeGreaterThan 12f

            player.dashHeld = false
            player.body.setCenter(11f * PPM, 2f * PPM)
            frame()
            player.body.physics.gravityOn shouldBe true
            player.riding() shouldBe false
            step(0.5f)
            player.body.setCenter(11f * PPM, 2f * PPM)
            player.body.physics.velocity.setZero()
            frame()
            player.riding() shouldBe true
        }

        it("is not caught again by the same tornado for 0.5 s after a fling") {
            stillGust()
            spawnTornado(ConstKeys.GUST)
            val player = spawnPlayer(0, x = 11f, y = 6.4f)
            frame()
            player.frameUntilFreed(0.1f)

            fun holdInColumn() {
                player.body.setCenter(11f * PPM, 2f * PPM)
                player.body.physics.velocity.setZero()
            }

            repeat(Math.round(0.45f / STEP)) {
                holdInColumn()
                frame()
                withClue("inside the cooldown") { player.riding() shouldBe false }
            }
            step(0.2f)
            holdInColumn()
            frame()
            player.riding() shouldBe true
        }

        it("carries each player on its own in co-op") {
            stillGust()
            spawnTornado(ConstKeys.GUST, height = 12f)
            val first = spawnPlayer(0, x = 11f, y = 2f)
            val second = spawnPlayer(1, x = 11f, y = 9f)
            frame()
            first.riding() shouldBe true
            second.riding() shouldBe true

            step(0.4f)
            second.riding() shouldBe false
            first.riding() shouldBe true
        }

        it("flings a rider when the column collapses") {
            spawnZone(offset = GUST_END - 0.2f)
            spawnTornado(ConstKeys.GUST, height = 13f, extra = arrayOf("throw_y" to 6f))
            val player = spawnPlayer(0, x = 11f, y = 2f)
            frame()
            player.riding() shouldBe true

            step(0.4f)
            player.riding() shouldBe true
            player.frameUntilFreed(0.2f)
            player.body.physics.velocity.x shouldBe (0f plusOrMinus 0.01f)
            player.body.physics.velocity.y shouldBe (6f * PPM plusOrMinus 0.01f)
            player.body.physics.gravityOn shouldBe true
        }

        it("does not catch a player while the column collapses") {
            spawnZone(offset = GUST_END - 0.1f)
            val tornado = spawnTornado(ConstKeys.GUST)
            frame()
            step(0.15f)
            withClue("collapsing, still active") { tornado.isActive() shouldBe true }

            val player = spawnPlayer(0, x = 11f, y = 2f)
            frame()
            player.riding() shouldBe false
        }

        it("does not catch a player while inactive") {
            spawnZone(offset = 0f)
            spawnTornado(ConstKeys.GUST)
            val player = spawnPlayer(0, x = 11f, y = 2f)
            frame()
            player.riding() shouldBe false
        }
    }

    describe("a storm tornado in the dust tail") {

        fun viewFromZero() {
            camera.viewportWidth = 16f * PPM
            camera.viewportHeight = 14f * PPM
            camera.position.set(8f * PPM, 7f * PPM, 0f)
        }

        fun SandTornado.activeAt(clue: String, expected: Boolean) =
            withClue(clue) { (activeColumn != null) shouldBe expected }

        it("collapses where the tail has passed first: the right tornado first in a wind to the left") {
            viewFromZero()
            spawnZone(offset = GUST_END - 0.5f)
            val left = spawnTornado(ConstKeys.STORM, x = 2f)
            val right = spawnTornado(ConstKeys.STORM, x = 12f)
            frame()
            step(0.5f + 0.2f)
            left.activeAt("0.2 s into the tail", true)
            right.activeAt("0.2 s into the tail", true)

            step(0.55f)
            left.activeAt("0.75 s into the tail", true)
            right.activeAt("0.75 s into the tail", false)

            step(0.55f)
            left.activeAt("1.3 s into the tail", false)
            right.activeAt("1.3 s into the tail, no new rise", false)
        }

        it("collapses the left tornado first in a wind to the right") {
            viewFromZero()
            spawnZone(offset = GUST_END - 0.5f, ConstKeys.DIRECTION to ConstKeys.RIGHT)
            val left = spawnTornado(ConstKeys.STORM, x = 2f)
            val right = spawnTornado(ConstKeys.STORM, x = 12f)
            frame()
            step(0.5f + 0.75f)
            left.activeAt("0.75 s into the tail", false)
            right.activeAt("0.75 s into the tail", true)
        }

        it("collapses a tornado off the view's left edge when the tail ends") {
            viewFromZero()
            spawnZone(offset = GUST_END - 0.5f)
            val offView = spawnTornado(ConstKeys.STORM, x = -6f)
            frame()
            step(0.5f + 1.3f)
            offView.activeAt("1.3 s into the tail: the tail has ended, the collapse runs", true)
            step(0.3f)
            offView.activeAt("1.6 s into the tail", false)
        }

        it("does not rise when it spawns in the tail") {
            viewFromZero()
            spawnZone(offset = GUST_END - 0.5f)
            step(0.5f + 0.1f)
            val tornado = spawnTornado(ConstKeys.STORM, x = 12f)
            frame()
            tornado.isActive() shouldBe false
            step(0.3f)
            tornado.isActive() shouldBe false
            tornado.look.stage shouldBe SandTornadoLookStage.HIDDEN
        }
    }

    describe("other bodies") {

        it("are not carried by the storm inside an active column, and are not lifted") {
            camera.viewportWidth = 20f * PPM
            camera.viewportHeight = 14f * PPM
            camera.position.set(10f * PPM, 7f * PPM, 0f)
            spawnZone(offset = GUST_START + 0.3f)
            spawnTornado(ConstKeys.GUST)
            frame()
            val inside = TornadoTestDrifter(services)
            inside.spawn(props(ConstKeys.POSITION pairTo Vector2(11f * PPM, 1.5f * PPM))) shouldBe true
            val outside = TornadoTestDrifter(services)
            outside.spawn(props(ConstKeys.POSITION pairTo Vector2(16f * PPM, 1.5f * PPM))) shouldBe true

            step(0.5f)

            inside.body.getCenter(Vector2()).x / PPM shouldBe (11f plusOrMinus 0.0001f)
            inside.body.getCenter(Vector2()).y / PPM shouldBe (1.5f plusOrMinus 0.0001f)
            outside.body.getCenter(Vector2()).x / PPM shouldBeLessThan 15f
        }

        it("destroys a projectile that enters an active column, and only then") {
            spawnZone(offset = 0f)
            spawnTornado(ConstKeys.GUST)
            val shot = TornadoTestShot(services)
            shot.spawn(props(ConstKeys.POSITION pairTo Vector2(11f * PPM, 3f * PPM))) shouldBe true
            frame()
            shot.existenceState.liveAfterUpdate shouldBe true

            engine.reset()
            stillGust()
            spawnTornado(ConstKeys.GUST)
            val inside = TornadoTestShot(services)
            inside.spawn(props(ConstKeys.POSITION pairTo Vector2(9.9f * PPM, 3f * PPM))) shouldBe true
            val away = TornadoTestShot(services)
            away.spawn(props(ConstKeys.POSITION pairTo Vector2(14f * PPM, 3f * PPM))) shouldBe true
            frame()
            inside.existenceState.liveAfterUpdate shouldBe false
            away.existenceState.liveAfterUpdate shouldBe true
        }
    }

    describe("the patrol") {

        fun patrolRefs() = arrayOf<Pair<String, Any>>(
            "min_x" to RectangleMapObject(5f * PPM, PPM, PPM, PPM),
            "max_x" to RectangleMapObject(9f * PPM, PPM, PPM, PPM)
        )

        it("moves between its ends at its speed and stays between them") {
            stillGust()
            val tornado = spawnTornado(ConstKeys.GUST, x = 6f, extra = patrolRefs())
            frame()
            var min = Float.MAX_VALUE
            var max = -Float.MAX_VALUE
            repeat(Math.round(6f / STEP)) {
                frame()
                val x = tornado.columnX()
                min = minOf(min, x)
                max = maxOf(max, x)
            }
            min shouldBe (5f plusOrMinus 0.0001f)
            max shouldBe (9f plusOrMinus 0.0001f)

            engine.reset()
            stillGust()
            val timed = spawnTornado(ConstKeys.GUST, x = 6f, extra = patrolRefs())
            frame()
            step(1f)
            timed.columnX() shouldBe (8f plusOrMinus 0.05f)
        }

        it("drifts with the wind in a gust, clamped at its ends") {
            spawnZone(offset = GUST_START + 0.1f)
            val gust = spawnTornado(ConstKeys.GUST, x = 7f, extra = patrolRefs())
            frame()
            step(0.5f)
            gust.columnX() shouldBe ((7f + 0.5f * (2f - 0.3f * 5.5f)) plusOrMinus 0.05f)

            engine.reset()
            spawnZone(offset = GUST_START + 0.1f, ConstKeys.PUSH to 20f)
            val pushed = spawnTornado(ConstKeys.GUST, x = 7f, extra = patrolRefs())
            frame()
            repeat(Math.round(1.5f / STEP)) {
                frame()
                pushed.columnX() shouldBeGreaterThanOrEqual 5f
            }
            pushed.columnX() shouldBe (5f plusOrMinus 0.0001f)
            pushed.columnX() shouldBeLessThanOrEqual 9f
        }

        it("holds still while it is not active, and starts again from its spawn place at its next rise") {
            spawnZone(
                offset = GUST_START + 2f,
                ConstKeys.PUSH to 0f
            )
            val tornado = spawnTornado(
                mode = ConstKeys.GUST,
                x = 6f,
                extra = patrolRefs()
            )
            frame()
            step(0.4f)
            tornado.activeColumn!!.getX() / PPM shouldBeGreaterThan 6.5f

            step(1f)
            tornado.activeColumn shouldBe null
            repeat(Math.round((GUST_START - 0.9f - 0.2f) / STEP)) {
                frame()
                tornado.activeColumn shouldBe null
            }
            var waited = 0
            while (tornado.activeColumn == null && waited++ < 60) frame()
            tornado.activeColumn!!.getX() / PPM shouldBe (6f plusOrMinus 0.1f)
        }

        it("sways about its spawn place for its delay, ends the sway there, and then patrols") {
            stillGust()
            val tornado = spawnTornado(
                mode = ConstKeys.GUST,
                x = 7f,
                extra = arrayOf(
                    *patrolRefs(),
                    ConstKeys.DELAY to 2f,
                    "sine_amplitude" to 1f,
                    "sine_frequency" to 0.6f
                )
            )
            frame()
            var min = Float.MAX_VALUE
            var max = -Float.MAX_VALUE
            repeat(Math.round(2f / STEP)) {
                frame()
                min = minOf(min, tornado.columnX())
                max = maxOf(max, tornado.columnX())
            }
            min shouldBe (6f plusOrMinus 0.01f)
            max shouldBe (8f plusOrMinus 0.01f)
            tornado.columnX() shouldBe (7f plusOrMinus 0.1f)

            step(0.5f)
            tornado.columnX() shouldBe (8f plusOrMinus 0.1f)
        }
    }

    describe("the ground follow") {

        fun deepRoom() {
            val room = stormTestRoom()
            room.rectangle.set(0f, -4f * PPM, 40f * PPM, 18f * PPM)
            services.levelState.currentRoomSupplier = { room }
        }

        fun SandTornado.bottom() = activeColumn!!.getY() / PPM

        fun SandTornado.top() = activeColumn!!.getMaxY() / PPM

        it("grows down one tile per 0.05 s with no block under its feet, keeps its top, and stops at the room bottom") {
            stillGust()
            deepRoom()
            val tornado = spawnTornado(ConstKeys.GUST, onFloor = false)
            frame()
            tornado.bottom() shouldBe (1f plusOrMinus 0.001f)

            step(0.1f)
            withClue("0.107 s with no ground") { tornado.bottom() shouldBe (-1f plusOrMinus 0.001f) }
            tornado.top() shouldBe (7f plusOrMinus 0.001f)
            tornado.look.columnTiles shouldBe 8

            step(0.15f)
            withClue("0.257 s with no ground: 5 tiles down, at the room bottom") {
                tornado.bottom() shouldBe (-4f plusOrMinus 0.001f)
            }
            step(1f)
            tornado.bottom() shouldBe (-4f plusOrMinus 0.001f)
            tornado.top() shouldBe (7f plusOrMinus 0.001f)
            tornado.look.columnTiles shouldBe 11
            tornado.look.tiles shouldBe 11
        }

        it("does not grow on a block") {
            stillGust()
            deepRoom()
            val tornado = spawnTornado(ConstKeys.GUST)
            step(0.5f)
            tornado.bottom() shouldBe (1f plusOrMinus 0.001f)
            tornado.look.columnTiles shouldBe 6
        }

        it("snaps back to its map height when its feet touch a block again") {
            stillGust()
            deepRoom()
            Block(services).spawn(props(ConstKeys.BOUNDS pairTo GameRectangle(0f, -6f * PPM, 6f * PPM, 7f * PPM)))
            val tornado = spawnTornado(
                mode = ConstKeys.GUST,
                x = 7f,
                onFloor = false,
                extra = arrayOf(
                    "min_x" to RectangleMapObject(5f * PPM, PPM, PPM, PPM),
                    "max_x" to RectangleMapObject(9f * PPM, PPM, PPM, PPM)
                )
            )
            step(1.5f)
            tornado.bottom() shouldBe (-4f plusOrMinus 0.001f)
            var frames = 0
            while (tornado.columnX() >= 6f && frames < Math.round(2f / STEP)) {
                frame()
                frames++
                withClue("over the pit at x${tornado.columnX()}") { tornado.bottom() shouldBe (-4f plusOrMinus 0.001f) }
            }
            frame()
            tornado.bottom() shouldBe (1f plusOrMinus 0.001f)
            tornado.top() shouldBe (7f plusOrMinus 0.001f)
            tornado.look.columnTiles shouldBe 6
        }

        it("catches a player in the grown part and still releases him at the top") {
            stillGust()
            deepRoom()
            spawnTornado(ConstKeys.GUST, onFloor = false, extra = arrayOf("throw_y" to 4f))
            step(0.4f)
            val player = spawnPlayer(0, x = 11f, y = -2f)
            frame()
            player.riding() shouldBe true

            player.frameUntilFreed(2f)

            player.body.physics.velocity.y shouldBe (8f * PPM plusOrMinus 0.01f)
            val centerY = player.body.getCenter(Vector2()).y / PPM
            centerY shouldBeGreaterThanOrEqual 6.5f
            centerY shouldBeLessThan 7f
        }
    }

    describe("the throw direction") {

        for ((direction, sign) in listOf(ConstKeys.RIGHT to 1f, ConstKeys.LEFT to -1f)) {
            it("throws $direction at 15 tiles/s for the whole flight with throw_direction=$direction") {
                stillGust()
                val tornado = spawnTornado(
                    mode = ConstKeys.GUST,
                    extra = arrayOf("throw_y" to 4f, "throw_direction" to direction)
                )
                val player = spawnPlayer(0, x = 11f, y = 6.4f)
                frame()
                player.frameUntilFreed(0.1f)
                player.body.physics.velocity.x shouldBe (sign * 15f * PPM plusOrMinus 0.01f)
                player.body.physics.velocity.y shouldBe (8f * PPM plusOrMinus 0.01f)

                step(0.2f)
                player.riding() shouldBe false
                player.body.physics.velocity.x shouldBe (sign * 15f * PPM plusOrMinus 0.01f)
                withClue("no storm push in the throw") { tornado.holdsBody(player.body) shouldBe true }

                player.body.setBodySense(BodySense.FEET_ON_GROUND, true)
                frame()
                tornado.holdsBody(player.body) shouldBe false
                frame()
                withClue("friction after the landing") {
                    (sign * player.body.physics.velocity.x) shouldBeLessThan 15f * PPM
                }
            }
        }

        it("ends the throw on a side touch and on an air dash") {
            stillGust()
            val tornado = spawnTornado(
                mode = ConstKeys.GUST,
                extra = arrayOf("throw_direction" to ConstKeys.RIGHT)
            )
            val player = spawnPlayer(0, x = 11f, y = 6.4f)
            frame()
            player.frameUntilFreed(0.1f)
            step(0.1f)
            player.body.setBodySense(BodySense.SIDE_TOUCHING_BLOCK_RIGHT, true)
            frame()
            tornado.holdsBody(player.body) shouldBe false

            engine.reset()
            stillGust()
            val dashed = spawnTornado(
                mode = ConstKeys.GUST,
                extra = arrayOf("throw_direction" to ConstKeys.RIGHT)
            )
            val dasher = spawnPlayer(1, x = 11f, y = 6.4f)
            frame()
            dasher.frameUntilFreed(0.1f)
            step(0.1f)
            dasher.dashHeld = true
            frame()
            dashed.holdsBody(dasher.body) shouldBe false
            dasher.body.physics.velocity.x / PPM shouldBeGreaterThan 9f
            dasher.body.physics.velocity.x / PPM shouldBeLessThan 10.01f
        }

        it("throws for a throw_direction other than left or right") {
            val tornado = spawnTornado(ConstKeys.GUST, extra = arrayOf("throw_direction" to "up"))
            shouldThrow<IllegalArgumentException> { frame() }
            MegaGameEntities.remove(tornado)
        }
    }

    describe("the look") {

        fun SandTornado.sprite(key: String) = getComponent(SpritesComponent::class)!!.sprites[key]!!

        fun SandTornado.frameUntil(stage: SandTornadoLookStage, maxSeconds: Float) {
            var frames = 0
            while (look.stage != stage && frames < Math.round(maxSeconds / STEP)) {
                frame()
                frames++
            }
            look.stage shouldBe stage
        }

        it("draws the back layer behind the player and the front layer in front of the player") {
            stillGust()
            val tornado = spawnTornado(ConstKeys.GUST)
            frame()
            val player = DrawingPriority(DrawingSection.PLAYGROUND, 0)
            (tornado.sprite(SandTornado.BACK_LAYER).priority < player) shouldBe true
            (tornado.sprite(SandTornado.FRONT_LAYER).priority > player) shouldBe true
            (tornado.sprite(SandTornado.FRONT_LAYER).priority < SandstormZone.FRONT_STRIPS_PRIORITY) shouldBe true
        }

        it("builds the column from the base, mid parts that alternate in an S-bend and the top for 6 and 10 tiles") {
            for (height in listOf(6, 10)) {
                engine.reset()
                stillGust()
                val tornado = spawnTornado(ConstKeys.GUST, height = height.toFloat())
                frame()
                tornado.look.stage shouldBe SandTornadoLookStage.LOOP
                tornado.look.tiles shouldBe height
                val mids = (1 until height - 1).map { if (it % 2 == 1) SandTornadoPart.MID else SandTornadoPart.MID_ALT }
                (0 until height).map { tornado.look.partAt(it) } shouldBe
                    listOf(SandTornadoPart.BASE) + mids + SandTornadoPart.TOP
                for (layer in listOf(SandTornado.BACK_LAYER, SandTornado.FRONT_LAYER)) {
                    val batch = mockk<Batch>()
                    val bottoms = mutableListOf<Float>()
                    every { batch.draw(any<TextureRegion>(), any(), capture(bottoms), any(), any()) } just runs
                    tornado.sprite(layer).draw(batch)
                    withClue("$layer layer, $height tiles") {
                        bottoms shouldBe (0 until height).map { (1f + it) * PPM }
                    }
                }
            }
        }

        it("rises by one mid part per 0.05 s from the base and the top when it becomes active") {
            spawnZone(offset = GUST_START - 0.1f)
            val tornado = spawnTornado(ConstKeys.GUST, height = 10f)
            tornado.frameUntil(SandTornadoLookStage.LOOP, maxSeconds = 0.3f)
            tornado.look.tiles shouldBe 2
            (0 until 2).map { tornado.look.partAt(it) } shouldBe listOf(SandTornadoPart.BASE, SandTornadoPart.TOP)
            step(0.05f)
            tornado.look.tiles shouldBe 3
            step(0.35f)
            tornado.look.tiles shouldBe 10
        }

        it("forms a gust tornado through the telegraph: frames 0 and 1 at 0.15 s, then 2 to 5 at 0.1 s") {
            spawnZone(offset = 3f - 0.05f)
            val tornado = spawnTornado(ConstKeys.GUST)
            frame()
            tornado.look.stage shouldBe SandTornadoLookStage.HIDDEN
            tornado.frameUntil(SandTornadoLookStage.FORMING, maxSeconds = 0.2f)
            step(0.1f)
            tornado.look.frame shouldBe 0
            tornado.look.tiles shouldBe 1
            step(0.1f)
            tornado.look.frame shouldBe 1
            step(0.15f)
            tornado.look.frame shouldBe 2
            step(0.1f)
            tornado.look.frame shouldBe 3
            step(0.3f)
            tornado.look.frame shouldBe 2
            step(0.5f)
            tornado.look.stage shouldBe SandTornadoLookStage.FORMING
            tornado.frameUntil(SandTornadoLookStage.LOOP, maxSeconds = 0.5f)
        }

        it("forms a storm tornado only while the veil shows in a long telegraph") {
            spawnZone(offset = 3f + 1.4f, ConstKeys.TELEGRAPH to 3f)
            val tornado = spawnTornado(ConstKeys.STORM)
            frame()
            withClue("1.4 s into a 3 s telegraph") { tornado.look.stage shouldBe SandTornadoLookStage.HIDDEN }
            step(0.2f)
            withClue("1.6 s into a 3 s telegraph") { tornado.look.stage shouldBe SandTornadoLookStage.FORMING }
            tornado.frameUntil(SandTornadoLookStage.LOOP, maxSeconds = 1.5f)
        }

        it("collapses over 3 frames of 0.1 s after the gust, then hides") {
            spawnZone(offset = GUST_END - 0.1f)
            val tornado = spawnTornado(ConstKeys.GUST)
            frame()
            tornado.look.stage shouldBe SandTornadoLookStage.LOOP
            tornado.frameUntil(SandTornadoLookStage.COLLAPSE, maxSeconds = 0.3f)
            tornado.look.frame shouldBe 0
            step(0.15f)
            tornado.look.frame shouldBe 1
            step(0.1f)
            tornado.look.frame shouldBe 2
            step(0.1f)
            tornado.look.stage shouldBe SandTornadoLookStage.HIDDEN
        }

        it("gives its column to the storm only while active") {
            spawnZone(offset = GUST_START - 0.2f)
            val tornado = spawnTornado(ConstKeys.GUST)
            frame()
            tornado.activeColumn shouldBe null
            step(0.3f)
            tornado.activeColumn!!.getHeight() shouldBe (6f * PPM plusOrMinus 0.001f)
        }
    }
})
