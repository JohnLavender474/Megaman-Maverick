package com.megaman.maverick.game.entities.enemies.starkner

import com.badlogic.gdx.math.Interpolation
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.METEOR_BURIED_TIME
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.METEOR_BURY_DEPTH
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.METEOR_FALL_DELAY
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.METEOR_FALL_SLOPE
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.METEOR_FALL_TIME
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.METEOR_MARKER_DELAY
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.METEOR_PULL_OUT_TIME
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.METEOR_RISE_TIME

/**
 * The red meteor dive: the star rises out of the top of the view ([METEOR_RISE_TIME]) and hides there. After
 * [METEOR_MARKER_DELAY] it marks the ground top under the target's x (the top of its `floor` block, under the nearest
 * x on it, when no ground is under the target), and after [METEOR_FALL_DELAY] more it falls on
 * a slanted line onto the mark ([METEOR_FALL_TIME]), sinks [METEOR_BURY_DEPTH] tiles into the floor, stays buried
 * for [METEOR_BURIED_TIME], and pulls itself out back to the height where the move started ([METEOR_PULL_OUT_TIME]).
 *
 * @param onImpact runs once, in the frame of the impact, after [position] is set to the impact point.
 */
class StarknerMeteor(private val onImpact: () -> Unit) {

    enum class StarknerMeteorStage { RISE, HIDDEN, FALL, BURIED, PULL_OUT }

    val position = Vector2()
    /** The marked spot on the floor top; valid when [markerSet]. */
    val marker = Vector2()
    var markerSet = false
        private set
    var stage = StarknerMeteorStage.RISE
        private set
    /** The time in the current stage. */
    var time = 0f
        private set
    /** The time since the marker was set. */
    var markerTime = 0f
        private set
    /** The fall's heading in degrees, counter-clockwise from the world's +x axis. */
    var fallHeading = -90f
        private set

    private val floor = GameRectangle()
    private val riseFrom = Vector2()
    private val riseTo = Vector2()
    private val fallFrom = Vector2()
    private val impact = Vector2()
    private val home = Vector2()
    private var viewMinX = 0f
    private var viewMaxX = 0f

    /**
     * Starts the dive from [from]. The star hides at the height [hideY]; it lands on the top of [floor], and its x
     * is kept within the floor's width. The fall starts from the side of the marker that lies within [viewMinX] to
     * [viewMaxX], so that the star does not land outside its room.
     */
    fun begin(from: Vector2, hideY: Float, floor: GameRectangle, viewMinX: Float, viewMaxX: Float) {
        position.set(from)
        riseFrom.set(from)
        riseTo.set(from.x, hideY)
        home.set(from)
        this.floor.set(floor)
        this.viewMinX = viewMinX
        this.viewMaxX = viewMaxX
        markerSet = false
        markerTime = 0f
        fallHeading = -90f
        stage = StarknerMeteorStage.RISE
        time = 0f
    }

    /**
     * Moves [position] one frame, and returns true when the star is back at its start height. [groundTopUnder] gives
     * the top of the ground under an x, or NaN when there is none (a pit).
     */
    fun update(delta: Float, targetX: Float, groundTopUnder: (x: Float) -> Float = { Float.NaN }): Boolean {
        time += delta
        if (markerSet) markerTime += delta
        when (stage) {
            StarknerMeteorStage.RISE -> {
                val progress = Interpolation.pow2In.apply(MathUtils.clamp(time / METEOR_RISE_TIME, 0f, 1f))
                position.set(riseFrom).lerp(riseTo, progress)
                if (time >= METEOR_RISE_TIME) enter(StarknerMeteorStage.HIDDEN)
            }
            StarknerMeteorStage.HIDDEN -> {
                if (!markerSet && time >= METEOR_MARKER_DELAY) setMarker(targetX, groundTopUnder(targetX))
                if (markerSet && time >= METEOR_MARKER_DELAY + METEOR_FALL_DELAY) enter(StarknerMeteorStage.FALL)
            }
            StarknerMeteorStage.FALL -> {
                val progress = Interpolation.pow2In.apply(MathUtils.clamp(time / METEOR_FALL_TIME, 0f, 1f))
                position.set(fallFrom).lerp(impact, progress)
                if (time >= METEOR_FALL_TIME) {
                    position.set(impact)
                    enter(StarknerMeteorStage.BURIED)
                    onImpact()
                }
            }
            StarknerMeteorStage.BURIED -> if (time >= METEOR_BURIED_TIME) enter(StarknerMeteorStage.PULL_OUT)
            StarknerMeteorStage.PULL_OUT -> {
                val progress = Interpolation.pow2Out.apply(MathUtils.clamp(time / METEOR_PULL_OUT_TIME, 0f, 1f))
                position.set(impact.x, MathUtils.lerp(impact.y, home.y, progress))
                return time >= METEOR_PULL_OUT_TIME
            }
        }
        return false
    }

    private fun enter(next: StarknerMeteorStage) {
        stage = next
        time = 0f
    }

    private fun setMarker(targetX: Float, groundTop: Float) {
        if (groundTop.isNaN()) marker.set(MathUtils.clamp(targetX, floor.getX(), floor.getMaxX()), floor.getMaxY())
        else marker.set(targetX, groundTop)
        markerSet = true
        markerTime = 0f
        impact.set(marker.x, marker.y - METEOR_BURY_DEPTH * ConstVals.PPM)
        val offset = METEOR_FALL_SLOPE * (riseTo.y - impact.y)
        var side = if (riseTo.x < marker.x) -1f else 1f
        val fromX = impact.x + side * offset
        if (fromX < viewMinX || fromX > viewMaxX) side = -side
        fallFrom.set(impact.x + side * offset, riseTo.y)
        position.set(fallFrom)
        fallHeading = MathUtils.atan2(impact.y - fallFrom.y, impact.x - fallFrom.x) * MathUtils.radiansToDegrees
    }
}
