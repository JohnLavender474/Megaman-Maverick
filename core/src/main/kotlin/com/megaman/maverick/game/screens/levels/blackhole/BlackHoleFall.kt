package com.megaman.maverick.game.screens.levels.blackhole

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.setToDirection
import com.maverick.game.engine.common.interfaces.Resettable
import com.maverick.game.engine.common.interfaces.Updatable
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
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
import com.megaman.maverick.game.entities.state.PlayPhase
import com.megaman.maverick.game.entities.state.WeaponWindupComponent
import com.megaman.maverick.game.entities.state.frozen
import com.megaman.maverick.game.entities.state.playPhase
import com.megaman.maverick.game.entities.state.setPlayPhase
import com.megaman.maverick.game.locks.MegaLockGroup
import com.megaman.maverick.game.locks.MegaLockReason
import com.megaman.maverick.game.players.MegaPlayer
import com.megaman.maverick.game.screens.levels.camera.PartnerSpot
import com.megaman.maverick.game.screens.levels.camera.WarpSpotTest
import com.megaman.maverick.game.utils.GameObjectPools

class BlackHoleFall(
    private val services: MegaServices,
    private val partnerSpot: PartnerSpot,
    private val dropSpots: WarpSpotTest,
    private val playerMovesHeld: () -> Boolean,
    private val takeRefused: () -> Boolean,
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

    private enum class FallPhase { NONE, AWAY, SHAFT, ARRIVING }

    val shaftTime: Float
        get() = shaftTimer.time

    var inShaft = false
        private set

    var coversWorld = false
        private set

    val hasFallingPlayer: Boolean
        get() = players.any { phaseOf(it) != FallPhase.NONE }

    private val shaftTimer = Timer(FALL_TIME)
    private val players = services.players
    private val phases = Array(players.capacity) { FallPhase.NONE }
    private val times = FloatArray(players.capacity)
    private val looks = Array(players.capacity) { GameSprite() }
    private val best = Vector2()
    private val fallback = Vector2()
    private val tearCenters = Array(players.capacity) { Vector2() }

    fun isAway(player: IPlayer) = phaseOf(player) == FallPhase.AWAY

    fun lookOf(player: IPlayer) = if (phaseOf(player) == FallPhase.SHAFT) looks[player.slot.index] else null

    /**
     * Runs inside the event delivery, so a camera turn or a gate of the same frame can start after it: only [update]
     * starts the shaft.
     */
    fun take(player: IPlayer): Boolean {
        if (phaseOf(player) != FallPhase.NONE || !players.isLive(player) || !player.existenceState.liveAfterUpdate)
            return false
        if (playerMovesHeld() || takeRefused() || player.frozen) return false

        GameLogger.debug(TAG, "take(): player=$player")
        leaveStage(player)
        services.audio.playSound(
            key = SoundAsset.STARKNER_TWINKLE_VANISH_SOUND,
            loop = false
        )
        return true
    }

    /** [coversWorld] stays true in the frame in which the shaft ends: the camera reaches the checkpoint at its end. */
    override fun update(delta: Float) {
        coversWorld = inShaft
        if (inShaft) {
            shaftTimer.update(delta)
            if (shaftTimer.isFinished()) endShaft()
            return
        }

        players.forEach { player ->
            if (phaseOf(player) == FallPhase.NONE) return@forEach
            if (!player.existenceState.liveAfterUpdate) {
                release(player)
                return@forEach
            }

            times[player.slot.index] += delta
            holdBody(player)
            when (phaseOf(player)) {
                FallPhase.AWAY -> updateAway(player)
                FallPhase.ARRIVING -> updateArrival(player)
                FallPhase.SHAFT, FallPhase.NONE -> {}
            }
        }
    }

    override fun reset() {
        players.forEach { if (phaseOf(it) != FallPhase.NONE) release(it) }
        inShaft = false
        coversWorld = false
        shaftTimer.reset()
    }

    private fun phaseOf(player: IPlayer) = phases[player.slot.index]

    private fun setPhase(player: IPlayer, phase: FallPhase) {
        phases[player.slot.index] = phase
        times[player.slot.index] = 0f
    }

    // TODO: a bot does not keep the stage running for a human who falls, so it falls with him; revisit with the slot
    //  agents (item 178e)
    private fun anyHumanStays() = players.any {
        phaseOf(it) == FallPhase.NONE && !players.isBot(it.slot) && it.existenceState.liveAfterUpdate &&
            it.playPhase != PlayPhase.POST_PLAY
    }

    /** The locks come before the body: a behavior that a lock ends can turn the gravity on. */
    private fun leaveStage(player: IPlayer) {
        setPhase(
            player = player,
            phase = FallPhase.AWAY
        )
        val sprites = player.require(SpritesComponent::class).sprites
        looks[player.slot.index].set(sprites[sprites.orderedKeys().first()])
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
        setPhase(
            player = player,
            phase = FallPhase.NONE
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
            if (phaseOf(it) == FallPhase.NONE && players.isLive(it)) leaveStage(it)
            if (phaseOf(it) != FallPhase.NONE) setPhase(
                player = it,
                phase = FallPhase.SHAFT
            )
        }
        inShaft = true
        coversWorld = true
        shaftTimer.reset()
        services.audio.stopSound(SoundAsset.STARKNER_BLACKHOLE_LOOP_SOUND)
    }

    private fun endShaft() {
        GameLogger.debug(TAG, "endShaft()")
        inShaft = false
        returnToCheckpoint()
        players.forEach {
            if (phaseOf(it) != FallPhase.SHAFT) return@forEach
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
        if (player is MegaPlayer) player.body.setHeight(player.standingBodyHeight * ConstVals.PPM)
    }

    private fun updateAway(player: IPlayer) {
        if (!anyHumanStays()) {
            if (!playerMovesHeld()) beginShaft()
            return
        }
        val time = times[player.slot.index]
        if (time < FALL_TIME || playerMovesHeld()) return
        val partner = partnerInView() ?: return
        val foundReadySpot = partnerSpot.find(
            player = player,
            partner = partner,
            best = best,
            fallback = fallback
        )
        val spot = partnerSpot.landing(
            player = player,
            ready = foundReadySpot,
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
        players.forEach {
            if (phaseOf(it) == FallPhase.NONE && players.isLive(it) && partnerSpot.isInView(it)) return it
        }
        return null
    }

    /** The tear reads its place at the next engine update, so each player has an own center. */
    private fun arrive(player: IPlayer, x: Float, y: Float, staysInView: Boolean) {
        val up = GameObjectPools.fetch(Vector2::class).setToDirection(services.gravity.direction)
        var height = 0f
        while (height < MAX_DROP_HEIGHT) {
            val next = (height + DROP_HEIGHT_STEP) * ConstVals.PPM
            val nextX = x + up.x * next
            val nextY = y + up.y * next
            val nextSpotIsFree = dropSpots.isFree(
                player = player,
                centerX = nextX,
                centerY = nextY
            )
            val nextSpotIsOutOfView = staysInView && !partnerSpot.isInView(
                x = nextX,
                y = nextY
            )
            if (!nextSpotIsFree || nextSpotIsOutOfView) break
            height += DROP_HEIGHT_STEP
        }
        val tearCenter = tearCenters[player.slot.index].set(x, y).mulAdd(up, height * ConstVals.PPM)
        GameLogger.debug(TAG, "arrive(): player=$player, tearCenter=$tearCenter, height=$height")
        player.body.setCenter(tearCenter)
        player.body.restartStep()
        setPhase(
            player = player,
            phase = FallPhase.ARRIVING
        )
        MegaEntityFactory.fetch(BlackHoleTear::class)!!.spawn(props(ConstKeys.POSITION pairTo tearCenter))
        services.audio.playSound(
            key = SoundAsset.STARKNER_TWINKLE_APPEAR_SOUND,
            loop = false
        )
    }

    private fun updateArrival(player: IPlayer) {
        if (times[player.slot.index] < BlackHoleTear.OPEN_TIME || playerMovesHeld()) return
        release(player)
        player.setPlayPhase(PlayPhase.IN_PLAY)
        player.require(DamageRecoveryComponent::class).start()
    }
}
