package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.IAnimation
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.common.interfaces.IActivatable
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.MegaGameEntity

class WarningSign(services: MegaServices) : MegaGameEntity(services), ISpritesEntity, IAnimatedEntity, IActivatable {

    companion object {
        const val TAG = "WarningSign"

        private const val FRAME_DUR = 0.05f
        private const val LOOP_FRAMES = 6
        private const val INTRO_FRAMES = 2
        private const val INTRO_DUR = INTRO_FRAMES * FRAME_DUR

        private val regions = ObjectMap<String, TextureRegion>()
    }

    override var on = false

    private var wasOn = false
    private val introTimer = Timer(INTRO_DUR)

    val center = Vector2()

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            regions.put("loop", services.assets.getTextureRegion(TextureAsset.DECORATIONS_1.source, TAG))
            regions.put("intro", services.assets.getTextureRegion(TextureAsset.DECORATIONS_1.source, "${TAG}_intro"))
        }
        super.init()
        addComponent(defineUpdatablesComponent())
        addComponent(defineSpritesComponent())
        addComponent(defineAnimationsComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        on = spawnProps.getOrDefault(ConstKeys.ON, false, Boolean::class)
        wasOn = false
        introTimer.setToEnd()

        val center = spawnProps.getOrDefault(ConstKeys.CENTER, Vector2.Zero, Vector2::class)
        this.center.set(center)
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        if (on && !wasOn) introTimer.reset()
        wasOn = on
        introTimer.update(delta)
    })

    private fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(
            TAG, GameSprite(DrawingPriority(DrawingSection.FOREGROUND))
                .also { it.setSize(2f * ConstVals.PPM.toFloat()) }
        )
        .preProcess { _, sprite ->
            sprite.hidden = !on
            sprite.setCenter(center)
        }
        .build()

    private fun defineAnimationsComponent(): AnimationsComponent {
        val animations = objectMapOf<String, IAnimation>(
            "intro" pairTo Animation(regions["intro"], 1, INTRO_FRAMES, FRAME_DUR, false),
            "loop" pairTo Animation(regions["loop"], 1, LOOP_FRAMES, FRAME_DUR, true)
        )
        val animator = Animator({ if (introTimer.isFinished()) "loop" else "intro" }, animations)
        return AnimationsComponentBuilder(this).key(TAG).animator(animator).build()
    }

    override fun getType() = EntityType.DECORATION
}
