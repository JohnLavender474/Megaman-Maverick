package com.megaman.maverick.game.entities.blocks

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.TimeUtils
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.decorations.FallingPiece
import com.megaman.maverick.game.entities.decorations.FallingPieceDef
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.world.body.getCenter

/**
 * The uneven ground of the Wily final boss arena: a bump of the floor, or a wall step in a lower corner. A block that
 * draws its own art (cut from the Wily Stage 3 tiles, in the same animation), so that the fists of the phase 2 to 3
 * transition can smash it down to the flat floor and the straight wall behind it. Its spawner brings it back after a
 * level reset.
 */
class WilyArenaGround(services: MegaServices) : Block(services), ISpritesEntity {

    companion object {
        const val TAG = "WilyArenaGround"
        private const val BUMP_REGION = "phase_3/mech/fx/arena_bump"
        private const val LEFT_WALL_STEP_REGION = "phase_3/mech/fx/arena_wall_step_left"
        private const val RIGHT_WALL_STEP_REGION = "phase_3/mech/fx/arena_wall_step_right"
        private const val FRAMES = 4
        private const val FRAME_MILLIS = 360L
        private val regions = ObjectMap<String, TextureRegion>()

        /** The 4 pieces of the broken ground: one strip ([FallingPieceDef.WILY_PLATFORM_CHUNK]). */
        private const val CHUNK_REGION = "phase_3/mech/fx/arena_ground_chunk"

        /** Where each piece starts along the long side of the block, from its center, in parts of that side. */
        private val CHUNK_OFFSETS = floatArrayOf(-0.375f, -0.125f, 0.125f, 0.375f)
        private val BUMP_CHUNK_SPEEDS_X = floatArrayOf(-5f, -2f, 2f, 5f)
        private val BUMP_CHUNK_SPEEDS_Y = floatArrayOf(9f, 12f, 12f, 9f)

        /** Away from the wall, from the lowest piece to the highest one. */
        private val WALL_STEP_CHUNK_SPEEDS_X = floatArrayOf(6f, 4.5f, 3f, 1.5f)
        private val WALL_STEP_CHUNK_SPEEDS_Y = floatArrayOf(6f, 9f, 11f, 13f)
    }

    /** The way that a wall step faces, into the room; null for a bump of the floor. */
    private var wallStepFacing: Facing? = null

    val isWallStep: Boolean
        get() = wallStepFacing != null

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            loadRegion(BUMP_REGION)
            loadRegion(LEFT_WALL_STEP_REGION)
            loadRegion(RIGHT_WALL_STEP_REGION)
        }
        FallingPiece.load(
            services = services,
            keys = arrayOf(CHUNK_REGION),
            asset = TextureAsset.WILY_FINAL_BOSS
        )
        super.init()
        addComponent(defineSpritesComponent())
    }

    /** @param spawnProps [ConstKeys.FACING] on a wall step only: the way into the room. */
    override fun onSpawn(spawnProps: Properties) {
        super.onSpawn(spawnProps)
        wallStepFacing = spawnProps.get(ConstKeys.FACING, String::class)?.let { Facing.valueOf(it.uppercase()) }
    }

    /** The final boss's fist smashes the ground: it flies apart in 4 pieces and leaves the flat room behind it. */
    fun breakApart() {
        GameLogger.debug(TAG, "breakApart()")
        val center = body.getCenter()
        val facing = wallStepFacing
        for (i in 0 until CHUNK_OFFSETS.size) {
            val position = GameObjectPools.fetch(Vector2::class).set(center)
            val velocity = GameObjectPools.fetch(Vector2::class)
            if (facing == null) {
                position.x += CHUNK_OFFSETS[i] * body.getWidth()
                velocity.set(BUMP_CHUNK_SPEEDS_X[i], BUMP_CHUNK_SPEEDS_Y[i])
            } else {
                position.y += CHUNK_OFFSETS[i] * body.getHeight()
                velocity.set(WALL_STEP_CHUNK_SPEEDS_X[i] * facing.value, WALL_STEP_CHUNK_SPEEDS_Y[i])
            }
            FallingPiece.spawn(
                def = FallingPieceDef.WILY_PLATFORM_CHUNK,
                key = CHUNK_REGION,
                position = position,
                velocity = velocity.scl(ConstVals.PPM.toFloat()),
                angle = i * 90f
            )
        }
        destroy()
    }

    private fun loadRegion(key: String) {
        regions.put(
            key,
            services.assets.getTextureRegion(
                atlas = TextureAsset.WILY_FINAL_BOSS.source,
                region = key
            )
        )
    }

    private fun region() = regions[
        when (wallStepFacing) {
            null -> BUMP_REGION
            Facing.RIGHT -> LEFT_WALL_STEP_REGION
            Facing.LEFT -> RIGHT_WALL_STEP_REGION
        }
    ]

    /**
     * The animation runs on the clock of the system, as the map tiles do, so every ground of the room shows the same
     * frame, also when they spawn one after the other as the camera comes into the room.
     */
    private fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite(
            DrawingPriority(
                section = DrawingSection.PLAYGROUND,
                value = WilyArenaPlatform.DRAW_PRIORITY_VALUE
            )
        )
        val component = SpritesComponent(sprite)
        component.putPreProcess { _, _ ->
            val region = region()
            val width = region.regionWidth / FRAMES
            val frame = (TimeUtils.millis() / FRAME_MILLIS % FRAMES).toInt()
            sprite.setRegion(region, frame * width, 0, width, region.regionHeight)
            sprite.setSize(width * ConstVals.GAME_PX_PER_NES_PX, region.regionHeight * ConstVals.GAME_PX_PER_NES_PX)
            sprite.setPosition(body.getX(), body.getY())
        }
        return component
    }
}
