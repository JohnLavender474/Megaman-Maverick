package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.utils.Array
import com.megaman.maverick.game.ConstVals

/**
 * A cosmetic part of the break-up: a tumbling part ([part] set) or an effect ([effect] set). Positions are world game
 * px of the frame center, velocities game px/s.
 */
class WilyShipDebrisParticle {

    var part: WilyShipPartDef? = null
        internal set
    var junkIndex = -1
        internal set
    var effect: WilyShipBreakupEffect? = null
        internal set
    var x = 0f
        internal set
    var y = 0f
        internal set
    var rotation = 0f
        internal set
    var age = 0f
        internal set

    internal var velocityX = 0f
    internal var velocityY = 0f
    internal var frameDur = 0f
    internal var stepTime = 0f
    internal var clockwise = false
    internal var smokeTrail = false
    internal var smokeClock = 0f
    internal var frameSize = 0

    /** The region key of the part or the effect. */
    val key: String
        get() = part?.key ?: if (junkIndex >= 0) WilyShipBreakup.JUNK_KEYS[junkIndex] else effect!!.key

    /** The frame size in art px. */
    val size: Int
        get() = frameSize

    val tumbling: Boolean
        get() = effect == null

    /** The frame of the strip: a tumble frame for a part, the animation frame for an effect. */
    val frame: Int
        get() {
            val effect = effect ?: return WilyShipBreakup.tumbleFrame(tumbleStep())
            val index = (age / frameDur).toInt()
            return if (effect.loop) index % effect.frames else index.coerceAtMost(effect.frames - 1)
        }

    /** The LibGDX sprite turn: the tumble turn for a part, the direction turn for an effect. */
    val drawRotation: Float
        get() = if (effect == null) WilyShipBreakup.tumbleRotation(tumbleStep()) else rotation

    private fun tumbleStep() = WilyShipBreakup.tumbleStep(
        time = age,
        stepTime = stepTime,
        clockwise = clockwise
    )

    internal fun clear() {
        part = null
        junkIndex = -1
        effect = null
        rotation = 0f
        age = 0f
        velocityX = 0f
        velocityY = 0f
        smokeTrail = false
        smokeClock = 0f
    }
}

/**
 * The cosmetic parts of the break-up: pieces, chunks and junk that fly and tumble under gravity, and the bursts,
 * blowouts, sparks and smoke that play once where they spawn. Nothing here collides or does damage.
 */
class WilyShipDebrisField {

    companion object {
        /** A spawn past this many live particles is dropped. */
        const val CAPACITY = 160

        private const val PX = ConstVals.GAME_PX_PER_NES_PX
    }

    private val particles = Array<WilyShipDebrisParticle>(CAPACITY).also { all ->
        repeat(CAPACITY) { all.add(WilyShipDebrisParticle()) }
    }

    /** The live particles are the first [count] entries of [get]. */
    var count = 0
        private set

    private var cullY = 0f
    private var nextJunk = 0

    val isEmpty: Boolean
        get() = count == 0

    operator fun get(index: Int): WilyShipDebrisParticle = particles[index]

    /** @param cullY a tumbling part whose top falls below this world y is removed. */
    fun reset(cullY: Float) {
        this.cullY = cullY
        count = 0
        nextJunk = 0
    }

    /**
     * Spawns the visuals of [event] with the hull frame center at ([originX], [originY]) world game px: the effect,
     * the bursts, the junk, the pieces of a stage, the chunks. A landing or a final break has no visual here.
     */
    fun spawnEvent(event: WilyShipBreakupEvent, originX: Float, originY: Float) {
        val x = originX + event.x * PX
        val y = originY + event.y * PX
        when (event.type) {
            WilyShipBreakupEventType.BURST -> spawnBurst(
                direction = event.direction!!,
                x = x,
                y = y
            )
            WilyShipBreakupEventType.SPARK -> spawnEffect(
                effect = WilyShipBreakupEffect.SPARK,
                x = x,
                y = y
            )
            WilyShipBreakupEventType.BLOWOUT -> spawnEffect(
                effect = WilyShipBreakupEffect.BLOWOUT,
                x = x,
                y = y
            )
            WilyShipBreakupEventType.FINAL_BLAST -> spawnEffect(
                effect = WilyShipBreakupEffect.FINAL_BLAST,
                x = x,
                y = y
            )
            WilyShipBreakupEventType.JUNK_BURST -> spawnJunkBurst(
                count = event.count,
                x = x,
                y = y
            )
            WilyShipBreakupEventType.STAGE -> for (i in 0 until WilyShipBreakup.PIECES.size) {
                val piece = WilyShipBreakup.PIECES[i]
                if (piece.stage == event.stage) spawnPart(
                    def = piece,
                    originX = originX,
                    originY = originY
                )
            }

            WilyShipBreakupEventType.CHUNKS -> for (i in 0 until WilyShipBreakup.CHUNKS.size)
                spawnPart(
                    def = WilyShipBreakup.CHUNKS[i],
                    originX = originX,
                    originY = originY
                )

            WilyShipBreakupEventType.LANDING, WilyShipBreakupEventType.FINAL_BREAK -> {}
        }
    }

    /** A burst whose fire comes out of the hull at the anchor ([x], [y]) world game px. */
    fun spawnBurst(direction: WilyShipBurstDirection, x: Float, y: Float) {
        val particle = spawnEffect(
            effect = direction.effect,
            x = x + direction.centerX * PX,
            y = y + direction.centerY * PX
        )
        particle?.rotation = direction.rotation
    }

    /** An effect centered at ([x], [y]) world game px, or null when the field is full. */
    fun spawnEffect(
        effect: WilyShipBreakupEffect,
        x: Float,
        y: Float,
        frameDur: Float = effect.frameDur
    ): WilyShipDebrisParticle? {
        val particle = add() ?: return null
        particle.effect = effect
        particle.frameDur = frameDur
        particle.frameSize = effect.frameSize
        particle.x = x
        particle.y = y
        return particle
    }

    /** A piece or a chunk at its offset from the hull frame center ([originX], [originY]). */
    fun spawnPart(def: WilyShipPartDef, originX: Float, originY: Float) {
        val particle = add() ?: return
        particle.part = def
        particle.frameSize = def.frameSize
        particle.x = originX + def.offsetX * PX
        particle.y = originY + def.offsetY * PX
        particle.velocityX = def.velocityX * ConstVals.PPM
        particle.velocityY = def.velocityY * ConstVals.PPM
        particle.stepTime = def.stepTime
        particle.clockwise = def.clockwise
        particle.smokeTrail = def.smokeTrail
    }

    /** [count] scraps fanned upward from ([x], [y]); each burst goes on through [WilyShipBreakup.JUNK_KEYS]. */
    fun spawnJunkBurst(count: Int, x: Float, y: Float) {
        for (index in 0 until count) {
            val particle = add() ?: return
            val angle = WilyShipBreakup.junkAngle(
                index = index,
                count = count
            ) * MathUtils.degreesToRadians
            val speed = WilyShipBreakup.junkSpeed(index) * ConstVals.PPM
            particle.junkIndex = nextJunk
            particle.frameSize = WilyShipBreakup.JUNK_SIZES[nextJunk]
            nextJunk = (nextJunk + 1) % WilyShipBreakup.JUNK_KEYS.size
            particle.x = x
            particle.y = y
            particle.velocityX = MathUtils.cos(angle) * speed
            particle.velocityY = MathUtils.sin(angle) * speed
            particle.stepTime = WilyShipBreakup.JUNK_STEP_TIME
            particle.clockwise = particle.velocityX > 0f
        }
    }

    /** Moves the parts, leaves their smoke, and removes the effects that ended and the parts below [cullY]. */
    fun update(delta: Float) {
        val gravity = WilyShipBreakup.GRAVITY * ConstVals.PPM
        for (i in count - 1 downTo 0) {
            val particle = particles[i]
            particle.age += delta
            val effect = particle.effect
            if (effect != null) {
                if (!effect.loop && particle.age >= effect.frames * particle.frameDur) remove(i)
                continue
            }

            particle.velocityY += gravity * delta
            particle.x += particle.velocityX * delta
            particle.y += particle.velocityY * delta
            if (particle.y + particle.frameSize * PX / 2f < cullY) {
                remove(i)
                continue
            }

            if (!particle.smokeTrail) continue
            particle.smokeClock += delta
            while (particle.smokeClock >= WilyShipBreakup.SMOKE_TRAIL_DELAY) {
                particle.smokeClock -= WilyShipBreakup.SMOKE_TRAIL_DELAY
                spawnEffect(
                    effect = WilyShipBreakupEffect.SMOKE,
                    x = particle.x,
                    y = particle.y,
                    frameDur = WilyShipBreakup.SMOKE_TRAIL_FRAME_DUR
                )
            }
        }
    }

    private fun add(): WilyShipDebrisParticle? {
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
