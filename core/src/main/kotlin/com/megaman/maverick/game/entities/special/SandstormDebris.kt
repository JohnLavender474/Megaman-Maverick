package com.megaman.maverick.game.entities.special

import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.random.GameRandom
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.decorations.Tumbleweed
import com.megaman.maverick.game.weather.DebrisPieces
import com.megaman.maverick.game.weather.StormDebrisDef
import com.megaman.maverick.game.weather.StormRoomMap
import com.megaman.maverick.game.weather.bounceOnceOffFloorTop
import com.megaman.maverick.game.weather.drawDebrisPiece
import com.megaman.maverick.game.weather.fly
import com.megaman.maverick.game.weather.hasClearRun
import com.megaman.maverick.game.weather.isPastDownwindEdge
import com.megaman.maverick.game.weather.upwindEdgeX
import kotlin.math.max

/**
 * The chips of a sandstorm, and the spawn timing of its [Tumbleweed]s, which live as their own entities.
 *
 * @param tumbleweedCount the tumbleweeds alive now, read against the cap ([Tumbleweed.DEF] capacity)
 * @param spawnTumbleweed spawns a tumbleweed whose bottom center is at `x`, `floorY`
 */
class SandstormDebris(
    private val random: GameRandom,
    private val chipFrames: Array<TextureRegion>,
    private val tumbleweedCount: () -> Int,
    private val spawnTumbleweed: (x: Float, floorY: Float) -> Unit
) {

    companion object {
        val CHIP = StormDebrisDef(
            capacity = 32,
            size = 16f,
            frameTime = 0.06f,
            frames = 4,
            minSpeed = 520f,
            maxSpeed = 800f,
            minFall = 40f,
            maxFall = 120f
        )
        const val CHIP_MIN_INTERVAL = 0.07f
        const val CHIP_MAX_INTERVAL = 0.16f
        const val CHIP_SPAWN_TOP_PART = 0.15f
        const val CHIP_SPAWN_BOTTOM_PART = 0.85f
        const val SECONDS_PER_TUMBLEWEED = 1.25f
        const val TUMBLEWEED_WINDOW_START = 0.2f
        const val TUMBLEWEED_WINDOW_END = 0.85f
        const val TUMBLEWEED_CLEAR_RUN_TILES = 6f
        private const val GROUND_SEARCH_TILES = 4f
    }

    val chipCount: Int
        get() = chips.count

    private val chips = DebrisPieces(CHIP.capacity)

    private var weedsPerGust = 0
    private var weedsStarted = 0
    private var nextWeedTime = 0f
    private var gustDuration = 0f
    private var gusting = false
    private var gustTime = 0f
    private var nextChipTime = 0f
    private var wind = Facing.LEFT
    private lateinit var map: StormRoomMap
    private val zone = GameRectangle()

    fun reset(map: StormRoomMap, zone: GameRectangle, wind: Facing) {
        this.map = map
        this.zone.set(zone)
        this.wind = wind
        chips.clear()
        gusting = false
        weedsPerGust = 0
        weedsStarted = 0
    }

    fun startGust(gustDuration: Float) {
        gusting = true
        gustTime = 0f
        nextChipTime = 0f
        this.gustDuration = gustDuration
        weedsPerGust = max(1, (gustDuration / SECONDS_PER_TUMBLEWEED).toInt())
        weedsStarted = 0
        nextWeedTime = weedStartTime(0)
    }

    private fun weedStartTime(slot: Int): Float {
        val slotStart = slot.toFloat() / weedsPerGust
        val window = random.nextFloat(TUMBLEWEED_WINDOW_START, TUMBLEWEED_WINDOW_END) / weedsPerGust
        return (slotStart + window) * gustDuration
    }

    fun endGust() {
        gusting = false
    }

    fun update(delta: Float, view: GameRectangle, groundHintY: Float) {
        if (gusting) {
            gustTime += delta
            while (gustTime >= nextChipTime) {
                spawnChip(view)
                nextChipTime += random.nextFloat(CHIP_MIN_INTERVAL, CHIP_MAX_INTERVAL)
            }
            while (weedsStarted < weedsPerGust && gustTime >= nextWeedTime) {
                tryToSpawnTumbleweed(view, groundHintY)
                weedsStarted++
                if (weedsStarted < weedsPerGust) nextWeedTime = weedStartTime(weedsStarted)
            }
        }
        updateChips(delta, view)
    }

    fun draw(batch: Batch) {
        val flip = if (wind == Facing.RIGHT) -1f else 1f
        for (i in 0 until chips.count) {
            val frame = chipFrames[(chips.time[i] / CHIP.frameTime).toInt() % CHIP.frames]
            drawDebrisPiece(batch, frame, chips.x[i], chips.y[i], CHIP.size, flip, rotation = 0f)
        }
    }

    private fun spawnChip(view: GameRectangle) {
        if (chips.count == chips.capacity) return
        val x = upwindEdgeX(view, zone, wind)
        val part = random.nextFloat(CHIP_SPAWN_TOP_PART, CHIP_SPAWN_BOTTOM_PART)
        val y = view.getMaxY() - part * view.getHeight()
        if (y < zone.getY() || y > zone.getMaxY() || map.kindAtWorld(x, y) != StormRoomMap.OPEN) return
        chips.add(
            x = x,
            y = y,
            velocityX = wind.value * random.nextFloat(CHIP.minSpeed, CHIP.maxSpeed),
            velocityY = -random.nextFloat(CHIP.minFall, CHIP.maxFall)
        )
    }

    private fun tryToSpawnTumbleweed(view: GameRectangle, groundHintY: Float) {
        if (tumbleweedCount() >= Tumbleweed.DEF.capacity || groundHintY.isNaN()) return
        val edge = upwindEdgeX(view, zone, wind)
        val depth = GROUND_SEARCH_TILES * 2f * ConstVals.PPM
        val ground = map.floorTopBelow(edge, groundHintY + GROUND_SEARCH_TILES * ConstVals.PPM, depth)
        if (ground.isNaN() || map.kindAtWorld(edge, ground + 1f) != StormRoomMap.OPEN) return
        val x = edge - wind.value * Tumbleweed.DEF.size / 2f
        val clearRun = hasClearRun(
            map = map,
            x = x,
            floorY = ground,
            wind = wind,
            run = TUMBLEWEED_CLEAR_RUN_TILES * ConstVals.PPM,
            def = Tumbleweed.DEF
        )
        if (clearRun) spawnTumbleweed(x, ground)
    }

    private fun updateChips(delta: Float, view: GameRectangle) {
        chips.advanceTime(delta)
        var i = 0
        while (i < chips.count) {
            val lastY = chips.y[i]
            chips.fly(i, delta)
            val kind = map.kindAtWorld(chips.x[i], chips.y[i])
            var alive = !isPastDownwindEdge(chips.x[i], CHIP.size / 2f, view, wind) &&
                kind != StormRoomMap.POCKET && chips.y[i] > view.getY()
            if (alive && (kind == StormRoomMap.BLOCK || kind == StormRoomMap.BLOCK_EDGE))
                alive = chips.bounceOnceOffFloorTop(i, lastY, map)
            if (alive) i++ else chips.remove(i)
        }
    }
}
