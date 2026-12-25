package com.megaman.maverick.game.entities.bosses

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Interpolation
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.animations.IAnimation
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.interfaces.IFaceable
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.damage.IDamageableEntity
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setPosition
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.events.Event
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
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.bosses.mechasanta.HarnessTuning
import com.megaman.maverick.game.entities.bosses.mechasanta.LobTuning
import com.megaman.maverick.game.entities.bosses.mechasanta.MechaSantaMove
import com.megaman.maverick.game.entities.bosses.mechasanta.MechaSantaMovePool
import com.megaman.maverick.game.entities.bosses.mechasanta.MechaSantaOffsets
import com.megaman.maverick.game.entities.bosses.mechasanta.PresentDrops
import com.megaman.maverick.game.entities.bosses.mechasanta.RocketTuning
import com.megaman.maverick.game.entities.bosses.mechasanta.SwoopPath
import com.megaman.maverick.game.entities.contracts.AbstractBoss
import com.megaman.maverick.game.entities.contracts.IOwnable
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.entities.decorations.WarningSign
import com.megaman.maverick.game.entities.explosions.Explosion
import com.megaman.maverick.game.entities.hazards.MechaReindeer
import com.megaman.maverick.game.entities.hazards.MechaReindeer.ReindeerPose
import com.megaman.maverick.game.entities.projectiles.ChristmasPresent
import com.megaman.maverick.game.entities.projectiles.PresentKind
import com.megaman.maverick.game.entities.projectiles.ReindeerNoseShot
import com.megaman.maverick.game.entities.state.BossPhase
import com.megaman.maverick.game.entities.utils.hardMode
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.BodyFixtureDef
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getCenter
import com.megaman.maverick.game.world.body.getPositionPoint
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round
import com.badlogic.gdx.utils.FloatArray as GdxFloatArray

/**
 * A sled boss that moves by position, not by velocity. Phase 1: a team of two reindeer pulls the sled, and the sled
 * turns only out of view. Phase 2: the harness is broken, and the sled flies on its rockets.
 */
class MechaSanta(services: MegaServices) : AbstractBoss(services, dmgDuration = DAMAGE_DUR), IAnimatedEntity, IFaceable {

    companion object {
        const val TAG = "MechaSanta"
        const val PHASE_2_HEALTH = ConstVals.MAX_HEALTH / 2

        private const val FLOOR_KEY = "floor"
        private const val DAMAGE_DUR = 1f

        private const val BODY_WIDTH = 3f
        private const val BODY_HEIGHT = 2.4f
        private const val DAMAGER_WIDTH = 2.75f
        private const val DAMAGER_HEIGHT = 1.9f
        private const val SLED_WIDTH = 4f
        private const val SLED_HEIGHT = 2f
        private const val SANTA_SIZE = 3f

        private const val HOVER_FROM_WALL = 2.25f
        private const val HOVER_HEIGHT = 2.2f
        private const val BOB_HEIGHT = 0.15f
        private const val BOB_SPEED = 3f
        private const val EXIT_MARGIN = 3.7f
        private const val ENTRY_MARGIN_TEAM = 7.1f

        private const val PASS_HEIGHT = 8f
        private const val PASS_SPEED = 9f
        private const val RETURN_HEIGHT = 5.5f
        private const val RETURN_DUR = 1.1f
        private const val GLIDE_DUR = 0.7f
        private const val LAUGH_DUR = 1f
        private const val OFFSCREEN_DUR = 0.3f

        private const val RUN_HEIGHT = 7f
        private const val RUN_SLOTS = 3
        private const val RUN_JITTER = 1f

        private const val THROW_FRAME_DUR = 0.15f
        private const val THROW_WINDUP_DUR = 2 * THROW_FRAME_DUR
        private const val THROW_HOLD_DUR = 0.15f
        private const val AFTER_VOLLEY_DUR = 0.4f
        private const val LAND_FROM_WALL = 0.5f
        private const val PRESENT_HALF = 0.45f

        private const val LEAVE_SPEED = 12f
        private const val LEAVE_CLIMB = 8f
        private const val CHARGE_PULL_BACK = 0.3f
        private const val SIGN_FROM_WALL = 1.25f
        private const val SIGN_LOW = 1f
        private const val SIGN_HIGH = 4.5f

        private const val STAMPEDE_HEIGHT = 2.8f
        private const val STAMPEDE_DELAY = 0.4f
        private const val STAMPEDE_REAR_FROM_WALL = 1f
        private const val STAMPEDE_REAR_ENTER_DUR = 0.25f
        private const val STAMPEDE_REAR_ENTER_FROM = 1.5f
        private const val STAMPEDE_RISE_SPEED = 2f

        private const val DIVE_HEIGHT = 5f
        private const val DIVE_RISE_DUR = 0.7f
        private const val DIVE_TRACK_SPEED = 12f
        private const val DIVE_FROM_WALL = 1.6f
        private const val DIVE_REST_HEIGHT = 0.1f
        private const val DIVE_CLIMB_HEIGHT = 4.5f
        private const val DIVE_CLIMB_DUR = 0.6f

        private const val BREAK_DUR = 1.2f
        private const val BREAK_SNAP_TIME = 0.7f
        private const val BREAK_SPARK_GAP = 0.15f
        private const val BOLT_SPEED = 14f
        private const val BOLT_CLIMB = 3f

        private const val DEFEAT_GRAVITY = -12f
        private const val DEFEAT_SLIDE_SPEED = 6f
        private const val DEFEAT_BURST_TIME = 0.6f
        private const val DEFEAT_PRESENTS = 5
        private const val DEFEAT_PRESENT_SPEED_X = 2.5f
        private const val DEFEAT_PRESENT_SPEED_Y = 10f

        private const val SLED = "sled"
        private const val SANTA = "santa"
        private const val LEAD = 0
        private const val REAR = 1
        private const val TEAM_SIZE = 2
        private const val LEAD_PRIORITY = 0
        private const val HARNESS_PRIORITY = 1
        private const val SANTA_PRIORITY = 2
        private const val SLED_PRIORITY = 3
        private const val REAR_PRIORITY = 4
        private const val HARNESS_SEGMENTS = 10
        private const val HARNESS_SAG = 0.4f
        private const val ART_PIXEL = 2f
        private val HARNESS_COLOR: Color = Color.valueOf("F8B800")

        private val regions = ObjectMap<String, TextureRegion>()
    }

    enum class SantaState {
        ENTRANCE_PASS, ARRIVE, LAUGH, HOVER, OFFSCREEN, RETURN, RUN_TELL, RUN, LOB, NOSE_SHOTS,
        CHARGE_TELL, CHARGE_LEAVE, CHARGE_WARN, CHARGE_SWOOP, HARNESS_BREAK, BREAK_GLIDE,
        STAMPEDE, DIVE_RISE, DIVE_AIM, DIVE, DIVE_REST, DIVE_CLIMB, DEFEATED
    }

    override var facing = Facing.RIGHT

    var state = SantaState.ENTRANCE_PASS
        private set
    var move: MechaSantaMove? = null
        private set
    var inPhase2 = false
        private set
    var harmless = false
        private set

    private val stateTimer = Timer(1f)
    private val movePool = MechaSantaMovePool()

    private val harnessTuning: HarnessTuning
        get() = HarnessTuning.of(services.gameState.hardMode)
    private val rocketTuning: RocketTuning
        get() = RocketTuning.of(services.gameState.hardMode)
    private val lobTuning: LobTuning
        get() = if (inPhase2) rocketTuning.lob else harnessTuning.lob

    private var floorY = 0f
    private var minX = 0f
    private var maxX = 0f
    private val middleX: Float
        get() = (minX + maxX) / 2f

    /** The bottom center of the sled. */
    private val anchor = Vector2()
    private val moveFrom = Vector2()
    private val moveTo = Vector2()
    private var bobTime = 0f

    /** The side of the arena that the sled hovers at or comes from: -1 is left, 1 is right. */
    private var side = -1

    private val dropXs = GdxFloatArray()
    private val dropKinds = Array<PresentKind>()
    private var dropIndex = 0
    private var shots = 0
    private var shotIndex = 0
    private var sparkIndex = 0

    private val team = Array<MechaReindeer>()
    private val signs = Array<WarningSign>()
    private var bolting = false
    private var boltDistance = 0f
    private val boltFrom = Vector2()
    private var boltFacing = Facing.RIGHT

    private var fallSpeed = 0f
    private var crashed = false
    private var burst = false

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.CHRISTMAS_1.source)
            gdxArrayOf("sled", "sled_damaged", "sit", "laugh", "throw", "whip", "hurt", "defeated")
                .forEach { regions.put(it, atlas.findRegion("$TAG/$it")) }
            regions.put(ConstKeys.WHITE, services.assets.getTextureRegion(TextureAsset.COLORS.source, ConstKeys.WHITE))
        }
        super.init()
        addComponent(defineAnimationsComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        floorY = arenaRectangle(spawnProps, FLOOR_KEY).let { it.y + it.height }
        minX = arenaRectangle(spawnProps, "${ConstKeys.LEFT}_${ConstKeys.WALL}").let { it.x + it.width }
        maxX = arenaRectangle(spawnProps, "${ConstKeys.RIGHT}_${ConstKeys.WALL}").x
        if (minX >= maxX) throw IllegalStateException("$TAG: the left wall ($minX) must be left of the right wall ($maxX)")

        movePool.reset()
        move = null
        inPhase2 = false
        harmless = false
        bobTime = 0f
        dropXs.clear()
        dropKinds.clear()
        dropIndex = 0
        shots = 0
        shotIndex = 0
        sparkIndex = 0
        bolting = false
        boltDistance = 0f
        fallSpeed = 0f
        crashed = false
        burst = false
        body.physics.velocity.setZero()

        side = -1
        facing = Facing.RIGHT
        spawnTeam()
        enter(SantaState.ENTRANCE_PASS, 1f)
        anchor.set(entryX(), floorY + PASS_HEIGHT * ConstVals.PPM)
        placeSled()
        placeTeam()
        requestToPlaySound(SoundAsset.JINGLE_SOUND, false)
    }

    private fun arenaRectangle(spawnProps: Properties, key: String) =
        (spawnProps.get(key) as? RectangleMapObject)?.rectangle
            ?: throw IllegalStateException("$TAG: the spawn needs an object prop '$key' that points at a rectangle")

    private fun spawnTeam() {
        for (i in 0 until TEAM_SIZE) {
            val reindeer = MegaEntityFactory.fetch(MechaReindeer::class)!!
            reindeer.spawn(props(ConstKeys.PRIORITY pairTo if (i == LEAD) LEAD_PRIORITY else REAR_PRIORITY))
            team.add(reindeer)
        }
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        dismissTeam()
        removeSigns()
    }

    private fun dismissTeam() {
        for (i in 0 until team.size) if (team[i].existenceState.liveAfterUpdate) team[i].destroy()
        team.clear()
    }

    private fun removeSigns() {
        for (i in 0 until signs.size) if (signs[i].existenceState.liveAfterUpdate) signs[i].destroy()
        signs.clear()
    }

    private fun clearOwnAttacks() {
        clearOwned(EntityType.PROJECTILE)
        clearOwned(EntityType.EXPLOSION)
    }

    private fun clearOwned(type: EntityType) {
        val entities = MegaGameEntities.getOfType(type).orderedItems()
        for (i in entities.size - 1 downTo 0) {
            val entity = entities[i]
            if (entity is IOwnable<*> && entity.owner === this && entity.existenceState.liveAfterUpdate) entity.destroy()
        }
    }

    override fun isReady(delta: Float) = state == SantaState.HOVER

    override fun preReady(delta: Float) = updateFlight(delta)

    override fun canDamage(damageable: IDamageableEntity) = !harmless && super.canDamage(damageable)

    override fun canBeDamagedBy(damager: IDamagerEntity) = !harmless && super.canBeDamagedBy(damager)

    override fun triggerDefeat() {
        super.triggerDefeat()
        clearOwnAttacks()
        dismissTeam()
        removeSigns()
        harmless = true
        enter(SantaState.DEFEATED, 1f)
    }

    override fun onDefeated(delta: Float) {
        explodeOnDefeat(delta)

        val halfWidth = BODY_WIDTH / 2f * ConstVals.PPM
        val inside = MathUtils.clamp(anchor.x, minX + halfWidth, maxX - halfWidth)
        val slide = DEFEAT_SLIDE_SPEED * ConstVals.PPM * delta
        anchor.x += MathUtils.clamp(inside - anchor.x, -slide, slide)

        if (!crashed) {
            fallSpeed += DEFEAT_GRAVITY * ConstVals.PPM * delta
            anchor.y += fallSpeed * delta
            if (anchor.y <= floorY) {
                anchor.y = floorY
                crashed = true
                shake()
                requestToPlaySound(SoundAsset.QUAKE_SOUND, false)
            }
        } else if (!burst && defeatTimer.time >= DEFEAT_BURST_TIME) {
            burst = true
            burstPresents()
        }
        placeSled()
    }

    private fun burstPresents() {
        for (i in 0 until DEFEAT_PRESENTS) spawnPresent(
            kind = PresentKind.RED,
            position = GameObjectPools.fetch(Vector2::class).set(anchor.x, anchor.y + ConstVals.PPM),
            trajectory = GameObjectPools.fetch(Vector2::class).set(
                (i - (DEFEAT_PRESENTS - 1) / 2f) * DEFEAT_PRESENT_SPEED_X * ConstVals.PPM,
                DEFEAT_PRESENT_SPEED_Y * ConstVals.PPM
            ),
            dangerous = false
        )
    }

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add { delta ->
            if (defeated) return@add
            when (bossComponent.phase) {
                BossPhase.INTRO -> {
                    bob(delta)
                    placeSled()
                    placeTeam()
                }

                BossPhase.FIGHT -> updateFlight(delta)
                else -> {}
            }
        }
    }

    private fun updateFlight(delta: Float) {
        if (!inPhase2 && !harmless && getCurrentHealth() <= PHASE_2_HEALTH) {
            GameLogger.debug(TAG, "updateFlight(): the harness breaks when the sled is in the arena")
            harmless = true
            clearOwnAttacks()
            removeSigns()
        }
        if (harmless && !inPhase2 && state != SantaState.HARNESS_BREAK && anchor.x in minX..maxX) startHarnessBreak()

        stateTimer.update(delta)
        updateState(delta)
        if (bolting) boltDistance += BOLT_SPEED * ConstVals.PPM * delta
        placeSled()
        placeTeam()
    }

    private fun updateState(delta: Float) {
        when (state) {
            SantaState.ENTRANCE_PASS -> if (flyOut(PASS_SPEED, delta)) {
                turnAround()
                startReturn(SantaState.ARRIVE)
            }

            SantaState.ARRIVE -> if (glide()) laugh()

            SantaState.LAUGH -> {
                bob(delta)
                if (stateTimer.isFinished()) {
                    harmless = false
                    startHover()
                }
            }

            SantaState.HOVER -> {
                bob(delta)
                if (stateTimer.isFinished() && bossComponent.phase == BossPhase.FIGHT)
                    startMove(movePool.pick(services.random, inPhase2))
            }

            SantaState.OFFSCREEN -> if (stateTimer.isFinished()) startReturn(SantaState.RETURN)

            SantaState.RETURN -> if (glide()) startHover()

            SantaState.RUN_TELL -> if (glide()) startRun()

            SantaState.RUN -> {
                val left = flyOut(if (inPhase2) rocketTuning.barrageSpeed else harnessTuning.runSpeed, delta)
                dropPresents()
                if (left) leaveView()
            }

            SantaState.LOB -> {
                bob(delta)
                while (shotIndex < shots && stateTimer.time >= lobTime(shotIndex)) {
                    shotIndex++
                    lob()
                }
                if (stateTimer.isFinished()) startHover()
            }

            SantaState.NOSE_SHOTS -> {
                bob(delta)
                while (shotIndex < shots &&
                    stateTimer.time >= harnessTuning.noseTellDur + shotIndex * harnessTuning.noseShotGap
                ) {
                    shootNose(team[shotIndex % TEAM_SIZE])
                    shotIndex++
                }
                if (stateTimer.isFinished()) startHover()
            }

            SantaState.CHARGE_TELL -> if (glide()) enter(SantaState.CHARGE_LEAVE, 1f)

            SantaState.CHARGE_LEAVE -> {
                anchor.y += LEAVE_CLIMB * ConstVals.PPM * delta
                if (flyOut(LEAVE_SPEED, delta)) {
                    turnAround()
                    if (harmless) enter(SantaState.OFFSCREEN, OFFSCREEN_DUR) else startChargeWarning()
                }
            }

            SantaState.CHARGE_WARN -> if (stateTimer.isFinished()) {
                removeSigns()
                anchor.x = entryX()
                enter(SantaState.CHARGE_SWOOP, 1f)
            }

            SantaState.CHARGE_SWOOP -> {
                val left = flyOut(harnessTuning.chargeSpeed, delta)
                anchor.y = swoopY(anchor.x)
                if (left) leaveView()
            }

            SantaState.HARNESS_BREAK -> updateHarnessBreak()

            SantaState.BREAK_GLIDE -> if (glide()) laugh()

            SantaState.STAMPEDE -> {
                val step = STAMPEDE_RISE_SPEED * ConstVals.PPM * delta
                anchor.y += MathUtils.clamp(floorY + STAMPEDE_HEIGHT * ConstVals.PPM - anchor.y, -step, step)
                if (stateTimer.isFinished()) glideTo(
                    state = SantaState.RETURN,
                    x = hoverX(),
                    y = hoverY(),
                    duration = GLIDE_DUR
                )
            }

            SantaState.DIVE_RISE -> {
                val step = DIVE_TRACK_SPEED * ConstVals.PPM * delta
                moveTo.x += MathUtils.clamp(diveTarget() - moveTo.x, -step, step)
                if (glide()) {
                    enter(SantaState.DIVE_AIM, rocketTuning.diveAimDur)
                    spawnSign(anchor.x, floorY + SIGN_LOW * ConstVals.PPM)
                    requestToPlaySound(SoundAsset.HO_HO_HO_SOUND, false)
                }
            }

            SantaState.DIVE_AIM -> if (stateTimer.isFinished()) {
                removeSigns()
                enter(SantaState.DIVE, 1f)
                requestToPlaySound(SoundAsset.JET_SOUND, false)
            }

            SantaState.DIVE -> {
                val restY = floorY + DIVE_REST_HEIGHT * ConstVals.PPM
                anchor.y = max(restY, anchor.y - rocketTuning.diveSpeed * ConstVals.PPM * delta)
                if (anchor.y <= restY) {
                    shake()
                    requestToPlaySound(SoundAsset.QUAKE_SOUND, false)
                    enter(SantaState.DIVE_REST, rocketTuning.diveRestDur)
                }
            }

            SantaState.DIVE_REST -> if (stateTimer.isFinished())
                glideTo(
                    state = SantaState.DIVE_CLIMB,
                    x = anchor.x,
                    y = floorY + DIVE_CLIMB_HEIGHT * ConstVals.PPM,
                    duration = DIVE_CLIMB_DUR
                )

            SantaState.DIVE_CLIMB -> if (glide()) {
                takeNearestSide()
                glideTo(
                    state = SantaState.RETURN,
                    x = hoverX(),
                    y = hoverY(),
                    duration = GLIDE_DUR
                )
            }

            SantaState.DEFEATED -> {}
        }
    }

    private fun enter(state: SantaState, duration: Float) {
        GameLogger.debug(TAG, "enter(): state=$state, previous=${this.state}")
        this.state = state
        stateTimer.resetDuration(duration)
    }

    private fun startHover() = enter(SantaState.HOVER, if (inPhase2) rocketTuning.hoverDur else harnessTuning.hoverDur)

    private fun laugh() {
        bobTime = 0f
        enter(SantaState.LAUGH, LAUGH_DUR)
        requestToPlaySound(SoundAsset.HO_HO_HO_SOUND, false)
    }

    private fun startMove(move: MechaSantaMove) {
        GameLogger.debug(TAG, "startMove(): move=$move")
        this.move = move
        shotIndex = 0
        when (move) {
            MechaSantaMove.PRESENT_RUN -> {
                planRun()
                startRunTell(harnessTuning.runTellDur)
            }

            MechaSantaMove.PRESENT_BARRAGE -> {
                dropXs.clear()
                startRunTell(rocketTuning.barrageTellDur)
            }

            MechaSantaMove.LOBBED_PRESENTS -> {
                shots = lobTuning.count
                enter(SantaState.LOB, lobTime(shots - 1) + lobTuning.airTime)
            }

            MechaSantaMove.NOSE_SHOTS -> {
                val tuning = harnessTuning
                shots = services.random.nextInt(tuning.noseShotsMin, tuning.noseShotsMax)
                enter(
                    SantaState.NOSE_SHOTS,
                    tuning.noseTellDur + (shots - 1) * tuning.noseShotGap + AFTER_VOLLEY_DUR
                )
                requestToPlaySound(SoundAsset.MEGA_BUSTER_CHARGING_SOUND, false)
            }

            MechaSantaMove.LOW_CHARGE -> {
                glideTo(
                    state = SantaState.CHARGE_TELL,
                    x = anchor.x - facing.value * CHARGE_PULL_BACK * ConstVals.PPM,
                    y = hoverY(),
                    duration = harnessTuning.chargeTellDur
                )
                requestToPlaySound(SoundAsset.WHIP_SOUND, false)
            }

            MechaSantaMove.STAMPEDE -> {
                enter(SantaState.STAMPEDE, stampedeDuration())
                requestToPlaySound(SoundAsset.WHIP_SOUND, false)
                requestToPlaySound(SoundAsset.JINGLE_SOUND, false)
            }

            MechaSantaMove.SLED_DIVE ->
                glideTo(
                    state = SantaState.DIVE_RISE,
                    x = diveTarget(),
                    y = floorY + DIVE_HEIGHT * ConstVals.PPM,
                    duration = DIVE_RISE_DUR
                )
        }
    }

    private fun planRun() {
        dropXs.clear()
        dropKinds.clear()
        val jitter = services.random.nextFloat(-RUN_JITTER, RUN_JITTER) * ConstVals.PPM
        for (i in 0 until RUN_SLOTS) {
            val center = PresentDrops.slotCenter(
                slot = slotInFlightOrder(i, RUN_SLOTS),
                slots = RUN_SLOTS,
                minX = minX,
                maxX = maxX
            )
            dropXs.add(center + jitter)
            dropKinds.add(PresentKind.RED)
        }
        dropIndex = 0
    }

    private fun planBarrage() {
        dropXs.clear()
        dropKinds.clear()
        val slots = PresentDrops.BARRAGE_SLOTS
        val lane = PresentDrops.pickLane(
            random = services.random,
            playerX = targetPlayer.body.getCenter().x,
            slots = slots,
            minX = minX,
            maxX = maxX
        )
        val gold = PresentDrops.pickGold(
            random = services.random,
            lane = lane,
            slots = slots
        )
        for (i in 0 until slots) {
            val slot = slotInFlightOrder(i, slots)
            if (slot == lane) continue
            val center = PresentDrops.slotCenter(
                slot = slot,
                slots = slots,
                minX = minX,
                maxX = maxX
            )
            dropXs.add(center)
            dropKinds.add(if (slot == gold) PresentKind.GOLD else PresentKind.RED)
        }
        dropIndex = 0
        GameLogger.debug(TAG, "planBarrage(): lane=$lane, gold=$gold")
    }

    private fun slotInFlightOrder(index: Int, slots: Int) = if (isFacing(Facing.RIGHT)) index else slots - 1 - index

    private fun startRunTell(duration: Float) {
        val slots = if (inPhase2) PresentDrops.BARRAGE_SLOTS else RUN_SLOTS
        val first =
            if (dropXs.isEmpty) PresentDrops.slotCenter(
                slot = slotInFlightOrder(0, slots),
                slots = slots,
                minX = minX,
                maxX = maxX
            ) else dropXs[0]
        val x = if (isFacing(Facing.RIGHT)) min(first, hoverX()) else max(first, hoverX())
        glideTo(
            state = SantaState.RUN_TELL,
            x = x,
            y = floorY + RUN_HEIGHT * ConstVals.PPM,
            duration = duration
        )
        requestToPlaySound(SoundAsset.WHIP_SOUND, false)
    }

    private fun startRun() {
        if (inPhase2) planBarrage()
        enter(SantaState.RUN, 1f)
        requestToPlaySound(if (inPhase2) SoundAsset.JET_SOUND else SoundAsset.JINGLE_SOUND, false)
    }

    private fun dropPresents() {
        if (harmless) return
        while (dropIndex < dropXs.size && (anchor.x - dropXs[dropIndex]) * facing.value >= 0f) {
            spawnPresent(
                kind = dropKinds[dropIndex],
                position = GameObjectPools.fetch(Vector2::class)
                    .set(dropXs[dropIndex], anchor.y + MechaSantaOffsets.SLED_DROP_Y * ConstVals.PPM),
                trajectory = GameObjectPools.fetch(Vector2::class).setZero(),
                dangerous = true
            )
            dropIndex++
        }
    }

    private fun lobTime(index: Int) = lobTuning.tellDur + index * lobTuning.gap

    private fun lob() {
        val hand = sledPoint(MechaSantaOffsets.SANTA_HAND_X, MechaSantaOffsets.SANTA_HAND_Y)
        val margin = LAND_FROM_WALL * ConstVals.PPM
        val target = GameObjectPools.fetch(Vector2::class).set(
            MathUtils.clamp(targetPlayer.body.getCenter().x, minX + margin, maxX - margin),
            floorY + PRESENT_HALF * ConstVals.PPM
        )
        spawnPresent(
            kind = PresentKind.GREEN,
            position = hand,
            trajectory = ChristmasPresent.lobVelocity(
                from = hand,
                to = target,
                airTime = lobTuning.airTime,
                out = GameObjectPools.fetch(Vector2::class)
            ),
            dangerous = true
        )
        requestToPlaySound(SoundAsset.WHOOSH_SOUND, false)
    }

    private fun spawnPresent(kind: PresentKind, position: Vector2, trajectory: Vector2, dangerous: Boolean) {
        MegaEntityFactory.fetch(ChristmasPresent::class)!!.spawn(
            props(
                ConstKeys.OWNER pairTo this,
                ConstKeys.TYPE pairTo kind,
                ConstKeys.POSITION pairTo position,
                ConstKeys.TRAJECTORY pairTo trajectory,
                ConstKeys.COUNT pairTo rocketTuning.goldSparks,
                ConstKeys.DAMAGER pairTo dangerous
            )
        )
    }

    private fun shootNose(reindeer: MechaReindeer) {
        val nose = reindeer.body.getPositionPoint(Position.BOTTOM_CENTER).add(
            MechaSantaOffsets.REINDEER_NOSE_X * reindeer.facing.value * ConstVals.PPM,
            MechaSantaOffsets.REINDEER_NOSE_Y * ConstVals.PPM
        )
        val trajectory = targetPlayer.body.getCenter().sub(nose).nor().scl(harnessTuning.noseShotSpeed * ConstVals.PPM)
        MegaEntityFactory.fetch(ReindeerNoseShot::class)!!.spawn(
            props(
                ConstKeys.OWNER pairTo this,
                ConstKeys.POSITION pairTo nose,
                ConstKeys.TRAJECTORY pairTo trajectory
            )
        )
        requestToPlaySound(SoundAsset.ENEMY_BULLET_SOUND, false)
    }

    private fun startChargeWarning() {
        enter(SantaState.CHARGE_WARN, harnessTuning.chargeWarnDur)
        val wall = if (side < 0) minX else maxX
        spawnSign(wall - side * SIGN_FROM_WALL * ConstVals.PPM, floorY + SIGN_HIGH * ConstVals.PPM)
        spawnSign(middleX, floorY + SIGN_LOW * ConstVals.PPM)
        requestToPlaySound(SoundAsset.JINGLE_SOUND, false)
        requestToPlaySound(SoundAsset.ALARM_SOUND, false)
    }

    private fun spawnSign(x: Float, y: Float) {
        val sign = MegaEntityFactory.fetch(WarningSign::class)!!
        sign.spawn(
            props(
                ConstKeys.ON pairTo true,
                ConstKeys.CENTER pairTo GameObjectPools.fetch(Vector2::class).set(x, y)
            )
        )
        signs.add(sign)
    }

    private fun swoopY(x: Float) = floorY + SwoopPath.height(abs(x - middleX) / ConstVals.PPM) * ConstVals.PPM

    private fun startHarnessBreak() {
        moveFrom.set(anchor)
        sparkIndex = 0
        enter(SantaState.HARNESS_BREAK, BREAK_DUR)
        shake()
        requestToPlaySound(SoundAsset.ASTEROID_EXPLODE_SOUND, false)
    }

    private fun updateHarnessBreak() {
        val shiver = if ((stateTimer.time / 0.05f).toInt() % 2 == 0) ART_PIXEL else -ART_PIXEL
        anchor.x = moveFrom.x + shiver
        while (sparkIndex * BREAK_SPARK_GAP < BREAK_SNAP_TIME && stateTimer.time >= sparkIndex * BREAK_SPARK_GAP) {
            sparkIndex++
            spawnBreakSpark()
        }
        if (!inPhase2 && stateTimer.time >= BREAK_SNAP_TIME) {
            inPhase2 = true
            bolting = true
            boltDistance = 0f
            boltFrom.set(moveFrom)
            boltFacing = facing
            requestToPlaySound(SoundAsset.BURST_SOUND, false)
        }
        if (stateTimer.isFinished()) {
            takeNearestSide()
            glideTo(
                state = SantaState.BREAK_GLIDE,
                x = hoverX(),
                y = hoverY(),
                duration = GLIDE_DUR
            )
        }
    }

    private fun spawnBreakSpark() {
        val position = sledPoint(MechaSantaOffsets.SLED_HARNESS_X, MechaSantaOffsets.SLED_HARNESS_Y).add(
            services.random.nextFloat(-1f, 1f) * ConstVals.PPM, services.random.nextFloat(-0.5f, 0.5f) * ConstVals.PPM
        )
        MegaEntityFactory.fetch(Explosion::class)!!.spawn(
            props(
                ConstKeys.OWNER pairTo this,
                ConstKeys.POSITION pairTo position,
                ConstKeys.DAMAGER pairTo false,
                ConstKeys.SOUND pairTo SoundAsset.EXPLOSION_2_SOUND
            )
        )
    }

    private fun stampedeDuration(): Float {
        val tuning = rocketTuning
        val distance = (maxX - minX) / ConstVals.PPM - STAMPEDE_REAR_FROM_WALL + EXIT_MARGIN
        return STAMPEDE_DELAY + (TEAM_SIZE - 1) * tuning.stampedeGap + tuning.stampedeTellDur +
            distance / tuning.stampedeSpeed
    }

    private fun diveTarget() = MathUtils.clamp(
        targetPlayer.body.getCenter().x, minX + DIVE_FROM_WALL * ConstVals.PPM, maxX - DIVE_FROM_WALL * ConstVals.PPM
    )

    private fun shake() {
        services.events.submitEvent(
            Event(
                EventType.SHAKE_CAM,
                props(
                    ConstKeys.DURATION pairTo ConstVals.SHAKE_DUR / 2f,
                    ConstKeys.INTERVAL pairTo ConstVals.SHAKE_INTERVAL,
                    ConstKeys.X pairTo ConstVals.SHAKE_X * ConstVals.PPM,
                    ConstKeys.Y pairTo ConstVals.SHAKE_Y * ConstVals.PPM
                )
            )
        )
    }

    private fun hoverX() =
        if (side < 0) minX + HOVER_FROM_WALL * ConstVals.PPM else maxX - HOVER_FROM_WALL * ConstVals.PPM

    private fun hoverY() = floorY + HOVER_HEIGHT * ConstVals.PPM

    private fun viewEdge(side: Int) =
        middleX + side * max((maxX - minX) / 2f, ConstVals.VIEW_WIDTH / 2f * ConstVals.PPM)

    private fun entryX() = viewEdge(side) + side * (if (inPhase2) EXIT_MARGIN else ENTRY_MARGIN_TEAM) * ConstVals.PPM

    /** Moves the sled forward; true when the last part of the sled is out of view. */
    private fun flyOut(speed: Float, delta: Float): Boolean {
        anchor.x += speed * ConstVals.PPM * facing.value * delta
        return (anchor.x - viewEdge(facing.value)) * facing.value >= EXIT_MARGIN * ConstVals.PPM
    }

    private fun leaveView() {
        turnAround()
        enter(SantaState.OFFSCREEN, OFFSCREEN_DUR)
    }

    private fun turnAround() = takeSide(facing.value)

    private fun takeNearestSide() = takeSide(if (anchor.x < middleX) -1 else 1)

    private fun takeSide(side: Int) {
        this.side = side
        facing = if (side < 0) Facing.RIGHT else Facing.LEFT
    }

    private fun startReturn(state: SantaState) {
        anchor.set(entryX(), floorY + RETURN_HEIGHT * ConstVals.PPM)
        glideTo(
            state = state,
            x = hoverX(),
            y = hoverY(),
            duration = RETURN_DUR
        )
    }

    private fun glideTo(state: SantaState, x: Float, y: Float, duration: Float) {
        moveFrom.set(anchor)
        moveTo.set(x, y)
        enter(state, duration)
    }

    private fun glide(): Boolean {
        val progress = min(1f, stateTimer.time / stateTimer.duration)
        anchor.set(moveFrom).lerp(moveTo, Interpolation.smooth.apply(progress))
        if (!stateTimer.isFinished()) return false
        bobTime = 0f
        return true
    }

    private fun bob(delta: Float) {
        bobTime += delta
        anchor.set(hoverX(), hoverY() + MathUtils.sin(bobTime * BOB_SPEED) * BOB_HEIGHT * ConstVals.PPM)
    }

    private fun placeSled() {
        body.setBottomCenterToPoint(anchor)
    }

    private fun placeTeam() {
        val section = if (state == SantaState.ENTRANCE_PASS) DrawingSection.BACKGROUND else DrawingSection.PLAYGROUND
        for (i in 0 until team.size) {
            val reindeer = team[i]
            reindeer.drawingSection = section
            when {
                bolting -> placeBolting(reindeer, i)
                state == SantaState.STAMPEDE -> placeStampede(reindeer, i)
                inPhase2 || state == SantaState.OFFSCREEN || state == SantaState.CHARGE_WARN ->
                    reindeer.strike(ReindeerPose.AWAY, false)

                else -> placeInHarness(reindeer, i)
            }
        }
        if (bolting && boltDistance >= boltRange()) bolting = false
    }

    private fun boltRange() = (maxX - minX) + 2f * EXIT_MARGIN * ConstVals.PPM

    private fun teamOffsetX(index: Int) =
        if (index == LEAD) MechaSantaOffsets.SLED_LEAD_REINDEER_X else MechaSantaOffsets.SLED_REAR_REINDEER_X

    private fun teamOffsetY(index: Int) =
        if (index == LEAD) MechaSantaOffsets.SLED_LEAD_REINDEER_Y else MechaSantaOffsets.SLED_REAR_REINDEER_Y

    private fun placeInHarness(reindeer: MechaReindeer, index: Int) {
        val x = anchor.x + teamOffsetX(index) * facing.value * ConstVals.PPM
        reindeer.facing = facing
        reindeer.place(
            x,
            if (state == SantaState.CHARGE_SWOOP) swoopY(x) else anchor.y + teamOffsetY(index) * ConstVals.PPM
        )
        val pose = if (state == SantaState.NOSE_SHOTS) ReindeerPose.CHARGE_NOSE else ReindeerPose.FLY
        reindeer.strike(pose, !harmless && bossComponent.phase == BossPhase.FIGHT)
    }

    private fun placeBolting(reindeer: MechaReindeer, index: Int) {
        reindeer.facing = boltFacing
        reindeer.place(
            boltFrom.x + (teamOffsetX(index) * ConstVals.PPM + boltDistance) * boltFacing.value,
            boltFrom.y + teamOffsetY(index) * ConstVals.PPM + boltDistance * BOLT_CLIMB / BOLT_SPEED
        )
        reindeer.strike(ReindeerPose.FLY, false)
    }

    private fun placeStampede(reindeer: MechaReindeer, index: Int) {
        val tuning = rocketTuning
        val time = stateTimer.time - STAMPEDE_DELAY - index * tuning.stampedeGap
        if (time < 0f) {
            reindeer.strike(ReindeerPose.AWAY, false)
            return
        }
        val runTime = max(0f, time - tuning.stampedeTellDur)
        val wall = if (side < 0) maxX else minX
        val fromWall = MathUtils.lerp(
            -STAMPEDE_REAR_ENTER_FROM,
            STAMPEDE_REAR_FROM_WALL,
            min(1f, time / STAMPEDE_REAR_ENTER_DUR)
        ) + runTime * tuning.stampedeSpeed
        reindeer.facing = if (side < 0) Facing.LEFT else Facing.RIGHT
        reindeer.place(wall + side * fromWall * ConstVals.PPM, floorY)
        if (runTime > 0f) reindeer.strike(ReindeerPose.RUN, true) else reindeer.strike(ReindeerPose.REAR, false)
    }

    private fun sledPoint(offsetX: Float, offsetY: Float): Vector2 = GameObjectPools.fetch(Vector2::class)
        .set(anchor.x + offsetX * facing.value * ConstVals.PPM, anchor.y + offsetY * ConstVals.PPM)

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(BODY_WIDTH * ConstVals.PPM, BODY_HEIGHT * ConstVals.PPM)
        body.physics.gravityOn = false

        val damager = Fixture(
            body = body,
            type = FixtureType.DAMAGER,
            rawShape = GameRectangle().setSize(DAMAGER_WIDTH * ConstVals.PPM, DAMAGER_HEIGHT * ConstVals.PPM)
        )
        body.addFixture(damager)

        addComponent(
            DrawableShapesComponent(debugShapeSuppliers = gdxArrayOf({ body.getBounds() }, { damager }), debug = true)
        )

        return BodyComponentCreator.create(this, body, BodyFixtureDef.of(FixtureType.BODY, FixtureType.DAMAGEABLE))
    }

    override fun defineSpritesComponent(): SpritesComponent {
        val component = SpritesComponent()

        val santa = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, SANTA_PRIORITY))
        santa.setSize(SANTA_SIZE * ConstVals.PPM)
        component.putSprite(SANTA, santa)
        component.putPreProcess(SANTA) { _, _ -> placeSprite(santa) }

        val sled = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, SLED_PRIORITY))
        sled.setSize(SLED_WIDTH * ConstVals.PPM, SLED_HEIGHT * ConstVals.PPM)
        component.putSprite(SLED, sled)
        component.putPreProcess(SLED) { _, _ -> placeSprite(sled) }

        for (line in 0 until TEAM_SIZE) for (segment in 0 until HARNESS_SEGMENTS) {
            val key = "harness_${line}_$segment"
            val sprite = GameSprite(regions[ConstKeys.WHITE]!!, DrawingPriority(DrawingSection.PLAYGROUND, HARNESS_PRIORITY))
            sprite.color = HARNESS_COLOR
            component.putSprite(key, sprite)
            component.putPreProcess(key) { _, _ ->
                placeHarnessSegment(
                    sprite = sprite,
                    line = line,
                    segment = segment
                )
            }
        }

        return component
    }

    private fun placeSprite(sprite: GameSprite) {
        sprite.setPosition(body.getPositionPoint(Position.BOTTOM_CENTER), Position.BOTTOM_CENTER)
        sprite.setFlip(isFacing(Facing.LEFT), false)
        sprite.hidden = damageBlink
        sprite.priority.section =
            if (state == SantaState.ENTRANCE_PASS) DrawingSection.BACKGROUND else DrawingSection.PLAYGROUND
    }

    /** Draws one step of a rope that hangs between the sled and a reindeer, on the pixel grid of the art. */
    private fun placeHarnessSegment(sprite: GameSprite, line: Int, segment: Int) {
        sprite.hidden = inPhase2 || line >= team.size || team[line].pose == ReindeerPose.AWAY
        if (sprite.hidden) return
        sprite.priority.section = team[line].drawingSection

        val from = sledPoint(MechaSantaOffsets.SLED_HARNESS_X, MechaSantaOffsets.SLED_HARNESS_Y)
        val to = team[line].body.getPositionPoint(Position.BOTTOM_CENTER).add(
            MechaSantaOffsets.REINDEER_HARNESS_X * facing.value * ConstVals.PPM,
            MechaSantaOffsets.REINDEER_HARNESS_Y * ConstVals.PPM
        )
        val start = segment / HARNESS_SEGMENTS.toFloat()
        val end = (segment + 1) / HARNESS_SEGMENTS.toFloat()
        val startX = onArtGrid(MathUtils.lerp(from.x, to.x, start))
        val endX = onArtGrid(MathUtils.lerp(from.x, to.x, end))
        val startY = onArtGrid(
            ropeY(
                from = from.y,
                to = to.y,
                progress = start
            )
        )
        val endY = onArtGrid(
            ropeY(
                from = from.y,
                to = to.y,
                progress = end
            )
        )
        sprite.setBounds(
            min(startX, endX),
            min(startY, endY),
            max(ART_PIXEL, abs(endX - startX)),
            max(ART_PIXEL, abs(endY - startY))
        )
    }

    private fun ropeY(from: Float, to: Float, progress: Float) =
        MathUtils.lerp(from, to, progress) - 4f * HARNESS_SAG * ConstVals.PPM * progress * (1f - progress)

    private fun onArtGrid(value: Float) = round(value / ART_PIXEL) * ART_PIXEL

    private fun santaKey() = when (state) {
        SantaState.DEFEATED -> "defeated"
        SantaState.HARNESS_BREAK -> "hurt"
        SantaState.LAUGH, SantaState.DIVE_AIM -> "laugh"
        SantaState.RUN_TELL, SantaState.CHARGE_TELL, SantaState.STAMPEDE -> "whip"
        SantaState.LOB -> if (isThrowing()) "throw" else "sit"
        else -> "sit"
    }

    private fun isThrowing(): Boolean {
        for (i in 0 until shots) {
            val time = stateTimer.time - lobTime(i)
            if (time >= -THROW_WINDUP_DUR && time < THROW_HOLD_DUR) return true
        }
        return false
    }

    private fun defineAnimationsComponent(): AnimationsComponent {
        val sleds = objectMapOf<String, IAnimation>(
            "sled" pairTo Animation(regions["sled"]!!, 1, 2, 0.1f, true),
            "sled_damaged" pairTo Animation(regions["sled_damaged"]!!, 1, 2, 0.1f, true)
        )
        val santas = objectMapOf<String, IAnimation>(
            "sit" pairTo Animation(regions["sit"]!!, 1, 2, 0.25f, true),
            "laugh" pairTo Animation(regions["laugh"]!!, 1, 2, 0.12f, true),
            "throw" pairTo Animation(regions["throw"]!!, 1, 3, THROW_FRAME_DUR, false),
            "whip" pairTo Animation(regions["whip"]!!, 1, 2, 0.15f, true),
            "hurt" pairTo Animation(regions["hurt"]!!),
            "defeated" pairTo Animation(regions["defeated"]!!, 1, 2, 0.15f, true)
        )
        return AnimationsComponentBuilder(this)
            .key(SLED).animator(Animator({ if (inPhase2) "sled_damaged" else "sled" }, sleds))
            .key(SANTA).animator(Animator({ santaKey() }, santas))
            .build()
    }
}
