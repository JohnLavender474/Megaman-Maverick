package com.megaman.lostmemories.entities.bosses

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.animations.IAnimation
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.time.Timer
import com.megaman.lostmemories.assets.LostMemoriesTextureAsset
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices

class MockBossB(services: MegaServices) : AbstractMockBoss(services) {

    companion object {
        const val TAG = "MockBossB"
        private const val STAND_DUR = 1f
        private const val SHOOT_DUR = 0.8f
        private const val SPREAD_TIME = 0.3f
        private const val DASH_SPEED = 12f
        private const val MAX_DASH_DUR = 2.5f
        private val SPREAD_ANGLES = gdxArrayOf(-20f, -10f, 0f, 10f, 20f)
        private val regions = ObjectMap<String, TextureRegion>()
    }

    private enum class MockBossBState { STAND, SHOOT, DASH }

    private lateinit var state: MockBossBState
    private val standTimer = Timer(STAND_DUR)
    private val shootTimer = Timer(SHOOT_DUR)
    private val dashTimer = Timer(MAX_DASH_DUR)
    private var spreadFired = false

    override fun init(vararg params: Any) {
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(LostMemoriesTextureAsset.BLUNT_MAN.source)
            gdxArrayOf("Stand", "Flex", "Slide").forEach { key ->
                // TODO: temporary art reused from BluntMan/<Stand, Flex, Slide> (item 185)
                regions.put(key, atlas.findRegion(key))
            }
        }
        super.init()
        addComponent(defineAnimationsComponent())
    }

    override fun onFightReset() {
        state = MockBossBState.STAND
        standTimer.reset()
        shootTimer.reset()
        dashTimer.reset()
        spreadFired = false
    }

    override fun updateFight(delta: Float) {
        when (state) {
            MockBossBState.STAND -> {
                body.physics.velocity.x = 0f
                faceTarget()
                standTimer.update(delta)
                if (standTimer.isFinished() && isGrounded()) {
                    state = MockBossBState.SHOOT
                    shootTimer.reset()
                    spreadFired = false
                }
            }

            MockBossBState.SHOOT -> {
                body.physics.velocity.x = 0f
                shootTimer.update(delta)
                if (!spreadFired && shootTimer.time >= SPREAD_TIME) {
                    faceTarget()
                    SPREAD_ANGLES.forEach { angle -> fireBulletAtTarget(angleOffset = angle) }
                    spreadFired = true
                }
                if (shootTimer.isFinished()) {
                    faceTarget()
                    state = MockBossBState.DASH
                    dashTimer.reset()
                }
            }

            MockBossBState.DASH -> {
                body.physics.velocity.x = DASH_SPEED * ConstVals.PPM * facing.value
                dashTimer.update(delta)
                if (isTouchingWallAhead() || dashTimer.isFinished()) {
                    body.physics.velocity.x = 0f
                    state = MockBossBState.STAND
                    standTimer.reset()
                }
            }
        }
    }

    private fun defineAnimationsComponent(): AnimationsComponent {
        val keySupplier: (String?) -> String? = {
            when (state) {
                MockBossBState.STAND -> "Stand"
                MockBossBState.SHOOT -> "Flex"
                MockBossBState.DASH -> "Slide"
            }
        }
        val animations = objectMapOf<String, IAnimation>(
            "Stand" pairTo Animation(regions["Stand"], 1, 2, gdxArrayOf(1f, 0.15f), loop = true),
            "Flex" pairTo Animation(regions["Flex"], 1, 2, 0.15f, loop = false),
            "Slide" pairTo Animation(regions["Slide"])
        )
        return AnimationsComponent(this, Animator(keySupplier, animations))
    }
}
