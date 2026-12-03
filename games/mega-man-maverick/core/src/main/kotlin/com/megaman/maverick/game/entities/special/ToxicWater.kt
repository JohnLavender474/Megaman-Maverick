package com.megaman.maverick.game.entities.special

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.OrderedMap
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.IAnimator
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.objects.GamePair
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.splitAndFlatten
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.entities.contracts.ICullableEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.ConstKeys
import com.maverick.game.engine.ConstVals
import com.maverick.game.engine.MegaServices
import com.maverick.game.engine.assets.TextureAsset
import com.maverick.game.engine.entities.EntityType
import com.maverick.game.engine.entities.MegaEntityFactory
import com.maverick.game.engine.entities.contracts.MegaGameEntity
import com.maverick.game.engine.entities.decorations.Splash.SplashType
import com.maverick.game.engine.entities.utils.getGameCameraCullingLogic
import com.maverick.game.engine.entities.special.Water

class ToxicWater(services: MegaServices) : MegaGameEntity(services), ISpritesEntity, IAnimatedEntity, ICullableEntity {

    companion object {
        const val TAG = "ToxicWater"
        private const val WATER_ALPHA = 0.8f
        private var waterRegion: TextureRegion? = null
        private var waveAnimator: ToxicLiquidAnimator? = null
    }

    private var water: Water? = null
    private val bounds = GameRectangle()

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (waterRegion == null)
            waterRegion = services.assets.getTextureRegion(TextureAsset.SPECIALS_1.source, "$TAG/water")
        if (waveAnimator == null) {
            val waves = services.assets.getTextureRegion(TextureAsset.SPECIALS_1.source, "$TAG/waves")
            waveAnimator = ToxicLiquidAnimator(waves.splitAndFlatten(2, 2, Array()))
        }
        super.init()
        addComponent(defineCullablesComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        ToxicLiquidClock.join(services)

        bounds.set(spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!)
        defineDrawables(bounds)

        val water = MegaEntityFactory.fetch(Water::class)!!
        water.spawn(
            props(
                ConstKeys.HIDDEN pairTo true,
                ConstKeys.BOUNDS pairTo bounds,
                "${ConstKeys.SPLASH}_${ConstKeys.TYPE}" pairTo SplashType.TOXIC
            )
        )
        this.water = water
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()

        water?.destroy()
        water = null

        ToxicLiquidClock.leave(services)
    }

    private fun defineDrawables(bounds: GameRectangle) {
        val sprites = OrderedMap<Any, GameSprite>()
        val animators = Array<GamePair<() -> GameSprite, IAnimator>>()

        val rows = (bounds.getHeight() / (0.5f * ConstVals.PPM)).toInt()
        val columns = (bounds.getWidth() / (0.5f * ConstVals.PPM)).toInt()

        for (x in 0 until columns) for (y in 0 until rows) {
            val posX = bounds.getX() + (0.5f * x * ConstVals.PPM)
            val posY = bounds.getY() + (0.5f * y * ConstVals.PPM)

            val sprite = GameSprite(DrawingPriority(DrawingSection.FOREGROUND, 10))
            sprite.setBounds(posX, posY, 0.5f * ConstVals.PPM, 0.5f * ConstVals.PPM)
            sprite.setAlpha(WATER_ALPHA)
            sprites.put("${x}_${y}", sprite)

            when (y) {
                rows - 1 -> animators.add({ sprite } pairTo waveAnimator!!)
                else -> sprite.setRegion(waterRegion!!)
            }
        }

        addComponent(SpritesComponent(sprites))
        addComponent(AnimationsComponent(animators))
    }

    private fun defineCullablesComponent(): CullablesComponent {
        val cullOutOfBounds = getGameCameraCullingLogic(services.gameCamera, { bounds })
        return CullablesComponent(objectMapOf(ConstKeys.CULL_OUT_OF_BOUNDS pairTo cullOutOfBounds))
    }

    override fun getType() = EntityType.SPECIAL
}
