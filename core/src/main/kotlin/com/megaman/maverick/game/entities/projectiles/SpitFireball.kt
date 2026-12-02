package com.megaman.maverick.game.entities.projectiles

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.animations.IAnimation
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.UtilMethods.getOverlapPushDirection
import com.maverick.game.engine.common.UtilMethods.getSingleMostDirectionFromStartToTarget
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.roundAngleToStep
import kotlin.math.roundToInt
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.IGameShape2D
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.IFixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.contracts.AbstractProjectile
import com.megaman.maverick.game.entities.contracts.IFireEntity
import com.megaman.maverick.game.entities.explosions.MagmaExplosion
import com.megaman.maverick.game.entities.megaman.Megaman
import com.megaman.maverick.game.entities.state.mapObjectId
import com.megaman.maverick.game.players.asPlayer
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.world.body.*

class SpitFireball(services: MegaServices) : AbstractProjectile(services), IFireEntity, IAnimatedEntity {

    companion object {
        const val TAG = "SpitFireball"
        private const val FIREBALLS_TO_SPAWN = 2
        private const val FIREBALL_IMPULSE = 3f
        private const val FIREBALL_GRAVITY = -22.5f
        private const val FIREBALL_CULL_TIME = 0.15f
        private const val ANGLE_STEP = 11.25f
        private const val STEPS_PER_QUARTER = 8
        private const val DRAWN_STEPS = 5
        private val angles = ObjectMap<Direction, Array<Float>>()
        private val drawingKeys = gdxArrayOf("000", "011", "022", "033", "045")
        private val regions = ObjectMap<String, TextureRegion>()
    }

    private val blockIds = ObjectSet<Int>()

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.MECHA_DRAGON.source)
            for (i in 0 until drawingKeys.size) {
                val key = drawingKeys[i]
                regions.put(key, atlas.findRegion("$TAG/$key"))
            }
        }
        if (angles.isEmpty) {
            angles.put(Direction.UP, gdxArrayOf(45f, 315f))
            angles.put(Direction.LEFT, gdxArrayOf(45f, 135f))
            angles.put(Direction.DOWN, gdxArrayOf(135f, 225f))
            angles.put(Direction.RIGHT, gdxArrayOf(225f, 315f))
        }
        super.init()
        addComponent(defineAnimationsComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        val spawn = spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
        body.setCenter(spawn)

        val trajectory = spawnProps.get(ConstKeys.TRAJECTORY, Vector2::class)!!
        body.physics.velocity.set(trajectory).setAngleDeg(trajectory.angleDeg().roundAngleToStep(ANGLE_STEP))

        (spawnProps.get(ConstKeys.BLOCKS) as Iterable<Int>).forEach { id -> blockIds.add(id) }
    }

    override fun hitBlock(blockFixture: IFixture, thisShape: IGameShape2D, otherShape: IGameShape2D) {
        val id = blockFixture.getEntity().mapObjectId
        if (blockIds.isEmpty || (id != null && blockIds.contains(id))) {
            GameLogger.debug(TAG, "hitBlock(): id=$id, blockIds=$blockIds")
            explodeAndDie(thisShape, otherShape)
        } else GameLogger.debug(TAG, "hitBlock(): ignore hit by block: id=$id, blockIds=$blockIds")
    }

    override fun hitShield(shieldFixture: IFixture, thisShape: IGameShape2D, otherShape: IGameShape2D) {
        val shieldEntity = shieldFixture.getEntity()
        if (shieldEntity is Axe) return

        val explosionDamager = shieldEntity.asPlayer == null

        explodeAndDie(thisShape, otherShape, explosionDamager)
    }

    override fun explodeAndDie(vararg params: Any?) {
        GameLogger.debug(TAG, "explodeAndDie(): params=$params")
        destroy()
        try {
            val explosion = MegaEntityFactory.fetch(MagmaExplosion::class)!!
            explosion.spawn(
                props(
                    ConstKeys.OWNER pairTo this,
                    ConstKeys.POSITION pairTo body.getCenter(),
                    ConstKeys.ACTIVE pairTo if (params.size >= 3) params[2] as Boolean else true,
                )
            )

            val thisShape = params[0] as IGameShape2D
            val otherShape = params[1] as IGameShape2D
            val direction = getOverlapPushDirection(thisShape, otherShape) ?: getSingleMostDirectionFromStartToTarget(
                thisShape.getCenter(),
                otherShape.getCenter()
            )

            for (i in 0 until FIREBALLS_TO_SPAWN) {
                val angle = angles[direction]!![i]

                val trajectory = GameObjectPools.fetch(Vector2::class)
                    .set(0f, FIREBALL_IMPULSE * ConstVals.PPM)
                    .rotateDeg(angle)

                val gravity = GameObjectPools.fetch(Vector2::class)
                    .set(0f, FIREBALL_GRAVITY * ConstVals.PPM)

                val fireball = MegaEntityFactory.fetch(Fireball::class)!!
                fireball.spawn(
                    props(
                        ConstKeys.OWNER pairTo owner,
                        ConstKeys.GRAVITY pairTo gravity,
                        ConstKeys.TRAJECTORY pairTo trajectory,
                        ConstKeys.POSITION pairTo body.getCenter(),
                        ConstKeys.CULL_TIME pairTo FIREBALL_CULL_TIME
                    )
                )
            }
        } catch (e: Exception) {
            GameLogger.error(TAG, "Error while exploding spit fireball", e)
        }
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        blockIds.clear()
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        body.setSize(1.25f * ConstVals.PPM, ConstVals.PPM.toFloat())

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body, BodyFixtureDef.of(FixtureType.PROJECTILE, FixtureType.DAMAGER))
    }

    override fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(
            TAG, GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 5))
                .also { sprite -> sprite.setSize(2f * ConstVals.PPM) })
        .preProcess { _, sprite ->
            sprite.setCenter(body.getCenter())
            sprite.setOriginCenter()
            val index = directionIndex()
            val transposed = index % STEPS_PER_QUARTER >= DRAWN_STEPS
            val quarterTurns = index / STEPS_PER_QUARTER + if (transposed) 1 else 0
            sprite.rotation = quarterTurns * 90f
            sprite.setFlip(false, transposed)
        }
        .build()

    private fun directionIndex(): Int {
        val angle = body.physics.velocity.angleDeg().roundAngleToStep(ANGLE_STEP)
        return (angle / ANGLE_STEP).roundToInt() % (4 * STEPS_PER_QUARTER)
    }

    private fun drawingKey(): String {
        val stepInQuarter = directionIndex() % STEPS_PER_QUARTER
        val drawing = if (stepInQuarter >= DRAWN_STEPS) STEPS_PER_QUARTER - stepInQuarter else stepInQuarter
        return drawingKeys[drawing]
    }

    private fun defineAnimationsComponent(): AnimationsComponent {
        val animations = ObjectMap<String, IAnimation>()
        for (i in 0 until drawingKeys.size) {
            val key = drawingKeys[i]
            animations.put(key, Animation(regions[key], 2, 1, 0.05f, true))
        }
        return AnimationsComponentBuilder(this)
            .key(TAG)
            .animator(Animator({ drawingKey() }, animations))
            .build()
    }
}
