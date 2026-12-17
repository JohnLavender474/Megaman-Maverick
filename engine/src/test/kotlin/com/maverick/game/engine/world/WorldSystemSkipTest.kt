package com.maverick.game.engine.world

import com.maverick.game.engine.MockGameEntity
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.maverick.game.engine.world.body.IBody
import com.maverick.game.engine.world.body.IFixture
import com.maverick.game.engine.world.body.TestFixtureType
import com.maverick.game.engine.world.collisions.StandardCollisionHandler
import com.maverick.game.engine.world.contacts.IContactFilter
import com.maverick.game.engine.world.contacts.IContactListener
import com.maverick.game.engine.world.container.SimpleGridWorldContainer
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import java.util.IdentityHashMap

private const val STEP = 0.02f

private class SkipWorld {

    val log = ArrayList<String>()
    val skipped = HashSet<IGameEntity>()

    private val names = IdentityHashMap<IFixture, String>()
    private val entities = IdentityHashMap<IBody, MockGameEntity>()
    private val container = SimpleGridWorldContainer(ppm = 1)

    val system = WorldSystem(
        ppm = 1,
        fixedStep = STEP,
        worldContainerSupplier = { container },
        contactListener = object : IContactListener {
            override fun beginContact(fixture1: IFixture, fixture2: IFixture, delta: Float) =
                record("BEGIN", fixture1, fixture2)

            override fun continueContact(fixture1: IFixture, fixture2: IFixture, delta: Float) =
                record("CONTINUE", fixture1, fixture2)

            override fun endContact(fixture1: IFixture, fixture2: IFixture, delta: Float) =
                record("END", fixture1, fixture2)
        },
        collisionHandler = StandardCollisionHandler,
        contactFilter = object : IContactFilter {
            override fun shouldProceedFiltering(fixture: IFixture) = true

            override fun filter(fixture1: IFixture, fixture2: IFixture) =
                (fixture1 as Fixture).body !== (fixture2 as Fixture).body
        }
    )

    fun body(name: String, type: BodyType, x: Float, y: Float, width: Float = 2f, height: Float = 2f): Body {
        val body = Body(
            type = type,
            x = x,
            y = y,
            width = width,
            height = height
        )
        body.physics.gravityOn = false
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        val fixture = Fixture(
            body = body,
            type = TestFixtureType.TYPE,
            rawShape = GameRectangle(0f, 0f, width, height)
        )
        names[fixture] = name
        body.addFixture(fixture)
        val entity = MockGameEntity().apply { addComponent(BodyComponent(body)) }
        entities[body] = entity
        system.add(entity)
        return body
    }

    fun skip(vararg bodies: Body) {
        bodies.forEach { skipped.add(entities[it]!!) }
        system.isEntitySkipped = { it in skipped }
    }

    fun endSkip() {
        skipped.clear()
        system.isEntitySkipped = null
    }

    fun step(): List<String> {
        log.clear()
        system.update(STEP)
        return ArrayList(log)
    }

    private fun record(phase: String, fixture1: IFixture, fixture2: IFixture) {
        val pair = listOf(names[fixture1]!!, names[fixture2]!!).sorted()
        log.add("$phase ${pair[0]} ${pair[1]}")
    }
}

class WorldSystemSkipTest : DescribeSpec({

    describe("WorldSystem with skipped entities") {

        it("does not move, pre-process or post-process a skipped body, and moves a free one") {
            val world = SkipWorld()
            val skipped = world.body("skipped", BodyType.DYNAMIC, 0f, 0f)
            val free = world.body("free", BodyType.DYNAMIC, 10f, 0f)
            skipped.physics.velocity.set(0f, -50f)
            free.physics.velocity.set(0f, -50f)
            val calls = ArrayList<String>()
            skipped.preProcess.put("pre") { calls.add("pre") }
            skipped.postProcess.put("post") { calls.add("post") }
            world.skip(skipped)

            world.step()

            skipped.getY() shouldBe 0f
            (free.getY() < 0f) shouldBe true
            calls shouldBe emptyList()
        }

        it("lets a free body hit, begin a contact with and rest on a skipped static floor") {
            val world = SkipWorld()
            val floor = world.body("floor", BodyType.STATIC, 0f, 0f, width = 10f, height = 2f)
            val drop = world.body("drop", BodyType.DYNAMIC, 4f, 2.5f)
            drop.physics.velocity.set(0f, -50f)
            world.skip(floor)

            world.step() shouldBe listOf("BEGIN drop floor")

            drop.getY() shouldBe 2f
        }

        it("keeps a skipped body in the container for the queries after the frame") {
            val world = SkipWorld()
            val skipped = world.body("skipped", BodyType.STATIC, 0f, 0f)
            world.skip(skipped)

            world.step()

            world.system.bodyCount shouldBe 1
            world.system.getBody(0) shouldBe skipped
        }

        it("gives a contact of two skipped fixtures no call during the skip, and CONTINUE after it") {
            val world = SkipWorld()
            val player = world.body("player", BodyType.DYNAMIC, 0f, 2f)
            val floor = world.body("floor", BodyType.STATIC, 0f, 0f, width = 10f, height = 2.5f)
            player.physics.collisionOn = false
            world.step() shouldBe listOf("BEGIN floor player")
            world.skip(player, floor)

            world.step() shouldBe emptyList()
            world.step() shouldBe emptyList()

            world.endSkip()
            world.step() shouldBe listOf("CONTINUE floor player")
        }

        it("carries a skipped contact whose fixtures part during the skip, and ends it after the skip") {
            val world = SkipWorld()
            val a = world.body("a", BodyType.STATIC, 0f, 0f)
            val b = world.body("b", BodyType.STATIC, 1f, 0f)
            world.step() shouldBe listOf("BEGIN a b")
            world.skip(a, b)

            b.setX(20f)
            world.step() shouldBe emptyList()

            world.endSkip()
            world.step() shouldBe listOf("END a b")
        }

        it("gives a skipped pair that meets during the skip no BEGIN until the skip ends") {
            val world = SkipWorld()
            val a = world.body("a", BodyType.STATIC, 0f, 0f)
            val b = world.body("b", BodyType.STATIC, 20f, 0f)
            world.step() shouldBe emptyList()
            world.skip(a, b)

            b.setX(1f)
            world.step() shouldBe emptyList()

            world.endSkip()
            world.step() shouldBe listOf("BEGIN a b")
        }

        it("ends a contact of a skipped fixture with a free one as without a skip") {
            val world = SkipWorld()
            val skipped = world.body("skipped", BodyType.STATIC, 0f, 0f)
            val free = world.body("free", BodyType.STATIC, 1f, 0f)
            world.step() shouldBe listOf("BEGIN free skipped")
            world.skip(skipped)

            world.step() shouldBe listOf("CONTINUE free skipped")
            free.setX(20f)
            world.step() shouldBe listOf("END free skipped")
        }
    }
})
