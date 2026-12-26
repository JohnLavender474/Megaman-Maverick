package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.animations.IAnimation
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.interfaces.IFaceable
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.SmoothOscillationTimer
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
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.damage.dmgNeg
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.contracts.AbstractEnemy
import com.megaman.maverick.game.entities.contracts.IFreezableEntity
import com.megaman.maverick.game.entities.contracts.overlapsGameCamera
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.entities.factories.EntityFactories
import com.megaman.maverick.game.entities.factories.impl.ExplosionsFactory
import com.megaman.maverick.game.entities.hazards.SmallIceCube
import com.megaman.maverick.game.entities.projectiles.EnemyShot
import com.megaman.maverick.game.entities.projectiles.Fireball
import com.megaman.maverick.game.entities.utils.FreezableEntityHandler
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.utils.extensions.getPositionPoint
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.BodyFixtureDef
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getPositionPoint
import java.util.*

class DemonMet(services: MegaServices) : AbstractEnemy(services, size = Size.SMALL), IFreezableEntity, IAnimatedEntity, IFaceable {

    companion object {
        const val TAG = "DemonMet"
        private const val STAND_DUR = 0.25f
        private const val FIRE_DELAY = 1.5f
        private const val FLY_SPEED = 5f
        private const val FIRE_PELLET_COUNT = 3
        private const val FIRE_PELLET_ANGLE_OFFSET = 5f
        private const val FIRE_SPEED = 10f
        private const val ANGEL_FLY_Y_IMPULSE = 10f
        private const val ANGEL_FLY_Y_MAX_SPEED = 10f
        private const val X_OSCILLATION_DUR = 2f
        private const val X_OSCILLATION = 1.75f
        private const val ALPHA_OSCILLATION_DUR = 0.5f
        private val regions = ObjectMap<String, TextureRegion>()
        private val STATE_KEYS = DemonMetState.entries.map { it.name.lowercase() }.toTypedArray()
    }

    private enum class DemonMetState { STAND, FLY, ANGEL }

    override lateinit var facing: Facing

    override var frozen: Boolean
        get() = freezeHandler.isFrozen()
        set(value) {
            freezeHandler.setFrozen(value)
        }

    private val freezeHandler = FreezableEntityHandler(
        this,
        onFrozen = { state = DemonMetState.FLY }
    )

    private val standTimer = Timer(STAND_DUR)
    private val fireTimer = Timer(FIRE_DELAY)

    private val alphaOscillation = SmoothOscillationTimer(ALPHA_OSCILLATION_DUR, 0.5f, 0.75f)
    private val xOscillation = SmoothOscillationTimer(X_OSCILLATION_DUR, -1f, 1f)

    private lateinit var state: DemonMetState

    private val target = Vector2()
    private val targetsPQ = PriorityQueue { o1: Vector2, o2: Vector2 ->
        val d1 = o1.dst2(targetPlayer.body.getCenter())
        val d2 = o2.dst2(targetPlayer.body.getCenter())
        d1.compareTo(d2)
    }
    private var targetReached = false
    private var exploded = false

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        damageOverrides.put(Fireball::class, null)
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.ENEMIES_2.source)
            DemonMetState.entries.forEach {
                val key = it.name.lowercase()
                regions.put(key, atlas.findRegion("$TAG/$key"))
            }
            regions.put("frozen", atlas.findRegion("$TAG/frozen"))
        }
        super.init()
        addComponent(defineAnimationsComponent())
        damageOverrides.put(SmallIceCube::class, dmgNeg(15))
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        val spawn = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getPositionPoint(Position.BOTTOM_CENTER)
        body.setBottomCenterToPoint(spawn)

        spawnProps.forEach { key, value ->
            if (key.toString().contains(ConstKeys.TARGET) && value is RectangleMapObject)
                targetsPQ.add(value.rectangle.getCenter())
        }
        check(!targetsPQ.isEmpty()) {
            "$TAG (id=${spawnProps.get(ConstKeys.ID)}) has no '${ConstKeys.TARGET}' property. Add one to the map object."
        }
        target.set(targetsPQ.poll())
        targetsPQ.clear()
        targetReached = false

        state = DemonMetState.STAND
        facing = if (targetPlayer.body.getX() < body.getX()) Facing.LEFT else Facing.RIGHT

        standTimer.reset()
        fireTimer.reset()
        xOscillation.reset()
        alphaOscillation.reset()

        exploded = false

        frozen = false
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        frozen = false
    }

    override fun onHealthDepleted() {
        body.physics.velocity.x = 0f
        state = DemonMetState.ANGEL
        if (!exploded) {
            explode()
            exploded = true
        }
    }

    private fun explode() {
        val explosion = EntityFactories.fetch(EntityType.EXPLOSION, ExplosionsFactory.MAGMA_EXPLOSION)!!
        explosion.spawn(props(ConstKeys.OWNER pairTo this, ConstKeys.POSITION pairTo body.getCenter()))
    }

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add { delta ->
            freezeHandler.update(delta)

            if (frozen) {
                body.physics.velocity.setZero()
                return@add
            }

            if (state != DemonMetState.ANGEL) {
                fireTimer.update(delta)
                if (fireTimer.isFinished()) {
                    fire()
                    fireTimer.reset()
                }
            }

            when (state) {
                DemonMetState.STAND -> {
                    facing = if (targetPlayer.body.getX() < body.getX()) Facing.LEFT else Facing.RIGHT

                    standTimer.update(delta)
                    if (standTimer.isFinished()) state = DemonMetState.FLY
                }
                DemonMetState.FLY -> {
                    facing = if (targetPlayer.body.getX() < body.getX()) Facing.LEFT else Facing.RIGHT

                    if (!targetReached && body.getCenter().epsilonEquals(target, 0.1f * ConstVals.PPM)) {
                        targetReached = true
                        target.set(body.getCenter())
                    }

                    if (targetReached) {
                        body.physics.velocity.y = 0f
                        xOscillation.update(delta)
                        body.physics.velocity.x = xOscillation.getValue() * X_OSCILLATION * ConstVals.PPM
                    } else {
                        val trajectory = GameObjectPools.fetch(Vector2::class)
                            .set(target)
                            .sub(body.getCenter())
                            .nor()
                            .scl(FLY_SPEED * ConstVals.PPM)
                        body.physics.velocity.set(trajectory)
                    }
                }
                DemonMetState.ANGEL -> {
                    if (body.physics.velocity.y < ANGEL_FLY_Y_MAX_SPEED * ConstVals.PPM)
                        body.physics.velocity.y += ANGEL_FLY_Y_IMPULSE * ConstVals.PPM * delta
                    else body.physics.velocity.y = ANGEL_FLY_Y_MAX_SPEED * ConstVals.PPM
                }
            }
        }
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(ConstVals.PPM.toFloat())
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        body.preProcess.put(ConstKeys.DEFAULT) {
            body.forEachFixture { it.setActive(state != DemonMetState.ANGEL) }
        }
        val debugShapes = Array<() -> IDrawableShape?>()
        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))
        return BodyComponentCreator.create(
            this, body, BodyFixtureDef.of(FixtureType.BODY, FixtureType.DAMAGER, FixtureType.DAMAGEABLE)
        )
    }

    override fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 4))
        sprite.setSize(2f * ConstVals.PPM)
        val component = SpritesComponent(sprite)
        component.putPreProcess { delta, _ ->
            sprite.setCenter(body.getCenter())
            sprite.setFlip(isFacing(Facing.RIGHT), false)
            sprite.hidden = damageBlink
            val alpha = if (state == DemonMetState.ANGEL) {
                alphaOscillation.update(delta)
                alphaOscillation.getValue()
            } else 1f
            sprite.setAlpha(alpha)
        }
        return component
    }

    private fun defineAnimationsComponent(): AnimationsComponent {
        val keySupplier: (String?) -> String? = { if (frozen) "frozen" else STATE_KEYS[state.ordinal] }
        val animations = objectMapOf<String, IAnimation>(
            "frozen" pairTo Animation(regions["frozen"]),
            "stand" pairTo Animation(regions["stand"]),
            "fly" pairTo Animation(regions["fly"], 2, 2, 0.1f, true),
            "angel" pairTo Animation(regions["angel"], 2, 2, 0.1f, true)
        )
        val animator = Animator(keySupplier, animations)
        return AnimationsComponent(this, animator)
    }

    private fun fire() {
        for (i in 0 until FIRE_PELLET_COUNT) {
            val impulse = targetPlayer.body.getCenter().sub(body.getCenter()).nor().scl(FIRE_SPEED * ConstVals.PPM)
            when (i) {
                0 -> impulse.rotateDeg(-FIRE_PELLET_ANGLE_OFFSET)
                2 -> impulse.rotateDeg(FIRE_PELLET_ANGLE_OFFSET)
            }

            val spawn = body.getPositionPoint(Position.BOTTOM_CENTER)
                .add(0.1f * ConstVals.PPM * facing.value, 0.25f * ConstVals.PPM)

            val firePellet = MegaEntityFactory.fetch(EnemyShot::class)!!
            firePellet.spawn(
                props(
                    ConstKeys.TYPE pairTo EnemyShot.Kind.FIRE_PELLET,
                    ConstKeys.POSITION pairTo spawn,
                    ConstKeys.TRAJECTORY pairTo impulse
                )
            )
        }

        if (overlapsGameCamera()) requestToPlaySound(SoundAsset.WHIP_SOUND, false)
    }
}
