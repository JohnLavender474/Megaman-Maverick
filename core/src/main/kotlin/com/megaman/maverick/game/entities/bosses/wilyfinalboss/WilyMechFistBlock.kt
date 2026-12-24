package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.utils.ObjectSet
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
 * What a fist's block is: nothing, the one-way top of a stuck side fist ([WilyMechFistTop]), or the wide body of a
 * free fist or of one stuck in the floor ([WilyMechFistHull]).
 */
enum class WilyMechFistBlockShape { OFF, TOP, SOLID }

/**
 * The block of a phase 3 fist, which stops players only: no shot, cube, orb or piece touches it. It follows the fist
 * and keeps, per player, who passes through it.
 *
 * A [WilyMechFistBlockShape.SOLID] fist pushes a player itself ([meet]), before the bodies move. When there is no room
 * where it would put him, he is squeezed: the fist hurts him ([WilyMechFist.crush]) and he passes through it until he
 * is clear of it, so the collision step never gets an overlap that it can not resolve. A player who is inside a fist
 * that becomes solid passes through it in the same way, with no damage from the squeeze.
 *
 * A fist that sticks in the floor stays solid and gets a higher top in that step: who stood on it is set on the new top.
 *
 * While he passes, this block has no collision and no contact with him (feet, sides, head), whatever the fist does: it
 * sticks, returns, turns or changes its [WilyMechFistBlockShape]. The damager of a red fist still reaches him.
 *
 * A stuck fist hurts nobody. Who is squeezed against one that is stuck in the floor by a fist on its way home is not hurt
 * either ([squeeze]).
 *
 * A fist that moves away, lines up, rises for a slam or comes home from a wall or the ground carries nobody
 * ([WilyMechFist.carriesNobody]), as its way leads to the ceiling, a wall or the head: who stands on it as it starts, or
 * comes down on it on its way, passes through it with no damage.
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

        /**
         * A fist moves at most this many game px in a step (a slam at 24 tiles per second and 30 frames per second), so
         * another fist's block may be stored that far off.
         */
        private const val QUERY_MARGIN = 26f
    }

    private var block: Block? = null
    private var shape = WilyMechFistBlockShape.OFF
    private val target = GameRectangle()

    private val passing = ObjectSet<IPlayer>()

    private lateinit var queryPlayer: IPlayer
    private val queryArea = GameRectangle()
    private val obstacleBounds = GameRectangle()
    private var querySlack = 0f
    private var queryDownward = false
    private var obstacleFound = false

    /** The obstacle that was found is the other fist, stuck in the floor. */
    private var obstacleIsStuckFist = false
    private val findObstacle: (IBody, IWorldContainer) -> Boolean = { body, _ ->
        if (isObstacle(body)) obstacleFound = true
        !obstacleFound
    }

    private val contactFilter: (MegaGameEntity) -> Boolean = { entity -> stops(entity) }
    private val collisionFilter: (IGameEntity, IGameEntity) -> Boolean = { entity, _ -> !stops(entity) }

    fun spawn() {
        passing.clear()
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
        val from = body.getBounds()
        val resized = from.getWidth() != target.getWidth() || from.getHeight() != target.getHeight()
        val changesTop = resized && shape == WilyMechFistBlockShape.SOLID && newShape == shape
        if (newShape != shape || resized) reshape(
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
        services.players.forEachLive { player ->
            val bounds = player.body.getBounds()
            if (passing.contains(player) && overlapDepth(bounds, fistBounds) < -SLACK) passing.remove(player)
            if (fist.carriesNobody && bounds.getY() >= from.getMaxY() - SLACK) passing.add(player)
            if (!passing.contains(player) && player.body.physics.collisionOn) when (shape) {
                WilyMechFistBlockShape.SOLID -> meet(
                    player = player,
                    from = from,
                    changesTop = changesTop
                )

                WilyMechFistBlockShape.TOP -> catchOnTop(
                    player = player,
                    top = from
                )

                WilyMechFistBlockShape.OFF -> {}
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
        if (newShape == WilyMechFistBlockShape.TOP) {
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

    /**
     * The solid fist goes from [from] to [target] in this step. It carries a rider (`FeetBlockRule` moves him), and
     * pushes any other player in its way out on the side where he was. A player who is already inside it, for example
     * one who stands up from a crouch under it, passes. The block of a fist that [changesTop] has jumped
     * to its place, so it carries nobody there: a rider is set on the new top.
     */
    private fun meet(player: IPlayer, from: GameRectangle, changesTop: Boolean) {
        val bounds = player.body.getBounds()
        if (player.body.hasFeetBlock(block!!)) {
            if (changesTop) {
                val rise = target.getMaxY() - bounds.getY()
                if (isBlocked(player = player, x = 0f, y = rise, slack = SLACK)) squeeze(player)
                else player.body.translate(
                    x = 0f,
                    y = rise
                )
                return
            }
            if (carryIsBlocked(player, from)) squeeze(player)
            return
        }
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
        if (isBlocked(player = player, x = x, y = y, slack = SLACK)) squeeze(player)
        else player.body.translate(
            x = x,
            y = y
        )
    }

    /** True when the fist carries its rider into the ceiling, or fast into a wall. */
    private fun carryIsBlocked(player: IPlayer, from: GameRectangle): Boolean {
        val x = target.getX() - from.getX()
        val y = target.getY() - from.getY()
        if (y > 0f && isBlocked(player = player, x = 0f, y = y, slack = SLACK)) return true
        val slip = CARRY_SLIP_SPEED * ConstVals.PPM * services.settings.performance.fixedStep
        return abs(x) > slip && isBlocked(player = player, x = x, y = 0f, slack = slip)
    }

    /**
     * The fist of a punch comes home over the slam fist that is still stuck in the floor: it presses who stands on that
     * one or beside it, and he passes unhurt.
     */
    private fun squeeze(player: IPlayer) {
        passing.add(player)
        if (fist.hurts || !obstacleIsStuckFist) fist.crush(player)
    }

    /** True when [player], moved by ([x], [y]), is more than [slack] inside a block other than this one. */
    private fun isBlocked(player: IPlayer, x: Float, y: Float, slack: Float): Boolean {
        val container = services.levelState.worldContainer
            ?: throw IllegalStateException("No world container: the level screen sets it at level start")
        queryPlayer = player
        queryArea.set(player.body.getBounds()).translate(x, y)
        querySlack = slack
        queryDownward = y < 0f
        obstacleFound = false
        obstacleIsStuckFist = false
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
        if (overlapDepth(queryArea, obstacleBounds) <= querySlack) return false
        obstacleIsStuckFist = otherFist != null && otherFist.stuckInFloor
        return true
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
