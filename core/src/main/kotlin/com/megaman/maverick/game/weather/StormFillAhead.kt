package com.megaman.maverick.game.weather

import com.badlogic.gdx.utils.Disposable
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.diagnostics.RuntimeDiagnostics
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.ExecutorService
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock
import kotlin.math.abs

/**
 * Fills the storm one frame ahead on [executor]. Each [refresh] shows the picture that the last one asked for, and asks
 * for the next. The render thread calls every function; only [StormFrame.fill] of [ahead] runs on the executor, and the
 * render thread does not touch [ahead] until [progress] says that the fill ended.
 *
 * [refresh] never waits. While the executor is late, the last picture stays up for [MAX_LATE_FRAMES] frames. With no
 * picture to show (the first frame of a storm, a camera cut, a longer delay) the render thread fills one itself.
 */
class StormFillAhead(
    private val executor: ExecutorService,
    inlinePixels: StormLayerPixels
) : Disposable {

    companion object {
        const val TAG = "StormFillAhead"
        const val MAX_LATE_FRAMES = 3
        const val MAX_SHIFT = 32
        private const val AWAIT_SECONDS = 5L

        fun daemonExecutor(): ExecutorService = ThreadPoolExecutor(
            1, 1, 0L, TimeUnit.SECONDS, ArrayBlockingQueue(1)
        ) { task -> Thread(task, TAG).apply { isDaemon = true } }
    }

    private enum class Progress { FREE, FILLING, FILLED, FAILED }

    var veilVisible = false
        private set
    var frontVisible = false
        private set

    /** NES pixels from the view to the place that the shown picture was filled for, right and up. */
    var shiftRight = 0
        private set
    var shiftUp = 0
        private set

    private val ahead = StormFrame(StormLayerPixels())
    private val inline = StormFrame(inlinePixels)
    private val lock = ReentrantLock()
    private val fillEnded = lock.newCondition()
    private val fillTask = Runnable { fillAhead() }

    @Volatile
    private var progress = Progress.FREE
    private var failure: Throwable? = null
    private var aheadDropped = false
    private var shownMap: StormRoomMap? = null
    private var shownViewLeft = 0
    private var shownViewTop = 0
    private var lateFrames = 0

    /**
     * @param due false shows the last picture again and asks for no new one
     * @param takeSnapshot copies the current state into the frame, except its map and its view
     * @param upload copies the pixels of the frame to the textures; the next fill writes over them
     */
    fun refresh(
        map: StormRoomMap,
        viewLeft: Int,
        viewTop: Int,
        due: Boolean,
        diagnostics: RuntimeDiagnostics?,
        takeSnapshot: (StormFrame) -> Unit,
        upload: (StormFrame) -> Unit
    ) {
        throwFailure()
        var current = progress
        if (current == Progress.FILLED) {
            val usable = !aheadDropped && ahead.map === map && inReach(
                right = ahead.viewLeft - viewLeft,
                up = ahead.viewTop - viewTop
            )
            if (usable) {
                diagnostics?.count("storm.fill.workerMicros", ahead.fillMicros)
                show(
                    frame = ahead,
                    upload = upload
                )
            }
            aheadDropped = false
            progress = Progress.FREE
            current = Progress.FREE
        }
        if (due && current == Progress.FILLING) {
            lateFrames++
            diagnostics?.count("storm.fill.late", 1)
        }

        val showable = shownMap === map && lateFrames <= MAX_LATE_FRAMES && inReach(
            right = shownViewLeft - viewLeft,
            up = shownViewTop - viewTop
        )
        if (!showable) {
            prepare(
                frame = inline,
                map = map,
                viewLeft = viewLeft,
                viewTop = viewTop,
                takeSnapshot = takeSnapshot
            )
            diagnostics?.beginEntry("storm.fill")
            inline.fill()
            diagnostics?.endEntry()
            show(
                frame = inline,
                upload = upload
            )
            aheadDropped = current != Progress.FREE
        } else if (due && current == Progress.FREE) {
            prepare(
                frame = ahead,
                map = map,
                viewLeft = viewLeft,
                viewTop = viewTop,
                takeSnapshot = takeSnapshot
            )
            progress = Progress.FILLING
            executor.execute(fillTask)
        }
        shiftRight = shownViewLeft - viewLeft
        shiftUp = shownViewTop - viewTop
    }

    /**
     * Forgets the shown picture and the one that is being filled, if they are of [map]. Does not wait for the fill.
     * Each zone that shows no storm calls this in each frame, so it must keep the pictures of another zone.
     */
    fun reset(map: StormRoomMap) {
        throwFailure()
        if (shownMap === map) {
            shownMap = null
            lateFrames = 0
        }
        if (progress != Progress.FREE && ahead.map === map) aheadDropped = true
    }

    /** Waits until no fill reads a [StormRoomMap]. */
    fun awaitFill() {
        lock.withLock {
            var nanos = TimeUnit.SECONDS.toNanos(AWAIT_SECONDS)
            while (progress == Progress.FILLING) {
                check(nanos > 0L) { "The storm fill did not end in $AWAIT_SECONDS s. Look at the thread $TAG." }
                nanos = fillEnded.awaitNanos(nanos)
            }
        }
    }

    override fun dispose() {
        executor.shutdown()
        if (progress == Progress.FAILED) GameLogger.error(TAG, "dispose(): the last storm fill failed", failure!!)
    }

    private fun fillAhead() {
        var result = Progress.FILLED
        try {
            ahead.fill()
        } catch (e: Throwable) {
            failure = e
            result = Progress.FAILED
        }
        lock.withLock {
            progress = result
            fillEnded.signalAll()
        }
    }

    private fun throwFailure() {
        if (progress != Progress.FAILED) return
        progress = Progress.FREE
        aheadDropped = false
        throw IllegalStateException("The storm fill failed on its worker thread", failure)
    }

    private fun prepare(
        frame: StormFrame,
        map: StormRoomMap,
        viewLeft: Int,
        viewTop: Int,
        takeSnapshot: (StormFrame) -> Unit
    ) {
        frame.map = map
        frame.viewLeft = viewLeft
        frame.viewTop = viewTop
        takeSnapshot(frame)
    }

    private fun show(frame: StormFrame, upload: (StormFrame) -> Unit) {
        upload(frame)
        shownMap = frame.map
        shownViewLeft = frame.viewLeft
        shownViewTop = frame.viewTop
        veilVisible = frame.veilVisible
        frontVisible = frame.frontVisible
        lateFrames = 0
    }

    private fun inReach(right: Int, up: Int) = abs(right) <= MAX_SHIFT && abs(up) <= MAX_SHIFT
}
