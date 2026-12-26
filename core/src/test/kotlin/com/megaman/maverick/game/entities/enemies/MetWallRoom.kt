package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.random.GameRandom
import com.maverick.game.engine.common.random.SeededRandom
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.body
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.entities.utils.GravityFrame
import com.megaman.maverick.game.state.Performance

val CLING_KEYS = setOf("WallCling", "NoHelmetWallCling")
val JUMP_KEYS = setOf("Jump", "NoHelmetJump")

/**
 * A [MetRig] room with [solids] (x, y, width, height) as blocks, for a Met whose gravity is [direction]. All places are
 * in tiles in the frame of [GravityFrame]: the same room works for each gravity.
 */
class MetWallRoom(
    solids: List<FloatArray>,
    player: Vector2,
    val direction: Direction = Direction.UP,
    performance: Performance = Performance.MEDIUM,
    random: GameRandom = SeededRandom(1L)
) {

    val rig = MetRig(
        cameraTiles = 400f,
        fixedStep = performance.fixedStep,
        random = random
    )
    val blocks: List<Block>

    init {
        rig.services.settings.performance = performance
        blocks = solids.map { solid ->
            val bounds = toWorld(solid)
            rig.block(
                x = bounds.getX(),
                y = bounds.getY(),
                width = bounds.getWidth(),
                height = bounds.getHeight()
            )
        }
        placePlayer(player)
    }

    private fun toWorld(rect: FloatArray): GameRectangle = GravityFrame.toWorld(
        direction = direction,
        local = GameRectangle(rect[0], rect[1], rect[2], rect[3]),
        out = GameRectangle()
    )

    fun placePlayer(at: Vector2) {
        val bounds = toWorld(floatArrayOf(at.x, at.y, 1f, 1f))
        rig.placePlayer(
            x = bounds.getX(),
            y = bounds.getY()
        )
    }

    /** [x] is the left edge of the Met in the gravity frame, not its centre. */
    fun met(x: Float, y: Float = 0f, vararg extra: Pair<String, Any>): Met {
        val bounds = toWorld(floatArrayOf(x, y, 1f, 1f))
        val met = rig.met(
            x = bounds.getX() + 0.5f,
            y = bounds.getY(),
            *extra
        )
        met.direction = direction
        return met
    }

    fun placeOf(met: Met): Vector2 {
        val local = GravityFrame.toLocal(
            direction = direction,
            world = met.body.getBounds(GameRectangle()),
            out = GameRectangle()
        )
        return Vector2(local.getX(), local.getY()).scl(1f / MET_PPM)
    }

    fun velocityOf(met: Met): Vector2 = GravityFrame.velocityToLocal(
        direction = direction,
        world = met.body.physics.velocity,
        out = Vector2()
    ).scl(1f / MET_PPM)

    fun dispose() = rig.dispose()
}
