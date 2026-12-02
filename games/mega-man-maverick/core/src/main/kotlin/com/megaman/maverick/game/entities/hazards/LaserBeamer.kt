package com.megaman.maverick.game.entities.hazards

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.audio.AudioComponent
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.interfaces.IDirectional
import com.maverick.game.engine.common.interfaces.Resettable
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setPosition
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IAudioEntity
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.ICullableEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.entities.direction
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.IEventListener
import com.maverick.game.engine.motion.MotionComponent
import com.maverick.game.engine.motion.RotatingLine
import com.maverick.game.engine.players.forEach
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.MaverickTextureAsset
import com.megaman.maverick.game.difficulty.DifficultyMode
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.contracts.overlapsGameCamera
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.entities.state.inPlay
import com.megaman.maverick.game.entities.utils.SpriteSkin
import com.megaman.maverick.game.entities.utils.getStandardEventCullingLogic
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.players.asPlayer
import com.megaman.maverick.game.screens.levels.spawns.SpawnType
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.utils.extensions.getRotatedBounds
import com.megaman.maverick.game.utils.extensions.getFirstLocalPoint
import com.megaman.maverick.game.utils.extensions.getOrigin
import com.megaman.maverick.game.utils.extensions.getSecondLocalPoint
import com.megaman.maverick.game.utils.misc.DirectionPositionMapper
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getCenter
import kotlin.math.min

class LaserBeamer(services: MegaServices) : MegaGameEntity(services), ISpritesEntity, IBodyEntity,
    ICullableEntity, IAudioEntity, IEventListener, IDirectional, Resettable {

    companion object {
        const val TAG = "LaserBeamer"
        private val SKINS = objectSetOf(SpriteSkin.DEFAULT, SpriteSkin.WILY)

        private const val DEFAULT_SPEED = 1.75f
        private const val DEFAULT_HARD_SPEED = 2f

        private const val DEFAULT_MAX_RADIUS = 20f

        private const val DEFAULT_SWITCH_TIME = 1.25f
        private const val DEFAULT_HARD_SWITCH_TIME = 1f

        private const val MIN_DEGREES = 200f
        private const val MAX_DEGREES = 340f
        private const val INIT_DEGREES = 270f

        private const val UP_SPRITE_OFFSET_Y = -10f / ConstVals.PPM

        private val regions = ObjectMap<SpriteSkin, TextureRegion>()
    }

    override var direction: Direction
        get() = body.direction
        set(value) {
            body.direction = value
        }

    override val eventKeyMask = objectSetOf<Any>(EventType.PLAYER_DONE_DYIN)

    private var laser: Laser? = null
    private val switchTimer = Timer()

    private lateinit var spawnRoom: String
    private val rotatingLine = RotatingLine(Vector2(), 0f, 0f).also { it.line.drawingColor = Color.ORANGE }

    private var clockwise = true
    private var beaming = false
    private var speed = 0f
    private var skin = SpriteSkin.DEFAULT

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) SKINS.forEach { skin ->
            val name = if (skin == SpriteSkin.DEFAULT) TAG else skin.regionName(TAG, TAG)
            regions.put(skin, services.assets.getTextureRegion(MaverickTextureAsset.HAZARDS_1.source, name))
        }
        super.init()
        addComponent(AudioComponent())
        addComponent(MotionComponent())
        addComponent(defineBodyComponent())
        addComponent(defineSpritesComponent())
        addComponent(defineCullablesComponent())
        addComponent(defineUpdatablesComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        services.events.addListener(this)

        skin = SpriteSkin.of(TAG, spawnProps, SKINS)

        direction = Direction.valueOf(
            spawnProps.getOrDefault(ConstKeys.DIRECTION, ConstKeys.UP, String::class).uppercase()
        )

        val spawn = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getCenter()
        body.setCenter(spawn)

        val hardMode = services.gameState.getDifficultyMode() == DifficultyMode.HARD

        val maxRadius = spawnProps.getOrDefault(ConstKeys.RADIUS, DEFAULT_MAX_RADIUS, Float::class) * ConstVals.PPM
        speed = spawnProps.getOrDefault(
            ConstKeys.SPEED, if (hardMode) DEFAULT_HARD_SPEED else DEFAULT_SPEED, Float::class
        )
        rotatingLine.set(spawn, maxRadius, speed * ConstVals.PPM, INIT_DEGREES + direction.rotation)

        spawnRoom = spawnProps.get(SpawnType.SPAWN_ROOM, String::class)!!

        val switchDur = spawnProps.getOrDefault(
            ConstKeys.SWITCH, if (hardMode) DEFAULT_HARD_SWITCH_TIME else DEFAULT_SWITCH_TIME, Float::class
        )
        switchTimer.resetDuration(switchDur)

        clockwise = true

        beaming = false

        laser = MegaEntityFactory.fetch(Laser::class)
        val laserProps = props(
            ConstKeys.OWNER pairTo this,
            "${ConstKeys.FIRST}_${ConstKeys.POINT}" pairTo rotatingLine.line.getFirstLocalPoint(),
            "${ConstKeys.SECOND}_${ConstKeys.POINT}" pairTo rotatingLine.line.getSecondLocalPoint(),
        )
        spawnProps.forEach { key, value ->
            if (key.toString().contains(ConstKeys.IGNORE) || key.toString().contains(ConstKeys.OBSTACLE))
                laserProps.put(key, value)
        }
        if (spawnProps.containsKey("${ConstKeys.LIGHT}_${ConstKeys.KEYS}"))
            laserProps.put(
                "${ConstKeys.LIGHT}_${ConstKeys.KEYS}",
                spawnProps.get("${ConstKeys.LIGHT}_${ConstKeys.KEYS}")
            )
        laser!!.spawn(laserProps)
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()

        services.events.removeListener(this)

        laser?.destroy()
        laser = null
    }

    override fun onEvent(event: Event) {
        GameLogger.debug(TAG, "onEvent(): event=$event")
        if (event.key == EventType.PLAYER_DONE_DYIN) reset()
    }

    override fun reset() {
        // GameLogger.debug(TAG, "reset()")

        beaming = false

        rotatingLine.reset()

        laser?.on = false
        laser?.set(rotatingLine.line)

        switchTimer.reset()
    }

    private fun defineCullablesComponent() = CullablesComponent(
        objectMapOf(
            ConstKeys.CULL_ROOM pairTo getStandardEventCullingLogic(
                this,
                objectSetOf(EventType.BEGIN_ROOM_TRANS),
                predicate@{ event -> return@predicate !event.isProperty(ConstKeys.NAME, spawnRoom) }
            )
        )
    )

    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(ConstVals.PPM.toFloat())
        body.drawingColor = Color.GRAY

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        debugShapes.add { rotatingLine.line }

        val shieldFixture = Fixture(
            body, FixtureType.SHIELD, GameRectangle().setSize(ConstVals.PPM.toFloat(), 0.75f * ConstVals.PPM)
        )
        shieldFixture.offsetFromBodyAttachment.y = 0.5f * ConstVals.PPM
        shieldFixture.putProperty(ConstKeys.DIRECTION, Direction.UP)
        body.addFixture(shieldFixture)
        shieldFixture.drawingColor = Color.BLUE
        debugShapes.add { shieldFixture }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body, doUpdate = { true })
    }

    private fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(TAG, GameSprite(regions[SpriteSkin.DEFAULT]).also { sprite -> sprite.setSize(2f * ConstVals.PPM) })
        .preProcess { _, sprite ->
            sprite.setRegion(regions[skin])
            val position = DirectionPositionMapper.getPosition(direction).opposite()
            sprite.setPosition(rotatingLine.getOrigin(), position)

            when (direction) {
                Direction.UP -> sprite.translateY(UP_SPRITE_OFFSET_Y * ConstVals.PPM)
                else -> {}
            }

            sprite.setOriginCenter()
            sprite.rotation = direction.rotation
        }
        .build()

    private fun soundArea(): GameRectangle {
        val margin = LaserBeamLoop.FAR_TILES * ConstVals.PPM
        val view = services.gameCamera.getRotatedBounds()
        return view.set(
            view.getX() - margin,
            view.getY() - margin,
            view.getWidth() + 2f * margin,
            view.getHeight() + 2f * margin
        )
    }

    private fun nearestLivePlayerDistance(): Float {
        var nearest = Float.MAX_VALUE
        players.forEach { player ->
            if (players.isLive(player)) nearest = min(nearest, laser!!.drawnDistanceTo(player.body.getCenter()))
        }
        return nearest
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent(update@{ delta ->
        if (!beaming) {
            if (targetPlayer.existenceState.liveNow && targetPlayer.inPlay && overlapsGameCamera()) {
                beaming = true
                laser?.on = true
            } else reset()
        }

        laser?.set(rotatingLine.line)

        if (!beaming) return@update

        if (laser!!.drawnBeamOverlaps(soundArea())) LaserBeamLoop.of(services).report(nearestLivePlayerDistance())

        switchTimer.update(delta)
        if (!switchTimer.isFinished()) return@update

        if (switchTimer.isJustFinished()) {
            clockwise = !clockwise

            var speed = this.speed * ConstVals.PPM
            if (clockwise) speed *= -1f

            rotatingLine.speed = speed
        }

        rotatingLine.update(delta)

        if (clockwise && rotatingLine.degrees <= MIN_DEGREES + direction.rotation) {
            rotatingLine.degrees = MIN_DEGREES + direction.rotation
            switchTimer.reset()
        } else if (!clockwise && rotatingLine.degrees >= MAX_DEGREES + direction.rotation) {
            rotatingLine.degrees = MAX_DEGREES + direction.rotation
            switchTimer.reset()
        }
    })

    override fun getType() = EntityType.HAZARD
}
