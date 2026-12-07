package com.maverick.game.engine.world

import com.maverick.game.engine.MockGameEntity
import com.maverick.game.engine.common.shapes.GameCircle
import com.maverick.game.engine.common.shapes.GameLine
import com.maverick.game.engine.common.shapes.GamePolygon
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.shapes.IGameShape2D
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.maverick.game.engine.world.body.IBody
import com.maverick.game.engine.world.body.IFixture
import com.maverick.game.engine.world.body.IFixtureType
import com.maverick.game.engine.world.body.TestFixtureType
import com.maverick.game.engine.world.collisions.ICollisionHandler
import com.maverick.game.engine.world.contacts.IContactFilter
import com.maverick.game.engine.world.contacts.IContactListener
import com.maverick.game.engine.world.container.SimpleGridWorldContainer
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import java.util.IdentityHashMap

private const val FIXED_STEP = 0.02f

private class ContactOrderWorld {

    val log = ArrayList<String>()
    var onNextFilter: (() -> Unit)? = null
    var onBegin: ((String) -> Unit)? = null
    val rejectedOrderedPairs = HashSet<Pair<String, String>>()
    var sameBodyPairs = false

    private val names = IdentityHashMap<IFixture, String>()
    private val nonQuerying = HashSet<String>()
    private val entities = IdentityHashMap<IBody, MockGameEntity>()
    private val addOrder = ArrayList<MockGameEntity>()
    private val container = SimpleGridWorldContainer(ppm = 1)

    private val system = WorldSystem(
        ppm = 1,
        fixedStep = FIXED_STEP,
        worldContainerSupplier = { container },
        contactListener = object : IContactListener {
            override fun beginContact(fixture1: IFixture, fixture2: IFixture, delta: Float) {
                record("BEGIN", fixture1, fixture2)
                onBegin?.invoke(log.last())
            }

            override fun continueContact(fixture1: IFixture, fixture2: IFixture, delta: Float) =
                record("CONTINUE", fixture1, fixture2)

            override fun endContact(fixture1: IFixture, fixture2: IFixture, delta: Float) =
                record("END", fixture1, fixture2)
        },
        collisionHandler = object : ICollisionHandler {
            override fun handleCollision(body1: IBody, body2: IBody) = false
        },
        contactFilter = object : IContactFilter {
            override fun shouldProceedFiltering(fixture: IFixture) = names[fixture] !in nonQuerying

            override fun filter(fixture1: IFixture, fixture2: IFixture): Boolean {
                onNextFilter?.let {
                    onNextFilter = null
                    it()
                }
                if (names[fixture1] to names[fixture2] in rejectedOrderedPairs) return false
                if (sameBodyPairs) return fixture1 !== fixture2
                return (fixture1 as Fixture).body !== (fixture2 as Fixture).body
            }
        }
    )

    fun body(centerX: Float, centerY: Float): Body {
        val body = Body(BodyType.STATIC, width = 2f, height = 2f)
        body.setCenter(centerX, centerY)
        val entity = MockGameEntity().apply { addComponent(BodyComponent(body)) }
        entities[body] = entity
        addOrder.add(entity)
        system.add(entity)
        return body
    }

    fun fixture(
        body: Body,
        name: String,
        shape: IGameShape2D = GameRectangle(0f, 0f, 2f, 2f),
        type: IFixtureType = TestFixtureType.TYPE,
        queries: Boolean = true
    ): Fixture {
        val fixture = Fixture(body, type, shape)
        names[fixture] = name
        if (!queries) nonQuerying.add(name)
        body.addFixture(fixture)
        return fixture
    }

    fun remove(body: Body) {
        system.remove(entities.remove(body)!!)
    }

    fun step(): List<String> {
        log.clear()
        system.update(FIXED_STEP)
        return ArrayList(log)
    }

    fun twoCycleFrame(): List<String> {
        log.clear()
        system.update(FIXED_STEP * 2.5f)
        system.iteration shouldBe 2
        return ArrayList(log)
    }

    fun resetAndAddAgain() {
        system.reset()
        addOrder.filter { it in entities.values }.forEach { system.add(it) }
    }

    private fun record(phase: String, fixture1: IFixture, fixture2: IFixture) {
        log.add("$phase ${names[fixture1]} ${names[fixture2]}")
    }
}

private fun rectangle() = GameRectangle(0f, 0f, 2f, 2f)

private fun circle() = GameCircle(0f, 0f, 1f)

private fun diagonal() = GameLine(0f, 0f, 2f, 2f)

private fun antiDiagonal() = GameLine(0f, 2f, 2f, 0f)

private fun lowerLeftTriangle() = GamePolygon(floatArrayOf(0f, 0f, 2f, 0f, 0f, 2f))

private fun upperRightTriangle() = GamePolygon(floatArrayOf(2f, 0f, 2f, 2f, 0f, 2f))

private class Placement(val centerX: Float, val centerY: Float, val shape: () -> IGameShape2D)

private class ShapePairCase(
    val name: String,
    val first: Placement,
    val hit: Placement,
    val nearMiss: Placement
)

private val SHAPE_PAIR_CASES = listOf(
    ShapePairCase(
        "rectangle vs rectangle",
        Placement(10f, 10f, ::rectangle),
        hit = Placement(11f, 10f, ::rectangle),
        nearMiss = Placement(13f, 10f, ::rectangle)
    ),
    ShapePairCase(
        "rectangle vs circle",
        Placement(10f, 10f, ::rectangle),
        hit = Placement(11.5f, 10f, ::circle),
        nearMiss = Placement(11.8f, 11.8f, ::circle)
    ),
    ShapePairCase(
        "rectangle vs line",
        Placement(10f, 10f, ::rectangle),
        hit = Placement(10f, 10f, ::diagonal),
        nearMiss = Placement(11.6f, 8.4f, ::diagonal)
    ),
    ShapePairCase(
        "rectangle vs polygon",
        Placement(10f, 10f, ::rectangle),
        hit = Placement(10f, 10f, ::lowerLeftTriangle),
        nearMiss = Placement(8.2f, 8.2f, ::lowerLeftTriangle)
    ),
    ShapePairCase(
        "circle vs circle",
        Placement(10f, 10f, ::circle),
        hit = Placement(11f, 10f, ::circle),
        nearMiss = Placement(11.5f, 11.5f, ::circle)
    ),
    ShapePairCase(
        "circle vs line",
        Placement(10f, 10f, ::circle),
        hit = Placement(10f, 10f, ::diagonal),
        nearMiss = Placement(11.5f, 8.5f, ::diagonal)
    ),
    ShapePairCase(
        "circle vs polygon",
        Placement(10f, 10f, ::circle),
        hit = Placement(10f, 10f, ::lowerLeftTriangle),
        nearMiss = Placement(8.5f, 8.5f, ::lowerLeftTriangle)
    ),
    ShapePairCase(
        "line vs line",
        Placement(10f, 10f, ::diagonal),
        hit = Placement(10f, 10f, ::antiDiagonal),
        nearMiss = Placement(10.5f, 9.5f, ::diagonal)
    ),
    ShapePairCase(
        "line vs polygon",
        Placement(10f, 10f, ::diagonal),
        hit = Placement(10f, 10f, ::lowerLeftTriangle),
        nearMiss = Placement(8.4f, 8.4f, ::lowerLeftTriangle)
    ),
    ShapePairCase(
        "polygon vs polygon",
        Placement(10f, 10f, ::lowerLeftTriangle),
        hit = Placement(9.7f, 9.7f, ::upperRightTriangle),
        nearMiss = Placement(10.3f, 10.3f, ::upperRightTriangle)
    )
)

class WorldSystemContactOrderTest : DescribeSpec({

    describe("discovery order") {

        it("follows the body order, and the earlier body's fixture is fixture1") {
            // given
            val world = ContactOrderWorld()
            world.fixture(world.body(5f, 5f), "a")
            world.fixture(world.body(5.5f, 5f), "b")
            world.fixture(world.body(5f, 5.5f), "c")

            // when, then
            world.step() shouldBe listOf("BEGIN a b", "BEGIN a c", "BEGIN b c")
        }

        it("follows the fixture order of a body: by type in first-add order, then by add order") {
            // given
            val world = ContactOrderWorld()
            val first = world.body(5f, 5f)
            world.fixture(first, "x1", type = TestFixtureType.TYPE2)
            world.fixture(first, "y1", type = TestFixtureType.TYPE1)
            world.fixture(first, "x2", type = TestFixtureType.TYPE2)
            world.fixture(world.body(5.5f, 5f), "other")

            // when, then
            world.step() shouldBe listOf("BEGIN x1 other", "BEGIN x2 other", "BEGIN y1 other")
        }

        it("follows the grid order of one query: by column, then by row") {
            // given
            val world = ContactOrderWorld()
            world.fixture(world.body(5f, 5f), "query", GameRectangle(0f, 0f, 10f, 10f))
            world.fixture(world.body(3f, 8f), "column2row7", GameRectangle(0f, 0f, 0.5f, 0.5f), queries = false)
            world.fixture(world.body(4f, 1f), "column3row0", GameRectangle(0f, 0f, 0.5f, 0.5f), queries = false)
            world.fixture(world.body(3f, 2f), "column2row1", GameRectangle(0f, 0f, 0.5f, 0.5f), queries = false)

            // when, then
            world.step() shouldBe listOf(
                "BEGIN query column2row1",
                "BEGIN query column2row7",
                "BEGIN query column3row0"
            )
        }
    }

    describe("orientation") {

        it("puts the fixture of the earlier body first for a same-type pair") {
            // given
            val world = ContactOrderWorld()
            world.fixture(world.body(5.5f, 5f), "added first")
            world.fixture(world.body(5f, 5f), "added second")

            // when, then
            world.step() shouldBe listOf("BEGIN added first added second")
        }

        it("puts the querying fixture first when the earlier body's fixture does not query") {
            // given
            val world = ContactOrderWorld()
            world.fixture(world.body(5f, 5f), "passive", queries = false)
            world.fixture(world.body(5.5f, 5f), "querying")

            // when, then
            world.step() shouldBe listOf("BEGIN querying passive")
        }
    }

    describe("pairs that both fixtures query") {

        it("finds a pair from the later fixture when the filter rejects it only from the earlier fixture") {
            // given
            val world = ContactOrderWorld()
            world.fixture(world.body(5f, 5f), "earlier")
            world.fixture(world.body(5.5f, 5f), "later")
            world.rejectedOrderedPairs.add("earlier" to "later")

            // when, then
            world.step() shouldBe listOf("BEGIN later earlier")
        }

        it("finds a pair once, from the earlier fixture, when the filter rejects it only from the later fixture") {
            // given
            val world = ContactOrderWorld()
            world.fixture(world.body(5f, 5f), "earlier")
            world.fixture(world.body(5.5f, 5f), "later")
            world.rejectedOrderedPairs.add("later" to "earlier")

            // when, then
            world.step() shouldBe listOf("BEGIN earlier later")
        }

        it("finds a pair of two fixtures of one body once, with the earlier fixture first") {
            // given
            val world = ContactOrderWorld()
            world.sameBodyPairs = true
            val body = world.body(5f, 5f)
            world.fixture(body, "x")
            world.fixture(body, "y")

            // when, then
            world.step() shouldBe listOf("BEGIN x y")
            world.step() shouldBe listOf("CONTINUE x y")
        }

        it("finds no pair when the filter rejects it from both fixtures") {
            // given
            val world = ContactOrderWorld()
            world.fixture(world.body(5f, 5f), "earlier")
            world.fixture(world.body(5.5f, 5f), "later")
            world.rejectedOrderedPairs.add("earlier" to "later")
            world.rejectedOrderedPairs.add("later" to "earlier")

            // when, then
            world.step() shouldBe emptyList()
        }
    }

    describe("phases") {

        it("fires BEGIN and CONTINUE in discovery order, then END in the order of the prior step") {
            // given
            val world = ContactOrderWorld()
            val first = world.body(5f, 5f)
            world.fixture(first, "a")
            world.fixture(world.body(5.5f, 5f), "b")
            world.fixture(world.body(5f, 5.5f), "c")
            world.step() shouldBe listOf("BEGIN a b", "BEGIN a c", "BEGIN b c")

            // when
            world.remove(first)
            world.fixture(world.body(4.5f, 6f), "d")

            // then
            world.step() shouldBe listOf("CONTINUE b c", "BEGIN b d", "BEGIN c d", "END a b", "END a c")
        }

        it("fires CONTINUE on each later step while the pair overlaps") {
            // given
            val world = ContactOrderWorld()
            world.fixture(world.body(5f, 5f), "a")
            world.fixture(world.body(5.5f, 5f), "b")

            // when, then
            world.step() shouldBe listOf("BEGIN a b")
            world.step() shouldBe listOf("CONTINUE a b")
            world.step() shouldBe listOf("CONTINUE a b")
        }

        it("starts again with BEGIN after a reset, with no END of the contacts held before the reset") {
            // given
            val world = ContactOrderWorld()
            world.fixture(world.body(5f, 5f), "a")
            world.fixture(world.body(5.5f, 5f), "b")
            world.step() shouldBe listOf("BEGIN a b")

            // when
            world.resetAndAddAgain()

            // then
            world.step() shouldBe listOf("BEGIN a b")
            world.step() shouldBe listOf("CONTINUE a b")
        }
    }

    describe("a frame of two cycles") {

        it("ends a contact in the second cycle when the listener moves a body away in the first cycle") {
            // given
            val world = ContactOrderWorld()
            world.fixture(world.body(5f, 5f), "a")
            val b = world.body(5.5f, 5f)
            world.fixture(b, "b")
            world.onBegin = { b.translate(10f, 0f) }

            // when, then
            world.twoCycleFrame() shouldBe listOf("BEGIN a b", "END a b")
        }

        it("finds a contact in the second cycle when the listener moves a body into it in the first cycle") {
            // given
            val world = ContactOrderWorld()
            world.fixture(world.body(5f, 5f), "a")
            val b = world.body(15f, 5f)
            world.fixture(b, "b")
            world.fixture(world.body(5.5f, 5f), "c")
            world.onBegin = { if (it == "BEGIN a c") b.setCenter(5f, 6f) }

            // when, then
            world.twoCycleFrame() shouldBe listOf("BEGIN a c", "CONTINUE a c", "BEGIN a b", "BEGIN b c")
        }

        it("ends a contact in the second cycle when the listener turns a fixture off in the first cycle") {
            // given
            val world = ContactOrderWorld()
            world.fixture(world.body(5f, 5f), "a")
            val b = world.fixture(world.body(5.5f, 5f), "b")
            world.onBegin = { b.setActive(false) }

            // when, then
            world.twoCycleFrame() shouldBe listOf("BEGIN a b", "END a b")
        }
    }

    describe("active state") {

        it("takes a fixture that turns on during the contact collection into account from the next step") {
            // given
            val world = ContactOrderWorld()
            world.fixture(world.body(5f, 5f), "a")
            world.fixture(world.body(5.5f, 5f), "b")
            val late = world.fixture(world.body(5f, 5.5f), "late")
            late.setActive(false)
            world.onNextFilter = { late.setActive(true) }

            // when, then
            world.step() shouldBe listOf("BEGIN a b")
            world.step() shouldBe listOf("CONTINUE a b", "BEGIN a late", "BEGIN b late")
        }

        it("keeps a fixture that turns off during the contact collection until the next step") {
            // given
            val world = ContactOrderWorld()
            world.fixture(world.body(5f, 5f), "a")
            val b = world.fixture(world.body(5.5f, 5f), "b")
            world.onNextFilter = { b.setActive(false) }

            // when, then
            world.step() shouldBe listOf("BEGIN a b")
            world.step() shouldBe listOf("END a b")
        }
    }

    describe("overlap of each shape pair") {

        for (case in SHAPE_PAIR_CASES) {
            for (firstAddedFirst in listOf(true, false)) {
                val order = if (firstAddedFirst) "in order" else "in reverse order"

                it("${case.name} $order: a contact when the shapes overlap") {
                    contactsOf(case.first, case.hit, firstAddedFirst) shouldBe 1
                }

                it("${case.name} $order: no contact when only the bounding boxes overlap") {
                    contactsOf(case.first, case.nearMiss, firstAddedFirst) shouldBe 0
                }
            }
        }
    }
})

private fun contactsOf(first: Placement, second: Placement, firstAddedFirst: Boolean): Int {
    val world = ContactOrderWorld()
    val placements = if (firstAddedFirst) listOf(first, second) else listOf(second, first)
    placements.forEachIndexed { index, placement ->
        world.fixture(world.body(placement.centerX, placement.centerY), "f$index", placement.shape())
    }
    return world.step().count { it.startsWith("BEGIN") }
}
