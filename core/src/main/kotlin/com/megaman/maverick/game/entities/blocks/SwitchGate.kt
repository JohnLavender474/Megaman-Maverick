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
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.interfaces.IDirectional
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.entities.contracts.IAudioEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.IEventListener
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.BodyComponent
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.sensors.Gate.GateType
import com.megaman.maverick.game.entities.utils.SpriteSkin
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.utils.extensions.toGameRectangle
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getCenter

class SwitchGate(services: MegaServices) : Block(services), ISpritesEntity, IAnimatedEntity, IEventListener,
    IAudioEntity, IDirectional {

    companion object {
        const val TAG = "SwitchGate"
        private const val SWITCH_DUR = 0.5f
        private const val STANDARD_FRAME_DUR = 0.125f
        private const val MOON_FRAME_DUR = 0.1f
        private val SKINS = objectSetOf(SpriteSkin.DEFAULT, SpriteSkin.MOON)
        private val STANDARD_PREFIX = GateType.STANDARD.name.lowercase()
        private val STANDARD_KEYS = stateKeys(STANDARD_PREFIX)
        private val MOON_KEYS = stateKeys(ConstKeys.MOON)
        private val REGION_KEYS = arrayOf(
            "$STANDARD_PREFIX/closed",
            "$STANDARD_PREFIX/opening",
            "${ConstKeys.MOON}/closed",
            "${ConstKeys.MOON}/opening",
            "${ConstKeys.MOON}/open"
        )
        private val regions = ObjectMap<String, TextureRegion>()

        private fun stateKeys(prefix: String) =
            SwitchGateState.entries.map { "$prefix/${it.name.lowercase()}" }.toTypedArray()
    }

    private enum class SwitchGateState { OPENING, OPEN, CLOSING, CLOSED }

    override val eventKeyMask = objectSetOf<Any>(EventType.ACTIVATE_SWITCH, EventType.DEACTIVATE_SWITCH)
    override lateinit var direction: Direction

    private val switchTimer = Timer(SWITCH_DUR)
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
            REGION_KEYS.forEach { regions.put(it, atlas.findRegion(it)) }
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
                    state = SwitchGateState.OPENING
                    switchTimer.reset()

                    requestToPlaySwitchSound()
                }
            }

            EventType.DEACTIVATE_SWITCH -> {
                val key = event.getProperty(ConstKeys.KEY, Int::class)
                if (open && this.key == key) {
                    state = SwitchGateState.CLOSING
                    switchTimer.reset()

                    requestToPlaySwitchSound()
                }
            }
        }
    }

    private fun requestToPlaySwitchSound() {
        val room = services.levelState.currentRoom?.name
        if (!overlapRooms.contains(room)) return
        val sound =
            if (skin == SpriteSkin.MOON) SoundAsset.MOON_PYLON_GATE_SOUND else SoundAsset.BOSS_DOOR_SOUND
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
        sprite.setSize(2f * ConstVals.PPM, 3f * ConstVals.PPM)
        val spritesComponent = SpritesComponent(sprite)
        spritesComponent.putPreProcess { _, _ ->
            sprite.setOriginCenter()
            sprite.rotation = direction.rotation
            sprite.setCenter(body.getCenter())
            sprite.hidden = state == SwitchGateState.OPEN && skin != SpriteSkin.MOON
        }
        return spritesComponent
    }

    private fun defineAnimationsComponent(): AnimationsComponent {
        val keySupplier: (String?) -> String? = {
            when {
                skin == SpriteSkin.MOON -> MOON_KEYS[state.ordinal]
                state == SwitchGateState.OPEN -> null
                else -> STANDARD_KEYS[state.ordinal]
            }
        }
        val animations = ObjectMap<String, IAnimation>()
        putMoveAnimations(animations, STANDARD_PREFIX, STANDARD_FRAME_DUR)
        putMoveAnimations(animations, ConstKeys.MOON, MOON_FRAME_DUR)
        animations.put("${ConstKeys.MOON}/open", Animation(regions["${ConstKeys.MOON}/open"]))
        return AnimationsComponent(this, Animator(keySupplier, animations))
    }

    private fun putMoveAnimations(animations: ObjectMap<String, IAnimation>, prefix: String, frameDuration: Float) {
        val opening = regions["$prefix/opening"]
        animations.put("$prefix/closed", Animation(regions["$prefix/closed"]))
        animations.put("$prefix/opening", Animation(opening, 1, 5, frameDuration, false))
        animations.put("$prefix/closing", Animation(opening, 1, 5, frameDuration, false).reversed())
    }
}
