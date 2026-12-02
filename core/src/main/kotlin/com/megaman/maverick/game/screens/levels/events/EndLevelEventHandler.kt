package com.megaman.maverick.game.screens.levels.events

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.interfaces.Initializable
import com.maverick.game.engine.common.interfaces.Resettable
import com.maverick.game.engine.common.interfaces.Updatable
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.setPosition
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.direction
import com.maverick.game.engine.entities.facing
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.locks.lock
import com.maverick.game.engine.players.IPlayer
import com.maverick.game.engine.players.PlayerSlot
import com.maverick.game.engine.players.forEach
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegamanMaverickGame
import com.megaman.maverick.game.assets.MusicAsset
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.megaman.components.MEGAMAN_SPRITE_SIZE
import com.megaman.maverick.game.entities.megaman.components.getMegamanSpritePriority
import com.megaman.maverick.game.entities.megaman.weapons.MEGAMAN_LOADOUT
import com.megaman.maverick.game.entities.megaman.weapons.MegamanWeapons
import com.megaman.maverick.game.players.weapons
import com.megaman.maverick.game.entities.state.PlayPhase
import com.megaman.maverick.game.entities.state.setPlayPhase
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.locks.MegaLockGroup
import com.megaman.maverick.game.locks.MegaLockReason
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.utils.misc.DirectionPositionMapper
import com.megaman.maverick.game.world.body.getPositionPoint

class EndLevelEventHandler(private val game: MegamanMaverickGame) : Initializable, Updatable, Resettable {

    companion object {
        const val TAG = "EndLevelEventHandler"
        private const val START_DELAY_DUR = 2f
        private const val PRE_BEAM_DUR = 6f
        private const val BEAM_UP_DUR = 0.5f
        private const val BEAM_TRANS_DUR = 0.2f
        private const val BEAM_END_DUR = 0.5f

        private val BEAM_REGIONS = ObjectMap<TextureAsset, TextureRegion>()
        private val BEAM_TRANS_ANIMS = ObjectMap<TextureAsset, Animation>()

        private val NO_WEAPONS_BEAM_ATLAS = MEGAMAN_LOADOUT.lookOf(MegamanWeapons.MEGA_BUSTER).atlas
    }

    val finished: Boolean
        get() = startDelayTimer.isFinished() &&
            preBeamTimer.isFinished() &&
            beamUpTimer.isFinished() &&
            beamTransitionTimer.isFinished() &&
            beamEndTimer.isFinished()

    // TODO: the beam-out acts on one player, the first live one; with more players, each player needs its own (item 047)
    private lateinit var player: IPlayer

    private val startDelayTimer = Timer(START_DELAY_DUR).setToEnd()
    private val preBeamTimer = Timer(PRE_BEAM_DUR).setToEnd()
    private val beamUpTimer = Timer(BEAM_UP_DUR).setToEnd()
    private val beamTransitionTimer = Timer(BEAM_TRANS_DUR).setToEnd()
    private val beamEndTimer = Timer(BEAM_END_DUR).setToEnd()

    private lateinit var beamSprite: GameSprite
    private lateinit var beamTransAnim: Animation
    private lateinit var beamRegion: TextureRegion

    private val beamCenter = Vector2()

    private var initialized = false

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (!initialized) {
            val characters = game.params.title.playerCharacters
            for (i in 0 until characters.size) {
                val loadout = characters[i].loadout
                loadout.weapons.forEach { weapon ->
                    val key = loadout.lookOf(weapon).atlas
                    if (BEAM_REGIONS.containsKey(key)) return@forEach
                    val atlas = game.assets.getTextureAtlas(key.source)
                    atlas.findRegion(ConstKeys.BEAM)?.let { BEAM_REGIONS.put(key, it) }
                    atlas.findRegion(ConstKeys.SPAWN)?.let {
                        BEAM_TRANS_ANIMS.put(key, Animation(it, 1, 7, 0.05f, false).reversed())
                    }
                }
            }

            beamRegion = BEAM_REGIONS.get(NO_WEAPONS_BEAM_ATLAS)
            beamTransAnim = BEAM_TRANS_ANIMS.get(NO_WEAPONS_BEAM_ATLAS)

            val priority = DrawingPriority()
            beamSprite = GameSprite(beamRegion, getMegamanSpritePriority(priority))
            beamSprite.setSize(MEGAMAN_SPRITE_SIZE * ConstVals.PPM)

            initialized = true
        }

        player = game.players.firstLive() ?: game.players.get(PlayerSlot(0))!!

        startDelayTimer.reset()

        beamTransAnim.reset()
        beamSprite.hidden = true
        beamSprite.setPosition(-100f * ConstVals.PPM, -100f * -ConstVals.PPM)

        game.players.forEach {
            if (it.existenceState.liveNow) {
                it.lock(MegaLockGroup.DAMAGE, MegaLockReason.LEVEL_END)
                it.lock(MegaLockGroup.BEHAVIORS, MegaLockReason.LEVEL_END)
            }
        }

        game.events.submitEvent(Event(EventType.TURN_CONTROLLER_OFF))
        game.levelState.megamanBeam = true
        game.audio.stopMusic()
    }

    override fun update(delta: Float) {
        beamCenter.set(beamSprite.boundingRectangle.getCenter())
        game.levelState.megamanBeamCenter = beamCenter

        game.addDrawable(beamSprite)

        when {
            !startDelayTimer.isFinished() -> {
                startDelayTimer.update(delta)
                if (startDelayTimer.isJustFinished()) {
                    GameLogger.debug(TAG, "start delay timer just finished")
                    preBeamTimer.reset()
                    game.audio.playMusic(MusicAsset.VINNYZ_VICTORY_MUSIC, false)
                }
            }

            !preBeamTimer.isFinished() -> preBeam(delta)
            !beamTransitionTimer.isFinished() -> {
                beamSprite.hidden = false
                beamTrans(delta)
            }

            !beamUpTimer.isFinished() -> {
                beamSprite.setRegion(beamRegion)
                beamUp(delta)
            }

            !beamEndTimer.isFinished() -> beamEnd(delta)
        }
    }

    override fun reset() {
        startDelayTimer.setToEnd()
        preBeamTimer.setToEnd()
        beamUpTimer.setToEnd()
        beamTransitionTimer.setToEnd()
        beamEndTimer.setToEnd()
    }

    private fun preBeam(delta: Float) {
        preBeamTimer.update(delta)
        if (preBeamTimer.isFinished()) {
            GameLogger.debug(TAG, "pre-beam timer just finished")

            game.players.forEach { it.setPlayPhase(PlayPhase.POST_PLAY) }

            // TODO: another character (X, item 081) beams out with Megaman's buster beam until it has its own beam art
            val beamAtlas = player.weapons?.currentLook?.atlas ?: NO_WEAPONS_BEAM_ATLAS
            beamRegion = BEAM_REGIONS.get(beamAtlas) ?: BEAM_REGIONS.get(NO_WEAPONS_BEAM_ATLAS)
            beamTransAnim = (BEAM_TRANS_ANIMS.get(beamAtlas) ?: BEAM_TRANS_ANIMS.get(NO_WEAPONS_BEAM_ATLAS))
                .also { it.reset() }

            beamSprite.setOriginCenter()
            beamSprite.rotation = player.direction.rotation
            val position = DirectionPositionMapper.getInvertedPosition(player.direction)
            beamSprite.setPosition(player.body.getPositionPoint(position), position)
            beamSprite.setFlip(player.facing == Facing.LEFT, false)

            beamTransitionTimer.reset()

            game.audio.playSound(SoundAsset.BEAM_SOUND, false)
        }
    }

    private fun beamTrans(delta: Float) {
        beamTransitionTimer.update(delta)
        beamTransAnim.update(delta)
        beamSprite.setRegion(beamTransAnim.getCurrentRegion())
        beamSprite.setFlip(player.facing == Facing.LEFT, false)

        if (beamTransitionTimer.isFinished()) {
            GameLogger.debug(TAG, "beam transition timer just finished")
            beamUpTimer.reset()
        }
    }

    private fun beamUp(delta: Float) {
        beamUpTimer.update(delta)

        val position = DirectionPositionMapper.getInvertedPosition(player.direction)
        beamSprite.setPosition(player.body.getPositionPoint(position), position)
        beamSprite.setFlip(player.facing == Facing.LEFT, false)

        when (player.direction) {
            Direction.UP -> beamSprite.y += ConstVals.VIEW_HEIGHT * ConstVals.PPM * beamUpTimer.getRatio()
            Direction.DOWN -> beamSprite.y -= ConstVals.VIEW_HEIGHT * ConstVals.PPM * beamUpTimer.getRatio()
            Direction.LEFT -> beamSprite.x -= ConstVals.VIEW_HEIGHT * ConstVals.PPM * beamUpTimer.getRatio()
            Direction.RIGHT -> beamSprite.x += ConstVals.VIEW_HEIGHT * ConstVals.PPM * beamUpTimer.getRatio()
        }

        if (beamUpTimer.isFinished()) {
            GameLogger.debug(TAG, "beam up timer just finished")
            beamSprite.hidden = true
            beamEndTimer.reset()
        }
    }

    private fun beamEnd(delta: Float) {
        beamEndTimer.update(delta)
        if (beamEndTimer.isFinished()) {
            GameLogger.debug(TAG, "beam end timer just finished")
            game.audio.stopMusic()
            val level = game.levelState.currentLevel!!
            game.events.submitEvent(Event(EventType.END_LEVEL, props(ConstKeys.LEVEL pairTo level)))
            game.levelState.megamanBeam = true
        }
    }
}
