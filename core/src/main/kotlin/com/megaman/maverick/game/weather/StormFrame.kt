package com.megaman.maverick.game.weather

import com.maverick.game.engine.common.enums.Facing
import kotlin.math.abs

/** One frame of the storm: its own copy of what the layout reads, and the quads and vertices that it writes. */
class StormFrame {

    companion object {
        private const val NANOS_PER_MICRO = 1_000L
    }

    val time = StormLookTime()
    val quads = StormQuads()
    val vertices = StormQuadVertices()
    var wind = Facing.LEFT
    var viewLeft = 0
    var viewTop = 0
    var margin = 0
    var sunlightEnabled = true
    var layoutMicros = 0
        private set

    /** Shared, not copied: call [StormLayoutAhead.awaitLayout] before a rebuild. */
    lateinit var room: StormRoomRects
    lateinit var regions: StormSheetRegions

    private val layout = StormSheetLayout()
    val actorGaps: StormActorGaps
        get() = layout.actorGaps
    val dustFreeColumns: StormRects
        get() = layout.dustFreeColumns

    fun covers(viewLeft: Int, viewTop: Int) =
        abs(this.viewLeft - viewLeft) <= margin && abs(this.viewTop - viewTop) <= margin

    fun layOut() {
        val start = System.nanoTime()
        layout.layOut(
            time = time,
            room = room,
            wind = wind,
            viewLeft = viewLeft,
            viewTop = viewTop,
            margin = margin,
            sunlightEnabled = sunlightEnabled,
            quads = quads
        )
        vertices.set(
            quads = quads,
            regions = regions,
            wind = wind
        )
        layoutMicros = ((System.nanoTime() - start) / NANOS_PER_MICRO).toInt()
    }
}
