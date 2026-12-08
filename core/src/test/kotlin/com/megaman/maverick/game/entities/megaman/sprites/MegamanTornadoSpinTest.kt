package com.megaman.maverick.game.entities.megaman.sprites

import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.components.require
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.locks.lock
import com.maverick.game.engine.locks.unlock
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.behaviors.BehaviorType
import com.megaman.maverick.game.entities.megaman.MegamanSpawnedRig
import com.megaman.maverick.game.entities.megaman.components.MEGAMAN_SPRITE_KEY
import com.megaman.maverick.game.locks.MegaLockGroup
import com.megaman.maverick.game.locks.MegaLockReason
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.clearMocks
import io.mockk.every
import io.mockk.mockk
import io.mockk.unmockkAll

private const val FRAME_DELTA = 0.02f
private const val FRAMES = 20

private class SizedAtlas {

    private val texture = mockk<Texture>(relaxed = true)
    private val atlas = mockk<TextureAtlas>()

    fun stub(services: MegaServices) {
        every { texture.width } returns 1024
        every { texture.height } returns 1024
        every { atlas.findRegion(any()) } returns AtlasRegion(texture, 0, 0, 192, 96)
        every { atlas.regions } returns Array()
        every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
    }

    fun clearRecordedCalls() = clearMocks(texture, atlas, answers = false, childMocks = false)
}

class MegamanTornadoSpinTest : DescribeSpec({

    lateinit var atlas: SizedAtlas
    lateinit var rig: MegamanSpawnedRig

    fun sprite(): GameSprite = rig.megaman.require(SpritesComponent::class).sprites[MEGAMAN_SPRITE_KEY]!!

    fun drawFrame() {
        val animator = rig.megaman.require(AnimationsComponent::class).getAnimator(MEGAMAN_SPRITE_KEY) as Animator
        animator.animate(sprite(), FRAME_DELTA)
        rig.megaman.require(SpritesComponent::class).preProcess(FRAME_DELTA)
    }

    fun flipsOverFrames(): List<Boolean> = (0 until FRAMES).map {
        drawFrame()
        sprite().isFlipX
    }

    fun catch() = rig.megaman.lock(MegaLockGroup.MOVEMENT, MegaLockReason.SAND_TORNADO)

    fun release() = rig.megaman.unlock(MegaLockGroup.MOVEMENT, MegaLockReason.SAND_TORNADO)

    beforeEach {
        atlas = SizedAtlas()
        rig = MegamanSpawnedRig(atlas::stub)
        rig.megaman.shooting = false
    }

    afterEach {
        atlas.clearRecordedCalls()
        unmockkAll()
    }

    describe("the animation key while a sand tornado holds Megaman") {

        it("is spin") {
            catch()

            rig.megaman.getAnimationKey(null) shouldBe "spin"
        }

        it("is spin before every behavior key") {
            catch()
            rig.setActive(BehaviorType.GROUND_SLIDING)
            rig.setActive(BehaviorType.JUMPING)
            rig.setActive(BehaviorType.AIR_DASHING)

            rig.megaman.getAnimationKey(null) shouldBe "spin"
        }

        it("is damaged after a hit") {
            catch()
            rig.hurt()

            rig.megaman.getAnimationKey(null) shouldBe "damaged"
        }

        it("follows the normal rules after the release") {
            catch()
            release()

            rig.megaman.getAnimationKey(null) shouldBe "stand"
        }
    }

    describe("the sprite flip while a sand tornado holds Megaman") {

        it("follows the facing in every frame, with no toggle") {
            catch()

            rig.megaman.facing = Facing.RIGHT
            flipsOverFrames().distinct() shouldBe listOf(false)

            rig.megaman.facing = Facing.LEFT
            flipsOverFrames().distinct() shouldBe listOf(true)
        }

        it("follows the facing after the release") {
            catch()
            rig.megaman.facing = Facing.LEFT
            flipsOverFrames()
            release()

            rig.megaman.facing = Facing.RIGHT
            flipsOverFrames().distinct() shouldBe listOf(false)
        }
    }
})
