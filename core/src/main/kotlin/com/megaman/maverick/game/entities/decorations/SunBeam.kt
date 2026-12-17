package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.splitAndFlatten
import com.maverick.game.engine.entities.contracts.ICullableEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.state.mapObjectId
import com.megaman.maverick.game.entities.utils.getGameCameraCullingLogic

/**
 * A beam of sunlight that shines through a [RiftBackdrop] into the cave, drawn in front of the tiles and behind the
 * actors. Its map object is the rect of the beam; `region` is `short` or `long`, `flip=true` mirrors the art (which
 * slants down to the right), and `rift` refers to the map object of its rift. The beam reads the rift's `storm_level`
 * from that map object at its spawn: the calmer the storm, the denser the beam ([RiftStormLevel.sunBeamDensityRow]).
 * At the levels where the haze hides the sun, the beam spawns and draws nothing.
 */
class SunBeam(services: MegaServices) : MegaGameEntity(services), ISpritesEntity, ICullableEntity {

    companion object {
        const val TAG = "SunBeam"
        const val RIFT_KEY = "rift"
        const val SHORT = "short"
        const val LONG = "long"
        const val FRAMES = 4
        const val DENSITY_ROWS = 3
        const val FRAME_TIME = 0.2f
        val PRIORITY = DrawingPriority(
            section = DrawingSection.PLAYGROUND,
            value = -23
        )
        private val REGIONS = gdxArrayOf(SHORT, LONG)
        private val regions = ObjectMap<String, Array<TextureRegion>>()
    }

    private val bounds = GameRectangle()
    private lateinit var frames: Array<TextureRegion>
    private var flip = false
    private var densityRow: Int? = null
    private var beamTime = 0f

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) for (i in 0 until REGIONS.size) {
            val name = REGIONS[i]
            val region = services.assets.getTextureRegion(
                atlas = TextureAsset.SANDSTORM.source,
                region = "$TAG/$name"
            )
            val split = region.splitAndFlatten(
                rows = DENSITY_ROWS,
                columns = FRAMES,
                out = Array()
            )
            regions.put(name, split)
        }
        super.init()
        addComponent(defineSpritesComponent())
        addComponent(
            CullablesComponent(
                objectMapOf(
                    ConstKeys.CULL_OUT_OF_BOUNDS pairTo getGameCameraCullingLogic(
                        camera = services.gameCamera,
                        bounds = { bounds }
                    )
                )
            )
        )
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        val region = spawnProps.get(ConstKeys.REGION, String::class)
        if (region == null || !regions.containsKey(region)) throw IllegalArgumentException(
            "$TAG (id=$mapObjectId) has ${ConstKeys.REGION}=$region. Set it to $SHORT or $LONG."
        )
        frames = regions[region]

        val rift = spawnProps.get(RIFT_KEY)
        if (rift !is RectangleMapObject || rift.name != RiftBackdrop.TAG) throw IllegalArgumentException(
            "$TAG (id=$mapObjectId) has $RIFT_KEY=$rift. Set it to an object property that refers to the " +
                "${RiftBackdrop.TAG} that the beam shines through."
        )
        densityRow = RiftStormLevel.ofMapValue(
            value = rift.properties.get(RiftBackdrop.STORM_LEVEL_KEY),
            riftId = rift.properties.get(ConstKeys.ID, Int::class.javaObjectType)
        ).sunBeamDensityRow

        flip = spawnProps.getOrDefault(ConstKeys.FLIP, false, Boolean::class)
        bounds.set(spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!)
        beamTime = 0f
        val sprite = defaultSprite
        sprite.setBounds(bounds.getX(), bounds.getY(), bounds.getWidth(), bounds.getHeight())
        sprite.hidden = densityRow == null
    }

    private fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(GameSprite(PRIORITY.copy()))
        .preProcess { delta, sprite ->
            val row = densityRow ?: return@preProcess
            beamTime += delta
            val frame = (beamTime / FRAME_TIME).toInt() % FRAMES
            sprite.setRegion(frames[row * FRAMES + frame])
            sprite.setFlip(flip, false)
        }
        .build()

    override fun getType() = EntityType.DECORATION
}
