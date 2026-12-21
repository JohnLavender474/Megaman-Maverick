package com.megaman.maverick.game.entities.hazards

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Intersector
import com.badlogic.gdx.math.Rectangle
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.audio.AudioComponent
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.extensions.*
import com.maverick.game.engine.common.interfaces.UpdatePredicate
import com.maverick.game.engine.common.objects.Matrix
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.entities.contracts.IAudioEntity
import com.maverick.game.engine.entities.contracts.IBodyEntity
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
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.entities.decorations.FloatingEmber
import com.megaman.maverick.game.entities.utils.SpriteSkin
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.levels.MaverickLevels
import com.megaman.maverick.game.levels.LevelUtils
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.*
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.defaultDoUpdate
import com.megaman.maverick.game.world.body.getBounds

class RisingLavaRiver(services: MegaServices) : MegaGameEntity(services), IBodyEntity, ISpritesEntity, IAnimatedEntity,
    IAudioEntity, IEventListener {

    companion object {
        const val TAG = "RisingLavaRiver"

        private const val DEFAULT_RISE_SPEED = 1.5f
        private const val DEFAULT_FALL_SPEED = 10f

        private const val DIST_TRIGGER_SPEED_UP = 15f
        private const val RISE_SPEED_UP_SCALAR = 2.5f

        private const val STOP_DELAY = 0.25f

        private const val SHAKE_X = 0f
        private const val SHAKE_Y = 0.005f

        private const val RISE_SHAKE_DELAY = 2f
        private const val FALL_SHAKE_DELAY = 1f

        private const val RISE_SHAKE_DUR = 1f
        private const val RISE_SHAKE_INTERVAL = 0.1f

        private const val EMBER_MIN_DELAY = 0.5f
        private const val EMBER_MAX_DELAY = 0.75f
        private const val EMBER_SPAWN_X_BUFFER = ConstVals.VIEW_WIDTH + 6
        private const val EMBER_SPAWN_Y_BUFFER = ConstVals.VIEW_HEIGHT + 12
        private const val EMBER_CULL_TIME = 3f

        private val FLOW_ANIM = AnimationDef(
            rows = 8,
            cols = 1,
            duration = 0.075f,
            loop = true
        )
        private val LAB_ANIM = AnimationDef(
            rows = 3,
            cols = 1,
            duration = 0.1f,
            loop = true
        )
        private val SKINS = objectSetOf(SpriteSkin.DEFAULT, SpriteSkin.LAB)
        private val regions = ObjectMap<String, TextureRegion>()
    }

    private enum class RisingLavaRiverType { TOP, INNER }

    private enum class RisingLavaRiverState { DORMANT, RISING, STOPPED, FALLING }

    override val eventKeyMask = objectSetOf<Any>(
        EventType.PLAYER_READY,
        EventType.PLAYER_DONE_DYIN,
        EventType.BEGIN_ROOM_TRANS,
        EventType.GATE_INIT_OPENING,
        EventType.END_ROOM_TRANS,
        EventType.SET_TO_ROOM_NO_TRANS
    )

    private val velocity = Vector2()
    private val startPosition = Vector2()
    private val fullBounds = GameRectangle()

    private val tempRect = Rectangle()

    // the lava rises only for a single room; for all other rooms the lava should be lowered and dormant
    private lateinit var riseRoom: String

    private lateinit var deathFixture: Fixture
    private lateinit var state: RisingLavaRiverState

    private val shakeDelay = Timer()
    private val stopDelay = Timer(STOP_DELAY)

    private var riseSpeed = 0f
    private var fallSpeed = 0f

    private var left = false
    private var hidden = true
    private var allowSpeedUp = false

    private val out = Matrix<GameRectangle>()

    private val emberDelay = Timer()

    private var skin = SpriteSkin.DEFAULT

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.HAZARDS_2.source)
            SKINS.forEach { entry ->
                RisingLavaRiverType.entries.forEach {
                    val name = entry.regionName(TAG, it.name.lowercase())
                    regions.put(name, atlas.findRegion(name))
                }
            }
        }
        super.init()
        addComponent(defineUpdatablesComponent())
        addComponent(defineBodyComponent())
        addComponent(AnimationsComponent())
        addComponent(SpritesComponent(
            doUpdateAndDraw = {
                state.equalsAny(
                    RisingLavaRiverState.RISING,
                    RisingLavaRiverState.FALLING,
                    RisingLavaRiverState.STOPPED
                )
            }
        ))
        addComponent(AudioComponent())
    }

    override fun canSpawn(spawnProps: Properties): Boolean {
        val canSpawn = super.canSpawn(spawnProps) &&
            (services.levelState.currentLevel!! != MaverickLevels.INFERNO_MAN ||
                !LevelUtils.isInfernoManLevelFrozen(services.gameState))

        GameLogger.debug(TAG, "canSpawn(): canSpawn=$canSpawn")

        return canSpawn
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        services.events.addListener(this)

        skin = SpriteSkin.of(TAG, spawnProps, SKINS)

        state = RisingLavaRiverState.DORMANT

        val bounds = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!
        fullBounds.set(bounds)
        startPosition.set(bounds.getPosition())
        velocity.setZero()

        riseRoom = spawnProps.get("${ConstKeys.RISE}_${ConstKeys.ROOM}", String::class)!!

        riseSpeed = spawnProps.getOrDefault("${ConstKeys.RISE}_${ConstKeys.SPEED}", DEFAULT_RISE_SPEED, Float::class)
        fallSpeed = spawnProps.getOrDefault("${ConstKeys.FALL}_${ConstKeys.SPEED}", DEFAULT_FALL_SPEED, Float::class)

        left = spawnProps.getOrDefault(ConstKeys.LEFT, false, Boolean::class)
        allowSpeedUp = spawnProps.getOrDefault(
            "${ConstKeys.ALLOW}_${ConstKeys.SPEED}_${ConstKeys.UP}", true, Boolean::class
        )

        val type = RisingLavaRiverType.valueOf(
            spawnProps.get(ConstKeys.TYPE, String::class)!!.uppercase()
        )
        defineDrawables(bounds, type)

        setLavaToDormant()
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()

        services.events.removeListener(this)

        sprites.clear()
        animators.clear()
        clearSpritePreProcess()
    }

    override fun onEvent(event: Event) {
        val key = event.key

        GameLogger.debug(TAG, "onEvent(): event.key=$key")

        when (key) {
            EventType.PLAYER_READY -> {
                val room = services.levelState.currentRoom!!.name
                if (room == riseRoom) setLavaToRising() else setLavaToDormant()
            }
            EventType.PLAYER_DONE_DYIN -> setLavaToDormant()
            EventType.BEGIN_ROOM_TRANS ->
                if (state == RisingLavaRiverState.RISING) {
                    val room = services.levelState.currentRoom!!.name
                    if (room != riseRoom) setLavaToStopped()
                }
            EventType.GATE_INIT_OPENING -> setLavaToStopped()
            EventType.END_ROOM_TRANS, EventType.SET_TO_ROOM_NO_TRANS -> {
                val room = services.levelState.currentRoom!!.name
                if (room == riseRoom) setLavaToRising() else setLavaToDormant()
            }
        }
    }

    private fun defineDrawables(bounds: GameRectangle, type: RisingLavaRiverType) = bounds
        .splitByCellSize(
            8f * ConstVals.PPM,
            (if (type == RisingLavaRiverType.TOP) 1f else 8f) * ConstVals.PPM, out
        )
        .forEach { column, row, _ ->
            val key = "${column}_${row}"

            val sprite = GameSprite(DrawingPriority(DrawingSection.FOREGROUND, 1))
            sprite.setSize(
                8f * ConstVals.PPM,
                (if (type == RisingLavaRiverType.TOP) 1f else 8f) * ConstVals.PPM
            )
            sprites.put(key, sprite)
            putSpritePreProcess(key) { _, _ ->
                val spriteX = fullBounds.getX() + column * 8f * ConstVals.PPM
                val spriteY = fullBounds.getY() + row * (if (type == RisingLavaRiverType.TOP) 1f else 8f) * ConstVals.PPM
                sprite.setPosition(spriteX, spriteY)
                sprite.setFlip(left, false)
                sprite.hidden = hidden
            }

            val animDef = if (skin == SpriteSkin.LAB) LAB_ANIM else FLOW_ANIM
            val animation = Animation(
                regions[skin.regionName(TAG, type.name.lowercase())],
                animDef.rows,
                animDef.cols,
                animDef.durations,
                animDef.loop
            )
            val animator = Animator(animation)
            animator.shouldAnimatePredicate = UpdatePredicate {
                state.equalsAny(
                    RisingLavaRiverState.RISING,
                    RisingLavaRiverState.FALLING,
                    RisingLavaRiverState.STOPPED
                )
            }
            putAnimator(key, sprite, animator)
        }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        when (state) {
            RisingLavaRiverState.RISING -> {
                velocity.set(0f, riseSpeed * ConstVals.PPM)
                if (shouldIncreaseRiseSpeed()) velocity.y *= RISE_SPEED_UP_SCALAR

                emberDelay.update(delta)
                if (emberDelay.isFinished()) {
                    val position = GameObjectPools.fetch(Vector2::class)
                        .setX(fullBounds.getRandomPositionInBounds(services.random).x)
                        .setY(fullBounds.getMaxY())

                    val canSpawnBounds = GameObjectPools.fetch(GameRectangle::class)
                        .setWidth(EMBER_SPAWN_X_BUFFER * ConstVals.PPM)
                        .setHeight(EMBER_SPAWN_Y_BUFFER * ConstVals.PPM)
                        .setCenter(services.gameCamera.getRotatedBounds().getCenter())

                    if (canSpawnBounds.contains(position)) {
                        val ember = MegaEntityFactory.fetch(FloatingEmber::class)!!
                        ember.spawn(
                            props(
                                ConstKeys.POSITION pairTo position,
                                ConstKeys.CULL_TIME pairTo EMBER_CULL_TIME,
                                ConstKeys.COLOR pairTo skin.name
                            )
                        )

                        resetEmberDelay()
                    }
                }

                if (!services.levelState.roomTransition) {
                    shakeDelay.update(delta)
                    if (shakeDelay.isFinished()) {
                        services.events.submitEvent(
                            Event(
                                EventType.SHAKE_CAM, props(
                                    ConstKeys.INTERVAL pairTo RISE_SHAKE_INTERVAL,
                                    ConstKeys.DURATION pairTo RISE_SHAKE_DUR,
                                    ConstKeys.X pairTo SHAKE_X * ConstVals.PPM,
                                    ConstKeys.Y pairTo SHAKE_Y * ConstVals.PPM
                                )
                            )
                        )

                        requestToPlaySound(SoundAsset.QUAKE_SOUND, false)

                        shakeDelay.reset()
                    }
                }
            }
            RisingLavaRiverState.STOPPED -> {
                velocity.setZero()

                stopDelay.update(delta)
                if (stopDelay.isFinished()) {
                    GameLogger.debug(TAG, "update(): stop delay finished")
                    setLavaToFalling()
                }
            }
            RisingLavaRiverState.FALLING -> {
                velocity.set(0f, -fallSpeed * ConstVals.PPM)

                val maxY = body.getMaxY()
                val camY = services.gameCamera.toGameRectangle().getY()
                if (maxY < camY) {
                    GameLogger.debug(TAG, "update(): falling: maxY=$maxY, camY=$camY")
                    setLavaToDormant()
                    return@UpdatablesComponent
                }
            }
            RisingLavaRiverState.DORMANT -> {
                fullBounds.setPosition(startPosition)
                deathFixture.setActive(false)
                velocity.setZero()
                hidden = true
            }
        }

        fullBounds.translate(
            velocity.x * delta,
            velocity.y * delta
        )
        val overlap = Intersector.intersectRectangles(
            services.gameCamera.getRotatedBounds().toGdxRectangle(),
            fullBounds.toGdxRectangle(),
            tempRect
        )
        if (overlap) {
            if (tempRect.height > 2f * ConstVals.PPM) {
                val topY = tempRect.getPositionPoint(Position.TOP_CENTER).y
                tempRect.setHeight(2f * ConstVals.PPM)
                tempRect.setY(topY - 2f * ConstVals.PPM)
            }
            body.set(tempRect)
        }
    })

    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        body.drawingColor = Color.BLUE

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        deathFixture = Fixture(body, FixtureType.DEATH, GameRectangle())
        deathFixture.putProperty(ConstKeys.INSTANT, true)
        body.addFixture(deathFixture)

        body.preProcess.put(ConstKeys.DEATH) {
            (deathFixture.rawShape as GameRectangle).set(body.getBounds())
        }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body, doUpdate = {
            body.defaultDoUpdate() &&
                state.equalsAny(RisingLavaRiverState.RISING, RisingLavaRiverState.FALLING)
        })
    }

    private fun setLavaToRising() {
        GameLogger.debug(TAG, "setLavaToRising()")
        state = RisingLavaRiverState.RISING
        deathFixture.setActive(true)
        hidden = false
        shakeDelay.resetDuration(RISE_SHAKE_DELAY)
        requestToPlaySound(SoundAsset.QUAKE_SOUND, false)
    }

    private fun setLavaToStopped() {
        GameLogger.debug(TAG, "setLavaToStopped()")
        state = RisingLavaRiverState.STOPPED
        velocity.setZero()
        deathFixture.setActive(false)
        hidden = false
        stopDelay.reset()
    }

    private fun setLavaToFalling() {
        GameLogger.debug(TAG, "setLavaToFalling()")
        state = RisingLavaRiverState.FALLING
        velocity.set(0f, -fallSpeed * ConstVals.PPM)
        deathFixture.setActive(false)
        hidden = false
        shakeDelay.resetDuration(FALL_SHAKE_DELAY)
    }

    private fun setLavaToDormant() {
        GameLogger.debug(TAG, "setLavaToDormant()")
        state = RisingLavaRiverState.DORMANT
        fullBounds.setPosition(startPosition)
        body.set(startPosition.x, startPosition.y, 0f, 0f)
        velocity.setZero()
        deathFixture.setActive(false)
        animators.values().forEach { it.reset() }
        hidden = true
    }

    private fun resetEmberDelay() {
        val duration = services.random.nextFloat(EMBER_MIN_DELAY, EMBER_MAX_DELAY)
        emberDelay.resetDuration(duration)
    }

    // TODO: this reads the nearest player, so with 2 players the speed-up can change from frame to frame (item 047e)
    private fun shouldIncreaseRiseSpeed() = allowSpeedUp &&
        targetPlayer.body.getBounds().getY() > fullBounds.getMaxY() + DIST_TRIGGER_SPEED_UP * ConstVals.PPM

    override fun getType() = EntityType.HAZARD
}
