package com.megaman.lostmemories.entities.hazards

import com.badlogic.gdx.utils.OrderedMap
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.animations.IAnimator
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.damage.IDamageableEntity
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.ICullableEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.IHazard
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.utils.getGameCameraCullingLogic
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import kotlin.math.min
import kotlin.math.roundToInt

abstract class AbstractMockTimedHazard(services: MegaServices) : MegaGameEntity(services), IBodyEntity,
    ISpritesEntity, IAnimatedEntity, ICullableEntity, IDamagerEntity, IHazard {

    companion object {
        const val TAG = "AbstractMockTimedHazard"
        const val ON_DURATION_KEY = "${ConstKeys.ON}_${ConstKeys.DURATION}"
        const val OFF_DURATION_KEY = "${ConstKeys.OFF}_${ConstKeys.DURATION}"
        const val MAX_SEGMENTS = 8
        private const val DEFAULT_ON_DURATION = 1.5f
        private const val DEFAULT_OFF_DURATION = 2f
        private const val WARN_DURATION = 0.5f
        private const val WARN_ALPHA = 0.35f
        private const val CULL_TIME = 1f
    }

    private enum class MockTimedHazardState { OFF, WARN, ON }

    private lateinit var damagerFixture: Fixture
    private lateinit var state: MockTimedHazardState
    private val cullOnOutOfBounds = getGameCameraCullingLogic(this, CULL_TIME)
    private var onDuration = DEFAULT_ON_DURATION
    private var offDuration = DEFAULT_OFF_DURATION
    private var cycleTime = 0f
    private var segments = 1

    protected abstract fun defineSegmentAnimation(): Animation

    override fun init(vararg params: Any) {
        super.init()
        addComponent(CullablesComponent())
        addComponent(defineBodyComponent())
        addComponent(defineUpdatablesComponent())
        defineDrawables()
    }

    override fun onSpawn(spawnProps: Properties) {
        super.onSpawn(spawnProps)
        val bounds = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!
        segments = (bounds.getHeight() / ConstVals.PPM).roundToInt()
        if (segments < 1 || segments > MAX_SEGMENTS) throw IllegalArgumentException(
            "$TAG: ${this::class.simpleName} (id=${spawnProps.get(ConstKeys.ID)}) is $segments tiles tall; " +
                "draw its map object 1 to $MAX_SEGMENTS tiles tall"
        )
        body.set(bounds)
        onDuration = spawnProps.getOrDefault(ON_DURATION_KEY, DEFAULT_ON_DURATION, Float::class)
        offDuration = spawnProps.getOrDefault(OFF_DURATION_KEY, DEFAULT_OFF_DURATION, Float::class)
        if (onDuration <= 0f || offDuration <= 0f) throw IllegalArgumentException(
            "$TAG: ${this::class.simpleName} (id=${spawnProps.get(ConstKeys.ID)}) has " +
                "$ON_DURATION_KEY=$onDuration and $OFF_DURATION_KEY=$offDuration; set both above 0"
        )
        cycleTime = spawnProps.getOrDefault(ConstKeys.OFFSET, 0f, Float::class) % (onDuration + offDuration)
        updateState()
        cullOnOutOfBounds.reset()
        putCullable(ConstKeys.CULL_OUT_OF_BOUNDS, cullOnOutOfBounds)
    }

    private fun updateState() {
        val warnStart = offDuration - min(WARN_DURATION, offDuration)
        state = when {
            cycleTime < warnStart -> MockTimedHazardState.OFF
            cycleTime < offDuration -> MockTimedHazardState.WARN
            else -> MockTimedHazardState.ON
        }
    }

    override fun canDamage(damageable: IDamageableEntity) = state == MockTimedHazardState.ON

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        cycleTime = (cycleTime + delta) % (onDuration + offDuration)
        updateState()
    })

    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        val damagerBounds = GameRectangle()
        damagerFixture = Fixture(body, FixtureType.DAMAGER, damagerBounds)
        body.addFixture(damagerFixture)
        body.preProcess.put(ConstKeys.DEFAULT) {
            damagerBounds.set(body)
            damagerFixture.setActive(state == MockTimedHazardState.ON)
        }
        return BodyComponentCreator.create(this, body)
    }

    private fun defineDrawables() {
        val sprites = OrderedMap<Any, GameSprite>()
        val animators = OrderedMap<Any, IAnimator>()
        for (index in 0 until MAX_SEGMENTS) {
            val sprite = GameSprite()
            sprite.setSize(ConstVals.PPM.toFloat())
            sprites.put(index, sprite)
            animators.put(index, Animator(defineSegmentAnimation()))
        }
        val spritesComponent = SpritesComponent(sprites)
        for (index in 0 until MAX_SEGMENTS) spritesComponent.putPreProcess(index) { _, sprite ->
            sprite.setPosition(
                body.getX() + (body.getWidth() - ConstVals.PPM) / 2f,
                body.getY() + index * ConstVals.PPM
            )
            sprite.hidden = index >= segments || state == MockTimedHazardState.OFF
            sprite.setAlpha(if (state == MockTimedHazardState.WARN) WARN_ALPHA else 1f)
        }
        addComponent(spritesComponent)
        addComponent(AnimationsComponent(animators, sprites))
    }

    override fun getType() = EntityType.HAZARD
}
