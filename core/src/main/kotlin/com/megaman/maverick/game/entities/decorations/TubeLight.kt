package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.random.LayoutRandom
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.splitAndFlatten
import com.maverick.game.engine.entities.contracts.ICullableEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.state.mapObjectId
import com.megaman.maverick.game.entities.utils.getRoomListCullingLogic
import com.megaman.maverick.game.screens.levels.spawns.SpawnType

/**
 * A tube light on a wall, with no body. Its map object is the rect of its art, 2x1 tiles. The current hums along the
 * tube all the time, and now and then the tube drops out and strikes again. The start of the hum and the flicker times
 * come from a random stream seeded by the object id, so the lights are out of step with each other.
 *
 * `spawn_room` lists each room from which the light shows, so that it does not pop in after a pan.
 */
class TubeLight(services: MegaServices) : MegaGameEntity(services), ISpritesEntity, ICullableEntity {

    companion object {
        const val TAG = "TubeLight"
        const val HUM_FRAMES = 4
        const val HUM_FRAME_TIME = 0.08f
        const val FLICKER_FRAMES = 6
        const val FLICKER_FRAME_TIME = 0.06f
        const val MIN_FLICKER_GAP = 5f
        const val MAX_FLICKER_GAP = 14f
        private const val HUM_TIME = HUM_FRAMES * HUM_FRAME_TIME
        private const val FLICKER_TIME = FLICKER_FRAMES * FLICKER_FRAME_TIME
        private const val HUM_REGION = "hum"
        private const val FLICKER_REGION = "flicker"
        private const val WIDTH = 2f * ConstVals.PPM
        private const val HEIGHT = 1f * ConstVals.PPM

        /** Seeds of neighbouring object ids give nearly equal first draws; this factor spreads the seeds apart. */
        private const val SEED_SPREAD = 2654435761L
        private val humFrames = Array<TextureRegion>()
        private val flickerFrames = Array<TextureRegion>()
    }

    private val bounds = GameRectangle()
    private val rooms = ObjectSet<String>()
    private val random = LayoutRandom()
    private var isFlickering = false
    private var time = 0f
    private var timeToFlicker = 0f

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (humFrames.isEmpty) loadStrip(
            name = HUM_REGION,
            frames = HUM_FRAMES,
            out = humFrames
        )
        if (flickerFrames.isEmpty) loadStrip(
            name = FLICKER_REGION,
            frames = FLICKER_FRAMES,
            out = flickerFrames
        )
        super.init()
        addComponent(
            SpritesComponent(
                GameSprite(
                    DrawingPriority(
                        section = DrawingSection.PLAYGROUND,
                        value = PUMPWORKS_WHEEL_PRIORITY
                    )
                )
            )
        )
        addComponent(UpdatablesComponent({ delta -> update(delta) }))
        addComponent(
            CullablesComponent(
                objectMapOf(
                    ConstKeys.CULL_EVENTS pairTo getRoomListCullingLogic(
                        entity = this,
                        rooms = rooms
                    )
                )
            )
        )
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        val roomNames = spawnProps.get(SpawnType.SPAWN_ROOM, String::class) ?: throw IllegalArgumentException(
            "$TAG (id=$mapObjectId) has no ${SpawnType.SPAWN_ROOM}. Set ${ConstKeys.SPAWN_TYPE}=" +
                "${SpawnType.SPAWN_ROOM} and list in ${SpawnType.SPAWN_ROOM} the rooms from which the light shows, " +
                "separated by commas."
        )
        rooms.clear()
        roomNames.split(",").forEach { room -> if (room.isNotBlank()) rooms.add(room.trim()) }

        bounds.set(spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!)
        if (bounds.getWidth() != WIDTH || bounds.getHeight() != HEIGHT) throw IllegalArgumentException(
            "$TAG (id=$mapObjectId) is ${bounds.getWidth()}x${bounds.getHeight()}. Make it " +
                "${WIDTH.toInt()}x${HEIGHT.toInt()}."
        )

        random.reseed((mapObjectId ?: 0) * SEED_SPREAD)
        isFlickering = false
        time = random.nextFloat(
            min = 0f,
            max = HUM_TIME
        )
        timeToFlicker = flickerGap()

        defaultSprite.setBounds(bounds.getX(), bounds.getY(), bounds.getWidth(), bounds.getHeight())
        update(0f)
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
    }

    private fun loadStrip(name: String, frames: Int, out: Array<TextureRegion>) {
        services.assets.getTextureRegion(
            atlas = TextureAsset.PUMPWORKS.source,
            region = "$TAG/$name"
        ).splitAndFlatten(
            rows = 1,
            columns = frames,
            out = out
        )
    }

    private fun update(delta: Float) {
        time += delta
        if (isFlickering) {
            if (time >= FLICKER_TIME) {
                isFlickering = false
                time = 0f
                timeToFlicker = flickerGap()
            }
        } else {
            timeToFlicker -= delta
            if (timeToFlicker <= 0f) {
                isFlickering = true
                time = 0f
            }
        }

        val frames = if (isFlickering) flickerFrames else humFrames
        val frameTime = if (isFlickering) FLICKER_FRAME_TIME else HUM_FRAME_TIME
        defaultSprite.setRegion(frames[(time / frameTime).toInt() % frames.size])
    }

    private fun flickerGap() = random.nextFloat(
        min = MIN_FLICKER_GAP,
        max = MAX_FLICKER_GAP
    )

    override fun getType() = EntityType.DECORATION
}
