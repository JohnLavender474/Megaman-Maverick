package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.common.GameLogger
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
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.state.mapObjectId
import com.megaman.maverick.game.entities.utils.getRoomListCullingLogic
import com.megaman.maverick.game.screens.levels.spawns.SpawnType
import kotlin.math.roundToInt

/**
 * One animated piece of the pumpworks (a wheel, a belt, a spray, a flower or water in a pipe window), with no body.
 * Its map object is the rect that the art fills; `region` names its [PumpworksArt], `bank` (0 or 1) the burst that
 * waters it, and `flip` mirrors it. A belt is a horizontal run as tall as its art, `direction` (`left` or `right`) is
 * the way its top travels, and it repeats its segment from the left end, cropping the last one.
 *
 * Each piece keeps its own clock from its spawn, so pieces are in step only when they spawn together: spawn each with
 * `spawn_type=spawn_room` and give all of them the same `spawn_room` list. A piece culls itself as [RiftBackdrop] does.
 */
class PumpworksDecor(services: MegaServices) : MegaGameEntity(services), ISpritesEntity, ICullableEntity {

    companion object {
        const val TAG = "PumpworksDecor"
        private const val REGION_PREFIX = "Decor"
        private const val ART_FRAME_TIME = 0.08f
        private const val LOOP_TIME = PumpworksArt.LOOP_FRAMES * ART_FRAME_TIME
        private const val NES_PIXEL = 2f
        private const val DEEP = 0
        private const val BLUE = 1
        private const val LIGHT = 2
        private const val GLINT = 3
        private const val BELT_LEFT = "left"
        private const val BELT_RIGHT = "right"
        private val GLINT_ALONG = intArrayOf(0, 1, 2, 3, 4, 7, 8, 12)
        private val GLINT_ROW = intArrayOf(1, 2, 2, 1, 1, 0, 0, 1)
        private val regions = ObjectMap<String, Array<TextureRegion>>()
    }

    private inner class PumpworksSprite : GameSprite(
        DrawingPriority(
            section = DrawingSection.PLAYGROUND,
            value = PUMPWORKS_WHEEL_PRIORITY
        )
    ) {

        override fun draw(drawer: Batch) {
            if (!art.fillsBounds) {
                super.draw(drawer)
                return
            }
            if (hidden) return
            if (art.isWater) drawWater(drawer) else drawBelt(drawer)
        }
    }

    private val bounds = GameRectangle()
    private val rooms = ObjectSet<String>()
    private val beltSegment = TextureRegion()
    private lateinit var art: PumpworksArt
    private lateinit var frames: Array<TextureRegion>
    private var bank = 0
    private var flip = false
    private var beltRunsLeft = false
    private var frame = 0
    private var time = 0f

    private val loopFrame: Int
        get() = (time / ART_FRAME_TIME).toInt() % PumpworksArt.LOOP_FRAMES

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) PumpworksArt.entries.forEach { piece ->
            val region = services.assets.getTextureRegion(
                atlas = TextureAsset.PUMPWORKS.source,
                region = "$REGION_PREFIX/${piece.regionName}"
            )
            val split = region.splitAndFlatten(
                rows = 1,
                columns = piece.frames,
                out = Array()
            )
            regions.put(piece.regionName, split)
        }
        super.init()
        addComponent(defineSpritesComponent())
        addComponent(UpdatablesComponent({ delta -> time = (time + delta) % LOOP_TIME }))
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
                "${SpawnType.SPAWN_ROOM} and list in ${SpawnType.SPAWN_ROOM} the rooms of the pumpworks, " +
                "separated by commas."
        )
        rooms.clear()
        roomNames.split(",").forEach { room -> if (room.isNotBlank()) rooms.add(room.trim()) }

        val name = spawnProps.get(ConstKeys.REGION, String::class)
        art = name?.let { PumpworksArt.byMapName(it) } ?: throw IllegalArgumentException(
            "$TAG (id=$mapObjectId) has ${ConstKeys.REGION}=$name. Set it to one of: " +
                "${PumpworksArt.entries.joinToString { it.mapName }}."
        )
        bank = spawnProps.getOrDefault(ConstKeys.BANK, 0, Int::class)
        if (bank < 0 || bank >= PumpworksArt.BANKS) throw IllegalArgumentException(
            "$TAG (id=$mapObjectId) has ${ConstKeys.BANK}=$bank. Set it to 0 or 1."
        )
        flip = spawnProps.getOrDefault(ConstKeys.FLIP, false, Boolean::class)
        frames = regions[art.regionName]
        time = 0f
        frame = 0
        beltRunsLeft = false

        val spawnBounds = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!
        if (art == PumpworksArt.BELT) readBelt(
            spawnProps = spawnProps,
            spawnBounds = spawnBounds
        )
        val width = if (art.fillsBounds) spawnBounds.getWidth() else frames[0].regionWidth.toFloat()
        val height = if (art.fillsBounds) spawnBounds.getHeight() else frames[0].regionHeight.toFloat()
        bounds.set(
            x = onNesPixel(spawnBounds.getX()),
            y = onNesPixel(spawnBounds.getY()),
            width = width,
            height = height
        )

        val sprite = defaultSprite
        sprite.priority.value = art.priority
        sprite.hidden = false
        sprite.setRegion(frames[0])
        sprite.setBounds(bounds.getX(), bounds.getY(), bounds.getWidth(), bounds.getHeight())
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
    }

    private fun readBelt(spawnProps: Properties, spawnBounds: GameRectangle) {
        val direction = spawnProps.get(ConstKeys.DIRECTION, String::class)
        beltRunsLeft = when (direction) {
            BELT_LEFT -> true
            BELT_RIGHT -> false
            else -> throw IllegalArgumentException(
                "$TAG (id=$mapObjectId) is a belt with ${ConstKeys.DIRECTION}=$direction. Set it to " +
                    "$BELT_LEFT or $BELT_RIGHT, the way the top of the belt travels."
            )
        }
        val beltHeight = frames[0].regionHeight.toFloat()
        val width = spawnBounds.getWidth()
        if (spawnBounds.getHeight() != beltHeight || width <= 0f || width % NES_PIXEL != 0f)
            throw IllegalArgumentException(
                "$TAG (id=$mapObjectId) is a belt of ${width}x${spawnBounds.getHeight()}. Make it " +
                    "${beltHeight.toInt()} high and a width of a positive multiple of ${NES_PIXEL.toInt()}."
            )
    }

    private fun onNesPixel(position: Float) = (position / NES_PIXEL).roundToInt() * NES_PIXEL

    private fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(PumpworksSprite())
        .preProcess { _, sprite ->
            if (art.isWater) return@preProcess
            val shown = art.frameAt(
                loopFrame = loopFrame,
                bank = bank
            )
            sprite.hidden = shown == null
            if (shown != null) {
                frame = if (beltRunsLeft) (art.frames - shown) % art.frames else shown
                sprite.setRegion(frames[frame])
            }
            sprite.setFlip(flip, false)
        }
        .build()

    private fun drawWater(drawer: Batch) {
        val upright = bounds.getHeight() > bounds.getWidth()
        val length = (maxOf(bounds.getWidth(), bounds.getHeight()) / NES_PIXEL).roundToInt()
        val shadow = art == PumpworksArt.SHADOW_WATER

        drawer.draw(
            frames[if (shadow) DEEP else BLUE],
            bounds.getX(),
            bounds.getY(),
            bounds.getWidth(),
            bounds.getHeight()
        )
        drawStrip(
            drawer = drawer,
            color = if (shadow) BLUE else LIGHT,
            upright = upright,
            along = 1,
            row = if (upright) 0 else 2,
            count = length - 2
        )

        val shift = (PumpworksArt.motionAt(loopFrame) * length / 24f).roundToInt()
        for (i in GLINT_ALONG.indices) {
            val color = when {
                shadow -> BLUE
                i == 1 || i == 2 || i == 5 -> GLINT
                else -> LIGHT
            }
            drawStrip(
                drawer = drawer,
                color = color,
                upright = upright,
                along = (GLINT_ALONG[i] + shift) % length,
                row = GLINT_ROW[i],
                count = 1
            )
        }
    }

    private fun drawBelt(drawer: Batch) {
        val segmentWidth = frames[frame].regionWidth
        val segmentHeight = frames[frame].regionHeight
        val length = bounds.getWidth().roundToInt()
        var along = 0
        while (along < length) {
            val width = minOf(segmentWidth, length - along)
            beltSegment.setRegion(frames[frame], 0, 0, width, segmentHeight)
            drawer.draw(beltSegment, bounds.getX() + along, bounds.getY(), width.toFloat(), segmentHeight.toFloat())
            along += segmentWidth
        }
    }

    /** [along] counts NES pixels from the left (from the top when [upright]); [row] from the bottom or the left. */
    private fun drawStrip(drawer: Batch, color: Int, upright: Boolean, along: Int, row: Int, count: Int) {
        val size = count * NES_PIXEL
        val x = if (upright) bounds.getX() + row * NES_PIXEL else bounds.getX() + along * NES_PIXEL
        val y = if (upright) bounds.getMaxY() - along * NES_PIXEL - size else bounds.getY() + row * NES_PIXEL
        drawer.draw(
            frames[color],
            x,
            y,
            if (upright) NES_PIXEL else size,
            if (upright) size else NES_PIXEL
        )
    }

    override fun getType() = EntityType.DECORATION
}
