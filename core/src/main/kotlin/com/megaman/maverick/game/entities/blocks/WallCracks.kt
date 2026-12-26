package com.megaman.maverick.game.entities.blocks

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.putIfAbsentAndGet
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.splitAndFlatten
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.levels.LevelState

class WallCrack(val faceX: Float, val floorY: Float, val drilledFromLeft: Boolean) {

    companion object {
        const val GROWTH_FRAMES = 5
        const val GROWTH_FRAME_DUR = 0.1f
    }

    var stage = 1
        private set
    var growing = false
        private set
    var growthTime = 0f
        private set

    fun grow(time: Float) {
        growing = true
        growthTime = time
    }

    fun stopGrowing() {
        growing = false
        growthTime = 0f
    }

    fun shownFrame() =
        if (growing) (growthTime / GROWTH_FRAME_DUR).toInt().coerceIn(0, GROWTH_FRAMES - 1) else GROWTH_FRAMES - 1

    internal fun advance(): Boolean {
        if (stage >= WallCracks.MAX_STAGE) return false
        stage++
        return true
    }
}

class WallCracks {

    companion object {
        const val MAX_STAGE = 3
        const val SAME_CRACK_DISTANCE = 0.5f * ConstVals.PPM
    }

    val cracks = Array<WallCrack>()

    /** Advances the near crack on the same face, or adds one at stage 1. Gives `null` on a hole: nothing grows. */
    fun drill(faceX: Float, floorY: Float, drilledFromLeft: Boolean): WallCrack? {
        val crack = crackAt(
            faceX = faceX,
            floorY = floorY,
            drilledFromLeft = drilledFromLeft
        )
        if (crack != null) return if (crack.advance()) crack else null
        val newCrack = WallCrack(
            faceX = faceX,
            floorY = floorY,
            drilledFromLeft = drilledFromLeft
        )
        cracks.add(newCrack)
        return newCrack
    }

    fun crackAt(faceX: Float, floorY: Float, drilledFromLeft: Boolean): WallCrack? {
        for (index in 0 until cracks.size) {
            val crack = cracks[index]
            if (crack.drilledFromLeft != drilledFromLeft) continue
            val dx = crack.faceX - faceX
            val dy = crack.floorY - floorY
            if (dx * dx + dy * dy > SAME_CRACK_DISTANCE * SAME_CRACK_DISTANCE) continue
            return crack
        }
        return null
    }
}

fun LevelState.wallCracksOf(crackableBlockId: Int) =
    objectData.putIfAbsentAndGet("${CrackableBlock.TAG}/$crackableBlockId") { WallCracks() } as WallCracks

internal fun mapObjectIdForDamage(tag: String, spawnProps: Properties) = spawnProps.get(ConstKeys.ID, Int::class)
    ?: throw IllegalArgumentException(
        "$tag needs a map-object id (${ConstKeys.ID}) to keep its damage for the level: $spawnProps"
    )

object WallCrackArt {

    const val DRILL_CRACK_REGION_KEY = "${CrackableBlock.TAG}/crack_grow"
    const val VIBRATION_CRACK_REGION_KEY = "${CrackableBlock.TAG}/vibration_crack_grow"
    const val ART_SIZE = 16
    const val WORLD_SIZE = 1f * ConstVals.PPM
    const val SPRITE_PRIORITY_VALUE = -2

    private val growthFrames = ObjectMap<String, Array<Array<TextureRegion>>>()

    fun load(services: MegaServices, regionKey: String) {
        if (growthFrames.containsKey(regionKey)) return
        val atlas = services.assets.getTextureAtlas(TextureAsset.PLATFORMS_1.source)
        val stages = Array<Array<TextureRegion>>()
        for (stage in 1..WallCracks.MAX_STAGE) {
            val strip = atlas.findRegion(regionKey, stage)
                ?: throw IllegalStateException("Region is null: $regionKey index $stage")
            val frames = strip.splitAndFlatten(
                rows = WallCrack.GROWTH_FRAMES,
                columns = 1,
                out = Array()
            )
            stages.add(frames)
        }
        growthFrames.put(regionKey, stages)
    }

    fun place(sprite: GameSprite, crack: WallCrack, regionKey: String, offsetX: Float) {
        sprite.setRegion(growthFrames[regionKey][crack.stage - 1][crack.shownFrame()])
        sprite.setSize(WORLD_SIZE, WORLD_SIZE)
        val x = offsetX + if (crack.drilledFromLeft) crack.faceX else crack.faceX - WORLD_SIZE
        sprite.setPosition(x, crack.floorY)
        sprite.setFlip(!crack.drilledFromLeft, false)
        sprite.hidden = false
    }
}
