package com.megaman.maverick.game.entities.special

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.entities.contracts.ICullableEntity
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.IBody
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.state.mapObjectId
import com.megaman.maverick.game.entities.utils.getStandardEventCullingLogic
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.weather.ShelterField
import com.megaman.maverick.game.weather.StormCycle
import com.megaman.maverick.game.weather.StormPhase
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.isSensing
import kotlin.math.min

class SandstormZone(services: MegaServices) : MegaGameEntity(services), ICullableEntity {

    companion object {
        const val TAG = "SandstormZone"
        private const val CALM_DURATION = 3f
        private const val TELEGRAPH_DURATION = 1.5f
        private const val GUST_DURATION = 2.5f
        private const val GROUND_PUSH = 7f
        private const val AIR_PUSH = 4f
        private const val RAMP_DURATION = 0.3f
    }

    private val bounds = GameRectangle()
    private val cycle = StormCycle()
    val shelterField = ShelterField()
    val phase: StormPhase
        get() = cycle.phase
    val groundWindVelocityX: Float
        get() = wind.value * groundPush

    private var wind = Facing.LEFT
    private var groundPush = 0f
    private var airPush = 0f

    private val bodyBounds = GameRectangle()
    private val bodyCenter = Vector2()

    private val onPhaseChange: (StormPhase) -> Unit = { phase -> submitPhaseEvent(phase) }

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        super.init()
        addComponent(defineUpdatablesComponent())
        addComponent(CullablesComponent(objectMapOf(ConstKeys.CULL_EVENTS pairTo getStandardEventCullingLogic(this))))
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        bounds.set(spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!)
        wind = when (val direction = spawnProps.getOrDefault(ConstKeys.DIRECTION, ConstKeys.LEFT, String::class)) {
            ConstKeys.LEFT -> Facing.LEFT
            ConstKeys.RIGHT -> Facing.RIGHT
            else -> throw IllegalArgumentException(
                "$TAG (id=$mapObjectId) has ${ConstKeys.DIRECTION}=$direction. " +
                    "Set it to ${ConstKeys.LEFT} or ${ConstKeys.RIGHT}, or remove it for ${ConstKeys.LEFT}."
            )
        }
        groundPush = spawnProps.getOrDefault(ConstKeys.PUSH, GROUND_PUSH, Float::class) * ConstVals.PPM
        airPush = spawnProps.getOrDefault(ConstKeys.AIR_PUSH, AIR_PUSH, Float::class) * ConstVals.PPM
        cycle.reset(
            calm = spawnProps.getOrDefault(ConstKeys.CALM, CALM_DURATION, Float::class),
            telegraph = spawnProps.getOrDefault(ConstKeys.TELEGRAPH, TELEGRAPH_DURATION, Float::class),
            gust = spawnProps.getOrDefault(ConstKeys.GUST, GUST_DURATION, Float::class),
            offset = spawnProps.getOrDefault(ConstKeys.PHASE, 0f, Float::class)
        )
        shelterField.load(services.levelState.tiledMapLoadResult!!.map, bounds, wind)

        submitPhaseEvent(cycle.phase)
    }

    fun contains(point: Vector2) = bounds.contains(point)

    fun getCarryVelocityX(body: IBody): Float {
        if (cycle.phase != StormPhase.GUST) return 0f

        body.getBounds(bodyBounds)
        if (!bounds.contains(bodyBounds.getCenter(bodyCenter))) return 0f
        if (shelterField.isSheltered(bodyBounds)) return 0f

        val push = if (body.isSensing(BodySense.FEET_ON_GROUND)) groundPush else airPush
        val ramp = min(cycle.timeInPhase / RAMP_DURATION, 1f)
        return wind.value * push * ramp
    }

    private fun submitPhaseEvent(phase: StormPhase) {
        GameLogger.debug(TAG, "submitPhaseEvent(): phase=$phase")
        services.events.submitEvent(
            Event(
                EventType.STORM_PHASE,
                props(ConstKeys.ENTITY pairTo this, ConstKeys.PHASE pairTo phase, ConstKeys.DIRECTION pairTo wind)
            )
        )
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        if (!services.levelState.roomTransition) cycle.update(delta, onPhaseChange)
    })

    override fun getType() = EntityType.SPECIAL
}
