package com.megaman.maverick.game.weather

import com.maverick.game.engine.diagnostics.RuntimeDiagnostics
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.ExecutorService
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

/**
 * Lays the storm of one zone out one frame ahead on [executor]. Each [refresh] shows the frame that the last one asked
 * for, and asks for the next. The render thread calls every function; only [StormFrame.layOut] of [ahead] runs on the
 * executor, and the render thread does not touch [ahead] until [progress] says that the layout ended.
 *
 * [refresh] never waits. With no usable frame from the executor (the first frame of a storm, a camera cut, a late
 * executor) the render thread lays the current one out itself.
 */
class StormLayoutAhead(private val executor: ExecutorService) {

    companion object {
        const val THREAD_NAME = "StormLayoutAhead"

        /** NES pixels past each side of the view, for a camera that moves until the frame shows. A room pan moves 5. */
        const val MARGIN = 16
        private const val MAX_WAITING_ZONES = 8
        private const val AWAIT_SECONDS = 5L

        /** Its thread starts with its first task. */
        fun daemonExecutor(): ExecutorService = ThreadPoolExecutor(
            1, 1, 0L, TimeUnit.SECONDS, ArrayBlockingQueue(MAX_WAITING_ZONES)
        ) { task -> Thread(task, THREAD_NAME).apply { isDaemon = true } }
    }

    private enum class Progress { FREE, BUSY, DONE, FAILED }

    /** The frame to draw, after a [refresh]. The render thread owns it until the next one. */
    var shown = StormFrame()
        private set

    private var ahead = StormFrame()
    private val lock = ReentrantLock()
    private val layoutEnded = lock.newCondition()
    private val layoutTask = Runnable { layOutAhead() }

    @Volatile
    private var progress = Progress.FREE
    private var failure: Throwable? = null
    private var aheadDropped = false
    private var hasShown = false

    /**
     * @param due false shows the last frame again and asks for no new one
     * @param takeSnapshot copies the current state into the frame, except its view
     */
    fun refresh(
        viewLeft: Int,
        viewTop: Int,
        due: Boolean,
        diagnostics: RuntimeDiagnostics?,
        takeSnapshot: (StormFrame) -> Unit
    ) {
        throwFailure()
        var isNew = false
        if (progress == Progress.DONE) {
            isNew = !aheadDropped && ahead.covers(
                viewLeft = viewLeft,
                viewTop = viewTop
            )
            if (isNew) {
                diagnostics?.count("storm.layout.workerMicros", ahead.layoutMicros)
                val drawn = shown
                shown = ahead
                ahead = drawn
                hasShown = true
            }
            aheadDropped = false
            progress = Progress.FREE
        }
        if (due && progress == Progress.BUSY) diagnostics?.count("storm.layout.late", 1)

        val showable = hasShown && (isNew || !due) && shown.covers(
            viewLeft = viewLeft,
            viewTop = viewTop
        )
        if (!showable) {
            prepare(
                frame = shown,
                viewLeft = viewLeft,
                viewTop = viewTop,
                margin = 0,
                takeSnapshot = takeSnapshot
            )
            diagnostics?.beginEntry("storm.layout")
            shown.layOut()
            diagnostics?.endEntry()
            hasShown = true
            aheadDropped = progress == Progress.BUSY
        }
        if (due && progress == Progress.FREE) {
            prepare(
                frame = ahead,
                viewLeft = viewLeft,
                viewTop = viewTop,
                margin = MARGIN,
                takeSnapshot = takeSnapshot
            )
            progress = Progress.BUSY
            executor.execute(layoutTask)
        }
    }

    /** Forgets the shown frame and the one that is being laid out. Does not wait for the layout. */
    fun reset() {
        throwFailure()
        hasShown = false
        if (progress != Progress.FREE) aheadDropped = true
    }

    /** Waits until the layout reads no [StormRoomRects]. */
    fun awaitLayout() {
        lock.withLock {
            var nanos = TimeUnit.SECONDS.toNanos(AWAIT_SECONDS)
            while (progress == Progress.BUSY) {
                check(nanos > 0L) { "The storm layout did not end in $AWAIT_SECONDS s. Look at thread $THREAD_NAME." }
                nanos = layoutEnded.awaitNanos(nanos)
            }
        }
    }

    private fun layOutAhead() {
        var result = Progress.DONE
        try {
            ahead.layOut()
        } catch (e: Throwable) {
            failure = e
            result = Progress.FAILED
        }
        lock.withLock {
            progress = result
            layoutEnded.signalAll()
        }
    }

    private fun throwFailure() {
        if (progress != Progress.FAILED) return
        progress = Progress.FREE
        aheadDropped = false
        throw IllegalStateException("The storm layout failed on its worker thread", failure)
    }

    private fun prepare(
        frame: StormFrame,
        viewLeft: Int,
        viewTop: Int,
        margin: Int,
        takeSnapshot: (StormFrame) -> Unit
    ) {
        frame.viewLeft = viewLeft
        frame.viewTop = viewTop
        frame.margin = margin
        takeSnapshot(frame)
    }
}
