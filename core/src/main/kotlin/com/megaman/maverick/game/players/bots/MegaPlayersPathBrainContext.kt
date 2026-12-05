package com.megaman.maverick.game.players.bots

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.pathfinding.PathResult
import com.maverick.game.engine.pathfinding.PathfindingComponent
import com.maverick.game.engine.players.IPlayer
import com.maverick.game.engine.players.PlayerSlot
import com.megaman.maverick.game.levels.LevelState
import com.megaman.maverick.game.pathfinding.ground.GroundGraph
import com.megaman.maverick.game.pathfinding.ground.GroundPathStrategy
import com.megaman.maverick.game.players.MegaPlayers
import com.megaman.maverick.game.state.GameClock
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.isSensing

class MegaPlayersPathBrainContext(
    private val players: MegaPlayers,
    private val clock: GameClock,
    private val levelState: LevelState
) : PathBrainContext {

    companion object {
        private val LEADER = PlayerSlot(0)
        private val BOT = PlayerSlot(1)
    }

    override var path: PathResult? = null
        private set

    private var strategy: GroundPathStrategy? = null

    override val graph: GroundGraph?
        get() = strategy?.resultGraph

    private val searchFrom = Vector2()
    private val searchTo = Vector2()

    override val paused: Boolean
        get() = clock.paused

    override val botLive: Boolean
        get() = isLive(BOT)

    override val leaderLive: Boolean
        get() = isLive(LEADER)

    override val botOnGround: Boolean
        get() = players.get(BOT)!!.body.isSensing(BodySense.FEET_ON_GROUND)

    // TODO: temporary; the bot follows the exit of slot 0 only; the GoalSource of 178j chooses the leader and gives
    //  its exit as the goal, and replaces this property
    override val leaderExitSide: Direction?
        get() = if (!leaderLive) null else levelState.roomExitSideSupplier?.invoke(players.get(LEADER)!!)

    override fun botFeet(out: Vector2) = feet(BOT, out)

    fun createPathfindingComponent(): PathfindingComponent {
        val strategy = GroundPathStrategy(
            graphSupplier = { levelState.groundGraph },
            from = { feet(BOT, searchFrom) },
            to = { feet(LEADER, searchTo) }
        )
        this.strategy = strategy
        return PathfindingComponent(
            strategy = strategy,
            consumer = { path = it },
            doUpdate = { botLive && leaderLive }
        )
    }

    private fun isLive(slot: PlayerSlot): Boolean {
        val player: IPlayer = players.get(slot) ?: return false
        return players.isLive(player)
    }

    private fun feet(slot: PlayerSlot, out: Vector2): Vector2 {
        val body = players.get(slot)!!.body
        return out.set(body.getX() + body.getWidth() / 2f, body.getY())
    }
}
