package com.maverick.game.engine.world.container

import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.objects.MutableOrderedSet
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.world.body.*
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.shouldBe
import io.mockk.mockk
import java.lang.ref.WeakReference
import kotlin.random.Random

class SimpleGridWorldContainerTest : DescribeSpec({
    describe("SimpleGridWorldContainer") {

        val ppm = 10
        lateinit var grid: SimpleGridWorldContainer
        val outBodies1 = MutableOrderedSet<IBody>()
        val outBodies2 = MutableOrderedSet<IBody>()
        val outFixtures = MutableOrderedSet<IFixture>()
        val fixtureBody = mockk<Body>()

        beforeEach {
            grid = SimpleGridWorldContainer(ppm)
            outBodies1.clear()
            outBodies2.clear()
            outFixtures.clear()
        }

        it("a single-cell query inside a range query keeps the range query whole") {
            val body1 = Body(
                type = BodyType.DYNAMIC,
                x = 50f,
                y = 50f,
                width = 10f,
                height = 10f
            )
            val body2 = Body(
                type = BodyType.STATIC,
                x = 52f,
                y = 52f,
                width = 10f,
                height = 10f
            )
            grid.addBody(body1)
            grid.addBody(body2)

            val outer = mutableListOf<IBody>()
            val inner = mutableListOf<IBody>()
            grid.forEachBody(
                minX = 4,
                minY = 4,
                maxX = 6,
                maxY = 6
            ) { b, _ ->
                outer.add(b)
                grid.forEachBody(
                    x = 5,
                    y = 5
                ) { c, _ -> inner.add(c); true }
                true
            }

            outer shouldBe listOf<IBody>(body1, body2)
            inner shouldBe listOf<IBody>(body1, body2, body1, body2)
        }

        it("should add bodies to the correct cells") {
            // if
            grid.adjustForExactGridMatch = false
            val width = 10
            val height = 10

            val bodies = gdxArrayOf(
                Body(BodyType.DYNAMIC, 0f, 0f, 10f, 10f),
                Body(BodyType.DYNAMIC, 42f, 42f, 15f, 15f),
                Body(BodyType.DYNAMIC, 92f, 92f, 5f, 5f)
            )

            // when
            bodies.forEach { grid.addBody(it) }

            // then
            for (x in 0..width) for (y in 0..height) {
                grid.getBodies(x, y, outBodies1)

                when {
                    x in 0..1 && y in 0..1 -> {
                        outBodies1.size shouldBe 1
                        outBodies1 shouldContain bodies[0]
                    }

                    x in 4..5 && y in 4..5 -> {
                        outBodies1.size shouldBe 1
                        outBodies1 shouldContain bodies[1]
                    }

                    x == 9 && y == 9 -> {
                        outBodies1.size shouldBe 1
                        outBodies1 shouldContain bodies[2]
                    }

                    else -> outBodies1.size shouldBe 0
                }

                outBodies1.clear()
            }
        }

        it("should add fixtures to the correct cells") {
            // given
            grid.adjustForExactGridMatch = false
            val width = 10
            val height = 10

            val body = mockk<Body>()
            val fixtures = gdxArrayOf(
                Fixture(body, TestFixtureType.FIXTURE1, GameRectangle(0f, 0f, 10f, 10f), attachedToBody = false),
                Fixture(body, TestFixtureType.FIXTURE2, GameRectangle(42f, 42f, 15f, 15f), attachedToBody = false),
                Fixture(body, TestFixtureType.FIXTURE3, GameRectangle(92f, 92f, 5f, 5f), attachedToBody = false)
            )

            // when
            fixtures.forEach { grid.addFixture(it) }

            // then
            for (x in 0..width) for (y in 0..height) {
                grid.getFixtures(x, y, outFixtures)

                when {
                    x in 0..1 && y in 0..1 -> {
                        outFixtures.size shouldBe 1
                        outFixtures shouldContain fixtures[0]
                    }

                    x in 4..5 && y in 4..5 -> {
                        outFixtures.size shouldBe 1
                        outFixtures shouldContain fixtures[1]
                    }

                    x == 9 && y == 9 -> {
                        outFixtures.size shouldBe 1
                        outFixtures shouldContain fixtures[2]
                    }

                    else -> outFixtures.size shouldBe 0
                }

                outFixtures.clear()
            }
        }

        it("should retrieve bodies in the specified area") {
            // given
            val bodies = gdxArrayOf(
                Body(BodyType.DYNAMIC, 10f, 10f, 20f, 20f),
                Body(BodyType.DYNAMIC, 40f, 40f, 10f, 10f),
                Body(BodyType.DYNAMIC, 80f, 80f, 5f, 5f)
            )

            bodies.forEach { grid.addBody(it) }

            val minX = 0
            val minY = 0
            val maxX = 3
            val maxY = 3

            // when
            grid.getBodies(minX, minY, maxX, maxY, outBodies1)
            println(outBodies1)

            // then
            outBodies1 shouldContain bodies[0]
            outBodies1 shouldNotContain bodies[1]
            outBodies1 shouldNotContain bodies[2]
        }

        it("should retrieve fixtures in the specified area") {
            // given
            val body = mockk<Body>()
            val fixtures = gdxArrayOf(
                Fixture(body, TestFixtureType.FIXTURE1, GameRectangle(10f, 10f, 20f, 20f), attachedToBody = false),
                Fixture(body, TestFixtureType.FIXTURE2, GameRectangle(40f, 40f, 10f, 10f), attachedToBody = false),
                Fixture(body, TestFixtureType.FIXTURE3, GameRectangle(80f, 80f, 5f, 5f), attachedToBody = false)
            )

            fixtures.forEach { grid.addFixture(it) }

            val minX = 0
            val minY = 0
            val maxX = 3
            val maxY = 3

            // when
            grid.getFixtures(minX, minY, maxX, maxY, outFixtures)

            // then
            outFixtures shouldContain fixtures[0]
            outFixtures shouldNotContain fixtures[1]
            outFixtures shouldNotContain fixtures[2]
        }

        it("should clear the grid") {
            // given
            val width = 100
            val height = 100

            val bodies = gdxArrayOf(
                Body(BodyType.DYNAMIC, 10f, 10f, 20f, 20f),
                Body(BodyType.DYNAMIC, 40f, 40f, 10f, 10f),
                Body(BodyType.DYNAMIC, 80f, 80f, 5f, 5f)
            )

            bodies.forEach { grid.addBody(it) }

            // when
            grid.clear()

            // then
            for (x in 0 until width) {
                for (y in 0 until height) {
                    grid.getBodies(x, y, outBodies1)
                    outBodies1.count() shouldBe 0
                }
            }
        }

        it("should add bodies to the correct cells with subtractOnExactInteger=false") {
            // If
            grid.adjustForExactGridMatch = false
            val bodies = gdxArrayOf(
                Body(BodyType.DYNAMIC, 10f, 10f, 20f, 20f),
                Body(BodyType.DYNAMIC, 30f, 30f, 10f, 10f)
            )

            // When
            bodies.forEach { grid.addBody(it) }

            // Then
            grid.getBodies(1, 1, outBodies1)
            grid.getBodies(3, 3, outBodies2)
            outBodies1.size shouldBe 1
            outBodies2.size shouldBe 2
            outBodies1 shouldContain bodies[0]
            outBodies2 shouldContain bodies[1]
        }

        it("should subtract on exact integers when subtractOnExactInteger=true - 1") {
            // Given
            grid.adjustForExactGridMatch = true

            val body = Body(BodyType.DYNAMIC, 0f, 0f, 10f, 10f)

            // When
            grid.addBody(body)

            // Then
            // Without subtraction, it would have occupied (1,1). With subtraction, it will stay at (0,0)
            grid.getBodies(0, 0, outBodies1)
            outBodies1.size shouldBe 1
            outBodies1 shouldContain body

            outBodies1.clear()

            grid.getBodies(1, 0, outBodies1)
            outBodies1.size shouldBe 0

            outBodies1.clear()

            grid.getBodies(0, 1, outBodies1)
            outBodies1.size shouldBe 0

            outBodies1.clear()

            grid.getBodies(1, 1, outBodies1)
            outBodies1.size shouldBe 0
        }

        it("should add bodies to the correct cells with subtractOnExactInteger=true- 2") {
            // If
            grid.adjustForExactGridMatch = true
            val bodies = gdxArrayOf(
                Body(BodyType.DYNAMIC, 10f, 10f, 20f, 20f),
                Body(BodyType.DYNAMIC, 30f, 30f, 10f, 10f)
            )

            // When
            bodies.forEach { grid.addBody(it) }

            // Then
            grid.getBodies(1, 1, outBodies1)
            grid.getBodies(3, 3, outBodies2)
            outBodies1.size shouldBe 1
            outBodies2.size shouldBe 1
            outBodies1 shouldContain bodies[0]
            outBodies2 shouldContain bodies[1]
        }

        it("should handle negative values with subtractOnExactInteger=true") {
            // Given
            grid.adjustForExactGridMatch = true
            val body = Body(BodyType.DYNAMIC, -10f, -10f, 10f, 10f)

            // When
            grid.addBody(body)

            // Then
            grid.getBodies(-1, -1, outBodies1)
            outBodies1.size shouldBe 1
            outBodies1 shouldContain body

            outBodies1.clear()

            grid.getBodies(0, 0, outBodies1)
            outBodies1.size shouldBe 0

            outBodies1.clear()

            grid.getBodies(0, 1, outBodies1)
            outBodies1.size shouldBe 0

            outBodies1.clear()

            grid.getBodies(1, 0, outBodies1)
            outBodies1.size shouldBe 0
        }

        it("should not adjust when subtractOnExactInteger=false") {
            // Given
            grid = SimpleGridWorldContainer(ppm, adjustForExactGridMatch = false)

            val body = Body(BodyType.DYNAMIC, 10f, 10f, 10f, 10f)

            // When
            grid.addBody(body)

            // Then
            // It should occupy the (1,1) cell, since we are not subtracting from exact integers
            grid.getBodies(1, 1, outBodies1)
            outBodies1.size shouldBe 1
            outBodies1 shouldContain body
        }

        it("should retrieve bodies in the specified area and apply subtractOnExactInteger=true") {
            // Given
            grid = SimpleGridWorldContainer(ppm, adjustForExactGridMatch = true)

            val bodies = gdxArrayOf(
                Body(BodyType.DYNAMIC, 10f, 10f, 10f, 10f),
                Body(BodyType.DYNAMIC, 30f, 30f, 10f, 10f)
            )

            bodies.forEach { grid.addBody(it) }

            // When
            grid.getBodies(0, 0, 1, 1, outBodies1)

            // Then
            outBodies1.size shouldBe 1
            outBodies1 shouldContain bodies[0]
            outBodies1 shouldNotContain bodies[1]
        }

        it("should retrieve fixtures in the specified area and apply subtractOnExactInteger=false") {
            // Given
            val body = mockk<Body>()
            val fixture = Fixture(body, TestFixtureType.FIXTURE1, GameRectangle(10f, 10f, 10f, 10f), attachedToBody = false)

            // When
            grid.addFixture(fixture)

            // Then
            grid.getFixtures(1, 1, outFixtures)
            outFixtures.size shouldBe 1
            outFixtures shouldContain fixture
        }

        it("should clear the grid") {
            // Given
            val bodies = gdxArrayOf(
                Body(BodyType.DYNAMIC, 10f, 10f, 10f, 10f),
                Body(BodyType.DYNAMIC, 30f, 30f, 10f, 10f)
            )

            bodies.forEach { grid.addBody(it) }

            // When
            grid.clear()

            // Then
            for (x in 0 until 10) for (y in 0 until 10) {
                grid.getBodies(x, y, outBodies1)
                outBodies1.count() shouldBe 0
            }
        }

        it("forEachBody single-cell should invoke action for matching bodies") {
            // Given
            val body1 = Body(BodyType.DYNAMIC, 10f, 10f, 10f, 10f)
            val body2 = Body(BodyType.DYNAMIC, 30f, 30f, 10f, 10f)
            grid.addBody(body1)
            grid.addBody(body2)

            val visited = mutableListOf<IBody>()

            // When
            grid.forEachBody(1, 1, { body, _ -> visited.add(body) })

            // Then
            visited shouldContain body1
            visited shouldNotContain body2
        }

        it("forEachBody range should invoke action for all bodies in range") {
            // Given
            val body1 = Body(BodyType.DYNAMIC, 10f, 10f, 10f, 10f)
            val body2 = Body(BodyType.DYNAMIC, 30f, 30f, 10f, 10f)
            grid.addBody(body1)
            grid.addBody(body2)

            val visited = mutableListOf<IBody>()

            // When
            grid.forEachBody(1, 1, 3, 3, { body, _ -> visited.add(body) })

            // Then
            visited shouldContain body1
            visited shouldContain body2
        }

        it("forEachBody action can filter inline") {
            // Given
            val body1 = Body(BodyType.DYNAMIC, 10f, 10f, 10f, 10f)
            val body2 = Body(BodyType.STATIC, 10f, 10f, 10f, 10f)
            grid.addBody(body1)
            grid.addBody(body2)

            val visited = mutableListOf<IBody>()

            // When - action itself skips non-DYNAMIC bodies
            grid.forEachBody(1, 1) { body, _ -> if (body.type == BodyType.DYNAMIC) visited.add(body); true }

            // Then
            visited shouldContain body1
            visited shouldNotContain body2
        }

        it("forEachBody stops early when action returns false") {
            // Given
            val bodies = (1..5).map { Body(BodyType.DYNAMIC, 10f, 10f, 10f, 10f) }
            bodies.forEach { grid.addBody(it) }

            val visited = mutableListOf<IBody>()

            // When - stop after first body
            val result = grid.forEachBody(1, 1) { body, _ ->
                visited.add(body)
                false
            }

            // Then
            result shouldBe false
            visited.size shouldBe 1
        }

        it("forEachFixture single-cell should invoke action for matching fixtures") {
            // Given
            val body = mockk<Body>()
            val fixture1 = Fixture(body, TestFixtureType.F1, GameRectangle(10f, 10f, 10f, 10f), attachedToBody = false)
            val fixture2 = Fixture(body, TestFixtureType.F2, GameRectangle(30f, 30f, 10f, 10f), attachedToBody = false)
            grid.addFixture(fixture1)
            grid.addFixture(fixture2)

            val visited = mutableListOf<IFixture>()

            // When
            grid.forEachFixture(1, 1, { fixture, _ -> visited.add(fixture) })

            // Then
            visited shouldContain fixture1
            visited shouldNotContain fixture2
        }

        it("forEachFixture range should invoke action for all fixtures in range") {
            // Given
            val body = mockk<Body>()
            val fixture1 = Fixture(body, TestFixtureType.F1, GameRectangle(10f, 10f, 10f, 10f), attachedToBody = false)
            val fixture2 = Fixture(body, TestFixtureType.F2, GameRectangle(30f, 30f, 10f, 10f), attachedToBody = false)
            grid.addFixture(fixture1)
            grid.addFixture(fixture2)

            val visited = mutableListOf<IFixture>()

            // When
            grid.forEachFixture(1, 1, 3, 3, { fixture, _ -> visited.add(fixture) })

            // Then
            visited shouldContain fixture1
            visited shouldContain fixture2
        }

        it("forEachFixture action can filter inline") {
            // Given
            val body = mockk<Body>()
            val fixture1 = Fixture(body, TestFixtureType.KEEP, GameRectangle(10f, 10f, 10f, 10f), attachedToBody = false)
            val fixture2 = Fixture(body, TestFixtureType.SKIP, GameRectangle(10f, 10f, 10f, 10f), attachedToBody = false)
            grid.addFixture(fixture1)
            grid.addFixture(fixture2)

            val visited = mutableListOf<IFixture>()

            // When
            grid.forEachFixture(1, 1) { fixture, _ -> if (fixture.getType() == TestFixtureType.KEEP) visited.add(fixture); true }

            // Then
            visited shouldContain fixture1
            visited shouldNotContain fixture2
        }

        it("clear should empty reused cells rather than leaving stale contents behind") {
            // given - a cell that will be reused across rebuilds, as the world system does each cycle
            val stale = Body(BodyType.DYNAMIC, 10f, 10f, 10f, 10f)
            grid.addBody(stale)

            // when - clear, then repopulate the same cell with a *different* body. using a different
            // body matters: a cell that `clear` left alone would still list the stale one
            grid.clear()

            val fresh = Body(BodyType.DYNAMIC, 10f, 10f, 10f, 10f)
            grid.addBody(fresh)

            // then
            grid.getBodies(1, 1, outBodies1)
            outBodies1.size shouldBe 1
            outBodies1 shouldContain fresh
            outBodies1 shouldNotContain stale

            val visited = mutableListOf<IBody>()
            grid.forEachBody(1, 1) { b, _ -> visited.add(b); true }
            visited.size shouldBe 1
            visited shouldContain fresh
        }

        it("occupancy tracks live contents, not the kept cells") {
            // given - a body far from the origin, as the world system sees once the camera has moved on
            grid.addBody(Body(BodyType.DYNAMIC, 1000f, 1000f, 10f, 10f))
            grid.getOccupiedBodyCellCount() shouldBe 4

            // when - cleared and rebuilt somewhere else entirely, cycle after cycle
            repeat(20) { i ->
                grid.clear()
                grid.addBody(Body(BodyType.DYNAMIC, i * 100f, i * 100f, 10f, 10f))
            }

            // then
            grid.getOccupiedBodyCellCount() shouldBe 4
        }

        fun gridBody(x: Float, y: Float, width: Float, height: Float) = Body(
            type = BodyType.DYNAMIC,
            x = x,
            y = y,
            width = width,
            height = height
        )

        fun gridFixture(type: IFixtureType, x: Float, y: Float, width: Float, height: Float) = Fixture(
            body = mockk<Body>(),
            type = type,
            rawShape = GameRectangle(
                x = x,
                y = y,
                width = width,
                height = height
            ),
            attachedToBody = false
        )

        it("lists the bodies and the fixtures of a cell in insertion order") {
            // given
            val bodies = (1..3).map { gridBody(10f, 10f, 10f, 10f) }
            val fixtures = (1..3).map { gridFixture(TestFixtureType.F, 10f, 10f, 10f, 10f) }

            // when
            bodies.forEach { grid.addBody(it) }
            fixtures.forEach { grid.addFixture(it) }

            // then
            val visitedBodies = mutableListOf<IBody>()
            grid.forEachBody(1, 1) { b, _ -> visitedBodies.add(b); true }
            visitedBodies shouldBe bodies
            val visitedFixtures = mutableListOf<IFixture>()
            grid.forEachFixture(1, 1) { f, _ -> visitedFixtures.add(f); true }
            visitedFixtures shouldBe fixtures
        }

        it("visits a body or a fixture of many cells once per range query, in the order of its first cell") {
            // given - the first one covers 3 cells of a row, the others sit in the first and in the second cell
            val wideBody = gridBody(5f, 5f, 20f, 2f)
            val secondCellBody = gridBody(15f, 5f, 2f, 2f)
            val firstCellBody = gridBody(5f, 5f, 2f, 2f)
            val wideFixture = gridFixture(TestFixtureType.F1, 5f, 5f, 20f, 2f)
            val secondCellFixture = gridFixture(TestFixtureType.F2, 15f, 5f, 2f, 2f)
            val firstCellFixture = gridFixture(TestFixtureType.F, 5f, 5f, 2f, 2f)
            listOf(wideBody, secondCellBody, firstCellBody).forEach { grid.addBody(it) }
            listOf(wideFixture, secondCellFixture, firstCellFixture).forEach { grid.addFixture(it) }

            // when
            val visitedBodies = mutableListOf<IBody>()
            grid.forEachBody(0, 0, 2, 0) { b, _ -> visitedBodies.add(b); true }
            val visitedFixtures = mutableListOf<IFixture>()
            grid.forEachFixture(0, 0, 2, 0) { f, _ -> visitedFixtures.add(f); true }

            // then
            visitedBodies shouldBe listOf(wideBody, firstCellBody, secondCellBody)
            visitedFixtures shouldBe listOf(wideFixture, firstCellFixture, secondCellFixture)
        }

        it("lists a cell in the order of the adds after a clear, when the cell is reused") {
            // given
            val first = gridBody(10f, 10f, 10f, 10f)
            val second = gridBody(10f, 10f, 10f, 10f)
            val firstFixture = gridFixture(TestFixtureType.F1, 10f, 10f, 10f, 10f)
            val secondFixture = gridFixture(TestFixtureType.F2, 10f, 10f, 10f, 10f)
            grid.addBody(first)
            grid.addBody(second)
            grid.addFixture(firstFixture)
            grid.addFixture(secondFixture)

            // when
            grid.clear()
            grid.addBody(second)
            grid.addBody(first)
            grid.addFixture(secondFixture)
            grid.addFixture(firstFixture)

            // then
            val visitedBodies = mutableListOf<IBody>()
            grid.forEachBody(1, 1) { b, _ -> visitedBodies.add(b); true }
            visitedBodies shouldBe listOf(second, first)
            val visitedFixtures = mutableListOf<IFixture>()
            grid.forEachFixture(1, 1) { f, _ -> visitedFixtures.add(f); true }
            visitedFixtures shouldBe listOf(secondFixture, firstFixture)
        }

        it("clear keeps the cells for the next fill of the same place") {
            // given
            fun fill() {
                val body = gridBody(
                    x = 0f,
                    y = 0f,
                    width = 25f,
                    height = 25f
                )
                grid.addBody(body)
                val fixture = gridFixture(
                    type = TestFixtureType.F1,
                    x = 0f,
                    y = 0f,
                    width = 25f,
                    height = 25f
                )
                grid.addFixture(fixture)
            }
            fill()
            val cells = grid.getOccupiedBodyCellCount()

            // when
            grid.clear()

            // then
            grid.getOccupiedBodyCellCount() shouldBe 0
            grid.getOccupiedFixtureCellCount() shouldBe 0
            grid.getKeptBodyCellCount() shouldBe cells
            grid.getKeptFixtureCellCount() shouldBe cells

            // and
            fill()
            grid.getOccupiedBodyCellCount() shouldBe cells
            grid.getKeptBodyCellCount() shouldBe cells
            grid.getKeptFixtureCellCount() shouldBe cells
        }

        it("clear drops the kept cells past the limit while a view crosses a 750x125 level") {
            // given - a full view of 16x14 cells
            val viewCells = 16 * 14
            var mostKept = 0
            var mostCells = 0
            var drops = 0

            // when
            for (row in 0 until 125 step 14) for (column in 0 until 750) {
                val keptBefore = grid.getKeptBodyCellCount()
                grid.clear()
                if (grid.getKeptBodyCellCount() < keptBefore) {
                    drops++
                    grid.getKeptBodyCellCount() shouldBe 0
                }
                mostKept = maxOf(mostKept, grid.getKeptBodyCellCount(), grid.getKeptFixtureCellCount())
                val body = gridBody(
                    x = column * 10f + 1f,
                    y = row * 10f + 1f,
                    width = 158f,
                    height = 138f
                )
                grid.addBody(body)
                val shape = GameRectangle(
                    x = column * 10f + 1f,
                    y = row * 10f + 1f,
                    width = 158f,
                    height = 138f
                )
                val fixture = Fixture(
                    body = fixtureBody,
                    type = TestFixtureType.F,
                    rawShape = shape,
                    attachedToBody = false
                )
                grid.addFixture(fixture)
                grid.getOccupiedBodyCellCount() shouldBe viewCells
                mostCells = maxOf(
                    mostCells,
                    grid.getKeptBodyCellCount() + grid.getPooledBodyCellCount(),
                    grid.getKeptFixtureCellCount() + grid.getPooledFixtureCellCount()
                )
            }

            // then - the drops are rare, and the kept and pooled cells together stay near the limit of 1024
            (mostKept <= 1024) shouldBe true
            (mostCells <= 1024 + viewCells) shouldBe true
            (drops in 1..200) shouldBe true
        }

        it("clear keeps no reference to a body or a fixture") {
            // given - the references are made in a function, so that no local holds the objects
            fun fillAndQuery(): kotlin.Array<WeakReference<Any>> {
                val body = gridBody(
                    x = 10f,
                    y = 10f,
                    width = 10f,
                    height = 10f
                )
                val shape = GameRectangle(
                    x = 10f,
                    y = 10f,
                    width = 10f,
                    height = 10f
                )
                val fixture = Fixture(
                    body = body,
                    type = TestFixtureType.F,
                    rawShape = shape,
                    attachedToBody = false
                )
                grid.addBody(body)
                grid.addFixture(fixture)
                grid.forEachBody(
                    minX = 0,
                    minY = 0,
                    maxX = 2,
                    maxY = 2
                ) { _, _ -> true }
                grid.forEachFixture(
                    minX = 0,
                    minY = 0,
                    maxX = 2,
                    maxY = 2
                ) { _, _ -> true }
                return arrayOf(WeakReference(body), WeakReference(fixture))
            }
            val references = fillAndQuery()

            // when
            grid.clear()
            var tries = 0
            while (references.any { it.get() != null } && tries++ < 50) {
                System.gc()
                Thread.sleep(10)
            }

            // then
            grid.getKeptBodyCellCount() shouldBe 1
            references.all { it.get() == null } shouldBe true
        }

        it("gives the same results in the same order as a new container over many clears, moves and queries") {
            // given
            val random = Random(780)
            val bodies = (0 until 60).map {
                gridBody(
                    x = 0f,
                    y = 0f,
                    width = 1f + random.nextInt(45),
                    height = 1f + random.nextInt(45)
                )
            }
            val fixtures = (0 until 60).map {
                val shape = GameRectangle(
                    x = 0f,
                    y = 0f,
                    width = 1f + random.nextInt(45),
                    height = 1f + random.nextInt(45)
                )
                shape to Fixture(
                    body = fixtureBody,
                    type = TestFixtureType.F,
                    rawShape = shape,
                    attachedToBody = false
                )
            }
            var originX = -2000f
            var drops = 0
            var results = 0

            repeat(3000) { step ->
                // when - all of them move with a slow origin that goes from negative to positive cells and back
                originX += if (step < 1500) 5f else -5f
                val keptBefore = grid.getKeptBodyCellCount()
                grid.clear()
                if (grid.getKeptBodyCellCount() < keptBefore) drops++
                val fresh = SimpleGridWorldContainer(ppm)
                bodies.shuffled(random).take(random.nextInt(61)).forEach {
                    it.setPosition(
                        x = originX + random.nextInt(200),
                        y = random.nextInt(200) - 100f
                    )
                    grid.addBody(it)
                    fresh.addBody(it)
                }
                fixtures.shuffled(random).take(random.nextInt(61)).forEach { (shape, fixture) ->
                    shape.setPosition(
                        x = originX + random.nextInt(200),
                        y = random.nextInt(200) - 100f
                    )
                    grid.addFixture(fixture)
                    fresh.addFixture(fixture)
                }

                // then
                repeat(6) { query ->
                    val minX = (originX / ppm).toInt() + random.nextInt(26) - 3
                    val minY = random.nextInt(26) - 13
                    val maxX = minX + random.nextInt(6)
                    val maxY = minY + random.nextInt(6)
                    val limit = if (query % 2 == 0) Int.MAX_VALUE else 1 + random.nextInt(4)
                    fun visits(container: IWorldContainer): List<Any> {
                        val visited = mutableListOf<Any>()
                        fun visit(value: Any): Boolean {
                            visited.add(value)
                            return visited.size % limit != 0
                        }
                        val bodiesInRange = container.forEachBody(
                            minX = minX,
                            minY = minY,
                            maxX = maxX,
                            maxY = maxY
                        ) { body, _ -> visit(body) }
                        visited.add(bodiesInRange)
                        val fixturesInRange = container.forEachFixture(
                            minX = minX,
                            minY = minY,
                            maxX = maxX,
                            maxY = maxY
                        ) { fixture, _ -> visit(fixture) }
                        visited.add(fixturesInRange)
                        val bodiesInCell = container.forEachBody(
                            x = minX,
                            y = minY
                        ) { body, _ -> visit(body) }
                        visited.add(bodiesInCell)
                        val fixturesInCell = container.forEachFixture(
                            x = minX,
                            y = minY
                        ) { fixture, _ -> visit(fixture) }
                        visited.add(fixturesInCell)
                        return visited
                    }
                    val expected = visits(fresh)
                    val actual = visits(grid)
                    results += expected.size - 4
                    (actual == expected) shouldBe true
                }
            }

            // then - the run crossed the limit, and the queries found things
            (drops > 0) shouldBe true
            (results > 10_000) shouldBe true
        }

        it("forEachFixture stops early when action returns false") {
            // Given
            val body = mockk<Body>()
            val fixtures = (1..5).map { Fixture(body, TestFixtureType.F, GameRectangle(10f, 10f, 10f, 10f), attachedToBody = false) }
            fixtures.forEach { grid.addFixture(it) }

            val visited = mutableListOf<IFixture>()

            // When - stop after first fixture
            val result = grid.forEachFixture(1, 1) { fixture, _ ->
                visited.add(fixture)
                false
            }

            // Then
            result shouldBe false
            visited.size shouldBe 1
        }
    }
})
