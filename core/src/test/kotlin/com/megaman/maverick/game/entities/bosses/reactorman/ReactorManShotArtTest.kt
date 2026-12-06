package com.megaman.maverick.game.entities.bosses.reactorman

import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.megaman.maverick.game.entities.projectiles.ReactorManProjectile
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class ReactorManShotArtTest : DescribeSpec({

    lateinit var rig: ReactorManRig

    beforeEach { rig = ReactorManRig() }

    afterEach { rig.dispose() }

    fun shotKey(shot: ReactorManProjectile): String? {
        var key: String? = null
        shot.getComponent(AnimationsComponent::class)!!.forEachAnimator { _, sprite, animator ->
            animator.animate(sprite, 0f)
            key = (animator as Animator).currentKey
        }
        return key
    }

    describe("the Reactor Man shot art") {
        it("shows the charge strip while the held ball grows, then the big atom") {
            rig.startFight()
            rig.ticksUntil(3f) { rig.animKey == "charge" } shouldBe true
            val ball = rig.liveBalls().single()
            shotKey(ball) shouldBe "charge"
            rig.ticksUntil(0.45f) { false }
            ball.active shouldBe false
            shotKey(ball) shouldBe "big"
        }
    }
})
