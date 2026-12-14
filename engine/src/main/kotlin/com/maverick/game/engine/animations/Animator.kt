package com.maverick.game.engine.animations

import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.interfaces.UpdatePredicate
import com.maverick.game.engine.common.objects.GamePair
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.drawables.sprites.GameSprite

open class Animator(
    val keySupplier: (String?) -> String?,
    val animations: ObjectMap<String, IAnimation>,
    var updateScalar: Float = 1f,
    var onChangeKey: ((Animator, String?, String?) -> Unit)? = null,
    var shouldAnimatePredicate: UpdatePredicate = UpdatePredicate.ALWAYS_TRUE,
    var shouldUpdateAnimationPredicate: AnimationUpdatePredicate = AnimationUpdatePredicate.ALWAYS_TRUE,
    var postProcessKey: ((Animator, String?, String?) -> String?)? = null,
    var shouldEqualKeysTriggerChange: (String?) -> Boolean = { false }
) : IAnimator {

    companion object {
        const val TAG = "Animator"
        const val DEFAULT_KEY = "default_key"
    }

    open val currentAnimation: IAnimation?
        get() = if (currentKey != null) animations[currentKey] else null
    var currentKey: String? = null
        protected set

    constructor(animation: IAnimation) : this({ DEFAULT_KEY }, objectMapOf(DEFAULT_KEY pairTo animation))

    override fun shouldAnimate(delta: Float) = shouldAnimatePredicate.test(delta)

    override fun animate(sprite: GameSprite, delta: Float) {
        val nextKey = keySupplier(currentKey)

        if (currentKey != nextKey || shouldEqualKeysTriggerChange.invoke(currentKey)) {
            onChangeKey?.invoke(this, currentKey, nextKey)
            // The "current" animation will become the "old" animation after the "currentKey" value
            // is changed. Before changing the key, reset the "old" animation. Do not reset the new
            // animation since "onChangeKey" may involve manipulating the new animation's state.
            currentAnimation?.reset()

            val oldKey = currentKey
            currentKey = nextKey
            postProcessKey?.let { currentKey = it.invoke(this, oldKey, currentKey) }
        }

        currentAnimation?.let {
            if (shouldUpdateAnimationPredicate.test(currentKey!!, it, delta))
                it.update(delta * updateScalar)
            it.getCurrentRegion()?.let { region -> sprite.setRegion(region) }
        }
    }

    override fun reset() {
        currentKey = null
        updateScalar = 1f
        animations.values().forEach { it.reset() }
    }
}

class AnimatorBuilder {

    private var keySupplier: ((String?) -> String?) = { Animator.DEFAULT_KEY }
    private val animations: ObjectMap<String, IAnimation> = ObjectMap()
    private var updateScalar: Float = 1f
    private var onChangeKey: ((Animator, String?, String?) -> Unit)? = null
    private var shouldAnimatePredicate: UpdatePredicate = UpdatePredicate.ALWAYS_TRUE
    private var shouldUpdateAnimationPredicate: AnimationUpdatePredicate = AnimationUpdatePredicate.ALWAYS_TRUE

    fun setKeySupplier(supplier: (String?) -> String?) = apply {
        this.keySupplier = supplier
    }

    fun applyToAnimations(function: (ObjectMap<String, IAnimation>) -> Unit) = apply {
        function.invoke(animations)
    }

    fun addAnimation(animation: IAnimation) = addAnimation(Animator.DEFAULT_KEY, animation)

    fun addAnimation(key: String, animation: IAnimation) = apply {
        this.animations.put(key, animation)
    }

    fun addAnimations(animationsMap: ObjectMap<String, IAnimation>) = apply {
        animationsMap.forEach { this.animations.put(it.key, it.value) }
    }

    fun addAnimations(vararg animations: GamePair<String, IAnimation>) = apply {
        animations.forEach { this.animations.put(it.first, it.second) }
    }

    fun setUpdateScalar(scalar: Float) = apply {
        this.updateScalar = scalar
    }

    fun setOnChangeKeyListener(listener: (Animator, String?, String?) -> Unit) = apply {
        this.onChangeKey = listener
    }

    fun shouldAnimate(shouldAnimatePredicate: UpdatePredicate) = apply {
        this.shouldAnimatePredicate = shouldAnimatePredicate
    }

    fun shouldUpdateAnimation(shouldUpdateAnimationPredicate: AnimationUpdatePredicate) = apply {
        this.shouldUpdateAnimationPredicate = shouldUpdateAnimationPredicate
    }

    fun build(): Animator {
        require(animations.size > 0) { "Animator must have at least one animation." }
        return Animator(
            keySupplier,
            animations,
            updateScalar,
            onChangeKey,
            shouldAnimatePredicate,
            shouldUpdateAnimationPredicate
        )
    }
}
