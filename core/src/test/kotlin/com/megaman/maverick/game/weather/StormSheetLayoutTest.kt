package com.megaman.maverick.game.weather

import com.badlogic.gdx.maps.MapObject
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.ints.shouldBeLessThan
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import java.lang.management.ManagementFactory

private const val PPM = ConstVals.PPM.toFloat()
private const val TILE = StormRoomMap.NES_PX_PER_TILE
private const val W = StormSheetLayout.VIEW_WIDTH
private const val H = StormSheetLayout.VIEW_HEIGHT
private const val VIEW_LEFT = 64
private const val VIEW_TOP = -H
private const val TELEGRAPH = 1.5f
private const val GUST = 2.5f
private const val STEP = 0.05f

/** What one screen px shows of a layer: the sheet, its frame and its px, packed; 0 for nothing. */
private class LayerPixels {

    val sheets = Array<StormSheet?>(W * H) { null }
    val sources = IntArray(W * H)
    private val draws = IntArray(W * H)
    var mostDraws = 0
        private set

    /** @param viewLeft the left of the view in the world */
    fun draw(quads: StormQuads, layer: StormSheetLayer, viewLeft: Int, wind: Facing, only: StormSheet? = null) {
        sheets.fill(null)
        draws.fill(0)
        mostDraws = 0
        for (i in quads.start(layer) until quads.end(layer)) {
            val sheet = StormSheet.entries[quads.sheetOrdinal(i)]
            if (only != null && sheet != only) continue
            val left = StormRoomRects.worldLeft(quads.left(i), quads.width(i), wind) - viewLeft
            val top = quads.top(i) - VIEW_TOP
            for (y in 0 until quads.height(i)) for (x in 0 until quads.width(i)) {
                val screenX = left + x
                val screenY = top + y
                if (screenX !in 0 until W || screenY !in 0 until H) continue
                val sheetX = quads.sheetX(i) + if (wind == Facing.RIGHT) quads.width(i) - 1 - x else x
                val at = screenY * W + screenX
                sheets[at] = sheet
                sources[at] = quads.frame(i) shl 20 or ((quads.sheetY(i) + y) shl 10) or sheetX
                draws[at]++
                mostDraws = maxOf(mostDraws, draws[at])
            }
        }
    }

    fun isOn(x: Int, y: Int) = sheets[y * W + x] != null
}

class StormSheetLayoutTest : DescribeSpec({

    val zone = GameRectangle(0f, 0f, 30f * PPM, 14f * PPM)
    val floor = tileRect(0f, 0f, 30f, 1f)
    val rock = tileRect(14f, 1f, 2f, 3f)
    val layout = StormSheetLayout()
    val quads = StormQuads()
    val pixels = LayerPixels()

    class Room(val map: StormRoomMap, val rects: StormRoomRects)

    fun room(vararg blocks: MapObject, area: GameRectangle = zone, wind: Facing = Facing.LEFT): Room {
        val field = ShelterField()
        field.load(tiledMap(mapLayer(ConstKeys.BLOCKS, floor, *blocks)), area, wind)
        val map = StormRoomMap().apply { build(field, area, wind) }
        return Room(map, StormRoomRects().apply { build(map, field) })
    }

    fun look(phase: StormPhase, time: Float) = StormLookTime().apply {
        if (phase == StormPhase.CALM) startTail()
        update(phase, time, TELEGRAPH, GUST)
    }

    fun gust(time: Float) = look(StormPhase.GUST, time)

    fun layOut(
        time: StormLookTime,
        room: Room,
        viewLeft: Int = VIEW_LEFT,
        viewTop: Int = VIEW_TOP,
        margin: Int = 0,
        sunlight: Boolean = true
    ) = layout.layOut(
        time = time,
        room = room.rects,
        wind = room.map.wind,
        viewLeft = StormRoomRects.windLeft(viewLeft, viewLeft + W, room.map.wind),
        viewTop = viewTop,
        margin = margin,
        sunlightEnabled = sunlight,
        quads = quads
    )

    fun kindAt(map: StormRoomMap, x: Int, y: Int, viewLeft: Int = VIEW_LEFT) =
        map.kinds[(map.top + VIEW_TOP + y) * map.width + viewLeft + x - map.left]

    fun stormTimes(): List<StormLookTime> {
        val times = ArrayList<StormLookTime>()
        fun add(phase: StormPhase, duration: Float) {
            for (i in 0 until (duration / STEP).toInt()) times.add(look(phase, i * STEP + 0.01f))
        }
        add(StormPhase.TELEGRAPH, TELEGRAPH)
        add(StormPhase.GUST, GUST)
        add(StormPhase.CALM, StormLookTime.TAIL_DURATION)
        return times
    }

    fun sheetsOf(layer: StormSheetLayer) =
        (quads.start(layer) until quads.end(layer)).map { StormSheet.entries[quads.sheetOrdinal(it)] }.toSet()

    beforeEach {
        layout.dustFreeColumns.clear()
        layout.actorGaps.clear()
    }

    describe("the phases") {

        it("draws nothing in a calm with no gust before it, also after a storm") {
            layOut(gust(1f), room())
            quads.size shouldBeGreaterThan 0

            layOut(StormLookTime().apply { update(StormPhase.CALM, 0.2f, TELEGRAPH, GUST) }, room())

            quads.size shouldBe 0
            StormSheetLayer.entries.forEach { quads.isEmpty(it) shouldBe true }
        }

        it("brings the veil in with its edge sheet, then the front dust, and shows only loops in the full gust") {
            val room = room()
            layOut(look(StormPhase.TELEGRAPH, 0.4f), room, sunlight = false)
            sheetsOf(StormSheetLayer.VEIL) shouldBe setOf(StormSheet.VEIL_IN)
            quads.isEmpty(StormSheetLayer.FRONT) shouldBe true
            sheetsOf(StormSheetLayer.FRONT_STRIPS) shouldBe setOf(StormSheet.NEAR_STRIP)

            layOut(gust(0.05f), room, sunlight = false)
            sheetsOf(StormSheetLayer.FRONT) shouldBe setOf(StormSheet.FRONT_BLOCK, StormSheet.FRONT_IN)

            layOut(gust(1.5f), room, sunlight = false)
            sheetsOf(StormSheetLayer.VEIL) shouldBe setOf(StormSheet.VEIL_LOOP)
            sheetsOf(StormSheetLayer.BACK_STRIPS) shouldBe setOf(StormSheet.FAR_STRIP, StormSheet.MID_STRIP)
            sheetsOf(StormSheetLayer.FRONT_STRIPS) shouldBe setOf(
                StormSheet.FLOOR_SAND, StormSheet.NEAR_STRIP, StormSheet.GUST_STRIP, StormSheet.GRIT_STRIP
            )
            sheetsOf(StormSheetLayer.FRONT) shouldBe setOf(StormSheet.FRONT_LOOP, StormSheet.FRONT_BLOCK)
        }

        it("takes the veil out with its tail sheet and leaves nothing at the end of the tail") {
            val room = room()
            layOut(look(StormPhase.CALM, 0.6f), room, sunlight = false)
            sheetsOf(StormSheetLayer.VEIL) shouldBe setOf(StormSheet.VEIL_LOOP, StormSheet.VEIL_OUT)

            layOut(look(StormPhase.CALM, StormLookTime.TAIL_DURATION - 0.01f), room, sunlight = false)
            pixels.draw(quads, StormSheetLayer.FRONT, VIEW_LEFT, Facing.LEFT)
            pixels.sheets.count { it != null } shouldBe 0
        }

        it("covers the whole view with the veil from the start of the gust to its end") {
            for (time in listOf(0f, 0.5f, 2.49f)) {
                layOut(gust(time), room())
                pixels.draw(quads, StormSheetLayer.VEIL, VIEW_LEFT, Facing.LEFT)
                withClue("gust at $time") { pixels.sheets.count { it == null } shouldBe 0 }
            }
        }

        it("starts the veil tail past the view and takes it across the view within the tail") {
            val half = StormSheetLayout.RAMP / 2f
            (StormSheetLayout.veilTailAt(0f) - half >= W) shouldBe true
            (StormSheetLayout.veilTailAt(StormLookTime.TAIL_DURATION) - half <= 0f) shouldBe true
        }
    }

    describe("the loops") {

        it("shows each px of the front dust once, with no gap and no overlap at the joins, through the whole storm") {
            val room = room(rock)
            for (time in stormTimes().filter { it.frontTime > StormSheetLayout.FRONT_IN }) {
                layOut(time, room)
                val on = BooleanArray(W * H)
                for (sheet in listOf(StormSheet.FRONT_LOOP, StormSheet.FRONT_IN, StormSheet.FRONT_OUT)) {
                    pixels.draw(quads, StormSheetLayer.FRONT, VIEW_LEFT, Facing.LEFT, only = sheet)
                    for (i in on.indices) if (pixels.sheets[i] != null) {
                        if (on[i]) withClue("$sheet over another sheet at ${i % W},${i / W}, ${time.frontTime}") {
                            on[i] shouldBe false
                        }
                        on[i] = true
                    }
                }
                val dustFront = W + StormSheetLayout.EDGE - StormSheetLayout.FRONT_SPEED * (time.frontTime - 1.25f)
                if (time.tailTime > 0f) continue
                for (y in 0 until H) for (x in maxOf(dustFront.toInt(), 0) until W) {
                    if (!on[y * W + x] && isInsideDust(room.map, x, y)) withClue("hole at $x,$y, ${time.frontTime}") {
                        on[y * W + x] shouldBe true
                    }
                }
            }
        }

        it("keeps the front dust in its place in the world when the camera moves") {
            val room = room()
            layOut(gust(1.2f), room)
            pixels.draw(quads, StormSheetLayer.FRONT, VIEW_LEFT, Facing.LEFT, only = StormSheet.FRONT_LOOP)
            val before = pixels.sources.copyOf()

            layOut(gust(1.2f), room, viewLeft = VIEW_LEFT + 7)
            pixels.draw(quads, StormSheetLayer.FRONT, VIEW_LEFT + 7, Facing.LEFT, only = StormSheet.FRONT_LOOP)

            for (y in 0 until H - TILE) for (x in 0 until W - 7) if (pixels.isOn(x, y))
                if (pixels.sources[y * W + x] != before[y * W + x + 7]) withClue("px $x,$y") {
                    pixels.sources[y * W + x] shouldBe before[y * W + x + 7]
                }
        }

        it("moves each strip with the wind by whole px at its speed") {
            val room = room()
            fun sheetXAt(time: Float): Int {
                layOut(gust(time), room)
                pixels.draw(quads, StormSheetLayer.BACK_STRIPS, VIEW_LEFT, Facing.LEFT, only = StormSheet.FAR_STRIP)
                return pixels.sources[100 * W + 100] and 0x3FF
            }
            Math.floorMod(sheetXAt(1.5f) - sheetXAt(1f), StormSheet.FAR_STRIP.width) shouldBe 50
        }

        it("moves the front dust through its frames, in steps of 2 px, while its dither stays on its grid of 8 px") {
            val room = room()
            val frames = HashSet<Int>()
            for (i in 0 until 60) {
                layOut(gust(1f + i / 60f), room)
                for (q in quads.start(StormSheetLayer.FRONT) until quads.end(StormSheetLayer.FRONT)) {
                    if (quads.sheetOrdinal(q) != StormSheet.FRONT_LOOP.ordinal) continue
                    frames.add(quads.frame(q))
                    Math.floorMod(quads.sheetX(q) - quads.left(q), 8) shouldBe 0
                    Math.floorMod(quads.sheetY(q) - quads.top(q), 8) shouldBe 0
                }
            }
            frames shouldBe setOf(0, 1, 2, 3)
        }

        it("reads no px outside a sheet") {
            val room = room(rock)
            layout.actorGaps.addPlayer(x = 150f, y = -40f, radius = 22f)
            for (time in stormTimes()) {
                layOut(time, room, viewLeft = VIEW_LEFT + 3)
                for (q in 0 until quads.size) {
                    val sheet = StormSheet.entries[quads.sheetOrdinal(q)]
                    if (sheet == StormSheet.VEIL_DARK) continue
                    val isInside = quads.sheetX(q) >= 0 && quads.sheetY(q) >= 0 && quads.frame(q) < sheet.frames &&
                        quads.sheetX(q) + quads.width(q) <= sheet.width && quads.sheetY(q) + quads.height(q) <= sheet.height
                    if (!isInside) withClue("$sheet at ${time.frontTime}") { isInside shouldBe true }
                }
            }
        }
    }

    describe("the clipping") {

        val moving = listOf(StormSheetLayer.BACK_STRIPS, StormSheetLayer.FRONT_STRIPS, StormSheetLayer.FRONT)

        for (wind in listOf(Facing.LEFT, Facing.RIGHT)) it("keeps strips and front dust out of a shelter, wind $wind") {
            val room = room(rock, wind = wind)
            var sheltered = 0
            for (time in stormTimes()) {
                layOut(time, room)
                for (layer in moving) {
                    pixels.draw(quads, layer, VIEW_LEFT, wind)
                    for (y in 0 until H) for (x in 0 until W) {
                        if (kindAt(room.map, x, y) != StormRoomMap.POCKET || isPocketStep(room.map, x, y)) continue
                        sheltered++
                        if (pixels.isOn(x, y)) withClue("$layer at $x,$y, ${time.frontTime}") {
                            pixels.isOn(x, y) shouldBe false
                        }
                    }
                }
            }
            sheltered shouldBeGreaterThan 10_000
        }

        it("darkens the veil in a shelter and nowhere else in the open") {
            val room = room(rock)
            layOut(gust(1f), room)
            pixels.draw(quads, StormSheetLayer.VEIL, VIEW_LEFT, Facing.LEFT)
            var dark = 0
            for (y in 0 until H) for (x in 0 until W) {
                if (isPocketStep(room.map, x, y)) continue
                val isDark = pixels.sheets[y * W + x] == StormSheet.VEIL_DARK
                if (isDark) dark++
                val isPocket = kindAt(room.map, x, y) == StormRoomMap.POCKET
                if (isDark != isPocket) withClue("px $x,$y") { isDark shouldBe isPocket }
            }
            dark shouldBeGreaterThan 1_000
        }

        it("draws no strip over a block, and only the thin block dust inside its outline") {
            val room = room(rock)
            layOut(gust(1f), room)
            for (layer in moving) {
                pixels.draw(quads, layer, VIEW_LEFT, Facing.LEFT)
                for (y in 0 until H) for (x in 0 until W) {
                    val kind = kindAt(room.map, x, y)
                    if (kind != StormRoomMap.BLOCK && kind != StormRoomMap.BLOCK_EDGE) continue
                    val isBlockDust = pixels.sheets[y * W + x] == StormSheet.FRONT_BLOCK
                    if (pixels.isOn(x, y) != isBlockDust || isBlockDust && kind == StormRoomMap.BLOCK_EDGE)
                        withClue("$layer at $x,$y") { pixels.sheets[y * W + x] shouldBe null }
                }
            }
        }

        for (wind in listOf(Facing.LEFT, Facing.RIGHT)) it("ends every moving layer inside the zone, wind $wind") {
            val narrow = GameRectangle(6f * PPM, 0f, 12f * PPM, 14f * PPM)
            val room = room(area = narrow, wind = wind)
            for (time in stormTimes()) {
                layOut(time, room)
                for (layer in moving) for (q in quads.start(layer) until quads.end(layer)) {
                    val left = StormRoomRects.worldLeft(quads.left(q), quads.width(q), wind)
                    if (left < 6 * TILE || left + quads.width(q) > 18 * TILE) withClue("$layer, $left") { q shouldBe -1 }
                }
            }
        }

        it("draws no front strip and no front dust in a tornado column, and keeps the back strips there") {
            layout.dustFreeColumns.add(left = 150, top = -200, right = 182, bottom = -16)
            for (time in stormTimes()) {
                layOut(time, room())
                for (layer in listOf(StormSheetLayer.FRONT_STRIPS, StormSheetLayer.FRONT)) {
                    pixels.draw(quads, layer, VIEW_LEFT, Facing.LEFT)
                    for (y in 24 until 208) for (x in 86 until 118) if (pixels.isOn(x, y)) withClue("$layer $x,$y") {
                        pixels.isOn(x, y) shouldBe false
                    }
                }
            }
            layOut(gust(1f), room())
            pixels.draw(quads, StormSheetLayer.BACK_STRIPS, VIEW_LEFT, Facing.LEFT)
            pixels.isOn(100, 100) shouldBe true
        }

        it("thins the front dust over a player and over a Met, and nowhere twice") {
            layout.actorGaps.addPlayer(x = 160f, y = -100f, radius = 22f)
            layout.actorGaps.addMet(x = 260f, y = -100f, radius = 19f)
            layOut(gust(1f), room())
            pixels.draw(quads, StormSheetLayer.FRONT, VIEW_LEFT, Facing.LEFT)
            pixels.sheets[(H - 100) * W + 160 - VIEW_LEFT] shouldBe StormSheet.FRONT_THIN
            pixels.sheets[(H - 100) * W + 260 - VIEW_LEFT] shouldBe StormSheet.FRONT_BLOCK
            pixels.sheets[(H - 100) * W + 210 - VIEW_LEFT] shouldBe StormSheet.FRONT_LOOP
            pixels.mostDraws shouldBe 1
        }

        it("keeps the shine off the blocks, and draws no sun in a zone without sunlight") {
            layOut(gust(1f), room(tileRect(10f, 7f, 2f, 2f)))
            pixels.draw(quads, StormSheetLayer.SHINE, VIEW_LEFT, Facing.LEFT)
            pixels.isOn(150, 100) shouldBe true
            pixels.isOn(11 * TILE - VIEW_LEFT, H - 8 * TILE) shouldBe false

            layOut(gust(1f), room(), sunlight = false)
            quads.isEmpty(StormSheetLayer.SHINE) shouldBe true
            sheetsOf(StormSheetLayer.VEIL).contains(StormSheet.SUN_HALO) shouldNotBe true
        }
    }

    describe("the margin") {

        for (wind in listOf(Facing.LEFT, Facing.RIGHT)) it("changes no px of the view, wind $wind") {
            val room = room(rock, wind = wind)
            layout.actorGaps.addPlayer(x = if (wind == Facing.LEFT) 150f else -150f, y = -40f, radius = 22f)
            for (time in stormTimes()) for (layer in StormSheetLayer.entries) {
                layOut(time, room)
                pixels.draw(quads, layer, VIEW_LEFT, wind)
                val sheets = pixels.sheets.copyOf()
                val sources = pixels.sources.copyOf()

                layOut(time, room, margin = StormLayoutAhead.MARGIN)
                pixels.draw(quads, layer, VIEW_LEFT, wind)

                for (i in sheets.indices) {
                    val isSame = pixels.sheets[i] == sheets[i] && (sheets[i] == null || pixels.sources[i] == sources[i])
                    if (!isSame) withClue("$layer at ${i % W},${i / W}, ${time.frontTime}") { isSame shouldBe true }
                }
            }
        }

        it("fills the whole view with the veil after the camera moved by the margin to any side") {
            val margin = StormLayoutAhead.MARGIN
            for (dx in listOf(-margin, margin)) for (dy in listOf(-margin, margin)) {
                layOut(gust(1f), room(), viewLeft = VIEW_LEFT + dx, viewTop = VIEW_TOP + dy, margin = margin)
                pixels.draw(quads, StormSheetLayer.VEIL, VIEW_LEFT, Facing.LEFT)
                withClue("$dx,$dy") { pixels.sheets.count { it == null } shouldBe 0 }
            }
        }
    }

    describe("the cost") {

        it("stays under 500 quads in the full gust and under 1000 at the joins, and makes no new objects") {
            val room = room(rock)
            val times = stormTimes()
            layout.actorGaps.addPlayer(x = 150f, y = -40f, radius = 22f)
            layOut(gust(1.5f), room)
            quads.size shouldBeLessThan 500
            var most = 0
            for (time in times) {
                layOut(time, room)
                most = maxOf(most, quads.size)
            }
            most shouldBeLessThan 1000

            val threads = ManagementFactory.getThreadMXBean() as com.sun.management.ThreadMXBean
            val windows = LongArray(10) {
                val before = threads.getThreadAllocatedBytes(Thread.currentThread().id)
                for (i in 0 until times.size) layOut(times[i], room)
                threads.getThreadAllocatedBytes(Thread.currentThread().id) - before
            }
            withClue("bytes per storm: ${windows.toList()}") { windows.min() shouldBe 0L }
        }
    }
})

/** The rectangles follow a curved pocket edge in steps of [StormRoomRects.DUST_CELL] px. */
private fun isPocketStep(map: StormRoomMap, x: Int, y: Int): Boolean {
    val inPocket = map.kinds[(map.top + VIEW_TOP + y) * map.width + VIEW_LEFT + x - map.left] == StormRoomMap.POCKET
    return !allNear(map, x, y) { i -> (map.kinds[i] == StormRoomMap.POCKET) == inPocket }
}

/** True for a px of open air that is farther than one step from each ragged end of the dust. */
private fun isInsideDust(map: StormRoomMap, x: Int, y: Int) =
    allNear(map, x, y) { i -> map.stripClip[i] == StormRoomMap.STRIPS_ON }

private fun allNear(map: StormRoomMap, x: Int, y: Int, isTrue: (Int) -> Boolean): Boolean {
    val reach = StormRoomRects.DUST_CELL
    for (dy in -reach..reach) for (dx in -reach..reach) {
        val row = map.top + VIEW_TOP + y + dy
        val column = VIEW_LEFT + x + dx - map.left
        if (row !in 0 until map.height || column !in 0 until map.width) continue
        if (!isTrue(row * map.width + column)) return false
    }
    return true
}
