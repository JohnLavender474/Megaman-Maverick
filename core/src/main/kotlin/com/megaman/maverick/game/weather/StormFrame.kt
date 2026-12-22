package com.megaman.maverick.game.weather

/** One picture of the storm: its own copy of what the fill reads, and the pixels that the fill writes. */
class StormFrame(val pixels: StormLayerPixels) {

    companion object {
        private const val MAX_DUST_CAPPED_ACTORS = 16
        private const val MAX_DUST_FREE_COLUMNS = 8
        private const val NANOS_PER_MICRO = 1_000L
    }

    val time = StormLookTime()
    val actors = StormActorCaps(MAX_DUST_CAPPED_ACTORS)
    val columns = StormColumns(MAX_DUST_FREE_COLUMNS)
    var viewLeft = 0
    var viewTop = 0
    var sunlightEnabled = true
    var fillMicros = 0
        private set
    val veilVisible: Boolean
        get() = fill.veilVisible
    val frontVisible: Boolean
        get() = fill.frontVisible

    /** Shared, not copied: the fill reads its cells, so call [StormFillAhead.awaitFill] before a rebuild of the map. */
    lateinit var map: StormRoomMap
    lateinit var art: StormStripArt

    private val fill = StormLayerFill()

    fun fill() {
        val start = System.nanoTime()
        fill.fill(
            time = time,
            map = map,
            viewLeft = viewLeft,
            viewTop = viewTop,
            actors = actors,
            columns = columns,
            art = art,
            pixels = pixels,
            sunlightEnabled = sunlightEnabled
        )
        fillMicros = ((System.nanoTime() - start) / NANOS_PER_MICRO).toInt()
    }
}
