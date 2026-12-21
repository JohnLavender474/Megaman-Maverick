package com.megaman.maverick.game.entities.special

import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.random.GameRandom
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.weather.DebrisPieces
import com.megaman.maverick.game.weather.StormDebrisDef
import com.megaman.maverick.game.weather.StormRoomMap
import com.megaman.maverick.game.weather.bounceOnceOffFloorTop
import com.megaman.maverick.game.weather.drawDebrisPiece
import com.megaman.maverick.game.weather.fly
import com.megaman.maverick.game.weather.hasClearRun
import com.megaman.maverick.game.weather.hop
import com.megaman.maverick.game.weather.isPastDownwindEdge
import com.megaman.maverick.game.weather.upwindEdgeX
import kotlin.math.max
import kotlin.math.min

class SandstormDebris(
    private val random: GameRandom,
    private val chipFrames: Array<TextureRegion>,
    private val tumbleweedFrames: Array<TextureRegion>,
    private val puffFrames: Array<TextureRegion>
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
        val TUMBLEWEED = StormDebrisDef(
            capacity = 4,
            size = 48f,
            frameTime = 0.07f,
            frames = 8,
            minSpeed = 380f,
            maxSpeed = 440f,
            hopHeight = 44f,
            hopTime = 0.3125f,
            reach = 20f,
            stepUp = 16f
        )
        val PUFF = StormDebrisDef(capacity = 4, size = 32f, frameTime = 0.06f, frames = 4)
        const val CHIP_MIN_INTERVAL = 0.07f
        const val CHIP_MAX_INTERVAL = 0.16f
        const val CHIP_SPAWN_TOP_PART = 0.15f
        const val CHIP_SPAWN_BOTTOM_PART = 0.85f
        const val SECONDS_PER_TUMBLEWEED = 1.25f
        const val TUMBLEWEED_WINDOW_START = 0.2f
        const val TUMBLEWEED_WINDOW_END = 0.85f
        const val TUMBLEWEED_CLEAR_RUN_TILES = 6f
        const val QUARTER_TURN = 90f
        private const val GROUND_SEARCH_TILES = 4f
    }

    val chipCount: Int
        get() = chips.count
    val tumbleweedCount: Int
        get() = tumbleweeds.count
    val puffCount: Int
        get() = puffs.count

    private val chips = DebrisPieces(CHIP.capacity)
    private val tumbleweeds = DebrisPieces(TUMBLEWEED.capacity)
    private val puffs = DebrisPieces(PUFF.capacity)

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
        tumbleweeds.clear()
        puffs.clear()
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
                spawnTumbleweed(view, groundHintY)
                weedsStarted++
                if (weedsStarted < weedsPerGust) nextWeedTime = weedStartTime(weedsStarted)
            }
        }
        updateChips(delta, view)
        updateTumbleweeds(delta, view)
        updatePuffs(delta)
    }

    fun draw(batch: Batch) {
        val flip = if (wind == Facing.RIGHT) -1f else 1f
        for (i in 0 until chips.count) {
            val frame = chipFrames[(chips.time[i] / CHIP.frameTime).toInt() % CHIP.frames]
            drawDebrisPiece(batch, frame, chips.x[i], chips.y[i], CHIP.size, flip, rotation = 0f)
        }
        for (i in 0 until tumbleweeds.count) {
            val pose = (tumbleweeds.time[i] / TUMBLEWEED.frameTime).toInt() % TUMBLEWEED.frames
            val frame = tumbleweedFrames[pose % 2]
            val rotation = flip * QUARTER_TURN * (pose / 2)
            val centerY = tumbleweeds.y[i] + TUMBLEWEED.size / 2f
            drawDebrisPiece(batch, frame, tumbleweeds.x[i], centerY, TUMBLEWEED.size, flip, rotation)
        }
        for (i in 0 until puffs.count) {
            val frame = puffFrames[min((puffs.time[i] / PUFF.frameTime).toInt(), PUFF.frames - 1)]
            drawDebrisPiece(batch, frame, puffs.x[i], puffs.y[i] + PUFF.size / 2f, PUFF.size, flip, rotation = 0f)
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

    private fun spawnTumbleweed(view: GameRectangle, groundHintY: Float) {
        if (tumbleweeds.count == tumbleweeds.capacity || groundHintY.isNaN()) return
        val edge = upwindEdgeX(view, zone, wind)
        val depth = GROUND_SEARCH_TILES * 2f * ConstVals.PPM
        val ground = map.floorTopBelow(edge, groundHintY + GROUND_SEARCH_TILES * ConstVals.PPM, depth)
        if (ground.isNaN() || map.kindAtWorld(edge, ground + 1f) != StormRoomMap.OPEN) return
        val x = edge - wind.value * TUMBLEWEED.size / 2f
        if (!hasClearRun(map, x, ground, wind, TUMBLEWEED_CLEAR_RUN_TILES * ConstVals.PPM, TUMBLEWEED)) return
        tumbleweeds.add(
            x = x,
            y = ground,
            velocityX = wind.value * random.nextFloat(TUMBLEWEED.minSpeed, TUMBLEWEED.maxSpeed),
            velocityY = TUMBLEWEED.hopSpeed
        )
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

    private fun updateTumbleweeds(delta: Float, view: GameRectangle) {
        tumbleweeds.advanceTime(delta)
        var i = 0
        while (i < tumbleweeds.count) {
            val hitFace = tumbleweeds.hop(i, delta, map, wind, TUMBLEWEED, groundSearchDepth = view.getHeight())
            val x = tumbleweeds.x[i]
            val y = tumbleweeds.y[i]
            val inPocket = map.kindAtWorld(x, y + TUMBLEWEED.size / 2f) == StormRoomMap.POCKET
            val gone = isPastDownwindEdge(x, TUMBLEWEED.size / 2f, view, wind) || y < view.getY()
            // TODO: a puff past the capacity is not shown; a gust makes at most one puff per tumbleweed
            //  (item 078i, #480)
            if (inPocket || hitFace) puffs.add(x = x, y = y, velocityX = 0f, velocityY = 0f)
            if (inPocket || hitFace || gone) tumbleweeds.remove(i) else i++
        }
    }

    private fun updatePuffs(delta: Float) {
        puffs.advanceTime(delta)
        var i = 0
        while (i < puffs.count) if (puffs.time[i] < PUFF.frames * PUFF.frameTime) i++ else puffs.remove(i)
    }
}
