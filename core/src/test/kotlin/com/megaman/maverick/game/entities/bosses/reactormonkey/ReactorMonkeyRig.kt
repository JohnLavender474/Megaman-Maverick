package com.megaman.maverick.game.entities.bosses.reactormonkey

import com.badlogic.gdx.assets.AssetManager
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.Queue
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.AnimationsSystem
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.audio.AudioComponent
import com.maverick.game.engine.camera.CameraView
import com.maverick.game.engine.common.enums.Facing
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
import com.megaman.maverick.game.difficulty.DifficultyMode
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.bosses.ReactorMonkey
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.megamanx.MegamanX
import com.megaman.maverick.game.entities.projectiles.Bullet
import com.megaman.maverick.game.entities.projectiles.ReactorMonkeyBall
import com.megaman.maverick.game.entities.state.BossPhase
import com.megaman.maverick.game.entities.state.PlayPhase
import com.megaman.maverick.game.entities.state.PlayPhaseComponent
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.players.MegaPlayers
import com.megaman.maverick.game.testServices
import com.megaman.maverick.game.utils.GameObjectPools
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import io.mockk.clearAllMocks
import io.mockk.clearMocks
import io.mockk.every
import io.mockk.mockk
import java.util.Random

const val T = ConstVals.PPM.toFloat()
const val STEP = 1f / 60f
const val FLOOR = 1f * T
const val VIEW_TOP = 14f * T
const val MONKEY_X = 10f * T

private const val CLEAR_EVERY = 30

class MonkeyRandom : GameRandom {

    enum class Kind { FLOAT, INT, SHUFFLE }

    class Call(val kind: Kind, val min: Float, val max: Float, val value: Float)

    val calls = Array<Call>()
    val ints = Queue<Int>()
    val fractions = Queue<Float>()
    var shuffleKeepsOrder = false
    private val delegate = SeededRandom(Random(0L))

    override fun nextFloat(min: Float, max: Float): Float {
        val value = if (fractions.isEmpty) delegate.nextFloat(min, max) else min + (max - min) * fractions.removeFirst()
        calls.add(Call(Kind.FLOAT, min, max, value))
        return value
    }

    override fun nextInt(min: Int, maxInclusive: Int): Int {
        val value = if (ints.isEmpty) delegate.nextInt(min, maxInclusive) else ints.removeFirst()
        if (value !in min..maxInclusive) throw IllegalStateException("scripted $value is not in $min..$maxInclusive")
        calls.add(Call(Kind.INT, min.toFloat(), maxInclusive.toFloat(), value.toFloat()))
        return value
    }

    override fun nextBoolean() = delegate.nextBoolean()

    override fun <T> pick(array: Array<T>) = delegate.pick(array)

    override fun <T> pick(list: List<T>) = delegate.pick(list)

    override fun <T> pickOf(vararg values: T) = delegate.pick(values.toList())

    override fun <T> shuffle(array: Array<T>) {
        if (!shuffleKeepsOrder) delegate.shuffle(array)
        calls.add(Call(Kind.SHUFFLE, 0f, 0f, 0f))
    }

    fun count(kind: Kind) = calls.count { it.kind == kind }

    fun floatCalls(min: Float, max: Float) = calls.filter { it.kind == Kind.FLOAT && it.min == min && it.max == max }
}

class MonkeySpawn(val entity: IGameEntity, val props: Properties, val time: Float)

internal class ReactorMonkeyRig(hardMode: Boolean = false) {

    val random = MonkeyRandom()
    val services: MegaServices
    val player: MegamanX
    val playerBody: Body
    val spawned = Array<IGameEntity>()
    val spawnLog = Array<MonkeySpawn>()
    val destroyed = Array<IGameEntity>()
    val events = Array<Event>()
    val eventTimes = Array<Float>()
    lateinit var boss: ReactorMonkey

    var time = 0f
        private set

    private val queued = Array<Pair<IGameEntity, Properties>>()
    private val animations = AnimationsSystem()
    private val points = PointsSystem()
    private val engine = mockk<GameEngine>(relaxed = true)
    private val audio = mockk<MegaAudioManager>(relaxed = true)
    private val assets = mockk<AssetManager>(relaxed = true)
    private val atlas = mockk<TextureAtlas>()
    private val texture = mockk<Texture>(relaxed = true)
    private var ticks = 0

    private val recorder = object : IEventListener {
        override val eventKeyMask = objectSetOf<Any>(*EventType.entries.toTypedArray())

        override fun onEvent(event: Event) {
            events.add(event)
            eventTimes.add(time)
        }
    }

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
            spawnLog.add(MonkeySpawn(entity, copyOf(properties), time))
            true
        }
        every { engine.destroy(any()) } answers {
            val entity = firstArg<IGameEntity>()
            destroyed.add(entity)
            if (entity.existenceState == EntityExistenceState.SPAWN_QUEUED) {
                entity.existenceState = EntityExistenceState.UNSPAWNED
                for (i in queued.size - 1 downTo 0) if (queued[i].first === entity) queued.removeIndex(i)
            } else entity.existenceState = EntityExistenceState.DESTROY_QUEUED
            entity.onDestroyQueued()
            true
        }
        val camera = OrthographicCamera().apply {
            viewportWidth = ConstVals.VIEW_WIDTH * T
            viewportHeight = ConstVals.VIEW_HEIGHT * T
            position.set(8f * T, 7f * T, 0f)
        }
        services = testServices(
            engine = engine, assets = assets, audio = audio, players = MegaPlayers(2), random = random,
            gameCamera = CameraView(camera)
        )
        if (hardMode) services.gameState.setDifficultyMode(DifficultyMode.HARD)
        every { texture.width } returns 1024
        every { texture.height } returns 1024
        every { atlas.findRegion(any()) } returns AtlasRegion(texture, 0, 0, 64, 48)
        every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
        services.events.addListener(recorder)
        MegaEntityFactory.init(services)

        player = MegamanX(services)
        player.existenceState = EntityExistenceState.LIVE
        player.addComponent(player.defineBodyComponent())
        player.addComponent(PlayPhaseComponent(PlayPhase.IN_PLAY))
        player.addComponent(player.defineFreezeComponent())
        player.facing = Facing.RIGHT
        services.players.register(PlayerSlot(0), player)
        playerBody = player.getComponent(BodyComponent::class)!!.body
        placePlayer(4f)
    }

    fun dispose() {
        spawned.forEach { if (it is MegaGameEntity) MegaGameEntities.remove(it) }
        spawned.clear()
        spawnLog.clear()
        queued.clear()
        destroyed.clear()
        MegaEntityFactory.reset()
        clearAllMocks(answers = false, recordedCalls = true, childMocks = false)
    }

    val bossBody: Body
        get() = boss.getComponent(BodyComponent::class)!!.body

    fun placePlayer(tilesX: Float, bottomOverFloor: Float = 0f) {
        playerBody.setBottomCenterToPoint(Vector2(tilesX * T, FLOOR + bottomOverFloor * T))
    }

    fun spawnProps(): Properties =
        props(ConstKeys.BOUNDS pairTo GameRectangle(MONKEY_X - 1.75f * T, FLOOR, 3.5f * T, 5f * T))

    fun spawnBoss(props: Properties = spawnProps()) {
        boss = ReactorMonkey(services)
        boss.spawn(props) shouldBe true
        processSpawns()
    }

    fun startFight(phase2: Boolean = false, props: Properties = spawnProps()) {
        spawnBoss(props)
        enterFight()
        if (phase2) toPhase2()
    }

    fun enterFight() {
        withClue("the intro ends") {
            ticksUntil(5f) { boss.bossComponent.phase == BossPhase.INTRO } shouldBe true
        }
        boss.bossComponent.phase = BossPhase.FIGHT
    }

    fun toPhase2() {
        repeat(15) { boss.takeDamageFrom(bullet()) }
        boss.healthPhase shouldBe 2
        withClue("the Mad Beat starts") { ticksUntil(3f) { baseKey == "chest_beat" } shouldBe true }
        withClue("the Mad Beat ends") { ticksUntil(5f) { animKey == "mad_stand" } shouldBe true }
    }

    fun defeat() {
        while (boss.healthPhase < 2) boss.takeDamageFrom(bullet())
        while (!boss.defeated) {
            boss.takeDamageFrom(bullet())
            checkPoints()
        }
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

    fun processDestroys() {
        for (i in 0 until destroyed.size) {
            val entity = destroyed[i]
            if (entity.existenceState != EntityExistenceState.DESTROY_QUEUED) continue
            entity.existenceState = EntityExistenceState.UNSPAWNED
            entity.onDestroy()
        }
    }

    fun liveBalls() = spawned.filter { it is ReactorMonkeyBall && it.existenceState.liveNow }.map { it as ReactorMonkeyBall }

    fun tick() {
        processSpawns()
        val stepped = spawned.filter { it.existenceState.liveNow && (it === boss || it is ReactorMonkeyBall) }
        stepped.forEach {
            val body = (it as IBodyEntity).body
            body.preProcess()
            body.process(STEP)
            body.postProcess()
        }
        stepped.forEach { entity ->
            entity.getComponent(UpdatablesComponent::class)?.updatables?.values()?.toList()?.forEach { it.update(STEP) }
        }
        if (!animations.contains(boss)) animations.add(boss)
        animations.update(STEP)
        boss.getComponent(SpritesComponent::class)!!.preProcess(STEP)
        services.events.run()
        processSpawns()
        processDestroys()
        time += STEP
        GameObjectPools.performNextReclaim()
        if (++ticks % CLEAR_EVERY == 0) clearMocks(
            texture, engine, audio, assets, answers = false, recordedCalls = true, childMocks = false,
            verificationMarks = false, exclusionRules = false
        )
    }

    fun ticks(seconds: Float, each: () -> Unit = {}) {
        var elapsed = 0f
        while (elapsed < seconds - STEP / 2f) {
            each()
            tick()
            elapsed += STEP
        }
    }

    fun ticksUntil(maxSeconds: Float, each: () -> Unit = {}, done: () -> Boolean): Boolean {
        var elapsed = 0f
        while (elapsed < maxSeconds) {
            if (done()) return true
            each()
            tick()
            elapsed += STEP
        }
        return done()
    }

    fun secondsWhile(maxSeconds: Float = 10f, condition: () -> Boolean): Float {
        var count = 0
        while (condition() && count * STEP < maxSeconds) {
            tick()
            count++
        }
        return count * STEP
    }

    fun animator(): Animator =
        boss.getComponent(AnimationsComponent::class)!!.getAnimator(AnimationsComponent.DEFAULT_KEY) as Animator

    val animKey: String?
        get() = animator().currentKey

    val baseKey: String?
        get() = animKey?.removePrefix("mad_")?.removeSuffix("_damaged")

    fun sprite(key: Any = SpritesComponent.DEFAULT_KEY): GameSprite =
        boss.getComponent(SpritesComponent::class)!!.sprites[key]!!

    fun sounds(sound: SoundAsset, entity: IGameEntity = boss) =
        entity.getComponent(AudioComponent::class)!!.playSoundRequests.count { it.source == sound }

    fun eventsOf(type: EventType) = events.count { it.key == type }

    fun ballSpawns() = spawnLog.filter { it.entity is ReactorMonkeyBall }

    inline fun <reified E> spawnsOf() = spawnLog.filter { it.entity is E }

    fun untilKey(key: String, maxSeconds: Float = 5f) =
        withClue("reaches the key $key (now $animKey)") { ticksUntil(maxSeconds) { baseKey == key } shouldBe true }

    fun nextThrowStart(maxSeconds: Float = 5f): String {
        withClue("a throw starts (now $animKey)") {
            ticksUntil(maxSeconds) { baseKey in THROW_START_KEYS } shouldBe true
        }
        return baseKey!!
    }

    fun untilStand(maxSeconds: Float = 5f) =
        withClue("back to stand (now $animKey)") { ticksUntil(maxSeconds) { baseKey == "stand" } shouldBe true }

    private fun copyOf(properties: Properties): Properties {
        val out = Properties()
        properties.forEach { key, value -> out.put(key, if (value is Vector2) Vector2(value) else value) }
        return out
    }

    companion object {
        val THROW_START_KEYS = setOf("tell_lob", "tell_skip", "tell_fake", "throw")
    }
}
