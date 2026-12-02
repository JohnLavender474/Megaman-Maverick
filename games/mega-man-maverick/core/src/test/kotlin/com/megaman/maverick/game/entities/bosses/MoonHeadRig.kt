package com.megaman.maverick.game.entities.bosses

import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.random.GameRandom
import com.maverick.game.engine.common.random.SeededRandom
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.IEventListener
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.ConstKeys
import com.maverick.game.engine.difficulty.DifficultyMode
import com.megaman.maverick.game.entities.projectiles.Asteroid
import com.maverick.game.engine.events.EventType
import com.maverick.game.engine.world.body.BodySense
import com.maverick.game.engine.world.body.setBodySense
import io.mockk.every
import io.mockk.mockk
import java.util.Random
import com.maverick.game.engine.entities.bosses.BOSS_RIG_PPM
import com.maverick.game.engine.entities.bosses.BossRig

private const val T = BOSS_RIG_PPM

const val MOON_FIRST_X = 10f
const val MOON_FIRST_Y = 10f
val MOON_ARENA = GameRectangle(0f, 0f, 20f * T, 16f * T)

private val MOON_REGION_NAMES = listOf("dark", "awaken", "angry", "shoot", "crumble", "cracked")
    .flatMap { listOf(it, "${it}_p2") }.filter { it != "dark_p2" }.map { "${MoonHead.TAG}/$it" }

private fun regionTexture(): Texture {
    val texture = mockk<Texture>(relaxed = true)
    every { texture.width } returns 1024
    every { texture.height } returns 1024
    return texture
}

private val sharedTexture = regionTexture()

val moonTextures: Map<String, Texture> = MOON_REGION_NAMES.associateWith { regionTexture() }

fun fallSpawnCenter(index: Int) = Vector2((2f * index + 3f) * T, 14.5f * T)

private fun box(x: Float, y: Float, width: Float, height: Float) =
    RectangleMapObject(x * T, y * T, width * T, height * T)

enum class MoonAttack { VOLLEY, SPREAD, SLAM }

data class MoonAttackStart(val wake: Int, val attack: MoonAttack, val time: Float)

class ScriptedRandom(seed: Long = 0L) : GameRandom {

    private val seeded = SeededRandom(Random(seed))

    var roll: Float? = 0.99f
    var pickIndex: Int? = 0

    override fun nextInt(min: Int, maxInclusive: Int) = seeded.nextInt(min, maxInclusive)

    override fun nextFloat(min: Float, max: Float): Float {
        val roll = roll ?: return seeded.nextFloat(min, max)
        return min + (max - min) * roll
    }

    override fun nextBoolean() = seeded.nextBoolean()

    override fun <T> pick(array: Array<T>): T = pickIndex?.let { array[minOf(it, array.size - 1)] } ?: seeded.pick(array)

    override fun <T> pick(list: List<T>): T = pickIndex?.let { list[minOf(it, list.size - 1)] } ?: seeded.pick(list)

    override fun <T> pickOf(vararg values: T): T =
        pickIndex?.let { values[minOf(it, values.size - 1)] } ?: seeded.pickOf(*values)

    override fun <T> shuffle(array: Array<T>) = seeded.shuffle(array)
}

class MoonHeadRig(val random: ScriptedRandom = ScriptedRandom(), hard: Boolean = false) {

    val rig = BossRig(random)
    val services get() = rig.services
    val head = MoonHead(rig.services)
    val stuns = mutableListOf<Event>()
    val keys = mutableListOf<String>()
    val attacks = mutableListOf<MoonAttackStart>()
    val shootEnds = mutableListOf<Float>()
    var wakes = 0
        private set
    var time = 0f
        private set
    var follow: Vector2? = null

    private val atlas = mockk<TextureAtlas>()
    private var dropping = false

    private val stunRecorder = object : IEventListener {
        override val eventKeyMask = objectSetOf<Any>(EventType.STUN_PLAYER)

        override fun onEvent(event: Event) {
            stuns.add(event)
        }
    }

    init {
        every { atlas.findRegion(any()) } answers {
            AtlasRegion(moonTextures[firstArg<String>()] ?: sharedTexture, 0, 0, 64, 64)
        }
        every { atlas.findRegion(any(), any()) } returns AtlasRegion(sharedTexture, 0, 0, 64, 64)
        every { rig.services.assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
        if (hard) services.gameState.setDifficultyMode(DifficultyMode.HARD)
        services.events.addListener(stunRecorder)
    }

    fun spawnProps(fallSpawns: Int = 6): Properties {
        val spawnProps = props(
            ConstKeys.AREA pairTo box(5f, 6f, 10f, 6f),
            ConstKeys.FIRST pairTo box(MOON_FIRST_X - 0.5f, MOON_FIRST_Y - 0.5f, 1f, 1f),
            ConstKeys.MINI pairTo true
        )
        for (i in 1..fallSpawns) {
            val center = fallSpawnCenter(i)
            spawnProps.put("fall_spawn_$i", RectangleMapObject(center.x - T / 2f, center.y - T / 2f, T, T))
        }
        return spawnProps
    }

    fun spawn(fallSpawns: Int = 6) {
        head.spawn(spawnProps(fallSpawns))
        rig.processSpawns()
    }

    fun placePlayer(tilesX: Float, tilesY: Float) =
        rig.playerBody.setCenter((MOON_FIRST_X + tilesX) * T, (MOON_FIRST_Y + tilesY) * T)

    fun setHealth(health: Int) {
        head.setHealth(health)
        rig.checkPoints(head)
        rig.runEvents()
    }

    val body: Body get() = head.getComponent(BodyComponent::class)!!.body

    val animator get() = head.animationsComponent.getAnimator(AnimationsComponent.DEFAULT_KEY) as Animator

    fun animation(key: String) = animator.animations[key] as Animation

    fun key() = animator.keySupplier(null)!!

    fun center(): Vector2 = body.getCenter(Vector2())

    fun bounds(): GameRectangle = body.getBounds(GameRectangle())

    fun asteroidRequests() = asteroidsRequested().size

    fun asteroidsRequested(): List<Pair<Asteroid, Properties>> {
        val out = mutableListOf<Pair<Asteroid, Properties>>()
        rig.spawned.forEach { if (it is Asteroid) out.add(it to rig.spawnProps[it]!!) }
        rig.queued.forEach { (entity, spawnProps) -> if (entity is Asteroid) out.add(entity to spawnProps) }
        return out
    }

    fun queuedOf(type: Class<*>) = rig.queued.filter { type.isInstance(it.first) }

    private fun insideArena(bounds: GameRectangle) = bounds.getX() >= MOON_ARENA.getX() &&
        bounds.getMaxX() <= MOON_ARENA.getMaxX() && bounds.getY() >= MOON_ARENA.getY() &&
        bounds.getMaxY() <= MOON_ARENA.getMaxY()

    fun step() {
        follow?.let { rig.playerBody.setCenter(center().add(it.x * T, it.y * T)) }
        body.setBodySense(BodySense.BODY_TOUCHING_BLOCK, !insideArena(bounds()))
        val before = center()
        val previous = keys.lastOrNull()
        val requests = asteroidRequests()
        rig.tick()
        rig.runEvents()
        time += rig.step
        val key = key()
        keys.add(key)
        val after = center()
        if (key.startsWith("awaken") && previous?.startsWith("awaken") != true) wakes++
        if (key.startsWith("shoot") && previous?.startsWith("shoot") != true) {
            val attack = if (asteroidRequests() - requests == 3) MoonAttack.SPREAD else MoonAttack.VOLLEY
            attacks.add(MoonAttackStart(wakes, attack, time))
        }
        if (previous?.startsWith("shoot") == true && !key.startsWith("shoot")) shootEnds.add(time)
        val drop = key.startsWith("angry") && after.x == before.x && after.y < before.y
        if (drop && !dropping) attacks.add(MoonAttackStart(wakes, MoonAttack.SLAM, time))
        dropping = drop
    }

    fun stepFor(seconds: Float) {
        val end = time + seconds
        while (time < end - 1e-4f) step()
    }

    fun stepUntil(maxSeconds: Float, done: () -> Boolean): Boolean {
        val end = time + maxSeconds
        while (time < end) {
            if (done()) return true
            step()
        }
        return done()
    }

    fun attacksOf(wake: Int) = attacks.filter { it.wake == wake }.map { it.attack }

    fun dispose() = rig.dispose()
}
