package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.assets.AssetManager
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.OrderedMap
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.audio.AudioComponent
import com.maverick.game.engine.animations.AnimationsSystem
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.random.GameRandom
import com.maverick.game.engine.common.random.SeededRandom
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.EntityExistenceState
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.IEventListener
import com.maverick.game.engine.locks.LocksComponent
import com.maverick.game.engine.players.PlayerSlot
import com.maverick.game.engine.points.PointsSystem
import com.maverick.game.engine.state.StateMachine
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.container.SimpleGridWorldContainer
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.TestAtlas
import com.megaman.maverick.game.audio.MegaAudioManager
import com.megaman.maverick.game.difficulty.DifficultyMode
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.decorations.WilyShipDebris
import com.megaman.maverick.game.entities.explosions.Explosion
import com.megaman.maverick.game.entities.explosions.WilySwoopEruption
import com.megaman.maverick.game.entities.hazards.WilyCapsuleBarrel
import com.megaman.maverick.game.entities.hazards.WilyCapsuleTentacle
import com.megaman.maverick.game.entities.hazards.WilyCapsuleTentacleJoint
import com.megaman.maverick.game.entities.hazards.WilyCapsuleTentacleScissor
import com.megaman.maverick.game.entities.hazards.WilyDeathPlaneLazor
import com.megaman.maverick.game.entities.hazards.WilyMechFist
import com.megaman.maverick.game.entities.hazards.WilyPlaneBody
import com.megaman.maverick.game.entities.projectiles.Bullet
import com.megaman.maverick.game.entities.projectiles.HomingMissile
import com.megaman.maverick.game.entities.projectiles.WilyCapsuleOrb
import com.megaman.maverick.game.entities.projectiles.WilyMechBurstOrb
import com.megaman.maverick.game.entities.projectiles.WilyMechBurstPiece
import com.megaman.maverick.game.entities.projectiles.WilyMechCube
import com.megaman.maverick.game.entities.projectiles.WilyMechElectricOrb
import com.megaman.maverick.game.entities.projectiles.WilyMechFistWave
import com.megaman.maverick.game.entities.projectiles.WilyMechPalmOrb
import com.megaman.maverick.game.entities.projectiles.WilyPlaneBomb
import com.megaman.maverick.game.entities.projectiles.WilyPlasmaPellet
import com.megaman.maverick.game.entities.special.DrWily
import com.megaman.maverick.game.entities.special.WavyTentacleOfJoints
import com.megaman.maverick.game.entities.state.PostActionMomentumComponent
import com.megaman.maverick.game.entities.state.TeleportableComponent
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.locks.MegaLockGroup
import com.megaman.maverick.game.locks.MegaLockReason
import com.megaman.maverick.game.players.MegaPlayers
import com.megaman.maverick.game.players.TestHealthPlayer
import com.megaman.maverick.game.testServices
import com.megaman.maverick.game.testTexture
import com.megaman.maverick.game.updatables.VisualUpdatesComponent
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.setBodySense
import io.mockk.clearAllMocks
import io.mockk.clearMocks
import io.mockk.every
import io.mockk.mockk
import java.util.Random

const val T = ConstVals.PPM.toFloat()
const val STEP = 1f / 60f

private const val CLEAR_EVERY = 30

/** The orb spots of the maps (`orb_spot_N`), in tiles from the room's bottom left: the body centers. */
internal val ORB_SPOTS = listOf(Vector2(6.5f, 11.5f), Vector2(9.5f, 11.5f), Vector2(8f, 6f))

/** A pellet spawn, with copies of its spawn position and trajectory; [tick] is the index of the tick that spawned it. */
internal class PelletSpawn(val tick: Int, val position: Vector2, val trajectory: Vector2)

/**
 * A homing missile spawn, with copies of its spawn position and of the boss's body center at the spawn, its angle and
 * its block grace; [tick] is the index of the tick that spawned it.
 */
internal class MissileSpawn(
    val tick: Int,
    val position: Vector2,
    val bossCenter: Vector2,
    val angle: Int,
    val blockGrace: Float,
    val missile: HomingMissile
)

/**
 * A change of the phase 1 state machine, read just after the boss's own change callback: [from] and [to] are state
 * names; the other fields copy the phase 1 handler fields of the same names at that moment.
 */
internal class Phase1Change(
    val tick: Int,
    val from: String,
    val to: String,
    val secondBar: Boolean,
    val comboAttack: String?,
    val megaSwoopsLeft: Int,
    val megaBombRunsLeft: Int,
    val currentFlyInRow: Int,
    val currentFlyByStartCol: Int,
    val hoverPatternIndex: Int,
    val swoopExplosionIndices: List<Int>
)

/**
 * A change of the phase 2 state machine, read just after the boss's own change callback: [from] and [to] are state
 * names; [bossCenter] copies the body center, and the tips and anchors copy those of the left and right claws.
 */
internal class Phase2Change(
    val tick: Int,
    val from: String,
    val to: String,
    val bossCenter: Vector2,
    val leftTip: Vector2,
    val leftAnchor: Vector2,
    val rightTip: Vector2,
    val rightAnchor: Vector2
)

/**
 * [editSpawnProps] changes the boss's spawn props (map positions) before each spawn. [stepsCannonOrbs] also moves and
 * updates the cannon orbs, which the rig otherwise leaves where they spawn. [random] replaces the random numbers of [seed].
 */
internal class WilyFinalBossRig(
    playerCount: Int = 1,
    hardMode: Boolean = false,
    seed: Long = 1L,
    private val stepsCannonOrbs: Boolean = false,
    random: GameRandom = SeededRandom(Random(seed)),
    private val editSpawnProps: (Properties) -> Unit = {}
) {

    val services: MegaServices
    val players = Array<TestHealthPlayer>()
    val spawned = Array<IGameEntity>()
    val spawnLog = Array<IGameEntity>()
    val events = Array<Event>()
    val pelletSpawns = Array<PelletSpawn>()
    val missileSpawns = Array<MissileSpawn>()
    val phase1Changes = Array<Phase1Change>()
    val phase2Changes = Array<Phase2Change>()
    lateinit var boss: WilyFinalBoss

    /**
     * Holds the boss as the boss health fill does (`fights/README.md`): no body step and no logic updatables, but its
     * visual updates, animations and sprites still run.
     */
    var bossHeld = false

    var playersOverGround = false

    private val queued = Array<Pair<IGameEntity, Properties>>()
    private val destroyed = Array<IGameEntity>()
    private val animations = AnimationsSystem()
    private val points = PointsSystem()
    private val engine = mockk<GameEngine>(relaxed = true)
    private val audio = mockk<MegaAudioManager>(relaxed = true)
    private val assets = mockk<AssetManager>(relaxed = true)
    private val texture = testTexture()
    private var ticks = 0
    private var spawnCount = 0L

    private val recorder = object : IEventListener {
        override val eventKeyMask = objectSetOf<Any>(*EventType.entries.toTypedArray())

        override fun onEvent(event: Event) {
            events.add(event)
        }
    }

    init {
        every { engine.spawnCount } answers { spawnCount }
        every { engine.spawn(any(), any()) } answers {
            val entity = firstArg<IGameEntity>()
            val properties = secondArg<Properties>()
            if (!entity.initialized) {
                entity.init()
                entity.initialized = true
            }
            if (!entity.canSpawn(properties)) return@answers false
            entity.existenceState = EntityExistenceState.SPAWN_QUEUED
            spawnCount++
            queued.add(entity to properties)
            spawnLog.add(entity)
            if (entity is WilyPlasmaPellet) pelletSpawns.add(
                PelletSpawn(
                    tick = ticks,
                    position = Vector2(properties.get(ConstKeys.POSITION, Vector2::class)!!),
                    trajectory = Vector2(properties.get(ConstKeys.TRAJECTORY, Vector2::class)!!)
                )
            )
            if (entity is HomingMissile) missileSpawns.add(
                MissileSpawn(
                    tick = ticks,
                    position = Vector2(properties.get(ConstKeys.POSITION, Vector2::class)!!),
                    bossCenter = boss.body.getCenter(Vector2()),
                    angle = properties.get(ConstKeys.ANGLE, Int::class)!!,
                    blockGrace = properties.getOrDefault("${ConstKeys.BLOCK}_${ConstKeys.DELAY}", 0f, Float::class),
                    missile = entity
                )
            )
            true
        }
        every { engine.destroy(any()) } answers {
            val entity = firstArg<IGameEntity>()
            when (entity.existenceState) {
                EntityExistenceState.SPAWN_QUEUED -> {
                    entity.existenceState = EntityExistenceState.UNSPAWNED
                    for (i in queued.size - 1 downTo 0) if (queued[i].first === entity) queued.removeIndex(i)
                }

                EntityExistenceState.LIVE -> {
                    entity.existenceState = EntityExistenceState.DESTROY_QUEUED
                    destroyed.add(entity)
                }

                else -> return@answers false
            }
            entity.onDestroyQueued()
            true
        }
        services = testServices(
            engine = engine,
            assets = assets,
            audio = audio,
            players = MegaPlayers(playerCount),
            random = random
        )
        val region = AtlasRegion(texture, 0, 0, 64, 64)
        val atlas = TestAtlas { if (it.endsWith("_frozen_frozen")) null else region }
        every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
        services.levelState.worldContainer = SimpleGridWorldContainer(ConstVals.PPM)
        services.events.addListener(recorder)
        if (hardMode) services.gameState.setDifficultyMode(DifficultyMode.HARD)
        MegaEntityFactory.init(services)

        for (slot in 0 until playerCount) {
            val player = TestHealthPlayer(services)
            player.addComponent(TeleportableComponent())
            player.addComponent(PostActionMomentumComponent(0.1f, 1f, { 1f }, { true }, { false }, { false }))
            player.existenceState = EntityExistenceState.LIVE
            player.body.setCenter((3f + 2f * slot) * T, 2f * T)
            player.body.putProperty(
                key = ConstKeys.BODY_OVER_GROUND,
                p = { playersOverGround }
            )
            services.players.register(PlayerSlot(slot), player)
            players.add(player)
        }
    }

    fun dispose() {
        spawned.forEach { if (it is MegaGameEntity) MegaGameEntities.remove(it) }
        players.forEach { MegaGameEntities.remove(it) }
        spawned.clear()
        spawnLog.clear()
        pelletSpawns.clear()
        missileSpawns.clear()
        phase1Changes.clear()
        phase2Changes.clear()
        queued.clear()
        destroyed.clear()
        MegaEntityFactory.reset()
        clearAllMocks(answers = false, recordedCalls = true, childMocks = false)
    }

    fun spawnBoss() {
        boss = WilyFinalBoss(services)
        services.engine.spawn(
            entity = boss,
            spawnProps = spawnProps()
        )
        logPhase1Changes()
        logPhase2Changes()
        processSpawns()
    }

    /** Spawns the same boss instance again, as the pool does after a LEVEL_RESET destroy. */
    fun respawnBoss() {
        services.engine.spawn(boss, spawnProps())
        processSpawns()
    }

    /** Phase 1 starts its first swoop only when every player stands on the ground. */
    fun landPlayers() {
        players.forEach {
            it.body.setBodySense(
                bodySense = BodySense.FEET_ON_GROUND,
                value = true
            )
        }
    }

    fun killPhase() {
        boss.depleteHealth()
        checkPoints()
    }

    fun hitWithBullet(): Boolean {
        val shot = spawnBullet(
            position = Vector2(),
            trajectory = Vector2()
        )
        val damaged = boss.takeDamageFrom(shot)
        checkPoints()
        return damaged
    }

    /** Spawns a bullet of the first player; the rig does not move it (only the boss and Dr. Wily step). */
    fun spawnBullet(position: Vector2, trajectory: Vector2): Bullet {
        val shot = MegaEntityFactory.fetch(Bullet::class)!!
        shot.spawn(
            props(
                ConstKeys.OWNER pairTo players[0],
                ConstKeys.POSITION pairTo position,
                ConstKeys.TRAJECTORY pairTo trajectory
            )
        )
        processSpawns()
        return shot
    }

    fun untilPhaseStarts(maxSeconds: Float = 15f): Boolean {
        tick()
        return ticksUntil(maxSeconds) { boss.getCurrentHealth() == boss.getMaxHealth() }
    }

    /** Ticks until the phase 1 lazor beams are on; they turn on when the lazor attack's start pause ends. */
    fun untilLazorsOn(maxSeconds: Float = 240f) = ticksUntil(maxSeconds) { lazorsOn }

    fun untilLazorsOff(maxSeconds: Float = 20f) = ticksUntil(maxSeconds) { !lazorsOn }

    fun toPhase2() {
        spawnBoss()
        killPhase()
        check(untilPhaseStarts()) { "phase 2 did not start" }
    }

    fun toPhase3() {
        spawnBoss()
        killPhase()
        check(untilPhaseStarts()) { "phase 2 did not start" }
        killPhase()
        check(untilPhaseStarts()) { "phase 3 did not start" }
    }

    fun levelReset() {
        services.events.submitEvent(Event(EventType.LEVEL_RESET))
        tick()
    }

    fun tick() {
        processSpawns()
        val stepped = spawned.filter {
            it.existenceState.liveNow &&
                (it === boss || it is DrWily || it.isClawPart() || it.isMechFist() || it.isMechShot() || it is WilyCapsuleBarrel ||
                    it is WilyPlaneBody ||
                    it is WilyShipDebris || (stepsCannonOrbs && it is WilyCapsuleOrb))
        }
        val visuals = stepped.toList()
        val logic = if (bossHeld) stepped.filter { it !== boss } else stepped
        logic.forEach {
            val body = (it as? IBodyEntity)?.body ?: return@forEach
            body.preProcess()
            body.translate(body.physics.velocity.x * STEP, body.physics.velocity.y * STEP)
            body.postProcess()
        }
        stepFistBlocks()
        logic.forEach { entity ->
            entity.getComponent(UpdatablesComponent::class)?.updatables?.values()?.toList()?.forEach { it.update(STEP) }
        }
        visuals.forEach { entity ->
            val updatables = entity.getComponent(VisualUpdatesComponent::class)?.updatables ?: return@forEach
            for (i in 0 until updatables.size) updatables[i].update(STEP)
        }
        if (boss.existenceState.liveNow) {
            if (!animations.contains(boss)) animations.add(boss)
            animations.update(STEP)
        }
        services.events.run()
        processSpawns()
        processDestroys()
        GameObjectPools.performNextReclaim()
        if (++ticks % CLEAR_EVERY == 0) clearMocks(
            engine, audio, assets, answers = false, recordedCalls = true, childMocks = false,
            verificationMarks = false, exclusionRules = false
        )
    }

    fun ticks(seconds: Float) {
        var elapsed = 0f
        while (elapsed < seconds - STEP / 2f) {
            tick()
            elapsed += STEP
        }
    }

    fun ticksUntil(maxSeconds: Float, done: () -> Boolean): Boolean {
        var elapsed = 0f
        while (elapsed < maxSeconds) {
            if (done()) return true
            tick()
            elapsed += STEP
        }
        return done()
    }

    /** The index of the next tick; after a tick, the index of that tick is [tickIndex] - 1. */
    val tickIndex: Int
        get() = ticks

    val lazorsOn: Boolean
        get() = spawned.any { it is WilyDeathPlaneLazor && it.existenceState.liveNow && it.on }

    /** The frame of the left thruster pod's flame, or null while the pod shows no flame. */
    val leftFlameFrame: Int?
        get() {
            val animator = boss.getComponent(AnimationsComponent::class)!!
                .getAnimator(WilyFinalBoss.THRUSTER_LEFT_POD) as Animator
            return if (animator.currentKey == null) null else animator.currentAnimation?.getIndex()
        }

    val animKey: String?
        get() = (boss.getComponent(AnimationsComponent::class)!!.getAnimator(WilyFinalBoss.TAG) as Animator).currentKey

    val shipSprite: GameSprite
        get() = boss.getComponent(SpritesComponent::class)!!.sprites[WilyFinalBoss.TAG]

    /** Runs the boss's sprite pre-process and returns the ship sprite's center y minus (body center y + 0.5 tile). */
    fun drawnShipOffsetY(): Float {
        boss.getComponent(SpritesComponent::class)!!.preProcess(0f)
        val sprite = shipSprite
        return sprite.y + sprite.height / 2f - (boss.body.getCenter(Vector2()).y + 0.5f * T)
    }

    /** Runs the boss's sprite pre-process and returns the frame of the mouth glow, or -1 while it is hidden. */
    fun mouthGlowFrame(): Int {
        val sprites = boss.getComponent(SpritesComponent::class)!!
        sprites.preProcess(0f)
        val sprite = sprites.sprites[WilyFinalBoss.MOUTH_GLOW]
        return if (sprite.hidden) -1 else sprite.regionX / WilyVolleyWarmUp.GLOW_FRAME_WIDTH
    }

    /** The center of the mouth glow sprite as the last [mouthGlowFrame] placed it. */
    fun mouthGlowCenter(): Vector2 {
        val sprite = boss.getComponent(SpritesComponent::class)!!.sprites[WilyFinalBoss.MOUTH_GLOW]
        return Vector2(sprite.x + sprite.width / 2f, sprite.y + sprite.height / 2f)
    }

    fun drWilySpawns() = spawnLog.count { it is DrWily }

    fun eventsOf(type: EventType) = events.count { it.key == type }

    fun lockedByWily(player: TestHealthPlayer) = player.getComponent(LocksComponent::class)!!
        .getLockGroup(MegaLockGroup.DAMAGE).isLockedBy(MegaLockReason.WILY_FINAL_BOSS)

    fun slotSpawn(player: TestHealthPlayer) {
        player.onSpawn(
            props(
                ConstKeys.BOUNDS pairTo GameRectangle(5f * T, T, T, 1.5f * T),
                ConstKeys.DIRECTION pairTo ConstKeys.UP,
                ConstKeys.FACING pairTo ConstKeys.RIGHT
            )
        )
        player.existenceState = EntityExistenceState.LIVE
    }

    /**
     * Destroys the live shots and blasts and frees them to their pools, so that a long run reuses them and keeps a
     * small heap. The spawn logs keep their copies.
     */
    fun releaseShots() {
        for (i in 0 until spawned.size) {
            val entity = spawned[i]
            if (entity.isShot() && entity.existenceState.liveNow) services.engine.destroy(entity)
        }
        processDestroys()
        for (i in spawned.size - 1 downTo 0) {
            val entity = spawned[i]
            if (!entity.isShot() || entity.existenceState != EntityExistenceState.UNSPAWNED) continue
            spawned.removeIndex(i)
            MegaEntityFactory.free(entity as MegaGameEntity)
        }
    }

    private fun IGameEntity.isClawPart() = this is WilyCapsuleTentacle || this is WavyTentacleOfJoints ||
        this is WilyCapsuleTentacleScissor || this is WilyCapsuleTentacleJoint

    private fun IGameEntity.isMechFist() = this is WilyMechFist

    private fun IGameEntity.isMechShot() = this is WilyMechCube || this is WilyMechBurstOrb ||
        this is WilyMechBurstPiece || this is WilyMechElectricOrb || this is WilyMechPalmOrb || this is WilyMechFistWave

    /**
     * Moves the block of each fist as one world step does after the fist's body pre-process set its
     * velocity: the pre-process stores the prior position (`getPositionDelta`), then the velocity of one fixed step.
     */
    private fun stepFistBlocks() {
        val step = services.settings.performance.fixedStep
        for (i in 0 until spawned.size) {
            val block = spawned[i] as? Block ?: continue
            if (!block.existenceState.liveNow || block.getProperty(ConstKeys.OWNER) !is WilyMechFist) continue
            block.body.preProcess()
            block.body.translate(
                x = block.body.physics.velocity.x * step,
                y = block.body.physics.velocity.y * step
            )
            block.body.postProcess()
        }
    }

    /** The live phase 3 fists in spawn order. */
    fun fists(): List<WilyMechFist> =
        spawned.filter { it.isMechFist() && it.existenceState.liveNow }.distinct().map { it as WilyMechFist }

    /** Runs the fist's sprite pre-process and tells whether its sprite of [key] shows. */
    fun fistSpriteShown(fist: WilyMechFist, key: String): Boolean {
        val sprites = fist.getComponent(SpritesComponent::class)!!
        sprites.preProcess(0f)
        return sprites.sprites.containsKey(key) && !sprites.sprites[key].hidden
    }

    /** A bullet of the first player hits [fist] as the damage contact does; returns true when it hurt the fist. */
    fun hitFistWithBullet(fist: WilyMechFist): Boolean {
        val shot = spawnBullet(
            position = Vector2(),
            trajectory = Vector2()
        )
        return fist.canBeDamagedBy(shot) && fist.takeDamageFrom(shot)
    }

    /** Runs the boss's sprite pre-process and returns the sprite of [key], or null when the boss has no such sprite. */
    fun bossSprite(key: String): GameSprite? {
        val sprites = boss.getComponent(SpritesComponent::class)!!
        sprites.preProcess(0f)
        return if (sprites.sprites.containsKey(key)) sprites.sprites[key] else null
    }

    /** The frame of the phase 3 jaw plate, or null while the boss shows no plate. */
    fun jawPlateFrame(): Int? {
        val sprite = bossSprite(WilyFinalBoss.JAW_PLATE) ?: return null
        return if (sprite.hidden) null else sprite.regionX / WilyMechJawPlate.CELL_WIDTH
    }

    /** True while the boss shows the white screen flash of the phase 2 to 3 transition. */
    fun screenFlashShown(): Boolean {
        val sprite = bossSprite(WilyFinalBoss.SCREEN_FLASH) ?: return false
        return !sprite.hidden && sprite.color.a > 0f
    }

    /** The live phase 2 claws in spawn order: the left one, then the right one. */
    fun claws(): List<WilyCapsuleTentacle> =
        spawned.filter { it is WilyCapsuleTentacle && it.existenceState.liveNow }.map { it as WilyCapsuleTentacle }

    /** The live joints and scissors of the phase 2 claws: the parts that hurt Mega Man. */
    fun clawHitParts(): List<MegaGameEntity> = spawned
        .filter { (it is WilyCapsuleTentacleScissor || it is WilyCapsuleTentacleJoint) && it.existenceState.liveNow }
        .map { it as MegaGameEntity }

    fun scissors(): List<WilyCapsuleTentacleScissor> = spawned
        .filter { it is WilyCapsuleTentacleScissor && it.existenceState.liveNow }
        .map { it as WilyCapsuleTentacleScissor }

    /** How far the phase 2 cannon orb clock has run, 0 to 1 (the handler is private to the boss, so by reflection). */
    val cannonTimeRatio: Float
        get() {
            val field = WilyFinalBoss::class.java.getDeclaredField("phase2Handler")
            field.isAccessible = true
            val handler = field.get(boss)
            val method = handler.javaClass.getDeclaredMethod("getCannonTimeRatio")
            method.isAccessible = true
            return method.invoke(handler) as Float
        }

    /**
     * Lets the phase 2 cannon clock run again: the boss forgets the orbs of its last volley. The rig moves no orbs
     * unless [stepsCannonOrbs], so orbs that fly out never launch and the clock, which waits for their launch, stalls
     * after the first volley; a test of the clock calls this first.
     */
    fun idlePhase2OrbClock() {
        val field = WilyFinalBoss::class.java.getDeclaredField("phase2Handler")
        field.isAccessible = true
        val handler = field.get(boss)
        for (name in listOf("leftOrb", "rightOrb")) {
            val orb = handler.javaClass.getDeclaredField(name)
            orb.isAccessible = true
            orb.set(handler, null)
        }
        for (name in listOf("leftOrbLaunchIn", "rightOrbLaunchIn")) {
            val launchIn = handler.javaClass.getDeclaredField(name)
            launchIn.isAccessible = true
            launchIn.setFloat(handler, 0f)
        }
    }

    /** The name of the phase 2 state machine's current state. */
    val phase2State: String
        get() = (stateMachine("PHASE_2").getCurrentElement() as Enum<*>).name

    private fun IGameEntity.isShot() = this is WilyPlasmaPellet || this is HomingMissile || this is WilyPlaneBomb ||
        this is WilySwoopEruption || this is Explosion || this is Bullet

    /** The name of the phase 1 state machine's current state. */
    val phase1State: String
        get() = (phase1StateMachine().getCurrentElement() as Enum<*>).name

    /** Reads the phase 1 handler's field [name] (private to the boss, so by reflection). */
    fun phase1Field(name: String): Any? {
        val field = phase1Handler().javaClass.getDeclaredField(name)
        field.isAccessible = true
        return field.get(phase1Handler())
    }

    /** Sets the phase 1 handler's field [name] (private to the boss, so by reflection). */
    fun setPhase1Field(name: String, value: Any?) {
        val field = phase1Handler().javaClass.getDeclaredField(name)
        field.isAccessible = true
        field.set(phase1Handler(), value)
    }

    /** The phase 1 handler's `tuned` entry of [values] for the current bar and mode. */
    fun phase1Tuned(values: FloatArray): Float {
        val method = phase1Handler().javaClass.getDeclaredMethod("tuned", FloatArray::class.java)
        method.isAccessible = true
        return method.invoke(phase1Handler(), values) as Float
    }

    /** The boss's freeze rule: false while a freeze must not start. */
    fun bossCanBeFrozen(): Boolean {
        val handlerField = WilyFinalBoss::class.java.getDeclaredField("freezeHandler")
        handlerField.isAccessible = true
        val handler = handlerField.get(boss)
        val ruleField = handler.javaClass.getDeclaredField("canBeFrozen")
        ruleField.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        return (ruleField.get(handler) as () -> Boolean).invoke()
    }

    /** The sounds the boss has requested since its spawn; the rig runs no audio system, so none is drained. */
    fun soundRequests(): List<Any> {
        val requests = boss.getComponent(AudioComponent::class)!!.playSoundRequests
        return List(requests.size) { requests[it].source }
    }

    private fun phase1Handler(): Any {
        val field = WilyFinalBoss::class.java.getDeclaredField("phase1Handler")
        field.isAccessible = true
        return field.get(boss)
    }

    private fun phase1StateMachine() = stateMachine("PHASE_1")

    private fun stateMachine(phase: String): StateMachine<Any?> {
        val field = WilyFinalBoss::class.java.getDeclaredField("stateMachines")
        field.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        val machines = field.get(boss) as OrderedMap<Any, StateMachine<Any?>>
        val key = machines.orderedKeys().first { (it as Enum<*>).name == phase }
        return machines.get(key)
    }

    /** Wraps the phase 2 change callback once, so each change lands in [phase2Changes]. */
    private fun logPhase2Changes() {
        val machine = stateMachine("PHASE_2")
        val bossCallback = machine.onChangeState!!
        machine.onChangeState = { current, previous ->
            bossCallback(current, previous)
            val claws = claws()
            phase2Changes.add(
                Phase2Change(
                    tick = ticks,
                    from = (previous as Enum<*>).name,
                    to = (current as Enum<*>).name,
                    bossCenter = boss.body.getCenter(Vector2()),
                    leftTip = claws[0].getTarget(Vector2())!!,
                    leftAnchor = claws[0].getAnchor(Vector2())!!,
                    rightTip = claws[1].getTarget(Vector2())!!,
                    rightAnchor = claws[1].getAnchor(Vector2())!!
                )
            )
        }
    }

    /** Wraps the phase 1 change callback once, so each change lands in [phase1Changes]. */
    private fun logPhase1Changes() {
        val machine = phase1StateMachine()
        val bossCallback = machine.onChangeState!!
        machine.onChangeState = { current, previous ->
            bossCallback(current, previous)
            @Suppress("UNCHECKED_CAST")
            val indices = phase1Field("swoopExplosionIndices") as Array<Int>
            phase1Changes.add(
                Phase1Change(
                    tick = ticks,
                    from = (previous as Enum<*>).name,
                    to = (current as Enum<*>).name,
                    secondBar = phase1Field("inSecondBar") as Boolean,
                    comboAttack = (phase1Field("comboAttack") as Enum<*>?)?.name,
                    megaSwoopsLeft = phase1Field("megaSwoopsLeft") as Int,
                    megaBombRunsLeft = phase1Field("megaBombRunsLeft") as Int,
                    currentFlyInRow = phase1Field("currentFlyInRow") as Int,
                    currentFlyByStartCol = phase1Field("currentFlyByStartCol") as Int,
                    hoverPatternIndex = phase1Field("hoverPatternIndex") as Int,
                    swoopExplosionIndices = List(indices.size) { indices[it] }
                )
            )
        }
    }

    private fun checkPoints() {
        if (!points.contains(boss)) points.add(boss)
        points.update(0f)
    }

    fun processSpawns() {
        var count = 0
        while (!queued.isEmpty) {
            check(++count < 500) { "spawn loop: ${queued.first().first}" }
            val (entity, properties) = queued.removeIndex(0)
            if (!spawned.contains(entity, true)) spawned.add(entity)
            entity.onSpawn(properties)
            entity.existenceState = EntityExistenceState.LIVE
        }
    }

    private fun processDestroys() {
        var count = 0
        while (!destroyed.isEmpty) {
            check(++count < 500) { "destroy loop: ${destroyed.first()}" }
            val entity = destroyed.removeIndex(0)
            if (entity.existenceState != EntityExistenceState.DESTROY_QUEUED) continue
            entity.components.forEach { it.value.reset() }
            entity.onDestroy()
            entity.existenceState = EntityExistenceState.UNSPAWNED
        }
    }

    /**
     * Each key gets a place on a grid by its index, so a key added or removed moves the keys after it. The wreck's
     * landing spot (`skull_head_target`) is pinned where it was before the phase 3 fake-capsule keys left: the break-up
     * specs read the wreck's boxes while it falls toward it.
     */
    private fun spawnProps(): Properties {
        val props = props(
            ConstKeys.BOUNDS pairTo GameRectangle(7.5f * T, 7.5f * T, T, T),
            ConstKeys.ROOM pairTo RectangleMapObject(0f, 0f, 16f * T, 14f * T)
        )
        val keys = Array<String>()
        WilyFinalBoss.Phase1ConstVals.WARNING_SIGN_KEYS.forEach { keys.add(it) }
        for (i in 1..4) {
            keys.add("fly_in_start_$i")
            keys.add("fly_in_target_$i")
        }
        for (i in 1..3) keys.add("bomb_pos_$i")
        keys.addAll(
            "lazor_left_bound", "lazor_right_bound", "bomb_start_left", "bomb_start_right", "skull_head_target",
            "wily_upper_target", "wily_lower_target", "swoop_explosion_bounds"
        )
        keys.forEachIndexed { i, key -> props.put(key, RectangleMapObject((1f + i % 14) * T, (2f + i % 10) * T, T, T)) }
        props.put(
            key = "skull_head_target",
            value = RectangleMapObject(6f * T, 5f * T, T, T)
        )
        props.put(
            key = "lazor_ground_1",
            value = RectangleMapObject(0f, 0f, 16f * T, T)
        )
        ORB_SPOTS.forEachIndexed { i, spot ->
            props.put(
                key = "orb_spot_${i + 1}",
                value = RectangleMapObject((spot.x - 0.5f) * T, (spot.y - 0.5f) * T, T, T)
            )
        }
        editSpawnProps(props)
        return props
    }
}
