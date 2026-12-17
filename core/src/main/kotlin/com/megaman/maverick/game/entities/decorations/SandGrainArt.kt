package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.assets.AssetManager
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.drawables.sprites.splitAndFlatten
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.weather.StormRoomMap
import com.megaman.maverick.game.weather.drawDebrisPiece
import com.megaman.maverick.game.weather.drawDebrisRect

/** The one-NES-px sand grains of the sandstorm atlas (`Decor/grain`, [COLORS] colors). */
object SandGrainArt {

    const val COLORS = 5
    const val SIZE = StormRoomMap.GAME_PX_PER_NES_PX
    private const val REGION = "Decor/grain"

    val frames = Array<TextureRegion>()

    fun loadFrames(assets: AssetManager) {
        if (!frames.isEmpty) return
        assets.getTextureRegion(
            atlas = TextureAsset.SANDSTORM.source,
            region = REGION
        ).splitAndFlatten(
            rows = 1,
            columns = COLORS,
            out = frames
        )
    }

    fun drawGrain(batch: Batch, color: Int, centerX: Float, centerY: Float) = drawDebrisPiece(
        batch = batch,
        region = frames[color],
        centerX = centerX,
        centerY = centerY,
        size = SIZE,
        scaleX = 1f,
        rotation = 0f
    )

    fun drawRowRun(batch: Batch, color: Int, left: Float, bottom: Float, columns: Int) = drawDebrisRect(
        batch = batch,
        region = frames[color],
        left = left,
        bottom = bottom,
        width = columns * SIZE,
        height = SIZE,
        scaleX = 1f
    )

    fun drawColumnRun(batch: Batch, color: Int, left: Float, bottom: Float, rows: Int) = drawDebrisRect(
        batch = batch,
        region = frames[color],
        left = left,
        bottom = bottom,
        width = SIZE,
        height = rows * SIZE,
        scaleX = 1f
    )
}
