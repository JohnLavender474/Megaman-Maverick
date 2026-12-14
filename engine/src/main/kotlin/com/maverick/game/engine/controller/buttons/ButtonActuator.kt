package com.maverick.game.engine.controller.buttons

import com.maverick.game.engine.common.interfaces.Updatable

class ButtonActuator(
    var onJustPressed: (() -> Unit)? = null,
    var onPressContinued: Updatable? = null,
    var onJustReleased: (() -> Unit)? = null,
    var onReleaseContinued: Updatable? = null
) : IButtonActuator {

    override fun onJustPressed() {
        onJustPressed?.invoke()
    }

    override fun onPressContinued(delta: Float) {
        onPressContinued?.update(delta)
    }

    override fun onJustReleased() {
        onJustReleased?.invoke()
    }

    override fun onReleaseContinued(delta: Float) {
        onReleaseContinued?.update(delta)
    }
}
