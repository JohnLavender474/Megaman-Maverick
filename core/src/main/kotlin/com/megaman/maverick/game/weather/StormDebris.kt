package com.megaman.maverick.game.weather

import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.random.GameRandom
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstVals
import kotlin.math.floor
import kotlin.math.min

class StormDebris(
    private val random: GameRandom,
    private val chipFrames: Array<TextureRegion>,
    private val tumbleweedFrames: Array<TextureRegion>,
    private val puffFrames: Array<TextureRegion>
) {

    companion object {
        const val CHIP_CAPACITY = 32
        const val TUMBLEWEED_CAPACITY = 4
        const val PUFF_CAPACITY = 4
        const val CHIP_MIN_INTERVAL = 0.07f
        const val CHIP_MAX_INTERVAL = 0.16f
        const val CHIP_MIN_SPEED = 520f
        const val CHIP_MAX_SPEED = 800f
        const val CHIP_MIN_FALL = 40f
        const val CHIP_MAX_FALL = 120f
        const val CHIP_FRAME_TIME = 0.06f
        const val CHIP_SIZE = 16f
        const val CHIP_SPAWN_TOP_PART = 0.15f
        const val CHIP_SPAWN_BOTTOM_PART = 0.85f
        const val TUMBLEWEEDS_PER_GUST = 2
        const val TUMBLEWEED_MIN_SPEED = 380f
        const val TUMBLEWEED_MAX_SPEED = 440f
        const val TUMBLEWEED_HOP_HEIGHT = 44f
        const val TUMBLEWEED_HOP_TIME = 0.3125f
        const val TUMBLEWEED_GRAVITY = 8f * TUMBLEWEED_HOP_HEIGHT / (TUMBLEWEED_HOP_TIME * TUMBLEWEED_HOP_TIME)
        const val TUMBLEWEED_HOP_SPEED = TUMBLEWEED_GRAVITY * TUMBLEWEED_HOP_TIME / 2f
        const val TUMBLEWEED_POSE_TIME = 0.07f
        const val TUMBLEWEED_POSES = 8
        const val TUMBLEWEED_SIZE = 48f
        const val TUMBLEWEED_REACH = 20f
        const val TUMBLEWEED_STEP_UP = 16f
        const val TUMBLEWEED_CLEAR_RUN_TILES = 6f
        const val PUFF_FRAME_TIME = 0.06f
        const val PUFF_SIZE = 32f
        const val QUARTER_TURN = 90f
        private const val GRID = StormRoomMap.GAME_PX_PER_NES_PX
        private val TUMBLEWEED_WINDOWS = floatArrayOf(0.1f, 0.45f, 0.5f, 0.85f)
        private const val GROUND_SEARCH_TILES = 4f
        private const val CHIP_FRAMES = 4
        private const val PUFF_FRAMES = 4

        private fun snap(value: Float) = floor(value / GRID) * GRID
    }

    var chipCount = 0
        private set
    var tumbleweedCount = 0
        private set
    var puffCount = 0
        private set

    private val chipX = FloatArray(CHIP_CAPACITY)
    private val chipY = FloatArray(CHIP_CAPACITY)
    private val chipVelocityX = FloatArray(CHIP_CAPACITY)
    private val chipVelocityY = FloatArray(CHIP_CAPACITY)
    private val chipTime = FloatArray(CHIP_CAPACITY)
    private val chipBounced = BooleanArray(CHIP_CAPACITY)

    private val weedX = FloatArray(TUMBLEWEED_CAPACITY)
    private val weedY = FloatArray(TUMBLEWEED_CAPACITY)
    private val weedVelocityX = FloatArray(TUMBLEWEED_CAPACITY)
    private val weedVelocityY = FloatArray(TUMBLEWEED_CAPACITY)
    private val weedTime = FloatArray(TUMBLEWEED_CAPACITY)

    private val puffX = FloatArray(PUFF_CAPACITY)
    private val puffY = FloatArray(PUFF_CAPACITY)
    private val puffTime = FloatArray(PUFF_CAPACITY)

    private val weedStartTimes = FloatArray(TUMBLEWEEDS_PER_GUST)
    private var weedsStarted = 0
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
        chipCount = 0
        tumbleweedCount = 0
        puffCount = 0
        gusting = false
        weedsStarted = TUMBLEWEEDS_PER_GUST
    }

    fun startGust(gustDuration: Float) {
        gusting = true
        gustTime = 0f
        nextChipTime = 0f
        weedsStarted = 0
        for (i in 0 until TUMBLEWEEDS_PER_GUST) weedStartTimes[i] =
            random.nextFloat(TUMBLEWEED_WINDOWS[i * 2], TUMBLEWEED_WINDOWS[i * 2 + 1]) * gustDuration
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
            while (weedsStarted < TUMBLEWEEDS_PER_GUST && gustTime >= weedStartTimes[weedsStarted]) {
                spawnTumbleweed(view, groundHintY)
                weedsStarted++
            }
        }
        updateChips(delta, view)
        updateTumbleweeds(delta, view)
        updatePuffs(delta)
    }

    fun draw(batch: Batch) {
        val flip = if (wind == Facing.RIGHT) -1f else 1f
        for (i in 0 until chipCount) {
            val frame = chipFrames[(chipTime[i] / CHIP_FRAME_TIME).toInt() % CHIP_FRAMES]
            drawCentered(batch, frame, chipX[i], chipY[i], CHIP_SIZE, flip, rotation = 0f)
        }
        for (i in 0 until tumbleweedCount) {
            val pose = (weedTime[i] / TUMBLEWEED_POSE_TIME).toInt() % TUMBLEWEED_POSES
            val frame = tumbleweedFrames[pose % 2]
            val rotation = flip * QUARTER_TURN * (pose / 2)
            drawCentered(batch, frame, weedX[i], weedY[i] + TUMBLEWEED_SIZE / 2f, TUMBLEWEED_SIZE, flip, rotation)
        }
        for (i in 0 until puffCount) {
            val frame = puffFrames[min((puffTime[i] / PUFF_FRAME_TIME).toInt(), PUFF_FRAMES - 1)]
            drawCentered(batch, frame, puffX[i], puffY[i] + PUFF_SIZE / 2f, PUFF_SIZE, flip, rotation = 0f)
        }
    }

    private fun puff(x: Float, y: Float) {
        // TODO: a puff past the capacity is not shown; a gust makes at most one puff per tumbleweed (item 078i, #480)
        if (puffCount == PUFF_CAPACITY) return
        puffX[puffCount] = x
        puffY[puffCount] = y
        puffTime[puffCount] = 0f
        puffCount++
    }

    private fun drawCentered(
        batch: Batch,
        region: TextureRegion,
        centerX: Float,
        centerY: Float,
        size: Float,
        scaleX: Float,
        rotation: Float
    ) {
        val half = size / 2f
        batch.draw(
            region, snap(centerX - half), snap(centerY - half), half, half, size, size, scaleX, 1f, rotation
        )
    }

    private fun upwindEdge(view: GameRectangle) =
        if (wind == Facing.LEFT) min(view.getMaxX(), zone.getMaxX()) else maxOf(view.getX(), zone.getX())

    private fun pastDownwindEdge(x: Float, half: Float, view: GameRectangle) =
        if (wind == Facing.LEFT) x + half < view.getX() else x - half > view.getMaxX()

    private fun spawnChip(view: GameRectangle) {
        if (chipCount == CHIP_CAPACITY) return
        val x = upwindEdge(view)
        val part = random.nextFloat(CHIP_SPAWN_TOP_PART, CHIP_SPAWN_BOTTOM_PART)
        val y = view.getMaxY() - part * view.getHeight()
        if (y < zone.getY() || y > zone.getMaxY() || map.kindAtWorld(x, y) != StormRoomMap.OPEN) return
        chipX[chipCount] = x
        chipY[chipCount] = y
        chipVelocityX[chipCount] = wind.value * random.nextFloat(CHIP_MIN_SPEED, CHIP_MAX_SPEED)
        chipVelocityY[chipCount] = -random.nextFloat(CHIP_MIN_FALL, CHIP_MAX_FALL)
        chipTime[chipCount] = 0f
        chipBounced[chipCount] = false
        chipCount++
    }

    private fun spawnTumbleweed(view: GameRectangle, groundHintY: Float) {
        if (tumbleweedCount == TUMBLEWEED_CAPACITY || groundHintY.isNaN()) return
        val edge = upwindEdge(view)
        val depth = GROUND_SEARCH_TILES * 2f * ConstVals.PPM
        val ground = map.floorTopBelow(edge, groundHintY + GROUND_SEARCH_TILES * ConstVals.PPM, depth)
        if (ground.isNaN() || map.kindAtWorld(edge, ground + 1f) != StormRoomMap.OPEN) return
        val x = edge - wind.value * TUMBLEWEED_SIZE / 2f
        if (!hasClearRun(x, ground)) return
        weedX[tumbleweedCount] = x
        weedY[tumbleweedCount] = ground
        weedVelocityX[tumbleweedCount] = wind.value * random.nextFloat(TUMBLEWEED_MIN_SPEED, TUMBLEWEED_MAX_SPEED)
        weedVelocityY[tumbleweedCount] = TUMBLEWEED_HOP_SPEED
        weedTime[tumbleweedCount] = 0f
        tumbleweedCount++
    }

    private fun hasClearRun(x: Float, ground: Float): Boolean {
        val run = TUMBLEWEED_CLEAR_RUN_TILES * ConstVals.PPM
        var dx = 0f
        while (dx <= run) {
            if (map.isBlockAtWorld(x + wind.value * (dx + TUMBLEWEED_REACH), ground + TUMBLEWEED_STEP_UP)) return false
            dx += GRID
        }
        return true
    }

    private fun updateChips(delta: Float, view: GameRectangle) {
        var i = 0
        while (i < chipCount) {
            chipTime[i] += delta
            val lastY = chipY[i]
            chipX[i] += chipVelocityX[i] * delta
            chipY[i] += chipVelocityY[i] * delta
            val kind = map.kindAtWorld(chipX[i], chipY[i])
            var alive = !pastDownwindEdge(chipX[i], CHIP_SIZE / 2f, view) && kind != StormRoomMap.POCKET &&
                chipY[i] > view.getY()
            if (alive && (kind == StormRoomMap.BLOCK || kind == StormRoomMap.BLOCK_EDGE)) {
                val fromAbove = chipVelocityY[i] < 0f && !map.isBlockAtWorld(chipX[i], lastY)
                if (!chipBounced[i] && fromAbove) {
                    chipY[i] = lastY
                    chipVelocityY[i] = -chipVelocityY[i]
                    chipBounced[i] = true
                } else alive = false
            }
            if (alive) i++ else removeChip(i)
        }
    }

    private fun updateTumbleweeds(delta: Float, view: GameRectangle) {
        var i = 0
        while (i < tumbleweedCount) {
            weedTime[i] += delta
            val nextX = weedX[i] + weedVelocityX[i] * delta
            val hitFace = map.isBlockAtWorld(nextX + wind.value * TUMBLEWEED_REACH, weedY[i] + TUMBLEWEED_STEP_UP)
            if (!hitFace) weedX[i] = nextX
            weedVelocityY[i] -= TUMBLEWEED_GRAVITY * delta
            weedY[i] += weedVelocityY[i] * delta
            val ground = map.floorTopBelow(weedX[i], weedY[i] + TUMBLEWEED_STEP_UP, view.getHeight())
            if (!ground.isNaN() && weedY[i] <= ground) {
                weedY[i] = ground
                weedVelocityY[i] = TUMBLEWEED_HOP_SPEED
            }
            val inPocket = map.kindAtWorld(weedX[i], weedY[i] + TUMBLEWEED_SIZE / 2f) == StormRoomMap.POCKET
            val gone = pastDownwindEdge(weedX[i], TUMBLEWEED_SIZE / 2f, view) || weedY[i] < view.getY()
            if (inPocket || hitFace) puff(weedX[i], weedY[i])
            if (inPocket || hitFace || gone) removeTumbleweed(i) else i++
        }
    }

    private fun updatePuffs(delta: Float) {
        var i = 0
        while (i < puffCount) {
            puffTime[i] += delta
            if (puffTime[i] < PUFF_FRAMES * PUFF_FRAME_TIME) {
                i++
                continue
            }
            puffCount--
            puffX[i] = puffX[puffCount]
            puffY[i] = puffY[puffCount]
            puffTime[i] = puffTime[puffCount]
        }
    }

    private fun removeChip(i: Int) {
        chipCount--
        chipX[i] = chipX[chipCount]
        chipY[i] = chipY[chipCount]
        chipVelocityX[i] = chipVelocityX[chipCount]
        chipVelocityY[i] = chipVelocityY[chipCount]
        chipTime[i] = chipTime[chipCount]
        chipBounced[i] = chipBounced[chipCount]
    }

    private fun removeTumbleweed(i: Int) {
        tumbleweedCount--
        weedX[i] = weedX[tumbleweedCount]
        weedY[i] = weedY[tumbleweedCount]
        weedVelocityX[i] = weedVelocityX[tumbleweedCount]
        weedVelocityY[i] = weedVelocityY[tumbleweedCount]
        weedTime[i] = weedTime[tumbleweedCount]
    }
}
