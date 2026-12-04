package com.megaman.maverick.game.entities.special

import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.behaviors.BehaviorsComponent
import com.maverick.game.engine.behaviors.FunctionalBehaviorImpl
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.components.require
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.isBehaviorActive
import com.maverick.game.engine.locks.LocksComponent
import com.maverick.game.engine.locks.isLocked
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
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaGameEntities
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

private const val PPM = ConstVals.PPM.toFloat()
private val STEP = Performance.MEDIUM.fixedStep
private const val ZONE_ID = 61
private const val GUST_START = 4.5f
private const val GUST_END = 7f

private const val SLIDE = "slide"

private class TornadoTestPlayer(services: MegaServices) : MegaGameEntity(services), IBodyEntity, IPlayer {

    var slideEnds = 0
    val slide = FunctionalBehaviorImpl(evaluate = { true }, end = { slideEnds++ })

    override fun init(vararg params: Any) {
        super.init()
        val body = Body(BodyType.DYNAMIC)
        body.setSize(PPM, 1.5f * PPM)
        addComponent(BodyComponentCreator.create(this, body, doUpdate = { true }))
        addComponent(BehaviorsComponent().apply { addBehavior(SLIDE, slide) })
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
        services = testServices(engine = engine, players = players, gravity = gravity)
        services.levelState.tiledMapLoadResult = TiledMapLoadResult(tiledMap(), ObjectMap(), 60, 14, 32, 32)
    }

    afterEach {
        engine.reset()
    }

    fun frame() {
        engine.update(STEP)
        services.events.run()
    }

    fun step(seconds: Float) = repeat(Math.round(seconds / STEP)) { frame() }

    fun stormRef() = RectangleMapObject(0f, 0f, 20f * PPM, 14f * PPM).apply {
        name = SandstormZone.TAG
        properties.put(ConstKeys.ID, ZONE_ID)
    }

    fun spawnZone(offset: Float, vararg extra: Pair<String, Any>): SandstormZone {
        val zone = SandstormZone(services)
        val spawnProps = props(
            ConstKeys.ID pairTo ZONE_ID,
            ConstKeys.BOUNDS pairTo GameRectangle(0f, 0f, 20f * PPM, 14f * PPM),
            ConstKeys.PHASE pairTo offset
        )
        extra.forEach { (key, value) -> spawnProps.put(key, value) }
        zone.spawn(spawnProps) shouldBe true
        return zone
    }

    fun spawnTornado(
        mode: String,
        x: Float = 10f,
        height: Float = 6f,
        withStorm: Boolean = true,
        extra: kotlin.Array<Pair<String, Any>> = emptyArray()
    ): SandTornado {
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

        it("is always active with mode always") {
            val tornado = spawnTornado(ConstKeys.ALWAYS, withStorm = false)
            frame()
            tornado.isActive() shouldBe true
            step(8f)
            tornado.isActive() shouldBe true
        }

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

        it("is active outside the gust with mode calm and collapses 0.3 s after the gust starts") {
            spawnZone(offset = 0f)
            val tornado = spawnTornado(ConstKeys.CALM)
            frame()
            tornado.isActive() shouldBe true

            step(GUST_START - STEP)
            withClue("in the telegraph") { tornado.isActive() shouldBe true }

            step(0.2f)
            withClue("0.2 s into the gust") { tornado.isActive() shouldBe true }

            step(0.2f)
            withClue("0.4 s into the gust") { tornado.isActive() shouldBe false }

            step(GUST_END - GUST_START - 0.4f + 0.1f)
            withClue("after the gust") { tornado.isActive() shouldBe true }
        }

        it("learns the phase of a zone that spawned before it, with no collapse delay") {
            spawnZone(offset = GUST_START + 0.5f)
            step(0.5f)
            val gust = spawnTornado(ConstKeys.GUST)
            val calm = spawnTornado(ConstKeys.CALM, x = 4f)
            frame()

            gust.isActive() shouldBe true
            calm.holdsBody(probe(x = 5f)) shouldBe false
        }

        it("learns the phase of a zone that spawns after it, with no collapse delay") {
            val gust = spawnTornado(ConstKeys.GUST)
            val calm = spawnTornado(ConstKeys.CALM, x = 4f)
            step(0.5f)
            gust.isActive() shouldBe false
            calm.holdsBody(probe(x = 5f)) shouldBe false

            spawnZone(offset = GUST_START + 0.5f)
            frame()

            gust.isActive() shouldBe true
            calm.holdsBody(probe(x = 5f)) shouldBe false
        }

        it("learns the phase in the frame where both spawn, in either order") {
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
            val other = SandstormZone(services)
            other.spawn(
                props(
                    ConstKeys.ID pairTo ZONE_ID + 1,
                    ConstKeys.BOUNDS pairTo GameRectangle(0f, 0f, 20f * PPM, 14f * PPM),
                    ConstKeys.PHASE pairTo GUST_START + 0.5f
                )
            ) shouldBe true
            val tornado = spawnTornado(ConstKeys.GUST)
            step(0.5f)
            tornado.isActive() shouldBe false
        }

        it("throws for a mode that is not always, calm or gust") {
            val tornado = spawnTornado("sometimes")
            shouldThrow<IllegalArgumentException> { frame() }
            MegaGameEntities.remove(tornado)
        }

        it("throws for mode calm with no storm") {
            val tornado = spawnTornado(ConstKeys.CALM, withStorm = false)
            shouldThrow<IllegalArgumentException> { frame() }
            MegaGameEntities.remove(tornado)
        }
    }

    describe("a player in the column") {

        it("rides up at the lift speed with gravity off and the moves locked, eased to the center") {
            spawnTornado(ConstKeys.ALWAYS, withStorm = false)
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
            spawnTornado(ConstKeys.ALWAYS, withStorm = false)
            val player = spawnPlayer(0, x = 10.5f, y = 2f)
            player.slide.update(STEP)
            player.isBehaviorActive(SLIDE) shouldBe true

            frame()

            player.riding() shouldBe true
            player.isBehaviorActive(SLIDE) shouldBe false
            player.slideEnds shouldBe 1
        }

        it("is flung with throw_x and throw_y at the top 0.5 tile and freed") {
            spawnTornado(ConstKeys.ALWAYS, withStorm = false, extra = arrayOf("throw_x" to -5f, "throw_y" to 4f))
            val player = spawnPlayer(0, x = 11f, y = 2f)
            frame()
            player.riding() shouldBe true

            player.frameUntilFreed(2f)

            player.isLocked(MegaLockGroup.BEHAVIORS) shouldBe false
            player.body.physics.gravityOn shouldBe true
            player.body.physics.velocity.x shouldBe (-5f * PPM plusOrMinus 0.01f)
            player.body.physics.velocity.y shouldBe (4f * PPM plusOrMinus 0.01f)
            val centerY = player.body.getCenter(Vector2()).y / PPM
            centerY shouldBeGreaterThanOrEqual 6.5f
            centerY shouldBeLessThan 7f
        }

        it("is flung with the default 7 and 6 tiles per second") {
            spawnTornado(ConstKeys.ALWAYS, withStorm = false)
            val player = spawnPlayer(0, x = 11f, y = 6.4f)
            frame()
            player.riding() shouldBe true
            player.frameUntilFreed(0.1f)

            player.body.physics.velocity.x shouldBe (7f * PPM plusOrMinus 0.01f)
            player.body.physics.velocity.y shouldBe (6f * PPM plusOrMinus 0.01f)
        }

        it("is not caught again by the same tornado for 0.5 s after a fling") {
            spawnTornado(ConstKeys.ALWAYS, withStorm = false)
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
            spawnTornado(ConstKeys.ALWAYS, withStorm = false, height = 12f)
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
            spawnTornado(ConstKeys.GUST, height = 13f)
            val player = spawnPlayer(0, x = 11f, y = 2f)
            frame()
            player.riding() shouldBe true

            step(0.4f)
            player.riding() shouldBe true
            player.frameUntilFreed(0.2f)
            player.body.physics.velocity.x shouldBe (7f * PPM plusOrMinus 0.01f)
            player.body.physics.gravityOn shouldBe true
        }

        it("does not catch a player while inactive") {
            spawnZone(offset = 0f)
            spawnTornado(ConstKeys.GUST)
            val player = spawnPlayer(0, x = 11f, y = 2f)
            frame()
            player.riding() shouldBe false
        }
    }

    describe("other bodies") {

        it("are not carried by the storm inside an active column, and are not lifted") {
            spawnZone(offset = GUST_START + 0.3f)
            spawnTornado(ConstKeys.GUST)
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
            spawnTornado(ConstKeys.ALWAYS, withStorm = false)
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
            val tornado = spawnTornado(ConstKeys.ALWAYS, x = 6f, withStorm = false, extra = patrolRefs())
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
            val timed = spawnTornado(ConstKeys.ALWAYS, x = 6f, withStorm = false, extra = patrolRefs())
            frame()
            step(1f)
            timed.columnX() shouldBe (8f plusOrMinus 0.05f)
        }

        it("drifts with the wind in a gust, clamped at its ends") {
            spawnZone(offset = 1f)
            val calm = spawnTornado(ConstKeys.ALWAYS, x = 7f, extra = patrolRefs())
            frame()
            step(0.5f)
            calm.columnX() shouldBe (8f plusOrMinus 0.05f)

            engine.reset()
            spawnZone(offset = GUST_START + 0.1f)
            val gust = spawnTornado(ConstKeys.ALWAYS, x = 7f, extra = patrolRefs())
            frame()
            step(0.5f)
            gust.columnX() shouldBe ((7f + 0.5f * (2f - 0.3f * 5.5f)) plusOrMinus 0.05f)

            engine.reset()
            spawnZone(offset = GUST_START + 0.1f, ConstKeys.PUSH to 20f)
            val pushed = spawnTornado(ConstKeys.ALWAYS, x = 7f, extra = patrolRefs())
            frame()
            repeat(Math.round(1.5f / STEP)) {
                frame()
                pushed.columnX() shouldBeGreaterThanOrEqual 5f
            }
            pushed.columnX() shouldBe (5f plusOrMinus 0.0001f)
            pushed.columnX() shouldBeLessThanOrEqual 9f
        }
    }
})
