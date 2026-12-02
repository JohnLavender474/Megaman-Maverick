package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.ICullableEntity
import com.maverick.game.engine.entities.contracts.IParentEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.ConstKeys
import com.maverick.game.engine.ConstVals
import com.maverick.game.engine.MegaServices
import com.maverick.game.engine.entities.EntityType
import com.maverick.game.engine.entities.MegaEntityFactory
import com.maverick.game.engine.entities.MegaGameEntities
import com.maverick.game.engine.entities.contracts.IHazard
import com.maverick.game.engine.entities.contracts.MegaGameEntity
import com.maverick.game.engine.entities.utils.getGameCameraCullingLogic
import com.maverick.game.engine.utils.extensions.getCenter
import com.maverick.game.engine.world.body.BodyComponentCreator
import com.maverick.game.engine.world.body.getCenter

class FloatingCanHole(services: MegaServices) : MegaGameEntity(services), IBodyEntity, IParentEntity<FloatingCan>,
    ICullableEntity, IHazard {

    companion object {
        const val TAG = "FloatingCanHole"

        private const val SPAWN_DELAY = 1.5f
        private const val DEFAULT_MAX_SPAWNED = 3
        private const val DEFAULT_DROP_ITEM_ON_DEATH = true

        private fun canSpawnFloatingCan() = MegaGameEntities.getOfTag(FloatingCan.TAG).size < 3
    }

    override var children = Array<FloatingCan>()

    private val spawnDelayTimer = Timer(SPAWN_DELAY)

    private var maxToSpawn = DEFAULT_MAX_SPAWNED
    private var dropItemOnDeath = DEFAULT_DROP_ITEM_ON_DEATH

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        super.init()
        addComponent(defineBodyComponent())
        addComponent(defineUpdatablesComponent())
        addComponent(defineCullablesComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        val spawn = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getCenter()
        body.setCenter(spawn)

        spawnDelayTimer.reset()

        maxToSpawn = spawnProps.getOrDefault(ConstKeys.MAX, DEFAULT_MAX_SPAWNED, Int::class)
        dropItemOnDeath =
            spawnProps.getOrDefault(ConstKeys.DROP_ITEM_ON_DEATH, DEFAULT_DROP_ITEM_ON_DEATH, Boolean::class)
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        children.clear()
    }

    private fun spawnFloatingCan() {
        val floatingCan = MegaEntityFactory.fetch(FloatingCan::class)!!
        floatingCan.spawn(
            props(
                ConstKeys.POSITION pairTo body.getCenter(),
                ConstKeys.DROP_ITEM_ON_DEATH pairTo dropItemOnDeath
            )
        )
        children.add(floatingCan)
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        val iter = children.iterator()
        while (iter.hasNext()) {
            val child = iter.next()
            if (!child.existenceState.liveAfterUpdate) iter.remove()
        }

        if (children.size < maxToSpawn) {
            spawnDelayTimer.update(delta)
            if (spawnDelayTimer.isFinished() && canSpawnFloatingCan()) {
                spawnFloatingCan()
                spawnDelayTimer.reset()
            }
        }
    })

    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(ConstVals.PPM.toFloat())
        return BodyComponentCreator.create(this, body)
    }

    private fun defineCullablesComponent(): CullablesComponent {
        val camCullable = getGameCameraCullingLogic(this)
        return CullablesComponent(objectMapOf(ConstKeys.CULL_OUT_OF_BOUNDS pairTo camCullable))
    }

    override fun getType() = EntityType.HAZARD
}
