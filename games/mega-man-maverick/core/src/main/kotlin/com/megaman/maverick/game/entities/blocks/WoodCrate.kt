package com.megaman.maverick.game.entities.blocks

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.AnimatorBuilder
import com.maverick.game.engine.audio.AudioComponent
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.enums.ProcessState
import com.maverick.game.engine.common.extensions.*
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameCircle
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.entities.contracts.IAudioEntity
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.maverick.game.engine.world.body.IFixture
import com.maverick.game.engine.ConstKeys
import com.maverick.game.engine.ConstVals
import com.maverick.game.engine.MegaServices
import com.maverick.game.engine.animations.AnimationDef
import com.maverick.game.engine.assets.SoundAsset
import com.maverick.game.engine.assets.TextureAsset
import com.maverick.game.engine.damage.DamageNegotiation
import com.maverick.game.engine.damage.dmgNeg
import com.maverick.game.engine.entities.MegaEntityFactory
import com.maverick.game.engine.entities.MegaGameEntities
import com.maverick.game.engine.entities.contracts.*
import com.maverick.game.engine.entities.decorations.FallingPiece
import com.maverick.game.engine.entities.decorations.FallingPieceDef
import com.megaman.maverick.game.entities.hazards.MagmaFlame
import com.megaman.maverick.game.entities.hazards.Saw
import com.megaman.maverick.game.entities.projectiles.*
import com.maverick.game.engine.entities.projectiles.*
import com.maverick.game.engine.entities.players.PlayerSabreSlash
import com.maverick.game.engine.players.asPlayer
import com.maverick.game.engine.utils.AnimationUtils
import com.maverick.game.engine.utils.GameObjectPools
import com.maverick.game.engine.utils.extensions.getCenter
import com.maverick.game.engine.utils.extensions.getPositionPoint
import com.maverick.game.engine.utils.extensions.getRandomPositionInBounds
import com.maverick.game.engine.world.body.*
import kotlin.reflect.KClass
import com.maverick.game.engine.entities.blocks.Block

class WoodCrate(services: MegaServices) : Block(services), IFireableEntity, ISpritesEntity, IAudioEntity,
    IStopsShotBounce, ISilentSplash {

    companion object {
        const val TAG = "WoodCrate"

        private const val HIT_BY_FEET_IMPULSE_Y_ABOVE_WATER = -5f
        private const val HIT_BY_FEET_IMPULSE_Y_IN_WATER = -1f

        private const val FLOAT_UP_IMPULSE_Y = 2f
        private const val FLOAT_UP_MAX_VEL_Y = 3f

        private const val I_DUR = 0.05f

        private const val BURN_DUR = 1f
        private const val SPAWN_FLAME_DELAY = 0.2f

        private const val PIECES_ON_DESTROY = 20
        private const val PIECE_ON_DESTROY_MIN_IMPULSE_X = -8f
        private const val PIECE_ON_DESTROY_MAX_IMPULSE_X = 8f
        private const val PIECE_ON_DESTROY_MIN_IMPULSE_Y = 4f
        private const val PIECE_ON_DESTROY_MAX_IMPULSE_Y = 10f

        private const val FLAME_MIN_IMPULSE_X = -5f
        private const val FLAME_MAX_IMPULSE_X = 5f
        private const val FLAME_MIN_IMPULSE_Y = 3f
        private const val FLAME_MAX_IMPULSE_Y = 5f

        private val DAMAGERS = objectMapOf<KClass<out IDamagerEntity>, DamageNegotiation>(
            Bullet::class pairTo dmgNeg(5),
            ProtoBuster::class pairTo dmgNeg(15),
            PlayerSabreSlash::class pairTo dmgNeg {
                it as PlayerSabreSlash
                if (it.fullStrength) ConstVals.MAX_HEALTH else 20
            },
            ChargedShot::class pairTo dmgNeg {
                it as ChargedShot
                if (it.fullyCharged) ConstVals.MAX_HEALTH else 15
            },
            MoonScythe::class pairTo dmgNeg(ConstVals.MAX_HEALTH),
            Saw::class pairTo dmgNeg(ConstVals.MAX_HEALTH),
            Axe::class pairTo dmgNeg(ConstVals.MAX_HEALTH),
            SlashWave::class pairTo dmgNeg damage@{
                it as SlashWave
                return@damage 10 * it.getDissipation()
            }
        )

        private val BURN_TAGS = objectSetOf(MagmaFlame.TAG, MagmaWave.TAG)

        private val animDefs = orderedMapOf(
            "idle" pairTo AnimationDef(),
            "burning" pairTo AnimationDef(3, 1, 0.05f, true)
        )
        private val regions = ObjectMap<String, TextureRegion>()
    }

    override var burning: Boolean
        get() = !burnTimer.isFinished()
        set(value) {
            if (value) burnTimer.reset() else burnTimer.setToEnd()
        }

    var health = 0
        private set

    private val burnTimer = Timer(BURN_DUR)
    private val spawnFlameDelay = Timer(SPAWN_FLAME_DELAY)

    private var burnOwner: IGameEntity? = null

    private val iTimer = Timer(I_DUR)

    private val reusableEntitySet = ObjectSet<MegaGameEntity>()

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.PLATFORMS_1.source)
            AnimationUtils.loadRegions(TAG, atlas, animDefs.keys(), regions)
        }
        super.init()
        addComponent(AudioComponent())
        addComponent(defineSpritesComponent())
        addComponent(defineUpdatablesComponent())
        addComponent(defineAnimationsComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        val copyProps = spawnProps.copy()
        copyProps.remove(ConstKeys.BOUNDS)
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps, copyProps=$copyProps")
        super.onSpawn(copyProps)

        val position = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getPositionPoint(Position.BOTTOM_CENTER)
        body.setBottomCenterToPoint(position)

        spawnFlameDelay.reset()

        burnTimer.setToEnd()
        iTimer.setToEnd()

        health = ConstVals.MAX_HEALTH
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy(): health=$health")
        super.onDestroy()

        if (health <= 0) {
            spawnPieces()
            if (overlapsGameCamera()) services.audio.playSound(SoundAsset.ENEMY_DAMAGE_SOUND, false)
        }

        burnOwner = null
    }

    private fun spawnPieces() {
        GameLogger.debug(TAG, "spawnPieces()")

        (0 until PIECES_ON_DESTROY).forEach { _ ->
            val position = body.getBounds().getRandomPositionInBounds(services.random)

            val impulse = GameObjectPools.fetch(Vector2::class)
                .set(
                    services.random.nextFloat(
                        PIECE_ON_DESTROY_MIN_IMPULSE_X,
                        PIECE_ON_DESTROY_MAX_IMPULSE_X
                    ),
                    services.random.nextFloat(
                        PIECE_ON_DESTROY_MIN_IMPULSE_Y,
                        PIECE_ON_DESTROY_MAX_IMPULSE_Y
                    )
                )
                .scl(ConstVals.PPM.toFloat())

            val key = FallingPiece.WOOD_CRATE_REGIONS[services.random.nextInt(0, FallingPiece.WOOD_CRATE_REGIONS.size - 1)]
            FallingPiece.spawn(FallingPieceDef.WOOD_CRATE, key, position, impulse)
        }
    }

    override fun defineBodyComponent(): BodyComponent {
        val component = super.defineBodyComponent()

        val body = component.body
        body.setSize(2f * ConstVals.PPM)

        val waterListener = Fixture(body, FixtureType.WATER_LISTENER, GameCircle().setRadius(0.1f * ConstVals.PPM))
        waterListener.setEntity(this)
        body.addFixture(waterListener)
        waterListener.drawingColor = Color.BLUE
        debugShapeSuppliers.add { waterListener }

        val feetFixture =
            Fixture(body, FixtureType.FEET, GameRectangle().setSize(1.5f * ConstVals.PPM, 0.1f * ConstVals.PPM))
        feetFixture.setEntity(this)
        feetFixture.offsetFromBodyAttachment.y = -body.getHeight() / 2f
        body.addFixture(feetFixture)
        feetFixture.drawingColor = Color.GREEN
        debugShapeSuppliers.add { feetFixture }

        body.preProcess.put(ConstKeys.FALL) {
            if (body.isSensing(BodySense.FEET_ON_GROUND) && body.physics.velocity.y < 0f)
                body.physics.velocity.y = 0f
        }

        return component
    }

    override fun hitByFeet(processState: ProcessState, feetFixture: IFixture) {
        if (processState != ProcessState.BEGIN) return

        GameLogger.debug(TAG, "hitByFeet(): feetFixture=$feetFixture")

        val entity = feetFixture.getEntity()
        if (entity.asPlayer == null) return

        if (burning) {
            GameLogger.debug(TAG, "hitByFeet(): burning: set health to 0")
            health = 0
            return
        }

        if (!body.isSensing(BodySense.FEET_ON_GROUND)) {
            GameLogger.debug(TAG, "hitByFeet(): not on ground: apply negative Y impulse")

            val impulseY = when {
                body.isSensing(BodySense.IN_WATER) -> HIT_BY_FEET_IMPULSE_Y_IN_WATER
                else -> HIT_BY_FEET_IMPULSE_Y_ABOVE_WATER
            }
            body.physics.velocity.y = impulseY * ConstVals.PPM
        }
    }

    override fun hitByProjectile(projectileFixture: IFixture) {
        val projectile = projectileFixture.getEntity() as IProjectileEntity
        GameLogger.debug(TAG, "hitByProjectile(): projectile=$projectile, projectileFixture=$projectileFixture")

        if (projectile.owner == this) return

        if (projectile is IFireEntity && !burning) {
            GameLogger.debug(TAG, "hitByProjectile(): set to burning")
            burning = true
            burnOwner = projectile.owner
        } else if (projectile.owner.asPlayer != null) {
            val damage = DAMAGERS[projectile::class]?.get(projectile) ?: 0
            if (damage > 0) {
                GameLogger.debug(TAG, "hitByProjectile(): apply damage=$damage")

                health -= damage
                iTimer.reset()

                if (overlapsGameCamera()) requestToPlaySound(SoundAsset.ENEMY_DAMAGE_SOUND, false)
            }
        }
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        if (!burning) {
            val flames = MegaGameEntities.getOfTags(reusableEntitySet, BURN_TAGS)
            for (flame in flames) {
                flame as IBodyEntity

                val flameFeet = flame.body.fixtures.get(FixtureType.FEET)
                if (flameFeet != null && flameFeet.any { it.getShape().overlaps(body.getBounds()) }) {
                    burning = true
                    break
                }
            }
        }

        if (body.isSensing(BodySense.IN_WATER)) {
            if (body.physics.velocity.y > FLOAT_UP_MAX_VEL_Y * ConstVals.PPM)
                body.physics.velocity.y = FLOAT_UP_MAX_VEL_Y * ConstVals.PPM
            else body.physics.velocity.y += FLOAT_UP_IMPULSE_Y * ConstVals.PPM * delta
        } else if (body.physics.velocity.y > 0f) body.physics.velocity.y = 0f

        iTimer.update(delta)

        burnTimer.update(delta)
        if (burnTimer.isJustFinished()) {
            GameLogger.debug(TAG, "update(): burn timer just finished")
            health = 0
        }
        if (burning) {
            spawnFlameDelay.update(delta)

            if (spawnFlameDelay.isFinished()) {
                GameLogger.debug(TAG, "update(): spawn flame")

                val impulse = GameObjectPools.fetch(Vector2::class)
                    .setX(services.random.nextFloat(FLAME_MIN_IMPULSE_X, FLAME_MAX_IMPULSE_X))
                    .setY(services.random.nextFloat(FLAME_MIN_IMPULSE_Y, FLAME_MAX_IMPULSE_Y))
                    .scl(ConstVals.PPM.toFloat())

                val position = body.getBounds().getRandomPositionInBounds(services.random)

                val flame = MegaEntityFactory.fetch(MagmaFlame::class)!!
                flame.spawn(
                    props(
                        ConstKeys.OWNER pairTo burnOwner,
                        ConstKeys.IMPULSE pairTo impulse,
                        ConstKeys.POSITION pairTo position,
                        "${ConstKeys.BODY}_${ConstKeys.TYPE}" pairTo BodyType.ABSTRACT
                    )
                )

                spawnFlameDelay.reset()
            }
        }

        if (health <= 0) destroy()
    })

    private fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(TAG, GameSprite().also { sprite -> sprite.setSize(2f * ConstVals.PPM) })
        .preProcess { _, sprite ->
            sprite.setCenter(body.getCenter())
            sprite.hidden = !iTimer.isFinished()
        }
        .build()

    private fun defineAnimationsComponent() = AnimationsComponentBuilder(this)
        .key(TAG)
        .animator(
            AnimatorBuilder()
                .setKeySupplier { if (burning) "burning" else "idle" }
                .applyToAnimations { animations ->
                    AnimationUtils.loadAnimationDefs(animDefs, animations, regions)
                }
                .build()
        )
        .build()
}
