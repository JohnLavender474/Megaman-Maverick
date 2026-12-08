package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.AnimatorBuilder
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.interfaces.IDirectional
import com.maverick.game.engine.common.interfaces.IFaceable
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setPosition
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.animations.AnimationDef
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.contracts.AbstractEnemy
import com.megaman.maverick.game.entities.contracts.IFreezableEntity
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.entities.utils.FreezableEntityHandler
import com.megaman.maverick.game.utils.AnimationUtils
import com.megaman.maverick.game.utils.extensions.getOpposingPosition
import com.megaman.maverick.game.utils.extensions.getPositionPoint
import com.megaman.maverick.game.utils.misc.FacingUtils
import com.megaman.maverick.game.world.body.*

class SuctionRoller(services: MegaServices) : AbstractEnemy(services, size = Size.SMALL), IFreezableEntity, IFaceable,
    IDirectional {

    companion object {
        const val TAG = "SuctionRoller"

        private const val GRAVITY = 15.0f
        private val STANDARD_GRAVITY = StandardGravity(
            ground = 0f,
            air = GRAVITY
        )
        private const val VEL_X = 2.5f
        private const val VEL_Y = 2.5f
        private const val TURN_DUR = 0.25f
        private const val WALK_FRAMES = 5

        private val regions = ObjectMap<String, TextureRegion>()
        private val animDefs = objectMapOf(
            "walk" pairTo AnimationDef(1, 5, 0.1f, true),
            "frozen" pairTo AnimationDef()
        )
    }

    override lateinit var facing: Facing

    /**
     * Reads the frame of the surface the roller holds; a write sets its gravity. On a surface the body turns only
     * when the latch ([clingTimer], then [turnTimer]) ends, so a write can leave the two different for that time.
     */
    override var direction: Direction
        get() = body.direction
        set(value) {
            if (value == gravityDirection) return
            gravityDirection = value
            when {
                value == body.direction -> flipping = false
                isOnSurface() -> startFlip()
                else -> turnToGravity()
            }
        }

    override var frozen: Boolean
        get() = freezeHandler.isFrozen()
        set(value) {
            freezeHandler.setFrozen(value)
        }

    private val freezeHandler = FreezableEntityHandler(this)

    private var onWall = false
    private var wasOnWall = false

    /** Kept from the last frame with no camera turn: the body is not stepped during the turn, so its senses go stale. */
    private var onSurface = false

    private var gravityDirection = Direction.UP
    private var lastWorldGravity = Direction.UP
    private var flipping = false
    private val clingTimer = Timer(ConstVals.GAME_CAM_ROTATE_TIME)
    private val turnTimer = Timer(TURN_DUR)
    private var flipStartRotation = 0f
    private var flipSteps = 0
    private var flipStepSign = 1f
    private var flipFacing = Facing.LEFT

    private var dropping = false

    /** The world step of the last turn: a FEET_ON_GROUND sense from that step or before is from the old frame. */
    private var turnStep = Body.NO_STEP

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.ENEMIES_1.source)
            animDefs.keys().forEach { key -> regions.put(key, atlas.findRegion("$TAG/$key")) }
            val walk = regions["walk"]
            regions.put("latch", TextureRegion(walk, 0, 0, walk.regionWidth / WALK_FRAMES, walk.regionHeight))
        }
        super.init()
        addComponent(defineAnimationsComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        val spawn = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getPositionPoint(Position.BOTTOM_CENTER)
        body.positionOnPoint(spawn, Position.BOTTOM_CENTER)

        body.direction = Direction.UP
        gravityDirection = Direction.UP
        lastWorldGravity = Direction.UP
        facing = if (targetPlayer.body.getX() > body.getX()) Facing.RIGHT else Facing.LEFT

        onWall = false
        wasOnWall = false
        onSurface = false

        flipping = false
        turnStep = Body.NO_STEP
        dropping = false

        frozen = false
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        frozen = false
    }

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add { delta ->
            freezeHandler.update(delta)

            if (frozen) {
                setVelocityAlongFloor(0f)
                return@add
            }

            val worldGravity = services.gravity.direction
            if (worldGravity != lastWorldGravity) {
                lastWorldGravity = worldGravity
                direction = worldGravity
            }

            val cameraTurning = services.gameCamera.rotating

            if (flipping) {
                clingTimer.update(delta)
                if (clingTimer.isFinished() && !cameraTurning) {
                    turnTimer.update(delta)
                    if (turnTimer.isFinished()) turnToGravity()
                }
            }

            if (cameraTurning) return@add

            if (dropping && body.stepSerial != turnStep && body.isSensing(BodySense.FEET_ON_GROUND)) dropping = false

            wasOnWall = onWall
            onWall = !dropping && FacingUtils.isFacingBlock(this)
            onSurface = body.isSensing(BodySense.FEET_ON_GROUND) || onWall || wasOnWall

            if (!flipping &&
                targetPlayer.existenceState.liveAfterUpdate &&
                body.isSensing(BodySense.FEET_ON_GROUND)
            ) facePlayer()
        }
    }

    private fun isOnSurface() = !dropping && when {
        services.gameCamera.rotating -> onSurface
        else -> body.isSensing(BodySense.FEET_ON_GROUND) || onWall || wasOnWall
    }

    private fun facingAfterTurn() = if (gravityDirection == body.direction.getOpposite()) facing.opposite() else facing

    private fun startFlip() {
        flipStartRotation = surfaceRotation()
        val turn = ((gravityDirection.rotation - flipStartRotation) % 360f + 360f) % 360f
        flipSteps = if (turn == 180f) 2 else if (turn == 0f) 0 else 1
        flipStepSign = if (turn == 270f) -1f else 1f
        flipFacing = facingAfterTurn()
        flipping = true
        clingTimer.reset()
        turnTimer.reset()
    }

    private fun turnToGravity() {
        flipping = false
        facing = facingAfterTurn()
        body.direction = gravityDirection
        body.physics.velocity.setZero()
        dropping = true
        turnStep = body.stepSerial
        onWall = false
        wasOnWall = false
    }

    private fun facePlayer() {
        val player = targetPlayer.body.getBounds()
        val bounds = body.getBounds()
        val playerOnWorldLeftOrBelow = when (direction) {
            Direction.UP, Direction.DOWN -> player.getMaxX() < bounds.getX()
            Direction.LEFT, Direction.RIGHT -> player.getMaxY() < bounds.getY()
        }
        val playerOnWorldRightOrAbove = when (direction) {
            Direction.UP, Direction.DOWN -> player.getX() > bounds.getMaxX()
            Direction.LEFT, Direction.RIGHT -> player.getY() > bounds.getMaxY()
        }
        val facingRightMovesWorldRightOrUp = direction == Direction.UP || direction == Direction.LEFT
        when {
            playerOnWorldLeftOrBelow -> facing = if (facingRightMovesWorldRightOrUp) Facing.LEFT else Facing.RIGHT
            playerOnWorldRightOrAbove -> facing = if (facingRightMovesWorldRightOrUp) Facing.RIGHT else Facing.LEFT
        }
    }

    private fun setVelocityAlongFloor(speed: Float) {
        when (direction) {
            Direction.UP -> body.physics.velocity.x = speed
            Direction.DOWN -> body.physics.velocity.x = -speed
            Direction.LEFT -> body.physics.velocity.y = speed
            Direction.RIGHT -> body.physics.velocity.y = -speed
        }
    }

    private fun setVelocityAwayFromFloor(speed: Float) {
        when (direction) {
            Direction.UP -> body.physics.velocity.y = speed
            Direction.DOWN -> body.physics.velocity.y = -speed
            Direction.LEFT -> body.physics.velocity.x = -speed
            Direction.RIGHT -> body.physics.velocity.x = speed
        }
    }

    private fun translateAwayFromFloor(distance: Float) {
        when (direction) {
            Direction.UP -> body.translate(
                x = 0f,
                y = distance
            )
            Direction.DOWN -> body.translate(
                x = 0f,
                y = -distance
            )
            Direction.LEFT -> body.translate(
                x = -distance,
                y = 0f
            )
            Direction.RIGHT -> body.translate(
                x = distance,
                y = 0f
            )
        }
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.DYNAMIC)
        body.setSize(ConstVals.PPM.toFloat())
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        val bodyFixture = Fixture(
            body,
            FixtureType.BODY,
            GameRectangle().setSize(0.75f * ConstVals.PPM, ConstVals.PPM.toFloat()),
        )
        body.addFixture(bodyFixture)
        bodyFixture.drawingColor = Color.BLUE
        debugShapes.add { bodyFixture }

        val feetFixture =
            Fixture(body, FixtureType.FEET, GameRectangle().setSize(0.25f * ConstVals.PPM, 0.1f * ConstVals.PPM))
        feetFixture.offsetFromBodyAttachment.y = -body.getHeight() / 2f
        body.addFixture(feetFixture)
        feetFixture.drawingColor = Color.GREEN
        debugShapes.add { feetFixture }

        val leftFixture =
            Fixture(
                body,
                FixtureType.SIDE,
                GameRectangle().setSize(ConstVals.PPM / 32f, ConstVals.PPM.toFloat())
            )
        leftFixture.offsetFromBodyAttachment.x = -body.getWidth() / 2f
        leftFixture.offsetFromBodyAttachment.y = 0.25f * ConstVals.PPM
        leftFixture.putProperty(ConstKeys.SIDE, ConstKeys.LEFT)
        body.addFixture(leftFixture)
        leftFixture.drawingColor = Color.ORANGE
        debugShapes.add { leftFixture }

        val rightFixture = Fixture(
            body,
            FixtureType.SIDE,
            GameRectangle().setSize(0.1f * ConstVals.PPM, ConstVals.PPM.toFloat())
        )
        rightFixture.offsetFromBodyAttachment.x = body.getWidth() / 2f
        rightFixture.offsetFromBodyAttachment.y = 0.25f * ConstVals.PPM
        rightFixture.putProperty(ConstKeys.SIDE, ConstKeys.RIGHT)
        body.addFixture(rightFixture)
        rightFixture.drawingColor = Color.ORANGE
        debugShapes.add { rightFixture }

        val damageableFixture = Fixture(
            body,
            FixtureType.DAMAGEABLE,
            GameRectangle().setSize(0.75f * ConstVals.PPM, ConstVals.PPM.toFloat()),
        )
        body.addFixture(damageableFixture)

        val damagerFixture = Fixture(
            body,
            FixtureType.DAMAGER,
            GameRectangle().setSize(0.75f * ConstVals.PPM, ConstVals.PPM.toFloat()),
        )
        body.addFixture(damagerFixture)
        debugShapes.add { damagerFixture }

        body.preProcess.put(ConstKeys.GRAVITY, STANDARD_GRAVITY)
        body.preProcess.put(ConstKeys.DEFAULT) {
            if (!frozen) when {
                flipping -> {
                    body.physics.velocity.setZero()
                    body.physics.gravity.setZero()
                }
                dropping -> setVelocityAlongFloor(0f)
                onWall -> {
                    if (!wasOnWall) setVelocityAlongFloor(0f)
                    setVelocityAwayFromFloor(VEL_Y * ConstVals.PPM)
                }
                else -> {
                    if (wasOnWall) translateAwayFromFloor(ConstVals.PPM / 10f)
                    setVelocityAlongFloor(VEL_X * ConstVals.PPM * facing.value)
                }
            }
        }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body)
    }

    override fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite()
        sprite.setSize(2f * ConstVals.PPM)
        val component = SpritesComponent(TAG pairTo sprite)
        component.putPreProcess(TAG) { _, _ ->
            val flipStep = if (!flipping) -1
            else minOf(
                a = flipSteps,
                b = (turnTimer.getRatio() * (flipSteps + 1)).toInt()
            )
            val spriteFacing = if (flipStep >= 0 && flipStep == flipSteps) flipFacing else facing

            sprite.setFlip(spriteFacing == Facing.RIGHT, false)
            sprite.hidden = damageBlink

            val position = when {
                onWall -> if (facing == Facing.LEFT) worldSideOfLocalLeft() else worldSideOfLocalLeft().opposite()
                else -> direction.getOpposingPosition()
            }

            val bodyPosition = body.getPositionPoint(position)

            sprite.setPosition(bodyPosition, position)

            sprite.setOriginCenter()
            sprite.rotation = when {
                flipStep >= 0 -> flipStartRotation + flipStep * 90f * flipStepSign
                else -> surfaceRotation()
            }
        }
        return component
    }

    private fun surfaceRotation() = direction.rotation + when {
        onWall -> if (facing == Facing.LEFT) -90f else 90f
        else -> 0f
    }

    private fun worldSideOfLocalLeft() = when (direction) {
        Direction.UP -> Position.CENTER_LEFT
        Direction.DOWN -> Position.CENTER_RIGHT
        Direction.LEFT -> Position.BOTTOM_CENTER
        Direction.RIGHT -> Position.TOP_CENTER
    }

    private fun defineAnimationsComponent() = AnimationsComponentBuilder(this)
        .key(TAG)
        .animator(
            AnimatorBuilder()
                .setKeySupplier {
                    when {
                        frozen -> "frozen"
                        flipping -> "latch"
                        else -> "walk"
                    }
                }
                .applyToAnimations { animations ->
                    AnimationUtils.loadAnimationDefs(animDefs, animations, regions)
                    animations.put("latch", Animation(regions["latch"]))
                }
                .build()
        )
        .build()
}
