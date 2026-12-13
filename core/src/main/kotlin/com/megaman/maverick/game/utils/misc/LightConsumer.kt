package com.megaman.maverick.game.utils.misc

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.ObjectSet

/** Reads one light of a [LightSourceBatch]. The [center] belongs to the batch: copy it to keep it. */
fun interface LightConsumer {

    fun accept(keys: ObjectSet<Int>, center: Vector2, radius: Int, radiance: Float)
}
