package com.megaman.maverick.game.entities.special

import com.badlogic.gdx.graphics.Color
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.ICullableEntity
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.IGravityChangeZone
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.decorations.GravitySwitchAura
import com.megaman.maverick.game.entities.utils.SpriteSkin
import com.megaman.maverick.game.entities.utils.getGameCameraCullingLogic
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getBounds

class GravityChange(services: MegaServices) : MegaGameEntity(services), IBodyEntity, ICullableEntity,
    IGravityChangeZone {

    private lateinit var gravityChangeFixture: Fixture

    override fun getType() = EntityType.SPECIAL

    override fun init(vararg params: Any) {
        super.init()
        addComponent(defineBodyComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        super.onSpawn(spawnProps)

        val bounds = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!
        body.set(bounds)
        (gravityChangeFixture.rawShape as GameRectangle).set(bounds)

        if (spawnProps.containsKey(ConstKeys.GRAVITY)) {
            val gravityScalar = spawnProps.getOrDefault(ConstKeys.GRAVITY, 1f, Float::class)
            setGravityScalar(gravityScalar)
        } else removeGravityScalar()

        if (spawnProps.containsKey(ConstKeys.DIRECTION)) {
            spawnProps.get(ConstKeys.DIRECTION).let { direction ->
                if (direction is String)
                    setGravityDirection(Direction.valueOf(direction.uppercase()))
                else if (direction is Direction)
                    setGravityDirection(direction)
            }
        } else removeGravityDirection()

        val cull = spawnProps.getOrDefault(ConstKeys.CULL, true, Boolean::class)
        if (cull) addComponent(createCullablesComponent()) else removeComponent(CullablesComponent::class)
    }

    override fun onPlayerGravityChanged() = GravitySwitchAura.spawnAtPlayers(players, SpriteSkin.DEFAULT)

    private fun setGravityScalar(scalar: Float) {
        gravityChangeFixture.putProperty(ConstKeys.GRAVITY, scalar)
    }

    private fun removeGravityScalar() {
        gravityChangeFixture.removeProperty(ConstKeys.GRAVITY)
    }

    private fun setGravityDirection(direction: Direction) {
        gravityChangeFixture.putProperty(ConstKeys.DIRECTION, direction)
        body.drawingColor = when (direction) {
            Direction.UP -> Color.GREEN
            Direction.DOWN -> Color.RED
            Direction.LEFT -> Color.YELLOW
            Direction.RIGHT -> Color.CYAN
        }
    }

    private fun removeGravityDirection() {
        gravityChangeFixture.removeProperty(ConstKeys.DIRECTION)
        body.drawingColor = Color.WHITE
    }

    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        gravityChangeFixture = Fixture(body, FixtureType.GRAVITY_CHANGE, GameRectangle())
        body.addFixture(gravityChangeFixture)
        addComponent(DrawableShapesComponent(debugShapeSuppliers = gdxArrayOf({ body.getBounds() }), debug = true))
        return BodyComponentCreator.create(this, body)
    }

    private fun createCullablesComponent(): CullablesComponent {
        val cullOnOutOfBounds = getGameCameraCullingLogic(this)
        return CullablesComponent(objectMapOf(ConstKeys.CULL_OUT_OF_BOUNDS pairTo cullOnOutOfBounds))
    }
}
