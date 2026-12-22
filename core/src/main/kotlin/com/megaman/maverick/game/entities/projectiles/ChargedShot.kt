package com.megaman.maverick.game.entities.projectiles

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.AnimatorBuilder
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.UtilMethods
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.roundAngleToStep
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.shapes.IGameShape2D
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.damage.IDamageableEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.entities.EntityExistenceState
import com.maverick.game.engine.entities.direction
import com.maverick.game.engine.entities.facing
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.*
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.blocks.WoodCrate
import com.megaman.maverick.game.entities.contracts.AbstractProjectile
import com.megaman.maverick.game.entities.contracts.IHealthEntity
import com.megaman.maverick.game.entities.contracts.IOwnable
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.entities.decorations.ChargedShotResidual
import com.megaman.maverick.game.entities.explosions.ChargedShotExplosion
import com.megaman.maverick.game.entities.hazards.WilyCapsuleBarrel
import com.megaman.maverick.game.players.asPlayer
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.world.body.*
import kotlin.math.abs
import kotlin.math.roundToInt

class ChargedShot(services: MegaServices) : AbstractProjectile(services), IAnimatedEntity {

    companion object {
        const val TAG = "ChargedShot"

        val FULL_BODY_SIZE: Vector2 = Vector2(0.75f, 1f).scl(ConstVals.PPM.toFloat())
        val HALF_BODY_SIZE: Vector2 = Vector2(0.5f, 0.75f).scl(ConstVals.PPM.toFloat())

        private const val BOUNCE_MAX = 2

        private const val TRAJECTORY_ANGLE_STEP = 45f
        private const val FULL_DIAGONAL = "${ConstKeys.FULL}_diagonal"
        private const val HALF_DIAGONAL = "${ConstKeys.HALF}_diagonal"
        private val TRAJECTORY_DIRECTIONS = gdxArrayOf(
            Vector2(1f, 0f),
            Vector2(1f, 1f).nor(),
            Vector2(0f, 1f),
            Vector2(-1f, 1f).nor(),
            Vector2(-1f, 0f),
            Vector2(-1f, -1f).nor(),
            Vector2(0f, -1f),
            Vector2(1f, -1f).nor()
        )

        private const val HALF_CHARGED_SHOT_REGION_PREFIX = "Half"
        private const val CHARGED_SHOT_REGION_SUFFIX = "_v2"

        private const val NO_MOVE_CULL_DUR = 0.5f

        private val SPRITE_SIZE = Vector2(2f, 2f).scl(ConstVals.PPM.toFloat())
        private val regions = ObjectMap<String, TextureRegion>()
    }

    var fullyCharged = false
        private set

    private val trajectory = Vector2()
    private var bounced = 0

    private var shotDownFromJump = false

    private lateinit var megamanDirOnShoot: Direction
    private lateinit var megamanFacingOnShoot: Facing

    private val noMoveCullTimer = Timer(NO_MOVE_CULL_DUR)

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.PROJECTILES_1.source)
            regions.put(ConstKeys.FULL, atlas.findRegion("${TAG}${CHARGED_SHOT_REGION_SUFFIX}"))
            regions.put(ConstKeys.HALF, atlas.findRegion("${HALF_CHARGED_SHOT_REGION_PREFIX}${TAG}"))
            regions.put(FULL_DIAGONAL, atlas.findRegion("${TAG}${CHARGED_SHOT_REGION_SUFFIX}_diagonal"))
            regions.put(HALF_DIAGONAL, atlas.findRegion("${HALF_CHARGED_SHOT_REGION_PREFIX}${TAG}_diagonal"))
        }
        super.init()
        addComponent(defineAnimationsComponent())
        addComponent(defineUpdatablesComponent())
    }

    override val straightCourse: Vector2?
        get() = trajectory

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        fullyCharged = spawnProps.get(ConstKeys.BOOLEAN, Boolean::class)!!

        val bodySize = if (fullyCharged) FULL_BODY_SIZE else HALF_BODY_SIZE
        body.setSize(bodySize)
        body.forEachFixture { ((it as Fixture).rawShape as GameRectangle).setSize(bodySize) }

        trajectory.set(spawnProps.get(ConstKeys.TRAJECTORY, Vector2::class)!!)
        roundTrajectoryAngle(speed = trajectory.len())

        val spawn = spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
        body.setCenter(spawn)

        shotDownFromJump = spawnProps.getOrDefault("${ConstKeys.SHOOT}_${ConstKeys.DOWN}", false, Boolean::class)

        // TODO: a shot with an owner that is not a player takes the direction and facing of the target player (item 030)
        val shooter = owner.asPlayer ?: targetPlayer
        megamanDirOnShoot = shooter.direction
        megamanFacingOnShoot = shooter.facing

        bounced = 0
        spawnResidual()
        noMoveCullTimer.reset()
    }

    private fun spawnResidual() {
        val spawn = GameObjectPools.fetch(Vector2::class).set(trajectory).nor().scl(ConstVals.PPM.toFloat()).add(body.getCenter())

        val residual = MegaEntityFactory.fetch(ChargedShotResidual::class)!!
        residual.spawn(
            props(
                ConstKeys.POSITION pairTo spawn,
                ConstKeys.BOOLEAN pairTo fullyCharged,
                ConstKeys.ROTATION pairTo trajectory.angleDeg(),
            )
        )
    }

    override fun onDamageInflictedTo(damageable: IDamageableEntity) {
        if (damageable !is IHealthEntity || !damageable.isHealthDepleted()) explodeAndDie()
    }

    override fun hitBody(bodyFixture: IFixture, thisShape: IGameShape2D, otherShape: IGameShape2D) {
        val entity = bodyFixture.getEntity()
        if (entity != owner &&
            entity is IDamageableEntity && !entity.canBeDamagedBy(this) &&
            (entity !is IHealthEntity || !entity.isHealthDepleted())
        ) explodeAndDie()
    }

    override fun hitBlock(blockFixture: IFixture, thisShape: IGameShape2D, otherShape: IGameShape2D) {
        val block = blockFixture.getEntity()
        if (block is WoodCrate) {
            explodeAndDie()
            return
        }

        val pushDir = UtilMethods.getOverlapPushDirection(thisShape, otherShape) ?: Direction.UP
        bounce(pushDir)
    }

    override fun hitSand(sandFixture: IFixture, thisShape: IGameShape2D, otherShape: IGameShape2D) =
        explodeAndDie()

    override fun hitShield(shieldFixture: IFixture, thisShape: IGameShape2D, otherShape: IGameShape2D) {
        val shieldEntity = shieldFixture.getEntity()
        if (shieldEntity == owner || (shieldEntity is IOwnable<*> && shieldEntity.owner == owner)) return

        // A barrel took the damage in its own receiver before this call; the shot bursts there instead of bouncing, once
        // for all the boxes that it touches in one frame
        if (shieldEntity is WilyCapsuleBarrel) {
            if (existenceState == EntityExistenceState.LIVE) explodeAndDie()
            return
        }

        val pushDir = shieldFixture.getOrDefaultProperty(
            ConstKeys.DIRECTION,
            UtilMethods.getOverlapPushDirection(thisShape, otherShape) ?: Direction.UP,
            Direction::class
        )
        bounce(pushDir)
    }

    private fun bounce(pushDir: Direction) {
        bounced++

        if (bounced > BOUNCE_MAX) {
            explodeAndDie()
            return
        }

        val temp = GameObjectPools.fetch(Vector2::class).set(trajectory)

        when (megamanDirOnShoot) {
            Direction.UP -> when (pushDir) {
                Direction.UP, Direction.DOWN -> {
                    temp.y = -trajectory.y
                    if (shotDownFromJump) temp.x = abs(trajectory.y / 2f) * megamanFacingOnShoot.value
                }
                Direction.LEFT, Direction.RIGHT -> {
                    temp.x = -trajectory.x
                    temp.y = abs(trajectory.x / 2f)
                }
            }
            Direction.DOWN -> when (pushDir) {
                Direction.UP, Direction.DOWN -> {
                    temp.y = -trajectory.y
                    if (shotDownFromJump) temp.x = abs(trajectory.y / 2f) * -megamanFacingOnShoot.value
                }
                Direction.LEFT, Direction.RIGHT -> {
                    temp.x = -trajectory.x
                    temp.y = -abs(trajectory.x / 2f)
                }
            }
            Direction.LEFT -> when (pushDir) {
                Direction.UP, Direction.DOWN -> {
                    temp.y = -trajectory.y
                    temp.x = -abs(trajectory.y / 2f)
                }
                Direction.LEFT, Direction.RIGHT -> {
                    temp.x = -trajectory.x
                    if (shotDownFromJump) temp.y = abs(trajectory.x / 2f) * megamanFacingOnShoot.value
                }
            }
            Direction.RIGHT -> when (pushDir) {
                Direction.UP, Direction.DOWN -> {
                    temp.y = -trajectory.y
                    temp.x = abs(trajectory.y / 2f)
                }
                Direction.LEFT, Direction.RIGHT -> {
                    temp.x = -trajectory.x
                    if (shotDownFromJump) temp.y = abs(trajectory.x / 2f) * -megamanFacingOnShoot.value
                }
            }
        }
        val speed = trajectory.len()
        trajectory.set(temp)
        roundTrajectoryAngle(speed)

        requestToPlaySound(SoundAsset.DINK_SOUND, false)
    }

    private fun roundTrajectoryAngle(speed: Float) {
        val angle = trajectory.angleDeg().roundAngleToStep(TRAJECTORY_ANGLE_STEP)
        val index = (angle / TRAJECTORY_ANGLE_STEP).roundToInt()
        trajectory.set(TRAJECTORY_DIRECTIONS[index]).scl(speed)
    }

    private fun drawAngle() = trajectory.angleDeg().roundAngleToStep(TRAJECTORY_ANGLE_STEP)

    private fun isDiagonal(angle: Float) = angle % 90f != 0f

    override fun explodeAndDie(vararg params: Any?) {
        destroy()
        val props = props(
            ConstKeys.OWNER pairTo owner,
            ConstKeys.BOOLEAN pairTo fullyCharged,
            ConstKeys.POSITION pairTo body.getCenter(),
            ConstKeys.ROTATION pairTo trajectory.angleDeg(),
        )
        val explosion = MegaEntityFactory.fetch(ChargedShotExplosion::class)!!
        explosion.spawn(props)
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        body.physics.velocity.let { if (canMove) it.set(trajectory).scl(movementScalar) else it.setZero() }

        if (canMove && body.physics.velocity.epsilonEquals(0f, 0f, 0.1f * ConstVals.PPM)) {
            noMoveCullTimer.update(delta)
            if (noMoveCullTimer.isFinished()) destroy()
        } else noMoveCullTimer.reset()
    })

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        body.drawingColor = Color.GRAY

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = gdxArrayOf({ body.getBounds() }), debug = true))

        return BodyComponentCreator.create(this, body, BodyFixtureDef.of(FixtureType.PROJECTILE, FixtureType.DAMAGER))
    }

    override fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(
            TAG,
            GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 10))
                .also { sprite -> sprite.setSize(SPRITE_SIZE) }
        )
        .preProcess { _, sprite ->
            sprite.setCenter(body.getCenter())
            sprite.setOriginCenter()
            val angle = drawAngle()
            sprite.rotation = if (isDiagonal(angle)) angle - TRAJECTORY_ANGLE_STEP else angle
        }
        .build()

    private fun defineAnimationsComponent() = AnimationsComponentBuilder(this)
        .key(TAG)
        .animator(
            AnimatorBuilder()
                .setKeySupplier {
                    val diagonal = isDiagonal(drawAngle())
                    when {
                        fullyCharged && diagonal -> FULL_DIAGONAL
                        fullyCharged -> ConstKeys.FULL
                        diagonal -> HALF_DIAGONAL
                        else -> ConstKeys.HALF
                    }
                }
                .addAnimations(
                    ConstKeys.FULL pairTo Animation(regions[ConstKeys.FULL], 2, 1, 0.05f, true),
                    ConstKeys.HALF pairTo Animation(regions[ConstKeys.HALF], 2, 1, 0.05f, true),
                    FULL_DIAGONAL pairTo Animation(regions[FULL_DIAGONAL], 2, 1, 0.05f, true),
                    HALF_DIAGONAL pairTo Animation(regions[HALF_DIAGONAL], 2, 1, 0.05f, true)
                )
                .build()
        )
        .build()
}
