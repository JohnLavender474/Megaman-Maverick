package com.megaman.maverick.game.entities.bosses.reactorman

import com.badlogic.gdx.assets.AssetManager
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.AnimationsSystem
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.audio.AudioComponent
import com.maverick.game.engine.common.UtilMethods
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.random.GameRandom
import com.maverick.game.engine.common.random.SeededRandom
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.EntityExistenceState
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.players.PlayerSlot
import com.maverick.game.engine.points.PointsSystem
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.audio.MegaAudioManager
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.bosses.ReactorMan
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.hazards.TubeBeamerV2
import com.megaman.maverick.game.entities.megamanx.MegamanX
import com.megaman.maverick.game.entities.projectiles.Bullet
import com.megaman.maverick.game.entities.projectiles.ReactorShot
import com.megaman.maverick.game.entities.state.BossPhase
import com.megaman.maverick.game.entities.state.PlayPhase
import com.megaman.maverick.game.entities.state.PlayPhaseComponent
import com.megaman.maverick.game.players.MegaPlayers
import com.megaman.maverick.game.testServices
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.setBodySense
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import io.mockk.clearAllMocks
import io.mockk.clearMocks
import io.mockk.every
import io.mockk.mockk
import java.util.Random
import kotlin.math.abs

internal const val T = ConstVals.PPM.toFloat()
internal const val STEP = 1f / 60f
internal const val FLOOR = 4f * T
internal const val LEFT_WALL = 2f * T
internal const val RIGHT_WALL = 22f * T

private const val CLEAR_EVERY = 30
private const val CONTACT = 0.01f
private const val NO_ROLL = 100f
private const val BEAMER_ID_BASE = 9000

internal class NoRollRandom : GameRandom {

    private val delegate = SeededRandom(Random(0L))

    var roll = NO_ROLL
    var moveRoll = 0f

    override fun nextFloat(min: Float, max: Float) = when {
        min == 0f && max == NO_ROLL -> roll
        min == 0f && max == 1f -> moveRoll
        else -> delegate.nextFloat(min, max)
    }

    override fun nextInt(min: Int, maxInclusive: Int) = delegate.nextInt(min, maxInclusive)

    override fun nextBoolean() = delegate.nextBoolean()

    override fun <T> pick(array: Array<T>) = delegate.pick(array)

    override fun <T> pick(list: List<T>) = delegate.pick(list)

    override fun <T> pickOf(vararg values: T) = delegate.pick(values.toList())

    override fun <T> shuffle(array: Array<T>) = delegate.shuffle(array)
}

internal data class Frame(val key: String, val ballSpeeds: List<Float>, val bossVelocityY: Float) {

    val balls: Int
        get() = ballSpeeds.size
}

internal class ReactorManRig {

    val spawned = Array<IGameEntity>()
    val beamers = Array<TubeBeamerV2>()
    val random = NoRollRandom()
    val services: MegaServices
    val player: MegamanX
    val playerBody: Body
    lateinit var boss: ReactorMan

    private val queued = Array<Pair<IGameEntity, Properties>>()
    private val animations = AnimationsSystem()
    private val points = PointsSystem()
    private val engine = mockk<GameEngine>(relaxed = true)
    val audio = mockk<MegaAudioManager>(relaxed = true)
    private val assets = mockk<AssetManager>(relaxed = true)
    private val atlas = mockk<TextureAtlas>()
    private val texture = mockk<Texture>(relaxed = true)
    private var ticks = 0

    init {
        every { engine.spawn(any(), any()) } answers {
            val entity = firstArg<IGameEntity>()
            val properties = secondArg<Properties>()
            if (!entity.initialized) {
                entity.init()
                entity.initialized = true
            }
            if (!entity.canSpawn(properties)) return@answers false
            entity.existenceState = EntityExistenceState.SPAWN_QUEUED
            queued.add(entity to properties)
            true
        }
        every { engine.destroy(any()) } answers {
            firstArg<IGameEntity>().existenceState = EntityExistenceState.DESTROY_QUEUED
            true
        }
        services = testServices(
            engine = engine, assets = assets, audio = audio, players = MegaPlayers(2), random = random
        )
        every { texture.width } returns 1024
        every { texture.height } returns 1024
        every { atlas.findRegion(any()) } returns AtlasRegion(texture, 0, 0, 96, 96)
        every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
        MegaEntityFactory.init(services)

        player = MegamanX(services)
        player.existenceState = EntityExistenceState.LIVE
        player.addComponent(player.defineBodyComponent())
        player.addComponent(PlayPhaseComponent(PlayPhase.IN_PLAY))
        player.facing = Facing.RIGHT
        services.players.register(PlayerSlot(0), player)
        playerBody = player.getComponent(BodyComponent::class)!!.body
        playerBody.setBottomCenterToPoint(Vector2(4f * T, FLOOR))
    }

    fun dispose() {
        spawned.forEach { if (it is MegaGameEntity) MegaGameEntities.remove(it) }
        spawned.clear()
        beamers.clear()
        queued.clear()
        MegaEntityFactory.reset()
        clearAllMocks(answers = false, recordedCalls = true, childMocks = false)
    }

    val bossBody: Body
        get() = boss.getComponent(BodyComponent::class)!!.body

    fun spawnProps(): Properties {
        val properties = props(
            ConstKeys.BOUNDS pairTo GameRectangle(12f * T - 0.75f * T, FLOOR + 5f * T, 1.5f * T, 2f * T)
        )
        (1..ReactorManTuning.GIGA_LASER_BEAMER_COUNT).forEach { index ->
            val beamer = RectangleMapObject(LEFT_WALL + (index - 1) * T, FLOOR + 10f * T, T, T)
            beamer.properties.put(ConstKeys.ID, BEAMER_ID_BASE + index)
            properties.put("${ConstKeys.BEAMER}_$index", beamer)
        }
        return properties
    }

    fun spawnBeamers() {
        (1..ReactorManTuning.GIGA_LASER_BEAMER_COUNT).forEach { index ->
            val beamer = MegaEntityFactory.fetch(TubeBeamerV2::class)!!
            beamer.spawn(
                props(
                    ConstKeys.ID pairTo BEAMER_ID_BASE + index,
                    ConstKeys.DIRECTION pairTo "down",
                    ConstKeys.BOUNDS pairTo GameRectangle(LEFT_WALL + (index - 1) * T, FLOOR + 10f * T, T, T),
                    "${ConstKeys.CAN}_${ConstKeys.BEAM}" pairTo false
                )
            )
            beamers.add(beamer)
        }
        processSpawns()
    }

    fun spawnBoss() {
        boss = ReactorMan(services)
        boss.spawn(spawnProps()) shouldBe true
        processSpawns()
    }

    fun respawnBoss() {
        boss.destroy()
        boss.onDestroy()
        boss.spawn(spawnProps()) shouldBe true
        processSpawns()
    }

    fun startFight(respawn: Boolean = false) {
        if (respawn) respawnBoss() else spawnBoss()
        withClue("the intro") {
            ticksUntil(5f) { boss.bossComponent.phase == BossPhase.INTRO } shouldBe true
        }
        boss.bossComponent.phase = BossPhase.FIGHT
    }

    fun bullet(): Bullet {
        val shot = MegaEntityFactory.fetch(Bullet::class)!!
        shot.spawn(
            props(
                ConstKeys.OWNER pairTo player,
                ConstKeys.POSITION pairTo Vector2(),
                ConstKeys.TRAJECTORY pairTo Vector2()
            )
        )
        processSpawns()
        return shot
    }

    fun toPhase2() {
        var hits = 0
        while (boss.healthPhase == 1 && hits < 100) {
            boss.takeDamageFrom(bullet())
            hits++
        }
        boss.healthPhase shouldBe 2
    }

    fun standDuration() = UtilMethods.interpolate(
        ReactorManTuning.STAND_MIN_DUR, ReactorManTuning.STAND_MAX_DUR, boss.getHealthRatio()
    )

    fun checkPoints() {
        if (!points.contains(boss)) points.add(boss)
        points.update(0f)
    }

    fun processSpawns() {
        while (!queued.isEmpty) {
            val (entity, properties) = queued.removeIndex(0)
            spawned.add(entity)
            entity.onSpawn(properties)
            entity.existenceState = EntityExistenceState.LIVE
        }
    }

    fun tick() {
        processSpawns()
        worldStep(bossBody)
        boss.getComponent(UpdatablesComponent::class)!!.updatables.values().forEach { it.update(STEP) }
        liveBalls().forEach { ball ->
            if (ball.active) ballStep(ball.body)
            ball.getComponent(UpdatablesComponent::class)!!.updatables.values().forEach { it.update(STEP) }
        }
        for (i in 0 until beamers.size) beamers[i].getComponent(UpdatablesComponent::class)!!.updatables.values()
            .toList().forEach { it.update(STEP) }
        if (!animations.contains(boss)) animations.add(boss)
        animations.update(STEP)
        boss.getComponent(SpritesComponent::class)!!.preProcess(STEP)
        services.events.run()
        processSpawns()
        GameObjectPools.performNextReclaim()
        if (++ticks % CLEAR_EVERY == 0) clearMocks(
            texture, engine, audio, assets, answers = false, recordedCalls = true, childMocks = false,
            verificationMarks = false, exclusionRules = false
        )
    }

    private fun ballStep(body: Body) {
        body.preProcess()
        val physics = body.physics
        if (physics.gravityOn) physics.velocity.mulAdd(physics.gravity, STEP)
        body.translate(physics.velocity.x * STEP, physics.velocity.y * STEP)
    }

    private fun worldStep(body: Body) {
        body.preProcess()
        val physics = body.physics
        if (physics.gravityOn) physics.velocity.mulAdd(physics.gravity, STEP)
        physics.velocity.x = physics.velocity.x.coerceIn(-physics.velocityClamp.x, physics.velocityClamp.x)
        physics.velocity.y = physics.velocity.y.coerceIn(-physics.velocityClamp.y, physics.velocityClamp.y)
        body.translate(physics.velocity.x * STEP, physics.velocity.y * STEP)
        SENSES.forEach { body.setBodySense(it, false) }
        if (!physics.collisionOn) return
        if (body.getY() <= FLOOR) {
            body.setY(FLOOR)
            if (physics.velocity.y < 0f) physics.velocity.y = 0f
        }
        if (body.getX() <= LEFT_WALL) {
            body.setX(LEFT_WALL)
            if (physics.velocity.x < 0f) physics.velocity.x = 0f
        }
        if (body.getMaxX() >= RIGHT_WALL) {
            body.setX(RIGHT_WALL - body.getWidth())
            if (physics.velocity.x > 0f) physics.velocity.x = 0f
        }
        if (body.fixtures[FixtureType.FEET].first().isActive() && abs(body.getY() - FLOOR) < CONTACT)
            body.setBodySense(BodySense.FEET_ON_GROUND, true)
        if (body.getX() - LEFT_WALL < CONTACT) body.setBodySense(BodySense.SIDE_TOUCHING_BLOCK_LEFT, true)
        if (RIGHT_WALL - body.getMaxX() < CONTACT) body.setBodySense(BodySense.SIDE_TOUCHING_BLOCK_RIGHT, true)
    }

    fun ticksUntil(maxSeconds: Float, each: () -> Unit = {}, done: () -> Boolean): Boolean {
        var time = 0f
        while (time < maxSeconds) {
            if (done()) return true
            tick()
            each()
            time += STEP
        }
        return done()
    }

    fun record(maxSeconds: Float, done: (Array<Frame>) -> Boolean): Array<Frame> {
        val frames = Array<Frame>()
        withClue("the recorded flow ends within $maxSeconds s") {
            ticksUntil(maxSeconds, each = {
                val speeds = balls().map { it.body.physics.velocity.len() }
                frames.add(Frame(animKey!!, speeds, bossBody.physics.velocity.y))
            }) { done(frames) } shouldBe true
        }
        return frames
    }

    fun sounds(sound: SoundAsset) =
        boss.getComponent(AudioComponent::class)!!.playSoundRequests.count { it.source == sound }

    fun balls() = spawned.filterIsInstance<ReactorShot>()

    fun liveBalls() = balls().filter { it.existenceState == EntityExistenceState.LIVE }

    val animKey: String?
        get() {
            var found: Animator? = null
            boss.getComponent(AnimationsComponent::class)!!.forEachAnimator { key, _, animator ->
                if (key == ReactorMan.TAG) found = animator as Animator
            }
            return found!!.currentKey
        }

    companion object {
        private val SENSES = listOf(
            BodySense.FEET_ON_GROUND, BodySense.SIDE_TOUCHING_BLOCK_LEFT, BodySense.SIDE_TOUCHING_BLOCK_RIGHT
        )

        fun runs(frames: Array<Frame>): List<Pair<String, Int>> {
            val out = mutableListOf<Pair<String, Int>>()
            frames.forEach { frame ->
                if (out.isNotEmpty() && out.last().first == frame.key)
                    out[out.size - 1] = frame.key to out.last().second + 1
                else out.add(frame.key to 1)
            }
            return out
        }

        fun ticksOf(seconds: Float) = seconds / STEP
    }
}
