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

/** What a fist's block is: nothing, the one-way top of a side fist ([WilyMechFistTop]), or the whole fist. */
enum class WilyMechFistBlockShape { OFF, TOP, SOLID }

/**
 * The block of a phase 3 fist, which stops players only: no shot, cube, orb or piece touches it. It follows the fist
 * and keeps, per player, who rides it, who passes through it, and who leaned on it when it stopped being solid.
 *
 * A [WilyMechFistBlockShape.SOLID] fist pushes a player itself ([meet]), before the bodies move. When there is no room
 * where it would put him, he is squeezed: the fist hurts him ([WilyMechFist.crush]) and he passes through it until he
 * is clear of it, so the collision step never gets an overlap that it can not resolve. A player who is inside a fist
 * that becomes solid passes through it in the same way, unhurt.
 */
class WilyMechFistBlock(private val fist: WilyMechFist, private val services: MegaServices) {

    companion object {
        /** An overlap up to this many game px is a touch, not a squeeze. */
        private const val SLACK = 1f

        /** Tiles per second. A rider whom his fist carries into a wall no faster than this slides on its top. */
        private const val CARRY_SLIP_SPEED = 7.5f

        /** A player this near (game px) to a fist that stops being solid leans on it. */
        private const val LEAN_REACH = 4f

        /** A fist moves at most this many game px in a step, so another fist's block may be stored that far off. */
        private const val QUERY_MARGIN = 16f
    }

    private var block: Block? = null
    private var shape = WilyMechFistBlockShape.OFF
    private val target = GameRectangle()

    /** Those who stand on the fist, and those who stood on it and are still inside it: it does not hurt them. */
    private val riders = ObjectSet<IPlayer>()
    private val passing = ObjectSet<IPlayer>()
    private val leaning = ObjectSet<IPlayer>()

    private lateinit var queryPlayer: IPlayer
    private val queryArea = GameRectangle()
    private val obstacleBounds = GameRectangle()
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
        riders.clear()
        passing.clear()
        leaning.clear()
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
        riders.clear()
        passing.clear()
        leaning.clear()
    }

    fun carries(player: IPlayer) = riders.contains(player)

    /** True for a player who touched the fist at the end of its last solid state. */
    fun wasLeanedOnBy(player: IPlayer) = leaning.contains(player)

    /**
     * Runs in each world cycle, before the bodies move. The block takes the velocity that brings it to the fist in one
     * step, so that `FeetBlockRule` carries a rider by the block's position delta.
     */
    fun step() {
        val block = block ?: return
        val body = block.body
        val newShape = fist.blockShape()
        fist.blockBounds(target)
        val resized = body.getWidth() != target.getWidth() || body.getHeight() != target.getHeight()
        if (newShape != shape || resized) {
            if (shape == WilyMechFistBlockShape.SOLID) findLeaningPlayers(body.getBounds())
            reshape(
                block = block,
                newShape = newShape
            )
        }
        val from = body.getBounds()
        val step = services.settings.performance.fixedStep
        body.physics.velocity.set(
            (target.getX() - from.getX()) / step,
            (target.getY() - from.getY()) / step
        )
        val fistBounds = fist.body.getBounds()
        services.players.forEachLive { player ->
            val bounds = player.body.getBounds()
            if (player.body.hasFeetBlock(block)) riders.add(player)
            else if (!bounds.overlaps(fistBounds)) riders.remove(player)
            if (passing.contains(player) && overlapDepth(bounds, fistBounds) <= SLACK) passing.remove(player)
            if (!passing.contains(player) && player.body.physics.collisionOn) when (shape) {
                WilyMechFistBlockShape.SOLID -> meet(
                    player = player,
                    from = from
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

    private fun findLeaningPlayers(solidBounds: GameRectangle) {
        leaning.clear()
        services.players.forEachLive { player ->
            if (overlapDepth(player.body.getBounds(), solidBounds) > -LEAN_REACH) leaning.add(player)
        }
    }

    /**
     * A player in the air, at or after the top of his jump, with his feet in the band under the [top] line and over the
     * block, is set on the top.
     */
    private fun catchOnTop(player: IPlayer, top: GameRectangle) {
        val body = player.body
        val band = WilyMechFistTop.BAND * ConstVals.GAME_PX_PER_NES_PX
        val feetHalfWidth = ConstVals.PPM / 4f
        val x = body.getCenter().x
        val caught = body.physics.velocity.y <= 0f && !body.isSensing(BodySense.FEET_ON_GROUND) &&
            body.getY() < top.getMaxY() && body.getY() >= top.getMaxY() - band &&
            x >= top.getX() - feetHalfWidth && x <= top.getMaxX() + feetHalfWidth
        if (!caught) return
        body.setY(top.getMaxY())
        body.physics.velocity.y = 0f
        riders.add(player)
    }

    /**
     * The solid fist goes from [from] to [target] in this step. It carries a rider (`FeetBlockRule` moves him), and
     * pushes any other player in its way out on the side where he was. A player who is already inside it, for example
     * one who stands up from a crouch under it, passes.
     */
    private fun meet(player: IPlayer, from: GameRectangle) {
        val bounds = player.body.getBounds()
        if (player.body.hasFeetBlock(block!!)) {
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

    private fun squeeze(player: IPlayer) {
        passing.add(player)
        fist.crush(player)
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
