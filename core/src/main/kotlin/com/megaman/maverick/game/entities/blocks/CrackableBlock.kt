package com.megaman.maverick.game.entities.blocks

import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.world.body.getBounds

class CrackableBlock(services: MegaServices) : Block(services), ISpritesEntity {

    companion object {
        const val TAG = "CrackableBlock"

        private const val BOUNDS_TOLERANCE = 0.03125f * ConstVals.PPM
    }

    private var cracks: WallCracks? = null
    private val crackSprites = Array<GameSprite>()

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        WallCrackArt.load(
            services = services,
            regionKey = WallCrackArt.DRILL_CRACK_REGION_KEY
        )
        super.init()
        addComponent(defineSpritesComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        super.onSpawn(spawnProps)
        val id = mapObjectIdForDamage(
            tag = TAG,
            spawnProps = spawnProps
        )
        cracks = services.levelState.wallCracksOf(id)
        GameLogger.debug(TAG, "onSpawn(): mapObjectId=$id, cracks=${cracks?.cracks?.size}")
    }

    override fun onDestroy() {
        super.onDestroy()
        cracks = null
    }

    /** Gives `null` when the crack at this point is already a hole, or when this block is destroyed. */
    fun drill(faceX: Float, floorY: Float, drilledFromLeft: Boolean) = cracks?.drill(
        faceX = faceX,
        floorY = floorY,
        drilledFromLeft = drilledFromLeft
    )

    fun crackAt(faceX: Float, floorY: Float, drilledFromLeft: Boolean) = cracks?.crackAt(
        faceX = faceX,
        floorY = floorY,
        drilledFromLeft = drilledFromLeft
    )

    private fun defineSpritesComponent(): SpritesComponent {
        val component = SpritesComponent()
        component.putSprite(
            key = crackSpriteKey(0),
            sprite = addCrackSprite()
        )
        component.putPreProcess(crackSpriteKey(0)) { _, _ -> placeCrackSprites() }
        return component
    }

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
                WallCrackArt.place(
                    sprite = crackSprites[used],
                    crack = crack,
                    regionKey = WallCrackArt.DRILL_CRACK_REGION_KEY,
                    offsetX = 0f
                )
                used++
            }
        }
        for (index in used until crackSprites.size) crackSprites[index].hidden = true
    }

    private fun addCrackSprite(): GameSprite {
        val sprite = GameSprite(
            DrawingPriority(
                section = DrawingSection.PLAYGROUND,
                value = WallCrackArt.SPRITE_PRIORITY_VALUE
            )
        )
        sprite.hidden = true
        crackSprites.add(sprite)
        return sprite
    }

    private fun crackSpriteKey(index: Int) = "crack_$index"
}
