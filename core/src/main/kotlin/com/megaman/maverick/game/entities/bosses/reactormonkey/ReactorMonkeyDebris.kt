package com.megaman.maverick.game.entities.bosses.reactormonkey

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.drawables.sprites.GameSprite

class ReactorMonkeyDebrisSpec(
    val key: String,
    val cellSize: Int,
    val cells: Int,
    val artX: Float,
    val artY: Float,
    val velocityX: Float,
    val velocityY: Float,
    val spinCellsPerSecond: Float
) {

    companion object {
        private const val PART_CELLS = 4
        private const val SMALL_CELL_SIZE = 8
        private const val SMALL_SPIN = 12f

        private fun part(key: String, cellSize: Int, artX: Float, artY: Float, vx: Float, vy: Float, spin: Float) =
            ReactorMonkeyDebrisSpec("debris_$key", cellSize, PART_CELLS, artX, artY, vx, vy, spin)

        private fun small(key: String, artX: Float, artY: Float, vx: Float, vy: Float) =
            ReactorMonkeyDebrisSpec("debris_$key", SMALL_CELL_SIZE, PART_CELLS, artX, artY, vx, vy, SMALL_SPIN)

        val ALL = gdxArrayOf(
            part("head", 32, 57f, 86f, -3f, 17f, 8f),
            part("shoulder_pad", 32, 79f, 101f, 4f, 20f, 10f),
            part("shoulder_ball", 32, 39f, 104f, -11f, 11f, 10f),
            part("torso_front", 32, 59f, 113f, -6f, 8f, 6f),
            part("arm_front", 48, 52f, 139f, -13f, 6f, 8f),
            part("arm_mid", 48, 77f, 137f, -4f, 13f, 8f),
            part("tail", 48, 119f, 112f, 14f, 15f, 12f),
            part("loincloth", 32, 98f, 126f, 8f, 18f, 6f),
            part("torso_back", 32, 95f, 110f, 7f, 10f, 6f),
            part("leg", 32, 101f, 146f, 12f, 7f, 8f),
            small("bolt", 60f, 104f, -8f, 20f),
            small("bolt", 84f, 108f, 9f, 21f),
            small("bolt", 74f, 122f, 1f, 24f),
            small("bolt", 96f, 120f, 15f, 11f),
            small("shard", 50f, 110f, -15f, 14f),
            small("shard", 70f, 96f, -1f, 22f),
            small("shard", 90f, 100f, 11f, 18f),
            small("shard", 66f, 130f, -9f, 9f),
            small("shard", 100f, 126f, 16f, 8f),
            small("shard", 80f, 116f, 5f, 15f)
        )
    }
}

class ReactorMonkeyDebris(val spec: ReactorMonkeyDebrisSpec, val frames: Array<TextureRegion>, val sprite: GameSprite) {

    val position = Vector2()
    val velocity = Vector2()
    var time = 0f
    var active = false

    fun frame(): TextureRegion = frames[(time * spec.spinCellsPerSecond).toInt() % frames.size]
}
