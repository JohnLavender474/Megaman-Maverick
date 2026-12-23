package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.enums.Direction
import com.megaman.maverick.game.ConstVals

/** A cosmetic effect of a cube's break. Positions are world game px of the frame center. */
class WilyMechCubeJunkParticle {

    var effect: WilyMechCubeJunkEffect? = null
        internal set
    var x = 0f
        internal set
    var y = 0f
        internal set

    /** The LibGDX sprite turn of the effect, in 90 degree steps. */
    var rotation = 0f
        internal set
    var age = 0f
        internal set

    /** The animation frame of the effect. */
    val frame: Int
        get() = effect!!.let { (age / it.frameDur).toInt().coerceAtMost(it.frames - 1) }

    internal fun clear() {
        effect = null
        rotation = 0f
        age = 0f
    }
}

/**
 * The effects of one burst of a cube ([WilyMechCubeBurst]): a center effect and a surface effect, which play once. The
 * junk pieces are not here: `WilyMechCubeDebris` throws them as `FallingPiece`s. Nothing here collides with an entity
 * or does damage.
 */
class WilyMechCubeJunkField {

    companion object {
        /** The most effects of a burst: the center one and the surface one. */
        const val CAPACITY = 2

        private const val PX = ConstVals.GAME_PX_PER_NES_PX
    }

    /** The live effects are the first [count] entries of [get]. */
    var count = 0
        private set

    val isEmpty: Boolean
        get() = count == 0

    private val particles = Array<WilyMechCubeJunkParticle>(CAPACITY).also { all ->
        repeat(CAPACITY) { all.add(WilyMechCubeJunkParticle()) }
    }

    operator fun get(index: Int): WilyMechCubeJunkParticle = particles[index]

    fun reset() {
        count = 0
    }

    /**
     * Starts the effects of [burst] at ([x], [y]) world game px.
     *
     * @param surface the side that the surface which was hit faces (UP for a floor), or null for a break in the air;
     * the burst's surface effect lies on it, [surfaceDistance] game px from ([x], [y]).
     */
    fun spawnBurst(burst: WilyMechCubeBurst, x: Float, y: Float, surface: Direction?, surfaceDistance: Float) {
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

    /** Plays the effects and removes the ones that ended. */
    fun update(delta: Float) {
        for (i in count - 1 downTo 0) {
            val particle = particles[i]
            particle.age += delta
            val effect = particle.effect!!
            if (particle.age >= effect.frames * effect.frameDur) remove(i)
        }
    }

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

    /** Swaps the last live effect into [index]; a backward walk has already moved it this update. */
    private fun remove(index: Int) {
        count--
        particles.swap(index, count)
    }
}
