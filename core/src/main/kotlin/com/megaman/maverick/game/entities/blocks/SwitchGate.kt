package com.megaman.maverick.game.entities.blocks

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.animations.IAnimation
import com.maverick.game.engine.audio.AudioComponent
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.extensions.equalsAny
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.interfaces.IDirectional
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.entities.contracts.IAudioEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.IEventListener
import com.maverick.game.engine.players.forEach
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.BodyComponent
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.decorations.MoonCircuit
import com.megaman.maverick.game.entities.sensors.Gate.GateType
import com.megaman.maverick.game.entities.utils.SpriteSkin
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.utils.extensions.toGameRectangle
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getCenter

/**
 * With a `color`, it is the bar of a moon lock: it opens when the charge of the wire with its key has arrived
 * ([MoonCircuit.CHARGE_DUR]). With `push_left`, a player inside it goes out on its left side when it closes: when a
 * shut bar is on its right, the collision alone can hold the player inside or push the player past the shut bar.
 */
class SwitchGate(services: MegaServices) : Block(services), ISpritesEntity, IAnimatedEntity, IEventListener,
    IAudioEntity, IDirectional {

    companion object {
        const val TAG = "SwitchGate"
        private const val SWITCH_DUR = 0.5f
        private const val STANDARD_FRAME_DUR = 0.125f
        private const val STANDARD_WIDTH = 2f
        private const val LOCK_FRAME_DUR = 0.1f
        private const val LOCK_WIDTH = 1f
        private const val PUSH_LEFT = "${ConstKeys.PUSH}_${ConstKeys.LEFT}"
        private val STANDARD_PREFIX = GateType.STANDARD.name.lowercase()
        private val STANDARD_KEYS = stateKeys { "$STANDARD_PREFIX/$it" }
        private val LOCK_KEYS = objectMapOf(
            SpriteSkin.YELLOW pairTo stateKeys { SpriteSkin.YELLOW.regionName(ConstKeys.MOON, it) },
            SpriteSkin.ORANGE pairTo stateKeys { SpriteSkin.ORANGE.regionName(ConstKeys.MOON, it) }
        )
        private val SKINS = objectSetOf(SpriteSkin.DEFAULT, SpriteSkin.YELLOW, SpriteSkin.ORANGE)
        private val regions = ObjectMap<String, TextureRegion>()

        private fun stateKeys(regionKey: (String) -> String) =
            SwitchGateState.entries.map { regionKey(it.name.lowercase()) }.toTypedArray()
    }

    private enum class SwitchGateState { OPENING, OPEN, CLOSING, CLOSED }

    override val eventKeyMask = objectSetOf<Any>(EventType.ACTIVATE_SWITCH, EventType.DEACTIVATE_SWITCH)
    override lateinit var direction: Direction

    private val switchTimer = Timer(SWITCH_DUR)
    private val wireTimer = Timer(MoonCircuit.CHARGE_DUR)
    private var waitingForCharge = false
    private var pushLeft = false
    private lateinit var state: SwitchGateState
    private var key = -1
    private var skin = SpriteSkin.DEFAULT

    private val open: Boolean
        get() = state.equalsAny(SwitchGateState.OPENING, SwitchGateState.OPEN)
    private val closed: Boolean
        get() = state.equalsAny(SwitchGateState.CLOSING, SwitchGateState.CLOSED)

    private val overlapRooms = ObjectSet<String>()
    private val reusableRoomsArray = Array<RectangleMapObject>()

    override fun init(vararg params: Any) {
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.GATES.source)
            arrayOf(SwitchGateState.CLOSED, SwitchGateState.OPENING).forEach {
                val key = STANDARD_KEYS[it.ordinal]
                regions.put(key, atlas.findRegion(key))
            }
            LOCK_KEYS.values().forEach { keys -> keys.forEach { regions.put(it, atlas.findRegion(it)) } }
        }
        super.init()
        addComponent(defineUpdatablesComponent())
        addComponent(defineSpritesComponent())
        addComponent(defineAnimationsComponent())
        addComponent(AudioComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        spawnProps.put(ConstKeys.CULL_OUT_OF_BOUNDS, false)
        super.onSpawn(spawnProps)

        direction =
            Direction.valueOf(spawnProps.getOrDefault(ConstKeys.DIRECTION, ConstKeys.UP, String::class).uppercase())

        services.events.addListener(this)

        switchTimer.setToEnd()
        state = SwitchGateState.CLOSED
        key = spawnProps.get(ConstKeys.KEY, Int::class)!!
        skin = SpriteSkin.of(TAG, spawnProps, SKINS)
        pushLeft = spawnProps.getOrDefault(PUSH_LEFT, false, Boolean::class)
        waitingForCharge = false

        val rooms = services.levelState.getRooms(reusableRoomsArray)
        rooms.forEach {
            if (it.rectangle.toGameRectangle().overlaps(body.getBounds())) {
                val room = it.name
                overlapRooms.add(room)
            }
        }
        reusableRoomsArray.clear()
    }

    override fun onDestroy() {
        super.onDestroy()
        services.events.removeListener(this)
        overlapRooms.clear()
    }

    override fun onEvent(event: Event) {
        when (event.key) {
            EventType.ACTIVATE_SWITCH -> {
                val key = event.getProperty(ConstKeys.KEY, Int::class)
                if (closed && this.key == key) {
                    if (skin == SpriteSkin.DEFAULT) startOpening()
                    else {
                        waitingForCharge = true
                        wireTimer.reset()
                    }
                }
            }

            EventType.DEACTIVATE_SWITCH -> {
                val key = event.getProperty(ConstKeys.KEY, Int::class)
                if (this.key != key) return
                waitingForCharge = false
                if (open) {
                    state = SwitchGateState.CLOSING
                    switchTimer.reset()

                    requestToPlaySwitchSound()
                    if (pushLeft) pushPlayersLeft()
                }
            }
        }
    }

    private fun startOpening() {
        state = SwitchGateState.OPENING
        switchTimer.reset()

        requestToPlaySwitchSound()
    }

    private fun pushPlayersLeft() = players.forEach {
        val playerBounds = it.body.getBounds()
        if (playerBounds.overlaps(body.getBounds())) it.body.translate(body.getX() - playerBounds.getMaxX(), 0f)
    }

    private fun requestToPlaySwitchSound() {
        val room = services.levelState.currentRoom?.name
        if (!overlapRooms.contains(room)) return
        val sound =
            if (skin == SpriteSkin.DEFAULT) SoundAsset.BOSS_DOOR_SOUND else SoundAsset.MOON_PYLON_GATE_SOUND
        requestToPlaySound(sound, false)
    }

    override fun defineBodyComponent(): BodyComponent {
        val bodyComponent = super.defineBodyComponent()
        bodyComponent.body.preProcess.put(ConstKeys.ON) {
            body.physics.collisionOn = closed
            body.forEachFixture { it.setActive(closed) }
        }
        return bodyComponent
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        if (waitingForCharge) {
            wireTimer.update(delta)
            if (wireTimer.isFinished()) {
                waitingForCharge = false
                startOpening()
            }
        }
        if (state.equalsAny(SwitchGateState.OPENING, SwitchGateState.CLOSING)) {
            switchTimer.update(delta)
            if (switchTimer.isFinished()) state = when (state) {
                SwitchGateState.OPENING -> SwitchGateState.OPEN
                else -> SwitchGateState.CLOSED
            }
        }
    })

    private fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 1))
        val spritesComponent = SpritesComponent(sprite)
        spritesComponent.putPreProcess { _, _ ->
            val width = if (skin == SpriteSkin.DEFAULT) STANDARD_WIDTH else LOCK_WIDTH
            sprite.setSize(width * ConstVals.PPM, 3f * ConstVals.PPM)
            sprite.setOriginCenter()
            sprite.rotation = direction.rotation
            sprite.setCenter(body.getCenter())
            sprite.hidden = state == SwitchGateState.OPEN && skin == SpriteSkin.DEFAULT
        }
        return spritesComponent
    }

    private fun defineAnimationsComponent(): AnimationsComponent {
        val keySupplier: (String?) -> String? = {
            when {
                skin != SpriteSkin.DEFAULT -> LOCK_KEYS[skin][state.ordinal]
                state == SwitchGateState.OPEN -> null
                else -> STANDARD_KEYS[state.ordinal]
            }
        }
        val animations = ObjectMap<String, IAnimation>()
        val standardOpening = STANDARD_KEYS[SwitchGateState.OPENING.ordinal]
        putAnimation(animations, STANDARD_KEYS[SwitchGateState.CLOSED.ordinal])
        putMoveAnimation(animations, standardOpening, STANDARD_FRAME_DUR)
        animations.put(STANDARD_KEYS[SwitchGateState.CLOSING.ordinal], animations[standardOpening].reversed())
        LOCK_KEYS.values().forEach { keys ->
            putAnimation(animations, keys[SwitchGateState.CLOSED.ordinal])
            putAnimation(animations, keys[SwitchGateState.OPEN.ordinal])
            putMoveAnimation(animations, keys[SwitchGateState.OPENING.ordinal], LOCK_FRAME_DUR)
            putMoveAnimation(animations, keys[SwitchGateState.CLOSING.ordinal], LOCK_FRAME_DUR)
        }
        return AnimationsComponent(this, Animator(keySupplier, animations))
    }

    private fun putAnimation(animations: ObjectMap<String, IAnimation>, key: String) =
        animations.put(key, Animation(regions[key]))

    private fun putMoveAnimation(animations: ObjectMap<String, IAnimation>, key: String, frameDuration: Float) =
        animations.put(key, Animation(regions[key], 1, 5, frameDuration, false))
}
