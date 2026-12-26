package com.megaman.maverick.game.weather

import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.random.GameRandom
import com.maverick.game.engine.common.shapes.GameRectangle

/**
 * Positions are in the frame of the band that [update] gets, and [draw] adds its origin: a band fixed to the view is
 * drawn at the view's corner, a band in world coordinates at 0, 0.
 *
 * @param frames the frames of each kind of the defs given to [reset], in the order of their kinds.
 */
class BlownDust(private val random: GameRandom, capacity: Int, private val frames: Array<Array<TextureRegion>>) {

    companion object {
        private const val WARM_UP_STEP = 1f / 30f
    }

    private val pieces = DebrisPieces(capacity)
    private lateinit var def: BlownDustDef
    private var wind = Facing.LEFT
    private var timeToNextSpawn = 0f

    fun reset(def: BlownDustDef, wind: Facing) {
        require(def.kinds.size == frames.size) { "def has ${def.kinds.size} kinds but ${frames.size} frame lists" }
        this.def = def
        this.wind = wind
        pieces.clear()
        timeToNextSpawn = 0f
    }

    fun warmUp(seconds: Float, band: GameRectangle) {
        var time = 0f
        while (time < seconds) {
            update(
                delta = WARM_UP_STEP,
                band = band
            )
            time += WARM_UP_STEP
        }
    }

    fun update(delta: Float, band: GameRectangle) {
        pieces.advanceTime(delta)
        timeToNextSpawn -= delta
        while (timeToNextSpawn <= 0f) {
            spawn(band)
            timeToNextSpawn += random.nextFloat(def.minInterval, def.maxInterval)
        }
        var i = 0
        while (i < pieces.count) {
            pieces.fly(
                i = i,
                delta = delta
            )
            if (isGone(i, band)) pieces.remove(i) else i++
        }
    }

    fun draw(batch: Batch, originX: Float, originY: Float) {
        val flip = if (wind == Facing.RIGHT) -1f else 1f
        for (i in 0 until pieces.count) {
            val kindIndex = pieces.variant[i].toInt()
            val kind = def.kinds[kindIndex]
            val kindFrames = frames[kindIndex]
            val frame = if (kind.frameTime > 0f) kindFrames[(pieces.time[i] / kind.frameTime).toInt() % kindFrames.size]
            else kindFrames[0]
            drawDebrisRect(
                batch = batch,
                region = frame,
                left = originX + pieces.x[i],
                bottom = originY + pieces.y[i],
                width = kind.width,
                height = kind.height,
                scaleX = flip
            )
        }
    }

    private fun spawn(band: GameRectangle) {
        if (pieces.count == pieces.capacity) return
        val kindIndex = pickKind()
        val kind = def.kinds[kindIndex]
        val top = band.getMaxY() - kind.height
        if (top < band.getY()) return
        val x = if (wind == Facing.LEFT) band.getMaxX() else band.getX() - kind.width
        pieces.add(
            x = x,
            y = random.nextFloat(band.getY(), top),
            velocityX = wind.value * random.nextFloat(kind.minSpeed, kind.maxSpeed),
            velocityY = random.nextFloat(def.minRiseSpeed, def.maxRiseSpeed),
            variant = kindIndex.toByte()
        )
    }

    private fun pickKind(): Int {
        val kinds = def.kinds
        if (kinds.size == 1) return 0
        var left = random.nextFloat(0f, def.shareTotal)
        for (i in 0 until kinds.size) {
            left -= kinds[i].share
            if (left < 0f) return i
        }
        return kinds.size - 1
    }

    private fun isGone(i: Int, band: GameRectangle): Boolean {
        val kind = def.kinds[pieces.variant[i].toInt()]
        val x = pieces.x[i]
        val y = pieces.y[i]
        val pastDownwindEdge = if (wind == Facing.LEFT) x + kind.width < band.getX() else x > band.getMaxX()
        return pastDownwindEdge || y + kind.height < band.getY() || y > band.getMaxY()
    }
}
