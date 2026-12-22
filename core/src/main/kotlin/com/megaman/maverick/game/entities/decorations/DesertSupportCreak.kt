package com.megaman.maverick.game.entities.decorations

import com.maverick.game.engine.common.random.GameRandom
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.utils.OwnedArray
import com.megaman.maverick.game.weather.DebrisPieces
import com.megaman.maverick.game.weather.fly
import kotlin.math.max
import kotlin.math.min

/**
 * The creak of a [DesertSupport] at a landing: a random part of its pieces bows once ([BOW_FRAMES]), and a few bits of
 * dust or splinters fall from those pieces. A landing within [COOLDOWN] of the last creak does nothing.
 */
class DesertSupportCreak(private val random: GameRandom) {

    companion object {
        const val FRAME_TIME = 0.08f
        val BOW_FRAMES = intArrayOf(0, 1, 0, 2, 0)
        val CREAK_DURATION = BOW_FRAMES.size * FRAME_TIME
        const val COOLDOWN = 1f
        const val CREAK_CHANCE = 0.4f
        const val MIN_BITS = 1
        const val MAX_BITS = 3
        const val BIT_CAPACITY = 2 * MAX_BITS
        const val BIT_SIZE = 16f
        const val BIT_FRAMES = 4
        const val DUST: Byte = 0
        const val SPLINTER: Byte = 1
        const val SPLINTER_ODDS = 4
        const val DUST_FRAME_TIME = 0.12f
        const val DUST_LIFE = BIT_FRAMES * DUST_FRAME_TIME
        const val DUST_GRAVITY = 2f * ConstVals.PPM
        const val SPLINTER_FRAME_TIME = 0.06f
        const val SPLINTER_LIFE = 1.2f
        const val SPLINTER_GRAVITY = 20f * ConstVals.PPM
        const val MAX_DRIFT_X = 0.75f * ConstVals.PPM
        const val SPAWN_INSET = 0.25f
    }

    val bits = DebrisPieces(BIT_CAPACITY)

    val isCreaking: Boolean
        get() = creakTime < CREAK_DURATION

    private var creakTime = CREAK_DURATION
    private var cooldownLeft = 0f
    private var floorY = Float.NaN

    /** @param floorY the bits that fall to it end there; NaN when nothing is under the support. */
    fun reset(floorY: Float) {
        bits.clear()
        creakTime = CREAK_DURATION
        cooldownLeft = 0f
        this.floorY = floorY
    }

    /** Starts a creak of [pieces], which sit at [originX], [originY], unless the cooldown runs; true when it starts. */
    fun land(pieces: OwnedArray<DesertSupportPiece>, originX: Float, originY: Float): Boolean {
        if (cooldownLeft > 0f || pieces.isEmpty) return false
        cooldownLeft = COOLDOWN
        creakTime = 0f
        var creaking = 0
        for (i in 0 until pieces.size) {
            val piece = pieces[i]
            piece.creaks = random.nextFloat(
                min = 0f,
                max = 1f
            ) < CREAK_CHANCE
            if (piece.creaks) creaking++
        }
        if (creaking == 0) {
            val picked = random.nextInt(
                min = 0,
                maxInclusive = pieces.size - 1
            )
            pieces[picked].creaks = true
            creaking = 1
        }
        val bitCount = random.nextInt(
            min = MIN_BITS,
            maxInclusive = MAX_BITS
        )
        repeat(bitCount) {
            val n = random.nextInt(
                min = 0,
                maxInclusive = creaking - 1
            )
            spawnBit(
                piece = nthCreakingPiece(
                    pieces = pieces,
                    n = n
                ),
                originX = originX,
                originY = originY
            )
        }
        return true
    }

    fun update(delta: Float) {
        creakTime = min(creakTime + delta, CREAK_DURATION)
        cooldownLeft = max(0f, cooldownLeft - delta)
        bits.advanceTime(delta)
        var i = 0
        while (i < bits.count) {
            val isDust = bits.variant[i] == DUST
            bits.velocityY[i] -= (if (isDust) DUST_GRAVITY else SPLINTER_GRAVITY) * delta
            bits.fly(
                i = i,
                delta = delta
            )
            val ended = bits.time[i] >= (if (isDust) DUST_LIFE else SPLINTER_LIFE) ||
                (!floorY.isNaN() && bits.y[i] - BIT_SIZE / 2f <= floorY)
            if (ended) bits.remove(i) else i++
        }
    }

    fun frameOf(piece: DesertSupportPiece): Int {
        if (!isCreaking || !piece.creaks) return 0
        return BOW_FRAMES[min((creakTime / FRAME_TIME).toInt(), BOW_FRAMES.size - 1)]
    }

    fun bitFrame(i: Int): Int {
        val time = bits.time[i]
        return if (bits.variant[i] == DUST) min((time / DUST_FRAME_TIME).toInt(), BIT_FRAMES - 1)
        else (time / SPLINTER_FRAME_TIME).toInt() % BIT_FRAMES
    }

    private fun nthCreakingPiece(pieces: OwnedArray<DesertSupportPiece>, n: Int): DesertSupportPiece {
        var left = n
        for (i in 0 until pieces.size) {
            val piece = pieces[i]
            if (!piece.creaks) continue
            if (left == 0) return piece
            left--
        }
        throw IllegalStateException("no creaking piece number $n")
    }

    private fun spawnBit(piece: DesertSupportPiece, originX: Float, originY: Float) {
        val width = piece.art.width
        val height = piece.art.height
        val x = originX + piece.x + random.nextFloat(
            min = SPAWN_INSET * width,
            max = (1f - SPAWN_INSET) * width
        )
        val y = originY + piece.y + random.nextFloat(
            min = SPAWN_INSET * height,
            max = (1f - SPAWN_INSET) * height
        )
        val velocityX = random.nextFloat(
            min = -MAX_DRIFT_X,
            max = MAX_DRIFT_X
        )
        val roll = random.nextInt(
            min = 1,
            maxInclusive = SPLINTER_ODDS
        )
        bits.add(
            x = x,
            y = y,
            velocityX = velocityX,
            velocityY = 0f,
            variant = if (roll == 1) SPLINTER else DUST
        )
    }
}
