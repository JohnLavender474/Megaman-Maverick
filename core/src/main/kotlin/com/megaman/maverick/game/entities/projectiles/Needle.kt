package com.megaman.maverick.game.entities.projectiles

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.extensions.roundAngleToStep
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameCircle
import com.maverick.game.engine.common.shapes.IGameShape2D
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.damage.IDamageableEntity
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.points.PointsComponent
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.*
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.contracts.AbstractProjectile
import com.megaman.maverick.game.entities.contracts.IHealthEntity
import com.megaman.maverick.game.entities.contracts.overlapsGameCamera
import com.megaman.maverick.game.entities.decorations.MuzzleFlash
import com.megaman.maverick.game.entities.explosions.ChargedShotExplosion
import com.megaman.maverick.game.entities.players.PlayerSabreSlash
import com.megaman.maverick.game.entities.special.SandstormZone
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.weather.STORM_PUSH_SPEED
import com.megaman.maverick.game.world.body.*
import com.megaman.maverick.game.world.push.PushComponent
import com.megaman.maverick.game.world.push.PushKind
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.reflect.KClass

class Needle(services: MegaServices) : AbstractProjectile(services), IHealthEntity, IDamageableEntity {

    companion object {
        const val TAG = "Needle"
        // TODO: no production reader since the wind flight; remove it with its NeedleTest case in the 078n test pass
        const val STORM_PUSH_SCALE_KEY = "${ConstKeys.STORM}_${ConstKeys.PUSH}_${ConstKeys.SCALE}"
        private const val DAMAGE_DURATION = 0.1f
        private const val OWNER_COLLISION_DELAY = 0.5f
        private val damageNegotiations = objectMapOf<KClass<out IDamagerEntity>, Int>(
            Bullet::class pairTo 15,
            ProtoBuster::class pairTo ConstVals.MAX_HEALTH,
            PlayerSabreSlash::class pairTo ConstVals.MAX_HEALTH,
            Fireball::class pairTo ConstVals.MAX_HEALTH,
            ChargedShot::class pairTo ConstVals.MAX_HEALTH,
            ChargedShotExplosion::class pairTo ConstVals.MAX_HEALTH,
            SlashWave::class pairTo ConstVals.MAX_HEALTH,
            MoonScythe::class pairTo ConstVals.MAX_HEALTH,
            ReactorShot::class pairTo ConstVals.MAX_HEALTH
        )
        private const val SPRITE_ANGLE_OFFSET = 270f
        private const val STORM_PUSH_SCALE = 1f
        private const val WIND_RISE_SPEED = STORM_PUSH_SPEED
        private const val WIND_ANGLE_SPREAD_DEGREES = 6f
        private const val WIND_SPIN_STEP_DEGREES = 45f
        private const val WIND_SPIN_STEP_TIME = 0.025f
        private const val WIND_FALL_GRAVITY = 15f
        private val regions = ObjectMap<NeedleType, Array<TextureRegion>>()
    }

    enum class NeedleType { DEFAULT, ICE }

    private enum class WindFlight { NONE, RISING, FALLING }

    override val invincible: Boolean
        get() = !damageTimer.isFinished()

    lateinit var type: NeedleType
    lateinit var damagerFixture: Fixture

    private val damageTimer = Timer(DAMAGE_DURATION)
    private var blink = false

    private val ownerCollisionDelay = Timer(OWNER_COLLISION_DELAY)
    private val drawDirection = NeedleDrawDirection()
    private lateinit var pushComponent: PushComponent
    private var windFlight = WindFlight.NONE
    private var windFallSpeedX = 0f
    private var windSpinAngle = 0f
    private var windSpinStepDegrees = 0f
    private var windSpinTime = 0f

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.PROJECTILES_2.source)
            NeedleType.entries.forEach { needleType ->
                val name = needleType.name.lowercase()
                val frames = Array<TextureRegion>()
                frames.add(atlas.findRegion("${TAG}/${name}"))
                for (frame in 1 until NeedleDrawDirection.DRAWN_FRAMES) {
                    frames.add(atlas.findRegion("${TAG}/${name}_step${frame}"))
                }
                regions.put(needleType, frames)
            }
        }
        super.init()
        addComponent(defineUpdatablesComponent())
        addComponent(definePointsComponent())
        pushComponent = PushComponent(body, objectMapOf(PushKind.STORM pairTo STORM_PUSH_SCALE))
        addComponent(pushComponent)
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        setHealth(ConstVals.MAX_HEALTH)

        val spawn = spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
        val bodyPosition =
            spawnProps.getOrDefault("${ConstKeys.BODY}_${ConstKeys.POSITION}", Position.CENTER, Position::class)
        body.positionOnPoint(spawn, bodyPosition)

        body.physics.gravityOn = true
        body.physics.gravity.set(
            when (val gravityProp = spawnProps.get(ConstKeys.GRAVITY)) {
                is Vector2 -> gravityProp
                is Float -> GameObjectPools.fetch(Vector2::class).set(0f, gravityProp)
                else -> Vector2.Zero
            }
        )

        val impulse = spawnProps.getOrDefault(ConstKeys.IMPULSE, Vector2.Zero, Vector2::class)
        body.physics.velocity.set(impulse)

        val damagerActive = spawnProps.getOrDefault("${ConstKeys.DAMAGER}_${ConstKeys.ACTIVE}", true, Boolean::class)
        damagerFixture.setActive(damagerActive)

        damageTimer.setToEnd()
        blink = false

        type = if (spawnProps.containsKey(ConstKeys.TYPE)) {
            val rawType = spawnProps.get(ConstKeys.TYPE)
            rawType as? NeedleType ?: if (rawType is String) NeedleType.valueOf(rawType.uppercase())
            else throw IllegalArgumentException("Illegal value for type: $rawType")
        } else NeedleType.DEFAULT

        ownerCollisionDelay.reset()

        pushComponent.setScale(PushKind.STORM, STORM_PUSH_SCALE)
        windFlight = WindFlight.NONE
        windFallSpeedX = 0f
        windSpinAngle = 0f
        windSpinStepDegrees = 0f
        windSpinTime = 0f
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        if (isHealthDepleted()) explode()
    }

    override fun onDamageInflictedTo(damageable: IDamageableEntity) = explodeAndDie()

    override fun hitBlock(blockFixture: IFixture, thisShape: IGameShape2D, otherShape: IGameShape2D) {
        val entity = blockFixture.getEntity()
        if (entity == owner && !ownerCollisionDelay.isFinished()) return

        explodeAndDie()
    }

    override fun hitShield(shieldFixture: IFixture, thisShape: IGameShape2D, otherShape: IGameShape2D) {
        val entity = shieldFixture.getEntity()
        if (entity == owner && !ownerCollisionDelay.isFinished()) return

        explodeAndDie()
    }

    override fun canBeDamagedBy(damager: IDamagerEntity) =
        !invincible && damageNegotiations.containsKey(damager::class)

    override fun takeDamageFrom(damager: IDamagerEntity): Boolean {
        val damagerKey = damager::class
        if (!damageNegotiations.containsKey(damagerKey)) return false

        damageTimer.reset()

        val damage = damageNegotiations[damagerKey]
        translateHealth(-damage)

        if (overlapsGameCamera()) requestToPlaySound(SoundAsset.ENEMY_DAMAGE_SOUND, false)

        return true
    }

    fun explode() {
        val flash = MegaEntityFactory.fetch(MuzzleFlash::class)!!
        flash.spawn(props(ConstKeys.POSITION pairTo body.getCenter()))
    }

    override fun explodeAndDie(vararg params: Any?) {
        explode()
        destroy()
    }

    private fun updateWindFlight(delta: Float) {
        val pushX = pushComponent.pushVelocityX(PushKind.STORM)
        when (windFlight) {
            WindFlight.NONE -> if (isFullStormPush(pushX)) startWindRise(pushX)
            WindFlight.RISING -> if (pushX != 0f) {
                windFallSpeedX = pushX
                spinInWind(delta)
            } else startWindFall()
            WindFlight.FALLING -> {}
        }
    }

    private fun isFullStormPush(pushX: Float) =
        pushX != 0f && SandstormZone.isFullPush(body.getBounds(), pushX, STORM_PUSH_SCALE)

    private fun startWindRise(pushX: Float) {
        windSpinAngle = body.physics.velocity.angleDeg() + SPRITE_ANGLE_OFFSET
        windSpinStepDegrees = -pushX.sign * WIND_SPIN_STEP_DEGREES
        windSpinTime = 0f
        windFallSpeedX = pushX
        val tiltDegrees = services.random.nextFloat(-WIND_ANGLE_SPREAD_DEGREES, WIND_ANGLE_SPREAD_DEGREES)
        val tilted = GameObjectPools.fetch(Vector2::class)
            .set(abs(pushX), WIND_RISE_SPEED * ConstVals.PPM)
            .rotateDeg(tiltDegrees)
        pushComponent.setScale(PushKind.STORM, STORM_PUSH_SCALE * tilted.x / abs(pushX))
        body.physics.gravityOn = false
        body.physics.velocity.set(0f, tilted.y)
        windFlight = WindFlight.RISING
        GameLogger.debug(TAG, "startWindRise(): pushX=$pushX, tiltDegrees=$tiltDegrees")
    }

    private fun spinInWind(delta: Float) {
        windSpinTime += delta
        while (windSpinTime >= WIND_SPIN_STEP_TIME) {
            windSpinTime -= WIND_SPIN_STEP_TIME
            windSpinAngle = (windSpinAngle + windSpinStepDegrees + 360f) % 360f
        }
    }

    private fun startWindFall() {
        GameLogger.debug(TAG, "startWindFall(): speedX=$windFallSpeedX")
        windFlight = WindFlight.FALLING
        pushComponent.setScale(PushKind.STORM, 0f)
        val fallGravity = WIND_FALL_GRAVITY * ConstVals.PPM
        if (body.physics.gravity.len2() < fallGravity * fallGravity) body.physics.gravity.set(0f, -fallGravity)
        body.physics.gravityOn = true
        body.physics.velocity.x = windFallSpeedX
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        damageTimer.update(delta)
        ownerCollisionDelay.update(delta)
        updateWindFlight(delta)
    })

    private fun definePointsComponent(): PointsComponent {
        val pointsComponent = PointsComponent()
        pointsComponent.putPoints(ConstKeys.HEALTH, ConstVals.MAX_HEALTH)
        pointsComponent.putListener(ConstKeys.HEALTH) { if (it.current <= 0) destroy() }
        return pointsComponent
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(0.75f * ConstVals.PPM)
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        val projectileFixture = Fixture(body, FixtureType.PROJECTILE, GameCircle().setRadius(0.25f * ConstVals.PPM))
        body.addFixture(projectileFixture)
        debugShapes.add { projectileFixture }

        damagerFixture = Fixture(body, FixtureType.DAMAGER, GameCircle().setRadius(0.25f * ConstVals.PPM))
        body.addFixture(damagerFixture)

        val damageableFixture = Fixture(body, FixtureType.DAMAGEABLE, GameCircle().setRadius(0.25f * ConstVals.PPM))
        body.addFixture(damageableFixture)

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body)
    }

    override fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 10))
        sprite.setSize(ConstVals.PPM.toFloat())
        val spritesComponent = SpritesComponent(sprite)
        spritesComponent.putPreProcess { _, _ ->
            drawDirection.set(
                if (windFlight == WindFlight.RISING) windSpinAngle
                else body.physics.velocity.angleDeg() + SPRITE_ANGLE_OFFSET
            )
            sprite.setRegion(regions[type][drawDirection.frame])
            sprite.setFlip(drawDirection.flipX, false)
            sprite.setCenter(body.getCenter())
            sprite.setOriginCenter()
            sprite.rotation = drawDirection.rotation
            sprite.hidden = !damageTimer.isFinished()
        }
        return spritesComponent
    }
}

internal class NeedleDrawDirection {

    companion object {
        const val DRAW_ANGLE_STEP = 11.25f
        const val DRAW_STEPS_PER_QUADRANT = 8
        const val DRAWN_FRAMES = DRAW_STEPS_PER_QUADRANT / 2 + 1
    }

    var frame = 0
        private set
    var flipX = false
        private set
    var rotation = 0f
        private set

    fun set(spriteAngle: Float) {
        val angle = spriteAngle.roundAngleToStep(DRAW_ANGLE_STEP)
        val step = (angle / DRAW_ANGLE_STEP).roundToInt()
        val quadrant = step / DRAW_STEPS_PER_QUADRANT
        val stepInQuadrant = step % DRAW_STEPS_PER_QUADRANT
        flipX = stepInQuadrant >= DRAWN_FRAMES
        frame = if (flipX) DRAW_STEPS_PER_QUADRANT - stepInQuadrant else stepInQuadrant
        rotation = quadrant * 90f + if (flipX) 90f else 0f
    }
}
