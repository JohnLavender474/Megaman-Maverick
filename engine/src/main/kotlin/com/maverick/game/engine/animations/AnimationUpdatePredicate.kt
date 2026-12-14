package com.maverick.game.engine.animations

fun interface AnimationUpdatePredicate {

    fun test(key: String, animation: IAnimation, delta: Float): Boolean

    companion object {
        val ALWAYS_TRUE = AnimationUpdatePredicate { _, _, _ -> true }
    }
}
