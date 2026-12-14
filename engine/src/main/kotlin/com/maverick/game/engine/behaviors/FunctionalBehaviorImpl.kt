package com.maverick.game.engine.behaviors

import com.maverick.game.engine.common.interfaces.Updatable
import com.maverick.game.engine.common.interfaces.UpdatePredicate

class FunctionalBehaviorImpl(
    private val evaluate: UpdatePredicate,
    private val init: (() -> Unit)? = null,
    private val act: Updatable? = null,
    private val end: (() -> Unit)? = null,
    private val reset: (() -> Unit)? = null
) : AbstractBehaviorImpl() {

    override fun evaluate(delta: Float) = evaluate.test(delta)

    override fun init(vararg params: Any) {
        init?.invoke()
    }

    override fun act(delta: Float) {
        act?.update(delta)
    }

    override fun end() {
        end?.invoke()
    }
}
