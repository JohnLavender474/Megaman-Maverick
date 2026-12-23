package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.AnimatorBuilder
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.extensions.*
import com.maverick.game.engine.common.interfaces.IFaceable
import com.maverick.game.engine.common.objects.Loop
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.TimeMarkedRunnable
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setPosition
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
import com.megaman.maverick.game.entities.projectiles.GroundPebble
import com.megaman.maverick.game.entities.utils.FreezableEntityHandler
import com.megaman.maverick.game.lights.LightSourceUtils
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.getPositionPoint
import com.megaman.maverick.game.utils.misc.FacingUtils
import com.megaman.maverick.game.world.body.*

class ScooperPete(services: MegaServices) : AbstractEnemy(services), IFreezableEntity, IAnimatedEntity, IFaceable {

    companion object {
        const val TAG = "ScooperPete"

        private const val IDLE_DUR = 1f

        private const val DIG_DUR = 0.5f
        private const val DIG_FORWARD_TIME = 0.2f
        private const val DIG_FORWARD_OFFSET = 2f / ConstVals.PPM

        private const val THROW_TIME = 0.3f
        private const val THROW_OFFSET_X = 0.8f
        private const val THROW_OFFSET_Y = 0.1f
        private val THROW_IMPULSES = gdxArrayOf(
            Vector2(20f, 2f),
            Vector2(15f, 4f),
            Vector2(10f, 8f),
            Vector2(5f, 12f)
        )
        private const val THROW_IMPULSE_VAR = 1f

        private const val RADIUS = 4
        private const val RADIANCE = 2f

        private val animDefs = orderedMapOf(
            "frozen" pairTo AnimationDef(),
            "idle" pairTo AnimationDef(2, 1, 0.05f, true),
            "dig" pairTo AnimationDef(2, 2, 0.1f, false)
        )
        private val regions = ObjectMap<String, TextureRegion>()
        private val STATE_KEYS = ProspectorJoeState.entries.map { it.name.lowercase() }.toTypedArray()
    }

    private enum class ProspectorJoeState { IDLE, DIG }

    override lateinit var facing: Facing
    private var fixedFacing: Facing? = null

    override var frozen: Boolean
        get() = freezeHandler.isFrozen()
        set(value) {
            freezeHandler.setFrozen(value)
        }

    private val freezeHandler = FreezableEntityHandler(
        this,
        onFrozen = {
            loop.reset()
            stateTimers.values().forEach { it.reset() }
        }
    )

    private val lightSourceKeys = ObjectSet<Int>()

    private val loop = Loop(ProspectorJoeState.entries.toGdxArray())
    private val currentState: ProspectorJoeState
        get() = loop.getCurrent()
    private val stateTimers = orderedMapOf(
        ProspectorJoeState.IDLE pairTo Timer(IDLE_DUR),
        ProspectorJoeState.DIG pairTo Timer(DIG_DUR)
            .addRunnable(TimeMarkedRunnable(THROW_TIME) { throwDirt() })
    )
    private val currentStateTimer: Timer
        get() = stateTimers[currentState]

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.ENEMIES_1.source)
            animDefs.keys().forEach { key -> regions.put(key, atlas.findRegion("$TAG/$key")) }
        }
        super.init()
        addComponent(defineAnimationsComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        val spawn = when {
            spawnProps.containsKey(ConstKeys.POSITION) -> spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
            spawnProps.containsKey(ConstKeys.POSITION_SUPPLIER) ->
                (spawnProps.get(ConstKeys.POSITION_SUPPLIER) as () -> Vector2).invoke()
            else -> spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getPositionPoint(Position.BOTTOM_CENTER)
        }
        body.setBottomCenterToPoint(spawn)

        loop.reset()
        stateTimers.values().forEach { it.reset() }

        fixedFacing = spawnProps.get(ConstKeys.FACING, String::class)?.let { Facing.valueOf(it.uppercase()) }
        updateFacing()

        LightSourceUtils.loadLightSourceKeysFromProps(lightSourceKeys, spawnProps)

        frozen = false
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        lightSourceKeys.clear()
        frozen = false
    }

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add { delta ->
            freezeHandler.update(delta)

            if (frozen) return@add

            if (currentState == ProspectorJoeState.IDLE) updateFacing()

            currentStateTimer.update(delta)
            if (currentStateTimer.isFinished()) {
                loop.next()
                currentStateTimer.reset()
            }

            services.lights.add(
                keys = lightSourceKeys,
                center = body.getCenter(),
                radius = RADIUS * ConstVals.PPM,
                radiance = RADIANCE
            )
        }
    }

    /** With a `facing` spawn property the facing stays fixed, for example where a wall is right behind it. */
    private fun updateFacing() {
        val fixed = fixedFacing
        if (fixed != null) facing = fixed else FacingUtils.setFacingOf(this)
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(ConstVals.PPM.toFloat(), 1.25f * ConstVals.PPM)
        body.drawingColor = Color.GRAY

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(
            this,
            body,
            BodyFixtureDef.of(FixtureType.BODY, FixtureType.DAMAGER, FixtureType.DAMAGEABLE)
        )
    }

    override fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(TAG, GameSprite().also { sprite -> sprite.setSize(2f * ConstVals.PPM) })
        .preProcess { _, sprite ->
            sprite.setFlip(isFacing(Facing.RIGHT), false)
            sprite.hidden = if (invincible) damageBlink else false

            val position = Position.BOTTOM_CENTER
            sprite.setPosition(body.getPositionPoint(position), position)

            val offsetX = when {
                currentState == ProspectorJoeState.DIG && currentStateTimer.time >= DIG_FORWARD_TIME ->
                    DIG_FORWARD_OFFSET
                else -> 0f
            }
            sprite.translateX(offsetX * facing.value * ConstVals.PPM)
        }
        .build()

    private fun defineAnimationsComponent() = AnimationsComponentBuilder(this)
        .key(TAG)
        .animator(
            AnimatorBuilder()
                .setKeySupplier { if (frozen) "frozen" else STATE_KEYS[currentState.ordinal] }
                .applyToAnimations { animations ->
                    animDefs.forEach { entry ->
                        val key = entry.key
                        val (rows, columns, durations, loop) = entry.value
                        animations.put(key, Animation(regions[key], rows, columns, durations, loop))
                    }
                }
                .build()
        )
        .build()

    private fun throwDirt() {
        GameLogger.debug(TAG, "throwDirt()")

        val position = body.getCenter()
            .add(THROW_OFFSET_X * facing.value * ConstVals.PPM, THROW_OFFSET_Y * ConstVals.PPM)

        THROW_IMPULSES.forEach {
            val impulse = GameObjectPools.fetch(Vector2::class)
                .set(it.x * facing.value, it.y)
                .add(services.random.nextFloat(-THROW_IMPULSE_VAR, THROW_IMPULSE_VAR))
                .scl(ConstVals.PPM.toFloat())

            val dirt = MegaEntityFactory.fetch(GroundPebble::class)!!
            dirt.spawn(
                props(
                    ConstKeys.OWNER pairTo this,
                    ConstKeys.IMPULSE pairTo impulse,
                    ConstKeys.POSITION pairTo position
                )
            )
        }

        requestToPlaySound(SoundAsset.DIG_SOUND, false)
    }
}
