package com.megaman.maverick.game.entities.special

import kotlin.math.min

enum class SandTornadoLookStage { HIDDEN, FORMING, LOOP, COLLAPSE }

enum class SandTornadoPart { BASE, MID, MID_ALT, TOP }

class SandTornadoLook {

    companion object {
        const val FORMING_INTRO_FRAMES = 2
        const val FORMING_INTRO_TIME = 0.15f
        const val FORMING_LOOP_FRAMES = 4
        const val FORMING_LOOP_TIME = 0.10f
        const val LOOP_FRAMES = 4
        const val LOOP_TIME = 0.08f
        const val COLLAPSE_FRAMES = 3
        const val COLLAPSE_TIME = 0.10f
        const val RISE_STEP = 0.05f
        const val MIN_COLUMN_TILES = 2
        private const val RISE_DONE = Float.MAX_VALUE
    }

    var stage = SandTornadoLookStage.HIDDEN
        private set
    var frame = 0
        private set
    var tiles = 0
        private set
    var columnTiles = MIN_COLUMN_TILES
        private set

    private var homeTiles = MIN_COLUMN_TILES

    private var formingTime = 0f
    private var loopTime = 0f
    private var riseTime = RISE_DONE

    fun reset(columnTiles: Int) {
        require(columnTiles >= MIN_COLUMN_TILES) {
            "A sand tornado column needs at least $MIN_COLUMN_TILES tiles of height, not $columnTiles"
        }
        this.columnTiles = columnTiles
        homeTiles = columnTiles
        stage = SandTornadoLookStage.HIDDEN
        frame = 0
        tiles = 0
        formingTime = 0f
        loopTime = 0f
        riseTime = RISE_DONE
    }

    fun resize(columnTiles: Int) {
        require(columnTiles >= MIN_COLUMN_TILES) {
            "A sand tornado column needs at least $MIN_COLUMN_TILES tiles of height, not $columnTiles"
        }
        this.columnTiles = columnTiles
    }

    fun startRise() {
        riseTime = 0f
        loopTime = 0f
    }

    fun update(delta: Float, forming: Boolean, active: Boolean, collapsing: Boolean, collapseTime: Float) {
        if (forming && !active) {
            formingTime += delta
            stage = SandTornadoLookStage.FORMING
            tiles = 1
            frame = formingFrame(formingTime)
            return
        }
        formingTime = 0f
        if (!active) {
            stage = SandTornadoLookStage.HIDDEN
            tiles = 0
            loopTime = 0f
            return
        }
        loopTime += delta
        if (riseTime != RISE_DONE) riseTime += delta
        val risen = if (riseTime == RISE_DONE) columnTiles else MIN_COLUMN_TILES + (riseTime / RISE_STEP).toInt()
        if (risen >= columnTiles) riseTime = RISE_DONE
        tiles = min(risen, columnTiles)
        if (collapsing) {
            stage = SandTornadoLookStage.COLLAPSE
            frame = min((collapseTime / COLLAPSE_TIME).toInt(), COLLAPSE_FRAMES - 1)
        } else {
            stage = SandTornadoLookStage.LOOP
            frame = (loopTime / LOOP_TIME).toInt() % LOOP_FRAMES
        }
    }

    fun partAt(row: Int) = when {
        row == 0 -> SandTornadoPart.BASE
        row == tiles - 1 -> SandTornadoPart.TOP
        Math.floorMod(row - (columnTiles - homeTiles), 2) == 1 -> SandTornadoPart.MID
        else -> SandTornadoPart.MID_ALT
    }

    private fun formingFrame(time: Float): Int {
        val introEnd = FORMING_INTRO_FRAMES * FORMING_INTRO_TIME
        if (time < introEnd) return (time / FORMING_INTRO_TIME).toInt()
        return FORMING_INTRO_FRAMES + ((time - introEnd) / FORMING_LOOP_TIME).toInt() % FORMING_LOOP_FRAMES
    }
}
