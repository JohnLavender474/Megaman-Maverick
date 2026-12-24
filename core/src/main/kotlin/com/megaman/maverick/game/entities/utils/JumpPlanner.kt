package com.megaman.maverick.game.entities.utils

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.utils.OwnedArray
import kotlin.math.abs

class JumpPlan {
    val worldVelocity = Vector2()
    var facing = Facing.RIGHT
}

class WallKickDef(
    val speedAway: Float,
    val speedUp: Float,
    val clingDuration: Float,
    val clingFallSpeed: Float
)

class JumpPlanner(
    private val owner: IBodyEntity,
    private val probe: GroundProbe,
    private val gravity: Float,
    private val maxSpeedForward: Float,
    private val maxSpeedUp: Float,
    private val maxFlightTime: Float,
    private val fixedStep: () -> Float,
    private val wallKick: WallKickDef? = null
) {

    companion object {
        private const val EDGE_TOLERANCE = 0.01f
        private const val FLOOR_TOLERANCE = 0.1f
        private const val WALL_REACH = 0.05f
        private const val FEET_REACH = 0.05f
        private const val SAME_CONTACT_TOLERANCE = 0.05f
        private const val MIN_CLIMB_PER_KICK = 0.25f
        private const val MAX_CLIMB_TIME = 10f
        private const val NO_CLIMB = Float.POSITIVE_INFINITY
    }

    private class WallContact {
        var x = 0f
        var y = 0f
        var side = Facing.RIGHT
        var flightTime = 0f
        var takeOffX = 0f
        var takeOffY = 0f
        var found = false

        fun isAt(other: WallContact): Boolean {
            val tolerance = SAME_CONTACT_TOLERANCE * ConstVals.PPM
            return side == other.side && abs(x - other.x) <= tolerance && abs(y - other.y) <= tolerance
        }
    }

    private val ppm = ConstVals.PPM.toFloat()
    private val bodyBounds = GameRectangle()
    private val arc = GameRectangle()
    private val localArea = GameRectangle()
    private val worldArea = GameRectangle()
    private val worldLanding = GameRectangle()
    private val takeOffContacts = OwnedArray { WallContact() }
    private val climbContact = WallContact()
    private var goalTime = 0f

    fun plan(
        facing: Facing,
        direction: Direction,
        candidates: Array<Vector2>,
        goal: (landing: GameRectangle) -> Boolean,
        out: JumpPlan
    ): Boolean {
        for (i in 0 until candidates.size) {
            val candidate = candidates[i]
            val localX = facing.value * candidate.x * ppm
            val localY = candidate.y * ppm
            startAtOwner(direction)
            if (!flies(direction, localX, localY, goal)) continue
            out.facing = facing
            GravityFrame.velocityToWorld(direction, localX, localY, out.worldVelocity)
            return true
        }
        return false
    }

    /**
     * [minLandingY] is the lowest local y that [goal] accepts: an arc that falls below it with no wall face left to
     * find stops early. The arc may start away from [facing]: read [JumpPlan.facing].
     *
     * An arc that touches [touchTarget] (in the frame of [GravityFrame]) also reaches its goal, with no check of the
     * fall after the touch.
     */
    fun planWithKicks(
        facing: Facing,
        direction: Direction,
        candidates: Array<Vector2>,
        minLandingY: Float,
        goal: (landing: GameRectangle) -> Boolean,
        out: JumpPlan,
        touchTarget: GameRectangle? = null
    ): Boolean {
        takeOffContacts.clear()
        val reachesGoalDirectly = fliesFromTakeOff(
            facing = facing,
            direction = direction,
            candidates = candidates,
            minLandingY = minLandingY,
            goal = goal,
            out = out,
            touchTarget = touchTarget
        ) || fliesFromTakeOff(
            facing = facing.opposite(),
            direction = direction,
            candidates = candidates,
            minLandingY = minLandingY,
            goal = goal,
            out = out,
            touchTarget = touchTarget
        )
        if (reachesGoalDirectly) return true

        var quickest = NO_CLIMB
        for (i in 0 until takeOffContacts.size) {
            val contact = takeOffContacts[i]
            if (isRepeated(i)) continue
            val time = climbTime(
                direction = direction,
                start = contact,
                minLandingY = minLandingY,
                goal = goal,
                touchTarget = touchTarget
            )
            if (time >= quickest) continue
            quickest = time
            out.facing = if (contact.takeOffX > 0f) Facing.RIGHT else Facing.LEFT
            GravityFrame.velocityToWorld(
                direction = direction,
                localX = contact.takeOffX,
                localY = contact.takeOffY,
                out = out.worldVelocity
            )
        }
        return quickest < NO_CLIMB
    }

    /** Also false when the arc at ([localVelocityX], [localVelocityY]) reaches its goal without a kick. */
    fun planKick(
        side: Facing,
        direction: Direction,
        localVelocityX: Float,
        localVelocityY: Float,
        minLandingY: Float,
        goal: (landing: GameRectangle) -> Boolean,
        out: JumpPlan,
        touchTarget: GameRectangle? = null
    ): Boolean {
        val kick = wallKick!!
        startAtOwner(direction)
        val face = findClingFace(
            direction = direction,
            side = side
        )
        if (face == GroundProbe.NO_WALL) return false
        climbContact.x = if (side == Facing.RIGHT) face - arc.getWidth() else face
        climbContact.y = arc.getY()
        climbContact.side = side
        climbContact.flightTime = 0f
        val reachesGoalWithoutKick = flies(
            direction = direction,
            startX = localVelocityX,
            startY = localVelocityY,
            goal = goal,
            minLandingY = minLandingY,
            touchTarget = touchTarget
        )
        if (reachesGoalWithoutKick) return false
        val time = climbTime(
            direction = direction,
            start = climbContact,
            minLandingY = minLandingY,
            goal = goal,
            touchTarget = touchTarget
        )
        if (time == NO_CLIMB) return false
        out.facing = side.opposite()
        GravityFrame.velocityToWorld(
            direction = direction,
            localX = out.facing.value * kick.speedAway * ppm,
            localY = kick.speedUp * ppm,
            out = out.worldVelocity
        )
        return true
    }

    fun canCling(side: Facing, direction: Direction): Boolean {
        startAtOwner(direction)
        val face = findClingFace(
            direction = direction,
            side = side
        )
        return face != GroundProbe.NO_WALL
    }

    private fun fliesFromTakeOff(
        facing: Facing,
        direction: Direction,
        candidates: Array<Vector2>,
        minLandingY: Float,
        goal: (GameRectangle) -> Boolean,
        out: JumpPlan,
        touchTarget: GameRectangle?
    ): Boolean {
        for (i in 0 until candidates.size) {
            val contact = takeOffContacts.add()
            contact.takeOffX = facing.value * candidates[i].x * ppm
            contact.takeOffY = candidates[i].y * ppm
            startAtOwner(direction)
            val reachesGoal = flies(
                direction = direction,
                startX = contact.takeOffX,
                startY = contact.takeOffY,
                goal = goal,
                minLandingY = minLandingY,
                contact = contact,
                touchTarget = touchTarget
            )
            if (!reachesGoal) continue
            out.facing = facing
            GravityFrame.velocityToWorld(
                direction = direction,
                localX = contact.takeOffX,
                localY = contact.takeOffY,
                out = out.worldVelocity
            )
            return true
        }
        return false
    }

    private fun isRepeated(index: Int): Boolean {
        val contact = takeOffContacts[index]
        if (!contact.found) return true
        for (i in 0 until index) {
            val earlier = takeOffContacts[i]
            if (earlier.found && contact.isAt(earlier)) return true
        }
        return false
    }

    private fun climbTime(
        direction: Direction,
        start: WallContact,
        minLandingY: Float,
        goal: (GameRectangle) -> Boolean,
        touchTarget: GameRectangle?
    ): Float {
        val kick = wallKick!!
        val slide = kick.clingFallSpeed * kick.clingDuration * ppm
        var time = start.flightTime
        var clingX = start.x
        var clingY = start.y
        var side = start.side
        while (time < MAX_CLIMB_TIME) {
            arc.setX(clingX)
            arc.setY(clingY - slide)
            val slidesOntoGround = slidesOntoGround(
                direction = direction,
                slide = slide
            )
            if (slidesOntoGround || hitsSolidOrDeath(direction)) return NO_CLIMB
            val face = findClingFace(
                direction = direction,
                side = side
            )
            if (face == GroundProbe.NO_WALL) return NO_CLIMB
            time += kick.clingDuration

            val kickX = -side.value * kick.speedAway * ppm
            val reachesGoal = flies(
                direction = direction,
                startX = kickX,
                startY = kick.speedUp * ppm,
                goal = goal,
                minLandingY = minLandingY,
                contact = climbContact,
                stopAtContact = true,
                touchTarget = touchTarget
            )
            if (reachesGoal) return time + goalTime
            if (!climbContact.found || climbContact.y < clingY + MIN_CLIMB_PER_KICK * ppm) return NO_CLIMB
            time += climbContact.flightTime
            clingX = climbContact.x
            clingY = climbContact.y
            side = climbContact.side
        }
        return NO_CLIMB
    }

    private fun slidesOntoGround(direction: Direction, slide: Float): Boolean {
        val tolerance = EDGE_TOLERANCE * ppm
        localArea.set(
            x = arc.getX() + tolerance,
            y = arc.getY() - FEET_REACH * ppm,
            width = arc.getWidth() - 2f * tolerance,
            height = slide + FEET_REACH * ppm
        )
        return probe.overlapsGround(
            GravityFrame.toWorld(
                direction = direction,
                local = localArea,
                out = worldArea
            )
        )
    }

    private fun startAtOwner(direction: Direction) {
        GravityFrame.toLocal(
            direction = direction,
            world = owner.body.getBounds(bodyBounds),
            out = arc
        )
    }

    /**
     * A step that hits a solid keeps only its vertical part, as `MegaCollisionHandler` slides the body along a wall
     * face with its sideways velocity kept; the arc fails only when that still hits a solid, or when it touches DEATH.
     * The arc starts at the place of [arc]. [contact] gets the first wall face that it could cling to while it falls.
     */
    private fun flies(
        direction: Direction,
        startX: Float,
        startY: Float,
        goal: (GameRectangle) -> Boolean,
        minLandingY: Float = Float.NEGATIVE_INFINITY,
        contact: WallContact? = null,
        stopAtContact: Boolean = false,
        touchTarget: GameRectangle? = null
    ): Boolean {
        contact?.found = false
        val tolerance = EDGE_TOLERANCE * ppm
        val step = fixedStep()
        val pull = gravity * ppm
        val clampX = maxSpeedForward * ppm
        val clampY = maxSpeedUp * ppm
        var velocityX = startX
        var velocityY = startY
        var time = 0f
        while (time < maxFlightTime) {
            val seeksWall = contact != null && !contact.found
            if (velocityY <= 0f && !seeksWall && arc.getY() + tolerance < minLandingY) return false
            velocityY = (velocityY - pull * step).coerceIn(-clampY, clampY)
            velocityX = velocityX.coerceIn(-clampX, clampX)
            val oldFoot = arc.getY()
            val stepX = velocityX * step
            arc.translate(stepX, velocityY * step)
            time += step

            if (velocityY <= 0f) {
                localArea.set(
                    x = arc.getX() + tolerance,
                    y = arc.getY(),
                    width = arc.getWidth() - 2f * tolerance,
                    height = oldFoot - arc.getY() + tolerance
                )
                val surface = probe.findGroundSurface(GravityFrame.toWorld(direction, localArea, worldArea), direction)
                if (surface != GroundProbe.NO_GROUND) {
                    arc.setY(surface)
                    if (touchesBlockingSolid(direction)) arc.translate(-stepX, 0f)
                    goalTime = time
                    return lands(direction, goal)
                }
            }

            if (touchesDeath(direction)) return false
            val hitsWall = touchesBlockingSolid(direction)
            if (hitsWall) {
                arc.translate(-stepX, 0f)
                if (hitsSolidOrDeath(direction)) return false
            }
            if (touchTarget != null && arc.overlaps(touchTarget)) {
                goalTime = time
                return true
            }
            if (!hitsWall || !seeksWall || velocityY > 0f) continue
            recordClingFace(
                direction = direction,
                side = if (stepX > 0f) Facing.RIGHT else Facing.LEFT,
                time = time,
                contact = contact
            )
            if (stopAtContact && contact.found) return false
        }
        return false
    }

    private fun recordClingFace(direction: Direction, side: Facing, time: Float, contact: WallContact) {
        val face = findClingFace(
            direction = direction,
            side = side
        )
        if (face == GroundProbe.NO_WALL) return
        contact.found = true
        contact.x = if (side == Facing.RIGHT) face - arc.getWidth() else face
        contact.y = arc.getY()
        contact.side = side
        contact.flightTime = time
    }

    private fun findClingFace(direction: Direction, side: Facing): Float {
        val tolerance = EDGE_TOLERANCE * ppm
        val reach = WALL_REACH * ppm + maxSpeedForward * ppm * fixedStep()
        val stripX = if (side == Facing.RIGHT) arc.getMaxX() - tolerance else arc.getX() - reach
        localArea.set(
            x = stripX,
            y = arc.getY() + tolerance,
            width = reach + tolerance,
            height = arc.getHeight() - 2f * tolerance
        )
        GravityFrame.toWorld(
            direction = direction,
            local = localArea,
            out = worldArea
        )
        return probe.findClingFace(
            area = worldArea,
            direction = direction,
            side = side
        )
    }

    private fun lands(direction: Direction, goal: (GameRectangle) -> Boolean): Boolean {
        if (hitsSolidOrDeath(direction)) return false
        val tolerance = EDGE_TOLERANCE * ppm
        val floorTolerance = FLOOR_TOLERANCE * ppm
        localArea.set(arc.getX() + tolerance, arc.getY() - floorTolerance, arc.getWidth() - 2f * tolerance, floorTolerance)
        if (probe.overlapsDeath(GravityFrame.toWorld(direction, localArea, worldArea))) return false
        return goal(GravityFrame.toWorld(direction, arc, worldLanding))
    }

    private fun hitsSolidOrDeath(direction: Direction) = touchesBlockingSolid(direction) || touchesDeath(direction)

    private fun touchesBlockingSolid(direction: Direction) = probe.overlapsBlockingSolid(insetArc(direction))

    private fun touchesDeath(direction: Direction) = probe.overlapsDeath(insetArc(direction))

    private fun insetArc(direction: Direction): GameRectangle {
        val tolerance = EDGE_TOLERANCE * ppm
        localArea.set(
            arc.getX() + tolerance, arc.getY() + tolerance,
            arc.getWidth() - 2f * tolerance, arc.getHeight() - 2f * tolerance
        )
        return GravityFrame.toWorld(direction, localArea, worldArea)
    }
}
