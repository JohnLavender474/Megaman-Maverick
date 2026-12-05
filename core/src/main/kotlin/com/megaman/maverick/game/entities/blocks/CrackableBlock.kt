package com.megaman.maverick.game.entities.blocks

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.state.mapObjectId
import com.megaman.maverick.game.world.body.getBounds

class CrackableBlock(services: MegaServices) : Block(services), ISpritesEntity {

    companion object {
        const val TAG = "CrackableBlock"

        private const val GROWTH_FRAMES = 5
        private const val GROWTH_FRAME_DUR = 0.1f

        private const val CRACK_ART_SIZE = 16
        private const val CRACK_SIZE = CRACK_ART_SIZE * 2f
        private const val CRACK_SPRITE_PRIORITY_VALUE = -2
        private const val BOUNDS_TOLERANCE = 1f

        private val growthFrames = Array<Array<TextureRegion>>()

        private fun growthFrameIndex(growthTime: Float) =
            (growthTime / GROWTH_FRAME_DUR).toInt().coerceIn(0, GROWTH_FRAMES - 1)
    }

    private var cracks: WallCracks? = null
    private val crackSprites = Array<GameSprite>()

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (growthFrames.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.PLATFORMS_1.source)
            for (stage in 1..WallCracks.MAX_STAGE) {
                val strip = atlas.findRegion("$TAG/crack_grow", stage)
                    ?: throw IllegalStateException("Region is null: $TAG/crack_grow index $stage")
                val frames = Array<TextureRegion>()
                for (frame in 0 until GROWTH_FRAMES)
                    frames.add(TextureRegion(strip, 0, frame * CRACK_ART_SIZE, CRACK_ART_SIZE, CRACK_ART_SIZE))
                growthFrames.add(frames)
            }
        }
        super.init()
        val component = SpritesComponent()
        component.putSprite(crackSpriteKey(0), addCrackSprite())
        component.putPreProcess(crackSpriteKey(0)) { _, _ -> placeCrackSprites() }
        addComponent(component)
    }

    override fun onSpawn(spawnProps: Properties) {
        super.onSpawn(spawnProps)
        val id = mapObjectId
        cracks = if (id != null) services.levelState.wallCracksOf(id) else null
        GameLogger.debug(TAG, "onSpawn(): mapObjectId=$id, cracks=${cracks?.cracks?.size}")
    }

    override fun onDestroy() {
        super.onDestroy()
        cracks = null
    }

    /** Gives `null` when this block has no map-object id, or when the crack at this point is already a hole. */
    fun drill(faceX: Float, floorY: Float, drilledFromLeft: Boolean) = cracks?.drill(faceX, floorY, drilledFromLeft)

    private fun placeCrackSprites() {
        var used = 0
        val cracks = this.cracks
        if (cracks != null) {
            val bounds = body.getBounds()
            for (index in 0 until cracks.cracks.size) {
                val crack = cracks.cracks[index]
                if (crack.faceX < bounds.getX() - BOUNDS_TOLERANCE ||
                    crack.faceX > bounds.getMaxX() + BOUNDS_TOLERANCE ||
                    crack.floorY < bounds.getY() - BOUNDS_TOLERANCE ||
                    crack.floorY > bounds.getMaxY() + BOUNDS_TOLERANCE
                ) continue
                if (used == crackSprites.size) sprites.put(crackSpriteKey(used), addCrackSprite())
                placeCrackSprite(crackSprites[used], crack)
                used++
            }
        }
        for (index in used until crackSprites.size) crackSprites[index].hidden = true
    }

    private fun placeCrackSprite(sprite: GameSprite, crack: WallCrack) {
        val frame = if (crack.growing) growthFrameIndex(crack.growthTime) else GROWTH_FRAMES - 1
        sprite.setRegion(growthFrames[crack.stage - 1][frame])
        sprite.setSize(CRACK_SIZE, CRACK_SIZE)
        val x = if (crack.drilledFromLeft) crack.faceX else crack.faceX - CRACK_SIZE
        sprite.setPosition(x, crack.floorY)
        sprite.setFlip(!crack.drilledFromLeft, false)
        sprite.hidden = false
    }

    private fun addCrackSprite(): GameSprite {
        val sprite = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, CRACK_SPRITE_PRIORITY_VALUE))
        sprite.hidden = true
        crackSprites.add(sprite)
        return sprite
    }

    private fun crackSpriteKey(index: Int) = "crack_$index"
}
