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
import com.maverick.game.engine.entities.body
import com.megaman.lostmemories.assets.LostMemoriesTextureAsset
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.utils.MegaUtilMethods
import com.megaman.maverick.game.world.body.getCenter
import kotlin.math.max
import kotlin.math.min

class MockBossA(services: MegaServices) : AbstractMockBoss(services) {

    companion object {
        const val TAG = "MockBossA"
        private const val STAND_DUR = 1.2f
        private const val MIN_AIR_DUR = 0.2f
        private const val AIR_SHOT_ANIM_DUR = 0.3f
        private const val SHOOT_DUR = 0.9f
        private const val JUMP_IMPULSE_Y = 14f
        private const val MAX_JUMP_SPEED_X = 10f
        private val SHOT_TIMES = gdxArrayOf(0.15f, 0.45f, 0.75f)
        private val regions = ObjectMap<String, TextureRegion>()
    }

    private enum class MockBossAState { STAND, JUMP, SHOOT }

    private lateinit var state: MockBossAState
    private val standTimer = Timer(STAND_DUR)
    private val airTimer = Timer(MIN_AIR_DUR)
    private val airShotAnimTimer = Timer(AIR_SHOT_ANIM_DUR)
    private val shootTimer = Timer(SHOOT_DUR)
    private var airShotFired = false
    private var shotsFired = 0

    override fun init(vararg params: Any) {
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(LostMemoriesTextureAsset.DISTRIBUTOR_MAN.source)
            gdxArrayOf("Stand", "Jump", "JumpShock", "Shock").forEach { key ->
                // TODO: temporary art reused from DistributorMan/<Stand, Jump, JumpShock, Shock> (item 185)
                regions.put(key, atlas.findRegion(key))
            }
        }
        super.init()
        addComponent(defineAnimationsComponent())
    }

    override fun onFightReset() {
        state = MockBossAState.STAND
        standTimer.reset()
        airTimer.reset()
        airShotAnimTimer.setToEnd()
        shootTimer.reset()
        airShotFired = false
        shotsFired = 0
    }

    override fun updateFight(delta: Float) {
        when (state) {
            MockBossAState.STAND -> {
                body.physics.velocity.x = 0f
                faceTarget()
                standTimer.update(delta)
                if (standTimer.isFinished() && isGrounded()) jump()
            }

            MockBossAState.JUMP -> {
                airTimer.update(delta)
                airShotAnimTimer.update(delta)
                if (!airShotFired && body.physics.velocity.y <= 0f) {
                    faceTarget()
                    fireBulletAtTarget(angleOffset = 0f)
                    airShotFired = true
                    airShotAnimTimer.reset()
                }
                if (airTimer.isFinished() && isGrounded() && body.physics.velocity.y <= 0f) {
                    body.physics.velocity.x = 0f
                    state = MockBossAState.SHOOT
                    shootTimer.reset()
                    shotsFired = 0
                }
            }

            MockBossAState.SHOOT -> {
                body.physics.velocity.x = 0f
                faceTarget()
                shootTimer.update(delta)
                if (shotsFired < SHOT_TIMES.size && shootTimer.time >= SHOT_TIMES[shotsFired]) {
                    fireBulletAtTarget(angleOffset = 0f)
                    shotsFired++
                }
                if (shootTimer.isFinished()) {
                    state = MockBossAState.STAND
                    standTimer.reset()
                }
            }
        }
    }

    private fun jump() {
        faceTarget()
        val impulse = MegaUtilMethods.calculateJumpImpulse(
            body.getCenter(), targetPlayer.body.getCenter(), JUMP_IMPULSE_Y * ConstVals.PPM
        )
        val maxSpeedX = MAX_JUMP_SPEED_X * ConstVals.PPM
        body.physics.velocity.set(max(-maxSpeedX, min(maxSpeedX, impulse.x)), impulse.y)
        state = MockBossAState.JUMP
        airTimer.reset()
        airShotFired = false
    }

    private fun defineAnimationsComponent(): AnimationsComponent {
        val keySupplier: (String?) -> String? = {
            when (state) {
                MockBossAState.STAND -> "Stand"
                MockBossAState.JUMP -> if (airShotAnimTimer.isFinished()) "Jump" else "JumpShock"
                MockBossAState.SHOOT -> "Shock"
            }
        }
        val animations = objectMapOf<String, IAnimation>(
            "Stand" pairTo Animation(regions["Stand"], 1, 2, gdxArrayOf(1f, 0.15f), loop = true),
            "Jump" pairTo Animation(regions["Jump"]),
            "JumpShock" pairTo Animation(regions["JumpShock"], 1, 2, 0.1f, loop = true),
            "Shock" pairTo Animation(regions["Shock"], 1, 2, 0.1f, loop = true)
        )
        return AnimationsComponent(this, Animator(keySupplier, animations))
    }
}
