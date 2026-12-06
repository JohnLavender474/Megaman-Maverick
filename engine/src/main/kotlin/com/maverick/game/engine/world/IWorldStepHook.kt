package com.maverick.game.engine.world

import com.maverick.game.engine.world.body.IBody

/**
 * Runs inside each physics sub-step of [WorldSystem], once per updated body. [preStep] runs before the body's
 * `preProcess` lambdas, so a lambda can still overwrite what a hook wrote; the body's senses are those of the last
 * sub-step's contacts. [postStep] runs after the body's `postProcess` lambdas, before the step ends.
 */
interface IWorldStepHook {

    /** @param delta the sub-step's delta (the fixed step), not the frame's delta */
    fun preStep(body: IBody, delta: Float) {}

    /** @param delta the sub-step's delta (the fixed step), not the frame's delta */
    fun postStep(body: IBody, delta: Float) {}
}
