package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.AnimatorBuilder
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.ProcessState
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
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
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.contracts.AbstractEnemy
import com.megaman.maverick.game.entities.contracts.EnemyDeathEffect
import com.megaman.maverick.game.entities.contracts.IOwnable
import com.megaman.maverick.game.entities.special.BugZapper
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.Receivers
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getCenter
import com.megaman.maverick.game.world.body.getEntity
import com.megaman.maverick.game.world.body.isSensing
import com.megaman.maverick.game.world.body.setReceiver

/**
 * One mosquito of the swarm of a [BugZapper], which spawns it, lures it into its tube and removes it. A zapped
 * mosquito falls and shocks until [SHOCK_TIME] ends.
 *
 * Trap: it has no `DAMAGEABLE`, `BODY` or `SHIELD` fixture, because a player shot that touches one of these can end.
 * A `CONSUMER` fixture reads the `DAMAGER` fixtures instead, so each shot kills it and flies on.
 */
class Mosquito(services: MegaServices) : AbstractEnemy(services, size = Size.SMALL), IAnimatedEntity,
    IOwnable<BugZapper> {

    companion object {
        const val TAG = "Mosquito"
        const val SHOCK_TIME = 0.75f
        private const val FLY = "fly"
        private const val ZAPPED = "zapped"
        private const val BURNT = "burnt"
        private const val POP = "pop"
        private const val BURNT_TIME = 0.3f
        private const val POP_FRAMES = 3
        private const val POP_FRAME_TIME = 0.05f
        private const val POP_TIME = POP_FRAMES * POP_FRAME_TIME
        private const val SPRITE_SIZE = 0.75f
        private const val BODY_SIZE = 0.25f
        private const val SHOT_AREA_SIZE = 0.5f
        private const val FEET_HEIGHT = 0.1f
        private const val FOLLOW_RATE = 10f
        private const val MAX_FLY_SPEED = 8f
        private const val LURE_SPEED = 4f
        private const val TUBE_TOUCH_DISTANCE = 0.1f
        private const val GRAVITY = -30f
        private const val MAX_FALL_SPEED = 10f
        private val REGION_NAMES = gdxArrayOf(FLY, ZAPPED, BURNT, POP)
        private val regions = ObjectMap<String, TextureRegion>()
    }

    private enum class MosquitoState(val animationKey: String) {
        FLYING(FLY),
        LURED(FLY),
        SHOCKED(ZAPPED),
        FALLING_BURNT(BURNT),
        POPPED(POP)
    }

    override var owner: BugZapper? = null

    val isFlying: Boolean
        get() = state == MosquitoState.FLYING && existenceState.liveAfterUpdate
    val isShocked: Boolean
        get() = state == MosquitoState.SHOCKED

    private val falls: Boolean
        get() = state == MosquitoState.SHOCKED || state == MosquitoState.FALLING_BURNT
    private val hurtsAndCanBeShot: Boolean
        get() = state == MosquitoState.FLYING || state == MosquitoState.LURED || state == MosquitoState.SHOCKED

    private val flight = MosquitoFlight()
    private val flightCenter = Vector2()
    private val lurePoint = Vector2()
    private val shockTimer = Timer(SHOCK_TIME)
    private val burntTimer = Timer(BURNT_TIME)
    private val popTimer = Timer(POP_TIME)
    private var state = MosquitoState.FLYING

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) REGION_NAMES.forEach { name ->
            val region = services.assets.getTextureRegion(
                atlas = TextureAsset.PUMPWORKS.source,
                region = "$TAG/$name"
            )
            regions.put(name, region)
        }
        super.init()
        addComponent(defineAnimationsComponent())
        canDamagePredicates.add { hurtsAndCanBeShot && !services.levelState.roomTransition }
    }

    override fun onSpawn(spawnProps: Properties) {
        spawnProps.put(ConstKeys.CULL_OUT_OF_BOUNDS, false)
        spawnProps.put(ConstKeys.CULL_EVENTS, false)
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        owner = spawnProps.get(ConstKeys.OWNER, BugZapper::class)!!
        flightCenter.set(spawnProps.get(ConstKeys.CENTER, Vector2::class)!!)
        flight.reset(
            reach = spawnProps.get(ConstKeys.RADIUS, Vector2::class)!!,
            random = services.random
        )
        state = MosquitoState.FLYING
        body.setCenter(flightTarget())
        body.physics.velocity.setZero()
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        owner?.onMosquitoGone(this)
        owner = null
    }

    fun lure(point: Vector2) {
        lurePoint.set(point)
        state = MosquitoState.LURED
    }

    fun isInTube() =
        state == MosquitoState.LURED && body.getCenter().dst(lurePoint) <= TUBE_TOUCH_DISTANCE * ConstVals.PPM

    fun zap() {
        GameLogger.debug(TAG, "zap()")
        state = MosquitoState.SHOCKED
        shockTimer.reset()
        body.physics.velocity.setZero()
    }

    override fun canBeDamagedBy(damager: IDamagerEntity) = hurtsAndCanBeShot && super.canBeDamagedBy(damager)

    override fun editDamageFrom(damager: IDamagerEntity, baseDamage: Int) = ConstVals.MAX_HEALTH

    override fun onDamaged(damager: IDamagerEntity, damage: Int) {
        super.onDamaged(damager, damage)
        pop()
    }

    /** The end of the pop destroys the mosquito, not the empty health bar. */
    override fun onHealthDepleted() {
        onHealthDepletedCallbacks.forEach { it.invoke() }
        pop()
    }

    override fun collectDeathEffects(out: ObjectSet<EnemyDeathEffect>) {}

    private fun pop() {
        if (state == MosquitoState.POPPED) return
        state = MosquitoState.POPPED
        popTimer.reset()
    }

    private fun flightTarget() = flight.getOffset(GameObjectPools.fetch(Vector2::class)).add(flightCenter)

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add { delta ->
            if (falls && body.isSensing(BodySense.FEET_ON_GROUND)) {
                destroy()
                return@add
            }

            when (state) {
                MosquitoState.FLYING -> flight.update(delta)
                MosquitoState.LURED -> {}
                MosquitoState.SHOCKED -> {
                    shockTimer.update(delta)
                    if (shockTimer.isFinished()) {
                        state = MosquitoState.FALLING_BURNT
                        burntTimer.reset()
                    }
                }
                MosquitoState.FALLING_BURNT -> {
                    burntTimer.update(delta)
                    if (burntTimer.isFinished()) destroy()
                }
                MosquitoState.POPPED -> {
                    popTimer.update(delta)
                    if (popTimer.isFinished()) destroy()
                }
            }
        }
    }

    private fun flyTo(target: Vector2, maxSpeed: Float) {
        val velocity = GameObjectPools.fetch(Vector2::class)
            .set(target)
            .sub(body.getCenter())
            .scl(FOLLOW_RATE)
            .limit(maxSpeed * ConstVals.PPM)
        body.physics.velocity.set(velocity)
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.DYNAMIC)
        body.setSize(BODY_SIZE * ConstVals.PPM)
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        body.physics.gravity.set(0f, GRAVITY * ConstVals.PPM)
        body.physics.velocityClamp.set(MAX_FALL_SPEED * ConstVals.PPM, MAX_FALL_SPEED * ConstVals.PPM)

        val shotFixture = Fixture(
            body = body,
            type = FixtureType.CONSUMER,
            rawShape = GameRectangle().setSize(SHOT_AREA_SIZE * ConstVals.PPM)
        )
        shotFixture.setReceiver(Receivers.FILTER) { fixture -> fixture.getType() == FixtureType.DAMAGER }
        shotFixture.setReceiver(Receivers.CONSUMER) { state, fixture ->
            if (state != ProcessState.END) touchDamager(fixture.getEntity() as IDamagerEntity)
        }
        body.addFixture(shotFixture)

        val damagerFixture = Fixture(
            body = body,
            type = FixtureType.DAMAGER,
            rawShape = GameRectangle().setSize(BODY_SIZE * ConstVals.PPM)
        )
        body.addFixture(damagerFixture)

        val feetFixture = Fixture(
            body = body,
            type = FixtureType.FEET,
            rawShape = GameRectangle().setSize(BODY_SIZE * ConstVals.PPM, FEET_HEIGHT * ConstVals.PPM)
        )
        feetFixture.offsetFromBodyAttachment.y = -body.getHeight() / 2f
        body.addFixture(feetFixture)

        body.preProcess.put(ConstKeys.DEFAULT) {
            shotFixture.setActive(hurtsAndCanBeShot)
            damagerFixture.setActive(hurtsAndCanBeShot)
            feetFixture.setActive(falls)
            body.physics.gravityOn = falls

            when (state) {
                MosquitoState.FLYING -> flyTo(
                    target = flightTarget(),
                    maxSpeed = MAX_FLY_SPEED
                )
                MosquitoState.LURED -> flyTo(
                    target = lurePoint,
                    maxSpeed = LURE_SPEED
                )
                MosquitoState.SHOCKED, MosquitoState.FALLING_BURNT -> {}
                MosquitoState.POPPED -> body.physics.velocity.setZero()
            }
        }

        addComponent(
            DrawableShapesComponent(
                debugShapeSuppliers = gdxArrayOf({ if (damagerFixture.isActive()) body.getBounds() else null }),
                debug = true
            )
        )

        return BodyComponentCreator.create(
            entity = this,
            body = body
        )
    }

    private fun touchDamager(damager: IDamagerEntity) {
        if (canBeDamagedBy(damager) && damager.canDamage(this)) takeDamageFrom(damager)
    }

    override fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite(
            DrawingPriority(
                section = DrawingSection.PLAYGROUND,
                value = 5
            )
        )
        sprite.setSize(SPRITE_SIZE * ConstVals.PPM)
        val component = SpritesComponent(sprite)
        component.putPreProcess { _, _ ->
            sprite.hidden = damageBlink && state != MosquitoState.POPPED
            sprite.setCenter(body.getCenter())
            if (state == MosquitoState.FLYING) sprite.setFlip(body.physics.velocity.x > 0f, false)
        }
        return component
    }

    private fun defineAnimationsComponent() = AnimationsComponent(
        entity = this,
        animator = AnimatorBuilder()
            .setKeySupplier { state.animationKey }
            .addAnimation(
                key = FLY,
                animation = Animation(
                    region = regions[FLY],
                    rows = 1,
                    columns = 2,
                    frameDuration = 0.05f,
                    loop = true
                )
            )
            .addAnimation(
                key = ZAPPED,
                animation = Animation(
                    region = regions[ZAPPED],
                    rows = 1,
                    columns = 4,
                    frameDuration = 0.05f,
                    loop = true
                )
            )
            .addAnimation(
                key = BURNT,
                animation = Animation(regions[BURNT])
            )
            .addAnimation(
                key = POP,
                animation = Animation(
                    region = regions[POP],
                    rows = 1,
                    columns = POP_FRAMES,
                    frameDuration = POP_FRAME_TIME,
                    loop = false
                )
            )
            .build()
    )
}
