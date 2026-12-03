package com.megaman.maverick.game.entities.items

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.extensions.set
import com.maverick.game.engine.common.extensions.setToDirection
import com.maverick.game.engine.common.interfaces.IDirectional
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.ICullableEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.IScalableGravityEntity
import com.megaman.maverick.game.entities.contracts.ItemEntity
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.special.CartV2
import com.megaman.maverick.game.entities.state.addLavaSink
import com.megaman.maverick.game.entities.utils.getGameCameraCullingLogic
import com.megaman.maverick.game.levels.MaverickLevels
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.utils.extensions.getPositionPoint
import com.megaman.maverick.game.utils.misc.DirectionPositionMapper
import com.megaman.maverick.game.world.body.*

abstract class AbstractItem(services: MegaServices) : MegaGameEntity(services), ItemEntity, IBodyEntity,
    IScalableGravityEntity, ICullableEntity, IDirectional {

    companion object {
        const val TAG = "AbstractItem"

        private const val GRAVITY = 37.5f
        private const val GROUND_GRAV = 1.5f
        private const val MOON_GRAVITY = 15.0f
        private const val WATER_GRAVITY = 15.0f

        private const val VEL_CLAMP = 12f
        private const val MOON_VEL_CLAMP = 2.5f
        private const val WATER_VEL_CLAMP = 2.5f
    }

    override var direction: Direction
        get() = body.direction
        set(value) {
            body.direction = value
        }
    override var gravityScalar = 1f

    protected var gravity = GRAVITY
    protected var velClamp = VEL_CLAMP

    private val cullOnOutOfBounds = getGameCameraCullingLogic(this)

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        super.init()

        addComponent(CullablesComponent())
        addComponent(defineBodyComponent())

        val updatablesComponent = UpdatablesComponent()
        defineUpdatablesComponent(updatablesComponent)
        addComponent(updatablesComponent)
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        putProperty(ConstKeys.ENTITY_KILLED_BY_DEATH_FIXTURE, false)

        direction = Direction.valueOf(
            spawnProps.getOrDefault(ConstKeys.DIRECTION, services.gravity.direction.name, String::class).uppercase()
        )

        val centered = spawnProps.getOrDefault("${ConstKeys.CENTER}_${ConstKeys.POSITION}", false, Boolean::class)
        if (centered) {
            val spawn = when {
                spawnProps.containsKey(ConstKeys.BOUNDS) ->
                    spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getCenter()
                else -> spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
            }
            body.setCenter(spawn)
        } else {
            val position = DirectionPositionMapper.getInvertedPosition(direction)
            val spawn = when {
                spawnProps.containsKey(ConstKeys.BOUNDS) ->
                    spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getPositionPoint(position)
                else -> spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
            }
            body.positionOnPoint(spawn, position)
        }

        val cullOutOfBounds = spawnProps.getOrDefault(ConstKeys.CULL_OUT_OF_BOUNDS, true, Boolean::class)
        when {
            cullOutOfBounds -> {
                cullOnOutOfBounds.reset()
                putCullable(ConstKeys.CULL_OUT_OF_BOUNDS, cullOnOutOfBounds)
            }
            else -> removeCullable(ConstKeys.CULL_OUT_OF_BOUNDS)
        }

        gravity = spawnProps.getOrDefault(
            ConstKeys.GRAVITY,
            when (MaverickLevels.MOON_MAN) {
                services.levelState.currentLevel!! -> MOON_GRAVITY
                else -> GRAVITY
            },
            Float::class
        )
        velClamp = spawnProps.getOrDefault(ConstKeys.CLAMP, VEL_CLAMP, Float::class)
        gravityScalar = spawnProps.getOrDefault("${ConstKeys.GRAVITY}_${ConstKeys.SCALAR}", 1f, Float::class)
    }

    open fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.DYNAMIC)
        body.drawingColor = Color.GRAY

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        val bodyFixture = Fixture(body, FixtureType.BODY, GameRectangle())
        body.addFixture(bodyFixture)

        val itemFixture = Fixture(body, FixtureType.ITEM, GameRectangle())
        body.addFixture(itemFixture)
        itemFixture.drawingColor = Color.PURPLE
        debugShapes.add { itemFixture }

        val waterListenerFixture = Fixture(body, FixtureType.WATER_LISTENER, GameRectangle())
        waterListenerFixture.setReceiver(Receivers.HIT_BY_WATER) {
            body.physics.velocity.setZero()
            gravity = WATER_GRAVITY
            velClamp = WATER_VEL_CLAMP
        }
        body.addFixture(waterListenerFixture)

        val feetFixture =
            Fixture(body, FixtureType.FEET, GameRectangle().setSize(0.5f * ConstVals.PPM, 0.1f * ConstVals.PPM))
        body.addFixture(feetFixture)
        feetFixture.drawingColor = Color.GREEN
        debugShapes.add { feetFixture }

        body.addBlockFilter { block, _ -> isBelowCartTop(block) }

        body.preProcess.put(ConstKeys.DEFAULT) {
            body.physics.gravity
                .setToDirection(direction.getOpposite())
                .scl(if (body.isSensing(BodySense.FEET_ON_GROUND)) GROUND_GRAV else gravity)
                .scl(gravityScalar * ConstVals.PPM.toFloat())

            if (services.levelState.currentLevel!! == MaverickLevels.MOON_MAN) velClamp = MOON_VEL_CLAMP
            body.physics.velocityClamp.set(velClamp * ConstVals.PPM)

            if (body.isSensing(BodySense.FEET_ON_SAND)) whenFeetOnSand()
            if (!body.isSensingAny(BodySense.FEET_ON_GROUND, BodySense.FEET_ON_SAND)) whenInAir()

            (bodyFixture.rawShape as GameRectangle).set(body)
            (itemFixture.rawShape as GameRectangle).set(body)
            (waterListenerFixture.rawShape as GameRectangle).set(body)
            
            feetFixture.offsetFromBodyAttachment.y = -body.getHeight() / 2f
            val shouldStick = !body.isSensing(BodySense.FEET_ON_SAND)
            feetFixture.setReceiver(Receivers.STICK_TO_BLOCK) { _, blockFixture ->
                shouldStick && !isBelowCartTop(blockFixture.getEntity())
            }
        }

        addLavaSink(body)

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body)
    }

    private fun isBelowCartTop(block: IGameEntity) =
        block is CartV2 && body.getY() < block.body.getY() + block.body.getHeight() / 2f

    open fun defineUpdatablesComponent(component: UpdatablesComponent) {
        component.add { direction = services.gravity.direction }
    }

    protected open fun whenFeetOnSand() {
        body.physics.gravityOn = false
        body.physics.velocity.setZero()
    }

    protected open fun whenInAir() {
        body.physics.gravityOn = true
    }

    override fun getType() = EntityType.ITEM
}
