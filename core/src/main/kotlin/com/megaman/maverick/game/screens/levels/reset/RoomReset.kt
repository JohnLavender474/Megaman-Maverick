package com.megaman.maverick.game.screens.levels.reset

import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.camera.CameraLimitStage
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.common.extensions.toGameRectangle
import com.maverick.game.engine.common.interfaces.Updatable
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.controller.ControllerSystem
import com.maverick.game.engine.drawables.IDrawable
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.locks.lock
import com.maverick.game.engine.locks.unlock
import com.maverick.game.engine.players.IPlayer
import com.maverick.game.engine.players.forEach
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.MegamanMaverickGame
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.drawables.backgrounds.Background
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.locks.MegaLockGroup
import com.megaman.maverick.game.locks.MegaLockReason
import com.megaman.maverick.game.players.MegaPlayer
import com.megaman.maverick.game.players.stopWindup
import com.megaman.maverick.game.players.toCameraDirection
import com.megaman.maverick.game.screens.levels.LevelStateHandler
import com.megaman.maverick.game.screens.levels.camera.PlayersFocus
import com.megaman.maverick.game.screens.utils.Fade
import com.megaman.maverick.game.screens.utils.Fade.FadeType
import com.megaman.maverick.game.spawns.SpawnsManager
import com.megaman.maverick.game.utils.extensions.getPositionPoint
import com.megaman.maverick.game.utils.extensions.stopSmoothFollow
import com.megaman.maverick.game.utils.misc.DirectionPositionMapper
import com.megaman.maverick.game.world.body.getBounds

/**
 * Puts the current room back to its start state behind a white screen. The work is split over frames on purpose: the
 * spawners make the new entities in the frame after the old ones are destroyed, and the turn of the camera that
 * [resetWorld] can cause starts only at the end of its frame, so [snapView] must run in the next frame. A snap sends no
 * `END_GAME_CAM_ROTATION`, so [snapView] sends it: without it the players keep their turn lock and have no gravity.
 */
class RoomReset(
    private val game: MegamanMaverickGame,
    private val levelStateHandler: LevelStateHandler,
    private val spawnsMan: SpawnsManager,
    private val backgrounds: () -> Array<Background>
) : Updatable, IDrawable<Batch> {

    companion object {
        const val TAG = "RoomReset"
        private const val FADE_TO_WHITE_DUR = 0.25f
        private const val HOLD_DUR = 0.15f
        private const val FADE_FROM_WHITE_DUR = 0.35f
    }

    private enum class Stage { OFF, FADE_TO_WHITE, SNAP_VIEW, START_SYSTEMS, HOLD, FADE_FROM_WHITE }

    val running: Boolean
        get() = stage != Stage.OFF

    private val fadeToWhite = Fade(
        type = FadeType.FADE_OUT,
        duration = FADE_TO_WHITE_DUR,
        steps = null
    )
    private val fadeFromWhite = Fade(
        type = FadeType.FADE_IN,
        duration = FADE_FROM_WHITE_DUR,
        steps = null
    )
    private val holdTimer = Timer(HOLD_DUR)
    private val uiBounds = GameRectangle()

    private var stage = Stage.OFF
    private val feet = Vector2()
    private var direction = Direction.UP

    fun start(feet: Vector2, direction: Direction) {
        GameLogger.debug(TAG, "start(): feet=$feet, direction=$direction")
        this.feet.set(feet)
        this.direction = direction
        prepareFade(fadeToWhite)
        prepareFade(fadeFromWhite)
        stage = Stage.FADE_TO_WHITE

        game.events.submitEvent(Event(EventType.TURN_CONTROLLER_OFF))
        game.players.forEach { it.lock(MegaLockGroup.DAMAGE, MegaLockReason.ROOM_RESET) }
        // TODO: use a sound of its own when the owner has chosen one (ticket #584)
        game.audio.playSound(SoundAsset.TELEPORT_SOUND, false)
    }

    override fun update(delta: Float) {
        when (stage) {
            Stage.OFF -> {}

            Stage.FADE_TO_WHITE -> {
                levelStateHandler.turnOffAllSystemsButSprites()
                fadeToWhite.update(delta)
                if (fadeToWhite.isFinished()) {
                    resetWorld()
                    stage = Stage.SNAP_VIEW
                }
            }

            Stage.SNAP_VIEW -> {
                snapView()
                stage = Stage.START_SYSTEMS
            }

            Stage.START_SYSTEMS -> {
                levelStateHandler.turnOnAllSystems()
                game.getSystem(ControllerSystem::class)?.on = false
                holdTimer.reset()
                stage = Stage.HOLD
            }

            Stage.HOLD -> {
                holdTimer.update(delta)
                if (holdTimer.isFinished()) stage = Stage.FADE_FROM_WHITE
            }

            Stage.FADE_FROM_WHITE -> {
                fadeFromWhite.update(delta)
                if (fadeFromWhite.isFinished()) finish()
            }
        }
    }

    override fun draw(drawer: Batch) {
        when (stage) {
            Stage.OFF -> {}
            Stage.FADE_FROM_WHITE -> fadeFromWhite.draw(drawer)
            else -> fadeToWhite.draw(drawer)
        }
    }

    fun cancel() {
        if (!running) return
        GameLogger.debug(TAG, "cancel(): stage=$stage")
        levelStateHandler.turnOnAllSystems()
        release()
    }

    private fun finish() {
        GameLogger.debug(TAG, "finish()")
        release()
        game.events.submitEvent(Event(EventType.TURN_CONTROLLER_ON))
    }

    private fun release() {
        stage = Stage.OFF
        game.players.forEach {
            it.unlock(MegaLockGroup.DAMAGE, MegaLockReason.ROOM_RESET)
            it.unlock(MegaLockGroup.BEHAVIORS, MegaLockReason.ROOM_RESET)
        }
    }

    private fun prepareFade(fade: Fade) {
        val bounds = game.getUiCamera().toGameRectangle(uiBounds)
        fade.setRegion(game.assets.getTextureRegion(TextureAsset.COLORS.source, ConstKeys.WHITE))
        fade.setPosition(bounds.getX(), bounds.getY())
        fade.setSize(bounds.getWidth(), bounds.getHeight())
        fade.reset()
    }

    private fun resetWorld() {
        val room = game.levelState.currentRoom!!.name
        GameLogger.debug(TAG, "resetWorld(): room=$room")
        spawnsMan.resetRoom(room)
        MegaGameEntities.getOfType(EntityType.PROJECTILE).forEach { it.destroy() }
        game.gravity.set(direction)
        game.players.forEach { if (it.existenceState.liveAfterUpdate) place(it) }
    }

    private fun place(player: IPlayer) {
        player.lock(MegaLockGroup.BEHAVIORS, MegaLockReason.ROOM_RESET)
        (player as MegaPlayer).stopWindup()
        val body = player.body
        val oldFeet = body.getBounds().getPositionPoint(DirectionPositionMapper.getInvertedPosition(direction))
        body.translate(feet.x - oldFeet.x, feet.y - oldFeet.y)
        body.physics.velocity.setZero()
        body.physics.collisionOn = true
    }

    private fun snapView() {
        val cameraDirection = direction.toCameraDirection()
        game.cameraRotation.snap(cameraDirection)
        backgrounds().forEach { it.immediateRotation(cameraDirection) }
        game.cameraController.stopSmoothFollow()
        game.cameraController.getPart(CameraLimitStage::class)?.reset()
        game.cameraController.getPart(PlayersFocus::class)?.reset()
        game.events.submitEvent(Event(EventType.END_GAME_CAM_ROTATION))
    }
}
