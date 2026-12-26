package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.animations.IAnimation
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.enums.ProcessState
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.orderedMapOf
import com.maverick.game.engine.common.interfaces.IFaceable
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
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
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.entities.contracts.AbstractEnemy
import com.megaman.maverick.game.entities.contracts.overlapsGameCamera
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.entities.decorations.DustPuff
import com.megaman.maverick.game.entities.decorations.KibboBike
import com.megaman.maverick.game.entities.explosions.KibboRiderExplosion
import com.megaman.maverick.game.entities.projectiles.BikerGravel
import com.megaman.maverick.game.entities.state.mapObjectId
import com.megaman.maverick.game.entities.utils.GroundProbe
import com.megaman.maverick.game.entities.utils.JumpPlan
import com.megaman.maverick.game.entities.utils.JumpPlanner
import com.megaman.maverick.game.entities.utils.delayNextPossibleSpawn
import com.megaman.maverick.game.entities.utils.isNextPossibleSpawnDelayed
import com.megaman.maverick.game.utils.AnimationUtils
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.getPositionPoint
import com.megaman.maverick.game.utils.misc.FacingUtils
import com.megaman.maverick.game.world.body.*
import kotlin.math.abs

private enum class BikerKibboState { REV, CHARGE, RIDE, SKID_TURN }

private enum class BikerKibboLedgeAction { JUMP_FORWARD, TURN_AND_JUMP, DROP }

class BikerKibbo(services: MegaServices) : AbstractEnemy(services), IAnimatedEntity, IFaceable {

    companion object {
        const val TAG = "BikerKibbo"

        private const val GRAVITY = 56.25f
        private const val GROUND_GRAVITY = 0.15f
        private val STANDARD_GRAVITY = StandardGravity(
            ground = GROUND_GRAVITY,
            air = GRAVITY
        )

        private const val X_VEL = 8f
        private const val X_IMPULSE = 10f

        private const val JUMP_IMPULSE = 20f

        private const val REV_DUR = 0.6f

        private const val CHARGE_VEL = 12f
        private const val CHARGE_DISTANCE = 2.5f

        private const val TURN_FRAME_DUR = 0.1f
        private const val TURN_FRAMES = 3
        private const val TURN_DUR = TURN_FRAME_DUR * TURN_FRAMES
        private const val PLAYER_BEHIND_TURN_DISTANCE = 3f

        private const val LEDGE_PLAYER_DISTANCE = 3f
        private const val MAX_SAFE_DROP = 6f
        private const val MAX_JUMP_FLIGHT_TIME = 2f
        private const val PROBE_TOLERANCE = 0.01f

        private const val FEET_WIDTH = 0.5f

        private val GRAVEL_IMPULSES = gdxArrayOf(Vector2(3f, 10f), Vector2(5f, 9f), Vector2(7f, 8f))
        private const val GRAVEL_IMPULSE_SPREAD = 0.5f
        private const val GRAVEL_SPAWN_OFFSET_X = 0.75f
        private const val GRAVEL_SPAWN_OFFSET_Y = 0.5f

        private const val SPRITE_SIZE = 4f
        private const val FLAME_SPRITE_SIZE = 1f
        private const val FLAME_OFFSET_X = 54f / ConstVals.PPM
        private const val FLAME_OFFSET_Y = 34f / ConstVals.PPM
        private const val FLAME_DAMAGER_SIZE = 0.75f

        private const val DUST_PUFF_DELAY = 0.1f
        private val DUST_PUFF_OFFSETS = gdxArrayOf(-0.75f, 1.25f)

        private val animDefs = orderedMapOf(
            "jump" pairTo AnimationDef(2, 1, 0.1f, true),
            "ride" pairTo AnimationDef(
                rows = 2,
                cols = 1,
                duration = 0.1f,
                loop = true
            ),
            "rev" pairTo AnimationDef(
                rows = 2,
                cols = 1,
                duration = 0.1f,
                loop = true
            ),
            "turn" pairTo AnimationDef(
                rows = TURN_FRAMES,
                cols = 1,
                duration = TURN_FRAME_DUR,
                loop = false
            ),
            "backfire" pairTo AnimationDef(
                rows = 2,
                cols = 1,
                duration = 0.1f,
                loop = true
            )
        )
        private val regions = ObjectMap<String, TextureRegion>()

        private const val NEXT_POSSIBLE_SPAWN_DELAY = 1f
    }

    override lateinit var facing: Facing

    private var state = BikerKibboState.REV

    private val dustPuffDelay = Timer(DUST_PUFF_DELAY)
    private var dustPuffIndex = 0

    private val revTimer = Timer(REV_DUR)
    private val turnTimer = Timer(TURN_DUR)
    private var turnStartVelocityX = 0f
    private var chargeStartX = 0f
    private var playerSeenAheadSinceTurn = false
    private var isDroppingOffLedge = false
    private var dropLedgeX = 0f

    private lateinit var groundProbe: GroundProbe
    private lateinit var jumpPlanner: JumpPlanner
    private val jumpPlan = JumpPlan()
    private val jumpCandidates = gdxArrayOf(Vector2())
    private val probeArea = GameRectangle()
    private val feetOnLanding: (GameRectangle) -> Boolean = { landing -> hasGroundUnderFeet(landing) }

    private val animations = ObjectMap<String, IAnimation>()

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.ENEMIES_1.source)
            animDefs.keys().forEach { key -> regions.put(key, atlas.findRegion("$TAG/$key")) }
        }
        super.init()
        addComponent(defineAnimationsComponent())
        groundProbe = GroundProbe(
            owner = this,
            levelState = services.levelState
        )
        jumpPlanner = JumpPlanner(
            owner = this,
            probe = groundProbe,
            gravity = GRAVITY,
            maxSpeedForward = Float.POSITIVE_INFINITY,
            maxSpeedUp = Float.POSITIVE_INFINITY,
            maxFlightTime = MAX_JUMP_FLIGHT_TIME,
            fixedStep = { services.settings.performance.fixedStep }
        )
    }

    override fun canSpawn(spawnProps: Properties): Boolean {
        if (!super.canSpawn(spawnProps)) return false

        val id = spawnProps.get(ConstKeys.ID, Int::class)!!

        val canSpawn = !isNextPossibleSpawnDelayed(
            services = services,
            tag = TAG,
            mapObjectId = id
        ) && !hasLiveBike(id)
        GameLogger.debug(TAG, "canSpawn(): canSpawn=$canSpawn")

        return canSpawn
    }

    private fun hasLiveBike(id: Int): Boolean {
        val entities = MegaGameEntities.getOfId(id).orderedItems()
        for (i in 0 until entities.size) if (entities[i] is KibboBike) return true
        return false
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        val spawn = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getPositionPoint(Position.BOTTOM_CENTER)
        body.setBottomCenterToPoint(spawn)

        facing = if (targetPlayer.body.getX() < body.getX()) Facing.LEFT else Facing.RIGHT

        dustPuffDelay.reset()
        dustPuffIndex = 0
        turnStartVelocityX = 0f
        chargeStartX = 0f
        playerSeenAheadSinceTurn = false
        isDroppingOffLedge = false
        dropLedgeX = 0f

        startRev()
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        delayNextPossibleSpawn(
            services = services,
            tag = TAG,
            mapObjectId = mapObjectId!!,
            delay = NEXT_POSSIBLE_SPAWN_DELAY
        )
    }

    override fun onHealthDepleted() {
        if (overlapsGameCamera()) breakApart()
        super.onHealthDepleted()
    }

    private fun breakApart() {
        GameLogger.debug(TAG, "breakApart(): state=$state")
        services.audio.playSound(
            key = SoundAsset.EXPLOSION_2_SOUND,
            loop = false
        )
        val position = body.getPositionPoint(Position.BOTTOM_CENTER)
        MegaEntityFactory.fetch(KibboRiderExplosion::class)!!.spawn(
            props(ConstKeys.POSITION pairTo position, ConstKeys.FACING pairTo facing)
        )
        MegaEntityFactory.fetch(KibboBike::class)!!.spawn(
            props(
                ConstKeys.ID pairTo mapObjectId!!,
                ConstKeys.POSITION pairTo position,
                ConstKeys.FACING pairTo facing,
                ConstKeys.VELOCITY pairTo body.physics.velocity.x
            )
        )
    }

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add { delta ->
            if (state != BikerKibboState.SKID_TURN && playerOffsetAhead() > 0f) playerSeenAheadSinceTurn = true

            when (state) {
                BikerKibboState.REV -> {
                    body.physics.velocity.x = 0f
                    revTimer.update(delta)
                    if (revTimer.isFinished()) startCharge()
                }
                BikerKibboState.CHARGE -> {
                    body.physics.velocity.x = CHARGE_VEL * ConstVals.PPM * facing.value
                    if (abs(body.getCenter().x - chargeStartX) >= CHARGE_DISTANCE * ConstVals.PPM ||
                        FacingUtils.isFacingBlock(this)
                    ) startRide()
                }
                BikerKibboState.RIDE -> {
                    val onGround = body.isSensing(BodySense.FEET_ON_GROUND)
                    if (onGround && abs(body.physics.velocity.x) < X_VEL * ConstVals.PPM)
                        body.physics.velocity.x += X_IMPULSE * ConstVals.PPM * facing.value * delta
                    if (onGround && (FacingUtils.isFacingBlock(this) || isPlayerFarBehind())) startSkidTurn()
                }
                BikerKibboState.SKID_TURN -> {
                    turnTimer.update(delta)
                    body.physics.velocity.x = turnStartVelocityX * (1f - turnTimer.getRatio())
                    if (turnTimer.isFinished()) endSkidTurn()
                }
            }

            if (isDroppingOffLedge) updateDrop()

            if (canJump() &&
                body.isSensing(BodySense.FEET_ON_GROUND) &&
                targetPlayer.body.getMaxX() >= body.getX() &&
                targetPlayer.body.getX() <= body.getMaxX() &&
                targetPlayer.body.getY() > body.getY()
            ) jump()

            dustPuffDelay.update(delta)
            if (dustPuffDelay.isFinished() && body.isSensing(BodySense.FEET_ON_GROUND)) {
                spawnDustPuff(dustPuffIndex)
                dustPuffIndex++
                dustPuffDelay.reset()
            }
        }
    }

    private fun playerOffsetAhead() = (targetPlayer.body.getCenter().x - body.getCenter().x) * facing.value

    private fun isPlayerFarBehind() =
        playerSeenAheadSinceTurn && -playerOffsetAhead() > PLAYER_BEHIND_TURN_DISTANCE * ConstVals.PPM

    private fun canJump() = state == BikerKibboState.RIDE || state == BikerKibboState.CHARGE

    private fun onFeetLeftBlock(block: Block) {
        if (body.hasAnyFeetBlock() || body.physics.velocity.y > 0f) return
        val isSkidTurning = state == BikerKibboState.SKID_TURN
        if (!isSkidTurning && !canJump()) return
        val ledgeX = if (isFacing(Facing.LEFT)) block.body.getX() else block.body.getMaxX()
        val wanted = if (isSkidTurning) BikerKibboLedgeAction.TURN_AND_JUMP else wantedLedgeAction(ledgeX)
        val action = chooseSafeLedgeAction(
            wanted = wanted,
            ledgeX = ledgeX
        )
        GameLogger.debug(TAG, "onFeetLeftBlock(): ledgeX=$ledgeX, wanted=$wanted, action=$action")
        when (action) {
            BikerKibboLedgeAction.JUMP_FORWARD -> jump()
            BikerKibboLedgeAction.TURN_AND_JUMP -> turnAndJump()
            BikerKibboLedgeAction.DROP -> startDrop(ledgeX)
        }
    }

    private fun wantedLedgeAction(ledgeX: Float): BikerKibboLedgeAction {
        val ahead = (targetPlayer.body.getCenter().x - ledgeX) * facing.value
        return if (ahead < -LEDGE_PLAYER_DISTANCE * ConstVals.PPM && playerSeenAheadSinceTurn)
            BikerKibboLedgeAction.TURN_AND_JUMP
        else BikerKibboLedgeAction.JUMP_FORWARD
    }

    private fun chooseSafeLedgeAction(wanted: BikerKibboLedgeAction, ledgeX: Float): BikerKibboLedgeAction {
        val isWantedSafe = isLedgeActionSafe(
            action = wanted,
            ledgeX = ledgeX
        )
        if (isWantedSafe) return wanted
        if (wanted != BikerKibboLedgeAction.DROP && isDropSafe(ledgeX)) return BikerKibboLedgeAction.DROP
        val otherJump = when (wanted) {
            BikerKibboLedgeAction.TURN_AND_JUMP -> BikerKibboLedgeAction.JUMP_FORWARD
            else -> BikerKibboLedgeAction.TURN_AND_JUMP
        }
        val isOtherJumpSafe = isLedgeActionSafe(
            action = otherJump,
            ledgeX = ledgeX
        )
        if (isOtherJumpSafe) return otherJump
        return BikerKibboLedgeAction.JUMP_FORWARD
    }

    private fun isLedgeActionSafe(action: BikerKibboLedgeAction, ledgeX: Float) = when (action) {
        BikerKibboLedgeAction.JUMP_FORWARD -> isJumpSafe(
            jumpFacing = facing,
            speedX = abs(body.physics.velocity.x)
        )
        BikerKibboLedgeAction.TURN_AND_JUMP -> isJumpSafe(
            jumpFacing = facing.opposite(),
            speedX = X_VEL * ConstVals.PPM
        )
        BikerKibboLedgeAction.DROP -> isDropSafe(ledgeX)
    }

    private fun isJumpSafe(jumpFacing: Facing, speedX: Float): Boolean {
        jumpCandidates[0].set(speedX / ConstVals.PPM, JUMP_IMPULSE)
        return jumpPlanner.plan(
            facing = jumpFacing,
            direction = Direction.UP,
            candidates = jumpCandidates,
            goal = feetOnLanding,
            out = jumpPlan
        )
    }

    private fun isDropSafe(ledgeX: Float): Boolean {
        val tolerance = PROBE_TOLERANCE * ConstVals.PPM
        val maxDrop = MAX_SAFE_DROP * ConstVals.PPM
        val width = body.getWidth()
        val foot = body.getY()
        val x = if (isFacing(Facing.LEFT)) ledgeX - width - tolerance else ledgeX + tolerance
        val feetX = x + (width - FEET_WIDTH * ConstVals.PPM) / 2f
        probeArea.set(
            x = feetX,
            y = foot - maxDrop,
            width = FEET_WIDTH * ConstVals.PPM,
            height = maxDrop
        )
        val surface = groundProbe.findGroundSurface(
            area = probeArea,
            direction = Direction.UP
        )
        if (surface == GroundProbe.NO_GROUND) return false
        probeArea.set(
            x = x,
            y = surface + tolerance,
            width = width,
            height = foot - surface
        )
        return !groundProbe.overlapsDeath(probeArea)
    }

    private fun hasGroundUnderFeet(landing: GameRectangle): Boolean {
        val tolerance = PROBE_TOLERANCE * ConstVals.PPM
        val feetWidth = FEET_WIDTH * ConstVals.PPM
        val feetX = landing.getX() + (landing.getWidth() - feetWidth) / 2f
        probeArea.set(
            x = feetX,
            y = landing.getY() - tolerance,
            width = feetWidth,
            height = 2f * tolerance
        )
        val surface = groundProbe.findGroundSurface(
            area = probeArea,
            direction = Direction.UP
        )
        return surface != GroundProbe.NO_GROUND
    }

    private fun turnAndJump() {
        GameLogger.debug(TAG, "turnAndJump()")
        swapFacing()
        playerSeenAheadSinceTurn = false
        startRide()
        jump()
    }

    private fun startDrop(ledgeX: Float) {
        GameLogger.debug(TAG, "startDrop(): ledgeX=$ledgeX")
        isDroppingOffLedge = true
        dropLedgeX = ledgeX
    }

    private fun updateDrop() {
        val clearedLedge = if (isFacing(Facing.LEFT)) body.getMaxX() <= dropLedgeX else body.getX() >= dropLedgeX
        if (clearedLedge) body.physics.velocity.x = 0f
        if (!body.isSensing(BodySense.FEET_ON_GROUND)) return
        GameLogger.debug(TAG, "updateDrop(): landed")
        isDroppingOffLedge = false
        if (!canJump()) return
        if (playerOffsetAhead() < 0f) startSkidTurn() else startRev()
    }

    private fun startRev() {
        GameLogger.debug(TAG, "startRev()")
        state = BikerKibboState.REV
        revTimer.reset()
        body.physics.velocity.x = 0f
        requestToPlaySound(SoundAsset.REV_SOUND, false)
    }

    private fun startCharge() {
        GameLogger.debug(TAG, "startCharge()")
        state = BikerKibboState.CHARGE
        chargeStartX = body.getCenter().x
    }

    private fun startRide() {
        GameLogger.debug(TAG, "startRide()")
        state = BikerKibboState.RIDE
        body.physics.velocity.x = X_VEL * ConstVals.PPM * facing.value
    }

    private fun startSkidTurn() {
        GameLogger.debug(TAG, "startSkidTurn()")
        state = BikerKibboState.SKID_TURN
        turnTimer.reset()
        turnStartVelocityX = body.physics.velocity.x
        throwGravel()
    }

    private fun endSkidTurn() {
        GameLogger.debug(TAG, "endSkidTurn()")
        swapFacing()
        playerSeenAheadSinceTurn = false
        startRev()
    }

    private fun throwGravel() {
        val origin = body.getPositionPoint(Position.BOTTOM_CENTER)
            .add(GRAVEL_SPAWN_OFFSET_X * ConstVals.PPM * facing.value, GRAVEL_SPAWN_OFFSET_Y * ConstVals.PPM)
        for (index in 0 until GRAVEL_IMPULSES.size) {
            val base = GRAVEL_IMPULSES[index]
            val spreadX = services.random.nextFloat(
                min = -GRAVEL_IMPULSE_SPREAD,
                max = GRAVEL_IMPULSE_SPREAD
            )
            val spreadY = services.random.nextFloat(
                min = -GRAVEL_IMPULSE_SPREAD,
                max = GRAVEL_IMPULSE_SPREAD
            )
            val impulse = GameObjectPools.fetch(Vector2::class)
                .set((base.x + spreadX) * facing.value, base.y + spreadY)
                .scl(ConstVals.PPM.toFloat())
            MegaEntityFactory.fetch(BikerGravel::class)!!.spawn(
                props(ConstKeys.OWNER pairTo this, ConstKeys.POSITION pairTo origin, ConstKeys.IMPULSE pairTo impulse)
            )
        }
    }

    private fun jump() {
        GameLogger.debug(TAG, "jump()")
        body.physics.velocity.y = JUMP_IMPULSE * ConstVals.PPM
        requestToPlaySound(SoundAsset.REV_SOUND, false)
    }

    private fun spawnDustPuff(index: Int) {
        GameLogger.debug(TAG, "spawnDustPuff(): index=$index")

        val offset = DUST_PUFF_OFFSETS[index % DUST_PUFF_OFFSETS.size]

        val position = body.getPositionPoint(Position.BOTTOM_CENTER)
            .add(facing.value * offset * ConstVals.PPM, 0f)

        val puff = MegaEntityFactory.fetch(DustPuff::class)!!
        puff.spawn(props(ConstKeys.OWNER pairTo this, ConstKeys.POSITION pairTo position))
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.DYNAMIC)
        body.setSize(2f * ConstVals.PPM, 1.5f * ConstVals.PPM)
        body.physics.applyFrictionX = false
        body.drawingColor = Color.GRAY

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        val leftFixture = Fixture(body, FixtureType.SIDE, GameRectangle().setSize(0.1f * ConstVals.PPM))
        leftFixture.putProperty(ConstKeys.SIDE, ConstKeys.LEFT)
        leftFixture.offsetFromBodyAttachment.x = -body.getWidth() / 2f
        body.addFixture(leftFixture)
        leftFixture.drawingColor = Color.YELLOW
        debugShapes.add { leftFixture }

        val rightFixture = Fixture(body, FixtureType.SIDE, GameRectangle().setSize(0.1f * ConstVals.PPM))
        rightFixture.putProperty(ConstKeys.SIDE, ConstKeys.RIGHT)
        rightFixture.offsetFromBodyAttachment.x = body.getWidth() / 2f
        body.addFixture(rightFixture)
        rightFixture.drawingColor = Color.YELLOW
        debugShapes.add { rightFixture }

        val feetFixture = Fixture(
            body = body,
            type = FixtureType.FEET,
            rawShape = GameRectangle().setSize(
                width = FEET_WIDTH * ConstVals.PPM,
                height = 0.1f * ConstVals.PPM
            )
        )
        feetFixture.offsetFromBodyAttachment.y = -body.getHeight() / 2f
        feetFixture.setReceiver(
            key = Receivers.HIT_BY_BLOCK,
            state = ProcessState.END
        ) { block, _ -> onFeetLeftBlock(block) }
        body.addFixture(feetFixture)
        feetFixture.drawingColor = Color.GREEN
        debugShapes.add { feetFixture }

        val flameSize = FLAME_SPRITE_SIZE * ConstVals.PPM
        val flameDamager = Fixture(
            body = body,
            type = FixtureType.DAMAGER,
            rawShape = GameRectangle().setSize(FLAME_DAMAGER_SIZE * ConstVals.PPM)
        )
        flameDamager.offsetFromBodyAttachment.y = FLAME_OFFSET_Y * ConstVals.PPM + flameSize / 2f - body.getHeight() / 2f
        body.addFixture(flameDamager)
        flameDamager.drawingColor = Color.ORANGE
        debugShapes.add { if (flameDamager.isActive()) flameDamager else null }

        body.preProcess.put(ConstKeys.GRAVITY, STANDARD_GRAVITY)
        body.preProcess.put(ConstKeys.DEFAULT) {
            flameDamager.offsetFromBodyAttachment.x = -facing.value * (FLAME_OFFSET_X * ConstVals.PPM + flameSize / 2f)
            flameDamager.setActive(state == BikerKibboState.REV)
        }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(
            this,
            body,
            BodyFixtureDef.of(FixtureType.BODY, FixtureType.DAMAGER, FixtureType.DAMAGEABLE)
        )
    }

    override fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(
            key = TAG,
            sprite = GameSprite().also { sprite -> sprite.setSize(SPRITE_SIZE * ConstVals.PPM) }
        )
        .preProcess { _, sprite ->
            sprite.hidden = damageBlink
            sprite.setFlip(isFacing(Facing.RIGHT), false)
            val position = Position.BOTTOM_CENTER
            sprite.setPosition(body.getPositionPoint(position), position)
        }
        .sprite(
            key = "backfire",
            sprite = GameSprite(
                DrawingPriority(
                    section = DrawingSection.PLAYGROUND,
                    value = 1
                )
            ).also { sprite -> sprite.setSize(FLAME_SPRITE_SIZE * ConstVals.PPM) }
        )
        .preProcess { _, sprite ->
            sprite.hidden = state != BikerKibboState.REV
            sprite.setFlip(isFacing(Facing.RIGHT), false)
            val bottomCenter = body.getPositionPoint(Position.BOTTOM_CENTER)
            val x = when {
                isFacing(Facing.LEFT) -> bottomCenter.x + FLAME_OFFSET_X * ConstVals.PPM
                else -> bottomCenter.x - FLAME_OFFSET_X * ConstVals.PPM - FLAME_SPRITE_SIZE * ConstVals.PPM
            }
            sprite.setPosition(x, bottomCenter.y + FLAME_OFFSET_Y * ConstVals.PPM)
        }
        .build()

    private fun bodyKey() = when (state) {
        BikerKibboState.SKID_TURN -> "turn"
        BikerKibboState.REV -> "rev"
        else -> if (body.isSensing(BodySense.FEET_ON_GROUND)) "ride" else "jump"
    }

    private fun defineAnimationsComponent(): AnimationsComponent {
        AnimationUtils.loadAnimationDefs(
            animDefs = animDefs,
            animations = animations,
            regions = regions
        )
        return AnimationsComponentBuilder(this)
            .key(TAG)
            .animator(
                Animator(
                    keySupplier = { bodyKey() },
                    animations = animations
                )
            )
            .key("backfire")
            .animator(
                Animator(
                    keySupplier = { if (state == BikerKibboState.REV) "backfire" else null },
                    animations = animations
                )
            )
            .build()
    }
}
