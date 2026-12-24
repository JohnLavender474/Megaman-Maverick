package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.players.IPlayer
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.IBody
import com.maverick.game.engine.world.container.IWorldContainer
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.hazards.WilyMechFist
import com.megaman.maverick.game.players.asPlayer
import com.megaman.maverick.game.world.body.BodyLabel
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.FixtureLabel
import com.megaman.maverick.game.world.body.addBodyLabel
import com.megaman.maverick.game.world.body.addFixtureLabel
import com.megaman.maverick.game.world.body.getBlockFilters
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getCenter
import com.megaman.maverick.game.world.body.getEntity
import com.megaman.maverick.game.world.body.getPosition
import com.megaman.maverick.game.world.body.hasBodyLabel
import com.megaman.maverick.game.world.body.hasFeetBlock
import com.megaman.maverick.game.world.body.isSensing
import com.megaman.maverick.game.world.body.removeBodyLabel
import com.megaman.maverick.game.world.body.removeFixtureLabel
import kotlin.math.abs

/**
 * What a fist's block is: nothing, the one-way top of a stuck side fist ([WilyMechFistTop]), the one-way top of a fist
 * that turns, or the wide body of a free fist or of one stuck in the floor ([WilyMechFistHull]).
 */
enum class WilyMechFistBlockShape { OFF, TOP, TURNING, SOLID }

/**
 * The block of a phase 3 fist, which stops players only: no shot, cube, orb or piece touches it. It follows the fist
 * and keeps, per player, who passes through it.
 *
 * A [WilyMechFistBlockShape.SOLID] fist pushes a player itself ([meet]), before the bodies move. When there is no room
 * where it would put him, he is squeezed, in each move of the fist: it hurts him ([WilyMechFist.crush]) and he passes
 * through it until he is clear of it, so the collision step never gets an overlap that it can not resolve. Meanwhile he
 * is moved out of it on the nearest free side ([moveOut]). A player who is inside a fist that becomes solid passes
 * through it with no damage from the squeeze, and finds his own way out.
 *
 * When the block changes its shape or its size, who stood on it is set on the new top in that step, so that he never
 * drops into a gap.
 *
 * While he passes, this block has no collision and no contact with him (feet, sides, head), whatever the fist does: it
 * sticks, returns, turns or changes its [WilyMechFistBlockShape]. The damager of a red fist still reaches him.
 *
 * A stuck fist hurts nobody.
 *
 * A fist that is not red carries its rider up to the ceiling or the head ([makeRoom]): it slows down there for a moment
 * ([riderRoom]), so that he can jump or walk off, and then it squeezes him. A wall or the side of the head holds him
 * back ([holdBack]), and the fist slides on under him.
 */
class WilyMechFistBlock(private val fist: WilyMechFist, private val services: MegaServices) {

    companion object {
        /**
         * An overlap up to this many game px is a touch, not a squeeze. A passing player is clear of the fist only with
         * a gap of more than this, so that he does not change between the two at the fist's edge.
         */
        private const val SLACK = 1f

        /** Tiles per second. A rider whom his fist carries into a wall no faster than this slides on its top. */
        private const val CARRY_SLIP_SPEED = 7.5f

        /** Tiles per second at which a rider slips off a hand that turns, or off an edge that he is nearly over. */
        private const val SLIP_OFF_SPEED = 10f

        /** Tiles per second at which a squeezed player leaves the fist: at most 0.2 s along the whole top. */
        private const val MOVE_OUT_SPEED = 20f

        /**
         * The world makes several steps per frame, and the fist moves in the first of them only. A move of less than
         * this many game px is the rounding error of the other steps.
         */
        private const val STILL = 0.05f

        /**
         * The fist slows down as the room over a rider's head runs out, in [ROOM_PROBES] steps of [ROOM_PROBE] game px,
         * and waits in the last one. One step is more than a slowed fist rises at once.
         */
        private const val ROOM_PROBE = 4f
        private const val ROOM_PROBES = 4

        /**
         * A fist moves at most this many game px in a step (a slam at 24 tiles per second and 30 frames per second), so
         * another fist's block may be stored that far off.
         */
        private const val QUERY_MARGIN = 26f
    }

    private var block: Block? = null
    private var shape = WilyMechFistBlockShape.OFF
    private val target = GameRectangle()

    /** The solid body of the fist, whatever its [shape] is, in this step and in the last one. */
    private val solid = GameRectangle()
    private val lastSolid = GameRectangle()

    private val passing = ObjectSet<IPlayer>()

    /** The side on which a squeezed player leaves the fist. One who passes and has none finds his own way. */
    private val exits = ObjectMap<IPlayer, Direction>()

    /** True while a player stands on the fist. */
    var ridden = false
        private set

    /** How much room the rising fist has over a rider's head, 0 (it presses him if it goes on) to 1. */
    var riderRoom = 1f
        private set

    private lateinit var queryPlayer: IPlayer
    private val queryArea = GameRectangle()
    private val obstacleBounds = GameRectangle()
    private val riderArea = GameRectangle()
    private val exitArea = GameRectangle()
    private val headBounds = GameRectangle()
    private var querySlack = 0f
    private var queryDownward = false
    private var obstacleFound = false
    private val findObstacle: (IBody, IWorldContainer) -> Boolean = { body, _ ->
        if (isObstacle(body)) obstacleFound = true
        !obstacleFound
    }

    private val contactFilter: (MegaGameEntity) -> Boolean = { entity -> stops(entity) }
    private val collisionFilter: (IGameEntity, IGameEntity) -> Boolean = { entity, _ -> !stops(entity) }

    fun spawn() {
        passing.clear()
        exits.clear()
        fist.solidBounds(solid)
        ridden = false
        riderRoom = 1f
        shape = WilyMechFistBlockShape.OFF
        val block = MegaEntityFactory.fetch(Block::class)!!
        block.spawn(
            props(
                ConstKeys.OWNER pairTo fist,
                ConstKeys.BLOCK_FILTERS pairTo collisionFilter,
                ConstKeys.BLOCK_CONTACT_FILTER pairTo contactFilter,
                ConstKeys.FIXTURE_LABELS pairTo objectSetOf(
                    FixtureLabel.NO_SIDE_CARRY,
                    FixtureLabel.NO_PROJECTILE_COLLISION
                ),
                "${ConstKeys.FEET}_${ConstKeys.SOUND}" pairTo false,
                ConstKeys.CULL_OUT_OF_BOUNDS pairTo false,
                ConstKeys.RESIST_ON pairTo false,
                ConstKeys.BOUNDS pairTo fist.blockBounds(target),
                ConstKeys.ON pairTo false,
                ConstKeys.ACTIVE pairTo false
            )
        )
        this.block = block
    }

    fun destroy() {
        block?.destroy()
        block = null
        passing.clear()
        exits.clear()
    }

    /**
     * Runs in each world cycle, before the bodies move. The block takes the velocity that brings it to the fist in one
     * step, so that `FeetBlockRule` carries a rider by the block's position delta. The end of a pass is read from the
     * fist's body, which is already at its new place and holds the whole block.
     */
    fun step() {
        val block = block ?: return
        val body = block.body
        val newShape = fist.blockShape()
        fist.blockBounds(target)
        lastSolid.set(solid)
        fist.solidBounds(solid)
        val from = body.getBounds()
        val resized = from.getWidth() != target.getWidth() || from.getHeight() != target.getHeight()
        val changesTop = resized && shape == WilyMechFistBlockShape.SOLID && newShape == shape
        val reshaped = newShape != shape || resized
        if (reshaped) reshape(
            block = block,
            newShape = newShape
        )
        // A fist that hits the floor changes its top in the last step of its flight, and still pushes from where it was
        if (!changesTop) body.getBounds(from)
        val step = services.settings.performance.fixedStep
        body.physics.velocity.set(
            (target.getX() - body.getX()) / step,
            (target.getY() - body.getY()) / step
        )
        val fistBounds = fist.body.getBounds()
        ridden = false
        val moves = abs(target.getX() - from.getX()) + abs(target.getY() - from.getY()) > STILL
        if (moves || fist.pace < 1f) riderRoom = 1f
        services.players.forEachLive { player ->
            if (passing.contains(player)) {
                if (overlapDepth(player.body.getBounds(), fistBounds) < -SLACK) stopPassing(player)
                else if (player.body.physics.collisionOn) moveOut(player)
            }
            if (!passing.contains(player) && player.body.physics.collisionOn) {
                val rides = player.body.hasFeetBlock(block)
                if (rides && shape != WilyMechFistBlockShape.OFF) ridden = true
                when (shape) {
                    WilyMechFistBlockShape.SOLID, WilyMechFistBlockShape.TURNING ->
                        if (rides && reshaped) setOnTop(player)
                        else {
                            if (!fist.hurts) makeRoom(
                                player = player,
                                from = from,
                                rides = rides
                            )
                            if (!passing.contains(player)) {
                                if (rides) carry(
                                    player = player,
                                    from = from
                                ) else if (shape == WilyMechFistBlockShape.SOLID) push(
                                    player = player,
                                    from = from
                                )
                            }
                        }

                    WilyMechFistBlockShape.TOP -> catchOnTop(
                        player = player,
                        top = from
                    )

                    WilyMechFistBlockShape.OFF -> {}
                }
            }
        }
    }

    /**
     * The block jumps to its new place and size, so its prior position is set with it: `FeetBlockRule` would carry a
     * rider by the jump.
     */
    private fun reshape(block: Block, newShape: WilyMechFistBlockShape) {
        shape = newShape
        val body = block.body
        body.set(target)
        body.putProperty(ConstKeys.PRIOR, body.getPosition())
        val on = newShape != WilyMechFistBlockShape.OFF
        body.physics.collisionOn = on
        block.blockFixture.setActive(on)
        if (newShape == WilyMechFistBlockShape.TOP || newShape == WilyMechFistBlockShape.TURNING) {
            body.addBodyLabel(BodyLabel.COLLIDE_DOWN_ONLY)
            block.blockFixture.addFixtureLabel(FixtureLabel.NO_SIDE_TOUCHIE)
        } else {
            body.removeBodyLabel(BodyLabel.COLLIDE_DOWN_ONLY)
            block.blockFixture.removeFixtureLabel(FixtureLabel.NO_SIDE_TOUCHIE)
        }
    }

    /**
     * A player in the air, at or after the top of his jump, with his feet in the band under the [top] line and over the
     * block, is set on the top.
     */
    private fun catchOnTop(player: IPlayer, top: GameRectangle) {
        val body = player.body
        val band = WilyMechFistTop.CATCH_DEPTH * ConstVals.GAME_PX_PER_NES_PX
        val feetHalfWidth = ConstVals.PPM / 4f
        val x = body.getCenter().x
        val caught = body.physics.velocity.y <= 0f && !body.isSensing(BodySense.FEET_ON_GROUND) &&
            body.getY() < top.getMaxY() && body.getY() >= top.getMaxY() - band &&
            x >= top.getX() - feetHalfWidth && x <= top.getMaxX() + feetHalfWidth
        if (!caught) return
        body.setY(top.getMaxY())
        body.physics.velocity.y = 0f
    }

    /** The block has jumped to its new place and size, so it carries nobody in this step: a rider is set on its top. */
    private fun setOnTop(player: IPlayer) {
        val rise = target.getMaxY() - player.body.getY()
        val blocked = rise > 0f && isBlocked(
            player = player,
            x = 0f,
            y = rise,
            slack = SLACK
        )
        if (blocked) squeeze(
            player = player,
            upOrDown = true
        ) else player.body.translate(
            x = 0f,
            y = rise
        )
    }

    /**
     * Gives [player], who is over the top of a fist that is not red, a chance to leave as the fist goes up: near the
     * ceiling or the head the fist slows down ([riderRoom]). Who is still there when his body, as high as it is now,
     * has no room left is squeezed. A hand that turns upright tips him off ([WilyMechFist.tipsRiders]).
     */
    private fun makeRoom(player: IPlayer, from: GameRectangle, rides: Boolean) {
        val body = player.body
        val lift = target.getMaxY() - from.getMaxY()
        if (lift <= STILL && fist.pace >= 1f && !fist.tipsRiders) return
        val over = (rides || body.getY() >= from.getMaxY() - SLACK) &&
            body.getX() < from.getMaxX() && body.getMaxX() > from.getX()
        if (!over) return
        riderArea.set(
            body.getX(),
            from.getMaxY(),
            body.getWidth(),
            body.getHeight()
        )
        val room = roomOver(
            player = player,
            lift = maxOf(0f, lift)
        )
        riderRoom = minOf(riderRoom, room)
        if (room >= 1f && !fist.tipsRiders) return
        if (body.getY() <= from.getMaxY() + ROOM_PROBE) slipOff(
            player = player,
            lift = maxOf(0f, lift)
        )
        if (!fits(player = player, x = 0f, y = maxOf(0f, lift))) squeeze(
            player = player,
            upOrDown = true
        )
    }

    /** The room over [riderArea] once the fist has risen by [lift]: 0 to 1, in the steps of [ROOM_PROBES]. */
    private fun roomOver(player: IPlayer, lift: Float): Float {
        if (fits(player = player, x = 0f, y = lift + ROOM_PROBES * ROOM_PROBE)) return 1f
        var probe = 0
        while (probe < ROOM_PROBES && fits(player = player, x = 0f, y = lift + probe * ROOM_PROBE)) probe++
        return maxOf(0, probe - 1) / ROOM_PROBES.toFloat()
    }

    /**
     * Moves a rider one step along the top, to the nearer side where he gets free; his own run does not hold him. A
     * hand that turns slips off everybody; else only one slips who is at least half over the edge of the top, or half
     * out from under the head.
     */
    private fun slipOff(player: IPlayer, lift: Float) {
        val left = slipDistance(
            player = player,
            direction = -1f,
            lift = lift
        )
        val right = slipDistance(
            player = player,
            direction = 1f,
            lift = lift
        )
        val distance = minOf(left, right)
        val nearlyFree = distance <= riderArea.getWidth() / 2f + SLACK
        if (distance == Float.MAX_VALUE || (!fist.tipsRiders && !nearlyFree)) return
        val direction = if (left < right) -1f else 1f
        val step = SLIP_OFF_SPEED * ConstVals.PPM * services.settings.performance.fixedStep
        val x = direction * minOf(distance, step)
        player.body.translate(
            x = x,
            y = 0f
        )
        riderArea.translate(x, 0f)
        if (player.body.physics.velocity.x * direction < 0f) player.body.physics.velocity.x = 0f
    }

    /**
     * How far a rider slips to one side until he is off the top, or no more under the part of the head that is over
     * him; [Float.MAX_VALUE] when a wall or the head is in the way there.
     */
    private fun slipDistance(player: IPlayer, direction: Float, lift: Float): Float {
        val offTop = SLACK + if (direction < 0f) riderArea.getMaxX() - target.getX()
        else target.getMaxX() - riderArea.getX()
        val clearOfHead = clearOfHeadDistance(
            direction = direction,
            lift = lift
        )
        val fitsClearOfHead = clearOfHead > 0f && clearOfHead < offTop && !fist.tipsRiders && fits(
            player = player,
            x = direction * clearOfHead,
            y = lift + ROOM_PROBES * ROOM_PROBE
        )
        if (fitsClearOfHead) return clearOfHead
        return if (fits(player = player, x = direction * offTop, y = 0f)) offTop else Float.MAX_VALUE
    }

    private fun clearOfHeadDistance(direction: Float, lift: Float): Float {
        var distance = 0f
        queryArea.set(riderArea).translate(0f, lift + ROOM_PROBES * ROOM_PROBE)
        for (i in 0 until WilyMechFistMotion.DOCKED_HEAD.size) {
            fist.roomBox(
                box = WilyMechFistMotion.DOCKED_HEAD[i],
                out = headBounds
            )
            if (overlapDepth(queryArea, headBounds) <= 0f) continue
            val clear = if (direction < 0f) queryArea.getMaxX() - headBounds.getX()
            else headBounds.getMaxX() - queryArea.getX()
            distance = maxOf(distance, clear + SLACK)
        }
        return distance
    }

    /** True when [riderArea], moved by ([x], [y]), is clear of the blocks and of the docked head. */
    private fun fits(player: IPlayer, x: Float, y: Float) = !meetsHead(
        area = riderArea,
        x = x,
        y = y,
        ahead = 0f
    ) && !isAreaBlocked(
        player = player,
        area = riderArea,
        x = x,
        y = y,
        slack = SLACK
    )

    /**
     * True when [area], moved by ([x], [y]), is in the docked head. With [ahead] not 0, only a part of the head whose
     * center lies in that direction counts.
     */
    private fun meetsHead(area: GameRectangle, x: Float, y: Float, ahead: Float): Boolean {
        queryArea.set(area).translate(x, y)
        for (i in 0 until WilyMechFistMotion.DOCKED_HEAD.size) {
            fist.roomBox(
                box = WilyMechFistMotion.DOCKED_HEAD[i],
                out = headBounds
            )
            val offset = headBounds.getX() + headBounds.getMaxX() - area.getX() - area.getMaxX()
            if (overlapDepth(queryArea, headBounds) > 0f && offset * ahead >= 0f) return true
        }
        return false
    }

    /**
     * `FeetBlockRule` moves the rider with the block. A red fist squeezes one whom it carries into the ceiling, or fast
     * into a wall; any other fist slides on under him there.
     */
    private fun carry(player: IPlayer, from: GameRectangle) {
        if (fist.hurts) {
            val upBlocked = carryUpIsBlocked(
                player = player,
                from = from
            )
            if (upBlocked || carryAsideIsBlocked(player = player, from = from)) squeeze(
                player = player,
                upOrDown = upBlocked
            )
        } else holdBack(
            player = player,
            x = target.getX() - from.getX()
        )
    }

    /** A rider whom the fist carries by [x] into a wall or the side of the head stays where he is. */
    private fun holdBack(player: IPlayer, x: Float) {
        if (x == 0f) return
        val slip = CARRY_SLIP_SPEED * ConstVals.PPM * services.settings.performance.fixedStep
        val held = meetsHead(
            area = player.body.getBounds(),
            x = x,
            y = 0f,
            ahead = x
        ) || (abs(x) > slip && isBlocked(
            player = player,
            x = x,
            y = 0f,
            slack = slip
        ))
        // The contact of his feet moves him by x in this step
        if (held) player.body.translate(
            x = -x,
            y = 0f
        )
    }

    /**
     * The solid fist goes from [from] to [target] in this step, and pushes a player in its way, who does not ride it,
     * out on the side where he was. A player who is already inside it, for example one who stands up from a crouch
     * under it, passes.
     */
    private fun push(player: IPlayer, from: GameRectangle) {
        val bounds = player.body.getBounds()
        if (overlapDepth(bounds, target) <= 0f) return
        val beside = bounds.getMaxX() <= from.getX() + SLACK || bounds.getX() >= from.getMaxX() - SLACK
        val overOrUnder = bounds.getMaxY() <= from.getY() + SLACK || bounds.getY() >= from.getMaxY() - SLACK
        if (!beside && !overOrUnder) {
            passing.add(player)
            return
        }
        val pushesRight = bounds.getX() + bounds.getMaxX() > target.getX() + target.getMaxX()
        val pushesUp = bounds.getY() + bounds.getMaxY() > target.getY() + target.getMaxY()
        val pushX = if (pushesRight) target.getMaxX() - bounds.getX() else target.getX() - bounds.getMaxX()
        val pushY = if (pushesUp) target.getMaxY() - bounds.getY() else target.getY() - bounds.getMaxY()
        val pushesSideways = beside && (!overOrUnder || abs(pushX) <= abs(pushY))
        val x = if (pushesSideways) pushX else 0f
        val y = if (pushesSideways) 0f else pushY
        if (isBlocked(player = player, x = x, y = y, slack = SLACK)) squeeze(
            player = player,
            upOrDown = !pushesSideways
        ) else player.body.translate(
            x = x,
            y = y
        )
    }

    /** True when the red fist carries its rider into the ceiling. */
    private fun carryUpIsBlocked(player: IPlayer, from: GameRectangle): Boolean {
        val y = target.getY() - from.getY()
        return y > 0f && isBlocked(player = player, x = 0f, y = y, slack = SLACK)
    }

    /** True when the red fist carries its rider fast into a wall. */
    private fun carryAsideIsBlocked(player: IPlayer, from: GameRectangle): Boolean {
        val x = target.getX() - from.getX()
        val slip = CARRY_SLIP_SPEED * ConstVals.PPM * services.settings.performance.fixedStep
        return abs(x) > slip && isBlocked(player = player, x = x, y = 0f, slack = slip)
    }

    /**
     * The fist presses [player] against something: under the fist or on its top ([upOrDown]), or at its side. He passes
     * from now on, so one squeeze hurts him once. An invulnerable player leaves the fist in the same way.
     */
    private fun squeeze(player: IPlayer, upOrDown: Boolean) {
        passing.add(player)
        chooseExit(
            player = player,
            upOrDown = upOrDown
        )
        fist.crush(player)
    }

    private fun stopPassing(player: IPlayer) {
        passing.remove(player)
        exits.remove(player)
    }

    /**
     * Who is pressed on the top or under the fist leaves it to the nearer side, or to the other one when that is not
     * free. Who is pressed at a side leaves it over the top or under the bottom, but only the nearer way: the other one
     * leads through the whole fist. With no free way he has no exit and falls or walks out of the fist.
     */
    private fun chooseExit(player: IPlayer, upOrDown: Boolean) {
        val one = if (upOrDown) Direction.LEFT else Direction.DOWN
        val other = if (upOrDown) Direction.RIGHT else Direction.UP
        val oneIsNearer = exitDistance(player, one) <= exitDistance(player, other)
        val nearer = if (oneIsNearer) one else other
        val farther = if (oneIsNearer) other else one
        when {
            exitIsFree(player, nearer) -> exits.put(player, nearer)
            upOrDown && exitIsFree(player, farther) -> exits.put(player, farther)
            else -> exits.remove(player)
        }
    }

    /** Moves a squeezed player one step to his exit, faster than the fist follows; there it is solid to him again. */
    private fun moveOut(player: IPlayer) {
        val planned = exits.get(player) ?: return
        if (!exitIsFree(player, planned)) chooseExit(
            player = player,
            upOrDown = planned.isHorizontal()
        )
        val exit = exits.get(player) ?: return
        val fistMove = when (exit) {
            Direction.LEFT -> lastSolid.getX() - solid.getX()
            Direction.RIGHT -> solid.getMaxX() - lastSolid.getMaxX()
            Direction.UP -> solid.getMaxY() - lastSolid.getMaxY()
            Direction.DOWN -> lastSolid.getY() - solid.getY()
        }
        val step = MOVE_OUT_SPEED * ConstVals.PPM * services.settings.performance.fixedStep + maxOf(0f, fistMove)
        val distance = exitDistance(player, exit)
        val move = minOf(step, distance)
        player.body.translate(
            x = when (exit) {
                Direction.LEFT -> -move
                Direction.RIGHT -> move
                else -> 0f
            },
            y = when (exit) {
                Direction.DOWN -> -move
                Direction.UP -> move
                else -> 0f
            }
        )
        player.body.physics.velocity.setZero()
        if (distance <= step) stopPassing(player)
    }

    /** How far [player] is from being clear of the fist's solid body on the side [exit]. */
    private fun exitDistance(player: IPlayer, exit: Direction): Float {
        val bounds = player.body.getBounds()
        val distance = when (exit) {
            Direction.LEFT -> bounds.getMaxX() - solid.getX()
            Direction.RIGHT -> solid.getMaxX() - bounds.getX()
            Direction.UP -> solid.getMaxY() - bounds.getY()
            Direction.DOWN -> bounds.getMaxY() - solid.getY()
        }
        return maxOf(0f, distance + SLACK)
    }

    /** True when the whole way of [player] to the side [exit] is clear of the blocks and of the docked head. */
    private fun exitIsFree(player: IPlayer, exit: Direction): Boolean {
        val distance = exitDistance(player, exit)
        val bounds = player.body.getBounds()
        exitArea.set(
            bounds.getX() - if (exit == Direction.LEFT) distance else 0f,
            bounds.getY() - if (exit == Direction.DOWN) distance else 0f,
            bounds.getWidth() + if (exit.isHorizontal()) distance else 0f,
            bounds.getHeight() + if (exit.isHorizontal()) 0f else distance
        )
        return !meetsHead(
            area = exitArea,
            x = 0f,
            y = 0f,
            ahead = 0f
        ) && !isAreaBlocked(
            player = player,
            area = exitArea,
            x = 0f,
            y = 0f,
            slack = SLACK
        )
    }

    /** True when [player], moved by ([x], [y]), is more than [slack] inside a block other than this one. */
    private fun isBlocked(player: IPlayer, x: Float, y: Float, slack: Float) = isAreaBlocked(
        player = player,
        area = player.body.getBounds(),
        x = x,
        y = y,
        slack = slack
    )

    private fun isAreaBlocked(player: IPlayer, area: GameRectangle, x: Float, y: Float, slack: Float): Boolean {
        val container = services.levelState.worldContainer
            ?: throw IllegalStateException("No world container: the level screen sets it at level start")
        queryPlayer = player
        queryArea.set(area).translate(x, y)
        querySlack = slack
        queryDownward = y < 0f
        obstacleFound = false
        val ppm = ConstVals.PPM
        container.forEachBody(
            minX = MathUtils.floor((queryArea.getX() - QUERY_MARGIN) / ppm),
            minY = MathUtils.floor((queryArea.getY() - QUERY_MARGIN) / ppm),
            maxX = MathUtils.floor((queryArea.getMaxX() + QUERY_MARGIN) / ppm),
            maxY = MathUtils.floor((queryArea.getMaxY() + QUERY_MARGIN) / ppm),
            action = findObstacle
        )
        return obstacleFound
    }

    /** The container is from the last cycle: a block in it can be destroyed, and another fist's block moves on. */
    private fun isObstacle(body: IBody): Boolean {
        if (body.type != BodyType.STATIC || !body.physics.collisionOn) return false
        val entity = body.getEntity()
        if (entity === block || !entity.existenceState.liveNow) return false
        if (body.hasBodyLabel(BodyLabel.SLOPE) || body.hasBodyLabel(BodyLabel.CEILING) ||
            body.hasBodyLabel(BodyLabel.COLLIDE_UP_ONLY)
        ) return false
        val otherFist = entity.getProperty(ConstKeys.OWNER) as? WilyMechFist
        if (otherFist?.blockShape() == WilyMechFistBlockShape.OFF) return false
        if (otherFist != null) otherFist.blockBounds(obstacleBounds) else body.getBounds(obstacleBounds)
        if (body.hasBodyLabel(BodyLabel.COLLIDE_DOWN_ONLY) &&
            (!queryDownward || queryPlayer.body.getY() < obstacleBounds.getMaxY() - SLACK)
        ) return false
        val filters = body.getBlockFilters()
        if (filters != null) for (i in 0 until filters.size) if (filters[i].invoke(queryPlayer, entity)) return false
        return overlapDepth(queryArea, obstacleBounds) > querySlack
    }

    private fun stops(entity: IGameEntity): Boolean {
        val player = entity.asPlayer ?: return false
        return !passing.contains(player)
    }

    /** How deep the two are in each other, on the axis with the smaller overlap; negative when they are apart. */
    private fun overlapDepth(a: GameRectangle, b: GameRectangle) = minOf(
        minOf(a.getMaxX(), b.getMaxX()) - maxOf(a.getX(), b.getX()),
        minOf(a.getMaxY(), b.getMaxY()) - maxOf(a.getY(), b.getY())
    )
}
