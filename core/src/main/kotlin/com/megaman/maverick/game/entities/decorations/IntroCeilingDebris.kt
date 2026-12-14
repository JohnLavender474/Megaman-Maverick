package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.contracts.ICullableEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.utils.getStandardEventCullingLogic
import com.megaman.maverick.game.utils.extensions.getCenter

class IntroCeilingDebris(services: MegaServices) : MegaGameEntity(services), ISpritesEntity, ICullableEntity {

    companion object {
        const val TAG = "IntroCeilingDebris"

        const val MARKERS = 6

        private const val LIFE = 1.5f
        private const val POSES = 8
        private const val PIXEL = 2f

        private const val PANEL = "panel"
        private const val GIRDER = "girder"
        private const val CORNER = "corner"
        private const val BOLT = "bolt"
        private const val STRIP = "strip"
        private const val FLAKE = "flake"

        val MARKER_KEYS = Array(MARKERS) { "${ConstKeys.PIECE}_${it + 1}" }

        private val SHARDS = gdxArrayOf(
            Shard(2, PANEL, 48f, 0.0f, -6.5f, -8f, 33f, 0.1f, 0, 1),
            Shard(3, GIRDER, 48f, 0.0f, 6f, -7f, 31f, 0.08f, 1, -1),
            Shard(2, STRIP, 32f, 0.0f, -12f, -4f, 26f, 0.06f, 3, -1),
            Shard(3, BOLT, 32f, 0.0f, 10f, -10f, 36f, 0.06f, 6, 1),
            Shard(2, FLAKE, 16f, 0.0f, 4f, -12f, 33f, 0.04f, 7, -1),
            Shard(3, STRIP, 32f, 0.02f, -3f, -10f, 30f, 0.06f, 6, 1),
            Shard(1, CORNER, 48f, 0.04f, -3.5f, -4f, 31f, 0.12f, 1, -1),
            Shard(4, PANEL, 48f, 0.04f, 3.5f, -4.5f, 29f, 0.1f, 5, 1),
            Shard(1, BOLT, 32f, 0.04f, 2f, -9f, 37f, 0.06f, 1, 1),
            Shard(4, STRIP, 32f, 0.06f, -4f, -8f, 36f, 0.08f, 3, -1),
            Shard(1, FLAKE, 16f, 0.06f, -8f, -5f, 30f, 0.04f, 5, 1),
            Shard(4, FLAKE, 16f, 0.06f, 9f, -7f, 30f, 0.06f, 4, -1),
            Shard(0, GIRDER, 48f, 0.12f, 1.6f, -2f, 27f, 0.14f, 7, -1),
            Shard(5, CORNER, 48f, 0.1f, -2f, -1.5f, 25f, 0.12f, 4, 1),
            Shard(0, STRIP, 32f, 0.1f, 6f, -6f, 28f, 0.08f, 2, 1),
            Shard(5, BOLT, 32f, 0.14f, -4f, -3f, 38f, 0.08f, 3, 1),
            Shard(0, FLAKE, 16f, 0.16f, -2f, -6f, 23f, 0.06f, 4, -1),
            Shard(5, STRIP, 32f, 0.16f, 1.5f, -7f, 28f, 0.06f, 1, -1),
            Shard(2, BOLT, 32f, 0.24f, -8f, 1f, 26f, 0.08f, 1, 1),
            Shard(3, FLAKE, 16f, 0.26f, 7f, 1f, 27f, 0.04f, 6, -1),
            Shard(1, PANEL, 48f, 0.3f, -1f, -1f, 26f, 0.16f, 2, 1),
            Shard(4, GIRDER, 48f, 0.34f, 1f, -2f, 24f, 0.14f, 7, -1),
            Shard(0, BOLT, 32f, 0.42f, 1f, -2f, 28f, 0.06f, 0, -1),
            Shard(5, FLAKE, 16f, 0.48f, -1f, -1f, 29f, 0.06f, 2, 1)
        )

        private val regions = ObjectMap<String, TextureRegion>()
    }

    private class Shard(
        val marker: Int,
        val region: String,
        val size: Float,
        val delay: Float,
        val speedX: Float,
        val speedY: Float,
        val gravity: Float,
        val poseDuration: Float,
        val firstPose: Int,
        val direction: Int
    )

    private val origins = Array(MARKERS) { Vector2() }
    private var elapsed = 0f

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.DECORATIONS_1.source)
            gdxArrayOf(PANEL, GIRDER, CORNER, BOLT, STRIP, FLAKE).forEach {
                regions.put(it, atlas.findRegion("$TAG/$it"))
            }
        }
        super.init()
        addComponent(defineSpritesComponent())
        addComponent(UpdatablesComponent({ delta ->
            elapsed += delta
            if (elapsed >= LIFE) destroy()
        }))
        addComponent(
            CullablesComponent(objectMapOf(ConstKeys.CULL_EVENTS pairTo getStandardEventCullingLogic(this)))
        )
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        for (i in 0 until MARKERS) {
            val marker = spawnProps.get(MARKER_KEYS[i], RectangleMapObject::class)!!
            origins[i].set(marker.rectangle.getCenter())
        }
        elapsed = 0f
    }

    private fun defineSpritesComponent(): SpritesComponent {
        val component = SpritesComponent()
        for (i in 0 until SHARDS.size) {
            val shard = SHARDS[i]
            val key = "${TAG}_$i"
            val sprite = GameSprite(DrawingPriority(DrawingSection.FOREGROUND, 1))
            sprite.setSize(shard.size)
            component.sprites.put(key, sprite)
            component.putPreProcess(key) { _, _ -> place(sprite, shard) }
        }
        return component
    }

    private fun place(sprite: GameSprite, shard: Shard) {
        val age = elapsed - shard.delay
        sprite.hidden = age < 0f
        if (sprite.hidden) return
        val region = regions[shard.region]
        val width = region.regionWidth / POSES
        val pose = Math.floorMod(shard.firstPose + shard.direction * (age / shard.poseDuration).toInt(), POSES)
        sprite.setRegion(region, pose * width, 0, width, region.regionHeight)
        val origin = origins[shard.marker]
        val x = origin.x + shard.speedX * age * ConstVals.PPM
        val y = origin.y + (shard.speedY - shard.gravity * age / 2f) * age * ConstVals.PPM
        sprite.setCenter(MathUtils.round(x / PIXEL) * PIXEL, MathUtils.round(y / PIXEL) * PIXEL)
    }

    override fun getType() = EntityType.DECORATION
}
