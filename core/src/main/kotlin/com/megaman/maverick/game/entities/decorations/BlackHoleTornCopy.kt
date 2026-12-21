package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.FloatArray as GdxFloatArray
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SliceAxis
import com.maverick.game.engine.drawables.sprites.SpriteSliceOffsets
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.utils.misc.NesPixelGrid

/**
 * A torn copy of a player's sprite that flashes up around a black hole's core while his center is in it (`Starkner`):
 * it appears [MIN_REACH] to [MAX_REACH] tiles off the sprite in a random direction, torn into strips of [STRIP_SIZE]
 * NES px that slide apart sideways, blinks every [FLASH_TIME], and fades out over [LIFE]. The copy keeps the frame and
 * the flip that the player showed at its spawn.
 */
class BlackHoleTornCopy(services: MegaServices) : MegaGameEntity(services), ISpritesEntity {

    companion object {
        const val TAG = "BlackHoleTornCopy"
        internal const val LIFE = 0.3f
        internal const val FLASH_TIME = 0.05f
        internal const val MIN_REACH = 0.75f
        internal const val MAX_REACH = 2f
        internal const val STRIP_SIZE = 2
        internal const val MAX_TEAR = 6
        internal const val START_ALPHA = 0.8f
        /** Below the player's body (1) and above the black hole (-1). */
        private const val PRIORITY = 0
        private val TINT = Color(0.75f, 0.6f, 1f, 1f)
    }

    private val timer = Timer(LIFE)
    private val position = Vector2()
    private val tears = GdxFloatArray()
    private val slices = SpriteSliceOffsets()

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        super.init()
        addComponent(defineSpritesComponent())
        addComponent(UpdatablesComponent({ delta ->
            timer.update(delta)
            if (timer.isFinished()) destroy()
        }))
    }

    override fun onSpawn(spawnProps: Properties) {
        super.onSpawn(spawnProps)
        val source = spawnProps.get(ConstKeys.SPRITE, GameSprite::class)!!
        val sprite = defaultSprite
        sprite.set(source)
        sprite.setOriginCenter()

        val random = services.random
        val degrees = random.nextFloat(0f, 360f)
        val reach = random.nextFloat(MIN_REACH, MAX_REACH) * ConstVals.PPM
        position.set(
            snap(sprite.x + MathUtils.cosDeg(degrees) * reach),
            snap(sprite.y + MathUtils.sinDeg(degrees) * reach)
        )

        tears.clear()
        val strips = MathUtils.ceil(sprite.height / (STRIP_SIZE * NesPixelGrid.PIXEL))
        for (i in 0 until strips) {
            val side = if (i % 2 == 0) 1 else -1
            tears.add((side * random.nextInt(1, MAX_TEAR)).toFloat())
        }
        timer.reset()
    }

    private fun snap(value: Float) = MathUtils.round(value / NesPixelGrid.PIXEL) * NesPixelGrid.PIXEL

    private fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, PRIORITY))
        sprite.sliceOffsets = slices
        val component = SpritesComponent(sprite)
        component.putPreProcess { _, _ -> placeCopy(sprite) }
        return component
    }

    private fun placeCopy(sprite: GameSprite) {
        val progress = timer.getRatio()
        sprite.hidden = MathUtils.floor(timer.time / FLASH_TIME) % 2 == 1
        sprite.setPosition(position.x, position.y)
        sprite.setColor(TINT.r, TINT.g, TINT.b, START_ALPHA * (1f - progress))

        slices.sliceSize = STRIP_SIZE * NesPixelGrid.PIXEL
        slices.axis = SliceAxis.ROWS
        slices.offsets.clear()
        val spread = MathUtils.lerp(0.5f, 1f, progress)
        for (i in 0 until tears.size)
            slices.offsets.add(MathUtils.round(tears[i] * spread) * NesPixelGrid.PIXEL)
    }

    override fun getType() = EntityType.DECORATION
}
