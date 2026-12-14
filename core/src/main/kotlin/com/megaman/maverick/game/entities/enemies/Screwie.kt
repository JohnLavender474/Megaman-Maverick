package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.animations.IAnimation
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.TimeMarkedRunnable
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setPosition
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.direction
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.contracts.AbstractEnemy
import com.megaman.maverick.game.entities.contracts.IFreezableEntity
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.entities.projectiles.Bullet
import com.megaman.maverick.game.entities.utils.FreezableEntityHandler
import com.megaman.maverick.game.utils.extensions.getPositionPoint
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getCenter
import com.megaman.maverick.game.world.body.getPositionPoint

class Screwie(services: MegaServices) : AbstractEnemy(services, size = Size.SMALL), IFreezableEntity {

    companion object {
        const val TAG = "Screwie"
        private var atlas: TextureAtlas? = null
        private const val SHOOT_DUR = 2f
        private const val DOWN_DUR = 1f
        private const val RISE_DROP_DUR = .3f
        private const val BULLET_VEL = 10f
        private val BULLET_TRAJECTORIES = gdxArrayOf(
            Vector2(-BULLET_VEL, 0f),
            Vector2(-BULLET_VEL, BULLET_VEL),
            Vector2(0f, BULLET_VEL),
            Vector2(BULLET_VEL, BULLET_VEL),
            Vector2(BULLET_VEL, 0f),
        )
        private val TYPES = gdxArrayOf(ConstKeys.RED, ConstKeys.BLUE)
        private val TYPE_POSE_KEYS = ObjectMap<String, kotlin.Array<String>>().also { keys ->
            for (i in 0 until TYPES.size) {
                val type = TYPES[i]
                keys.put(type, ScrewiePose.entries.map { "$type-${it.key}" }.toTypedArray())
            }
        }
    }

    private enum class ScrewiePose(val key: String) { DOWN("down"), SHOOT("shoot"), RISE("rise"), DROP("drop") }

    override var frozen: Boolean
        get() = freezeHandler.isFrozen()
        set(value) {
            freezeHandler.setFrozen(value)
        }

    private val freezeHandler = FreezableEntityHandler(this)

    private val downTimer = Timer(DOWN_DUR)
    private val riseTimer = Timer(RISE_DROP_DUR)
    private val shootTimer = Timer(SHOOT_DUR)
    private val dropTimer = Timer(RISE_DROP_DUR)

    private lateinit var animations: ObjectMap<String, IAnimation>

    private var upsideDown = false
    private var type = ""
    private lateinit var typePoseKeys: kotlin.Array<String>

    private val down: Boolean
        get() = !downTimer.isFinished()
    private val shooting: Boolean
        get() = !shootTimer.isFinished()
    private val rising: Boolean
        get() = !riseTimer.isFinished()

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        super.init()
        if (atlas == null) atlas = services.assets.getTextureAtlas(TextureAsset.ENEMIES_1.source)
        shootTimer.addRunnables(
            gdxArrayOf(
                TimeMarkedRunnable(0.5f) { shoot() },
                TimeMarkedRunnable(1.0f) { shoot() },
                TimeMarkedRunnable(1.5f) { shoot() }
            )
        )
        addComponent(defineAnimationsComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        type = spawnProps.getOrDefault(ConstKeys.TYPE, ConstKeys.BLUE, String::class)
        typePoseKeys = TYPE_POSE_KEYS[type] ?: throw IllegalArgumentException(
            "$TAG has no animations for type '$type'. Use one of ${TYPES.joinToString { "'$it'" }}."
        )
        upsideDown = spawnProps.getOrDefault(ConstKeys.DOWN, false, Boolean::class)

        downTimer.reset()
        riseTimer.setToEnd()
        shootTimer.reset()
        dropTimer.setToEnd()

        val position = if (upsideDown) Position.TOP_CENTER else Position.BOTTOM_CENTER
        val spawn = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getPositionPoint(position)
        body.positionOnPoint(spawn, position)

        val animationDuration = spawnProps.getOrDefault(
            "${ConstKeys.ANIMATION}_${ConstKeys.DURATION}", 0.1f,
            Float::class
        )
        animations.values().forEach { it.setFrameDuration(animationDuration) }

        frozen = false
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        frozen = false
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(ConstVals.PPM.toFloat(), 0.8f * ConstVals.PPM)

        val shapes = Array<() -> IDrawableShape?>()

        val damagerFixture = Fixture(body, FixtureType.DAMAGER, GameRectangle().setSize(0.15f * ConstVals.PPM))
        body.addFixture(damagerFixture)
        shapes.add { damagerFixture }

        val damageableFixture = Fixture(
            body,
            FixtureType.DAMAGEABLE,
            GameRectangle().setWidth(0.75f * ConstVals.PPM)
        )
        body.addFixture(damageableFixture)
        shapes.add { damageableFixture }

        body.preProcess.put(ConstKeys.DEFAULT) {
            val damageableBounds = damageableFixture.rawShape as GameRectangle
            when {
                down -> {
                    damageableBounds.setHeight(0.5f * ConstVals.PPM)
                    damageableFixture.offsetFromBodyAttachment.y = (if (upsideDown) 0.2f else -0.2f) * ConstVals.PPM
                }
                else -> {
                    damageableBounds.setHeight(0.8f * ConstVals.PPM)
                    damageableFixture.offsetFromBodyAttachment.y = 0f
                }
            }
        }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = shapes, debug = true))

        return BodyComponentCreator.create(this, body)
    }

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add {
            freezeHandler.update(it)

            if (frozen || services.gameCamera.rotating) return@add

            when {
                !downTimer.isFinished() -> {
                    downTimer.update(it)
                    if (downTimer.isFinished()) riseTimer.reset()
                }
                !riseTimer.isFinished() -> {
                    riseTimer.update(it)
                    if (riseTimer.isFinished()) shootTimer.reset()
                }
                !shootTimer.isFinished() -> {
                    shootTimer.update(it)
                    if (shootTimer.isFinished()) dropTimer.reset()
                }
                !dropTimer.isFinished() -> {
                    dropTimer.update(it)
                    if (dropTimer.isFinished()) downTimer.reset()
                }
            }
        }
    }

    override fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite()
        sprite.setSize(2f * ConstVals.PPM)
        val component = SpritesComponent(sprite)
        component.putPreProcess { _, _ ->
            val position = if (upsideDown) Position.TOP_CENTER else Position.BOTTOM_CENTER
            val bodyPosition = body.getPositionPoint(position)
            sprite.setPosition(bodyPosition, position)

            sprite.setFlip(false, upsideDown)

            sprite.hidden = damageBlink
        }
        return component
    }

    private fun defineAnimationsComponent(): AnimationsComponent {
        val keySupplier: (String?) -> String? = key@{
            if (frozen) return@key "frozen"

            val pose = when {
                down -> ScrewiePose.DOWN
                shooting -> ScrewiePose.SHOOT
                rising -> ScrewiePose.RISE
                else -> ScrewiePose.DROP
            }

            return@key typePoseKeys[pose.ordinal]
        }
        animations = objectMapOf(
            "frozen_down" pairTo Animation(atlas!!.findRegion("Screwie/frozen_down")),
            "frozen_drop" pairTo Animation(atlas!!.findRegion("Screwie/frozen_drop")),
            "frozen_rise" pairTo Animation(atlas!!.findRegion("Screwie/frozen_rise")),
            "frozen_shoot" pairTo Animation(atlas!!.findRegion("Screwie/frozen_shoot")),
            "red-down" pairTo Animation(atlas!!.findRegion("RedScrewie/Down")),
            "red-rise" pairTo Animation(atlas!!.findRegion("RedScrewie/Rise"), 3, 1, 0.1f, false),
            "red-drop" pairTo Animation(atlas!!.findRegion("RedScrewie/Drop"), 3, 1, 0.1f, false),
            "red-shoot" pairTo Animation(atlas!!.findRegion("RedScrewie/Shoot"), 3, 1, 0.1f, true),
            "blue-down" pairTo Animation(atlas!!.findRegion("BlueScrewie/Down")),
            "blue-rise" pairTo Animation(atlas!!.findRegion("BlueScrewie/Rise"), 3, 1, 0.1f, false),
            "blue-drop" pairTo Animation(atlas!!.findRegion("BlueScrewie/Drop"), 3, 1, 0.1f, false),
            "blue-shoot" pairTo Animation(atlas!!.findRegion("BlueScrewie/Shoot"), 3, 1, 0.1f, true),
        )
        val animator = Animator(keySupplier, animations)
        return AnimationsComponent(this, animator)
    }

    private fun shoot() {
        requestToPlaySound(SoundAsset.ENEMY_BULLET_SOUND, false)

        BULLET_TRAJECTORIES.forEach {
            val spawn = body.getCenter()
            when {
                it.x > 0 -> spawn.x += 0.2f * ConstVals.PPM
                it.x < 0 -> spawn.x -= 0.2f * ConstVals.PPM
            }
            spawn.y += when {
                upsideDown -> -0.35f
                else -> 0.35f
            } * ConstVals.PPM

            val trajectory = it.cpy().scl(movementScalar * ConstVals.PPM)
            if (upsideDown) trajectory.y *= -1f

            val bullet = MegaEntityFactory.fetch(Bullet::class)!!
            bullet.spawn(
                props(
                    "${ConstKeys.SPAWN}_${ConstKeys.RESIDUAL}" pairTo false,
                    ConstKeys.DIRECTION pairTo targetPlayer.direction,
                    ConstKeys.TRAJECTORY pairTo trajectory,
                    ConstKeys.POSITION pairTo spawn,
                    ConstKeys.OWNER pairTo this,
                )
            )
        }
    }
}
