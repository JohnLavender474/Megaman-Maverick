package com.megaman.maverick.game.screens.levels.blackhole

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.interfaces.Resettable
import com.maverick.game.engine.common.interfaces.Updatable
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.components.require
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.locks.lock
import com.maverick.game.engine.locks.unlock
import com.maverick.game.engine.players.IPlayer
import com.maverick.game.engine.players.PlayerSlot
import com.maverick.game.engine.players.any
import com.maverick.game.engine.players.forEach
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.decorations.BlackHoleTear
import com.megaman.maverick.game.entities.state.DamageRecoveryComponent
import com.megaman.maverick.game.entities.state.FreezeComponent
import com.megaman.maverick.game.entities.state.PlayPhase
import com.megaman.maverick.game.entities.state.WeaponWindupComponent
import com.megaman.maverick.game.entities.state.playPhase
import com.megaman.maverick.game.entities.state.setPlayPhase
import com.megaman.maverick.game.locks.MegaLockGroup
import com.megaman.maverick.game.locks.MegaLockReason
import com.megaman.maverick.game.players.MegaPlayer
import com.megaman.maverick.game.screens.levels.camera.PartnerSpot
import com.megaman.maverick.game.screens.levels.camera.WarpSpotTest
import com.megaman.maverick.game.utils.GameObjectPools

/**
 * The fall of a player whom a black hole took, through Moon Man's library back into the stage. The README of this
 * package explains the two forms of the fall.
 */
class BlackHoleFall(
    private val services: MegaServices,
    private val partnerSpot: PartnerSpot,
    private val dropSpots: WarpSpotTest,
    private val held: () -> Boolean,
    private val refused: () -> Boolean,
    private val returnToCheckpoint: () -> Unit,
    private val checkpointProps: (PlayerSlot) -> Properties
) : Updatable, Resettable {

    companion object {
        const val TAG = "BlackHoleFall"
        const val FALL_TIME = 4.5f
        const val PARTNER_SPOT_CAP = 3f
        const val MAX_DROP_HEIGHT = 3f
        const val DROP_HEIGHT_STEP = 0.5f
        private val HELD_GROUPS = arrayOf(MegaLockGroup.MOVEMENT, MegaLockGroup.BEHAVIORS, MegaLockGroup.DAMAGE)
    }

    private enum class Stage { NONE, AWAY, SHAFT, ARRIVING }

    var shaftTime = 0f
        private set

    var inShaft = false
        private set

    /** Also true in the frame in which the shaft ends: the camera reaches the checkpoint only at the end of it. */
    var coversWorld = false
        private set

    val active: Boolean
        get() = players.any { stageOf(it) != Stage.NONE }

    private val players = services.players
    private val stages = Array(players.capacity) { Stage.NONE }
    private val times = FloatArray(players.capacity)
    private val looks = Array(players.capacity) { GameSprite() }
    private val best = Vector2()
    private val fallback = Vector2()
    private val tearCenters = Array(players.capacity) { Vector2() }

    fun isAway(player: IPlayer) = stageOf(player) == Stage.AWAY

    /** The sprite of a [player] in the shaft as it was when the hole took the player, or null outside the shaft. */
    fun lookOf(player: IPlayer) = if (stageOf(player) == Stage.SHAFT) looks[player.slot.index] else null

    /** Returns false, and changes nothing, when [player] cannot leave the stage now. */
    fun take(player: IPlayer): Boolean {
        if (stageOf(player) != Stage.NONE || !players.isLive(player) || !player.existenceState.liveAfterUpdate)
            return false
        if (held() || refused() || player.getComponent(FreezeComponent::class)?.frozen == true) return false

        GameLogger.debug(TAG, "take(): player=$player")
        leaveStage(player)
        services.audio.playSound(
            key = SoundAsset.STARKNER_TWINKLE_VANISH_SOUND,
            loop = false
        )
        if (!anyHumanStays()) beginShaft()
        return true
    }

    override fun update(delta: Float) {
        coversWorld = inShaft
        if (inShaft) {
            shaftTime += delta
            if (shaftTime >= FALL_TIME) endShaft()
            return
        }

        players.forEach { player ->
            if (stageOf(player) == Stage.NONE) return@forEach
            if (!player.existenceState.liveAfterUpdate) {
                release(player)
                return@forEach
            }

            times[player.slot.index] += delta
            holdBody(player)
            when (stageOf(player)) {
                Stage.AWAY -> updateAway(player)
                Stage.ARRIVING -> updateArrival(player)
                Stage.SHAFT, Stage.NONE -> {}
            }
        }
    }

    override fun reset() {
        players.forEach { if (stageOf(it) != Stage.NONE) release(it) }
        inShaft = false
        coversWorld = false
        shaftTime = 0f
    }

    private fun stageOf(player: IPlayer) = stages[player.slot.index]

    private fun setStage(player: IPlayer, stage: Stage) {
        stages[player.slot.index] = stage
        times[player.slot.index] = 0f
    }

    // TODO: a bot does not keep the stage running for a human who falls, so it falls with him; revisit with the slot
    //  agents (item 178e)
    private fun anyHumanStays() = players.any {
        stageOf(it) == Stage.NONE && !players.isBot(it.slot) && it.existenceState.liveAfterUpdate &&
            it.playPhase != PlayPhase.POST_PLAY
    }

    /** The locks come before the body: a behavior that a lock ends can turn the gravity on. */
    private fun leaveStage(player: IPlayer) {
        setStage(
            player = player,
            stage = Stage.AWAY
        )
        player.getComponent(SpritesComponent::class)?.sprites?.let {
            looks[player.slot.index].set(it[it.orderedKeys().first()])
        }
        player.require(WeaponWindupComponent::class).stop()
        HELD_GROUPS.forEach {
            player.lock(
                group = it,
                reason = MegaLockReason.BLACK_HOLE
            )
        }
        player.setPlayPhase(PlayPhase.PRE_PLAY)
        holdBody(player)
    }

    private fun holdBody(player: IPlayer) {
        val physics = player.body.physics
        physics.velocity.setZero()
        physics.gravityOn = false
        physics.collisionOn = false
    }

    private fun release(player: IPlayer) {
        setStage(
            player = player,
            stage = Stage.NONE
        )
        HELD_GROUPS.forEach {
            player.unlock(
                group = it,
                reason = MegaLockReason.BLACK_HOLE
            )
        }
        val physics = player.body.physics
        physics.velocity.setZero()
        physics.gravityOn = true
        physics.collisionOn = true
    }

    private fun beginShaft() {
        GameLogger.debug(TAG, "beginShaft()")
        players.forEach {
            if (stageOf(it) == Stage.NONE && players.isLive(it)) leaveStage(it)
            if (stageOf(it) != Stage.NONE) setStage(
                player = it,
                stage = Stage.SHAFT
            )
        }
        inShaft = true
        coversWorld = true
        shaftTime = 0f
        services.audio.stopSound(SoundAsset.STARKNER_BLACKHOLE_LOOP_SOUND)
    }

    private fun endShaft() {
        GameLogger.debug(TAG, "endShaft()")
        inShaft = false
        returnToCheckpoint()
        players.forEach {
            if (stageOf(it) != Stage.SHAFT) return@forEach
            standUp(it)
            val spawn = checkpointProps(it.slot).get(ConstKeys.BOUNDS, GameRectangle::class)!!
            arrive(
                player = it,
                x = spawn.getX() + spawn.getWidth() / 2f,
                y = spawn.getY() + it.body.getHeight() / 2f,
                staysInView = false
            )
        }
    }

    /** A slide or a crouch at the take leaves the body low: the frozen world does not grow it back. */
    private fun standUp(player: IPlayer) {
        if (player is MegaPlayer) player.body.setHeight(player.cameraFocusHeight * ConstVals.PPM)
    }

    private fun updateAway(player: IPlayer) {
        if (!anyHumanStays()) {
            if (!held()) beginShaft()
            return
        }
        val time = times[player.slot.index]
        if (time < FALL_TIME || held()) return

        val partner = partnerInView() ?: return
        val ready = partnerSpot.find(
            player = player,
            partner = partner,
            best = best,
            fallback = fallback
        )
        val spot = partnerSpot.landing(
            player = player,
            ready = ready,
            pastCap = time >= FALL_TIME + PARTNER_SPOT_CAP,
            best = best,
            fallback = fallback
        ) ?: return
        arrive(
            player = player,
            x = spot.x,
            y = spot.y,
            staysInView = true
        )
    }

    private fun partnerInView(): IPlayer? {
        players.forEach { if (stageOf(it) == Stage.NONE && players.isLive(it) && partnerSpot.isInView(it)) return it }
        return null
    }

    /**
     * Opens the tear above the body center ([x], [y]), as high as the free space goes, and puts [player] in it. The
     * tear reads its place at the next engine update, so each player has an own center.
     */
    private fun arrive(player: IPlayer, x: Float, y: Float, staysInView: Boolean) {
        val up = upOf(services.gravity.direction)
        var height = 0f
        while (height < MAX_DROP_HEIGHT) {
            val next = (height + DROP_HEIGHT_STEP) * ConstVals.PPM
            val nextX = x + up.x * next
            val nextY = y + up.y * next
            val isFree = dropSpots.isFree(
                player = player,
                centerX = nextX,
                centerY = nextY
            )
            val isOut = staysInView && !partnerSpot.isInView(
                x = nextX,
                y = nextY
            )
            if (!isFree || isOut) break
            height += DROP_HEIGHT_STEP
        }
        val tearCenter = tearCenters[player.slot.index].set(x, y).mulAdd(up, height * ConstVals.PPM)
        GameLogger.debug(TAG, "arrive(): player=$player, tearCenter=$tearCenter, height=$height")

        player.body.setCenter(tearCenter)
        player.body.restartStep()
        setStage(
            player = player,
            stage = Stage.ARRIVING
        )
        MegaEntityFactory.fetch(BlackHoleTear::class)!!.spawn(props(ConstKeys.POSITION pairTo tearCenter))
        services.audio.playSound(
            key = SoundAsset.STARKNER_TWINKLE_APPEAR_SOUND,
            loop = false
        )
    }

    private fun upOf(gravity: Direction): Vector2 {
        val up = GameObjectPools.fetch(Vector2::class)
        return when (gravity) {
            Direction.UP -> up.set(0f, 1f)
            Direction.DOWN -> up.set(0f, -1f)
            Direction.LEFT -> up.set(-1f, 0f)
            Direction.RIGHT -> up.set(1f, 0f)
        }
    }

    private fun updateArrival(player: IPlayer) {
        if (times[player.slot.index] < BlackHoleTear.OPEN_TIME || held()) return
        release(player)
        player.setPlayPhase(PlayPhase.IN_PLAY)
        player.require(DamageRecoveryComponent::class).start()
    }
}
