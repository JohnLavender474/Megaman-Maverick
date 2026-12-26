package com.megaman.maverick.game.entities.contracts

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.interfaces.ISizable
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.shapes.IGameShape2D
import com.maverick.game.engine.damage.IDamageableEntity
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.events.IEventListener
import com.maverick.game.engine.world.body.IFixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.world.body.getEntity

abstract class AbstractProjectile(services: MegaServices, override var size: Size = Size.MEDIUM) :
    MegaGameEntity(services), IProjectileEntity, ISpritesEntity, IBossListener, ISizable {

    companion object {
        /** How far a shot gets from a struck shield box before the next box is a new hit: covers a small ledge. */
        private const val SHIELD_HIT_MARGIN = 0.25f * ConstVals.PPM
    }

    override var owner: IGameEntity? = null

    open val canMove: Boolean
        get() = !services.gameCamera.rotating

    protected var onDamageInflictedTo: ((IDamageableEntity) -> Unit)? = null
    protected var movementScalar = 1f

    /** The shield fixtures of the last shield hits; [startsShieldHit] drops each one that the shot has left. */
    private val struckShields = Array<IFixture>()

    /** The course of the shot just before the last shield hit. */
    private val struckCourse = Vector2()

    private val cullOnOutOfGameCam = getCullOnOutOfGameCam()
    private val cullOnEvents = getCullOnEventsCullable()
    private val removeCullOnEvents: () -> Unit = { services.events.removeListener(cullOnEvents) }

    override fun init(vararg params: Any) {
        super.init()
        addComponent(defineBodyComponent())
        addComponent(defineSpritesComponent())
        addComponents(defineProjectileComponents())
    }

    override fun onSpawn(spawnProps: Properties) {
        super.onSpawn(spawnProps)
        struckShields.clear()

        owner = spawnProps.get(ConstKeys.OWNER, IGameEntity::class)
        onDamageInflictedTo = spawnProps.get(ConstKeys.ON_DAMAGE_INFLICTED_TO) as ((IDamageableEntity) -> Unit)?
        movementScalar = spawnProps.getOrDefault("${ConstKeys.MOVEMENT}_${ConstKeys.SCALAR}", 1f, Float::class)

        val cullOutOfBounds = spawnProps.getOrDefault(ConstKeys.CULL_OUT_OF_BOUNDS, true, Boolean::class)
        when {
            cullOutOfBounds -> {
                cullOnOutOfGameCam.timeToCull =
                    spawnProps.getOrDefault(ConstKeys.CULL_TIME, PROJECTILE_DEFAULT_CULL_TIME, Float::class)
                cullOnOutOfGameCam.reset()
                putCullable(ConstKeys.CULL_OUT_OF_BOUNDS, cullOnOutOfGameCam)
            }
            else -> removeCullOnOutOfGameCam()
        }

        val doCullOnEvents = spawnProps.getOrDefault(ConstKeys.CULL_EVENTS, true, Boolean::class)
        when {
            doCullOnEvents -> {
                cullOnEvents.reset()
                putCullable(ConstKeys.CULL_EVENTS, cullOnEvents)
                putProperty(ConstKeys.CULL_EVENTS, cullOnEvents)
                services.events.addListener(cullOnEvents)
                runnablesOnDestroy.put(ConstKeys.CULL_EVENTS, removeCullOnEvents)
            }
            else -> {
                removeCullOnEventCullable()
                val listener = getProperty(ConstKeys.CULL_EVENTS) as IEventListener?
                if (listener != null) services.events.removeListener(listener)
                runnablesOnDestroy.remove(ConstKeys.CULL_EVENTS)
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        owner = null
        struckShields.clear()
    }

    /**
     * A shape made of several shield boxes begins one contact for each box, so without this check one hit would bounce
     * the shot once per box. The boxes of one entity, and of parts with the same owner, count as one shield while the
     * shot is at a box that it struck and flies back from that hit. A shot that the hit did not turn back, such as one
     * that only grazed a thin box, still hits the next box. A shield that is a projectile itself counts on its own.
     */
    override fun startsShieldHit(shieldFixture: IFixture, thisShape: IGameShape2D): Boolean {
        val reach = thisShape.getBoundingRectangle(GameObjectPools.fetch(GameRectangle::class))
        val center = reach.getCenter(GameObjectPools.fetch(Vector2::class))
        reach.setSize(
            width = reach.getWidth() + 2f * SHIELD_HIT_MARGIN,
            height = reach.getHeight() + 2f * SHIELD_HIT_MARGIN
        )
        reach.setCenter(center)
        for (i in struckShields.size - 1 downTo 0) {
            val struck = struckShields[i]
            if (!struck.isActive() || !struck.getShape().overlaps(reach)) struckShields.removeIndex(i)
        }

        val course = straightCourse ?: body.physics.velocity
        val holder = shieldHolder(shieldFixture)
        val sameHit = struckShields.any { it !== shieldFixture && shieldHolder(it) === holder } &&
            course.dot(struckCourse) < 0f
        if (!sameHit) struckCourse.set(course)
        if (!struckShields.contains(shieldFixture, true)) struckShields.add(shieldFixture)
        return !sameHit
    }

    private fun shieldHolder(shieldFixture: IFixture): IGameEntity {
        val entity = shieldFixture.getEntity()
        return if (entity is IOwnable<*> && entity !is IProjectileEntity) entity.owner ?: entity else entity
    }

    override fun onDamageInflictedTo(damageable: IDamageableEntity) {
        onDamageInflictedTo?.invoke(damageable)
    }
}
