package com.megaman.maverick.game.entities.blocks

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.IDrawableShapesEntity
import com.maverick.game.engine.entities.contracts.IUpdatableEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.maverick.game.engine.ConstKeys
import com.maverick.game.engine.MegaServices
import com.maverick.game.engine.entities.EntityType
import com.maverick.game.engine.entities.contracts.MegaGameEntity
import com.maverick.game.engine.entities.factories.EntityFactories
import com.megaman.maverick.game.entities.factories.impl.BlocksFactory

import com.maverick.game.engine.world.body.BodyComponentCreator
import com.maverick.game.engine.world.body.FixtureType
import com.maverick.game.engine.world.body.getBounds
import com.maverick.game.engine.world.body.getCenter
import com.maverick.game.engine.entities.blocks.Block

open class DynamicBlock(services: MegaServices) : MegaGameEntity(services), IBodyEntity, IUpdatableEntity,
    IDrawableShapesEntity {

    companion object {
        const val TAG = "DynamicBlock"
    }

    private var staticInnerBlock: Block? = null

    override fun getType() = EntityType.SPECIAL

    override fun init(vararg params: Any) {
        super.init()
        addComponent(DrawableShapesComponent(debug = true))
        addComponent(defineUpdatablesComponennt())
        addComponent(defineBodyComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        super.onSpawn(spawnProps)

        val bounds = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!
        body.set(bounds)

        staticInnerBlock = EntityFactories.fetch(EntityType.BLOCK, BlocksFactory.STANDARD) as Block
        val staticInnerBlockProps = props(ConstKeys.BOUNDS pairTo bounds)
        if (spawnProps.containsKey(ConstKeys.BODY_LABELS)) staticInnerBlockProps.put(
            ConstKeys.BODY_LABELS,
            spawnProps.get(ConstKeys.BODY_LABELS)
        )
        if (spawnProps.containsKey(ConstKeys.FIXTURE_LABELS)) staticInnerBlockProps.put(
            ConstKeys.FIXTURE_LABELS,
            spawnProps.get(ConstKeys.FIXTURE_LABELS)
        )
        if (spawnProps.containsKey(ConstKeys.FRICTION_X)) staticInnerBlockProps.put(
            ConstKeys.FRICTION_X,
            spawnProps.get(ConstKeys.FRICTION_X)
        )
        if (spawnProps.containsKey(ConstKeys.FRICTION_Y)) staticInnerBlockProps.put(
            ConstKeys.FRICTION_Y,
            spawnProps.get(ConstKeys.FRICTION_Y)
        )
        staticInnerBlock!!.spawn(staticInnerBlockProps)

        val gravity = spawnProps.getOrDefault(ConstKeys.GRAVITY, Vector2.Zero, Vector2::class)
        body.physics.gravity.set(gravity)
    }

    override fun onDestroy() {
        super.onDestroy()
        staticInnerBlock?.destroy()
        staticInnerBlock = null
    }

    protected open fun defineUpdatablesComponennt() = UpdatablesComponent({
        staticInnerBlock!!.body.setCenter(body.getCenter())
    })

    protected open fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.DYNAMIC)
        addDebugShapeSupplier { body.getBounds() }

        val bodyFixture = Fixture(body, FixtureType.BODY, GameRectangle())
        body.addFixture(bodyFixture)

        body.preProcess.put(ConstKeys.DEFAULT) {
            (bodyFixture.rawShape as GameRectangle).set(body)
        }

        return BodyComponentCreator.create(this, body)
    }
}
