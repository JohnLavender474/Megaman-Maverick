package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.AnimatorBuilder
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.orderedMapOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.animations.AnimationDef
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.contracts.AbstractEnemy
import com.megaman.maverick.game.entities.contracts.IFreezableEntity
import com.megaman.maverick.game.entities.contracts.overlapsGameCamera
import com.megaman.maverick.game.entities.explosions.JellyfishShock
import com.megaman.maverick.game.entities.utils.FreezableEntityHandler
import com.megaman.maverick.game.utils.AnimationUtils
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.BodyFixtureDef
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getCenter
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min

class Jellyfish(services: MegaServices) : AbstractEnemy(services, size = Size.MEDIUM), IAnimatedEntity,
    IFreezableEntity {

    companion object {
        const val TAG = "Jellyfish"

        private const val BODY_WIDTH = 1.1f
        private const val BODY_HEIGHT = 1.3f
        private const val SPRITE_SIZE = 2f

        private const val DRIFT_DUR = 1.9f
        private const val CHARGE_DUR = 0.6f
        private const val SHOCK_DUR = 0.5f

        private const val PULSE_INTERVAL = 0.9f
        private const val PULSE_SPEED = 2.5f

        /** The share of its speed that it loses per second. A pulse of speed `v` carries it `v / PULSE_DRAG` at most. */
        private const val PULSE_DRAG = 2.5f

        private val animDefs = orderedMapOf(
            "swim" pairTo AnimationDef(1, 8, PULSE_INTERVAL / 8f, true),
            "charge" pairTo AnimationDef(1, 6, CHARGE_DUR / 6f, false),
            "shock" pairTo AnimationDef(1, 4, 0.05f, true),
            "frozen" pairTo AnimationDef()
        )
        private val regions = ObjectMap<String, TextureRegion>()
    }

    private enum class JellyfishState(val animKey: String) {
        DRIFT("swim"),
        CHARGE("charge"),
        SHOCK("shock")
    }

    override var frozen: Boolean
        get() = freezeHandler.isFrozen()
        set(value) {
            freezeHandler.setFrozen(value)
        }

    private val freezeHandler = FreezableEntityHandler(this, onFrozen = { startDrift() })

    private var state = JellyfishState.DRIFT
    private val driftTimer = Timer(DRIFT_DUR)
    private val chargeTimer = Timer(CHARGE_DUR)
    private val shockTimer = Timer(SHOCK_DUR)
    private val pulseTimer = Timer(PULSE_INTERVAL)

    private val area = GameRectangle()
    private val cullBoundsSupplier: () -> GameRectangle = { area }

    private var shock: JellyfishShock? = null

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.ENEMIES_2.source)
            AnimationUtils.loadRegions(TAG, atlas, animDefs.keys(), regions)
        }
        super.init()
        addComponent(defineAnimationsComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        spawnProps.put("${ConstKeys.CULL}_${ConstKeys.BOUNDS}_${ConstKeys.SUPPLIER}", cullBoundsSupplier)
        super.onSpawn(spawnProps)

        area.set(spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!)
        body.setCenter(area.getCenter(GameObjectPools.fetch(Vector2::class)))

        frozen = false
        startDrift()
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        frozen = false
        endShock()
    }

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add { delta ->
            freezeHandler.update(delta)
            if (frozen) return@add

            body.physics.velocity.scl(exp(-PULSE_DRAG * delta))

            when (state) {
                JellyfishState.DRIFT -> {
                    pulseTimer.update(delta)
                    if (pulseTimer.isFinished()) {
                        pulse()
                        pulseTimer.reset()
                    }

                    driftTimer.update(delta)
                    if (driftTimer.isFinished()) {
                        state = JellyfishState.CHARGE
                        chargeTimer.reset()
                        if (overlapsGameCamera()) requestToPlaySound(SoundAsset.JELLYFISH_CHARGE_SOUND, false)
                    }
                }

                JellyfishState.CHARGE -> {
                    chargeTimer.update(delta)
                    if (chargeTimer.isFinished()) startShock()
                }

                JellyfishState.SHOCK -> {
                    shockTimer.update(delta)
                    if (shockTimer.isFinished()) startDrift()
                }
            }
        }
    }

    private fun startDrift() {
        endShock()
        state = JellyfishState.DRIFT
        driftTimer.reset()
        pulseTimer.setToEnd()
        body.physics.velocity.setZero()
    }

    private fun startShock() {
        state = JellyfishState.SHOCK
        shockTimer.reset()
        body.physics.velocity.setZero()

        val shock = MegaEntityFactory.fetch(JellyfishShock::class)!!
        shock.spawn(props(ConstKeys.OWNER pairTo this, ConstKeys.POSITION pairTo body.getCenter()))
        this.shock = shock
    }

    /** The shock ends by itself too, and its pool can then give it to another owner. */
    private fun endShock() {
        shock?.let { if (it.owner == this && it.existenceState.liveAfterUpdate) it.destroy() }
        shock = null
    }

    private fun pulse() {
        val rangeX = max(0f, (area.getWidth() - body.getWidth()) / 2f)
        val rangeY = max(0f, (area.getHeight() - body.getHeight()) / 2f)
        val toTarget = area.getCenter(GameObjectPools.fetch(Vector2::class))
            .add(services.random.nextFloat(-rangeX, rangeX), services.random.nextFloat(-rangeY, rangeY))
            .sub(body.getCenter())

        val speed = min(PULSE_SPEED * ConstVals.PPM, toTarget.len() * PULSE_DRAG)
        body.physics.velocity.set(toTarget.nor().scl(speed))
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(BODY_WIDTH * ConstVals.PPM, BODY_HEIGHT * ConstVals.PPM)
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        body.drawingColor = Color.GRAY

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body }
        debugShapes.add { area }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(
            this,
            body,
            BodyFixtureDef.of(FixtureType.BODY, FixtureType.DAMAGER, FixtureType.DAMAGEABLE)
        )
    }

    override fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 1))
        sprite.setSize(SPRITE_SIZE * ConstVals.PPM)
        val component = SpritesComponent(TAG pairTo sprite)
        component.putPreProcess(TAG) { _, _ ->
            sprite.setCenter(body.getCenter())
            sprite.hidden = damageBlink
        }
        return component
    }

    private fun defineAnimationsComponent() = AnimationsComponentBuilder(this)
        .key(TAG)
        .animator(
            AnimatorBuilder()
                .setKeySupplier { if (frozen) "frozen" else state.animKey }
                .applyToAnimations { animations -> AnimationUtils.loadAnimationDefs(animDefs, animations, regions) }
                .build()
        )
        .build()
}
