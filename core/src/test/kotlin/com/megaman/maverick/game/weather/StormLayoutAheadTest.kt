package com.megaman.maverick.game.weather

import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.oneRegionAtlas
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import java.lang.management.ManagementFactory
import java.util.concurrent.AbstractExecutorService
import java.util.concurrent.CountDownLatch
import java.util.concurrent.ExecutorService
import java.util.concurrent.TimeUnit

private const val PPM = ConstVals.PPM.toFloat()
private const val VIEW_LEFT = 64
private const val VIEW_TOP = -StormSheetLayout.VIEW_HEIGHT
private const val STEP = 1f / 60f

/** Runs a task at once on the calling thread, or holds it until [runHeld] when [holds] is true. */
private class TestLayoutExecutor(var holds: Boolean = false) : AbstractExecutorService() {

    var executed = 0
        private set
    private var held: Runnable? = null
    private var stopped = false

    override fun execute(command: Runnable) {
        executed++
        if (holds) held = command else command.run()
    }

    fun runHeld() {
        val task = held!!
        held = null
        task.run()
    }

    override fun shutdown() {
        stopped = true
    }

    override fun shutdownNow(): MutableList<Runnable> {
        stopped = true
        return mutableListOf()
    }

    override fun isShutdown() = stopped

    override fun isTerminated() = stopped

    override fun awaitTermination(timeout: Long, unit: TimeUnit) = true
}

class StormLayoutAheadTest : DescribeSpec({

    val zone = GameRectangle(0f, 0f, 30f * PPM, 14f * PPM)
    val regions = StormSheetRegions(oneRegionAtlas())

    fun roomRects(): StormRoomRects {
        val field = ShelterField()
        val blocks = mapLayer(ConstKeys.BLOCKS, tileRect(0f, 0f, 30f, 1f), tileRect(14f, 1f, 2f, 3f))
        field.load(tiledMap(blocks), zone, Facing.LEFT)
        val map = StormRoomMap().apply { build(field, zone, Facing.LEFT) }
        return StormRoomRects().apply { build(map = map, field = field) }
    }

    /** A gust that the test steps by hand, as the zone does: [shownTimes] holds the time of each shown frame. */
    class Storm(executor: ExecutorService) {
        val layoutAhead = StormLayoutAhead(executor)
        val time = StormLookTime()
        val shownTimes = mutableListOf<Float>()
        val room = roomRects()
        var playerX = 150f
        var viewLeft = VIEW_LEFT
        var viewTop = VIEW_TOP

        fun frame(gustTime: Float, due: Boolean = true) {
            time.update(StormPhase.GUST, gustTime, StormLookTime.ART_TELEGRAPH, StormLookTime.ART_GUST)
            layoutAhead.refresh(
                viewLeft = viewLeft,
                viewTop = viewTop,
                due = due,
                diagnostics = null,
                takeSnapshot = { frame ->
                    frame.time.copyFrom(time)
                    frame.room = room
                    frame.regions = regions
                    frame.actorGaps.clear()
                    frame.actorGaps.addPlayer(x = playerX, y = -40f, radius = 22f)
                }
            )
            shownTimes.add(layoutAhead.shown.time.frontTime - StormLookTime.ART_TELEGRAPH)
        }

        fun shouldShow(vararg gustTimes: Float) {
            shownTimes.map { Math.round(it * 100f) } shouldBe gustTimes.map { Math.round(it * 100f) }
        }

        fun shouldMatchPlainLayout(gustTime: Float, playerX: Float, viewLeft: Int = this.viewLeft) {
            val plainTime = StormLookTime()
            plainTime.update(StormPhase.GUST, gustTime, StormLookTime.ART_TELEGRAPH, StormLookTime.ART_GUST)
            val layout = StormSheetLayout()
            layout.actorGaps.addPlayer(x = playerX, y = -40f, radius = 22f)
            val quads = StormQuads()
            val shown = layoutAhead.shown
            layout.layOut(
                time = plainTime,
                room = room,
                wind = Facing.LEFT,
                viewLeft = viewLeft,
                viewTop = viewTop,
                margin = shown.margin,
                sunlightEnabled = true,
                quads = quads
            )
            val vertices = StormQuadVertices().apply { set(quads = quads, regions = regions, wind = Facing.LEFT) }
            val floats = quads.size * StormQuadVertices.FLOATS_PER_QUAD
            (quads.size > 0).shouldBeTrue()
            shown.quads.size shouldBe quads.size
            StormSheetLayer.entries.forEach { layer -> shown.quads.start(layer) shouldBe quads.start(layer) }
            shown.vertices.values.copyOf(floats).contentEquals(vertices.values.copyOf(floats)).shouldBeTrue()
        }
    }

    describe("the hand-over") {

        it("lays the first frame out on the caller, then shows each frame one frame after it was asked for") {
            val executor = TestLayoutExecutor()
            val storm = Storm(executor)

            storm.frame(1.0f)
            executor.executed shouldBe 1
            storm.frame(1.1f)
            storm.frame(1.2f)
            storm.frame(1.3f)

            storm.shouldShow(1.0f, 1.0f, 1.1f, 1.2f)
            executor.executed shouldBe 4
        }

        it("lays out the state of the hand-over, not the state while it runs") {
            val executor = TestLayoutExecutor(holds = true)
            val storm = Storm(executor)
            storm.frame(1.1f)

            storm.time.update(StormPhase.GUST, 2f, StormLookTime.ART_TELEGRAPH, StormLookTime.ART_GUST)
            storm.playerX = 200f
            executor.runHeld()
            storm.frame(1.2f)

            storm.shouldShow(1.1f, 1.1f)
            storm.shouldMatchPlainLayout(gustTime = 1.1f, playerX = 150f)
        }

        it("does not change the shown frame while the next one is laid out") {
            val executor = TestLayoutExecutor(holds = true)
            val storm = Storm(executor)
            storm.frame(1.0f)
            executor.runHeld()
            storm.playerX = 200f
            storm.frame(1.1f)

            executor.runHeld()

            storm.shouldShow(1.0f, 1.0f)
            storm.shouldMatchPlainLayout(gustTime = 1.0f, playerX = 150f)
        }

        it("asks for no frame when none is due, as in a pause, and shows one that is ready there") {
            val executor = TestLayoutExecutor()
            val storm = Storm(executor)
            storm.frame(1.0f)
            storm.frame(1.1f)
            executor.executed shouldBe 2

            repeat(3) { storm.frame(1.2f, due = false) }

            storm.shouldShow(1.0f, 1.0f, 1.1f, 1.1f, 1.1f)
            executor.executed shouldBe 2
        }

        it("makes no new objects") {
            val threads = ManagementFactory.getThreadMXBean() as com.sun.management.ThreadMXBean
            val layoutAhead = StormLayoutAhead(TestLayoutExecutor())
            val room = roomRects()
            val time = StormLookTime()
            val takeSnapshot: (StormFrame) -> Unit = { frame ->
                frame.time.copyFrom(time)
                frame.room = room
                frame.regions = regions
            }
            fun run(frames: Int) {
                for (frame in 0 until frames) {
                    time.update(StormPhase.GUST, frame * STEP, StormLookTime.ART_TELEGRAPH, StormLookTime.ART_GUST)
                    layoutAhead.refresh(
                        viewLeft = VIEW_LEFT + frame,
                        viewTop = VIEW_TOP,
                        due = true,
                        diagnostics = null,
                        takeSnapshot = takeSnapshot
                    )
                }
            }
            run(200)
            val windows = LongArray(10) {
                val before = threads.getThreadAllocatedBytes(Thread.currentThread().id)
                run(20)
                threads.getThreadAllocatedBytes(Thread.currentThread().id) - before
            }
            withClue("bytes per window of 20 frames: ${windows.toList()}") { windows.min() shouldBe 0L }
        }
    }

    describe("the view") {

        it("keeps the frame in its place in the world when the camera moves up to the margin") {
            val storm = Storm(TestLayoutExecutor())
            storm.frame(1.0f)
            storm.frame(1.1f)

            storm.viewLeft += StormLayoutAhead.MARGIN
            storm.frame(1.2f)

            storm.shouldShow(1.0f, 1.0f, 1.1f)
            storm.shouldMatchPlainLayout(gustTime = 1.1f, playerX = 150f, viewLeft = VIEW_LEFT)
        }

        it("lays out on the caller after a camera cut, and never shows the frame from before it") {
            val storm = Storm(TestLayoutExecutor())
            storm.frame(1.0f)
            storm.frame(1.1f)

            storm.viewLeft += StormLayoutAhead.MARGIN + 1
            storm.frame(1.2f)

            storm.shouldShow(1.0f, 1.0f, 1.2f)
            storm.shouldMatchPlainLayout(gustTime = 1.2f, playerX = 150f)
        }

        it("lays out on the caller when the camera moves with no frame due") {
            val storm = Storm(TestLayoutExecutor(holds = true))
            storm.frame(1.0f)

            storm.viewTop -= 1
            storm.frame(1.0f, due = false)

            storm.shouldMatchPlainLayout(gustTime = 1.0f, playerX = 150f)
        }
    }

    describe("a late executor") {

        it("gets no second task, and the caller lays the current frame out") {
            val executor = TestLayoutExecutor(holds = true)
            val storm = Storm(executor)

            storm.frame(1.0f)
            storm.frame(1.1f)
            storm.frame(1.2f)

            storm.shouldShow(1.0f, 1.1f, 1.2f)
            executor.executed shouldBe 1
        }

        it("never takes the storm back to its older frame") {
            val executor = TestLayoutExecutor(holds = true)
            val storm = Storm(executor)
            storm.frame(1.0f)
            storm.frame(1.1f)
            executor.runHeld()

            storm.frame(1.2f)
            executor.runHeld()
            storm.frame(1.3f)

            storm.shouldShow(1.0f, 1.1f, 1.2f, 1.2f)
        }
    }

    describe("a reset") {

        it("in the middle of a layout drops that frame and the shown one") {
            val executor = TestLayoutExecutor(holds = true)
            val storm = Storm(executor)
            storm.frame(1.0f)

            storm.layoutAhead.reset()
            executor.runHeld()
            storm.frame(0.2f)

            storm.shouldShow(1.0f, 0.2f)
        }

        it("in the middle of a layout needs no wait: the caller lays the next frame out while the layout runs") {
            val executor = TestLayoutExecutor(holds = true)
            val storm = Storm(executor)
            storm.frame(1.0f)

            storm.layoutAhead.reset()
            storm.frame(0.2f)
            executor.runHeld()
            storm.frame(0.3f)

            storm.shouldShow(1.0f, 0.2f, 0.3f)
        }

        it("in each frame by a dormant zone leaves the storm of another zone on the same executor alone") {
            val executor = TestLayoutExecutor(holds = true)
            val storm = Storm(executor)
            val dormant = Storm(executor)
            storm.frame(1.0f)
            dormant.layoutAhead.reset()
            executor.runHeld()
            dormant.layoutAhead.reset()
            storm.frame(1.1f)

            storm.shouldShow(1.0f, 1.0f)
            executor.executed shouldBe 2
        }
    }

    describe("a failure in the layout") {

        /** The first refresh lays out a good frame on the caller and hands over one without its regions. */
        fun failedStorm(): Storm {
            val storm = Storm(TestLayoutExecutor())
            var snapshots = 0
            storm.time.update(StormPhase.GUST, 1f, StormLookTime.ART_TELEGRAPH, StormLookTime.ART_GUST)
            storm.layoutAhead.refresh(
                viewLeft = VIEW_LEFT,
                viewTop = VIEW_TOP,
                due = true,
                diagnostics = null,
                takeSnapshot = { frame ->
                    frame.time.copyFrom(storm.time)
                    frame.room = storm.room
                    if (snapshots++ == 0) frame.regions = regions
                }
            )
            return storm
        }

        it("throws on the render thread at the next frame, with its cause") {
            val storm = failedStorm()
            val error = shouldThrow<IllegalStateException> { storm.frame(1.2f) }
            error.cause.shouldBeInstanceOf<UninitializedPropertyAccessException>()
        }

        it("throws at a reset, also when no later frame draws the storm") {
            val storm = failedStorm()
            shouldThrow<IllegalStateException> { storm.layoutAhead.reset() }
        }
    }

    describe("the worker thread") {

        fun blockedStorm(executor: ExecutorService, release: CountDownLatch): Storm {
            val storm = Storm(executor)
            val blocked = CountDownLatch(1)
            executor.execute {
                blocked.countDown()
                release.await()
            }
            blocked.await()
            storm.frame(1.0f)
            return storm
        }

        it("makes the same quads and vertices as a plain layout, on a daemon thread") {
            val executor = StormLayoutAhead.daemonExecutor()
            val storm = Storm(executor)
            storm.frame(1.0f)
            for (i in 1..20) {
                storm.layoutAhead.awaitLayout()
                storm.frame(1f + i * STEP)
                storm.shouldMatchPlainLayout(gustTime = 1f + (i - 1) * STEP, playerX = 150f)
            }

            storm.layoutAhead.awaitLayout()
            executor.submit<Boolean> { Thread.currentThread().isDaemon }.get().shouldBeTrue()
            executor.shutdown()
        }

        it("ends the wait for a layout when the layout ends") {
            val release = CountDownLatch(1)
            val executor = StormLayoutAhead.daemonExecutor()
            val storm = blockedStorm(executor, release)

            Thread { release.countDown() }.start()
            storm.layoutAhead.awaitLayout()
            storm.frame(1.1f)

            storm.shouldShow(1.0f, 1.0f)
            executor.shutdown()
        }

        it("does not hold up a shutdown in the middle of a layout, and ends after it") {
            val executor = StormLayoutAhead.daemonExecutor()
            val release = CountDownLatch(1)
            blockedStorm(executor, release)

            executor.shutdown()
            executor.isTerminated.shouldBeFalse()
            release.countDown()

            executor.awaitTermination(10, TimeUnit.SECONDS).shouldBeTrue()
        }
    }
})
