package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.AnimatorBuilder
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.orderedMapOf
import com.maverick.game.engine.common.extensions.toGdxArray
import com.maverick.game.engine.common.interfaces.IFaceable
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameLine
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.TimeMarkedRunnable
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.IDrawableShapesEntity
import com.maverick.game.engine.pathfinding.PathResult
import com.maverick.game.engine.pathfinding.PathfindingComponent
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.animations.AnimationDef
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.blocks.ShatterableIce
import com.megaman.maverick.game.entities.contracts.AbstractEnemy
import com.megaman.maverick.game.entities.contracts.EnemyDeathEffect
import com.megaman.maverick.game.entities.contracts.IFreezableEntity
import com.megaman.maverick.game.entities.contracts.overlapsGameCamera
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.entities.decorations.SubmarineJoePilot
import com.megaman.maverick.game.entities.decorations.SubmarineJoeWreck
import com.megaman.maverick.game.entities.explosions.SeaMineBlast
import com.megaman.maverick.game.entities.projectiles.SubmarineMissile
import com.megaman.maverick.game.entities.utils.FreezableEntityHandler
import com.megaman.maverick.game.entities.utils.StateLoopHandler
import com.megaman.maverick.game.entities.utils.hardMode
import com.megaman.maverick.game.pathfinding.TwoTileBodyPathStrategy
import com.megaman.maverick.game.players.rootPlayer
import com.megaman.maverick.game.utils.AnimationUtils
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.utils.extensions.getRotatedBounds
import com.megaman.maverick.game.utils.misc.FacingUtils
import com.megaman.maverick.game.world.body.*
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

class SubmarineJoe(services: MegaServices) : AbstractEnemy(services), IAnimatedEntity, IDrawableShapesEntity,
    IFreezableEntity, IFaceable {

    companion object {
        const val TAG = "SubmarineJoe"

        private const val MIN_MOVE_DUR = 1f
        private const val IDLE_DUR = 0.25f
        private const val SHOOT_DUR = 0.7f
        private const val SHOOT_TIME = 0.5f
        private const val CHANGE_FACING_DELAY = 0.5f

        private const val MOVE_SPEED = 3f
        private const val MOVE_LERP_SCALAR = 10f

        private const val MISSILE_SPEED = 10f

        private const val AIM_LINE_LENGTH = 10f

        private const val PATHFINDING_UPDATE_INTERVAL = 0.1f

        private const val STEP_REACHED_DISTANCE = 0.1f
        private const val ARRIVAL_SPEED_SCALAR = 3f

        private const val CRACK_DUR = 0.3f

        private const val PATROL = "patrol"
        private const val PATROL_SPEED = 2f
        private const val PATROL_MIN_SPEED = 0.4f
        private const val PATROL_ACCELERATION = 4f
        private const val PATROL_EASE_SCALAR = 2f
        private const val PATROL_TURN_DISTANCE = 0.1f
        private const val PATROL_TURN_DUR = 0.25f
        private const val PATROL_BLOCK_GAP = 0.5f
        private const val PATROL_ARRIVAL_DISTANCE = 0.5f
        private const val PATROL_POINT_DISTANCE = 1f

        private const val DRIFT_SPEED = 0.5f
        private const val DRIFT_TURN_DISTANCE = 0.05f
        private const val DRIFT_LOOKAHEAD = 1f

        private const val BLOCK_OVERLAP_TOLERANCE = 0.1f

        private const val NOTICE_ANIMATION = "notice"
        private const val NOTICE_DUR = 0.4f
        private const val NOTICE_DUR_HARD = 0.28f
        private const val NOTICE_RANGE = 7f
        private const val NOTICE_HEIGHT = 2.5f
        private const val NOTICE_MARGIN = 2f
        private const val NOTICE_COOLDOWN = 1f

        private const val CHASE_MARGIN = 3f
        private const val GIVE_UP_DUR = 2f
        private const val PLAYER_REACHED_CELLS = 1

        private const val RETURN_FACING_SPEED = 1f

        private val animDefs = orderedMapOf(
            "move" pairTo AnimationDef(2, 1, 0.1f, true),
            "idle" pairTo AnimationDef(2, 1, 0.1f, true),
            "shoot" pairTo AnimationDef(1, 7, 0.1f, false),
            "frozen" pairTo AnimationDef(),
            "crack" pairTo AnimationDef(1, 3, 0.1f, false)
        )
        private val noticeDurations = gdxArrayOf(0.05f, 0.1f, 1f, 1f, 1f, 1f, 1f)
        private val regions = ObjectMap<String, TextureRegion>()
        private val STATE_KEYS = SubmarineJoeState.entries.map { it.name.lowercase() }.toTypedArray()
    }

    private enum class SubmarineJoeState { MOVE, IDLE, SHOOT }

    private enum class SubmarineJoePhase { PATROL, NOTICE, CHASE, RETURN }

    override lateinit var facing: Facing

    private val changeFacingDelay = Timer(CHANGE_FACING_DELAY)

    override var frozen: Boolean
        get() = freezeHandler.isFrozen()
        set(value) {
            freezeHandler.setFrozen(value)
        }

    private val freezeHandler = FreezableEntityHandler(
        this,
        onFrozen = { stateLoopHandler.reset() }
    )

    private var cracked = false
    private val crackTimer = Timer(CRACK_DUR)

    private val aimLine = GameLine()
    private val missileSpawnBounds = GameRectangle().setSize(2f * ConstVals.PPM, 0.5f * ConstVals.PPM)

    private var phase = SubmarineJoePhase.CHASE

    private var hasPatrolArea = false
    private val patrolArea = GameRectangle()
    private val patrolCenters = GameRectangle()
    private val noticeArea = GameRectangle()
    private val chaseArea = GameRectangle()
    private val patrolCullBoundsSupplier: () -> GameRectangle = { mergePatrolBounds(body.getBounds()) }

    private val lastPatrolPoint = Vector2()
    private val patrolTurnTimer = Timer(PATROL_TURN_DUR)
    private var driftDirection = 1
    private var distanceAhead = 0f
    private var driftDistance = 0f
    private var isInsideBlock = false

    private val sightLine = GameLine()
    private val noticeTimer = Timer(NOTICE_DUR)
    private val noticeCooldown = Timer(NOTICE_COOLDOWN)
    private val giveUpTimer = Timer(GIVE_UP_DUR)
    private var pathReachesPlayer = true

    private val stateLoopHandler = object : StateLoopHandler<SubmarineJoeState>(
        SubmarineJoeState.entries.toGdxArray(),
        gdxArrayOf(
            SubmarineJoeState.MOVE pairTo Timer(MIN_MOVE_DUR),
            SubmarineJoeState.IDLE pairTo Timer(IDLE_DUR),
            SubmarineJoeState.SHOOT pairTo Timer(SHOOT_DUR)
                .addRunnable(TimeMarkedRunnable(SHOOT_TIME) { shoot() })
        )
    ) {

        override fun update(delta: Float) {
            super.update(delta)

            val currentState = getCurrentState()

            if (changeFacingDelay.isFinished() && currentState != SubmarineJoeState.SHOOT)
                FacingUtils.setFacingOf(this@SubmarineJoe)

            if (currentState != SubmarineJoeState.MOVE ||
                body.getBounds().overlaps(targetPlayer.body.getBounds())
            ) body.physics.velocity.setZero()
        }

        override fun shouldGoToNextState(state: SubmarineJoeState, timer: Timer?): Boolean {
            if (state == SubmarineJoeState.MOVE) {
                if (!aimLine.overlaps(targetPlayer.body.getBounds())) return false

                val overlapsBlock = MegaGameEntities
                    .getOfType(EntityType.BLOCK)
                    .any {
                        it !is ShatterableIce && (it as IBodyEntity).body.getBounds().overlaps(missileSpawnBounds)
                    }
                if (overlapsBlock) return false
            }

            return super.shouldGoToNextState(state, timer)
        }

        override fun onChangeState(current: SubmarineJoeState, previous: SubmarineJoeState) {
            GameLogger.debug(TAG, "onChangeState(): current=$current, previous=$previous")
            super.onChangeState(current, previous)
        }
    }

    private val currentState: SubmarineJoeState
        get() = stateLoopHandler.getCurrentState()

    private val canMove: Boolean
        get() = !services.gameCamera.rotating && !frozen && !cracked

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.ENEMIES_1.source)
            AnimationUtils.loadRegions(TAG, atlas, animDefs.keys(), regions)
        }
        super.init()
        canDamagePredicates.add { !cracked }
        addComponent(definePathfindingComponent())
        addComponent(defineAnimationsComponent())
        addDebugShapeSupplier { aimLine }
        addDebugShapeSupplier { if (hasPatrolArea) patrolArea else null }
        onDamagedCallbacks.add { damager, _ ->
            val isUnaware = phase == SubmarineJoePhase.PATROL || phase == SubmarineJoePhase.RETURN
            if (isUnaware && damager.rootPlayer != null) startNotice()
        }
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        val patrolObject = spawnProps.get(PATROL, RectangleMapObject::class)
        hasPatrolArea = patrolObject != null
        if (hasPatrolArea)
            spawnProps.put("${ConstKeys.CULL}_${ConstKeys.BOUNDS}_${ConstKeys.SUPPLIER}", patrolCullBoundsSupplier)
        super.onSpawn(spawnProps)

        val center = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getCenter()
        body.setCenter(center)

        phase = SubmarineJoePhase.CHASE
        if (patrolObject != null) spawnOnPatrol(patrolObject)

        stateLoopHandler.reset()

        FacingUtils.setFacingOf(this)
        changeFacingDelay.reset()
        updateAimLine()

        frozen = false

        cracked = false
        crackTimer.reset()
    }

    override fun canBeDamagedBy(damager: IDamagerEntity) = !frozen && !cracked && super.canBeDamagedBy(damager)

    override fun onHealthDepleted() {
        GameLogger.debug(TAG, "onHealthDepleted(): killer=$killer")
        if (killer is SeaMineBlast) {
            cracked = true
            body.physics.velocity.setZero()
            if (overlapsGameCamera()) requestToPlaySound(SoundAsset.ICE_SHARD_2_SOUND, false)
            return
        }

        super.onHealthDepleted()
        explode()
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        frozen = false
    }

    override fun collectDeathEffects(out: ObjectSet<EnemyDeathEffect>) {
        super.collectDeathEffects(out)
        if (!cracked) return
        out.remove(EnemyDeathEffect.DISINTEGRATE)
        // removed before the pilot left, for example by a room change: no defeat, so no drop
        if (!crackTimer.isFinished()) out.remove(EnemyDeathEffect.DROP_ITEM)
    }

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add { delta ->
            if (cracked) {
                crackTimer.update(delta)
                if (crackTimer.isFinished()) abandonSub()
                return@add
            }

            freezeHandler.update(delta)

            if (frozen) {
                body.physics.velocity.setZero()
                return@add
            }

            changeFacingDelay.update(delta)

            updateAimLine()
            missileSpawnBounds.setCenter(getShootPosition())

            noticeCooldown.update(delta)
            when (phase) {
                SubmarineJoePhase.PATROL -> updatePatrol(delta)
                SubmarineJoePhase.NOTICE -> updateNotice(delta)
                SubmarineJoePhase.CHASE -> {
                    stateLoopHandler.update(delta)
                    if (hasPatrolArea) updateGiveUp(delta)
                }
                SubmarineJoePhase.RETURN -> updateReturn()
            }
        }
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(2f * ConstVals.PPM)
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        body.drawingColor = Color.GRAY

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(
            this,
            body,
            BodyFixtureDef.of(FixtureType.BODY, FixtureType.DAMAGER, FixtureType.DAMAGEABLE)
        )
    }

    private fun definePathfindingComponent() = PathfindingComponent(
        strategy = TwoTileBodyPathStrategy(
            from = { body.getCenter() },
            to = { if (phase == SubmarineJoePhase.RETURN) lastPatrolPoint else getChasePoint() },
            view = {
                val view = services.gameCamera.getRotatedBounds()
                if (phase == SubmarineJoePhase.RETURN) mergeBodyBounds(mergePatrolBounds(view)) else view
            }
        ),
        consumer = { path ->
            if (phase == SubmarineJoePhase.CHASE) pathReachesPlayer = endsAtGoal(path)
            if (canMove && followsPath()) followPath(path)
        },
        doUpdate = {
            canMove && when (phase) {
                SubmarineJoePhase.CHASE -> currentState == SubmarineJoeState.MOVE && !isTouchingPlayer()
                SubmarineJoePhase.RETURN -> true
                else -> false
            }
        },
        intervalTimer = Timer(PATHFINDING_UPDATE_INTERVAL)
    )

    private fun followsPath() = phase == SubmarineJoePhase.CHASE || phase == SubmarineJoePhase.RETURN

    private fun isTouchingPlayer() = body.getBounds().overlaps(targetPlayer.body.getBounds())

    private fun getChasePoint(): Vector2 {
        val point = targetPlayer.body.getPositionPoint(Position.BOTTOM_CENTER).add(0f, body.getHeight() / 2f)
        return if (hasPatrolArea) clampInto(point = point, area = chaseArea) else point
    }

    private fun endsAtGoal(path: PathResult): Boolean {
        if (path.size == 0) return false
        val end = path[path.size - 1]
        return abs(end.column - path.goalColumn) <= PLAYER_REACHED_CELLS &&
            abs(end.row - path.goalRow) <= PLAYER_REACHED_CELLS
    }

    private fun followPath(path: PathResult) {
        val trajectory = GameObjectPools.fetch(Vector2::class).setZero()
        for (i in 0 until path.size) {
            val step = path[i]
            trajectory
                .set(step.column + path.stepAnchor, step.row + path.stepAnchor)
                .scl(ConstVals.PPM.toFloat())
                .sub(body.getCenter())
            val distance = trajectory.len()
            if (distance <= STEP_REACHED_DISTANCE * ConstVals.PPM) {
                trajectory.setZero()
                continue
            }

            val maxSpeed = MOVE_SPEED * ConstVals.PPM
            val speed = if (i == path.size - 1) min(maxSpeed, ARRIVAL_SPEED_SCALAR * distance) else maxSpeed
            trajectory.setLength(speed)
            break
        }
        body.physics.velocity.lerp(trajectory, MOVE_LERP_SCALAR * Gdx.graphics.deltaTime)
    }

    override fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(TAG, GameSprite().also { sprite -> sprite.setSize(3f * ConstVals.PPM) })
        .preProcess { _, sprite ->
            sprite.hidden = damageBlink
            sprite.setCenter(body.getCenter())
            sprite.setFlip(isFacing(Facing.RIGHT), false)
        }
        .build()

    private fun defineAnimationsComponent() = AnimationsComponentBuilder(this)
        .key(TAG)
        .animator(
            AnimatorBuilder()
                .setKeySupplier {
                    when {
                        cracked -> "crack"
                        frozen -> "frozen"
                        phase == SubmarineJoePhase.NOTICE -> NOTICE_ANIMATION
                        else -> STATE_KEYS[currentState.ordinal]
                    }
                }
                .applyToAnimations { animations ->
                    AnimationUtils.loadAnimationDefs(animDefs, animations, regions)
                    animations.put(
                        NOTICE_ANIMATION,
                        Animation(
                            region = regions["shoot"],
                            rows = 1,
                            columns = 7,
                            durations = noticeDurations,
                            loop = false
                        )
                    )
                }
                .build()
        )
        .build()

    private fun spawnOnPatrol(patrolObject: RectangleMapObject) {
        patrolArea.set(patrolObject.rectangle)
        setGrown(area = noticeArea, margin = NOTICE_MARGIN)
        setGrown(area = chaseArea, margin = CHASE_MARGIN)

        val center = patrolArea.getCenter()
        patrolCenters
            .setSize(
                max(0f, patrolArea.getWidth() - body.getWidth()),
                max(0f, patrolArea.getHeight() - body.getHeight())
            )
            .setCenter(center)

        lastPatrolPoint.set(clampInto(point = body.getCenter(), area = patrolCenters))
        driftDirection = 1
        noticeCooldown.setToEnd()
        startPatrol()
    }

    private fun startPatrol() {
        phase = SubmarineJoePhase.PATROL
        patrolTurnTimer.setToEnd()
    }

    private fun startNotice() {
        if (phase == SubmarineJoePhase.PATROL) lastPatrolPoint.set(body.getCenter())
        phase = SubmarineJoePhase.NOTICE
        noticeTimer.resetDuration(if (services.gameState.hardMode) NOTICE_DUR_HARD else NOTICE_DUR)
        body.physics.velocity.setZero()
        FacingUtils.setFacingOf(this)
    }

    private fun startChase() {
        phase = SubmarineJoePhase.CHASE
        stateLoopHandler.reset()
        giveUpTimer.reset()
        pathReachesPlayer = true
        forgetPath()
    }

    private fun startReturn() {
        phase = SubmarineJoePhase.RETURN
        body.physics.velocity.setZero()
        forgetPath()
    }

    private fun forgetPath() = getComponent(PathfindingComponent::class)!!.reset()

    private fun updatePatrol(delta: Float) {
        if (canNoticePlayer()) {
            startNotice()
            return
        }

        if (!patrolTurnTimer.isFinished()) {
            body.physics.velocity.setZero()
            patrolTurnTimer.update(delta)
            if (patrolTurnTimer.isFinished()) facing = facing.opposite()
            return
        }

        measureFreeWater()
        if (isInsideBlock) {
            startReturn()
            return
        }

        if (distanceAhead <= PATROL_TURN_DISTANCE * ConstVals.PPM) {
            body.physics.velocity.setZero()
            patrolTurnTimer.reset()
            return
        }

        val speed = min(
            PATROL_SPEED * ConstVals.PPM,
            max(PATROL_MIN_SPEED * ConstVals.PPM, PATROL_EASE_SCALAR * distanceAhead)
        )
        val currentSpeed = max(0f, body.physics.velocity.x * facing.value)
        body.physics.velocity.x =
            min(speed, currentSpeed + PATROL_ACCELERATION * ConstVals.PPM * delta) * facing.value

        if (driftDistance <= DRIFT_TURN_DISTANCE * ConstVals.PPM) {
            driftDirection = -driftDirection
            body.physics.velocity.y = 0f
        } else body.physics.velocity.y =
            min(DRIFT_SPEED * ConstVals.PPM, PATROL_EASE_SCALAR * driftDistance) * driftDirection
    }

    private fun updateNotice(delta: Float) {
        body.physics.velocity.setZero()
        noticeTimer.update(delta)
        if (noticeTimer.isFinished()) startChase()
    }

    private fun updateGiveUp(delta: Float) {
        val canReachPlayer = isPlayerInWaterOf(chaseArea) && (pathReachesPlayer || isTouchingPlayer())
        if (canReachPlayer) {
            giveUpTimer.reset()
            return
        }

        giveUpTimer.update(delta)
        if (giveUpTimer.isFinished() && currentState == SubmarineJoeState.MOVE) {
            noticeCooldown.reset()
            startReturn()
        }
    }

    private fun updateReturn() {
        if (canNoticePlayer()) {
            startNotice()
            return
        }

        val velocityX = body.physics.velocity.x
        if (abs(velocityX) > RETURN_FACING_SPEED * ConstVals.PPM)
            facing = if (velocityX < 0f) Facing.LEFT else Facing.RIGHT

        measureFreeWater()
        if (!isInsideBlock && isBackOnPatrol()) startPatrol()
    }

    private fun isBackOnPatrol(): Boolean {
        val center = body.getCenter()
        if (center.dst(lastPatrolPoint) <= PATROL_POINT_DISTANCE * ConstVals.PPM) return true
        val nearest = clampInto(point = body.getCenter(), area = patrolCenters)
        return center.dst(nearest) <= PATROL_ARRIVAL_DISTANCE * ConstVals.PPM
    }

    private fun measureFreeWater() {
        val bounds = body.getBounds()
        val center = body.getCenter()
        val tolerance = BLOCK_OVERLAP_TOLERANCE * ConstVals.PPM
        val lookahead = DRIFT_LOOKAHEAD * ConstVals.PPM
        val facingRight = isFacing(Facing.RIGHT)
        val minX = bounds.getX() + tolerance
        val maxX = bounds.getMaxX() - tolerance
        val minY = bounds.getY() + tolerance
        val maxY = bounds.getMaxY() - tolerance

        isInsideBlock = false
        distanceAhead = if (facingRight) patrolCenters.getMaxX() - center.x else center.x - patrolCenters.getX()
        driftDistance = if (driftDirection > 0) patrolCenters.getMaxY() - center.y else center.y - patrolCenters.getY()

        for (entity in MegaGameEntities.getOfType(EntityType.BLOCK)) {
            val blockBody = (entity as IBodyEntity).body
            if (!blockBody.physics.collisionOn) continue

            val block = blockBody.getBounds()
            if (block.getY() < maxY && block.getMaxY() > minY) {
                if (block.getX() < maxX && block.getMaxX() > minX) {
                    isInsideBlock = true
                    return
                }

                val gap = if (facingRight) block.getX() - bounds.getMaxX() else bounds.getX() - block.getMaxX()
                if (gap >= -tolerance) distanceAhead = min(distanceAhead, gap - PATROL_BLOCK_GAP * ConstVals.PPM)
                continue
            }

            val driftMinX = if (facingRight) minX else minX - lookahead
            val driftMaxX = if (facingRight) maxX + lookahead else maxX
            if (block.getX() >= driftMaxX || block.getMaxX() <= driftMinX) continue

            val gap = if (driftDirection > 0) block.getY() - bounds.getMaxY() else bounds.getY() - block.getMaxY()
            if (gap >= -tolerance) driftDistance = min(driftDistance, gap)
        }
    }

    private fun canNoticePlayer(): Boolean {
        if (!noticeCooldown.isFinished() || !overlapsGameCamera() || !isPlayerInWaterOf(noticeArea)) return false

        val center = body.getCenter()
        val playerCenter = targetPlayer.body.getCenter()
        val distance = (playerCenter.x - center.x) * facing.value
        if (distance <= 0f || distance > NOTICE_RANGE * ConstVals.PPM) return false
        if (abs(playerCenter.y - center.y) > NOTICE_HEIGHT * ConstVals.PPM) return false

        sightLine.setLocalPoints(center, playerCenter)
        return MegaGameEntities.getOfType(EntityType.BLOCK).none {
            val blockBody = (it as IBodyEntity).body
            blockBody.physics.collisionOn && sightLine.overlaps(blockBody.getBounds())
        }
    }

    private fun isPlayerInWaterOf(area: GameRectangle): Boolean {
        val playerBody = targetPlayer.body
        return playerBody.isSensing(BodySense.IN_WATER) && area.contains(playerBody.getCenter())
    }

    private fun setGrown(area: GameRectangle, margin: Float) {
        val growth = margin * ConstVals.PPM
        area.set(
            patrolArea.getX() - growth,
            patrolArea.getY() - growth,
            patrolArea.getWidth() + 2f * growth,
            patrolArea.getHeight() + 2f * growth
        )
    }

    private fun clampInto(point: Vector2, area: GameRectangle) = point.set(
        MathUtils.clamp(point.x, area.getX(), area.getMaxX()),
        MathUtils.clamp(point.y, area.getY(), area.getMaxY())
    )

    private fun mergePatrolBounds(bounds: GameRectangle) = bounds
        .merge(patrolArea.getX(), patrolArea.getY())
        .merge(patrolArea.getMaxX(), patrolArea.getMaxY())

    private fun mergeBodyBounds(bounds: GameRectangle): GameRectangle {
        val bodyBounds = body.getBounds()
        return bounds
            .merge(bodyBounds.getX(), bodyBounds.getY())
            .merge(bodyBounds.getMaxX(), bodyBounds.getMaxY())
    }

    private fun abandonSub() {
        val facingRight = isFacing(Facing.RIGHT)

        val wreck = MegaEntityFactory.fetch(SubmarineJoeWreck::class)!!
        wreck.spawn(props(ConstKeys.POSITION pairTo body.getCenter(), ConstKeys.FLIP pairTo facingRight))

        val pilot = MegaEntityFactory.fetch(SubmarineJoePilot::class)!!
        pilot.spawn(props(ConstKeys.POSITION pairTo body.getCenter(), ConstKeys.FLIP pairTo facingRight))

        super.onHealthDepleted()
    }

    private fun shoot() {
        val position = getShootPosition()

        val impulse = GameObjectPools.fetch(Vector2::class)
            .set(MISSILE_SPEED * ConstVals.PPM * facing.value, 0f)

        val missile = MegaEntityFactory.fetch(SubmarineMissile::class)!!
        missile.spawn(
            props(
                ConstKeys.OWNER pairTo this,
                ConstKeys.IMPULSE pairTo impulse,
                ConstKeys.POSITION pairTo position,
            )
        )

        requestToPlaySound(SoundAsset.BURST_SOUND, false)
    }

    private fun getShootPosition() = body.getPositionPoint(Position.BOTTOM_CENTER)
        .add(0.5f * ConstVals.PPM * facing.value, 0.25f * ConstVals.PPM)

    private fun updateAimLine() {
        val point1 = getShootPosition()
        val point2 = getShootPosition().add(AIM_LINE_LENGTH * ConstVals.PPM * facing.value, 0f)
        aimLine.setLocalPoints(point1, point2)
    }
}
