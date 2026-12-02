package com.megaman.maverick.game.entities.hazards

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.interfaces.IFaceable
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.shapes.GameCircle
import com.maverick.game.engine.common.shapes.GameLine
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.*
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.ICullableEntity
import com.maverick.game.engine.entities.contracts.IMotionEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.motion.MotionComponent
import com.maverick.game.engine.motion.MotionComponent.MotionDefinition
import com.maverick.game.engine.motion.Pendulum
import com.maverick.game.engine.motion.RotatingLine
import com.maverick.game.engine.motion.Trajectory
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.MaverickTextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.IHazard
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.utils.getStandardEventCullingLogic
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.screens.levels.spawns.SpawnType
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.utils.extensions.getRotatedBounds
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getCenter

class Saw(services: MegaServices) : MegaGameEntity(services), IBodyEntity, ISpritesEntity, IMotionEntity,
    ICullableEntity, IDamagerEntity, IHazard, IFaceable {

    companion object {
        const val TAG = "Saw"

        const val PENDULUM_TYPE = "p"
        const val ROTATION_TYPE = "r"
        const val TRAJECTORY_TYPE = "t"

        private var sawRegion: TextureRegion? = null
        private var ringRegion: TextureRegion? = null

        private const val LENGTH = 3f
        private const val ROTATION_SPEED = 2f
        private const val PENDULUM_GRAVITY = 10f
        private const val RING_COUNT = 6
    }

    override lateinit var facing: Facing

    private val out = Vector2()
    private lateinit var spawnRoom: String

    private var type = PENDULUM_TYPE

    private val anchor = Vector2()
    private lateinit var pendulum: Pendulum
    private lateinit var pendulumDefinition: MotionDefinition

    private val rotation = RotatingLine(Vector2(), LENGTH * ConstVals.PPM, ROTATION_SPEED * ConstVals.PPM)
    private lateinit var rotationDefinition: MotionDefinition

    private val trajectorySpawn = Vector2()
    private var trajectory: Trajectory? = null
    private var trajectoryDefinition: MotionDefinition? = null

    private val debugLine = GameLine()

    override fun init(vararg params: Any) {
        super.init()
        GameLogger.debug(TAG, "init()")
        if (sawRegion == null || ringRegion == null) {
            val atlas = services.assets.getTextureAtlas(MaverickTextureAsset.HAZARDS_1.source)
            sawRegion = atlas.findRegion("$TAG/saw")
            ringRegion = atlas.findRegion("$TAG/ring")
        }
        addComponent(MotionComponent())
        addComponent(defineBodyComponent())
        addComponent(defineSpritesCompoent())
        addComponent(defineAnimationsComponent())
        addComponent(defineCullablesComponent())
        addComponent(defineDrawableShapesComponent())

        pendulum = Pendulum(LENGTH * ConstVals.PPM, PENDULUM_GRAVITY * ConstVals.PPM, anchor, 1 / 60f, services.random)
        pendulumDefinition = MotionDefinition(motion = pendulum, function = { value, _ -> body.setCenter(value) })
        rotationDefinition = MotionDefinition(motion = rotation, function = { value, _ -> body.setCenter(value) })

        for (i in 0..RING_COUNT) putSpritePreProcess("ring_$i") { _, sprite ->
            when (type) {
                PENDULUM_TYPE -> {
                    sprite.hidden = services.levelState.roomTransition
                    val distance = (i.toFloat() / RING_COUNT.toFloat()) * pendulum.length
                    val center = pendulum.getPointFromAnchor(distance, GameObjectPools.fetch(Vector2::class))
                    sprite.setCenter(center)
                }
                ROTATION_TYPE -> {
                    sprite.hidden = services.levelState.roomTransition
                    val scale = i.toFloat() / RING_COUNT.toFloat()
                    val center = rotation.getScaledPosition(scale, GameObjectPools.fetch(Vector2::class))
                    sprite.setCenter(center)
                }
                else -> sprite.hidden = true
            }
        }
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        clearMotionDefinitions()

        val bounds = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!

        type = spawnProps.get(ConstKeys.TYPE, String::class)!!.lowercase()
        when (type) {
            PENDULUM_TYPE -> setToPendulum(bounds, spawnProps)
            ROTATION_TYPE -> setToRotation(bounds, spawnProps)
            TRAJECTORY_TYPE -> {
                val trajectory = spawnProps.get(ConstKeys.TRAJECTORY) as String
                setToTrajectory(bounds, trajectory)
            }
        }

        facing = Facing.valueOf(spawnProps.getOrDefault(ConstKeys.FACING, ConstKeys.LEFT, String::class).uppercase())

        spawnRoom = spawnProps.get(SpawnType.SPAWN_ROOM, String::class)!!
    }

    private fun setToPendulum(bounds: GameRectangle, spawnProps: Properties) {
        val length = spawnProps.getOrDefault(ConstKeys.LENGTH, LENGTH, Float::class)
        val gravity = spawnProps.getOrDefault(ConstKeys.GRAVITY, PENDULUM_GRAVITY, Float::class)
        bounds.getCenter(anchor)
        pendulum.length = length * ConstVals.PPM
        pendulum.gravity = gravity * ConstVals.PPM
        pendulum.reset()

        putMotionDefinition(ConstKeys.PENDULUM, pendulumDefinition)
    }

    private fun setToRotation(bounds: GameRectangle, spawnProps: Properties) {
        val length = spawnProps.getOrDefault(ConstKeys.LENGTH, LENGTH, Float::class)
        val startRotation = spawnProps.getOrDefault(ConstKeys.ROTATION, 0f, Float::class)
        val speed = spawnProps.getOrDefault(ConstKeys.SPEED, ROTATION_SPEED, Float::class)
        rotation.set(bounds.getCenter(), length * ConstVals.PPM, speed * ConstVals.PPM, startRotation)

        putMotionDefinition(ConstKeys.ROTATION, rotationDefinition)
    }

    private fun setToTrajectory(bounds: GameRectangle, definitions: String) {
        bounds.getCenter(trajectorySpawn)
        body.setCenter(trajectorySpawn)

        val trajectory = this.trajectory?.set(definitions)
            ?: Trajectory(definitions, ConstVals.PPM).also { this.trajectory = it }
        val definition = trajectoryDefinition ?: MotionDefinition(
            motion = trajectory,
            function = { value, _ -> body.setCenter(value) },
            onReset = { body.setCenter(trajectorySpawn) }
        ).also { trajectoryDefinition = it }

        putMotionDefinition(ConstKeys.TRAJECTORY, definition)
    }

    private fun defineDrawableShapesComponent(): DrawableShapesComponent {
        val debugShapes = Array<() -> IDrawableShape?>()

        debugLine.drawingColor = Color.DARK_GRAY
        debugLine.drawingShapeType = ShapeRenderer.ShapeType.Filled
        debugShapes.add {
            when (type) {
                PENDULUM_TYPE -> debugLine.set(pendulum.anchor, body.getCenter())
                ROTATION_TYPE -> debugLine.set(rotation.getOrigin(out), body.getCenter())
                else -> null
            }
        }

        val circle1 = GameCircle()
        circle1.setRadius(ConstVals.PPM / 8f)
        circle1.drawingShapeType = ShapeRenderer.ShapeType.Filled
        circle1.drawingColor = Color.DARK_GRAY
        debugShapes.add {
            when (type) {
                PENDULUM_TYPE -> circle1.setCenter(pendulum.anchor)
                ROTATION_TYPE -> circle1.setCenter(rotation.getOrigin(out))
                else -> null
            }
        }

        val circle2 = GameCircle()
        circle2.setRadius(ConstVals.PPM / 4f)
        circle2.drawingShapeType = ShapeRenderer.ShapeType.Filled
        circle2.drawingColor = Color.DARK_GRAY
        debugShapes.add { if (type == TRAJECTORY_TYPE) null else circle2.setCenter(body.getCenter()) }

        return DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true)
    }

    private fun defineCullablesComponent() = CullablesComponent(
        objectMapOf(
            ConstKeys.CULL_EVENTS pairTo getStandardEventCullingLogic(
                this,
                objectSetOf(EventType.END_ROOM_TRANS),
                cull@{ event ->
                    val name = event.getProperty(ConstKeys.ROOM, RectangleMapObject::class)!!.name
                    return@cull name != spawnRoom
                }
            )
        )
    )

    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(2.5f * ConstVals.PPM)

        val damagerFixture = Fixture(body, FixtureType.DAMAGER, GameCircle().setRadius(1.25f * ConstVals.PPM))
        body.addFixture(damagerFixture)

        val shieldFixture = Fixture(body, FixtureType.SHIELD, GameCircle().setRadius(1.25f * ConstVals.PPM))
        shieldFixture.putProperty(ConstKeys.DIRECTION, Direction.UP)
        body.addFixture(shieldFixture)

        body.preProcess.put(ConstKeys.DEFAULT) {
            val active = services.gameCamera.getRotatedBounds().overlaps(body.getBounds())
            body.physics.collisionOn = active
            body.forEachFixture { fixture -> fixture.setActive(active) }
        }

        return BodyComponentCreator.create(this, body)
    }

    private fun defineSpritesCompoent(): SpritesComponent {
        val spritesComponent = SpritesComponent()

        val sawSprite = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 10))
        sawSprite.setSize(2.5f * ConstVals.PPM)
        spritesComponent.sprites.put("saw", sawSprite)
        spritesComponent.putPreProcess("saw") { _, _ ->
            sawSprite.hidden = services.levelState.roomTransition
            sawSprite.setPosition(body.getCenter(), Position.CENTER)
            sawSprite.setFlip(isFacing(Facing.LEFT), false)
        }

        for (i in 0..RING_COUNT) {
            val ringSprite = GameSprite(ringRegion!!, DrawingPriority(DrawingSection.PLAYGROUND, 12))
            ringSprite.setSize(0.75f * ConstVals.PPM)
            spritesComponent.sprites.put("ring_$i", ringSprite)
        }

        return spritesComponent
    }

    private fun defineAnimationsComponent(): AnimationsComponent {
        val animation = Animation(sawRegion!!, 1, 2, 0.1f)
        val animator = Animator(animation)
        val animationsComponent = AnimationsComponent()
        animationsComponent.putAnimator("saw", sprites["saw"], animator)
        return animationsComponent
    }

    override fun getType() = EntityType.HAZARD
}
