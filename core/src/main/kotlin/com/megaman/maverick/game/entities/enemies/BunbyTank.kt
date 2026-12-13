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
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.extensions.equalsAny
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.interfaces.IDirectional
import com.maverick.game.engine.common.interfaces.IFaceable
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
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.entities.contracts.IDrawableShapesEntity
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
import com.megaman.maverick.game.entities.projectiles.BunbyRedRocket
import com.megaman.maverick.game.entities.utils.FreezableEntityHandler
import com.megaman.maverick.game.entities.utils.SpriteSkin
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.getPositionPoint
import com.megaman.maverick.game.utils.extensions.getRotatedBounds
import com.megaman.maverick.game.world.body.*

class BunbyTank(services: MegaServices) : AbstractEnemy(services, size = Size.MEDIUM), IFreezableEntity, IAnimatedEntity,
    IDrawableShapesEntity, IFaceable, IDirectional {

    companion object {
        const val TAG = "BunbyTank"
        private val SKINS = objectSetOf(SpriteSkin.DEFAULT, SpriteSkin.LAB)
        private const val FROZEN = "frozen"

        private const val MOVE_SPEED = 3f

        private const val SHOOT_DUR = 0.5f
        private const val SHOOT_TIME = 0.35f
        private const val AFTER_SHOOT_DELAY = 0.75f

        private const val GRAVITY = 22.5f

        private const val ROCKET_SPEED = 10f

        private val regions = ObjectMap<String, TextureRegion>()
        private val STILL_KEYS = SpriteSkin.entries.map {
            it.regionName(
                tag = TAG,
                key = "Still"
            )
        }.toTypedArray()
        private val SHOOT_KEYS = SpriteSkin.entries.map {
            it.regionName(
                tag = TAG,
                key = "Shoot"
            )
        }.toTypedArray()
        private val ROLL_KEYS = SpriteSkin.entries.map {
            it.regionName(
                tag = TAG,
                key = "Roll"
            )
        }.toTypedArray()
    }

    override var direction: Direction
        get() = body.direction
        set(value) {
            body.direction = value
        }
    override lateinit var facing: Facing

    override var frozen: Boolean
        get() = freezeHandler.isFrozen()
        set(value) {
            freezeHandler.setFrozen(value)
        }

    private val freezeHandler = FreezableEntityHandler(this)

    private val shootTimer = Timer(SHOOT_DUR, TimeMarkedRunnable(SHOOT_TIME) { shoot() })
    private val afterShootDelayTimer = Timer(AFTER_SHOOT_DELAY)
    private val shootScanner = GameRectangle()
    private val turnAroundScanner = GameRectangle()
    private lateinit var animations: ObjectMap<String, IAnimation>
    private var skin = SpriteSkin.DEFAULT

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.ENEMIES_2.source)
            SKINS.forEach { skin ->
                gdxArrayOf("Still", "Roll", "Shoot").forEach { key ->
                    val name = skin.regionName(TAG, key)
                    regions.put(name, atlas.findRegion(name))
                }
            }
            regions.put(FROZEN, atlas.findRegion("$TAG/$FROZEN"))
        }
        super.init()
        addComponent(defineAnimationsComponent())
        addDebugShapeSupplier { shootScanner }
        addDebugShapeSupplier { turnAroundScanner }
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        skin = SpriteSkin.of(TAG, spawnProps, SKINS)

        val spawn = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getPositionPoint(Position.BOTTOM_CENTER)
        body.setBottomCenterToPoint(spawn)

        direction =
            Direction.valueOf(spawnProps.getOrDefault(ConstKeys.DIRECTION, ConstKeys.UP, String::class).uppercase())
        facing = when (direction) {
            Direction.UP -> if (targetPlayer.body.getX() < body.getX()) Facing.LEFT else Facing.RIGHT
            Direction.DOWN -> if (targetPlayer.body.getX() < body.getX()) Facing.RIGHT else Facing.LEFT
            Direction.LEFT -> if (targetPlayer.body.getY() < body.getY()) Facing.LEFT else Facing.RIGHT
            Direction.RIGHT -> if (targetPlayer.body.getY() < body.getY()) Facing.RIGHT else Facing.LEFT
        }

        shootTimer.setToEnd()
        afterShootDelayTimer.setToEnd()

        val shootFrameDuration =
            spawnProps.getOrDefault("${ConstKeys.SHOOT}_${ConstKeys.FRAME}", 0.15f, Float::class)
        SKINS.forEach { skin -> animations.get(skin.regionName(TAG, "Shoot")).setFrameDuration(shootFrameDuration) }

        val rollFrameDuration =
            spawnProps.getOrDefault("${ConstKeys.ROLL}_${ConstKeys.FRAME}", 0.1f, Float::class)
        SKINS.forEach { skin -> animations.get(skin.regionName(TAG, "Roll")).setFrameDuration(rollFrameDuration) }

        frozen = false
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        frozen = false
    }

    private fun shoot() {
        GameLogger.debug(TAG, "shoot()")

        val offset = GameObjectPools.fetch(Vector2::class)
        when (direction) {
            Direction.UP -> offset.set(0.5f * facing.value, 0.25f)
            Direction.DOWN -> offset.set(-0.5f * facing.value, 0.25f)
            Direction.LEFT -> offset.set(0.275f, 0.5f * facing.value)
            Direction.RIGHT -> offset.set(0.275f, -0.5f * facing.value)
        }.scl(ConstVals.PPM.toFloat())

        val spawn = body.getCenter().add(offset)

        val trajectory = GameObjectPools.fetch(Vector2::class)
        when (direction) {
            Direction.UP -> trajectory.set(ROCKET_SPEED * facing.value, 0f)
            Direction.DOWN -> trajectory.set(-ROCKET_SPEED * facing.value, 0f)
            Direction.LEFT -> trajectory.set(0f, ROCKET_SPEED * facing.value)
            Direction.RIGHT -> trajectory.set(0f, -ROCKET_SPEED * facing.value)
        }.scl(ConstVals.PPM.toFloat() * movementScalar)

        val rocket = MegaEntityFactory.fetch(BunbyRedRocket::class)!!
        rocket.spawn(
            props(
                ConstKeys.OWNER pairTo this,
                ConstKeys.FACING pairTo facing,
                ConstKeys.POSITION pairTo spawn,
                ConstKeys.DIRECTION pairTo direction,
                ConstKeys.TRAJECTORY pairTo trajectory,
                ConstKeys.COLOR pairTo skin.name
            )
        )

        requestToPlaySound(SoundAsset.BURST_SOUND, false)
    }

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add { delta ->
            freezeHandler.update(delta)

            if (frozen) {
                body.physics.velocity.setZero()
                return@add
            }

            if (services.gameCamera.rotating) {
                body.physics.velocity.setZero()
                return@add
            }

            if (!afterShootDelayTimer.isFinished()) {
                afterShootDelayTimer.update(delta)
                return@add
            }

            if (!shootTimer.isFinished()) {
                shootTimer.update(delta)
                if (shootTimer.isJustFinished()) afterShootDelayTimer.reset()
                return@add
            }

            val size = (when {
                direction.isVertical() -> GameObjectPools.fetch(Vector2::class).set(10f, 0.75f)
                else -> GameObjectPools.fetch(Vector2::class).set(0.75f, 10f)
            }).scl(ConstVals.PPM.toFloat())
            shootScanner.setSize(size)
            turnAroundScanner.setSize(size)

            val position = when (direction) {
                Direction.UP -> if (isFacing(Facing.LEFT)) Position.CENTER_RIGHT else Position.CENTER_LEFT
                Direction.DOWN -> if (isFacing(Facing.LEFT)) Position.CENTER_LEFT else Position.CENTER_RIGHT
                Direction.LEFT -> if (isFacing(Facing.LEFT)) Position.TOP_CENTER else Position.BOTTOM_CENTER
                Direction.RIGHT -> if (isFacing(Facing.LEFT)) Position.BOTTOM_CENTER else Position.TOP_CENTER
            }
            val shootScannerPosition = body.getPositionPoint(position)
            shootScanner.positionOnPoint(shootScannerPosition, position)
            val turnAroundScannerPosition = body.getPositionPoint(position.opposite())
            turnAroundScanner.positionOnPoint(turnAroundScannerPosition, position.opposite())

            if (targetPlayer.existenceState.liveAfterUpdate) {
                if (body.getBounds().overlaps(services.gameCamera.getRotatedBounds()) &&
                    targetPlayer.body.getBounds().overlaps(shootScanner)
                ) {
                    body.physics.velocity.setZero()
                    shootTimer.reset()
                    return@add
                } else if (targetPlayer.body.getBounds().overlaps(turnAroundScanner)) swapFacing()
            }

            val velocity = GameObjectPools.fetch(Vector2::class)
            when (direction) {
                Direction.UP -> velocity.set(MOVE_SPEED * facing.value, 0f)
                Direction.DOWN -> velocity.set(-MOVE_SPEED * facing.value, 0f)
                Direction.LEFT -> velocity.set(0f, MOVE_SPEED * facing.value)
                Direction.RIGHT -> velocity.set(0f, -MOVE_SPEED * facing.value)
            }.scl(ConstVals.PPM.toFloat() * movementScalar)
            body.physics.velocity.set(velocity)

            val gravity = GameObjectPools.fetch(Vector2::class)
            when (direction) {
                Direction.UP -> velocity.set(0f, -GRAVITY)
                Direction.DOWN -> velocity.set(0f, GRAVITY)
                Direction.LEFT -> velocity.set(GRAVITY, 0f)
                Direction.RIGHT -> velocity.set(-GRAVITY, 0f)
            }.scl(ConstVals.PPM.toFloat() * movementScalar)
            body.physics.gravity.set(gravity)
        }
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.DYNAMIC)
        body.setSize(ConstVals.PPM.toFloat(), 1.5f * ConstVals.PPM)

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        val bodyFixture = Fixture(body, FixtureType.BODY, GameRectangle(body))
        body.addFixture(bodyFixture)
        debugShapes.add { bodyFixture }

        val damagerFixture = Fixture(body, FixtureType.DAMAGER, GameRectangle(body))
        body.addFixture(damagerFixture)
        debugShapes.add { damagerFixture }

        val damageableFixture = Fixture(body, FixtureType.DAMAGEABLE, GameRectangle(body))
        body.addFixture(damageableFixture)
        debugShapes.add { damageableFixture }

        val leftSideFixture = Fixture(
            body, FixtureType.SIDE, GameRectangle().setSize(
                0.1f * ConstVals.PPM, ConstVals.PPM.toFloat()
            )
        )
        leftSideFixture.putProperty(ConstKeys.SIDE, ConstKeys.LEFT)
        leftSideFixture.offsetFromBodyAttachment.x = -body.getWidth() / 2f
        body.addFixture(leftSideFixture)
        debugShapes.add { leftSideFixture }

        val rightSideFixture = Fixture(
            body, FixtureType.SIDE, GameRectangle().setSize(
                0.1f * ConstVals.PPM, ConstVals.PPM.toFloat()
            )
        )
        rightSideFixture.putProperty(ConstKeys.SIDE, ConstKeys.RIGHT)
        rightSideFixture.offsetFromBodyAttachment.x = body.getWidth() / 2f
        body.addFixture(rightSideFixture)
        debugShapes.add { rightSideFixture }

        val leftFootFixture = Fixture(
            body, FixtureType.CONSUMER, GameRectangle().setSize(
                0.1f * ConstVals.PPM, 0.1f * ConstVals.PPM
            )
        )
        leftFootFixture.offsetFromBodyAttachment.set(
            (-0.5f * ConstVals.PPM) - (body.getWidth() / 2f),
            -body.getHeight() / 2f
        )
        leftFootFixture.setReceiver(Receivers.FILTER) { fixture ->
            fixture.getType().equalsAny(FixtureType.BLOCK, FixtureType.DEATH)
        }
        leftFootFixture.setReceiver(Receivers.CONSUMER) { _, fixture ->
            when (fixture.getType()) {
                FixtureType.BLOCK -> leftFootFixture.putProperty(ConstKeys.BLOCK, true)
                FixtureType.DEATH -> leftFootFixture.putProperty(ConstKeys.DEATH, true)
            }
        }
        body.addFixture(leftFootFixture)
        debugShapes.add { leftFootFixture }

        val rightFootFixture = Fixture(
            body, FixtureType.CONSUMER, GameRectangle().setSize(
                0.1f * ConstVals.PPM, 0.1f * ConstVals.PPM
            )
        )
        rightFootFixture.offsetFromBodyAttachment.set(
            (0.5f * ConstVals.PPM) + (body.getWidth() / 2f),
            -body.getHeight() / 2f
        )
        rightFootFixture.setReceiver(Receivers.FILTER) { fixture ->
            fixture.getType().equalsAny(FixtureType.BLOCK, FixtureType.DEATH)
        }
        rightFootFixture.setReceiver(Receivers.CONSUMER) { _, fixture ->
            when (fixture.getType()) {
                FixtureType.BLOCK -> rightFootFixture.putProperty(ConstKeys.BLOCK, true)
                FixtureType.DEATH -> rightFootFixture.putProperty(ConstKeys.DEATH, true)
            }
        }
        body.addFixture(rightFootFixture)
        debugShapes.add { rightFootFixture }

        body.preProcess.put(ConstKeys.DEFAULT) {
            leftFootFixture.putProperty(ConstKeys.BLOCK, false)
            leftFootFixture.putProperty(ConstKeys.DEATH, false)
            rightFootFixture.putProperty(ConstKeys.BLOCK, false)
            rightFootFixture.putProperty(ConstKeys.DEATH, false)
        }

        body.postProcess.put(ConstKeys.DEFAULT) {
            if (isFacing(Facing.LEFT)) {
                if (body.isSensing(BodySense.SIDE_TOUCHING_BLOCK_LEFT) ||
                    leftFootFixture.getProperty(ConstKeys.BLOCK, Boolean::class) != true ||
                    leftFootFixture.getProperty(ConstKeys.DEATH, Boolean::class) == true
                ) facing = Facing.RIGHT
            } else if (isFacing(Facing.RIGHT)) {
                if (body.isSensing(BodySense.SIDE_TOUCHING_BLOCK_RIGHT) ||
                    rightFootFixture.getProperty(ConstKeys.BLOCK, Boolean::class) != true ||
                    rightFootFixture.getProperty(ConstKeys.DEATH, Boolean::class) == true
                ) facing = Facing.LEFT
            }
        }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body)
    }

    override fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite()
        sprite.setSize(2.5f * ConstVals.PPM)
        val component = SpritesComponent(sprite)
        component.putPreProcess { _, _ ->
            sprite.setFlip(isFacing(Facing.LEFT), false)
            sprite.setOriginCenter()
            sprite.rotation = direction.rotation

            val position = when (direction) {
                Direction.UP -> Position.BOTTOM_CENTER
                Direction.DOWN -> Position.TOP_CENTER
                Direction.LEFT -> Position.CENTER_RIGHT
                Direction.RIGHT -> Position.CENTER_LEFT
            }
            val bodyPosition = body.getPositionPoint(position)
            sprite.setPosition(bodyPosition, position)

            if (direction == Direction.LEFT)
                sprite.translateX(0.15f * ConstVals.PPM)
            else if (direction == Direction.RIGHT)
                sprite.translateX(-0.15f * ConstVals.PPM)

            sprite.hidden = damageBlink
        }
        return component
    }

    private fun defineAnimationsComponent(): AnimationsComponent {
        val keySupplier: (String?) -> String? = {
            if (frozen) FROZEN
            else if (!afterShootDelayTimer.isFinished()) STILL_KEYS[skin.ordinal]
            else if (!shootTimer.isFinished()) SHOOT_KEYS[skin.ordinal]
            else ROLL_KEYS[skin.ordinal]
        }
        animations = objectMapOf(FROZEN pairTo Animation(regions.get(FROZEN)))
        SKINS.forEach { skin ->
            val still = STILL_KEYS[skin.ordinal]
            val shoot = SHOOT_KEYS[skin.ordinal]
            val roll = ROLL_KEYS[skin.ordinal]
            animations.put(still, Animation(regions.get(still)))
            animations.put(shoot, Animation(regions.get(shoot), 3, 1, 0.15f, false))
            animations.put(roll, Animation(regions.get(roll), 2, 1, 0.1f, true))
        }
        val animator = Animator(keySupplier, animations)
        return AnimationsComponent(this, animator)
    }
}
