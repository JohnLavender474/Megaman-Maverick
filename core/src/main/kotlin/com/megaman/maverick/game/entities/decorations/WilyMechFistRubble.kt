package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.IEventListener
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechFistImpact
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechFistMotion
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechImpactFacing
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.loadStrip

/**
 * Draws the rubble of one phase 3 fist ([impact]): each `WilyMechFist` spawns its own and tells it its hits and
 * pull-outs, so the two fists never take each other's slots. It runs on its own clock, also while the boss is frozen.
 * It goes on a level reset, and by itself once its fist has called [release] and nothing is left to draw: the debris
 * of a fist that is destroyed right after a hit flies on.
 *
 * All of it draws in the playground under Mega Man (draw value 1): in front of the room's tiles and of the fist, which
 * is behind the tiles, and never over Mega Man.
 */
class WilyMechFistRubble(services: MegaServices) : MegaGameEntity(services), ISpritesEntity, IEventListener {

    companion object {
        const val TAG = "WilyMechFistRubble"

        private val COLLAR_KEYS = kotlin.Array(WilyMechFistImpact.COLLARS) { "collar_$it" }
        private val CHUNK_KEYS = kotlin.Array(WilyMechFistImpact.CHUNKS) { "chunk_$it" }
        private val PUFF_KEYS = kotlin.Array(WilyMechFistImpact.PUFFS) { "puff_$it" }
        private const val COLLAR_FRAMES = 5
        private const val CHUNK_FRAMES = 8

        private val collarFrames = Array<TextureRegion>()
        private val heapFrames = Array<TextureRegion>()
        private val chunkFrames = Array<TextureRegion>()
        private val puffFrames = Array<TextureRegion>()

        /** The part of a collar frame that shows: `Sprite.setRegion` copies it, so every collar sprite shares it. */
        private val collarPart = TextureRegion()
    }

    override val eventKeyMask = objectSetOf<Any>(EventType.LEVEL_RESET)

    val impact = WilyMechFistImpact()

    private val room = GameRectangle()

    /** True once the fist is gone. It is not cleared in [onSpawn]: a fist can go before this entity has spawned. */
    private var released = false

    override fun getType() = EntityType.DECORATION

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (collarFrames.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.WILY_FINAL_BOSS.source)
            atlas.loadStrip(
                name = WilyMechFistImpact.COLLAR_REGION,
                tag = TAG,
                frames = COLLAR_FRAMES,
                width = WilyMechFistImpact.COLLAR_WIDTH,
                height = WilyMechFistImpact.COLLAR_HEIGHT,
                out = collarFrames
            )
            atlas.loadStrip(
                name = WilyMechFistImpact.HEAP_REGION,
                tag = TAG,
                frames = COLLAR_FRAMES,
                width = WilyMechFistImpact.COLLAR_WIDTH,
                height = WilyMechFistImpact.HEAP_HEIGHT,
                out = heapFrames
            )
            atlas.loadStrip(
                name = WilyMechFistImpact.CHUNK_REGION,
                tag = TAG,
                frames = CHUNK_FRAMES,
                width = WilyMechFistImpact.CHUNK_CELL_SIZE,
                height = WilyMechFistImpact.CHUNK_CELL_SIZE,
                out = chunkFrames
            )
            atlas.loadStrip(
                name = WilyMechFistImpact.PUFF_REGION,
                tag = TAG,
                frames = WilyMechFistImpact.PUFF_BIG_FRAMES + WilyMechFistImpact.PUFF_MID_FRAMES +
                    WilyMechFistImpact.PUFF_SMALL_FRAMES,
                width = WilyMechFistImpact.PUFF_CELL_SIZE,
                height = WilyMechFistImpact.PUFF_CELL_SIZE,
                out = puffFrames
            )
        }
        super.init()
        addComponent(UpdatablesComponent({ delta -> update(delta) }))
        addComponent(defineSpritesComponent())
    }

    /**
     * @param spawnProps [ConstKeys.ROOM] the boss room, [ConstKeys.BLOCKS] the room's grounds (an
     * `Array<GameRectangle>`), as the fist gets them.
     */
    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        room.set(spawnProps.get(ConstKeys.ROOM, GameRectangle::class)!!)
        @Suppress("UNCHECKED_CAST")
        impact.reset(
            room = room,
            grounds = spawnProps.get(ConstKeys.BLOCKS) as Array<GameRectangle>
        )
        services.events.addListener(this)
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        services.events.removeListener(this)
        impact.clear()
        released = false
    }

    /** The fist is gone: its collar breaks up, and this entity goes once the last piece has gone. */
    fun release() {
        released = true
        impact.breakCollars()
    }

    override fun onEvent(event: Event) {
        if (event.key == EventType.LEVEL_RESET) destroy()
    }

    private fun update(delta: Float) {
        impact.update(delta)
        if (released && impact.isEmpty) destroy()
    }

    private fun defineSpritesComponent(): SpritesComponent {
        val builder = SpritesComponentBuilder()
        for (i in 0 until WilyMechFistImpact.COLLARS) builder
            .sprite(
                key = COLLAR_KEYS[i],
                sprite = GameSprite(DrawingPriority(
                    section = DrawingSection.PLAYGROUND,
                    value = 0
                ))
            )
            .preProcess { _, sprite ->
                placeCollar(
                    index = i,
                    sprite = sprite
                )
            }
        for (i in 0 until WilyMechFistImpact.CHUNKS) builder
            .sprite(
                key = CHUNK_KEYS[i],
                sprite = GameSprite(DrawingPriority(
                    section = DrawingSection.PLAYGROUND,
                    value = 0
                ))
            )
            .preProcess { _, sprite ->
                placeChunk(
                    index = i,
                    sprite = sprite
                )
            }
        for (i in 0 until WilyMechFistImpact.PUFFS) builder
            .sprite(
                key = PUFF_KEYS[i],
                sprite = GameSprite(DrawingPriority(
                    section = DrawingSection.PLAYGROUND,
                    value = 0
                ))
            )
            .preProcess { _, sprite ->
                placePuff(
                    index = i,
                    sprite = sprite
                )
            }
        return builder.build()
    }

    /**
     * The collar strip is drawn for the ground. A wall turns it a quarter turn, so its columns run up the right wall
     * and down the left wall. A heap has the same frames in a higher strip.
     */
    private fun placeCollar(index: Int, sprite: GameSprite) {
        val frame = impact.collarFrame(index)
        sprite.hidden = frame < 0
        if (sprite.hidden) return
        val facing = impact.collarFacing(index)
        val from = impact.collarFrom(index)
        val to = impact.collarTo(index)
        val width = (to - from).toInt()
        val stripStart = impact.collarCenter(index) - WilyMechFistImpact.COLLAR_WIDTH / 2f
        val column = if (facing == WilyMechImpactFacing.LEFT) WilyMechFistImpact.COLLAR_WIDTH - (to - stripStart)
        else from - stripStart
        val isHeap = impact.collarIsHeap(index)
        val height = if (isHeap) WilyMechFistImpact.HEAP_HEIGHT else WilyMechFistImpact.COLLAR_HEIGHT
        val overSurface =
            if (isHeap) WilyMechFistImpact.HEAP_OVER_SURFACE else WilyMechFistImpact.COLLAR_OVER_SURFACE
        collarPart.setRegion((if (isHeap) heapFrames else collarFrames)[frame], column.toInt(), 0, width, height)
        sprite.setRegion(collarPart)
        val along = (from + to) / 2f
        val out = overSurface - height / 2f
        val surface = impact.collarSurface(index)
        placeArt(
            sprite = sprite,
            centerX = when (facing) {
                WilyMechImpactFacing.UP -> along
                WilyMechImpactFacing.LEFT -> surface - out
                WilyMechImpactFacing.RIGHT -> surface + out
            },
            centerY = if (facing == WilyMechImpactFacing.UP) surface - out else along,
            width = width,
            height = height
        )
        sprite.rotation = when (facing) {
            WilyMechImpactFacing.UP -> 0f
            WilyMechImpactFacing.LEFT -> 90f
            WilyMechImpactFacing.RIGHT -> -90f
        }
    }

    private fun placeChunk(index: Int, sprite: GameSprite) {
        val frame = impact.chunkFrame(index)
        sprite.hidden = frame < 0
        if (sprite.hidden) return
        sprite.setRegion(chunkFrames[frame])
        placeArt(
            sprite = sprite,
            centerX = MathUtils.round(impact.chunkX(index)).toFloat(),
            centerY = MathUtils.round(impact.chunkY(index)).toFloat(),
            width = WilyMechFistImpact.CHUNK_CELL_SIZE,
            height = WilyMechFistImpact.CHUNK_CELL_SIZE
        )
        sprite.rotation = 90f * impact.chunkQuarterTurns(index)
    }

    private fun placePuff(index: Int, sprite: GameSprite) {
        val frame = impact.puffFrame(index)
        sprite.hidden = frame < 0
        if (sprite.hidden) return
        sprite.setRegion(puffFrames[frame])
        placeArt(
            sprite = sprite,
            centerX = MathUtils.round(impact.puffX(index)).toFloat(),
            centerY = MathUtils.round(impact.puffY(index)).toFloat(),
            width = WilyMechFistImpact.PUFF_CELL_SIZE,
            height = WilyMechFistImpact.PUFF_CELL_SIZE
        )
        sprite.setFlip(index % 2 == 1, false)
    }

    /**
     * Puts [sprite] of [width] x [height] art px with its center at art px ([centerX], [centerY]) of the standing
     * mech. Each size here is even, so a center on a whole art px keeps every pixel on the grid, also after a quarter
     * turn about the center.
     */
    private fun placeArt(sprite: GameSprite, centerX: Float, centerY: Float, width: Int, height: Int) {
        val px = ConstVals.GAME_PX_PER_NES_PX
        sprite.setSize(width * px, height * px)
        val bottomLeft = WilyMechFistMotion.toGame(
            room = room,
            artX = centerX - width / 2f,
            artY = centerY + height / 2f,
            out = GameObjectPools.fetch(Vector2::class)
        )
        sprite.setPosition(bottomLeft.x, bottomLeft.y)
        sprite.setOriginCenter()
    }
}
