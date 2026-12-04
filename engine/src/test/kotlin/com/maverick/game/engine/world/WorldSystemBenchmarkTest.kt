package com.maverick.game.engine.world

import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.MockGameEntity
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.random.SeededRandom
import com.maverick.game.engine.common.shapes.GameCircle
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.diagnostics.RuntimeDiagnostics
import com.maverick.game.engine.systems.GameSystem
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.maverick.game.engine.world.body.IFixture
import com.maverick.game.engine.world.body.IFixtureType
import com.maverick.game.engine.world.body.TestFixtureType
import com.maverick.game.engine.world.collisions.StandardCollisionHandler
import com.maverick.game.engine.world.contacts.IContactFilter
import com.maverick.game.engine.world.contacts.IContactListener
import com.maverick.game.engine.world.container.SimpleGridWorldContainer
import io.kotest.core.spec.style.DescribeSpec
import java.io.File

private const val BENCHMARK_OUT_ENV = "WORLD_SYSTEM_BENCHMARK_OUT"
private const val BENCHMARK_PPM = 32
private const val BENCHMARK_FIXED_STEP = 1f / 150f
private const val BENCHMARK_DELTA = 1f / 60f
private const val ROOM_WIDTH_TILES = 64
private const val ROOM_HEIGHT_TILES = 28
private const val WARMUP_FRAMES = 300
private const val MEASURED_FRAMES = 1500
private const val RUNS = 5

private val BLOCK = TestFixtureType.F
private val BODY = TestFixtureType.TYPE1
private val FEET = TestFixtureType.TYPE2
private val DAMAGER = TestFixtureType.TYPE3
private val DAMAGEABLE = TestFixtureType.TYPE
private const val ENTITY_KEY = "entity"
private const val FILTER_KEY = "filter"

private class BenchmarkWorld(seed: Long, frozen: Boolean, diagnostics: RuntimeDiagnostics? = null) {

    private val random = SeededRandom(seed)
    private val container = SimpleGridWorldContainer(BENCHMARK_PPM)
    private val movers = ArrayList<Body>()

    private val listener = object : IContactListener {
        override fun beginContact(fixture1: IFixture, fixture2: IFixture, delta: Float) {}

        override fun continueContact(fixture1: IFixture, fixture2: IFixture, delta: Float) {}

        override fun endContact(fixture1: IFixture, fixture2: IFixture, delta: Float) {}
    }

    private val filter = object : IContactFilter {
        private val pairs = ObjectMap<IFixtureType, ObjectSet<IFixtureType>>().apply {
            put(BODY, objectSetOf(BLOCK, BODY))
            put(FEET, objectSetOf(BLOCK))
            put(DAMAGEABLE, objectSetOf(DAMAGER))
        }

        override fun shouldProceedFiltering(fixture: IFixture) = pairs.containsKey(fixture.getType())

        override fun filter(fixture1: IFixture, fixture2: IFixture): Boolean {
            if (fixture1 == fixture2) return false
            if (fixture1.properties.get(ENTITY_KEY) == fixture2.properties.get(ENTITY_KEY)) return false
            @Suppress("UNCHECKED_CAST")
            val receiver1 = fixture1.properties.get(FILTER_KEY) as ((IFixture) -> Boolean)?
            @Suppress("UNCHECKED_CAST")
            val receiver2 = fixture2.properties.get(FILTER_KEY) as ((IFixture) -> Boolean)?
            if (receiver1?.invoke(fixture2) == false || receiver2?.invoke(fixture1) == false) return false
            val type1 = fixture1.getType()
            val type2 = fixture2.getType()
            return pairs.get(type1)?.contains(type2) == true || pairs.get(type2)?.contains(type1) == true
        }
    }

    val system: GameSystem = if (frozen) TemporaryFrozenWorldSystem(
        ppm = BENCHMARK_PPM,
        fixedStep = BENCHMARK_FIXED_STEP,
        worldContainerSupplier = { container },
        contactListener = listener,
        collisionHandler = StandardCollisionHandler,
        contactFilter = filter
    ) else WorldSystem(
        ppm = BENCHMARK_PPM,
        fixedStep = BENCHMARK_FIXED_STEP,
        worldContainerSupplier = { container },
        contactListener = listener,
        collisionHandler = StandardCollisionHandler,
        contactFilter = filter,
        diagnostics = diagnostics
    )

    init {
        for (x in 0 until ROOM_WIDTH_TILES) {
            for (y in 0 until ROOM_HEIGHT_TILES) {
                val edge = x == 0 || y == 0 || x == ROOM_WIDTH_TILES - 1 || y == ROOM_HEIGHT_TILES - 1
                if (edge || random.nextInt(0, 9) < 3) addBlock(x, y)
            }
        }
        repeat(48) { addMover() }
    }

    fun frame() {
        if (random.nextInt(0, 9) == 0) {
            val body = movers[random.nextInt(0, movers.size - 1)]
            body.physics.velocity.set(random.nextFloat(-300f, 300f), random.nextFloat(-100f, 500f))
        }
        system.update(BENCHMARK_DELTA)
    }

    private fun addBlock(tileX: Int, tileY: Int) {
        val size = BENCHMARK_PPM.toFloat()
        val body = Body(BodyType.STATIC, tileX * size, tileY * size, size, size)
        body.physics.gravityOn = false
        body.addFixture(Fixture(body, BLOCK, GameRectangle(0f, 0f, size, size)))
        addEntity(body)
    }

    private fun addMover() {
        val size = BENCHMARK_PPM.toFloat()
        val x = random.nextFloat(size, (ROOM_WIDTH_TILES - 2) * size)
        val y = random.nextFloat(size, (ROOM_HEIGHT_TILES - 2) * size)
        val body = Body(BodyType.DYNAMIC, x, y, size * 0.75f, size * 1.25f)
        body.physics.gravity.set(0f, -1200f)
        body.physics.velocity.set(random.nextFloat(-200f, 200f), 0f)
        body.addFixture(Fixture(body, BODY, GameRectangle(0f, 0f, size * 0.75f, size * 1.25f)))
        body.addFixture(Fixture(body, FEET, GameRectangle(0f, 0f, size * 0.5f, 2f)))
        body.addFixture(Fixture(body, DAMAGEABLE, GameRectangle(0f, 0f, size * 0.7f, size * 1.2f)))
        body.addFixture(Fixture(body, DAMAGER, GameCircle(0f, 0f, size * 0.4f)))
        movers.add(body)
        addEntity(body)
    }

    private fun addEntity(body: Body) {
        val entity = MockGameEntity()
        body.forEachFixture { fixture -> fixture.properties.put(ENTITY_KEY, entity) }
        entity.addComponent(BodyComponent(body))
        system.add(entity)
    }
}

class WorldSystemBenchmarkTest : DescribeSpec({

    fun measureMillisPerFrame(seed: Long, frozen: Boolean): Double {
        val world = BenchmarkWorld(seed, frozen)
        repeat(WARMUP_FRAMES) { world.frame() }
        val start = System.nanoTime()
        repeat(MEASURED_FRAMES) { world.frame() }
        return (System.nanoTime() - start) / 1_000_000.0 / MEASURED_FRAMES
    }

    fun liveCountersPerFrame(seed: Long): Pair<Map<String, Double>, Int> {
        val file = File.createTempFile("world-benchmark-counters", ".txt")
        val diagnostics = RuntimeDiagnostics(file.absolutePath)
        val world = BenchmarkWorld(seed, frozen = false, diagnostics = diagnostics)
        repeat(WARMUP_FRAMES + MEASURED_FRAMES) {
            diagnostics.beginFrame()
            world.frame()
            diagnostics.endFrame()
        }
        diagnostics.dispose()
        val lines = file.readLines()
        file.delete()
        val frames = lines.count { it.startsWith("=== Frame #") }
        val sums = LinkedHashMap<String, Long>()
        lines.filter { it.startsWith("# ") }.forEach { line ->
            val name = line.removePrefix("# ").substringBefore(": ")
            sums[name] = (sums[name] ?: 0L) + line.substringAfter(": ").toLong()
        }
        return sums.mapValues { it.value.toDouble() / frames } to frames
    }

    val benchmarkOut = System.getenv(BENCHMARK_OUT_ENV)
    val name = "times the frozen and the live WorldSystem on the same seeded rooms"
    if (benchmarkOut == null) xit(name) {}
    else it(name) {
        val frozenTimes = ArrayList<Double>()
        val liveTimes = ArrayList<Double>()
        for (run in 0 until RUNS) {
            val seed = 1000L + run
            if (run % 2 == 0) {
                frozenTimes.add(measureMillisPerFrame(seed, frozen = true))
                liveTimes.add(measureMillisPerFrame(seed, frozen = false))
            } else {
                liveTimes.add(measureMillisPerFrame(seed, frozen = false))
                frozenTimes.add(measureMillisPerFrame(seed, frozen = true))
            }
        }
        val report = buildString {
            appendLine("WorldSystem benchmark: ${ROOM_WIDTH_TILES}x$ROOM_HEIGHT_TILES room, 48 movers, " +
                "$MEASURED_FRAMES frames per run, $RUNS runs (ms per frame)")
            appendLine("frozen: median ${"%.4f".format(frozenTimes.sorted()[RUNS / 2])} runs $frozenTimes")
            appendLine("live:   median ${"%.4f".format(liveTimes.sorted()[RUNS / 2])} runs $liveTimes")
            val (counters, frames) = liveCountersPerFrame(1000L)
            appendLine("live counters, mean per frame over $frames written frames of seed 1000:")
            counters.forEach { (name, value) -> appendLine("  $name: ${"%.2f".format(value)}") }
        }
        println(report)
        File(benchmarkOut).writeText(report)
    }
})
