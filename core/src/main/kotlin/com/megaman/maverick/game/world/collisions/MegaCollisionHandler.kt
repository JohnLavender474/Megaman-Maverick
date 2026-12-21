package com.megaman.maverick.game.world.collisions

import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.interfaces.IDirectional
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.IBody
import com.maverick.game.engine.world.collisions.ICollisionHandler
import com.maverick.game.engine.world.collisions.StandardCollisionHandler
import com.maverick.game.engine.world.container.IWorldContainer
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.entities.blocks.CeilingPolygonBlock
import com.megaman.maverick.game.entities.blocks.DrillableBlock
import com.megaman.maverick.game.entities.blocks.GroundSlope
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.world.body.*
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * @param worldContainerSupplier the container of the world step that calls this handler; the seam fix of a
 *   [DrillableBlock] reads the neighbours of the block in it, so it must be the container that the step fills
 */
class MegaCollisionHandler(private val worldContainerSupplier: () -> IWorldContainer?) : ICollisionHandler {

    companion object {
        private const val SLOPE_EDGE_TOLERANCE = 0.01f * ConstVals.PPM
        private const val STEP_START_TOLERANCE = 0.01f * ConstVals.PPM
        private const val COVER_TOLERANCE = 0.01f * ConstVals.PPM
    }

    private enum class BlockSide { TOP, BOTTOM, LEFT, RIGHT }

    private val stepStart = Vector2()

    private lateinit var coverDynamicBody: IBody
    private lateinit var coverStaticBody: IBody
    private lateinit var coverSide: BlockSide
    private var coverSpanMin = 0f
    private var coverSpanMax = 0f
    private var coverFound = false
    private val findCover: (IBody, IWorldContainer) -> Boolean = { candidate, _ ->
        if (coversSide(candidate)) coverFound = true
        !coverFound
    }

    private fun trySpecialCollission(body1: IBody, body2: IBody): Boolean {
        if (!body1.physics.collisionOn || !body2.physics.collisionOn) return true

        val staticBody: IBody
        val dynamicBody: IBody

        if (body1.type == BodyType.STATIC && body2.type == BodyType.DYNAMIC) {
            staticBody = body1
            dynamicBody = body2
        } else if (body2.type == BodyType.STATIC && body1.type == BodyType.DYNAMIC) {
            staticBody = body2
            dynamicBody = body1
        } else return false

        val staticEntity = staticBody.getEntity()
        val dynamicEntity = dynamicBody.getEntity()

        val staticBodyFilters = staticBody.getBlockFilters()
        if (staticBodyFilters != null &&
            staticBodyFilters.any { it.invoke(dynamicEntity, staticEntity) }
        ) return true

        val dynamicBodyFilters = dynamicBody.getBlockFilters()
        if (dynamicBodyFilters != null &&
            dynamicBodyFilters.any { it.invoke(staticEntity, dynamicEntity) }
        ) return true

        // TODO: the ceiling and slope checks here run for every static-dynamic collision in every level (an accepted
        //  per-frame cost of 068a; 182a measures it with one --diagnostics pair; item 009, ticket #49)
        if (staticBody.hasBodyLabel(BodyLabel.CEILING)) {
            val ceiling = try {
                staticEntity as CeilingPolygonBlock
            } catch (e: ClassCastException) {
                throw InvalidCeilingLabelException(staticEntity, e)
            }
            if (directionOf(dynamicEntity) == Direction.UP) ceiling.collide(dynamicBody)
            return true
        }

        if (staticBody.hasBodyLabel(BodyLabel.SLOPE)) {
            val slope = try {
                staticEntity as GroundSlope
            } catch (e: ClassCastException) {
                throw InvalidSlopeLabelException(staticEntity, e)
            }
            if (directionOf(dynamicEntity) != Direction.UP) return false
            collideWithSlope(dynamicBody, staticBody, slope)
            return true
        }

        if (staticBody.hasBodyLabel(BodyLabel.PRESS_UP_FALL_THRU) &&
            dynamicBody.getProperty(BodyKeys.FALL_THROUGH_PRESS_UP)?.invoke() == true
        ) {
            dynamicBody.setMaxY(staticBody.getMaxY())
            return true
        }

        if (staticBody.hasBodyLabel(BodyLabel.COLLIDE_DOWN_ONLY)) {
            if (dynamicBody.getProperty(BodyKeys.PASS_THROUGH_ONE_WAY)?.invoke() == true) return true

            when (directionOf(dynamicEntity)) {
                Direction.UP -> {
                    if (dynamicBody.physics.velocity.y > 0f) return true

                    if (dynamicBody.hasFeetBlock(staticEntity as Block)) {
                        dynamicBody.setY(staticBody.getMaxY())
                        // TODO: a body across a wrap edge on a one-way block that spans both edges gets this friction twice per step (item 109)
                        dynamicBody.physics.frictionOnSelf.x += staticBody.physics.frictionToApply.x
                        return true
                    }

                    return dynamicBody.getY() < staticBody.getMaxY()
                }
                Direction.DOWN -> {
                    if (dynamicBody.physics.velocity.y < 0f) return true

                    if (dynamicBody.hasFeetBlock(staticEntity as Block)) {
                        dynamicBody.setMaxY(staticBody.getY())
                        dynamicBody.physics.frictionOnSelf.x += staticBody.physics.frictionToApply.x
                        return true
                    }

                    return dynamicBody.getMaxY() > staticBody.getY()
                }
                Direction.LEFT -> {
                    if (dynamicBody.physics.velocity.x < 0f) return true

                    val bounds = dynamicBody.getBounds()
                    if (dynamicBody.hasFeetBlock(staticEntity as Block)) {
                        dynamicBody.translate(
                            x = staticBody.getX() - bounds.getMaxX(),
                            y = 0f
                        )
                        dynamicBody.physics.frictionOnSelf.y += staticBody.physics.frictionToApply.y
                        return true
                    }

                    return bounds.getMaxX() > staticBody.getX()
                }
                Direction.RIGHT -> {
                    if (dynamicBody.physics.velocity.x > 0f) return true

                    val bounds = dynamicBody.getBounds()
                    if (dynamicBody.hasFeetBlock(staticEntity as Block)) {
                        dynamicBody.translate(
                            x = staticBody.getMaxX() - bounds.getX(),
                            y = 0f
                        )
                        dynamicBody.physics.frictionOnSelf.y += staticBody.physics.frictionToApply.y
                        return true
                    }

                    return bounds.getX() < staticBody.getMaxX()
                }
            }
        } else if (staticBody.hasBodyLabel(BodyLabel.COLLIDE_UP_ONLY)) {
            if (dynamicBody.getProperty(BodyKeys.PASS_THROUGH_ONE_WAY)?.invoke() == true) return true

            val feetOnGround = dynamicBody.isSensing(BodySense.FEET_ON_GROUND)
            when (directionOf(dynamicEntity)) {
                Direction.UP -> {
                    if (feetOnGround) {
                        dynamicBody.setMaxY(staticBody.getY())
                        dynamicBody.physics.frictionOnSelf.x += staticBody.physics.frictionToApply.x
                        return true
                    }

                    return dynamicBody.getMaxY() > staticBody.getY()
                }
                Direction.DOWN -> {
                    if (feetOnGround) {
                        dynamicBody.setY(staticBody.getMaxY())
                        dynamicBody.physics.frictionOnSelf.x += staticBody.physics.frictionToApply.x
                        return true
                    }

                    return dynamicBody.getY() < staticBody.getMaxY()
                }
                Direction.LEFT -> {
                    val bounds = dynamicBody.getBounds()
                    if (feetOnGround) {
                        dynamicBody.translate(
                            x = staticBody.getMaxX() - bounds.getX(),
                            y = 0f
                        )
                        dynamicBody.physics.frictionOnSelf.y += staticBody.physics.frictionToApply.y
                        return true
                    }

                    return bounds.getX() < staticBody.getMaxX()
                }
                Direction.RIGHT -> {
                    val bounds = dynamicBody.getBounds()
                    if (feetOnGround) {
                        dynamicBody.translate(
                            x = staticBody.getX() - bounds.getMaxX(),
                            y = 0f
                        )
                        dynamicBody.physics.frictionOnSelf.y += staticBody.physics.frictionToApply.y
                        return true
                    }

                    return bounds.getMaxX() > staticBody.getX()
                }
            }
        }

        if (standsOnSlopeBeside(dynamicBody, dynamicEntity, staticBody)) return true

        if (staticEntity is DrillableBlock) return pushOutByStepStart(dynamicBody, staticBody)

        return false
    }

    private fun pushOutByStepStart(dynamicBody: IBody, staticBody: IBody): Boolean {
        if (dynamicBody.getX() >= staticBody.getMaxX() || dynamicBody.getMaxX() <= staticBody.getX() ||
            dynamicBody.getY() >= staticBody.getMaxY() || dynamicBody.getMaxY() <= staticBody.getY()
        ) return false

        dynamicBody.getStepStart(stepStart)
        when {
            stepStart.y >= staticBody.getMaxY() - STEP_START_TOLERANCE &&
                !isSideCovered(dynamicBody, staticBody, BlockSide.TOP) -> {
                dynamicBody.setY(staticBody.getMaxY())
                addFrictionX(dynamicBody, staticBody)
            }
            stepStart.y + dynamicBody.getHeight() <= staticBody.getY() + STEP_START_TOLERANCE &&
                !isSideCovered(dynamicBody, staticBody, BlockSide.BOTTOM) -> {
                dynamicBody.setMaxY(staticBody.getY())
                addFrictionX(dynamicBody, staticBody)
            }
            stepStart.x + dynamicBody.getWidth() <= staticBody.getX() + STEP_START_TOLERANCE &&
                !isSideCovered(dynamicBody, staticBody, BlockSide.LEFT) -> {
                dynamicBody.setMaxX(staticBody.getX())
                addFrictionY(dynamicBody, staticBody)
            }
            stepStart.x >= staticBody.getMaxX() - STEP_START_TOLERANCE &&
                !isSideCovered(dynamicBody, staticBody, BlockSide.RIGHT) -> {
                dynamicBody.setX(staticBody.getMaxX())
                addFrictionY(dynamicBody, staticBody)
            }
            else -> return false
        }
        return true
    }

    /**
     * Runs inside the range query of the world step. A range query here would reset the visit stamps of that query,
     * so this reads one cell with the single-cell query: a cover block spans the whole overlap, so it is in the cell
     * of the overlap's middle. The cell of an overlap end is wrong: an overlap thinner than [COVER_TOLERANCE] that ends
     * on a cell line would read the next cell, and a slow press on a wall to the body's left would hang on a seam.
     */
    private fun isSideCovered(dynamicBody: IBody, staticBody: IBody, side: BlockSide): Boolean {
        val container = worldContainerSupplier()
            ?: throw IllegalStateException("the seam fix needs the world container of the step")
        val horizontal = side == BlockSide.TOP || side == BlockSide.BOTTOM
        coverSpanMin =
            if (horizontal) max(staticBody.getX(), dynamicBody.getX()) else max(staticBody.getY(), dynamicBody.getY())
        coverSpanMax = if (horizontal) min(staticBody.getMaxX(), dynamicBody.getMaxX())
        else min(staticBody.getMaxY(), dynamicBody.getMaxY())
        val alongCell = MathUtils.floor((coverSpanMin + coverSpanMax) / 2f / ConstVals.PPM)
        val acrossCell = MathUtils.floor(
            when (side) {
                BlockSide.TOP -> staticBody.getMaxY() + COVER_TOLERANCE
                BlockSide.BOTTOM -> staticBody.getY() - COVER_TOLERANCE
                BlockSide.LEFT -> staticBody.getX() - COVER_TOLERANCE
                BlockSide.RIGHT -> staticBody.getMaxX() + COVER_TOLERANCE
            } / ConstVals.PPM
        )
        coverDynamicBody = dynamicBody
        coverStaticBody = staticBody
        coverSide = side
        coverFound = false
        if (horizontal) container.forEachBody(alongCell, acrossCell, findCover)
        else container.forEachBody(acrossCell, alongCell, findCover)
        return coverFound
    }

    private fun coversSide(candidate: IBody): Boolean {
        if (candidate === coverStaticBody || candidate === coverDynamicBody) return false
        if (candidate.type != BodyType.STATIC || !candidate.physics.collisionOn) return false
        val touchesSide = when (coverSide) {
            BlockSide.TOP -> abs(candidate.getY() - coverStaticBody.getMaxY()) <= COVER_TOLERANCE
            BlockSide.BOTTOM -> abs(candidate.getMaxY() - coverStaticBody.getY()) <= COVER_TOLERANCE
            BlockSide.LEFT -> abs(candidate.getMaxX() - coverStaticBody.getX()) <= COVER_TOLERANCE
            BlockSide.RIGHT -> abs(candidate.getX() - coverStaticBody.getMaxX()) <= COVER_TOLERANCE
        }
        if (!touchesSide) return false
        val horizontal = coverSide == BlockSide.TOP || coverSide == BlockSide.BOTTOM
        val candidateMin = if (horizontal) candidate.getX() else candidate.getY()
        val candidateMax = if (horizontal) candidate.getMaxX() else candidate.getMaxY()
        if (candidateMin > coverSpanMin + COVER_TOLERANCE || candidateMax < coverSpanMax - COVER_TOLERANCE)
            return false
        return isSolidBlockFor(candidate, coverDynamicBody)
    }

    private fun isSolidBlockFor(blockBody: IBody, dynamicBody: IBody): Boolean {
        val blockEntity = blockBody.getEntity()
        if (blockEntity !is Block) return false
        if (blockBody.hasBodyLabel(BodyLabel.CEILING) || blockBody.hasBodyLabel(BodyLabel.SLOPE) ||
            blockBody.hasBodyLabel(BodyLabel.COLLIDE_DOWN_ONLY) || blockBody.hasBodyLabel(BodyLabel.COLLIDE_UP_ONLY) ||
            blockBody.hasBodyLabel(BodyLabel.PRESS_UP_FALL_THRU)
        ) return false
        val dynamicEntity = dynamicBody.getEntity()
        val blockFilters = blockBody.getBlockFilters()
        if (blockFilters != null) for (index in 0 until blockFilters.size)
            if (blockFilters[index].invoke(dynamicEntity, blockEntity)) return false
        val dynamicFilters = dynamicBody.getBlockFilters()
        if (dynamicFilters != null) for (index in 0 until dynamicFilters.size)
            if (dynamicFilters[index].invoke(blockEntity, dynamicEntity)) return false
        return true
    }

    private fun addFrictionX(dynamicBody: IBody, staticBody: IBody) {
        if (dynamicBody.physics.receiveFrictionX)
            dynamicBody.physics.frictionOnSelf.x += staticBody.physics.frictionToApply.x
    }

    private fun addFrictionY(dynamicBody: IBody, staticBody: IBody) {
        if (dynamicBody.physics.receiveFrictionY)
            dynamicBody.physics.frictionOnSelf.y += staticBody.physics.frictionToApply.y
    }

    private fun directionOf(entity: MegaGameEntity) =
        if (entity is IDirectional) entity.direction else Direction.UP

    private fun bottomCenterX(body: IBody) = body.getX() + body.getWidth() / 2f

    private fun collideWithSlope(dynamicBody: IBody, staticBody: IBody, slope: GroundSlope) {
        val x = bottomCenterX(dynamicBody)
        if (x < staticBody.getX() || x > staticBody.getMaxX()) return
        if (dynamicBody.physics.velocity.y > 0f) return

        val surface = slope.surfaceAt(x)
        if (dynamicBody.getY() < surface) {
            dynamicBody.setY(surface)
            if (dynamicBody.physics.receiveFrictionX)
                dynamicBody.physics.frictionOnSelf.x += staticBody.physics.frictionToApply.x
        }
    }

    private fun standsOnSlopeBeside(dynamicBody: IBody, dynamicEntity: MegaGameEntity, staticBody: IBody): Boolean {
        if (!dynamicBody.hasProperty(ConstKeys.FEET_BLOCKS)) return false
        if (directionOf(dynamicEntity) != Direction.UP) return false

        val x = bottomCenterX(dynamicBody)
        for (block in dynamicBody.getFeetBlocks()) {
            if (block !is GroundSlope) continue

            val slopeBody = block.body
            if (x < slopeBody.getX() || x > slopeBody.getMaxX()) continue
            if (abs(staticBody.getMaxY() - slopeBody.getMaxY()) > SLOPE_EDGE_TOLERANCE) continue

            val touchesHighSide =
                if (block.highOnRight) abs(staticBody.getX() - slopeBody.getMaxX()) <= SLOPE_EDGE_TOLERANCE
                else abs(staticBody.getMaxX() - slopeBody.getX()) <= SLOPE_EDGE_TOLERANCE
            if (touchesHighSide) return true
        }

        return false
    }

    override fun handleCollision(body1: IBody, body2: IBody) =
        trySpecialCollission(body1, body2) || StandardCollisionHandler.handleCollision(body1, body2)
}
