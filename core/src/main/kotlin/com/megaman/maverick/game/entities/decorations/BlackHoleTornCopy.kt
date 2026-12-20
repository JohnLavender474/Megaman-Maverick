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
 * A torn copy of a player's sprite that a black hole's core holds (`Starkner`): it starts [START_REACH] tiles off the
 * player in a random direction, torn into strips of [STRIP_SIZE] NES px that slide apart sideways, and falls back into
 * the hole's center over [LIFE], shrinking and fading. The copy keeps the frame that the player showed at its spawn.
 */
class BlackHoleTornCopy(services: MegaServices) : MegaGameEntity(services), ISpritesEntity {

    companion object {
        const val TAG = "BlackHoleTornCopy"
        internal const val LIFE = 0.35f
        internal const val START_REACH = 1f
        internal const val STRIP_SIZE = 2
        internal const val MAX_TEAR = 6
        internal const val END_SCALE = 0.3f
        internal const val START_ALPHA = 0.7f
        private const val PRIORITY = 0
        private val TINT = Color(0.75f, 0.6f, 1f, 1f)
    }

    private val timer = Timer(LIFE)
    private val start = Vector2()
    private val center = Vector2()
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
        center.set(spawnProps.get(ConstKeys.POSITION, Vector2::class)!!)

        val sprite = defaultSprite
        sprite.set(source)
        sprite.setOriginCenter()
        val degrees = services.random.nextFloat(0f, 360f)
        val reach = START_REACH * ConstVals.PPM
        start.set(sprite.x, sprite.y).add(MathUtils.cosDeg(degrees) * reach, MathUtils.sinDeg(degrees) * reach)

        tears.clear()
        val strips = MathUtils.ceil(sprite.height / (STRIP_SIZE * NesPixelGrid.PIXEL))
        for (i in 0 until strips) {
            val side = if (i % 2 == 0) 1 else -1
            tears.add((side * services.random.nextInt(1, MAX_TEAR)).toFloat())
        }
        timer.reset()
    }

    private fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, PRIORITY))
        sprite.sliceOffsets = slices
        val component = SpritesComponent(sprite)
        component.putPreProcess { _, _ -> placeCopy(sprite) }
        return component
    }

    private fun placeCopy(sprite: GameSprite) {
        val progress = timer.getRatio()
        val width = sprite.width
        val height = sprite.height
        val x = MathUtils.lerp(start.x, center.x - width / 2f, progress)
        val y = MathUtils.lerp(start.y, center.y - height / 2f, progress)
        sprite.setPosition(
            MathUtils.round(x / NesPixelGrid.PIXEL) * NesPixelGrid.PIXEL,
            MathUtils.round(y / NesPixelGrid.PIXEL) * NesPixelGrid.PIXEL
        )
        sprite.setScale(MathUtils.lerp(1f, END_SCALE, progress))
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
