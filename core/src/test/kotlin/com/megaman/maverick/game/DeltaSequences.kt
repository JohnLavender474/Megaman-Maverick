package com.megaman.maverick.game

import com.maverick.game.engine.GameEngine

/** The frame times of a run, repeated from the start when they end. */
class DeltaSequence(val name: String, val deltas: FloatArray) {
    val maxDelta = deltas.max()
}

val DELTA_SEQUENCES = arrayOf(
    DeltaSequence(
        name = "30 fps",
        deltas = floatArrayOf(1f / 30f)
    ),
    DeltaSequence(
        name = "60 fps",
        deltas = floatArrayOf(1f / 60f)
    ),
    DeltaSequence(
        name = "90 fps",
        deltas = floatArrayOf(1f / 90f)
    ),
    DeltaSequence(
        name = "mixed",
        deltas = floatArrayOf(1f / 60f, 1f / 30f, 1f / 90f, 1f / 45f, 1f / 60f)
    )
)

/** Updates [engine] with the frame times of a [DeltaSequence]. Make a new one for each engine. */
class DeltaSequenceStepper(private val engine: GameEngine) {

    var time = 0f
        private set
    private var frame = 0

    fun step(sequence: DeltaSequence): Float {
        val delta = sequence.deltas[frame % sequence.deltas.size]
        engine.update(delta)
        time += delta
        frame++
        return delta
    }

    fun stepUntil(sequence: DeltaSequence, maxSeconds: Float, done: () -> Boolean): Boolean {
        val end = time + maxSeconds
        while (time < end) {
            if (done()) return true
            step(sequence)
        }
        return done()
    }
}
