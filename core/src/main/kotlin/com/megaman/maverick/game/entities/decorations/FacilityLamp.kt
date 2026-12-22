package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.AnimatorBuilder
import com.maverick.game.engine.audio.AudioComponent
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.ProcessState
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.extensions.orderedMapOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setBounds
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.entities.contracts.IAudioEntity
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.ICullableEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.IEventListener
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.animations.AnimationDef
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.utils.getStandardEventCullingLogic
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.screens.levels.spawns.SpawnType
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.Receivers
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getEntity
import com.megaman.maverick.game.world.body.setReceiver

class FacilityLamp(services: MegaServices) : MegaGameEntity(services), IBodyEntity, ISpritesEntity, IAnimatedEntity,
    IAudioEntity, ICullableEntity, IEventListener {

    companion object {
        const val TAG = "FacilityLamp"

        private const val PRIORITY = -10

        private const val SMALL_SENSOR_WIDTH = 1f
        private const val STRIP_SENSOR_WIDTH = 2f
        private const val SENSOR_HEIGHT = 1f
        private const val SENSOR_TOP_OFFSET = 0.75f

        private const val MIN_FLICKER_DELAY = 5f
        private const val MAX_FLICKER_DELAY = 14f

        private val animDefs = orderedMapOf(
            LampState.LIT pairTo AnimationDef(1, 4, 0.3f, true),
            LampState.FLICKER pairTo AnimationDef(1, 4, 0.07f, false),
            LampState.CRACK_HIT pairTo AnimationDef(1, 3, 0.07f, false),
            LampState.CRACKED pairTo AnimationDef(1, 4, 0.12f, true),
            LampState.BREAK_HIT pairTo AnimationDef(1, 4, 0.07f, false),
            LampState.OUT pairTo AnimationDef()
        )
        private val animKeys = Array(LampSize.entries.map { size ->
            Array(LampState.entries.map { "${size.name.lowercase()}_${it.name.lowercase()}" }.toTypedArray())
        }.toTypedArray())
        private val regions = ObjectMap<String, TextureRegion>()
    }

    internal enum class LampSize(val sensorWidth: Float) { SMALL(SMALL_SENSOR_WIDTH), STRIP(STRIP_SENSOR_WIDTH) }

    internal enum class LampState { LIT, FLICKER, CRACK_HIT, CRACKED, BREAK_HIT, OUT }

    override val eventKeyMask = objectSetOf<Any>(EventType.LEVEL_RESET)

    internal var state = LampState.LIT
        private set

    private lateinit var size: LampSize
    private lateinit var spawnRoom: String
    private lateinit var sensor: Fixture

    private val bounds = GameRectangle()
    private val stateTimer = Timer()

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.DECORATIONS_2.source)
            for (i in 0 until animKeys.size) {
                val keys = animKeys[i]
                for (j in 0 until keys.size) regions.put(keys[j], atlas.findRegion("$TAG/${keys[j]}"))
            }
        }
        super.init()
        addComponent(AudioComponent())
        addComponent(UpdatablesComponent({ delta -> update(delta) }))
        addComponent(defineBodyComponent())
        addComponent(defineCullablesComponent())
        addComponent(defineSpritesComponent())
        addComponent(defineAnimationsComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        bounds.set(spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!)
        size = LampSize.valueOf(spawnProps.get(ConstKeys.TYPE, String::class)!!.uppercase())
        spawnRoom = spawnProps.get(SpawnType.SPAWN_ROOM, String::class)!!

        body.setSize(size.sensorWidth * ConstVals.PPM, SENSOR_HEIGHT * ConstVals.PPM)
        body.setCenter(
            bounds.getCenter().x,
            bounds.getMaxY() - (SENSOR_TOP_OFFSET + SENSOR_HEIGHT / 2f) * ConstVals.PPM
        )
        (sensor.rawShape as GameRectangle).set(body.getBounds())

        setState(LampState.LIT)
        services.events.addListener(this)
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        services.events.removeListener(this)
    }

    override fun onEvent(event: Event) {
        GameLogger.debug(TAG, "onEvent(): event=$event")
        if (event.key == EventType.LEVEL_RESET) setState(LampState.LIT)
    }

    private fun setState(state: LampState) {
        GameLogger.debug(TAG, "setState(): from=${this.state}, to=$state")
        this.state = state
        val duration = when (state) {
            LampState.LIT -> services.random.nextFloat(MIN_FLICKER_DELAY, MAX_FLICKER_DELAY)
            else -> animDefs[state].durations.sum()
        }
        stateTimer.resetDuration(duration)
    }

    private fun update(delta: Float) {
        val next = when (state) {
            LampState.LIT -> LampState.FLICKER
            LampState.FLICKER -> LampState.LIT
            LampState.CRACK_HIT -> LampState.CRACKED
            LampState.BREAK_HIT -> LampState.OUT
            LampState.CRACKED, LampState.OUT -> return
        }
        stateTimer.update(delta)
        if (stateTimer.isFinished()) setState(next)
    }

    private fun onProjectileHit() {
        when (state) {
            LampState.LIT, LampState.FLICKER -> {
                setState(LampState.CRACK_HIT)
                requestToPlaySound(SoundAsset.DINK_SOUND, false)
            }
            LampState.CRACK_HIT, LampState.CRACKED -> {
                setState(LampState.BREAK_HIT)
                requestToPlaySound(SoundAsset.DINK_SOUND, false)
            }
            LampState.BREAK_HIT, LampState.OUT -> {}
        }
    }

    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)

        sensor = Fixture(body, FixtureType.CONSUMER, GameRectangle())
        sensor.setReceiver(Receivers.FILTER) { it.getType() == FixtureType.PROJECTILE }
        sensor.setReceiver(Receivers.CONSUMER) { processState, fixture ->
            if (processState != ProcessState.BEGIN) return@setReceiver
            GameLogger.debug(TAG, "sensor(): hit by ${fixture.getEntity()}, state=$state")
            onProjectileHit()
        }
        sensor.drawingColor = Color.YELLOW
        body.addFixture(sensor)

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { sensor }
        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body)
    }

    private fun defineCullablesComponent() = CullablesComponent(
        objectMapOf(
            ConstKeys.CULL_EVENTS pairTo getStandardEventCullingLogic(
                this,
                objectSetOf(EventType.PLAYER_READY, EventType.END_ROOM_TRANS, EventType.SET_TO_ROOM_NO_TRANS),
                cull@{ event ->
                    val room = when (event.key) {
                        EventType.PLAYER_READY -> services.levelState.currentRoom?.name
                        else -> event.getProperty(ConstKeys.ROOM, RectangleMapObject::class)!!.name
                    }
                    return@cull room != spawnRoom
                }
            )
        )
    )

    private fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(TAG, GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, PRIORITY)))
        .preProcess { _, sprite -> sprite.setBounds(bounds) }
        .build()

    private fun defineAnimationsComponent() = AnimationsComponentBuilder(this)
        .key(TAG)
        .animator(
            AnimatorBuilder()
                .setKeySupplier { animKeys[size.ordinal][state.ordinal] }
                .applyToAnimations { animations ->
                    for (i in 0 until animKeys.size) animDefs.forEach { entry ->
                        val key = animKeys[i][entry.key.ordinal]
                        val (rows, columns, durations, loop) = entry.value
                        animations.put(key, Animation(regions[key], rows, columns, durations, loop))
                    }
                }
                .build()
        )
        .build()

    override fun getType() = EntityType.DECORATION
}
