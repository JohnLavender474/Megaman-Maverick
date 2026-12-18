package com.megaman.maverick.game.entities.megaman.behaviors

import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.ProcessState
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.Fixture
import com.maverick.game.engine.world.body.IFixture
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.leftSideFixture
import com.megaman.maverick.game.entities.megaman.Megaman
import com.megaman.maverick.game.entities.megaman.components.MEGAMAN_SPRITE_SIZE
import com.megaman.maverick.game.entities.megaman.components.getSpriteXTranslation
import com.megaman.maverick.game.entities.megaman.components.getSpriteYTranslation
import com.megaman.maverick.game.entities.megaman.constants.MegamanWallClimb
import com.megaman.maverick.game.entities.rightSideFixture
import com.megaman.maverick.game.entities.utils.GravityFrame
import com.megaman.maverick.game.players.pressedWallSide
import com.megaman.maverick.game.players.upSign
import com.megaman.maverick.game.world.body.BodyLabel
import com.megaman.maverick.game.world.body.FixtureLabel
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getBody
import com.megaman.maverick.game.world.body.getTouchedSideBlocks
import com.megaman.maverick.game.world.body.hasBodyLabel
import com.megaman.maverick.game.world.body.hasFixtureLabel
import com.megaman.maverick.game.world.body.receiver
import com.megaman.maverick.game.world.body.Receivers
import com.megaman.maverick.game.world.body.setReceiver

private const val CLAW_HEIGHT_ABOVE_SPRITE_BASE = MEGAMAN_SPRITE_SIZE * (29f / 48f)
private const val WALL_EDGE_TOLERANCE = 0.01f

/** The probe overlaps the ordinary side sensor so adjoining blocks can extend the same wall past a seam. */
internal fun Megaman.defineWallClimbSensor(body: Body) {
    val probeShape = GameRectangle()
    val probe = Fixture(
        body = body,
        type = FixtureType.CONSUMER,
        rawShape = probeShape,
        active = false
    )
    val nearbyBlocks = ObjectSet<IFixture>()
    val bounds = GameRectangle()
    var side: Fixture? = null
    var clawHeight = 0f
    var startUp = 0f

    probe.setReceiver(Receivers.FILTER) { fixture ->
        val sideFixture = side
        sideFixture != null && fixture.getType() == FixtureType.BLOCK &&
            !fixture.hasFixtureLabel(FixtureLabel.NO_SIDE_TOUCHIE) &&
            !fixture.getBody().hasBodyLabel(BodyLabel.SLOPE) &&
            fixture.receiver(Receivers.FILTER)?.invoke(sideFixture) != false
    }
    probe.setReceiver(Receivers.CONSUMER) { state, fixture ->
        if (state != ProcessState.END) nearbyBlocks.add(fixture)
    }
    body.addFixture(probe)

    body.preProcess.put(probe) {
        nearbyBlocks.clear()
        val wallSide = if (wallClimb == MegamanWallClimb.UP) pressedWallSide(this) else null
        val sideFixture = when (wallSide) {
            Facing.LEFT -> leftSideFixture
            Facing.RIGHT -> rightSideFixture
            null -> null
        }
        side = sideFixture
        probe.setActive(sideFixture != null)
        if (sideFixture == null) return@put

        val spriteTranslation = if (direction.isVertical()) getSpriteYTranslation() else getSpriteXTranslation()
        clawHeight = (CLAW_HEIGHT_ABOVE_SPRITE_BASE + direction.upSign() * spriteTranslation) * ConstVals.PPM
        val probeBottom = sideFixture.offsetFromBodyAttachment.y
        val probeTop = clawHeight - body.getHeight() / 2f + WALL_EDGE_TOLERANCE
        probeShape.setSize((sideFixture.rawShape as GameRectangle).getWidth(), probeTop - probeBottom)
        probe.offsetFromBodyAttachment.set(sideFixture.offsetFromBodyAttachment.x, (probeBottom + probeTop) / 2f)
        startUp = climbBodyPosition()
    }

    body.postProcess.put(probe) {
        val sideFixture = side
        if (sideFixture == null) return@put

        var wallTop = Float.NEGATIVE_INFINITY
        for (block in sideFixture.getTouchedSideBlocks()) {
            if (!block.isActive()) continue
            block.getShape().getBoundingRectangle(bounds)
            GravityFrame.toLocal(direction, bounds, bounds)
            wallTop = maxOf(wallTop, bounds.getMaxY())
        }

        body.getBounds(bounds)
        GravityFrame.toLocal(direction, bounds, bounds)
        val clawUp = bounds.getY() + clawHeight
        while (wallTop <= clawUp + WALL_EDGE_TOLERANCE) {
            val previousTop = wallTop
            for (block in nearbyBlocks) {
                if (!block.isActive()) continue
                block.getShape().getBoundingRectangle(bounds)
                GravityFrame.toLocal(direction, bounds, bounds)
                if (bounds.getY() <= wallTop + WALL_EDGE_TOLERANCE) wallTop = maxOf(wallTop, bounds.getMaxY())
            }
            if (wallTop == previousTop) break
        }

        if (clawUp >= wallTop - WALL_EDGE_TOLERANCE) {
            val ascent = (climbBodyPosition() - startUp).coerceAtLeast(0f)
            val rollback = (clawUp - wallTop).coerceIn(0f, ascent) * direction.upSign()
            if (direction.isVertical()) {
                body.setY(body.getY() - rollback)
                body.physics.velocity.y = 0f
            } else {
                body.setX(body.getX() - rollback)
                body.physics.velocity.x = 0f
            }
            wallClimb = MegamanWallClimb.NONE
        }
    }

    body.onReset.put(probe) {
        nearbyBlocks.clear()
        side = null
        probe.setActive(false)
    }
}

private fun Megaman.climbBodyPosition() =
    (if (direction.isVertical()) body.getY() else body.getX()) * direction.upSign()
