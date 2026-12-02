package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.AnimatorBuilder
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.interfaces.IDirectional
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.entities.contracts.IMotionEntity
import com.maverick.game.engine.entities.direction
import com.maverick.game.engine.motion.MotionComponent
import com.maverick.game.engine.motion.SineWave
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.MaverickSoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.damage.dmgNeg
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.contracts.AbstractEnemy
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.entities.hazards.SaucerRay
import com.megaman.maverick.game.entities.projectiles.Asteroid
import com.megaman.maverick.game.players.asPlayer
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.utils.extensions.getMotionValue
import com.megaman.maverick.game.utils.extensions.getPositionPoint
import com.megaman.maverick.game.utils.misc.DirectionPositionMapper
import com.megaman.maverick.game.world.body.*

class TellySaucer(services: MegaServices) : AbstractEnemy(services, size = Size.SMALL), IAnimatedEntity, IMotionEntity,
    IDirectional {

    companion object {
        const val TAG = "TellySaucer"

        private const val SPEED = 4f
        private const val FREQUENCY = 3f
        private const val AMPLITUDE = 0.25f

        private const val RAY_DELAY = 1f
        private const val RAY_DUR = 1f

        private val regions = ObjectMap<String, TextureRegion>()
    }

    override var direction: Direction
        get() = body.direction
        set(value) {
            body.direction = value
        }

    private val sinePos = Vector2()
    private val sine = SineWave(sinePos, 0f, 0f, FREQUENCY)

    private var ray: SaucerRay? = null

    private val rayDelay = Timer(RAY_DELAY)
    private val rayTimer = Timer(RAY_DUR)
    private val raying: Boolean
        get() = !rayTimer.isFinished()

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.ENEMIES_1.source)
            gdxArrayOf("spin", "flash", "collapsed").forEach { key -> regions.put(key, atlas.findRegion("$TAG/$key")) }
        }
        super.init()
        addComponent(MotionComponent())
        addComponent(defineAnimationsComponent())
        damageOverrides.put(Asteroid::class, dmgNeg(ConstVals.MAX_HEALTH))
    }

    override fun canSpawn(spawnProps: Properties): Boolean {
        if (!super.canSpawn(spawnProps)) return false

        val spawn = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getCenter()
        val left = players.nearestLiveTo(spawn).body.getCenter().x <= spawn.x

        val canSpawnLeft = spawnProps.getOrDefault(
            "${ConstKeys.CAN}_${ConstKeys.SPAWN}_${ConstKeys.LEFT}", true, Boolean::class
        )
        val canSpawnRight = spawnProps.getOrDefault(
            "${ConstKeys.CAN}_${ConstKeys.SPAWN}_${ConstKeys.RIGHT}", true, Boolean::class
        )

        if (left && !canSpawnLeft) return false
        if (!left && !canSpawnRight) return false

        return true
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        val spawn = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getCenter()
        body.setCenter(spawn)

        val left = spawnProps.getOrDefault(ConstKeys.LEFT, targetPlayer.body.getX() <= body.getX(), Boolean::class)
        val flip = spawnProps.getOrDefault(ConstKeys.FLIP, false, Boolean::class)

        body.getCenter(sinePos)
        val speed = ConstVals.PPM * if (left) -SPEED else SPEED
        val amplitude = ConstVals.PPM * if (flip) -AMPLITUDE else AMPLITUDE
        sine.set(sinePos, speed, amplitude, FREQUENCY)

        rayDelay.setToEnd()
        rayTimer.setToEnd()

        requestToPlaySound(MaverickSoundAsset.ALARM_SOUND, false)
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        ray?.destroy()
        ray = null
    }

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add update@{ delta ->
            direction = targetPlayer.direction

            if (services.gameCamera.rotating) {
                body.physics.velocity.setZero()

                rayTimer.setToEnd()
                ray?.destroy()
                ray = null

                return@update
            }

            rayTimer.update(delta)
            if (!rayTimer.isFinished()) {
                body.physics.velocity.setZero()
                return@update
            }
            if (rayTimer.isJustFinished()) {
                ray?.destroy()
                ray = null
            }
            rayDelay.update(delta)

            sine.update(delta)
            sine.getMotionValue()?.let { body.setCenter(it) }
        }
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(ConstVals.PPM.toFloat())
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        body.drawingColor = Color.GRAY

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        val rayScanner =
            Fixture(body, FixtureType.CONSUMER, GameRectangle().setSize(ConstVals.PPM.toFloat(), 4f * ConstVals.PPM))
        rayScanner.offsetFromBodyAttachment.y = -body.getHeight()
        rayScanner.setReceiver(Receivers.FILTER) { fixture ->
            fixture.getEntity().asPlayer != null && fixture.getType() == FixtureType.DAMAGEABLE
        }
        rayScanner.setReceiver(Receivers.CONSUMER) { processState, _ ->
            if (rayDelay.isFinished() && !raying) startRay()
        }
        body.addFixture(rayScanner)
        rayScanner.drawingColor = Color.GREEN
        debugShapes.add { rayScanner }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(
            this, body, BodyFixtureDef.of(FixtureType.BODY, FixtureType.DAMAGER, FixtureType.DAMAGEABLE)
        )
    }

    override fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(TAG, GameSprite().also { sprite -> sprite.setSize(2f * ConstVals.PPM) })
        .preProcess { _, sprite ->
            sprite.hidden = damageBlink
            sprite.setCenter(body.getCenter())
            sprite.setOriginCenter()
            sprite.rotation = targetPlayer.direction.rotation
        }
        .build()

    private fun defineAnimationsComponent() = AnimationsComponentBuilder(this)
        .key(TAG)
        .animator(
            AnimatorBuilder()
                .setKeySupplier { if (services.gameCamera.rotating) "collapsed" else if (raying) "flash" else "spin" }
                .addAnimations(
                    "flash" pairTo Animation(regions["flash"], 2, 1, 0.1f, true),
                    "spin" pairTo Animation(regions["spin"], 3, 2, 0.1f, true)
                )
                .build()
        )
        .build()

    private fun startRay() {
        GameLogger.debug(TAG, "startRay()")

        val spawn = body.getBounds().getPositionPoint(DirectionPositionMapper.getInvertedPosition(direction))
        when (direction) {
            Direction.UP -> {}
            Direction.DOWN -> {}
            Direction.LEFT -> spawn.x += 1.5f * ConstVals.PPM
            Direction.RIGHT -> spawn.x -= 1.5f * ConstVals.PPM
        }

        val ray = MegaEntityFactory.fetch(SaucerRay::class)!!
        ray.spawn(props(ConstKeys.POSITION pairTo spawn, ConstKeys.DIRECTION pairTo direction))
        this.ray = ray

        rayDelay.reset()
        rayTimer.reset()
    }
}
