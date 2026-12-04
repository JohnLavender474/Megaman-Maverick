package com.megaman.maverick.game.weather

import com.badlogic.gdx.maps.MapObject
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.drawables.pixels.BayerThresholds
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.doubles.shouldBeGreaterThan
import io.kotest.matchers.doubles.shouldBeLessThan
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.ints.shouldBeInRange
import io.kotest.matchers.shouldBe
import java.lang.management.ManagementFactory
import kotlin.math.sqrt

private const val PPM = ConstVals.PPM.toFloat()
private const val W = StormLayerFill.WIDTH
private const val H = StormLayerFill.HEIGHT
private const val VIEW_LEFT = 64
private const val VIEW_TOP = 224

class StormLayerFillTest : DescribeSpec({

    val zone = GameRectangle(0f, 0f, 30f * PPM, 14f * PPM)
    val floor = tileRect(0f, 0f, 30f, 1f)
    val rock = tileRect(14f, 1f, 2f, 3f)
    val fill = StormLayerFill()
    val veil = IntArray(W * H)
    val shine = IntArray(StormLayerFill.SHINE_WIDTH * StormLayerFill.SHINE_HEIGHT)
    val front = IntArray(W * H)
    val noActors = StormActorCaps(4)

    fun roomMap(vararg blocks: MapObject): StormRoomMap {
        val field = ShelterField()
        field.load(tiledMap(mapLayer(ConstKeys.BLOCKS, floor, *blocks)), zone, Facing.LEFT)
        return StormRoomMap().apply { build(field, zone, Facing.LEFT) }
    }

    fun gust(timeInGust: Float) = StormLookTime().apply { update(StormPhase.GUST, timeInGust, 1.5f, 2.5f) }

    fun kindAt(map: StormRoomMap, x: Int, y: Int): Byte {
        val row = map.top - VIEW_TOP + y
        val column = VIEW_LEFT + x - map.left
        return map.kinds[row * map.width + column]
    }

    fun threshold(x: Int, y: Int) = BayerThresholds.EIGHT[(y and 7) * 8 + (x and 7)]

    fun sunDistance(x: Int, y: Int): Float {
        val dx = x - StormLayerFill.SUN_X
        val dy = y - StormLayerFill.SUN_Y
        return sqrt(dx * dx + dy * dy)
    }

    fun gustTimes() = (0 until 125).map { it * 0.02f }

    describe("the veil") {

        it("draws nothing in calm") {
            veil.fill(7)
            front.fill(7)
            val time = StormLookTime().apply { update(StormPhase.CALM, 1f, 1.5f, 2.5f) }
            fill.fill(time, roomMap(), VIEW_LEFT, VIEW_TOP, noActors, veil, shine, front)
            fill.veilVisible.shouldBeFalse()
            fill.frontVisible.shouldBeFalse()
            veil.all { it == 7 }.shouldBeTrue()
            front.all { it == 7 }.shouldBeTrue()
        }

        it("covers the whole view at full gust except part of the capped sun core") {
            fill.fill(gust(1f), roomMap(), VIEW_LEFT, VIEW_TOP, noActors, veil, shine, front)
            fill.veilVisible.shouldBeTrue()
            var coreOff = 0
            var core = 0
            for (y in 0 until H) for (x in 0 until W) {
                val inCore = y < StormLayerFill.SUN_Y && sunDistance(x, y) <= StormLayerFill.SUN_CORE
                val on = veil[y * W + x] != StormLayerFill.CLEAR
                if (inCore) {
                    core++
                    if (!on) coreOff++
                } else withClue("veil px $x,$y") { on.shouldBeTrue() }
            }
            val share = coreOff.toDouble() / core
            share shouldBeGreaterThan 0.15
            share shouldBeLessThan 0.25
        }

        it("is dark in the calm pocket at full gust") {
            val map = roomMap(rock)
            fill.fill(gust(1f), map, VIEW_LEFT, VIEW_TOP, noActors, veil, shine, front)
            var pocket = 0
            for (y in 0 until H) for (x in 0 until W) {
                if (kindAt(map, x, y) != StormRoomMap.POCKET) continue
                pocket++
                withClue("veil px $x,$y") { veil[y * W + x] shouldBe StormLayerFill.DARK }
            }
            pocket shouldBeGreaterThan 500
        }
    }

    describe("the room map") {

        it("gives a 1-tile-tall rock a pocket 1 tile tall and 3 tiles wide") {
            val map = roomMap(tileRect(14f, 1f, 2f, 1f))
            val tilePx = StormRoomMap.NES_PX_PER_TILE
            var pocket = 0
            for (y in 0 until map.height) for (x in 0 until map.width) {
                if (map.left + x < 0 || map.kinds[y * map.width + x] != StormRoomMap.POCKET) continue
                pocket++
                withClue("pocket px $x,$y") {
                    (map.top - y - 1) / tilePx shouldBe 1
                    (map.left + x) / tilePx shouldBeInRange 11..13
                }
            }
            pocket shouldBe 3 * tilePx * tilePx
        }
    }

    describe("the front dust") {

        it("keeps an actor at most a quarter covered at a surge peak") {
            val map = roomMap()
            val actorX = 60f
            val actorY = 190f
            fun inner(x: Int, y: Int): Boolean {
                val dx = x - actorX
                val dy = (y - actorY) * StormLayerFill.ACTOR_Y_SCALE
                return dx * dx + dy * dy <= 14f * 14f
            }

            fun coverAt(time: StormLookTime, actors: StormActorCaps): Double {
                fill.fill(time, map, VIEW_LEFT, VIEW_TOP, actors, veil, shine, front)
                var on = 0
                var all = 0
                for (y in 0 until H) for (x in 0 until W) {
                    if (!inner(x, y)) continue
                    all++
                    if (front[y * W + x] != StormLayerFill.CLEAR) on++
                }
                return on.toDouble() / all
            }

            val peak = gustTimes().maxBy { coverAt(gust(it), noActors) }
            coverAt(gust(peak), noActors) shouldBeGreaterThan 0.5

            val actors = StormActorCaps(4).apply { add(actorX, actorY, 14f, 30f, 0.25f) }
            coverAt(gust(peak), actors) shouldBeLessThan 0.26
            for (y in 0 until H) for (x in 0 until W) {
                if (!inner(x, y) || front[y * W + x] == StormLayerFill.CLEAR) continue
                withClue("dust px $x,$y") { (threshold(x, y) < 0.25f).shouldBeTrue() }
            }
        }

        fun countThroughGust(map: StormRoomMap, kind: Byte, label: String): Pair<Int, Int> {
            var checked = 0
            var dustInOpen = 0
            for (time in gustTimes()) {
                fill.fill(gust(time), map, VIEW_LEFT, VIEW_TOP, noActors, veil, shine, front)
                for (y in 0 until H) for (x in 0 until W) {
                    val on = front[y * W + x] != StormLayerFill.CLEAR
                    val pixelKind = kindAt(map, x, y)
                    if (pixelKind == StormRoomMap.OPEN && on) dustInOpen++
                    if (pixelKind != kind) continue
                    checked++
                    if (on) withClue("$label px $x,$y at $time") { on.shouldBeFalse() }
                }
            }
            return checked to dustInOpen
        }

        it("leaves the calm pocket clear through the whole gust") {
            val (pocket, dustInOpen) = countThroughGust(roomMap(rock), StormRoomMap.POCKET, "pocket")
            pocket shouldBeGreaterThan 500
            dustInOpen shouldBeGreaterThan 10_000
        }

        it("leaves the block outlines clear through the whole gust") {
            val (edges, dustInOpen) = countThroughGust(roomMap(rock), StormRoomMap.BLOCK_EDGE, "block edge")
            edges shouldBeGreaterThan 500
            dustInOpen shouldBeGreaterThan 10_000
        }
    }

    describe("the fill") {

        it("makes no new objects") {
            val threads = ManagementFactory.getThreadMXBean() as com.sun.management.ThreadMXBean
            val map = roomMap(rock)
            val actors = StormActorCaps(4).apply { add(60f, 190f, 14f, 30f, 0.25f) }
            val time = StormLookTime()
            fun run(frames: Int) {
                for (frame in 0 until frames) {
                    time.update(StormPhase.GUST, frame * 0.01f, 1.5f, 2.5f)
                    fill.fill(time, map, VIEW_LEFT, VIEW_TOP, actors, veil, shine, front)
                }
            }
            run(200)
            val windows = LongArray(10) {
                val before = threads.getThreadAllocatedBytes(Thread.currentThread().id)
                run(20)
                threads.getThreadAllocatedBytes(Thread.currentThread().id) - before
            }
            withClue("bytes per window of 20 fills: ${windows.toList()}") { windows.min() shouldBe 0L }
        }
    }
})
