package com.maverick.game.engine.world

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.MockGameEntity
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.random.SeededRandom
import com.maverick.game.engine.common.shapes.GameCircle
import com.maverick.game.engine.common.shapes.GameLine
import com.maverick.game.engine.common.shapes.GamePolygon
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.shapes.IGameShape2D
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.systems.GameSystem
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.maverick.game.engine.world.body.IBody
import com.maverick.game.engine.world.body.IFixture
import com.maverick.game.engine.world.body.TestFixtureType
import com.maverick.game.engine.world.collisions.ICollisionHandler
import com.maverick.game.engine.world.collisions.StandardCollisionHandler
import com.maverick.game.engine.world.contacts.IContactFilter
import com.maverick.game.engine.world.contacts.IContactListener
import com.maverick.game.engine.world.container.SimpleGridWorldContainer
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import java.util.IdentityHashMap

private const val PPM = 32
private const val FIXED_STEP = 0.01f
private const val FRAMES = 150
private const val WORLD_TILES = 24
private const val WRAP_REGION_TILES = 16

private val MOVER = TestFixtureType.TYPE
private val PASSIVE = TestFixtureType.F
private val ACTIVE_TYPES = arrayOf(TestFixtureType.TYPE1, TestFixtureType.TYPE2, TestFixtureType.TYPE3, MOVER)
private val ALL_TYPES = ACTIVE_TYPES + PASSIVE

private enum class ShapeKind { RECTANGLE, CIRCLE, LINE, POLYGON }

private class SideBySideWorld(seed: Long, frozen: Boolean, private val withWrap: Boolean) {

    val log = ArrayList<String>()

    private val random = SeededRandom(seed)
    private val bodyIds = IdentityHashMap<IBody, Int>()
    private val fixtureIds = IdentityHashMap<IFixture, String>()
    private val fixtureKinds = IdentityHashMap<IFixture, ShapeKind>()
    private val entities = ArrayList<MockGameEntity>()
    private val doUpdateFlags = IdentityHashMap<IGameEntity, BooleanArray>()
    private val maxWraps = IdentityHashMap<IGameEntity, Int>()
    private val container = SimpleGridWorldContainer(PPM)
    private var nextBodyId = 0
    private var frame = 0
    private val stepSerial: () -> Int

    private val listener = object : IContactListener {
        override fun beginContact(fixture1: IFixture, fixture2: IFixture, delta: Float) {
            record("BEGIN", fixture1, fixture2)
            moveOnContact(fixture1, fixture2)
        }

        override fun continueContact(fixture1: IFixture, fixture2: IFixture, delta: Float) {
            record("CONTINUE", fixture1, fixture2)
            moveOnContact(fixture1, fixture2)
        }

        override fun endContact(fixture1: IFixture, fixture2: IFixture, delta: Float) =
            record("END", fixture1, fixture2)
    }

    private val collisionHandler = object : ICollisionHandler {
        override fun handleCollision(body1: IBody, body2: IBody): Boolean {
            val handled = StandardCollisionHandler.handleCollision(body1, body2)
            log.add("f=$frame s=${stepSerial()} COLLIDE b${bodyIds[body1]} b${bodyIds[body2]} $handled ${pos(body1)}")
            return handled
        }
    }

    private val filter = object : IContactFilter {
        override fun shouldProceedFiltering(fixture: IFixture) = fixture.getType() != PASSIVE

        override fun filter(fixture1: IFixture, fixture2: IFixture): Boolean {
            // TODO: GamePolygon.overlaps(GameLine) throws ClassCastException; drop this skip when the fix of #491 is merged into this branch
            if (fixtureKinds[fixture1] == ShapeKind.POLYGON && fixtureKinds[fixture2] == ShapeKind.LINE) return false
            if (fixture1.getType() == PASSIVE || fixture2.getType() == PASSIVE)
                return fixture1.getType() == TestFixtureType.TYPE1 || fixture2.getType() == TestFixtureType.TYPE1
            return fixture1 !== fixture2 && (fixture1.getType() != TestFixtureType.TYPE3 ||
                fixture2.getType() != TestFixtureType.TYPE3)
        }
    }

    private val system: GameSystem

    init {
        val wrap = if (withWrap) WorldWrap(
            region = { out -> out.set(0f, 0f, WRAP_REGION_TILES * PPM.toFloat(), WORLD_TILES * PPM.toFloat()) },
            wraps = { entity -> maxWraps.containsKey(entity) },
            maxWraps = { entity -> maxWraps[entity]!! }
        ) else null
        if (frozen) {
            val frozenSystem = TemporaryFrozenWorldSystem(
                ppm = PPM,
                fixedStep = FIXED_STEP,
                worldContainerSupplier = { container },
                contactListener = listener,
                collisionHandler = collisionHandler,
                contactFilter = filter,
                wrap = wrap
            )
            system = frozenSystem
            stepSerial = { frozenSystem.stepSerial }
        } else {
            val newSystem = WorldSystem(
                ppm = PPM,
                fixedStep = FIXED_STEP,
                worldContainerSupplier = { container },
                contactListener = listener,
                collisionHandler = collisionHandler,
                contactFilter = filter,
                wrap = wrap
            )
            system = newSystem
            stepSerial = { newSystem.stepSerial }
        }
        repeat(random.nextInt(30, 60)) { spawnBody() }
    }

    fun run(): List<String> {
        repeat(FRAMES) {
            frame = it
            applyRandomEvents()
            system.update(random.nextFloat(0.004f, 0.045f))
            entities.forEach { entity ->
                val body = entity.getComponent(BodyComponent::class)!!.body
                log.add("f=$frame POS b${bodyIds[body]} ${pos(body)}")
            }
        }
        return log
    }

    private fun pos(body: IBody) = "${body.getX()},${body.getY()}"

    private fun record(phase: String, fixture1: IFixture, fixture2: IFixture) {
        log.add("f=$frame s=${stepSerial()} $phase ${fixture1.getType()} ${fixtureIds[fixture1]} " +
            "${fixture2.getType()} ${fixtureIds[fixture2]}")
    }

    private fun moveOnContact(fixture1: IFixture, fixture2: IFixture) {
        if (fixture1.getType() == MOVER) (fixture1 as Fixture).body.translate(0.5f, 0.25f)
        if (fixture2.getType() == MOVER) (fixture2 as Fixture).body.translate(-0.25f, 0.5f)
    }

    private fun applyRandomEvents() {
        if (random.nextInt(0, 3) == 0) spawnBody()
        if (entities.size > 5 && random.nextInt(0, 3) == 0) {
            val entity = entities.removeAt(random.nextInt(0, entities.size - 1))
            system.remove(entity)
        }
        repeat(random.nextInt(0, 3)) {
            val body = randomBody()
            val fixtures = com.badlogic.gdx.utils.Array<IFixture>()
            body.getFixtures(fixtures)
            if (fixtures.size > 0) {
                val fixture = fixtures[random.nextInt(0, fixtures.size - 1)]
                fixture.setActive(!fixture.isActive())
            }
        }
        if (random.nextInt(0, 4) == 0) {
            val flags = doUpdateFlags[entities[random.nextInt(0, entities.size - 1)]]!!
            flags[0] = !flags[0]
        }
        if (random.nextInt(0, 5) == 0) randomBody().physics.collisionOn = random.nextInt(0, 3) != 0
        if (random.nextInt(0, 2) == 0) {
            val body = randomBody()
            body.physics.velocity.set(random.nextFloat(-200f, 200f), random.nextFloat(-200f, 200f))
        }
    }

    private fun randomBody() = entities[random.nextInt(0, entities.size - 1)].getComponent(BodyComponent::class)!!.body

    private fun spawnBody() {
        val type = when (random.nextInt(0, 9)) {
            in 0..4 -> BodyType.STATIC
            in 5..7 -> BodyType.DYNAMIC
            else -> BodyType.ABSTRACT
        }
        val gridAligned = type == BodyType.STATIC && random.nextBoolean()
        val x = if (gridAligned) random.nextInt(0, WORLD_TILES) * PPM.toFloat()
        else random.nextFloat(-PPM.toFloat(), WORLD_TILES * PPM.toFloat())
        val y = if (gridAligned) random.nextInt(0, WORLD_TILES) * PPM.toFloat()
        else random.nextFloat(-PPM.toFloat(), WORLD_TILES * PPM.toFloat())
        val width = if (gridAligned) PPM.toFloat() else random.nextFloat(4f, 3f * PPM)
        val height = if (gridAligned) PPM.toFloat() else random.nextFloat(4f, 3f * PPM)
        val body = Body(type, x, y, width, height)
        body.direction = Direction.entries[random.nextInt(0, Direction.entries.size - 1)]
        when (type) {
            BodyType.DYNAMIC -> {
                body.physics.gravity.set(0f, random.nextFloat(-600f, 0f))
                body.physics.velocity.set(random.nextFloat(-150f, 150f), random.nextFloat(-150f, 150f))
            }

            else -> {
                body.physics.gravityOn = false
                if (!gridAligned && random.nextInt(0, 2) == 0)
                    body.physics.velocity.set(random.nextFloat(-80f, 80f), random.nextFloat(-80f, 80f))
            }
        }
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        val bodyId = nextBodyId++
        bodyIds[body] = bodyId
        repeat(random.nextInt(1, 3)) { index ->
            val kind = ShapeKind.entries[random.nextInt(0, ShapeKind.entries.size - 1)]
            val fixture = Fixture(
                body = body,
                type = ALL_TYPES[random.nextInt(0, ALL_TYPES.size - 1)],
                rawShape = randomShape(kind, width, height),
                active = random.nextInt(0, 5) != 0,
                bodyAttachmentPosition = Position.entries[random.nextInt(0, Position.entries.size - 1)],
                offsetFromBodyAttachment = Vector2(random.nextFloat(-8f, 8f), random.nextFloat(-8f, 8f))
            )
            fixtureIds[fixture] = "b${bodyId}f$index${kind.name[0]}"
            fixtureKinds[fixture] = kind
            body.addFixture(fixture)
        }
        val flags = booleanArrayOf(random.nextInt(0, 6) != 0)
        val entity = MockGameEntity()
        entity.addComponent(BodyComponent(body) { flags[0] })
        doUpdateFlags[entity] = flags
        if (withWrap && type != BodyType.STATIC && random.nextBoolean())
            maxWraps[entity] = if (random.nextBoolean()) 1 else WorldWrap.UNLIMITED_WRAPS
        entities.add(entity)
        system.add(entity)
    }

    private fun randomShape(kind: ShapeKind, width: Float, height: Float): IGameShape2D =
        when (kind) {
            ShapeKind.RECTANGLE -> GameRectangle(0f, 0f, random.nextFloat(2f, width + 8f), random.nextFloat(2f, height + 8f))
            ShapeKind.CIRCLE -> GameCircle(0f, 0f, random.nextFloat(2f, PPM.toFloat()))
            ShapeKind.LINE -> GameLine(0f, 0f, random.nextFloat(-PPM * 2f, PPM * 2f), random.nextFloat(-PPM * 2f, PPM * 2f))
            ShapeKind.POLYGON -> {
                val radius = random.nextFloat(4f, PPM * 1.5f)
                val sides = random.nextInt(3, 6)
                val vertices = FloatArray(sides * 2)
                for (i in 0 until sides) {
                    val angle = (Math.PI * 2 * i / sides).toFloat()
                    vertices[i * 2] = radius * kotlin.math.cos(angle)
                    vertices[i * 2 + 1] = radius * kotlin.math.sin(angle)
                }
                GamePolygon(vertices)
            }
        }
}

class TemporaryWorldSystemSideBySideTest : DescribeSpec({

    fun firstDifference(expected: List<String>, actual: List<String>): String? {
        for (i in 0 until maxOf(expected.size, actual.size)) {
            val e = expected.getOrNull(i)
            val a = actual.getOrNull(i)
            if (e != a) return "line $i: frozen <$e> new <$a>"
        }
        return null
    }

    for (withWrap in listOf(false, true)) {
        describe(if (withWrap) "worlds with a wrap region" else "worlds with no wrap region") {
            for (seed in 1L..25L) {
                it("seed $seed: the new WorldSystem logs the same contacts, collisions and positions") {
                    val expected = SideBySideWorld(seed, frozen = true, withWrap = withWrap).run()
                    val actual = SideBySideWorld(seed, frozen = false, withWrap = withWrap).run()

                    firstDifference(expected, actual) shouldBe null
                }
            }
        }
    }

    it("the seeded worlds cover each contact phase, collisions and every shape pair") {
        val logs = (1L..25L).flatMap { seed ->
            SideBySideWorld(seed, frozen = true, withWrap = false).run() +
                SideBySideWorld(seed, frozen = true, withWrap = true).run()
        }
        val kinds = "RCLP"
        val beginPairs = HashSet<String>()
        logs.filter { it.contains(" BEGIN ") }.forEach { line ->
            val parts = line.split(" ")
            beginPairs.add("${parts[4].last()}${parts[6].last()}")
        }

        listOf(" BEGIN ", " CONTINUE ", " END ", " COLLIDE ").forEach { phase ->
            logs.count { it.contains(phase) } shouldBeGreaterThan 0
        }
        val missingPairs = kinds.flatMap { a -> kinds.map { b -> "$a$b" } }.filter { it !in beginPairs }
        missingPairs shouldBe listOf("PL")
    }
})
