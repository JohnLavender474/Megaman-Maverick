package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.MegaGameEntity

class DefeatBlast(services: MegaServices) : MegaGameEntity(services), ISpritesEntity {

    companion object {
        const val TAG = "DefeatBlast"
        private const val FRAME_DUR = 0.06f
        private const val ART_PIXEL = 2f

        const val HEAD = "BigAssMaverickRobot/Defeat/blast_head"
        const val HAND = "BigAssMaverickRobot/Defeat/blast_hand"
    }

    internal lateinit var key: String
        private set

    private val center = Vector2()
    private val lifeTimer = Timer()
    private val animations = ObjectMap<String, Animation>()
    private lateinit var animation: Animation

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        super.init()
        putAnimation(HEAD)
        putAnimation(HAND)
        addComponent(UpdatablesComponent({ delta ->
            lifeTimer.update(delta)
            if (lifeTimer.isFinished()) destroy()
        }))
        addComponent(defineSpritesComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        key = spawnProps.get(ConstKeys.KEY, String::class)!!
        center.set(spawnProps.get(ConstKeys.POSITION, Vector2::class)!!)

        animation = animations[key]!!
        animation.reset()
        lifeTimer.resetDuration(animation.getDuration())
    }

    private fun putAnimation(name: String) {
        val region = services.assets.getTextureRegion(
            atlas = TextureAsset.INTRO_BOSS_DEFEAT.source,
            region = name
        )
        animations.put(
            name,
            Animation(
                region = region,
                rows = 1,
                columns = region.regionWidth / region.regionHeight,
                frameDuration = FRAME_DUR,
                loop = false
            )
        )
    }

    private fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(TAG, GameSprite(DrawingPriority(DrawingSection.FOREGROUND, 0)))
        .preProcess { _, sprite ->
            animation.setCurrentTime(lifeTimer.time)
            val frame = animation.getCurrentRegion()
            sprite.setRegion(frame)
            sprite.setSize(frame.regionWidth * ART_PIXEL, frame.regionHeight * ART_PIXEL)
            sprite.setCenter(center.x, center.y)
        }
        .build()

    override fun getType() = EntityType.DECORATION
}
