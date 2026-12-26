package com.megaman.maverick.game.entities.enemies

import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.contracts.AbstractEnemy
import io.kotest.matchers.shouldBe

inline fun <reified T : AbstractEnemy> MetRig.spawnEnemy(x: Float, y: Float): T {
    val enemy = MegaEntityFactory.fetch(T::class)!!
    enemy.spawn(
        props(
            ConstKeys.BOUNDS pairTo GameRectangle(
                x = (x - 0.5f) * MET_PPM,
                y = y * MET_PPM,
                width = MET_PPM,
                height = MET_PPM
            ),
            ConstKeys.CULL_EVENTS pairTo false
        )
    ) shouldBe true
    engine.update(0f)
    return enemy
}

fun AbstractEnemy.animationKey(tag: String): String {
    val animator = getComponent(AnimationsComponent::class)!!.getAnimator(tag) as Animator
    return animator.keySupplier(animator.currentKey)!!
}

fun AbstractEnemy.centerX() = (body.getX() + body.getWidth() / 2f) / MET_PPM
