package com.megaman.maverick.game.entities.hazards

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.shapes.GameCircle
import com.maverick.game.engine.damage.IDamageableEntity
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.IHazard
import com.megaman.maverick.game.entities.contracts.IOwnable
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getFeetBlocks

/**
 * A joint of a phase 3 fist's tether ([WilyMechFist]), the hazard part only: the fist spawns 4, places them each frame
 * and draws them. As a phase 2 claw joint (`WilyCapsuleTentacleJoint`), it hurts Mega Man on touch and its shield
 * bounces his shots off; it takes no damage.
 */
class WilyMechFistTetherJoint(services: MegaServices) : MegaGameEntity(services), IBodyEntity, IDamagerEntity,
    IHazard, IOwnable<WilyMechFist> {

    companion object {
        const val TAG = "WilyMechFistTetherJoint"
        const val BODY_RADIUS = 0.5f
    }

    override var owner: WilyMechFist? = null

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        super.init(*params)
        addComponent(defineBodyComponent())
    }

    /** @param spawnProps [ConstKeys.OWNER] the fist, [ConstKeys.CENTER] the joint's center in game px. */
    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        owner = spawnProps.get(ConstKeys.OWNER, WilyMechFist::class)!!
        body.setCenter(spawnProps.get(ConstKeys.CENTER, Vector2::class)!!)
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        owner = null
    }

    /**
     * Never hurts Mega Man while he stands on a fist's top plate, his own fist's or the other one's: a tether can hang
     * from the wrist over a fist's top (owner, 2026-12-20: the top is a safe platform in every state).
     */
    override fun canDamage(damageable: IDamageableEntity): Boolean {
        if (damageable !is IBodyEntity) return true
        for (block in damageable.body.getFeetBlocks()) if (block.getProperty(ConstKeys.OWNER) is WilyMechFist)
            return false
        return true
    }

    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(BODY_RADIUS * 2f * ConstVals.PPM)
        body.drawingColor = Color.GRAY

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        val damagerFixture = Fixture(body, FixtureType.DAMAGER, GameCircle().setRadius(BODY_RADIUS * ConstVals.PPM))
        body.addFixture(damagerFixture)
        debugShapes.add { damagerFixture }

        val shieldFixture = Fixture(body, FixtureType.SHIELD, GameCircle().setRadius(BODY_RADIUS * ConstVals.PPM))
        body.addFixture(shieldFixture)
        debugShapes.add { shieldFixture }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))
        return BodyComponentCreator.create(this, body)
    }

    override fun getType() = EntityType.HAZARD
}
