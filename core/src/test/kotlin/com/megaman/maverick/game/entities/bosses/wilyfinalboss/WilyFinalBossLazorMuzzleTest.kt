package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.megaman.maverick.game.assets.SoundAsset
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe

private val MUZZLES = listOf("lazor_muzzle_left" to -4f * T, "lazor_muzzle_right" to 4f * T)

class WilyFinalBossLazorMuzzleTest : DescribeSpec({

    lateinit var rig: WilyFinalBossRig

    beforeEach {
        rig = WilyFinalBossRig()
        rig.landPlayers()
        rig.spawnBoss()
    }

    afterEach { rig.dispose() }

    fun keys() = MUZZLES.map {
        (rig.boss.getComponent(AnimationsComponent::class)!!.getAnimator(it.first) as Animator).currentKey
    }

    fun sprites() = rig.boss.getComponent(SpritesComponent::class)!!.let { component ->
        component.preProcess(0f)
        MUZZLES.map { component.sprites[it.first] }
    }

    describe("lazor muzzle flares") {
        it("charge through the start pause, ignite once with the fire sound, then sustain") {
            rig.ticksUntil(240f) { rig.phase1State == "FIRE_LAZORS" && keys()[0] != null } shouldBe true
            keys() shouldBe listOf("muzzle_charge", "muzzle_charge")

            rig.untilLazorsOn() shouldBe true
            keys() shouldBe listOf("muzzle_ignite", "muzzle_ignite")
            rig.soundRequests() shouldContain SoundAsset.LAZOR_FIRE_SOUND

            rig.ticks(0.3f)
            keys() shouldBe listOf("muzzle_sustain", "muzzle_sustain")
        }

        it("sit under the two beam holes and hide after the attack") {
            rig.untilLazorsOn() shouldBe true
            val center = rig.boss.body.getCenter(Vector2())
            sprites().zip(MUZZLES).forEach { (sprite, muzzle) ->
                withClue(muzzle.first) {
                    sprite.hidden shouldBe false
                    sprite.x + sprite.width / 2f shouldBe (center.x + muzzle.second plusOrMinus 0.1f)
                }
            }

            rig.untilLazorsOff() shouldBe true
            sprites().map { it.hidden } shouldBe listOf(true, true)
        }
    }
})
