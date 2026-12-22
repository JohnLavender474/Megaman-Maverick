package com.megaman.maverick.game.weather

import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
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
private const val VIEW_TOP = 224
private const val STEP = 1f / 60f

/** Runs a task at once on the calling thread, or holds it until [runHeld] when [holds] is true. */
private class TestFillExecutor(var holds: Boolean = false) : AbstractExecutorService() {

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

class StormFillAheadTest : DescribeSpec({

    val zone = GameRectangle(0f, 0f, 30f * PPM, 14f * PPM)
    val art = stripArt(far = FAR_COLOR, mid = MID_COLOR, near = NEAR_COLOR, gust = GUST_COLOR, grit = GRIT_COLOR)

    fun roomMap(): StormRoomMap {
        val field = ShelterField()
        val blocks = mapLayer(ConstKeys.BLOCKS, tileRect(0f, 0f, 30f, 1f), tileRect(14f, 1f, 2f, 3f))
        field.load(tiledMap(blocks), zone, Facing.LEFT)
        return StormRoomMap().apply { build(field, zone, Facing.LEFT) }
    }

    /** A gust that the test steps by hand, as the zone does: [shownTimes] holds the time of each uploaded picture. */
    class Storm(executor: ExecutorService) {
        val fillAhead = StormFillAhead(
            executor = executor,
            inlinePixels = StormLayerPixels()
        )
        val time = StormLookTime()
        val actors = StormActorCaps(1)
        val shownTimes = mutableListOf<Float>()
        val veil = IntArray(StormLayerFill.WIDTH * StormLayerFill.HEIGHT)
        val front = IntArray(StormLayerFill.WIDTH * StormLayerFill.HEIGHT)
        var map = roomMap()
        var viewLeft = VIEW_LEFT
        var viewTop = VIEW_TOP
        var givesArt = true

        fun frame(gustTime: Float, due: Boolean = true) {
            time.update(StormPhase.GUST, gustTime, StormLookTime.ART_TELEGRAPH, StormLookTime.ART_GUST)
            fillAhead.refresh(
                map = map,
                viewLeft = viewLeft,
                viewTop = viewTop,
                due = due,
                diagnostics = null,
                takeSnapshot = { frame ->
                    frame.time.copyFrom(time)
                    if (givesArt) frame.art = art
                    frame.actors.clear()
                    for (i in 0 until actors.size) frame.actors.add(
                        x = actors.x(i),
                        y = actors.y(i),
                        innerRadius = actors.innerRadius(i),
                        outerRadius = actors.outerRadius(i),
                        cap = actors.cap(i)
                    )
                },
                upload = { frame ->
                    shownTimes.add(frame.time.frontTime - StormLookTime.ART_TELEGRAPH)
                    frame.pixels.veil.copyInto(veil)
                    frame.pixels.front.copyInto(front)
                }
            )
        }

        fun shouldShow(vararg gustTimes: Float) {
            shownTimes.map { Math.round(it * 100f) } shouldBe gustTimes.map { Math.round(it * 100f) }
        }

        fun shouldMatchPlainFill(gustTime: Float, actors: StormActorCaps) {
            val pixels = StormLayerPixels()
            val plainTime = StormLookTime()
            plainTime.update(StormPhase.GUST, gustTime, StormLookTime.ART_TELEGRAPH, StormLookTime.ART_GUST)
            StormLayerFill().fill(
                time = plainTime,
                map = map,
                viewLeft = viewLeft,
                viewTop = viewTop,
                actors = actors,
                columns = StormColumns(1),
                art = art,
                pixels = pixels
            )
            veil.contentEquals(pixels.veil).shouldBeTrue()
            front.contentEquals(pixels.front).shouldBeTrue()
        }
    }

    describe("the hand-over") {

        it("fills the first picture on the caller, then shows each picture one frame after it was asked for") {
            val executor = TestFillExecutor()
            val storm = Storm(executor)

            storm.frame(1.0f)
            storm.shouldShow(1.0f)
            executor.executed shouldBe 0
            storm.frame(1.1f)
            storm.shouldShow(1.0f)
            storm.frame(1.2f)
            storm.shouldShow(1.0f, 1.1f)
            storm.frame(1.3f)

            storm.shouldShow(1.0f, 1.1f, 1.2f)
            executor.executed shouldBe 3
            storm.fillAhead.veilVisible.shouldBeTrue()
            storm.fillAhead.frontVisible.shouldBeTrue()
        }

        it("fills from the state of the hand-over, not from the state while it runs") {
            val executor = TestFillExecutor(holds = true)
            val storm = Storm(executor)
            storm.actors.add(x = 100f, y = 150f, innerRadius = 14f, outerRadius = 30f, cap = 0.1f)
            val actorsAtHandOver = StormActorCaps(1)
            actorsAtHandOver.add(x = 100f, y = 150f, innerRadius = 14f, outerRadius = 30f, cap = 0.1f)
            storm.frame(1.0f)
            storm.frame(1.1f)

            storm.time.update(StormPhase.GUST, 2f, StormLookTime.ART_TELEGRAPH, StormLookTime.ART_GUST)
            storm.actors.clear()
            executor.runHeld()
            storm.frame(1.2f)

            storm.shouldShow(1.0f, 1.1f)
            storm.shouldMatchPlainFill(gustTime = 1.1f, actors = actorsAtHandOver)
        }

        it("asks for no picture on a frame that is not due, and shows one that is ready there") {
            val executor = TestFillExecutor()
            val storm = Storm(executor)
            storm.frame(1.0f)
            storm.frame(1.1f)
            executor.executed shouldBe 1

            storm.frame(1.2f, due = false)
            storm.shouldShow(1.0f, 1.1f)
            storm.frame(1.3f, due = false)

            storm.shouldShow(1.0f, 1.1f)
            executor.executed shouldBe 1
        }

        it("makes no new objects") {
            val threads = ManagementFactory.getThreadMXBean() as com.sun.management.ThreadMXBean
            val fillAhead = StormFillAhead(
                executor = TestFillExecutor(),
                inlinePixels = StormLayerPixels()
            )
            val map = roomMap()
            val time = StormLookTime()
            val takeSnapshot: (StormFrame) -> Unit = { frame ->
                frame.time.copyFrom(time)
                frame.art = art
            }
            val upload: (StormFrame) -> Unit = {}
            fun run(frames: Int) {
                for (frame in 0 until frames) {
                    time.update(StormPhase.GUST, frame * STEP, StormLookTime.ART_TELEGRAPH, StormLookTime.ART_GUST)
                    fillAhead.refresh(
                        map = map,
                        viewLeft = VIEW_LEFT + frame,
                        viewTop = VIEW_TOP,
                        due = true,
                        diagnostics = null,
                        takeSnapshot = takeSnapshot,
                        upload = upload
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

        it("gives the way from the view back to the place that the picture was filled for") {
            val storm = Storm(TestFillExecutor())
            storm.frame(1.0f)
            storm.fillAhead.shiftRight shouldBe 0
            storm.fillAhead.shiftUp shouldBe 0
            storm.frame(1.1f)

            storm.viewLeft += 5
            storm.viewTop -= 3
            storm.frame(1.2f)

            storm.fillAhead.shiftRight shouldBe -5
            storm.fillAhead.shiftUp shouldBe 3
        }

        it("fills on the caller after a camera cut, and never shows the picture from before it") {
            val storm = Storm(TestFillExecutor())
            storm.frame(1.0f)
            storm.frame(1.1f)

            storm.viewLeft += StormFillAhead.MAX_SHIFT + 1
            storm.frame(1.2f)

            storm.shouldShow(1.0f, 1.2f)
            storm.fillAhead.shiftRight shouldBe 0
        }

        it("fills on the caller for the map of another zone") {
            val storm = Storm(TestFillExecutor())
            storm.frame(1.0f)
            storm.frame(1.1f)

            storm.map = roomMap()
            storm.frame(1.2f)

            storm.shouldShow(1.0f, 1.2f)
        }
    }

    describe("a late executor") {

        it("keeps the last picture up, and asks for no second one") {
            val executor = TestFillExecutor(holds = true)
            val storm = Storm(executor)
            storm.frame(1.0f)
            storm.frame(1.1f)

            repeat(StormFillAhead.MAX_LATE_FRAMES) { storm.frame(1.2f + it * 0.01f) }
            storm.shouldShow(1.0f)
            executor.executed shouldBe 1
            executor.runHeld()
            storm.frame(1.3f)

            storm.shouldShow(1.0f, 1.1f)
            executor.executed shouldBe 2
        }

        it("fills on the caller when it is too late, and never goes back to the older picture") {
            val executor = TestFillExecutor(holds = true)
            val storm = Storm(executor)
            storm.frame(1.0f)
            storm.frame(1.1f)

            repeat(StormFillAhead.MAX_LATE_FRAMES + 1) { storm.frame(1.2f) }
            storm.shouldShow(1.0f, 1.2f)
            executor.runHeld()
            storm.frame(1.3f)
            storm.shouldShow(1.0f, 1.2f)
            executor.runHeld()
            storm.frame(1.4f)

            storm.shouldShow(1.0f, 1.2f, 1.3f)
        }
    }

    describe("a reset") {

        it("in the middle of a fill drops that picture and the shown one") {
            val executor = TestFillExecutor(holds = true)
            val storm = Storm(executor)
            storm.frame(1.0f)
            storm.frame(1.1f)

            storm.fillAhead.reset(storm.map)
            executor.runHeld()
            storm.frame(0.2f)

            storm.shouldShow(1.0f, 0.2f)
        }

        it("in the middle of a fill needs no wait: the next picture comes from the caller while the fill runs") {
            val executor = TestFillExecutor(holds = true)
            val storm = Storm(executor)
            storm.frame(1.0f)
            storm.frame(1.1f)

            storm.fillAhead.reset(storm.map)
            storm.frame(0.2f)
            storm.shouldShow(1.0f, 0.2f)
            executor.runHeld()
            storm.frame(0.3f)

            storm.shouldShow(1.0f, 0.2f)
        }
    }

    describe("a reset by another zone, which shows no storm") {

        it("in each frame keeps the shown picture and the one that is being filled") {
            val executor = TestFillExecutor(holds = true)
            val storm = Storm(executor)
            val otherMap = roomMap()
            storm.frame(1.0f)
            storm.fillAhead.reset(otherMap)
            storm.frame(1.1f)
            storm.shouldShow(1.0f)

            storm.fillAhead.reset(otherMap)
            executor.runHeld()
            storm.fillAhead.reset(otherMap)
            storm.frame(1.2f)

            storm.shouldShow(1.0f, 1.1f)
            executor.executed shouldBe 2
        }
    }

    describe("a failure in the fill") {

        fun failedStorm(): Storm {
            val storm = Storm(TestFillExecutor())
            storm.frame(1.0f)
            storm.givesArt = false
            storm.frame(1.1f)
            return storm
        }

        it("throws on the render thread at the next frame, with its cause") {
            val storm = failedStorm()
            val error = shouldThrow<IllegalStateException> { storm.frame(1.2f) }
            error.cause.shouldBeInstanceOf<UninitializedPropertyAccessException>()
        }

        it("throws at a reset, also when no later frame draws the storm") {
            val storm = failedStorm()
            shouldThrow<IllegalStateException> { storm.fillAhead.reset(storm.map) }
        }
    }

    describe("the worker thread") {

        fun blockedStorm(executor: ExecutorService, release: CountDownLatch): Storm {
            val storm = Storm(executor)
            storm.frame(1.0f)
            val blocked = CountDownLatch(1)
            executor.execute {
                blocked.countDown()
                release.await()
            }
            blocked.await()
            storm.frame(1.1f)
            return storm
        }

        it("fills the same pixels as a plain fill, on a daemon thread") {
            val executor = StormFillAhead.daemonExecutor()
            val storm = Storm(executor)
            storm.frame(1.0f)
            storm.frame(1.1f)
            storm.fillAhead.awaitFill()
            storm.frame(1.2f)

            storm.shouldShow(1.0f, 1.1f)
            storm.shouldMatchPlainFill(gustTime = 1.1f, actors = StormActorCaps(1))
            storm.fillAhead.awaitFill()
            executor.submit<Boolean> { Thread.currentThread().isDaemon }.get().shouldBeTrue()
            storm.fillAhead.dispose()
        }

        it("ends the wait for a fill when the fill ends") {
            val release = CountDownLatch(1)
            val storm = blockedStorm(StormFillAhead.daemonExecutor(), release)

            Thread { release.countDown() }.start()
            storm.fillAhead.awaitFill()
            storm.frame(1.2f)

            storm.shouldShow(1.0f, 1.1f)
            storm.fillAhead.dispose()
        }

        it("does not hold up a disposal in the middle of a fill, and ends after it") {
            val executor = StormFillAhead.daemonExecutor()
            val release = CountDownLatch(1)
            val storm = blockedStorm(executor, release)

            storm.fillAhead.dispose()
            executor.isTerminated.shouldBeFalse()
            release.countDown()

            executor.awaitTermination(10, TimeUnit.SECONDS).shouldBeTrue()
        }
    }
})
