package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.enums.Direction
import com.megaman.maverick.game.ConstVals
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sign

/**
 * A cosmetic part of a cube's break: a junk piece ([piece] set) or an effect ([effect] set). Positions are world game
 * px of the frame center, velocities game px/s.
 */
class WilyMechCubeJunkParticle {

    var piece: WilyMechCubeJunkPiece? = null
        internal set
    var effect: WilyMechCubeJunkEffect? = null
        internal set
    var x = 0f
        internal set
    var y = 0f
        internal set

    /** The LibGDX sprite turn of an effect, in 90 degree steps. */
    var rotation = 0f
        internal set
    var age = 0f
        internal set

    internal var velocityX = 0f
    internal var velocityY = 0f
    internal var life = 0f
    internal var tumbleTime = 0f
    internal var clockwise = false
    internal var bounces = 0
    internal var resting = false

    /** The frame of the strip: a tumble frame for a piece, the animation frame for an effect. */
    val frame: Int
        get() {
            val effect = effect ?: return WilyShipBreakup.tumbleFrame(tumbleStep())
            return (age / effect.frameDur).toInt().coerceAtMost(effect.frames - 1)
        }

    /** The LibGDX sprite turn: the tumble turn for a piece, [rotation] for an effect. */
    val drawRotation: Float
        get() = if (effect == null) WilyShipBreakup.tumbleRotation(tumbleStep()) else rotation

    /** False in the dark steps of a piece's blink. */
    val shown: Boolean
        get() = effect != null || WilyMechCubeJunk.shown(
            age = age,
            life = life
        )

    private fun tumbleStep() = WilyShipBreakup.tumbleStep(
        time = tumbleTime,
        stepTime = piece!!.stepTime,
        clockwise = clockwise
    )

    internal fun clear() {
        piece = null
        effect = null
        rotation = 0f
        age = 0f
        velocityX = 0f
        velocityY = 0f
        life = 0f
        tumbleTime = 0f
        bounces = 0
        resting = false
    }
}

/**
 * The junk and the effects of one burst of a cube ([WilyMechCubeBurst]): the pieces fly and tumble under gravity,
 * bounce on the ground, slide to a stop and blink out; the effects play once. Nothing here collides with an entity or
 * does damage. The ground is a row of [COLUMNS] heights that the caller reads from the world once, at the burst
 * ([floors], [floorsLeft]), so a piece costs no world query.
 */
class WilyMechCubeJunkField {

    companion object {
        /** The most pieces of a burst, and its 2 effects. */
        const val CAPACITY = 16

        /** One tile each; the burst is in the middle one. */
        const val COLUMNS = 17

        /** A column with no ground under the burst's height: a piece falls through it. */
        const val NO_GROUND = Float.NEGATIVE_INFINITY

        /** A column that is solid at the burst's height: a piece turns back from it. */
        const val WALL = Float.POSITIVE_INFINITY

        private const val PX = ConstVals.GAME_PX_PER_NES_PX
    }

    /** The top of the ground in each column, in world game px, or [NO_GROUND] or [WALL]. */
    val floors = FloatArray(COLUMNS)

    /** The world x of the left edge of column 0. */
    var floorsLeft = 0f

    /** The live particles are the first [count] entries of [get]. */
    var count = 0
        private set

    val isEmpty: Boolean
        get() = count == 0

    private val particles = Array<WilyMechCubeJunkParticle>(CAPACITY).also { all ->
        repeat(CAPACITY) { all.add(WilyMechCubeJunkParticle()) }
    }
    private var cullY = 0f

    operator fun get(index: Int): WilyMechCubeJunkParticle = particles[index]

    /** @param cullY a piece whose top falls below this world y is removed. */
    fun reset(cullY: Float) {
        this.cullY = cullY
        count = 0
    }

    /**
     * Throws [burst] from ([x], [y]) world game px along the unit direction ([directionX], [directionY]).
     *
     * @param surface the side that the surface which was hit faces (UP for a floor), or null for a break in the air;
     * the burst's surface effect lies on it, [surfaceDistance] game px from ([x], [y]).
     */
    fun spawnBurst(
        burst: WilyMechCubeBurst,
        x: Float,
        y: Float,
        directionX: Float,
        directionY: Float,
        surface: Direction?,
        surfaceDistance: Float,
        seed: Int
    ) {
        val pieces = burst.pieces
        val angle = MathUtils.atan2(directionY, directionX)
        for (index in 0 until pieces.size) {
            val particle = add() ?: return
            val offset = WilyMechCubeJunk.fanOffset(
                index = index,
                count = pieces.size,
                seed = seed
            )
            val pieceAngle = angle + offset * burst.fan * MathUtils.degreesToRadians
            val speed = WilyMechCubeJunk.speed(
                burst = burst,
                index = index,
                seed = seed
            ) * ConstVals.PPM
            val spread = offset * WilyMechCubeJunk.START_SPREAD_ART_PX * PX
            particle.piece = pieces[index]
            particle.x = x - directionY * spread
            particle.y = y + directionX * spread
            particle.velocityX = MathUtils.cos(pieceAngle) * speed
            particle.velocityY = MathUtils.sin(pieceAngle) * speed + burst.lift * ConstVals.PPM
            particle.clockwise = particle.velocityX > 0f
            particle.life = WilyMechCubeJunk.life(
                burst = burst,
                index = index
            )
        }

        val centerEffect = burst.centerEffect
        if (centerEffect != null) spawnEffect(
            effect = centerEffect,
            x = x,
            y = y,
            rotation = 0f
        )
        val surfaceEffect = burst.surfaceEffect
        if (surfaceEffect == null || surface == null) return
        val rise = surfaceEffect.height * PX / 2f - surfaceDistance
        spawnEffect(
            effect = surfaceEffect,
            x = x + normalX(surface) * rise,
            y = y + normalY(surface) * rise,
            rotation = surface.rotation
        )
    }

    /** Moves the pieces, and removes the pieces that blinked out or fell out and the effects that ended. */
    fun update(delta: Float) {
        for (i in count - 1 downTo 0) {
            val particle = particles[i]
            particle.age += delta
            val effect = particle.effect
            val ended = if (effect != null) particle.age >= effect.frames * effect.frameDur
            else particle.age >= particle.life + WilyMechCubeJunk.BLINK_DUR || !move(particle, delta)
            if (ended) remove(i)
        }
    }

    /** Returns false when the piece fell below [cullY]. */
    private fun move(particle: WilyMechCubeJunkParticle, delta: Float): Boolean {
        val rest = particle.piece!!.restArtPx * PX
        if (particle.resting) {
            val slowed = max(0f, abs(particle.velocityX) - WilyMechCubeJunk.SLIDE_DECEL * ConstVals.PPM * delta)
            particle.velocityX = sign(particle.velocityX) * slowed
        } else {
            particle.velocityY += WilyMechCubeJunk.GRAVITY * ConstVals.PPM * delta
            particle.tumbleTime += delta
        }

        var x = particle.x + particle.velocityX * delta
        var y = particle.y + particle.velocityY * delta
        var floor = floorAt(x)
        if (floor - (particle.y - rest) > WilyMechCubeJunk.WALL_STEP_ART_PX * PX) {
            particle.velocityX *= -WilyMechCubeJunk.WALL_BOUNCE
            x = particle.x
            floor = floorAt(x)
        }

        if (particle.resting && y - rest > floor) particle.resting = false
        if (particle.velocityY <= 0f && y - rest <= floor) {
            y = floor + rest
            land(particle)
        }
        particle.x = x
        particle.y = y
        return y + particle.piece!!.size * PX / 2f >= cullY
    }

    private fun land(particle: WilyMechCubeJunkParticle) {
        if (particle.resting) return
        val rise = -particle.velocityY * WilyMechCubeJunk.BOUNCE
        particle.velocityX *= WilyMechCubeJunk.BOUNCE_FRICTION
        if (particle.bounces >= WilyMechCubeJunk.MAX_BOUNCES || rise < WilyMechCubeJunk.REST_SPEED * ConstVals.PPM) {
            particle.velocityY = 0f
            particle.resting = true
            return
        }
        particle.velocityY = rise
        particle.bounces++
    }

    private fun floorAt(x: Float) =
        floors[MathUtils.floor((x - floorsLeft) / ConstVals.PPM).coerceIn(0, COLUMNS - 1)]

    private fun spawnEffect(effect: WilyMechCubeJunkEffect, x: Float, y: Float, rotation: Float) {
        val particle = add() ?: return
        particle.effect = effect
        particle.x = x
        particle.y = y
        particle.rotation = rotation
    }

    private fun normalX(surface: Direction) = when (surface) {
        Direction.LEFT -> -1f
        Direction.RIGHT -> 1f
        else -> 0f
    }

    private fun normalY(surface: Direction) = when (surface) {
        Direction.UP -> 1f
        Direction.DOWN -> -1f
        else -> 0f
    }

    private fun add(): WilyMechCubeJunkParticle? {
        if (count >= CAPACITY) return null
        val particle = particles[count++]
        particle.clear()
        return particle
    }

    /** Swaps the last live particle into [index]; a backward walk has already moved it this update. */
    private fun remove(index: Int) {
        count--
        particles.swap(index, count)
    }
}
