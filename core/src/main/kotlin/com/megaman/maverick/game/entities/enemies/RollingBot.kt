package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.graphics.g2d.TextureRegion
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
import com.maverick.game.engine.common.extensions.isAny
import com.maverick.game.engine.common.extensions.orderedMapOf
import com.maverick.game.engine.common.interfaces.IFaceable
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setPosition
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
import com.megaman.maverick.game.animations.AnimationDef
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.damage.dmgNeg
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.contracts.AbstractEnemy
import com.megaman.maverick.game.entities.contracts.IFreezableEntity
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.entities.explosions.Explosion
import com.megaman.maverick.game.entities.hazards.DrippingToxicGoop
import com.megaman.maverick.game.entities.projectiles.PreciousGem
import com.megaman.maverick.game.entities.projectiles.EnemyShot
import com.megaman.maverick.game.entities.utils.FreezableEntityHandler
import com.megaman.maverick.game.utils.extensions.getPositionPoint
import com.megaman.maverick.game.world.body.*

class RollingBot(services: MegaServices) : AbstractEnemy(services, size = Size.MEDIUM), IFreezableEntity, IAnimatedEntity, IFaceable {

    enum class RollingBotState { ROLL, OPEN, SHOOT, CLOSE }

    companion object {
        const val TAG = "RollingBot"

        private const val X_VEL = 3f
        private const val SHOT_SPEED = 8f

        private const val ROLL_DURATION = 1f
        private const val OPEN_DELAY = 0.5f

        private const val SHOOT_DELAY = 0.25f
        private const val BULLETS_TO_SHOOT = 3

        private const val GRAVITY = 22.5f
        private const val GROUND_GRAVITY = 1.5f
        private val STANDARD_GRAVITY = StandardGravity(
            ground = GROUND_GRAVITY,
            air = GRAVITY,
            holdsSpeedIntoGround = true
        )

        private const val SHORT_DMG_DUR = 0.25f

        private val animDefs = orderedMapOf(
            "frozen" pairTo AnimationDef(),
            "roll" pairTo AnimationDef(2, 4, 0.1f, true),
            "shoot" pairTo AnimationDef(),
            "open" pairTo AnimationDef(3, 1, 0.1f, false),
            "close" pairTo AnimationDef(3, 1, 0.1f, false)
        )
        private val regions = ObjectMap<String, TextureRegion>()
        private val STATE_KEYS = RollingBotState.entries.map { it.name.lowercase() }.toTypedArray()
    }

    override lateinit var facing: Facing

    override var frozen: Boolean
        get() = freezeHandler.isFrozen()
        set(value) {
            freezeHandler.setFrozen(value)
        }

    private val freezeHandler = FreezableEntityHandler(
        this,
        onFrozen = {
            state = RollingBotState.OPEN

            rollTimer.reset()
            openTimer.reset()
            shootTimer.reset()
        }
    )

    private lateinit var state: RollingBotState

    private val rolling: Boolean
        get() = state == RollingBotState.ROLL

    private val rollTimer = Timer(ROLL_DURATION)
    private val openTimer = Timer(OPEN_DELAY)
    private val shootTimer = Timer(SHOOT_DELAY)

    private var bulletsShot = 0

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.ENEMIES_1.source)
            animDefs.keys().forEach { key -> regions.put(key, atlas.findRegion("$TAG/$key")) }
        }
        super.init()
        addComponent(defineAnimationsComponent())
        damageOverrides.put(DrippingToxicGoop::class, dmgNeg(10))
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "spawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        val spawn = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getPositionPoint(Position.BOTTOM_CENTER)
        body.setBottomCenterToPoint(spawn)
        facing = if (targetPlayer.body.getX() < body.getX()) Facing.LEFT else Facing.RIGHT

        rollTimer.reset()
        openTimer.reset()
        shootTimer.reset()

        state = RollingBotState.ROLL

        bulletsShot = 0

        frozen = false
    }

    override fun canBeDamagedBy(damager: IDamagerEntity) =
        super.canBeDamagedBy(damager) && (!rolling || damager.isAny(DrippingToxicGoop::class, PreciousGem::class))

    override fun getDamageDuration(damager: IDamagerEntity) = when (damager) {
        is DrippingToxicGoop, is PreciousGem -> SHORT_DMG_DUR
        else -> super.getDamageDuration(damager)
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        frozen = false
    }

    override fun onHealthDepleted() {
        GameLogger.debug(TAG, "onHealthDepleted()")
        super.onHealthDepleted()

        val explosion = MegaEntityFactory.fetch(Explosion::class)!!
        explosion.spawn(props(ConstKeys.POSITION pairTo body.getCenter(), ConstKeys.OWNER pairTo this))

        services.audio.playSound(SoundAsset.EXPLOSION_2_SOUND, false)
    }

    private fun shoot() {
        GameLogger.debug(TAG, "shoot()")

        val position = when {
            isFacing(Facing.LEFT) ->
                body.getPositionPoint(Position.CENTER_LEFT).add(-0.35f * ConstVals.PPM, 0.1f * ConstVals.PPM)

            else -> body.getPositionPoint(Position.CENTER_RIGHT).add(0.35f * ConstVals.PPM, 0.1f * ConstVals.PPM)
        }

        val shot = MegaEntityFactory.fetch(EnemyShot::class)!!
        shot.spawn(
            props(
                ConstKeys.OWNER pairTo this,
                ConstKeys.TYPE pairTo EnemyShot.Kind.ROLLING_BOT,
                ConstKeys.POSITION pairTo position,
                ConstKeys.TRAJECTORY pairTo Vector2(SHOT_SPEED * ConstVals.PPM * facing.value, 0f)
            )
        )

        requestToPlaySound(SoundAsset.ICE_SHARD_2_SOUND, false)
    }

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add { delta ->
            freezeHandler.update(delta)

            if (frozen) {
                body.physics.velocity.x = 0f
                return@add
            }

            when (state) {
                RollingBotState.ROLL -> {
                    body.physics.velocity.x = X_VEL * facing.value * ConstVals.PPM

                    rollTimer.update(delta)
                    if (body.isSensing(BodySense.FEET_ON_GROUND) && rollTimer.isFinished()) {
                        rollTimer.reset()
                        state = RollingBotState.OPEN
                    }
                }
                RollingBotState.OPEN -> {
                    body.physics.velocity.x = 0f

                    openTimer.update(delta)
                    if (openTimer.isFinished()) {
                        openTimer.reset()
                        state = RollingBotState.SHOOT
                    }
                }
                RollingBotState.SHOOT -> {
                    body.physics.velocity.x = 0f

                    facing = if (targetPlayer.body.getX() < body.getX()) Facing.LEFT else Facing.RIGHT

                    shootTimer.update(delta)
                    if (shootTimer.isFinished()) {
                        shoot()
                        bulletsShot++
                        shootTimer.reset()

                        if (bulletsShot >= BULLETS_TO_SHOOT) {
                            bulletsShot = 0
                            state = RollingBotState.CLOSE
                        }
                    }
                }
                RollingBotState.CLOSE -> {
                    body.physics.velocity.x = 0f

                    openTimer.update(delta)
                    if (openTimer.isFinished()) {
                        openTimer.reset()
                        state = RollingBotState.ROLL
                    }
                }
            }
        }
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.DYNAMIC)
        body.physics.applyFrictionY = false

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        val feetFixture =
            Fixture(body, FixtureType.FEET, GameRectangle().setSize(0.25f * ConstVals.PPM, 0.1f * ConstVals.PPM))
        body.addFixture(feetFixture)
        debugShapes.add { feetFixture }

        body.preProcess.put(ConstKeys.GRAVITY, STANDARD_GRAVITY)
        body.preProcess.put(ConstKeys.DEFAULT) {
            when (state) {
                RollingBotState.ROLL -> body.setSize(1.25f * ConstVals.PPM)
                RollingBotState.OPEN, RollingBotState.SHOOT, RollingBotState.CLOSE ->
                    body.setSize(1.5f * ConstVals.PPM, 2f * ConstVals.PPM)
            }

            body.forEachFixture { fixture ->
                fixture as Fixture

                when {
                    fixture.getType() == FixtureType.FEET -> {
                        fixture.offsetFromBodyAttachment.y = -body.getHeight() / 2f
                        return@forEachFixture
                    }

                    fixture.getType() == FixtureType.SHIELD -> fixture.setActive(rolling)
                }

                val fixtureShape = fixture.rawShape as GameRectangle
                fixtureShape.set(body)
            }
        }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(
            this,
            body,
            BodyFixtureDef.of(FixtureType.BODY, FixtureType.DAMAGER, FixtureType.DAMAGEABLE, FixtureType.SHIELD)
        )
    }

    override fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite()
        sprite.setSize(3f * ConstVals.PPM)
        val component = SpritesComponent(sprite)
        component.putPreProcess { _, _ ->
            val position = Position.BOTTOM_CENTER
            sprite.setPosition(body.getPositionPoint(position), position)
            sprite.setFlip(isFacing(Facing.RIGHT), false)
            sprite.hidden = damageBlink
        }
        return component
    }

    private fun defineAnimationsComponent(): AnimationsComponent {
        val keySupplier: (String?) -> String? = { if (frozen) "frozen" else STATE_KEYS[state.ordinal] }
        val animations = ObjectMap<String, IAnimation>()
        animDefs.forEach { entry ->
            val key = entry.key
            val (rows, columns, durations, loop) = entry.value
            val animation = Animation(regions[key], rows, columns, durations, loop)
            animations.put(key, animation)
        }
        val animator = Animator(keySupplier, animations)
        return AnimationsComponent(this, animator)
    }
}
