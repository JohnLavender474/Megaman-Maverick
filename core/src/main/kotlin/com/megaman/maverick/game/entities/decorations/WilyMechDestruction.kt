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
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechBreakup
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechBreakupPart
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechBreakupPiece
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechJawPlate
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechPose
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyShipBreakup
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyShipBreakupEffect
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.loadStrip
import com.megaman.maverick.game.utils.extensions.requireRegion

/**
 * Draws the end of the phase 3 mech ([WilyMechBreakup]): the ruptures, the cracking plate, body and skull, their pieces
 * and the nova. The boss spawns it at the last hit and sets its [time], so that a part goes from the boss's sprites to
 * these in one frame; after [release] it runs on by itself, and goes when the last piece has gone. It goes at once on
 * a level reset (a player death), a room change and a gate that opens. It has no body and hurts nobody.
 *
 * The pieces are behind the room's tiles, as the mech is. The blasts are in front of the tiles, under Mega Man and
 * Dr. Wily.
 */
class WilyMechDestruction(services: MegaServices) : MegaGameEntity(services), ISpritesEntity, IEventListener {

    companion object {
        const val TAG = "WilyMechDestruction"

        /** The spawn property that is true for a skull that fell to the floor. */
        const val GROUNDED = "grounded"

        /** The spawn property that is true while the head draws over the jaw plate. */
        const val HEAD_OVER_PLATE = "head_over_plate"

        private const val PX = ConstVals.GAME_PX_PER_NES_PX
        private const val NOVA_KEY = "nova"
        private const val PUFF_DRAW_VALUE = -3
        private const val RUPTURE_DRAW_VALUE = -2
        private const val NOVA_DRAW_VALUE = -1
        private val RUPTURE_KEYS = kotlin.Array(WilyMechBreakup.RUPTURE_COUNT) { "rupture_$it" }
        private val PIECE_KEYS = kotlin.Array(WilyMechBreakup.PIECES.size) { "piece_$it" }
        private val PUFF_KEYS =
            kotlin.Array(WilyMechBreakup.TRAILED_PIECES.size * WilyMechBreakup.TRAIL_PUFFS) { "puff_$it" }
        private val FLAME_KEYS = kotlin.Array(WilyMechBreakup.REACTOR_FLAMES.size / 3) { "flame_$it" }

        private val bodySplitFrames = Array<TextureRegion>()
        private val plateSplitFrames = Array<TextureRegion>()
        private val headSplitFrames = Array<TextureRegion>()
        private val pieceRegions = Array<TextureRegion>()
        private val ruptureFrames = Array<TextureRegion>()
        private val novaFrames = Array<TextureRegion>()
        private val flameFrames = Array<TextureRegion>()
        private val puffFrames = Array<TextureRegion>()
    }

    override val eventKeyMask =
        objectSetOf<Any>(EventType.LEVEL_RESET, EventType.BEGIN_ROOM_TRANS, EventType.GATE_INIT_OPENING)

    /** Seconds since the last hit; the boss sets it until [release]. */
    var time = 0f

    private val room = GameRectangle()

    /** The center of the skull in art px from the top left of the room, y down: where it cracks and blows up. */
    private val skull = Vector2()
    private var skullDelay = 0f
    private var grounded = false
    private var headOverPlate = false
    private var released = false

    override fun getType() = EntityType.DECORATION

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (novaFrames.isEmpty) loadRegions()
        super.init()
        addComponent(defineUpdatablesComponent())
        addComponent(defineSpritesComponent())
    }

    private fun loadRegions() {
        val atlas = services.assets.getTextureAtlas(TextureAsset.WILY_FINAL_BOSS.source)
        val parts = WilyMechBreakupPart.entries
        for (i in 0 until parts.size) atlas.loadStrip(
            name = parts[i].splitRegion,
            tag = TAG,
            frames = 2,
            width = parts[i].cellWidth,
            height = parts[i].cellHeight,
            out = splitFramesOf(parts[i])
        )
        for (i in 0 until WilyMechBreakup.PIECES.size) {
            val piece = WilyMechBreakup.PIECES[i]
            pieceRegions.add(
                atlas.requireRegion(
                    name = piece.part.pieceRegion,
                    tag = TAG,
                    index = piece.number
                )
            )
        }
        atlas.loadStrip(
            name = WilyMechBreakup.RUPTURE_REGION,
            tag = TAG,
            frames = WilyMechBreakup.RUPTURE_FRAMES,
            width = WilyMechBreakup.RUPTURE_CELL,
            height = WilyMechBreakup.RUPTURE_CELL,
            out = ruptureFrames
        )
        atlas.loadStrip(
            name = WilyShipBreakupEffect.FLAME.key,
            tag = TAG,
            frames = WilyShipBreakupEffect.FLAME.frames,
            width = WilyShipBreakupEffect.FLAME.frameSize,
            height = WilyShipBreakupEffect.FLAME.frameSize,
            out = flameFrames
        )
        atlas.loadStrip(
            name = WilyMechBreakup.EMBER_TRAIL_REGION,
            tag = TAG,
            frames = WilyMechBreakup.EMBER_TRAIL_FRAMES,
            width = WilyMechBreakup.EMBER_TRAIL_CELL,
            height = WilyMechBreakup.EMBER_TRAIL_CELL,
            out = puffFrames
        )
        atlas.loadStrip(
            name = WilyMechBreakup.NOVA_REGION,
            tag = TAG,
            frames = WilyMechBreakup.NOVA_FRAMES,
            width = WilyMechBreakup.NOVA_CELL,
            height = WilyMechBreakup.NOVA_CELL,
            out = novaFrames
        )
    }

    private fun splitFramesOf(part: WilyMechBreakupPart) = when (part) {
        WilyMechBreakupPart.BODY -> bodySplitFrames
        WilyMechBreakupPart.PLATE -> plateSplitFrames
        WilyMechBreakupPart.HEAD -> headSplitFrames
    }

    /**
     * @param spawnProps [ConstKeys.ROOM] the boss room, [ConstKeys.POSITION] the center of the skull's frame in game px
     * where it blows up, [ConstKeys.DELAY] the wait of the skull's beats ([WilyMechBreakup.skullDelay]), [GROUNDED],
     * [HEAD_OVER_PLATE].
     */
    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        room.set(spawnProps.get(ConstKeys.ROOM, GameRectangle::class)!!)
        val center = spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
        skull.set((center.x - room.getX()) / PX, (room.getMaxY() - center.y) / PX)
        skullDelay = spawnProps.get(ConstKeys.DELAY, Float::class)!!
        grounded = spawnProps.get(GROUNDED, Boolean::class)!!
        headOverPlate = spawnProps.get(HEAD_OVER_PLATE, Boolean::class)!!
        time = 0f
        released = false
        services.events.addListener(this)
    }

    /** The boss goes: the clock runs on by itself. */
    fun release() {
        released = true
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        services.events.removeListener(this)
    }

    override fun onEvent(event: Event) {
        destroy()
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        if (released) {
            time += delta
            if (skullTime() >= WilyMechBreakup.END_TIME) destroy()
        }
    })

    private fun defineSpritesComponent(): SpritesComponent {
        val builder = SpritesComponentBuilder()
        WilyMechBreakupPart.entries.forEach { part ->
            builder.sprite(
                key = part.name,
                sprite = partSprite(part)
            )
            builder.preProcess { _, sprite ->
                placeSplit(
                    sprite = sprite,
                    part = part
                )
            }
        }
        for (i in 0 until WilyMechBreakup.PIECES.size) {
            builder.sprite(
                key = PIECE_KEYS[i],
                sprite = partSprite(WilyMechBreakup.PIECES[i].part)
            )
            builder.preProcess { _, sprite ->
                placePiece(
                    sprite = sprite,
                    index = i
                )
            }
        }
        for (i in 0 until FLAME_KEYS.size) {
            builder.sprite(
                key = FLAME_KEYS[i],
                sprite = GameSprite(DrawingPriority(
                    section = DrawingSection.BACKGROUND,
                    value = WilyMechPose.SPIKE_DRAW_VALUE
                ))
            )
            builder.preProcess { _, sprite ->
                placeReactorFlame(
                    sprite = sprite,
                    index = i
                )
            }
        }
        for (i in 0 until PUFF_KEYS.size) {
            builder.sprite(
                key = PUFF_KEYS[i],
                sprite = GameSprite(DrawingPriority(
                    section = DrawingSection.PLAYGROUND,
                    value = PUFF_DRAW_VALUE
                ))
            )
            builder.preProcess { _, sprite ->
                placePuff(
                    sprite = sprite,
                    index = i
                )
            }
        }
        for (i in 0 until RUPTURE_KEYS.size) {
            builder.sprite(
                key = RUPTURE_KEYS[i],
                sprite = GameSprite(DrawingPriority(
                    section = DrawingSection.PLAYGROUND,
                    value = RUPTURE_DRAW_VALUE
                ))
            )
            builder.preProcess { _, sprite ->
                placeRupture(
                    sprite = sprite,
                    index = i
                )
            }
        }
        builder.sprite(
            key = NOVA_KEY,
            sprite = GameSprite(DrawingPriority(
                section = DrawingSection.PLAYGROUND,
                value = NOVA_DRAW_VALUE
            ))
        )
        builder.preProcess { _, sprite -> placeNova(sprite) }
        return builder.build()
    }

    private fun partSprite(part: WilyMechBreakupPart) = GameSprite(
        DrawingPriority(
            section = DrawingSection.BACKGROUND,
            value = when (part) {
                WilyMechBreakupPart.BODY -> WilyMechPose.BODY_DRAW_VALUE
                WilyMechBreakupPart.PLATE -> WilyMechPose.JAW_PLATE_DRAW_VALUE
                WilyMechBreakupPart.HEAD -> WilyMechPose.HEAD_DRAW_VALUE
            }
        )
    )

    private fun skullTime() = WilyMechBreakup.skullTime(
        time = time,
        skullDelay = skullDelay
    )

    private fun timeOf(part: WilyMechBreakupPart) = if (part == WilyMechBreakupPart.HEAD) skullTime() else time

    /** The top left of the cell of [part] in art px. */
    private fun cellOf(part: WilyMechBreakupPart, out: Vector2): Vector2 = when (part) {
        WilyMechBreakupPart.BODY -> out.setZero()
        WilyMechBreakupPart.PLATE ->
            out.set(WilyMechJawPlate.CELL_X.toFloat(), WilyMechJawPlate.CELL_Y.toFloat())

        WilyMechBreakupPart.HEAD -> out.set(skull).sub(part.cellWidth / 2f, part.cellHeight / 2f)
    }

    private fun setPlateLayer(sprite: GameSprite, part: WilyMechBreakupPart) {
        if (part != WilyMechBreakupPart.PLATE) return
        sprite.priority.value =
            if (headOverPlate) WilyMechPose.JAW_PLATE_UNDER_HEAD_DRAW_VALUE else WilyMechPose.JAW_PLATE_DRAW_VALUE
    }

    private fun placeSplit(sprite: GameSprite, part: WilyMechBreakupPart) {
        val frame = part.splitFrame(timeOf(part))
        sprite.hidden = frame < 0
        if (sprite.hidden) return
        setPlateLayer(
            sprite = sprite,
            part = part
        )
        val cell = cellOf(
            part = part,
            out = GameObjectPools.fetch(Vector2::class)
        )
        place(
            sprite = sprite,
            region = splitFramesOf(part)[frame],
            left = cell.x,
            top = cell.y
        )
    }

    /** Puts in [out] the top left of [piece] in art px, [age] seconds after its release. */
    private fun pieceTopLeft(piece: WilyMechBreakupPiece, age: Float, out: Vector2): Vector2 {
        val offset = WilyMechBreakup.pieceOffset(
            piece = piece,
            age = age,
            isGrounded = grounded,
            out = GameObjectPools.fetch(Vector2::class)
        )
        return cellOf(
            part = piece.part,
            out = out
        ).add(piece.x + offset.x, piece.y + offset.y)
    }

    private fun placePiece(sprite: GameSprite, index: Int) {
        val piece = WilyMechBreakup.PIECES[index]
        val age = timeOf(piece.part) - piece.part.releaseTime
        sprite.hidden = !WilyMechBreakup.pieceShown(
            piece = piece,
            age = age
        )
        if (sprite.hidden) return
        setPlateLayer(
            sprite = sprite,
            part = piece.part
        )
        val topLeft = pieceTopLeft(
            piece = piece,
            age = age,
            out = GameObjectPools.fetch(Vector2::class)
        )
        place(
            sprite = sprite,
            region = pieceRegions[index],
            left = topLeft.x,
            top = topLeft.y
        )
    }

    private fun placePuff(sprite: GameSprite, index: Int) {
        val piece = WilyMechBreakup.PIECES[WilyMechBreakup.TRAILED_PIECES[index / WilyMechBreakup.TRAIL_PUFFS]]
        val leftAt = WilyMechBreakup.puffAge(index % WilyMechBreakup.TRAIL_PUFFS)
        val age = timeOf(piece.part) - piece.part.releaseTime - leftAt
        val frame = WilyMechBreakup.puffFrame(age)
        sprite.hidden = frame < 0
        if (sprite.hidden) return
        val topLeft = pieceTopLeft(
            piece = piece,
            age = leftAt,
            out = GameObjectPools.fetch(Vector2::class)
        )
        placeCentered(
            sprite = sprite,
            region = puffFrames[frame],
            x = topLeft.x + piece.width / 2f,
            y = topLeft.y + piece.height / 2f - WilyMechBreakup.puffRise(age)
        )
    }

    private fun placeReactorFlame(sprite: GameSprite, index: Int) {
        val first = index * 3
        sprite.hidden = time < WilyMechBreakup.REACTOR_FLAMES[first] || time >= WilyMechBreakupPart.BODY.releaseTime
        if (sprite.hidden) return
        placeCentered(
            sprite = sprite,
            region = flameFrames[WilyShipBreakup.flameFrame(
                time = time,
                index = index
            )],
            x = WilyMechBreakup.REACTOR_FLAMES[first + 1],
            y = WilyMechBreakup.REACTOR_FLAMES[first + 2]
        )
    }

    private fun placeRupture(sprite: GameSprite, index: Int) {
        val start = WilyMechBreakup.ruptureTime(
            index = index,
            skullDelay = skullDelay
        )
        val frame = WilyMechBreakup.ruptureFrame(time - start)
        sprite.hidden = frame < 0
        if (sprite.hidden) return
        val center = WilyMechBreakup.rupturePlace(
            index = index,
            skullX = skull.x,
            skullY = skull.y,
            out = GameObjectPools.fetch(Vector2::class)
        )
        placeCentered(
            sprite = sprite,
            region = ruptureFrames[frame],
            x = center.x,
            y = center.y
        )
    }

    private fun placeNova(sprite: GameSprite) {
        val frame = WilyMechBreakup.novaFrame(skullTime() - WilyMechBreakup.NOVA_TIME)
        sprite.hidden = frame < 0
        if (sprite.hidden) return
        placeCentered(
            sprite = sprite,
            region = novaFrames[frame],
            x = skull.x,
            y = skull.y
        )
    }

    private fun placeCentered(sprite: GameSprite, region: TextureRegion, x: Float, y: Float) = place(
        sprite = sprite,
        region = region,
        left = x - region.regionWidth / 2f,
        top = y - region.regionHeight / 2f
    )

    /** Draws [region] with its top left at ([left], [top]) in art px from the top left of the room, on whole art px. */
    private fun place(sprite: GameSprite, region: TextureRegion, left: Float, top: Float) {
        sprite.setRegion(region)
        sprite.setSize(region.regionWidth * PX, region.regionHeight * PX)
        sprite.setPosition(
            room.getX() + MathUtils.round(left) * PX,
            room.getMaxY() - (MathUtils.round(top) + region.regionHeight) * PX
        )
    }
}
