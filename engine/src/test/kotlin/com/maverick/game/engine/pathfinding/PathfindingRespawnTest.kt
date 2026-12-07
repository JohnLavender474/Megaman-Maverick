package com.maverick.game.engine.pathfinding

import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.MockGameEntity
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import java.util.concurrent.Callable
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class PathfindingRespawnTest : DescribeSpec({

    val writer = IPathWriter { out ->
        out.addStep(column = 0, row = 0, move = PathMove.FLY)
        out.addStep(column = 1, row = 0, move = PathMove.NONE)
    }

    describe("PathfindingComponent") {
        it("starts a new spawn with no path") {
            val strategy = object : IPathStrategy {
                override fun search() = Callable { writer }
            }
            var consumed = 0
            val entity = MockGameEntity()
            entity.addComponent(PathfindingComponent(strategy, { consumed++ }))
            val system = SimplePathfindingSystem()
            val engine = GameEngine()
            engine.systems.add(system)
            system.on = true

            engine.spawn(entity)
            engine.update(1f)
            engine.update(0f)
            consumed shouldBe 1

            engine.destroy(entity)
            engine.update(0f)
            engine.spawn(entity)
            engine.update(0f)
            engine.update(0f)

            consumed shouldBe 1
        }

        it("starts a new spawn with a full search interval") {
            var searches = 0
            val strategy = object : IPathStrategy {
                override fun search(): Callable<IPathWriter> {
                    searches++
                    return Callable { writer }
                }
            }
            val entity = MockGameEntity()
            entity.addComponent(PathfindingComponent(strategy, {}))
            val system = SimplePathfindingSystem()
            val engine = GameEngine()
            engine.systems.add(system)
            system.on = true

            engine.spawn(entity)
            engine.update(1f)
            searches shouldBe 1
            engine.update(0.6f * PathfindingComponent.DEFAULT_UPDATE_INTERVAL)

            engine.destroy(entity)
            engine.update(0f)
            engine.spawn(entity)
            engine.update(0f)
            engine.update(0.6f * PathfindingComponent.DEFAULT_UPDATE_INTERVAL)

            searches shouldBe 1
        }
    }

    describe("AsyncPathfindingSystem") {
        it("drops the search of an entity that leaves, so its next spawn gets no old path") {
            val started = CountDownLatch(1)
            val release = CountDownLatch(1)
            val finished = CountDownLatch(1)
            val strategy = object : IPathStrategy {
                override fun search() = object : Callable<IPathWriter> {
                    override fun call(): IPathWriter {
                        started.countDown()
                        try {
                            release.await(5, TimeUnit.SECONDS)
                        } finally {
                            finished.countDown()
                        }
                        return writer
                    }
                }
            }
            var consumed = 0
            val entity = MockGameEntity()
            entity.addComponent(PathfindingComponent(strategy, { consumed++ }))
            val system = AsyncPathfindingSystem()
            val engine = GameEngine()
            engine.systems.add(system)
            system.on = true

            engine.spawn(entity)
            engine.update(1f)
            started.await(5, TimeUnit.SECONDS) shouldBe true
            engine.destroy(entity)
            engine.update(0f)
            release.countDown()
            finished.await(5, TimeUnit.SECONDS) shouldBe true
            Thread.sleep(20)
            repeat(3) { engine.update(0f) }
            engine.spawn(entity)
            repeat(3) { engine.update(0f) }
            system.dispose()

            consumed shouldBe 0
        }
    }
})
