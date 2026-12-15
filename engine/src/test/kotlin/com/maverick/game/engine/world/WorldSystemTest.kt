package com.maverick.game.engine.world

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.MockGameEntity
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.diagnostics.RuntimeDiagnostics
import com.maverick.game.engine.world.body.*
import com.maverick.game.engine.world.collisions.ICollisionHandler
import com.maverick.game.engine.world.contacts.IContactFilter
import com.maverick.game.engine.world.contacts.IContactListener
import com.maverick.game.engine.world.container.IWorldContainer
import com.maverick.game.engine.world.container.SimpleGridWorldContainer
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.mockk.mockk
import io.mockk.verify
import java.io.File

class WorldSystemTest : DescribeSpec({
    val mockContactListener = mockk<IContactListener>(relaxed = true)
    val mockWorldContainer = mockk<IWorldContainer>(relaxed = true)
    val mockCollisionHandler = mockk<ICollisionHandler>(relaxed = true)
    val fixedStep = 0.02f

    lateinit var body: Body
    lateinit var worldSystem: WorldSystem

    val outVec = Vector2()

    beforeEach {
        body = Body(BodyType.DYNAMIC)
        val bodyComponent = BodyComponent(body)
        val entity = MockGameEntity().apply { addComponent(bodyComponent) }

        worldSystem = WorldSystem(
            ppm = 1,
            fixedStep = fixedStep,
            worldContainerSupplier = { mockWorldContainer },
            contactListener = mockContactListener,
            collisionHandler = mockCollisionHandler,
            contactFilter = object : IContactFilter {
                override fun shouldProceedFiltering(fixture: IFixture): Boolean {
                    return true
                }

                override fun filter(fixture1: IFixture, fixture2: IFixture): Boolean {
                    return true
                }
            }
        )

        worldSystem.add(entity)
    }

    it("entity not qualify or be added") {
        worldSystem.qualifies(MockGameEntity()) shouldBe false
        worldSystem.contains(MockGameEntity()) shouldBe false
    }

    it("should add body and fixtures to world container correctly") {
        val fixture = Fixture(body, TestFixtureType.TYPE, GameRectangle())
        body.addFixture(fixture)

        worldSystem.update(fixedStep)

        verify { mockWorldContainer.addBody(body) }
        verify { mockWorldContainer.addFixture(fixture) }
    }

    it("should process physics correctly - 1") {
        body.physics.gravity.set(-0.5f, -1f)
        worldSystem.update(fixedStep)

        // gravity is now multiplied by delta before being added to velocity:
        //   velocity_after = gravity * dt
        //   position_after = velocity_after * dt = gravity * dt^2
        body.getX() shouldBe -0.5f * fixedStep * fixedStep
        body.getY() shouldBe -1f * fixedStep * fixedStep
    }

    it("should process physics correctly - 2") {
        body.physics.velocity.set(5f, 10f)
        body.physics.gravity.set(-0.5f, -1f)
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        worldSystem.update(fixedStep)

        // velocity_after = initial_velocity + gravity * dt
        // position_after = velocity_after * dt
        val pos = body.getPosition(outVec)
        pos.x shouldBe (5f + (-0.5f * fixedStep)) * fixedStep
        pos.y shouldBe (10f + (-1f * fixedStep)) * fixedStep
    }

    it("should filter contacts correctly") {
        val fixture1 = Fixture(mockk(), TestFixtureType.TYPE1, mockk(), drawingColor = Color.RED)
        val fixture2 = Fixture(mockk(), TestFixtureType.TYPE2, mockk(), drawingColor = Color.RED)
        val filterMap = ObjectMap<IFixtureType, ObjectSet<IFixtureType>>().apply {
            put(TestFixtureType.TYPE1, objectSetOf(TestFixtureType.TYPE2))
        }

        val filteredSystem = WorldSystem(
            ppm = 1,
            fixedStep = fixedStep,
            worldContainerSupplier = { mockWorldContainer },
            contactListener = mockContactListener,
            collisionHandler = mockCollisionHandler,
            contactFilter = object : IContactFilter {
                override fun shouldProceedFiltering(fixture: IFixture): Boolean {
                    return filterMap.containsKey(fixture.getType())
                }

                override fun filter(fixture1: IFixture, fixture2: IFixture): Boolean {
                    return (filterMap.get(fixture1.getType())?.contains(fixture2.getType()) == true ||
                        filterMap.get(fixture2.getType())?.contains(fixture1.getType()) == true)
                }
            }
        )

        filteredSystem.filterContact(fixture1, fixture2) shouldBe true
        filteredSystem.filterContact(fixture1, fixture1) shouldBe false
    }

    it("should update fixture positions correctly - 1") {
        val fixture = Fixture(body, TestFixtureType.TYPE, GameRectangle()).apply {
            offsetFromBodyAttachment.set(5f, 5f)
        }
        body.addFixture(fixture)
        worldSystem.update(fixedStep)
        fixture.getShape().getCenter(outVec) shouldBe Vector2(5f, 5f)
    }

    it("should update fixture positions correctly - 2") {
        body.setCenter(5f, 5f)
        val fixture = Fixture(body, TestFixtureType.TYPE, GameRectangle()).apply {
            offsetFromBodyAttachment.set(5f, 5f)
        }
        body.addFixture(fixture)
        worldSystem.update(fixedStep)
        fixture.getShape().getCenter(outVec) shouldBe Vector2(10f, 10f)
    }

    it("throws when the container holds a fixture that the cycle did not insert") {
        // given
        val container = SimpleGridWorldContainer(ppm = 1)
        val outsider = Body(BodyType.STATIC, width = 2f, height = 2f)
        val outsiderFixture = Fixture(outsider, TestFixtureType.TYPE, GameRectangle(0f, 0f, 2f, 2f))
        var added = false
        val system = WorldSystem(
            ppm = 1,
            fixedStep = fixedStep,
            worldContainerSupplier = { container },
            contactListener = mockContactListener,
            collisionHandler = mockCollisionHandler,
            contactFilter = object : IContactFilter {
                override fun shouldProceedFiltering(fixture: IFixture) = true

                override fun filter(fixture1: IFixture, fixture2: IFixture): Boolean {
                    if (!added) {
                        added = true
                        container.addFixture(outsiderFixture)
                    }
                    return fixture1 !== fixture2
                }
            }
        )
        repeat(2) {
            val inside = Body(BodyType.STATIC, width = 2f, height = 2f)
            inside.addFixture(Fixture(inside, TestFixtureType.TYPE, GameRectangle(0f, 0f, 2f, 2f)))
            system.add(MockGameEntity().apply { addComponent(BodyComponent(inside)) })
        }

        // when, then
        shouldThrow<IllegalStateException> { system.update(fixedStep) }.message shouldContain
            "which this cycle did not insert"
    }

    describe("collision resolution") {

        fun freeBody(type: BodyType, x: Float, y: Float, width: Float, height: Float) =
            Body(type, x, y, width, height).apply {
                physics.gravityOn = false
                physics.applyFrictionX = false
                physics.applyFrictionY = false
            }

        fun resolutionWorld(handler: ICollisionHandler) = WorldSystem(
            ppm = 1,
            fixedStep = fixedStep,
            worldContainerSupplier = SimpleGridWorldContainer(ppm = 1).let { container -> { container } },
            contactListener = mockContactListener,
            collisionHandler = handler,
            contactFilter = object : IContactFilter {
                override fun shouldProceedFiltering(fixture: IFixture) = false

                override fun filter(fixture1: IFixture, fixture2: IFixture) = false
            }
        )

        it("skips static bodies and finds a body that the handler moved toward the resolved body") {
            // given
            val names = HashMap<IBody, String>()
            val calls = ArrayList<String>()
            val a = freeBody(BodyType.DYNAMIC, 0f, 10f, 1f, 1f)
            val d = freeBody(BodyType.STATIC, 0.5f, 10.5f, 1f, 1f)
            val c = freeBody(BodyType.DYNAMIC, 0f, 0f, 1.5f, 1f)
            val b = freeBody(BodyType.STATIC, 2.2f, 0f, 1f, 1f)
            val system = resolutionWorld(object : ICollisionHandler {
                override fun handleCollision(body1: IBody, body2: IBody): Boolean {
                    calls.add("${names[body1]} ${names[body2]}")
                    if (calls.size == 1) b.translate(-0.8f, 0f)
                    return false
                }
            })
            listOf(a to "a", d to "d", c to "c", b to "b").forEach { (body, name) ->
                names[body] = name
                system.add(MockGameEntity().apply { addComponent(BodyComponent(body)) })
            }

            // when
            system.update(fixedStep)

            // then
            calls shouldBe listOf("a d", "c b")
        }

        it("calls the handler once for a pair that shares many cells") {
            // given
            val calls = ArrayList<Pair<IBody, IBody>>()
            val dynamic = freeBody(BodyType.DYNAMIC, 0.5f, 0.5f, 2f, 2f)
            val static = freeBody(BodyType.STATIC, 0f, 0f, 3f, 3f)
            val system = resolutionWorld(object : ICollisionHandler {
                override fun handleCollision(body1: IBody, body2: IBody): Boolean {
                    calls.add(body1 to body2)
                    return false
                }
            })
            listOf(dynamic, static).forEach { body ->
                system.add(MockGameEntity().apply { addComponent(BodyComponent(body)) })
            }

            // when
            system.update(fixedStep)

            // then
            calls shouldBe listOf<Pair<IBody, IBody>>(dynamic to static)
        }
    }

    describe("container after the frame") {

        it("holds the fixtures that are active after the last cycle, also on a body with collision off") {
            // given
            val container = SimpleGridWorldContainer(ppm = 1)
            val system = WorldSystem(
                ppm = 1,
                fixedStep = fixedStep,
                worldContainerSupplier = { container },
                contactListener = mockContactListener,
                collisionHandler = mockCollisionHandler,
                contactFilter = object : IContactFilter {
                    override fun shouldProceedFiltering(fixture: IFixture) = false

                    override fun filter(fixture1: IFixture, fixture2: IFixture) = false
                }
            )
            val turnsOff = Body(BodyType.STATIC, 0f, 0f, 0.5f, 0.5f)
            val turnsOffFixture = Fixture(turnsOff, TestFixtureType.TYPE, GameRectangle(0f, 0f, 0.5f, 0.5f))
            turnsOff.addFixture(turnsOffFixture)
            turnsOff.postProcess.put("turn off") { turnsOffFixture.setActive(false) }
            val noCollision = Body(BodyType.STATIC, 0f, 0f, 0.5f, 0.5f)
            noCollision.physics.collisionOn = false
            val noCollisionFixture = Fixture(noCollision, TestFixtureType.TYPE, GameRectangle(0f, 0f, 0.5f, 0.5f))
            noCollision.addFixture(noCollisionFixture)
            listOf(turnsOff, noCollision).forEach { body ->
                system.add(MockGameEntity().apply { addComponent(BodyComponent(body)) })
            }

            // when
            system.update(fixedStep)

            // then
            val fixtures = ArrayList<IFixture>()
            container.getFixtures(0, 0, fixtures)
            fixtures shouldBe listOf<IFixture>(noCollisionFixture)
            val bodies = ArrayList<IBody>()
            container.getBodies(0, 0, bodies)
            bodies shouldBe listOf<IBody>(turnsOff)
        }
    }

    describe("collision off") {

        class CollisionRig(
            beginContactAction: (IFixture, IFixture) -> Unit = { _, _ -> }
        ) {
            val collisions = ArrayList<Pair<IBody, IBody>>()
            val begins = ArrayList<Pair<IBody, IBody>>()
            private val container = SimpleGridWorldContainer(ppm = 1)
            val system = WorldSystem(
                ppm = 1,
                fixedStep = fixedStep,
                worldContainerSupplier = { container },
                contactListener = object : IContactListener {
                    override fun beginContact(fixture1: IFixture, fixture2: IFixture, delta: Float) {
                        begins.add((fixture1 as Fixture).body to (fixture2 as Fixture).body)
                        beginContactAction(fixture1, fixture2)
                    }

                    override fun continueContact(fixture1: IFixture, fixture2: IFixture, delta: Float) = Unit

                    override fun endContact(fixture1: IFixture, fixture2: IFixture, delta: Float) = Unit
                },
                collisionHandler = object : ICollisionHandler {
                    override fun handleCollision(body1: IBody, body2: IBody): Boolean {
                        collisions.add(body1 to body2)
                        return false
                    }
                },
                contactFilter = object : IContactFilter {
                    override fun shouldProceedFiltering(fixture: IFixture) = fixture.getType() == TestFixtureType.TYPE1

                    override fun filter(fixture1: IFixture, fixture2: IFixture) = fixture1 !== fixture2
                }
            )

            fun add(
                type: BodyType,
                fixtureType: IFixtureType,
                collisionOn: Boolean = true
            ): Body {
                val body = Body(
                    type = type,
                    x = 0f,
                    y = 0f,
                    width = 1f,
                    height = 1f
                )
                body.physics.collisionOn = collisionOn
                body.addFixture(
                    Fixture(
                        body = body,
                        type = fixtureType,
                        rawShape = GameRectangle(
                            x = 0f,
                            y = 0f,
                            width = 1f,
                            height = 1f
                        )
                    )
                )
                system.add(MockGameEntity().apply { addComponent(BodyComponent(body)) })
                return body
            }
        }

        it("is not a candidate of the resolve query of another body") {
            // given
            val rig = CollisionRig()
            rig.add(
                type = BodyType.DYNAMIC,
                fixtureType = TestFixtureType.TYPE2
            )
            rig.add(
                type = BodyType.STATIC,
                fixtureType = TestFixtureType.TYPE2,
                collisionOn = false
            )

            // when
            rig.system.update(fixedStep)

            // then
            rig.collisions shouldBe emptyList()
        }

        it("is a candidate of the resolve query of another body when it is on") {
            // given
            val rig = CollisionRig()
            val mover = rig.add(
                type = BodyType.DYNAMIC,
                fixtureType = TestFixtureType.TYPE2
            )
            val block = rig.add(
                type = BodyType.STATIC,
                fixtureType = TestFixtureType.TYPE2
            )

            // when
            rig.system.update(fixedStep)

            // then
            rig.collisions shouldBe listOf<Pair<IBody, IBody>>(mover to block)
        }

        it("runs no resolve query of its own") {
            // given
            val rig = CollisionRig()
            rig.add(
                type = BodyType.DYNAMIC,
                fixtureType = TestFixtureType.TYPE2,
                collisionOn = false
            )
            rig.add(
                type = BodyType.STATIC,
                fixtureType = TestFixtureType.TYPE2
            )

            // when
            rig.system.update(fixedStep)

            // then
            rig.collisions shouldBe emptyList()
        }

        it("keeps the contacts of its fixtures, as the searching fixture and as a candidate") {
            // given
            val searchingOff = CollisionRig()
            val searching = searchingOff.add(
                type = BodyType.STATIC,
                fixtureType = TestFixtureType.TYPE1,
                collisionOn = false
            )
            val passive = searchingOff.add(
                type = BodyType.STATIC,
                fixtureType = TestFixtureType.TYPE2
            )
            val passiveOff = CollisionRig()
            val searchingOn = passiveOff.add(
                type = BodyType.STATIC,
                fixtureType = TestFixtureType.TYPE1
            )
            val passiveOffBody = passiveOff.add(
                type = BodyType.STATIC,
                fixtureType = TestFixtureType.TYPE2,
                collisionOn = false
            )

            // when
            searchingOff.system.update(fixedStep)
            passiveOff.system.update(fixedStep)

            // then
            searchingOff.begins shouldBe listOf<Pair<IBody, IBody>>(searching to passive)
            passiveOff.begins shouldBe listOf<Pair<IBody, IBody>>(searchingOn to passiveOffBody)
        }

        it("joins the resolve queries in the cycle after a contact listener turns it on") {
            // given
            lateinit var block: Body
            val rig = CollisionRig(beginContactAction = { _, _ -> block.physics.collisionOn = true })
            val mover = rig.add(
                type = BodyType.DYNAMIC,
                fixtureType = TestFixtureType.TYPE1
            )
            block = rig.add(
                type = BodyType.STATIC,
                fixtureType = TestFixtureType.TYPE2,
                collisionOn = false
            )

            // when
            rig.system.update(fixedStep)
            val firstCycle = ArrayList(rig.collisions)
            rig.collisions.clear()
            rig.system.update(fixedStep)

            // then
            firstCycle shouldBe emptyList()
            rig.collisions shouldBe listOf<Pair<IBody, IBody>>(mover to block)
        }
    }

    describe("cell lines") {

        fun beginsOf(passiveShape: GameRectangle, searchingShape: GameRectangle): List<String> {
            val container = SimpleGridWorldContainer(ppm = 1)
            val begins = ArrayList<Pair<IFixture, IFixture>>()
            val system = WorldSystem(
                ppm = 1,
                fixedStep = fixedStep,
                worldContainerSupplier = { container },
                contactListener = object : IContactListener {
                    override fun beginContact(fixture1: IFixture, fixture2: IFixture, delta: Float) {
                        begins.add(fixture1 to fixture2)
                    }

                    override fun continueContact(fixture1: IFixture, fixture2: IFixture, delta: Float) = Unit

                    override fun endContact(fixture1: IFixture, fixture2: IFixture, delta: Float) = Unit
                },
                collisionHandler = mockCollisionHandler,
                contactFilter = object : IContactFilter {
                    override fun shouldProceedFiltering(fixture: IFixture) = fixture.getType() == TestFixtureType.TYPE1

                    override fun filter(fixture1: IFixture, fixture2: IFixture) = fixture1 !== fixture2
                }
            )
            val passiveBody = Body(BodyType.STATIC)
            val passive = Fixture(passiveBody, TestFixtureType.TYPE2, passiveShape, attachedToBody = false)
            passiveBody.addFixture(passive)
            val searchingBody = Body(BodyType.STATIC)
            val searching = Fixture(searchingBody, TestFixtureType.TYPE1, searchingShape, attachedToBody = false)
            searchingBody.addFixture(searching)
            searchingShape.overlaps(passiveShape) shouldBe true
            listOf(passiveBody, searchingBody).forEach { body ->
                system.add(MockGameEntity().apply { addComponent(BodyComponent(body)) })
            }
            system.update(fixedStep)
            fun name(fixture: IFixture) = if (fixture === searching) "searching" else "passive"
            return begins.map { (fixture1, fixture2) -> "${name(fixture1)} ${name(fixture2)}" }
        }

        it("finds a passive fixture whose min the insert moves up past a cell line") {
            // given
            val passive = GameRectangle(-2.0000005f, 0f, 1.0000005f, 1f)
            val searching = GameRectangle(-3f, 0f, 0.9999998f, 1f)

            // when
            val begins = beginsOf(passive, searching)

            // then
            begins shouldBe listOf("searching passive")
        }

        it("finds a passive fixture whose max the insert moves down past a cell line") {
            // given
            val passive = GameRectangle(1f, 0f, 1.0000005f, 1f)
            val searching = GameRectangle(2.0000002f, 0f, 0.9999998f, 1f)

            // when
            val begins = beginsOf(passive, searching)

            // then
            begins shouldBe listOf("searching passive")
        }
    }

    describe("counters") {

        fun counterLines(text: String, frame: Int) = text
            .substringAfter("=== Frame #$frame (")
            .substringBefore("=== Frame #${frame + 1} (")
            .lines()
            .filter { it.startsWith("# ") }
            .associate { it.removePrefix("# ").substringBefore(": ") to it.substringAfter(": ").toLong() }

        fun countersOfFrames(
            frameTimes: List<Float>,
            withLargeBodyCollisionOff: Boolean = false
        ): String {
            val file = File.createTempFile("world-counters", ".txt")
            file.deleteOnExit()
            val diagnostics = RuntimeDiagnostics(file.absolutePath)
            val container = SimpleGridWorldContainer(ppm = 1)
            val system = WorldSystem(
                ppm = 1,
                fixedStep = fixedStep,
                worldContainerSupplier = { container },
                contactListener = mockContactListener,
                collisionHandler = mockCollisionHandler,
                contactFilter = object : IContactFilter {
                    override fun shouldProceedFiltering(fixture: IFixture) = true

                    override fun filter(fixture1: IFixture, fixture2: IFixture) = fixture1 !== fixture2
                },
                diagnostics = diagnostics
            )
            repeat(2) {
                val staticBody = Body(BodyType.STATIC, width = 2f, height = 2f)
                staticBody.addFixture(Fixture(staticBody, TestFixtureType.TYPE, GameRectangle(0f, 0f, 2f, 2f)))
                system.add(MockGameEntity().apply { addComponent(BodyComponent(staticBody)) })
            }
            if (withLargeBodyCollisionOff) {
                val largeBody = Body(
                    type = BodyType.STATIC,
                    width = 8f,
                    height = 8f
                )
                largeBody.physics.collisionOn = false
                largeBody.addFixture(
                    Fixture(
                        body = largeBody,
                        type = TestFixtureType.TYPE,
                        rawShape = GameRectangle(
                            x = 0f,
                            y = 0f,
                            width = 8f,
                            height = 8f
                        )
                    )
                )
                system.add(MockGameEntity().apply { addComponent(BodyComponent(largeBody)) })
            }
            frameTimes.forEach { frameTime ->
                diagnostics.beginFrame()
                system.update(frameTime)
                diagnostics.endFrame()
            }
            diagnostics.dispose()
            val text = file.readText()
            file.delete()
            return text
        }

        it("writes the broad-phase counters of each frame and resets them for the next frame") {
            // when
            val text = countersOfFrames(listOf(fixedStep, fixedStep))

            // then
            val frame0 = counterLines(text, 0)
            frame0 shouldBe counterLines(text, 1)
            frame0.keys.toList() shouldBe listOf(
                WorldSystemCounters.SHAPE_COMPUTATIONS,
                WorldSystemCounters.QUERIES,
                WorldSystemCounters.CANDIDATES,
                WorldSystemCounters.FILTER_CALLS,
                WorldSystemCounters.NARROW_PHASE_TESTS,
                WorldSystemCounters.CONTACTS,
                WorldSystemCounters.SEARCH_ORDER_LOOKUPS,
                WorldSystemCounters.PAIR_LOOKUPS_AND_RECORDS,
                WorldSystemCounters.CYCLES,
                WorldSystemCounters.BODIES_ADDED,
                WorldSystemCounters.BODY_CELLS,
                WorldSystemCounters.FIXTURES_ADDED,
                WorldSystemCounters.FIXTURE_CELLS,
                WorldSystemCounters.LARGE_INSERTS
            )
            frame0[WorldSystemCounters.CYCLES] shouldBe 1L
            frame0[WorldSystemCounters.BODIES_ADDED] shouldBe 2L
            frame0[WorldSystemCounters.BODY_CELLS] shouldBe 18L
            frame0[WorldSystemCounters.FIXTURES_ADDED] shouldBe 2L
            frame0[WorldSystemCounters.FIXTURE_CELLS] shouldBe 18L
            frame0[WorldSystemCounters.LARGE_INSERTS] shouldBe 0L
            frame0[WorldSystemCounters.QUERIES] shouldBe 2L
            frame0[WorldSystemCounters.CANDIDATES] shouldBe 4L
            frame0[WorldSystemCounters.FILTER_CALLS] shouldBe 3L
            frame0[WorldSystemCounters.NARROW_PHASE_TESTS] shouldBe 1L
            frame0[WorldSystemCounters.SHAPE_COMPUTATIONS] shouldBe 2L
            frame0[WorldSystemCounters.CONTACTS] shouldBe 1L
            frame0[WorldSystemCounters.SEARCH_ORDER_LOOKUPS] shouldBe 6L
            frame0[WorldSystemCounters.PAIR_LOOKUPS_AND_RECORDS] shouldBe 2L
        }

        it("counts the fixtures of a body with collision off, and not its body") {
            // when
            val text = countersOfFrames(
                frameTimes = listOf(fixedStep),
                withLargeBodyCollisionOff = true
            )

            // then
            val frame0 = counterLines(text, 0)
            frame0[WorldSystemCounters.BODIES_ADDED] shouldBe 2L
            frame0[WorldSystemCounters.BODY_CELLS] shouldBe 18L
            frame0[WorldSystemCounters.FIXTURES_ADDED] shouldBe 3L
            frame0[WorldSystemCounters.FIXTURE_CELLS] shouldBe 99L
            frame0[WorldSystemCounters.LARGE_INSERTS] shouldBe 1L
        }

        it("sums the counters of all cycles of a frame") {
            // when
            val text = countersOfFrames(listOf(fixedStep, fixedStep * 2.5f))

            // then
            val oneCycle = counterLines(text, 0)
            counterLines(text, 1) shouldBe oneCycle.mapValues { (_, value) -> value * 2 }
        }
    }
})
