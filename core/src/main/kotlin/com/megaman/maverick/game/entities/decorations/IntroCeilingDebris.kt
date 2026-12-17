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
            Shard(
                marker = 2,
                region = PANEL,
                size = 48f,
                delay = 0.0f,
                speedX = -6.5f,
                speedY = -8f,
                gravity = 33f,
                poseDuration = 0.1f,
                firstPose = 0,
                direction = 1
            ),
            Shard(
                marker = 3,
                region = GIRDER,
                size = 48f,
                delay = 0.0f,
                speedX = 6f,
                speedY = -7f,
                gravity = 31f,
                poseDuration = 0.08f,
                firstPose = 1,
                direction = -1
            ),
            Shard(
                marker = 2,
                region = STRIP,
                size = 32f,
                delay = 0.0f,
                speedX = -12f,
                speedY = -4f,
                gravity = 26f,
                poseDuration = 0.06f,
                firstPose = 3,
                direction = -1
            ),
            Shard(
                marker = 3,
                region = BOLT,
                size = 32f,
                delay = 0.0f,
                speedX = 10f,
                speedY = -10f,
                gravity = 36f,
                poseDuration = 0.06f,
                firstPose = 6,
                direction = 1
            ),
            Shard(
                marker = 2,
                region = FLAKE,
                size = 16f,
                delay = 0.0f,
                speedX = 4f,
                speedY = -12f,
                gravity = 33f,
                poseDuration = 0.04f,
                firstPose = 7,
                direction = -1
            ),
            Shard(
                marker = 3,
                region = STRIP,
                size = 32f,
                delay = 0.02f,
                speedX = -3f,
                speedY = -10f,
                gravity = 30f,
                poseDuration = 0.06f,
                firstPose = 6,
                direction = 1
            ),
            Shard(
                marker = 1,
                region = CORNER,
                size = 48f,
                delay = 0.04f,
                speedX = -3.5f,
                speedY = -4f,
                gravity = 31f,
                poseDuration = 0.12f,
                firstPose = 1,
                direction = -1
            ),
            Shard(
                marker = 4,
                region = PANEL,
                size = 48f,
                delay = 0.04f,
                speedX = 3.5f,
                speedY = -4.5f,
                gravity = 29f,
                poseDuration = 0.1f,
                firstPose = 5,
                direction = 1
            ),
            Shard(
                marker = 1,
                region = BOLT,
                size = 32f,
                delay = 0.04f,
                speedX = 2f,
                speedY = -9f,
                gravity = 37f,
                poseDuration = 0.06f,
                firstPose = 1,
                direction = 1
            ),
            Shard(
                marker = 4,
                region = STRIP,
                size = 32f,
                delay = 0.06f,
                speedX = -4f,
                speedY = -8f,
                gravity = 36f,
                poseDuration = 0.08f,
                firstPose = 3,
                direction = -1
            ),
            Shard(
                marker = 1,
                region = FLAKE,
                size = 16f,
                delay = 0.06f,
                speedX = -8f,
                speedY = -5f,
                gravity = 30f,
                poseDuration = 0.04f,
                firstPose = 5,
                direction = 1
            ),
            Shard(
                marker = 4,
                region = FLAKE,
                size = 16f,
                delay = 0.06f,
                speedX = 9f,
                speedY = -7f,
                gravity = 30f,
                poseDuration = 0.06f,
                firstPose = 4,
                direction = -1
            ),
            Shard(
                marker = 0,
                region = GIRDER,
                size = 48f,
                delay = 0.12f,
                speedX = 1.6f,
                speedY = -2f,
                gravity = 27f,
                poseDuration = 0.14f,
                firstPose = 7,
                direction = -1
            ),
            Shard(
                marker = 5,
                region = CORNER,
                size = 48f,
                delay = 0.1f,
                speedX = -2f,
                speedY = -1.5f,
                gravity = 25f,
                poseDuration = 0.12f,
                firstPose = 4,
                direction = 1
            ),
            Shard(
                marker = 0,
                region = STRIP,
                size = 32f,
                delay = 0.1f,
                speedX = 6f,
                speedY = -6f,
                gravity = 28f,
                poseDuration = 0.08f,
                firstPose = 2,
                direction = 1
            ),
            Shard(
                marker = 5,
                region = BOLT,
                size = 32f,
                delay = 0.14f,
                speedX = -4f,
                speedY = -3f,
                gravity = 38f,
                poseDuration = 0.08f,
                firstPose = 3,
                direction = 1
            ),
            Shard(
                marker = 0,
                region = FLAKE,
                size = 16f,
                delay = 0.16f,
                speedX = -2f,
                speedY = -6f,
                gravity = 23f,
                poseDuration = 0.06f,
                firstPose = 4,
                direction = -1
            ),
            Shard(
                marker = 5,
                region = STRIP,
                size = 32f,
                delay = 0.16f,
                speedX = 1.5f,
                speedY = -7f,
                gravity = 28f,
                poseDuration = 0.06f,
                firstPose = 1,
                direction = -1
            ),
            Shard(
                marker = 2,
                region = BOLT,
                size = 32f,
                delay = 0.24f,
                speedX = -8f,
                speedY = 1f,
                gravity = 26f,
                poseDuration = 0.08f,
                firstPose = 1,
                direction = 1
            ),
            Shard(
                marker = 3,
                region = FLAKE,
                size = 16f,
                delay = 0.26f,
                speedX = 7f,
                speedY = 1f,
                gravity = 27f,
                poseDuration = 0.04f,
                firstPose = 6,
                direction = -1
            ),
            Shard(
                marker = 1,
                region = PANEL,
                size = 48f,
                delay = 0.3f,
                speedX = -1f,
                speedY = -1f,
                gravity = 26f,
                poseDuration = 0.16f,
                firstPose = 2,
                direction = 1
            ),
            Shard(
                marker = 4,
                region = GIRDER,
                size = 48f,
                delay = 0.34f,
                speedX = 1f,
                speedY = -2f,
                gravity = 24f,
                poseDuration = 0.14f,
                firstPose = 7,
                direction = -1
            ),
            Shard(
                marker = 0,
                region = BOLT,
                size = 32f,
                delay = 0.42f,
                speedX = 1f,
                speedY = -2f,
                gravity = 28f,
                poseDuration = 0.06f,
                firstPose = 0,
                direction = -1
            ),
            Shard(
                marker = 5,
                region = FLAKE,
                size = 16f,
                delay = 0.48f,
                speedX = -1f,
                speedY = -1f,
                gravity = 29f,
                poseDuration = 0.06f,
                firstPose = 2,
                direction = 1
            )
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
            val sprite = GameSprite(
                DrawingPriority(
                    section = DrawingSection.FOREGROUND,
                    value = 1
                )
            )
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
