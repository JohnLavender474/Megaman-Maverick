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
import com.megaman.maverick.game.entities.utils.GravityFrame
import com.megaman.maverick.game.entities.utils.GroundProbe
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
        private const val HOP_LIFT = 0.1f
        private const val HOP_DUR = 0.5f
        private const val LOOK_AHEAD_MARGIN = 0.05f
        private const val PROBE_INSET = 0.01f
        private const val HEAD_PROBE_INSET = 0.1f
        private const val WALL_PROBE_REACH = 0.07f
        private const val SIDE_SENSOR_BELOW_CENTER = 0.25f
        private const val SIDE_SENSOR_ABOVE_CENTER = 0.75f
        private const val STALL_DUR = 0.25f
        private const val STALL_DIST = 0.1f
        private const val WALK_FRAMES = 5

        private val regions = ObjectMap<String, TextureRegion>()
        private val animDefs = objectMapOf(
            "walk" pairTo AnimationDef(1, 5, 0.1f, true),
            "frozen" pairTo AnimationDef()
        )
    }

    private enum class SurfaceState { SPAWN, WALK, CLIMB, HOP, FALL, LATCH }

    override lateinit var facing: Facing

    /**
     * Reads the frame of the surface the roller holds; a write only requests a gravity. On a surface the frame stays
     * until the roller leaves that surface, so the two can differ for as long as it holds on.
     */
    override var direction: Direction
        get() = body.direction
        set(value) = onGravityRequest(
            value = value,
            sensesOfThisStepStale = true
        )

    override var frozen: Boolean
        get() = freezeHandler.isFrozen()
        set(value) {
            freezeHandler.setFrozen(value)
        }

    private val freezeHandler = FreezableEntityHandler(this)
    private lateinit var groundProbe: GroundProbe

    private var state = SurfaceState.SPAWN
    private var latchedOf = SurfaceState.WALK
    private var turnSeen = false
    private val latchTimer = Timer(ConstVals.GAME_CAM_ROTATE_TIME)
    private val hopTimer = Timer(HOP_DUR)
    private var hopLiftPending = false

    /** Set by a frame turn until the feet touch: the turned side sensors can sit inside the surface left behind. */
    private var wallsIgnored = false

    private var gravityDirection = Direction.UP
    private var lastWorldGravity = Direction.UP

    private var lastReadSerial = Body.NO_STEP

    /** A step whose contacts were found with the fixtures of the frame before a turn: its senses must not be read. */
    private var staleSerial = Body.NO_STEP

    private val progressAnchor = Vector2()
    private val stallTimer = Timer(STALL_DUR)

    private var travel = Direction.RIGHT
    private val bodyBounds = GameRectangle()
    private val blockBounds = GameRectangle()
    private val localBounds = GameRectangle()
    private val probeArea = GameRectangle()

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
        groundProbe = GroundProbe(
            owner = this,
            levelState = services.levelState
        )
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

        state = SurfaceState.SPAWN
        latchedOf = SurfaceState.WALK
        turnSeen = false
        hopLiftPending = false
        wallsIgnored = false
        lastReadSerial = body.stepSerial
        staleSerial = body.stepSerial
        resetProgress()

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

            if (state == SurfaceState.LATCH) updateLatch(delta)

            val stepSerial = body.stepSerial
            if (stepSerial != lastReadSerial && stepSerial != staleSerial) {
                lastReadSerial = stepSerial
                updateSurfaceState(delta)
            }

            syncWorldGravity(sensesOfThisStepStale = true)
        }
    }

    private fun updateLatch(delta: Float) {
        latchTimer.update(delta)
        if (services.gameCamera.rotating) turnSeen = true
        else if (turnSeen || latchTimer.isFinished()) {
            state = latchedOf
            resetProgress()
        }
    }

    private fun updateSurfaceState(delta: Float) {
        val previous = state
        if (previous == SurfaceState.LATCH) return

        val feet = body.isSensing(BodySense.FEET_ON_GROUND)
        if (feet) wallsIgnored = false
        val wall = !wallsIgnored && FacingUtils.isFacingBlock(this)

        hopLiftPending = false
        if (previous == SurfaceState.HOP) hopTimer.update(delta)

        state = when {
            wall -> SurfaceState.CLIMB
            previous == SurfaceState.CLIMB -> SurfaceState.HOP
            feet -> SurfaceState.WALK
            previous == SurfaceState.HOP && !hopTimer.isFinished() -> SurfaceState.HOP
            else -> SurfaceState.FALL
        }
        if (previous == SurfaceState.CLIMB && state == SurfaceState.HOP) {
            hopLiftPending = true
            hopTimer.reset()
        }

        if (previous == SurfaceState.SPAWN && body.direction != gravityDirection) {
            if (holdsSurface()) startLatch() else letGo(sensesOfThisStepStale = true)
            return
        }

        if (feet && targetPlayer.existenceState.liveAfterUpdate) facePlayer()

        when (state) {
            SurfaceState.CLIMB -> lookAheadOnWall(delta)
            SurfaceState.WALK -> if (body.direction != gravityDirection) lookAheadAtEdge(delta)
            SurfaceState.FALL -> if (body.direction != gravityDirection) letGo(sensesOfThisStepStale = true)
            else -> {}
        }

        updateProgress(delta)
    }

    private fun holdsSurface() = state == SurfaceState.WALK || state == SurfaceState.CLIMB

    private fun keepsMasterRules() = body.direction == Direction.UP && gravityDirection == Direction.UP

    private fun syncWorldGravity(sensesOfThisStepStale: Boolean) {
        val worldGravity = services.gravity.direction
        if (worldGravity == lastWorldGravity) return
        lastWorldGravity = worldGravity
        onGravityRequest(
            value = worldGravity,
            sensesOfThisStepStale = sensesOfThisStepStale
        )
    }

    private fun onGravityRequest(value: Direction, sensesOfThisStepStale: Boolean) {
        if (value == gravityDirection) return
        gravityDirection = value
        when (state) {
            SurfaceState.SPAWN -> {}
            SurfaceState.WALK, SurfaceState.CLIMB -> startLatch()
            SurfaceState.LATCH -> {
                latchTimer.reset()
                turnSeen = services.gameCamera.rotating
            }
            SurfaceState.HOP, SurfaceState.FALL ->
                if (body.direction != gravityDirection) letGo(sensesOfThisStepStale)
        }
    }

    private fun startLatch() {
        latchedOf = state
        state = SurfaceState.LATCH
        latchTimer.reset()
        turnSeen = services.gameCamera.rotating
        hopLiftPending = false
    }

    private fun letGo(sensesOfThisStepStale: Boolean) {
        if (gravityDirection == body.direction.getOpposite() && state != SurfaceState.CLIMB)
            facing = facing.opposite()
        turnFrame(
            newDirection = gravityDirection,
            sensesOfThisStepStale = sensesOfThisStepStale
        )
        state = SurfaceState.FALL
    }

    private fun releaseSurface() {
        if (body.direction != gravityDirection) {
            letGo(sensesOfThisStepStale = true)
            return
        }
        facing = facing.opposite()
        state = SurfaceState.FALL
        resetProgress()
    }

    private fun turnFrame(newDirection: Direction, sensesOfThisStepStale: Boolean) {
        body.direction = newDirection
        body.physics.velocity.setZero()
        hopLiftPending = false
        wallsIgnored = true
        if (sensesOfThisStepStale) staleSerial = body.stepSerial
        resetProgress()
    }

    private fun lookAheadOnWall(delta: Float) {
        if (!FacingUtils.isFacingBlock(this)) return

        travel = travelAxis()
        val up = body.direction
        val ppm = ConstVals.PPM.toFloat()
        body.getBounds(bodyBounds)
        val front = bodyBounds.maxToward(travel)
        val back = bodyBounds.minToward(travel)
        val top = bodyBounds.maxToward(up)
        val rise = VEL_Y * ppm * delta
        val nextCenter = top - 0.5f * ppm + rise

        val wallNextFrame = groundProbe.overlapsBlockingSolid(
            setProbeArea(
                travelMin = front + PROBE_INSET * ppm,
                travelMax = front + WALL_PROBE_REACH * ppm,
                upMin = nextCenter + LOOK_AHEAD_MARGIN * ppm - SIDE_SENSOR_BELOW_CENTER * ppm,
                upMax = nextCenter + SIDE_SENSOR_ABOVE_CENTER * ppm
            )
        )
        if (!wallNextFrame) {
            if (targetPlayer.existenceState.liveAfterUpdate && playerBehind()) turnFromWallTop()
            return
        }

        if (keepsMasterRules()) return

        val headArea = setProbeArea(
            travelMin = back + HEAD_PROBE_INSET * ppm,
            travelMax = front - HEAD_PROBE_INSET * ppm,
            upMin = top - PROBE_INSET * ppm,
            upMax = top + rise + LOOK_AHEAD_MARGIN * ppm
        )
        if (groundProbe.overlapsBlockingSolid(headArea)) turnOntoCeiling(headArea)
    }

    private fun turnFromWallTop() {
        facing = facing.opposite()
        body.physics.velocity.setZero()
        state = SurfaceState.FALL
        if (body.direction != gravityDirection) letGo(sensesOfThisStepStale = true)
    }

    private fun turnOntoCeiling(headArea: GameRectangle) {
        val ceilingFrame = body.direction.getOpposite()
        val surface = groundProbe.findGroundSurface(
            area = headArea,
            direction = ceilingFrame
        )
        if (surface == GroundProbe.NO_GROUND) {
            releaseSurface()
            return
        }
        val headInCeilingFrame = GravityFrame.toLocal(
            direction = ceilingFrame,
            world = body.getBounds(bodyBounds),
            out = localBounds
        ).getY()
        translateAwayFromFloor(headInCeilingFrame - surface)
        turnFrame(
            newDirection = ceilingFrame,
            sensesOfThisStepStale = true
        )
        state = SurfaceState.WALK
    }

    private fun lookAheadAtEdge(delta: Float) {
        travel = travelAxis()
        val up = body.direction
        val ppm = ConstVals.PPM.toFloat()

        var edge = Float.NEGATIVE_INFINITY
        var surface = 0f
        for (block in body.getFeetBlocks()) {
            block.body.getBounds(blockBounds)
            val blockEdge = blockBounds.maxToward(travel)
            if (blockEdge > edge) {
                edge = blockEdge
                surface = blockBounds.maxToward(up)
            }
        }
        if (edge == Float.NEGATIVE_INFINITY) return

        val center = body.getCenter()
        val centerAlongTravel = center.x * travel.unitX() + center.y * travel.unitY()
        if (centerAlongTravel + VEL_X * ppm * delta + LOOK_AHEAD_MARGIN * ppm < edge) return

        val roundCorner = setProbeArea(
            travelMin = edge + PROBE_INSET * ppm,
            travelMax = edge + ppm - PROBE_INSET * ppm,
            upMin = surface - 0.5f * ppm + PROBE_INSET * ppm,
            upMax = surface + 0.5f * ppm - PROBE_INSET * ppm
        )
        if (groundProbe.overlapsBlockingSolid(roundCorner)) return

        wrapRoundCorner(
            edge = edge,
            surface = surface
        )
    }

    private fun wrapRoundCorner(edge: Float, surface: Float) {
        val up = body.direction
        val centerAlongTravel = edge + 0.5f * ConstVals.PPM
        body.setCenter(
            x = travel.unitX() * centerAlongTravel + up.unitX() * surface,
            y = travel.unitY() * centerAlongTravel + up.unitY() * surface
        )
        turnFrame(
            newDirection = travel,
            sensesOfThisStepStale = true
        )
        state = SurfaceState.WALK
    }

    private fun updateProgress(delta: Float) {
        if (state == SurfaceState.LATCH || keepsMasterRules()) {
            resetProgress()
            return
        }
        if (body.getCenter().dst(progressAnchor) > STALL_DIST * ConstVals.PPM) {
            resetProgress()
            return
        }
        stallTimer.update(delta)
        if (stallTimer.isFinished()) releaseSurface()
    }

    private fun resetProgress() {
        progressAnchor.set(body.getCenter())
        stallTimer.reset()
    }

    private fun travelAxis(): Direction {
        val along = body.direction.getRotatedClockwise()
        return if (facing == Facing.RIGHT) along else along.getOpposite()
    }

    private fun playerBehind(): Boolean {
        val player = targetPlayer.body.getBounds()
        val bounds = body.getBounds(bodyBounds)
        return player.maxToward(travel) < bounds.minToward(travel)
    }

    // TODO: greedy only, so a player reachable only by a detour counts as unreachable; detours may fit a later item
    private fun facePlayer() {
        val along = body.direction.getRotatedClockwise()
        val player = targetPlayer.body.getBounds()
        val bounds = body.getBounds(bodyBounds)
        when {
            player.maxToward(along) < bounds.minToward(along) -> facing = Facing.LEFT
            player.minToward(along) > bounds.maxToward(along) -> facing = Facing.RIGHT
        }
    }

    private fun setProbeArea(travelMin: Float, travelMax: Float, upMin: Float, upMax: Float): GameRectangle {
        val up = body.direction
        val horizontalMin = if (travel.isHorizontal()) travelMin else upMin
        val horizontalMax = if (travel.isHorizontal()) travelMax else upMax
        val horizontalAxis = if (travel.isHorizontal()) travel else up
        val verticalMin = if (travel.isHorizontal()) upMin else travelMin
        val verticalMax = if (travel.isHorizontal()) upMax else travelMax
        val verticalAxis = if (travel.isHorizontal()) up else travel
        val minX = if (horizontalAxis == Direction.RIGHT) horizontalMin else -horizontalMax
        val maxX = if (horizontalAxis == Direction.RIGHT) horizontalMax else -horizontalMin
        val minY = if (verticalAxis == Direction.UP) verticalMin else -verticalMax
        val maxY = if (verticalAxis == Direction.UP) verticalMax else -verticalMin
        return probeArea.set(
            x = minX,
            y = minY,
            width = maxX - minX,
            height = maxY - minY
        )
    }

    private fun GameRectangle.maxToward(axis: Direction) = when (axis) {
        Direction.UP -> getMaxY()
        Direction.DOWN -> -getY()
        Direction.LEFT -> -getX()
        Direction.RIGHT -> getMaxX()
    }

    private fun GameRectangle.minToward(axis: Direction) = -maxToward(axis.getOpposite())

    private fun Direction.unitX() = when (this) {
        Direction.LEFT -> -1f
        Direction.RIGHT -> 1f
        else -> 0f
    }

    private fun Direction.unitY() = when (this) {
        Direction.UP -> 1f
        Direction.DOWN -> -1f
        else -> 0f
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

        body.preProcess.put(ConstKeys.DIRECTION) { if (!frozen) syncWorldGravity(sensesOfThisStepStale = false) }
        body.preProcess.put(ConstKeys.GRAVITY, STANDARD_GRAVITY)
        body.preProcess.put(ConstKeys.DEFAULT) {
            if (!frozen) when (state) {
                SurfaceState.LATCH -> {
                    body.physics.velocity.setZero()
                    body.physics.gravity.setZero()
                }
                SurfaceState.CLIMB -> {
                    setVelocityAlongFloor(0f)
                    setVelocityAwayFromFloor(VEL_Y * ConstVals.PPM)
                }
                SurfaceState.HOP -> {
                    if (hopLiftPending) translateAwayFromFloor(HOP_LIFT * ConstVals.PPM)
                    setVelocityAlongFloor(VEL_X * ConstVals.PPM * facing.value)
                }
                SurfaceState.SPAWN, SurfaceState.WALK, SurfaceState.FALL ->
                    setVelocityAlongFloor(VEL_X * ConstVals.PPM * facing.value)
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
            sprite.setFlip(facing == Facing.RIGHT, false)
            sprite.hidden = damageBlink

            val position = when {
                inWallPose() -> if (facing == Facing.LEFT) worldSideOfLocalLeft() else worldSideOfLocalLeft().opposite()
                else -> direction.getOpposingPosition()
            }

            val bodyPosition = body.getPositionPoint(position)

            sprite.setPosition(bodyPosition, position)

            sprite.setOriginCenter()
            sprite.rotation = surfaceRotation()
        }
        return component
    }

    private fun inWallPose() =
        state == SurfaceState.CLIMB || (state == SurfaceState.LATCH && latchedOf == SurfaceState.CLIMB)

    private fun surfaceRotation() = direction.rotation + when {
        inWallPose() -> if (facing == Facing.LEFT) -90f else 90f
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
                        state == SurfaceState.LATCH -> "latch"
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
