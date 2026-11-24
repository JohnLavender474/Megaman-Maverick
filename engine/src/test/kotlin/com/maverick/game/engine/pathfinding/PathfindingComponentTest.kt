package com.maverick.game.engine.pathfinding

import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.MockGameEntity
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import java.util.concurrent.Callable
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class PathfindingComponentTest : DescribeSpec({

    val writer = IPathWriter { out ->
        out.addStep(column = 2, row = 3, move = PathMove.WALK)
        out.addStep(column = 3, row = 3, move = PathMove.NONE)
        out.goalColumn = 3
        out.goalRow = 3
    }

    class InlineStrategy(override val runsInline: Boolean) : IPathStrategy {
        override fun search() = Callable { writer }
    }

    describe("PathfindingComponent") {
        it("gives no result before the first apply") {
            PathfindingComponent(InlineStrategy(runsInline = true), {}).result.shouldBeNull()
        }

        it("applies a writer to its result and counts the search") {
            val component = PathfindingComponent(InlineStrategy(runsInline = true), {})
            component.apply(writer)

            val result = component.result.shouldNotBeNull()
            result.size shouldBe 2
            result[0].column shouldBe 2
            result[0].move shouldBe PathMove.WALK
            result[1].move shouldBe PathMove.NONE
            result.goalColumn shouldBe 3
            result.searchCount shouldBe 1

            component.apply(writer)
            component.result.shouldNotBeNull().searchCount shouldBe 2
            component.result.shouldNotBeNull().size shouldBe 2
        }

        it("clears the old steps before the writer writes") {
            val component = PathfindingComponent(InlineStrategy(runsInline = true), {})
            component.apply(writer)
            component.apply(IPathWriter { })

            val result = component.result.shouldNotBeNull()
            result.size shouldBe 0
        }

        it("gives no result after a reset, and keeps the search count for the next apply") {
            val component = PathfindingComponent(InlineStrategy(runsInline = true), {})
            component.apply(writer)
            component.reset()
            component.result.shouldBeNull()

            component.apply(writer)
            component.result.shouldNotBeNull().searchCount shouldBe 2
        }
    }

    listOf<Pair<String, () -> AbstractPathfindingSystem>>(
        "SimplePathfindingSystem" to { SimplePathfindingSystem() },
        "AsyncPathfindingSystem with an inline strategy" to { AsyncPathfindingSystem() }
    ).forEach { (name, create) ->
        describe(name) {
            it("gives the result of the search to the consumer on the next update") {
                val consumed = ArrayList<PathResult>()
                val component = PathfindingComponent(InlineStrategy(runsInline = true), { consumed.add(it) })
                val entity = MockGameEntity()
                entity.addComponent(component)
                val system = create()
                val engine = GameEngine()
                engine.systems.add(system)
                system.on = true

                engine.spawn(entity)
                engine.update(1f)
                consumed.size shouldBe 0
                engine.update(0f)
                system.dispose()

                consumed.size shouldBe 1
                consumed[0] shouldBeSameInstanceAs component.result
                consumed[0].size shouldBe 2
                consumed[0][1].column shouldBe 3
            }
        }
    }

    describe("AsyncPathfindingSystem with a worker strategy") {
        fun engineWith(component: PathfindingComponent, system: AsyncPathfindingSystem): GameEngine {
            val entity = MockGameEntity()
            entity.addComponent(component)
            val engine = GameEngine()
            engine.systems.add(system)
            system.on = true
            engine.spawn(entity)
            return engine
        }

        it("runs the search on a worker and the writer on the updating thread") {
            val mainThread = Thread.currentThread()
            var searchThread: Thread? = null
            var writerThread: Thread? = null
            val strategy = object : IPathStrategy {
                override fun search() = Callable {
                    searchThread = Thread.currentThread()
                    IPathWriter { out ->
                        writerThread = Thread.currentThread()
                        writer.writeTo(out)
                    }
                }
            }
            val component = PathfindingComponent(strategy, {})
            val system = AsyncPathfindingSystem()
            val engine = engineWith(component, system)

            engine.update(1f)
            repeat(100) { if (component.result == null) { Thread.sleep(5); engine.update(0f) } }
            system.dispose()

            component.result.shouldNotBeNull().size shouldBe 2
            (searchThread !== mainThread) shouldBe true
            writerThread shouldBeSameInstanceAs mainThread
        }

        it("never runs the writer of a search that timed out") {
            val release = CountDownLatch(1)
            val finished = CountDownLatch(1)
            var written = 0
            val strategy = object : IPathStrategy {
                override fun search() = Callable {
                    try {
                        release.await(5, TimeUnit.SECONDS)
                    } finally {
                        finished.countDown()
                    }
                    IPathWriter { written++ }
                }
            }
            val component = PathfindingComponent(strategy, {})
            component.intervalTimer.resetDuration(100f)
            val system = AsyncPathfindingSystem(TimeoutParams(timeout = 10L, timeoutUnit = TimeUnit.MILLISECONDS))
            val engine = engineWith(component, system)

            engine.update(0f)
            component.intervalTimer.setToEnd()
            engine.update(0f)
            Thread.sleep(30)
            engine.update(0f)
            release.countDown()
            finished.await(5, TimeUnit.SECONDS)
            Thread.sleep(20)
            repeat(3) { engine.update(0f) }
            system.dispose()

            written shouldBe 0
            component.result.shouldBeNull()
        }
    }
})
