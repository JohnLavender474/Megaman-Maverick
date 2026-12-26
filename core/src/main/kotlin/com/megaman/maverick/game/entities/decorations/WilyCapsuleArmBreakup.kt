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
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.IEventListener
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.hazards.WilyCapsuleTentacle
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.OwnedArray
import com.megaman.maverick.game.utils.extensions.loadStrip

/**
 * Draws the end of the two claw arms of the Wily capsule as phase 2 ends: they burst from the hull to the claw, one part
 * per [STEP_TIME] in both arms at once. The joints throw 4 pieces each, the claw its 2 blades. The arms hand their parts
 * over ([addPart]) before the spawn and go; a part that waits for its turn is still drawn as the arm left it, and moves
 * with the drifting hull ([hullOffset]). It has no body and hurts nobody. The pieces and the blades fall past the floor,
 * each until it has left the camera's view for good; this entity goes with the last one, and at once on a level reset (a
 * player death), a room change and a gate that opens.
 */
class WilyCapsuleArmBreakup(services: MegaServices) : MegaGameEntity(services), ISpritesEntity, IEventListener {

    companion object {
        const val TAG = "WilyCapsuleArmBreakup"

        private const val PX = ConstVals.GAME_PX_PER_NES_PX
        private const val ARM_PARTS = WilyCapsuleTentacle.SEGMENT_COUNT + 1
        private const val MAX_PARTS = 2 * ARM_PARTS

        /** Seconds from one part of an arm to the next. */
        private const val STEP_TIME = 0.1f

        private const val BURST_CELL = 48
        private val BURST_FRAME_ENDS = floatArrayOf(0.06f, 0.1f, 0.14f, 0.18f, 0.24f, 0.3f, 0.34f)

        /** Until this age of a burst, the end of its frame 1, the strips have the pieces and the blades painted in. */
        private val FREE_TIME = BURST_FRAME_ENDS[1]

        /** The flight, in art px and seconds, y up: velocities as x and y pairs. */
        private const val GRAVITY = 330f
        private const val PIECES = 4
        private const val PIECE_CELL = 8
        private const val PIECE_TURN_TIME = 0.06f
        private val PIECE_VELOCITIES = floatArrayOf(-60f, 95f, 66f, 68f, -76f, 25f, 44f, 105f)

        private const val BLADES = 2
        private const val BLADE_CELL = 24
        private const val BLADE_TURN_TIME = 0.1f
        private const val BLADE_BLINK_TIME = 0.06f
        private const val BLADE_SPEED_X = 65f
        private const val BLADE_SPEED_Y = 108f

        /** From the center of an unrotated claw to the cells of its blades: the left one at -x, the right one at +x. */
        private const val BLADE_X = 4f
        private const val BLADE_Y = -5f

        /** Half the diagonal of a cell and 1 art px for the rounding: how far a piece reaches at any turn. */
        private const val PIECE_REACH = PIECE_CELL * 0.7072f + 1f
        private const val BLADE_REACH = BLADE_CELL * 0.7072f + 1f

        /** The burst of the claws has played. */
        private val BURSTS_END_TIME = (ARM_PARTS - 1) * STEP_TIME + BURST_FRAME_ENDS[BURST_FRAME_ENDS.size - 1]

        /** As the live joints and claw, then over them; all over the hull and its effects. */
        private const val JOINT_DRAW_VALUE = 7
        private const val CLAW_DRAW_VALUE = 8
        private const val PIECE_DRAW_VALUE = 9
        private const val BURST_DRAW_VALUE = 10

        private val PART_KEYS = kotlin.Array(MAX_PARTS) { "part_$it" }
        private val PIECE_KEYS = kotlin.Array(MAX_PARTS * PIECES) { "piece_$it" }

        private val jointBurstFrames = Array<TextureRegion>()
        private val clawBurstFrames = Array<TextureRegion>()
        private val pieceRegions = Array<TextureRegion>()
        private val bladeRegions = Array<TextureRegion>()

        private fun burstFrame(age: Float): Int {
            for (i in 0 until BURST_FRAME_ENDS.size) if (age < BURST_FRAME_ENDS[i]) return i
            return -1
        }
    }

    /** One joint or claw: how the arm drew it last, and where it is. */
    private class ArmPart {
        val region = TextureRegion()
        var wasDrawn = false
        var width = 0f
        var height = 0f
        var rotation = 0f
        var isClaw = false
        var burstTime = 0f
        var hullShare = 0f
        val restCenter = Vector2()
        val center = Vector2()
    }

    override val eventKeyMask =
        objectSetOf<Any>(EventType.LEVEL_RESET, EventType.BEGIN_ROOM_TRANS, EventType.GATE_INIT_OPENING)

    /** How far (game px) the hull has moved since the arms broke off; the boss sets it each frame. */
    val hullOffset = Vector2()

    private val parts = OwnedArray { ArmPart() }

    /** The pieces, as [PIECE_KEYS], that have left the view for good; they stay gone when the view moves. */
    private val gone = BooleanArray(MAX_PARTS * PIECES)
    private var time = 0f

    override fun getType() = EntityType.DECORATION

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (bladeRegions.isEmpty) loadRegions()
        super.init()
        addComponent(defineUpdatablesComponent())
        addComponent(defineSpritesComponent())
    }

    private fun loadRegions() {
        val atlas = services.assets.getTextureAtlas(TextureAsset.WILY_FINAL_BOSS.source)
        atlas.loadStrip(
            name = "phase_2/joints/burst",
            tag = TAG,
            frames = BURST_FRAME_ENDS.size,
            width = BURST_CELL,
            height = BURST_CELL,
            out = jointBurstFrames
        )
        atlas.loadStrip(
            name = "phase_2/joints/pieces",
            tag = TAG,
            frames = PIECES,
            width = PIECE_CELL,
            height = PIECE_CELL,
            out = pieceRegions
        )
        atlas.loadStrip(
            name = "phase_2/scissors/break",
            tag = TAG,
            frames = BURST_FRAME_ENDS.size,
            width = BURST_CELL,
            height = BURST_CELL,
            out = clawBurstFrames
        )
        atlas.loadStrip(
            name = "phase_2/scissors/blades",
            tag = TAG,
            frames = BLADES,
            width = BLADE_CELL,
            height = BLADE_CELL,
            out = bladeRegions
        )
    }

    /**
     * Takes over a joint or a claw as [sprite] draws it now. Call it before the spawn: onSpawn() keeps the parts, and
     * onDestroy() clears them.
     *
     * @param sprite with no texture (an arm that no frame has drawn yet), the part shows only from its burst on.
     * @param step the place of the part in its arm, 0 at the hull.
     * @param hullShare how much of the hull's move the part follows until it bursts, 0 to 1.
     */
    fun addPart(sprite: GameSprite, center: Vector2, isClaw: Boolean, step: Int, hullShare: Float) {
        val part = parts.add()
        part.wasDrawn = sprite.texture != null
        if (part.wasDrawn) part.region.setRegion(sprite)
        part.width = sprite.width
        part.height = sprite.height
        part.rotation = sprite.rotation
        part.isClaw = isClaw
        part.burstTime = step * STEP_TIME
        part.hullShare = hullShare
        part.restCenter.set(center)
        part.center.set(center)
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        time = 0f
        gone.fill(false)
        hullOffset.setZero()
        services.events.addListener(this)
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        services.events.removeListener(this)
        parts.clear()
    }

    override fun onEvent(event: Event) {
        destroy()
    }

    /** A part follows the hull up to the tick of its burst, and bursts where it is then; one sound per step. */
    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        val from = time
        time += delta
        var partBursts = false
        for (i in 0 until parts.size) {
            val part = parts[i]
            if (from > part.burstTime) continue
            part.center.set(
                part.restCenter.x + hullOffset.x * part.hullShare,
                part.restCenter.y + hullOffset.y * part.hullShare
            )
            if (part.burstTime < time) partBursts = true
        }
        if (partBursts) services.audio.playSound(
            key = SoundAsset.EXPLOSION_2_SOUND,
            loop = false
        )
        val piecesLeft = updateGonePieces()
        if (!piecesLeft && time >= BURSTS_END_TIME) destroy()
    })

    private fun defineSpritesComponent(): SpritesComponent {
        val builder = SpritesComponentBuilder()
        for (i in 0 until MAX_PARTS) {
            builder.sprite(
                key = PART_KEYS[i],
                sprite = GameSprite(DrawingPriority(
                    section = DrawingSection.PLAYGROUND,
                    value = JOINT_DRAW_VALUE
                ))
            )
            builder.preProcess { _, sprite ->
                placePart(
                    sprite = sprite,
                    index = i
                )
            }
        }
        for (i in 0 until PIECE_KEYS.size) {
            builder.sprite(
                key = PIECE_KEYS[i],
                sprite = GameSprite(DrawingPriority(
                    section = DrawingSection.PLAYGROUND,
                    value = PIECE_DRAW_VALUE
                ))
            )
            builder.preProcess { _, sprite ->
                placePiece(
                    sprite = sprite,
                    partIndex = i / PIECES,
                    index = i % PIECES
                )
            }
        }
        return builder.build()
    }

    /** The part as its arm left it until its burst, then the burst. */
    private fun placePart(sprite: GameSprite, index: Int) {
        sprite.hidden = index >= parts.size
        if (sprite.hidden) return
        val part = parts[index]
        val age = time - part.burstTime
        if (age <= 0f) {
            sprite.hidden = !part.wasDrawn
            if (sprite.hidden) return
            sprite.setRegion(part.region)
            sprite.setSize(part.width, part.height)
            sprite.priority.value = if (part.isClaw) CLAW_DRAW_VALUE else JOINT_DRAW_VALUE
        } else {
            val frame = burstFrame(age)
            sprite.hidden = frame < 0
            if (sprite.hidden) return
            sprite.setRegion(if (part.isClaw) clawBurstFrames[frame] else jointBurstFrames[frame])
            sprite.setSize(BURST_CELL * PX, BURST_CELL * PX)
            sprite.priority.value = BURST_DRAW_VALUE
        }
        sprite.setOriginCenter()
        sprite.rotation = part.rotation
        sprite.setCenter(part.center)
    }

    private fun placePiece(sprite: GameSprite, partIndex: Int, index: Int) {
        sprite.hidden = true
        if (partIndex >= parts.size || gone[partIndex * PIECES + index]) return
        val part = parts[partIndex]
        val age = flightAge(part)
        if (age < 0f || index >= pieceCount(part)) return
        if (part.isClaw && (age / BLADE_BLINK_TIME).toInt() % 2 != 0) return
        val turnTime = if (part.isClaw) BLADE_TURN_TIME else PIECE_TURN_TIME
        val turn = 90f * (age / turnTime).toInt()
        val offset = flightOffset(
            part = part,
            index = index,
            age = age,
            out = GameObjectPools.fetch(Vector2::class)
        )
        placeFlying(
            sprite = sprite,
            region = if (part.isClaw) bladeRegions[index] else pieceRegions[index],
            part = part,
            x = offset.x,
            y = offset.y,
            rotation = (if (part.isClaw) part.rotation else 0f) +
                if (velocityX(
                    part = part,
                    index = index
                ) < 0f) -turn else turn
        )
    }

    private fun pieceCount(part: ArmPart) = if (part.isClaw) BLADES else PIECES

    /** Seconds since the pieces of [part] came free; below 0 before. */
    private fun flightAge(part: ArmPart) = time - part.burstTime - FREE_TIME

    /** The start speed to the side. The blade more to the left on the turned claw flies left, so they never cross. */
    private fun velocityX(part: ArmPart, index: Int): Float {
        if (!part.isClaw) return PIECE_VELOCITIES[2 * index]
        val clawUpsideDown = MathUtils.cosDeg(part.rotation) < 0f
        return if ((index == 0) != clawUpsideDown) -BLADE_SPEED_X else BLADE_SPEED_X
    }

    private fun velocityY(part: ArmPart, index: Int) =
        if (part.isClaw) BLADE_SPEED_Y else PIECE_VELOCITIES[2 * index + 1]

    /** Puts in [out] how far (art px) a piece is off the center of [part]; a blade starts where the turned claw has it. */
    private fun flightOffset(part: ArmPart, index: Int, age: Float, out: Vector2): Vector2 {
        out.setZero()
        if (part.isClaw) out.set(if (index == 0) -BLADE_X else BLADE_X, BLADE_Y).rotateDeg(part.rotation)
        return out.add(
            velocityX(
                part = part,
                index = index
            ) * age,
            velocityY(
                part = part,
                index = index
            ) * age - GRAVITY * age * age / 2f
        )
    }

    /** Marks the pieces that have left the view for good, and returns true while one is still to come or to leave. */
    private fun updateGonePieces(): Boolean {
        var piecesLeft = false
        for (i in 0 until parts.size) {
            val part = parts[i]
            for (index in 0 until pieceCount(part)) {
                val key = i * PIECES + index
                if (gone[key]) continue
                gone[key] = leftViewForGood(
                    part = part,
                    index = index
                )
                if (!gone[key]) piecesLeft = true
            }
        }
        return piecesLeft
    }

    /**
     * True when no turn of the piece touches the camera's view and its flight cannot bring it back: it falls below the
     * view, or moves away at a side. A piece over the view falls back into it.
     */
    private fun leftViewForGood(part: ArmPart, index: Int): Boolean {
        val age = flightAge(part)
        if (age < 0f) return false
        val offset = flightOffset(
            part = part,
            index = index,
            age = age,
            out = GameObjectPools.fetch(Vector2::class)
        )
        val x = part.center.x + offset.x * PX
        val y = part.center.y + offset.y * PX
        val reach = (if (part.isClaw) BLADE_REACH else PIECE_REACH) * PX
        val view = services.gameCamera.getRotatedBounds(GameObjectPools.fetch(GameRectangle::class))
        val falls = velocityY(
            part = part,
            index = index
        ) < GRAVITY * age
        if (falls && y + reach < view.getY()) return true
        return if (velocityX(
            part = part,
            index = index
        ) < 0f) x + reach < view.getX() else x - reach > view.getMaxX()
    }

    /** Shows [region] with its center ([x], [y]) art px off the center of [part], on whole art px from it. */
    private fun placeFlying(
        sprite: GameSprite,
        region: TextureRegion,
        part: ArmPart,
        x: Float,
        y: Float,
        rotation: Float
    ) {
        sprite.hidden = false
        sprite.setRegion(region)
        sprite.setSize(region.regionWidth * PX, region.regionHeight * PX)
        sprite.setOriginCenter()
        sprite.rotation = rotation
        sprite.setCenter(
            part.center.x + MathUtils.round(x) * PX,
            part.center.y + MathUtils.round(y) * PX
        )
    }
}
