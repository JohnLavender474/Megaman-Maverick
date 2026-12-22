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
import com.megaman.maverick.game.weather.StormRoomMap

/**
 * A beam of sunlight that shines through a [RiftBackdrop] into the cave, drawn in front of the tiles and behind the
 * actors. Its map object is the rect of the beam; `region` is one of [REGIONS], and `rift` refers to the map object of
 * its rift. Each region is baked for one placement in the map: its frames hold the lit back-wall pixels under that
 * rect, cast from its crack away from the sun, so the art is never mirrored. Moving the object, or changing the wall
 * or the crack under it, needs a re-bake of its region. The rect must be exactly the frame size at
 * [StormRoomMap.GAME_PX_PER_NES_PX] game px per art px: the beam draws at its native size and never stretches. The
 * beam reads the rift's `storm_level` from that map object at its spawn: the calmer the storm, the denser the beam
 * ([RiftStormLevel.sunBeamDensityRow]). At the levels where the haze hides the sun, the beam spawns and draws nothing.
 */
class SunBeam(services: MegaServices) : MegaGameEntity(services), ISpritesEntity, ICullableEntity {

    companion object {
        const val TAG = "SunBeam"
        const val RIFT_KEY = "rift"
        const val FRAMES = 12
        const val DENSITY_ROWS = 3
        const val FRAME_TIME = 0.12f
        val PRIORITY = DrawingPriority(
            section = DrawingSection.PLAYGROUND,
            value = -23
        )
        private val REGIONS = gdxArrayOf("1356", "1357", "1358", "1359", "1360")
        private val regions = ObjectMap<String, Array<TextureRegion>>()
    }

    private val bounds = GameRectangle()
    private lateinit var frames: Array<TextureRegion>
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
            "$TAG (id=$mapObjectId) has ${ConstKeys.REGION}=$region. Set it to one of ${REGIONS.toString(", ")}, " +
                "the region baked for its place."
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

        if (spawnProps.getOrDefault(ConstKeys.FLIP, false, Boolean::class)) throw IllegalArgumentException(
            "$TAG (id=$mapObjectId) has ${ConstKeys.FLIP}=true. Remove it: the beam art is baked for its place, " +
                "away from the sun, and is never mirrored."
        )

        bounds.set(spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!)
        val width = frames[0].regionWidth * StormRoomMap.GAME_PX_PER_NES_PX
        val height = frames[0].regionHeight * StormRoomMap.GAME_PX_PER_NES_PX
        if (bounds.getWidth() != width || bounds.getHeight() != height) throw IllegalArgumentException(
            "$TAG (id=$mapObjectId) with ${ConstKeys.REGION}=$region is ${bounds.getWidth()} x ${bounds.getHeight()} " +
                "px. Make its rect $width x $height px, the frame size of its art: the beam is never stretched."
        )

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
        }
        .build()

    override fun getType() = EntityType.DECORATION
}
