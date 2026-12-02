package com.maverick.game.engine.animations

import com.badlogic.gdx.utils.OrderedMap
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import io.mockk.every
import io.mockk.mockk

class AnimationsComponentTest : DescribeSpec({

    describe("putAnimator with a sprite key") {
        it("keeps the animator of the default sprite") {
            val defaultSprite = mockk<GameSprite>(relaxed = true)
            val extraSprite = mockk<GameSprite>(relaxed = true)
            val sprites = OrderedMap<Any, GameSprite>()
            sprites.put(SpritesComponent.DEFAULT_KEY, defaultSprite)
            sprites.put("extra", extraSprite)
            val entity = mockk<ISpritesEntity> {
                every { this@mockk.sprites } returns sprites
                every { this@mockk.defaultSprite } returns defaultSprite
            }
            val defaultAnimator = mockk<IAnimator>(relaxed = true)
            val extraAnimator = mockk<IAnimator>(relaxed = true)

            val component = AnimationsComponent(entity = entity, animator = defaultAnimator)
            component.putAnimator(key = "extra", animator = extraAnimator)

            component.getAnimator(AnimationsComponent.DEFAULT_KEY) shouldBeSameInstanceAs defaultAnimator
            component.getAnimatedSprite(AnimationsComponent.DEFAULT_KEY) shouldBeSameInstanceAs defaultSprite
            component.containsAnimator("extra") shouldBe true
            component.getAnimator("extra") shouldBeSameInstanceAs extraAnimator
            component.getAnimatedSprite("extra") shouldBeSameInstanceAs extraSprite
        }
    }
})
