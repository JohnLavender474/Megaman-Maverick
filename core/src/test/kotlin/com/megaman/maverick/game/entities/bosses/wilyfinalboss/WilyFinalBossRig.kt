package com.megaman.maverick.game.entities.bosses.wilyfinalboss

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
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.EntityExistenceState
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.IEventListener
import com.maverick.game.engine.locks.LocksComponent
import com.maverick.game.engine.players.PlayerSlot
import com.maverick.game.engine.points.PointsSystem
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.audio.MegaAudioManager
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.projectiles.Bullet
import com.megaman.maverick.game.entities.special.DrWily
import com.megaman.maverick.game.entities.state.PostActionMomentumComponent
import com.megaman.maverick.game.entities.state.TeleportableComponent
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.locks.MegaLockGroup
import com.megaman.maverick.game.locks.MegaLockReason
import com.megaman.maverick.game.players.MegaPlayers
import com.megaman.maverick.game.players.TestHealthPlayer
import com.megaman.maverick.game.testServices
import io.mockk.clearAllMocks
import io.mockk.clearMocks
import io.mockk.every
import io.mockk.mockk

const val T = ConstVals.PPM.toFloat()
const val STEP = 1f / 60f

private const val CLEAR_EVERY = 30

internal class WilyFinalBossRig(playerCount: Int = 1) {

    val services: MegaServices
    val players = Array<TestHealthPlayer>()
    val spawned = Array<IGameEntity>()
    val spawnLog = Array<IGameEntity>()
    val events = Array<Event>()
    lateinit var boss: WilyFinalBoss

    private val queued = Array<Pair<IGameEntity, Properties>>()
    private val destroyed = Array<IGameEntity>()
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
            spawnLog.add(entity)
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
        services = testServices(engine = engine, assets = assets, audio = audio, players = MegaPlayers(playerCount))
        every { texture.width } returns 1024
        every { texture.height } returns 1024
        every { atlas.findRegion(any()) } returns AtlasRegion(texture, 0, 0, 64, 64)
        every { atlas.findRegion(match { it.endsWith("_frozen_frozen") }) } returns null
        every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
        services.events.addListener(recorder)
        MegaEntityFactory.init(services)

        for (slot in 0 until playerCount) {
            val player = TestHealthPlayer(services)
            player.addComponent(TeleportableComponent())
            player.addComponent(PostActionMomentumComponent(0.1f, 1f, { 1f }, { true }, { false }, { false }))
            player.existenceState = EntityExistenceState.LIVE
            player.body.setCenter((3f + 2f * slot) * T, 2f * T)
            services.players.register(PlayerSlot(slot), player)
            players.add(player)
        }
    }

    fun dispose() {
        spawned.forEach { if (it is MegaGameEntity) MegaGameEntities.remove(it) }
        players.forEach { MegaGameEntities.remove(it) }
        spawned.clear()
        spawnLog.clear()
        queued.clear()
        destroyed.clear()
        MegaEntityFactory.reset()
        clearAllMocks(answers = false, recordedCalls = true, childMocks = false)
    }

    fun spawnBoss() {
        boss = WilyFinalBoss(services)
        services.engine.spawn(boss, spawnProps())
        processSpawns()
    }

    fun killPhase() {
        boss.depleteHealth()
        checkPoints()
    }

    fun hitWithBullet(): Boolean {
        val shot = MegaEntityFactory.fetch(Bullet::class)!!
        shot.spawn(
            props(
                ConstKeys.OWNER pairTo players[0],
                ConstKeys.POSITION pairTo Vector2(),
                ConstKeys.TRAJECTORY pairTo Vector2()
            )
        )
        processSpawns()
        val damaged = boss.takeDamageFrom(shot)
        checkPoints()
        return damaged
    }

    fun untilPhaseStarts(maxSeconds: Float = 10f): Boolean {
        tick()
        return ticksUntil(maxSeconds) { boss.getCurrentHealth() == boss.getMaxHealth() }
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
        val stepped = spawned.filter { it.existenceState.liveNow && (it === boss || it is DrWily) }
        stepped.forEach {
            val body = (it as? IBodyEntity)?.body ?: return@forEach
            body.preProcess()
            body.translate(body.physics.velocity.x * STEP, body.physics.velocity.y * STEP)
            body.postProcess()
        }
        stepped.forEach { entity ->
            entity.getComponent(UpdatablesComponent::class)?.updatables?.values()?.toList()?.forEach { it.update(STEP) }
        }
        if (boss.existenceState.liveNow) {
            if (!animations.contains(boss)) animations.add(boss)
            animations.update(STEP)
        }
        services.events.run()
        processSpawns()
        processDestroys()
        if (++ticks % CLEAR_EVERY == 0) clearMocks(
            texture, engine, audio, assets, answers = false, recordedCalls = true, childMocks = false,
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

    val animKey: String?
        get() = (boss.getComponent(AnimationsComponent::class)!!.getAnimator(WilyFinalBoss.TAG) as Animator).currentKey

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

    private fun checkPoints() {
        if (!points.contains(boss)) points.add(boss)
        points.update(0f)
    }

    private fun processSpawns() {
        var count = 0
        while (!queued.isEmpty) {
            check(++count < 500) { "spawn loop: ${queued.first().first}" }
            val (entity, properties) = queued.removeIndex(0)
            spawned.add(entity)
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
        for (i in 1..2) keys.add("phase3_intro$i")
        for (i in 1..5) keys.add("phase3_spawn$i")
        keys.addAll(
            "lazor_left_bound", "lazor_right_bound", "bomb_start_left", "bomb_start_right", "skull_head_target",
            "wily_upper_target", "wily_lower_target", "low_sway_target_y", "swoop_explosion_bounds"
        )
        keys.forEachIndexed { i, key -> props.put(key, RectangleMapObject((1f + i % 14) * T, (2f + i % 10) * T, T, T)) }
        return props
    }
}
