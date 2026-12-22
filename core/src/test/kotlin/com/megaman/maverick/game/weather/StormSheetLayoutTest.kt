package com.megaman.maverick.game.weather

import com.badlogic.gdx.maps.MapObject
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.allocatedBytes
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.ints.shouldBeLessThan
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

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
            val left = StormRoomRects.worldLeft(
                windLeft = quads.left(i),
                width = quads.width(i),
                wind = wind
            ) - viewLeft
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

private val zone = GameRectangle(
    x = 0f,
    y = 0f,
    width = 30f * PPM,
    height = 14f * PPM
)
private val floor = tileRect(
    x = 0f,
    y = 0f,
    width = 30f,
    height = 1f
)
private val rock = tileRect(
    x = 14f,
    y = 1f,
    width = 2f,
    height = 3f
)

private class TestStormRoom(val map: StormRoomMap, val rects: StormRoomRects)

private fun room(vararg blocks: MapObject, area: GameRectangle = zone, wind: Facing = Facing.LEFT): TestStormRoom {
    val field = ShelterField()
    field.load(
        map = tiledMap(mapLayer(ConstKeys.BLOCKS, floor, *blocks)),
        zone = area,
        wind = wind
    )
    val map = StormRoomMap().apply {
        build(
            field = field,
            zone = area,
            wind = wind
        )
    }
    val rects = StormRoomRects().apply {
        build(
            map = map,
            field = field
        )
    }
    return TestStormRoom(
        map = map,
        rects = rects
    )
}

private fun look(phase: StormPhase, time: Float) = StormLookTime().apply {
    if (phase == StormPhase.CALM) startTail()
    update(
        phase = phase,
        timeInPhase = time,
        telegraph = TELEGRAPH,
        gust = GUST
    )
}

private fun gust(time: Float) = look(
    phase = StormPhase.GUST,
    time = time
)

private fun stormTimes(): List<StormLookTime> {
    val times = ArrayList<StormLookTime>()
    fun add(phase: StormPhase, duration: Float) {
        for (i in 0 until (duration / STEP).toInt()) {
            val look = look(
                phase = phase,
                time = i * STEP + 0.01f
            )
            times.add(look)
        }
    }
    add(
        phase = StormPhase.TELEGRAPH,
        duration = TELEGRAPH
    )
    add(
        phase = StormPhase.GUST,
        duration = GUST
    )
    add(
        phase = StormPhase.CALM,
        duration = StormLookTime.TAIL_DURATION
    )
    return times
}

private fun StormSheetLayout.layOut(
    time: StormLookTime,
    room: TestStormRoom,
    quads: StormQuads,
    viewLeft: Int = VIEW_LEFT,
    sunlight: Boolean = true
) = layOut(
    time = time,
    room = room.rects,
    wind = room.map.wind,
    viewLeft = StormRoomRects.windLeft(
        worldLeft = viewLeft,
        worldRight = viewLeft + W,
        wind = room.map.wind
    ),
    viewTop = VIEW_TOP,
    sunlightEnabled = sunlight,
    quads = quads
)

/** Each frame of one storm, with a player and a Met in it. */
internal class StormFrames : Runnable {

    private val layout = StormSheetLayout()
    private val quads = StormQuads()
    private val room = room(rock)
    private val times = stormTimes()

    override fun run() {
        for (i in 0 until times.size) {
            layout.actorGaps.clear()
            layout.actorGaps.addPlayer(
                x = 150f,
                y = -40f,
                radius = 22f
            )
            layout.actorGaps.addMet(
                x = 260f,
                y = -100f,
                radius = 19f
            )
            layout.layOut(
                time = times[i],
                room = room,
                quads = quads
            )
        }
    }
}

class StormSheetLayoutTest : DescribeSpec({

    val layout = StormSheetLayout()
    val quads = StormQuads()
    val pixels = LayerPixels()

    fun layOut(time: StormLookTime, room: TestStormRoom, viewLeft: Int = VIEW_LEFT, sunlight: Boolean = true) =
        layout.layOut(
            time = time,
            room = room,
            quads = quads,
            viewLeft = viewLeft,
            sunlight = sunlight
        )

    fun kindAt(map: StormRoomMap, x: Int, y: Int, viewLeft: Int = VIEW_LEFT) =
        map.kinds[(map.top + VIEW_TOP + y) * map.width + viewLeft + x - map.left]

    fun sheetsOf(layer: StormSheetLayer) =
        (quads.start(layer) until quads.end(layer)).map { StormSheet.entries[quads.sheetOrdinal(it)] }.toSet()

    beforeEach {
        layout.dustFreeColumns.clear()
        layout.actorGaps.clear()
    }

    describe("the phases") {

        it("draws nothing in a calm with no gust before it, also after a storm") {
            layOut(
                time = gust(1f),
                room = room()
            )
            quads.size shouldBeGreaterThan 0

            val calm = StormLookTime().apply {
                update(
                    phase = StormPhase.CALM,
                    timeInPhase = 0.2f,
                    telegraph = TELEGRAPH,
                    gust = GUST
                )
            }
            layOut(
                time = calm,
                room = room()
            )

            quads.size shouldBe 0
            StormSheetLayer.entries.forEach { quads.isEmpty(it) shouldBe true }
        }

        it("brings the veil in with its edge sheet, then the front dust, and shows only loops in the full gust") {
            val room = room()
            layOut(
                time = look(
                    phase = StormPhase.TELEGRAPH,
                    time = 0.4f
                ),
                room = room,
                sunlight = false
            )
            sheetsOf(StormSheetLayer.VEIL) shouldBe setOf(StormSheet.VEIL_IN)
            quads.isEmpty(StormSheetLayer.FRONT) shouldBe true
            sheetsOf(StormSheetLayer.FRONT_STRIPS) shouldBe setOf(StormSheet.NEAR_STRIP)

            layOut(
                time = gust(0.05f),
                room = room,
                sunlight = false
            )
            sheetsOf(StormSheetLayer.FRONT) shouldBe setOf(StormSheet.FRONT_BLOCK, StormSheet.FRONT_IN)

            layOut(
                time = gust(1.5f),
                room = room,
                sunlight = false
            )
            sheetsOf(StormSheetLayer.VEIL) shouldBe setOf(StormSheet.VEIL_LOOP)
            sheetsOf(StormSheetLayer.BACK_STRIPS) shouldBe setOf(StormSheet.FAR_STRIP, StormSheet.MID_STRIP)
            sheetsOf(StormSheetLayer.FRONT_STRIPS) shouldBe setOf(
                StormSheet.FLOOR_SAND, StormSheet.NEAR_STRIP, StormSheet.GUST_STRIP, StormSheet.GRIT_STRIP
            )
            sheetsOf(StormSheetLayer.FRONT) shouldBe setOf(StormSheet.FRONT_LOOP, StormSheet.FRONT_BLOCK)
        }

        it("takes the veil out with its tail sheet and leaves nothing at the end of the tail") {
            val room = room()
            layOut(
                time = look(
                    phase = StormPhase.CALM,
                    time = 0.6f
                ),
                room = room,
                sunlight = false
            )
            sheetsOf(StormSheetLayer.VEIL) shouldBe setOf(StormSheet.VEIL_LOOP, StormSheet.VEIL_OUT)

            layOut(
                time = look(
                    phase = StormPhase.CALM,
                    time = StormLookTime.TAIL_DURATION - 0.01f
                ),
                room = room,
                sunlight = false
            )
            pixels.draw(
                quads = quads,
                layer = StormSheetLayer.FRONT,
                viewLeft = VIEW_LEFT,
                wind = Facing.LEFT
            )
            pixels.sheets.count { it != null } shouldBe 0
        }

        it("covers the whole view with the veil from the start of the gust to its end") {
            for (time in listOf(0f, 0.5f, 2.49f)) {
                layOut(
                    time = gust(time),
                    room = room()
                )
                pixels.draw(
                    quads = quads,
                    layer = StormSheetLayer.VEIL,
                    viewLeft = VIEW_LEFT,
                    wind = Facing.LEFT
                )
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
                layOut(
                    time = time,
                    room = room
                )
                val on = BooleanArray(W * H)
                for (sheet in listOf(StormSheet.FRONT_LOOP, StormSheet.FRONT_IN, StormSheet.FRONT_OUT)) {
                    pixels.draw(
                        quads = quads,
                        layer = StormSheetLayer.FRONT,
                        viewLeft = VIEW_LEFT,
                        wind = Facing.LEFT,
                        only = sheet
                    )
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
                    val isInside = isInsideDust(
                        map = room.map,
                        x = x,
                        y = y
                    )
                    if (!on[y * W + x] && isInside) withClue("hole at $x,$y, ${time.frontTime}") {
                        on[y * W + x] shouldBe true
                    }
                }
            }
        }

        it("keeps the front dust in its place in the world when the camera moves") {
            val room = room()
            layOut(
                time = gust(1.2f),
                room = room
            )
            pixels.draw(
                quads = quads,
                layer = StormSheetLayer.FRONT,
                viewLeft = VIEW_LEFT,
                wind = Facing.LEFT,
                only = StormSheet.FRONT_LOOP
            )
            val before = pixels.sources.copyOf()

            layOut(
                time = gust(1.2f),
                room = room,
                viewLeft = VIEW_LEFT + 7
            )
            pixels.draw(
                quads = quads,
                layer = StormSheetLayer.FRONT,
                viewLeft = VIEW_LEFT + 7,
                wind = Facing.LEFT,
                only = StormSheet.FRONT_LOOP
            )

            for (y in 0 until H - TILE) for (x in 0 until W - 7) {
                val isOn = pixels.isOn(
                    x = x,
                    y = y
                )
                if (isOn && pixels.sources[y * W + x] != before[y * W + x + 7]) withClue("px $x,$y") {
                    pixels.sources[y * W + x] shouldBe before[y * W + x + 7]
                }
            }
        }

        it("moves each strip with the wind by whole px at its speed") {
            val room = room()
            fun sheetXAt(time: Float): Int {
                layOut(
                    time = gust(time),
                    room = room
                )
                pixels.draw(
                    quads = quads,
                    layer = StormSheetLayer.BACK_STRIPS,
                    viewLeft = VIEW_LEFT,
                    wind = Facing.LEFT,
                    only = StormSheet.FAR_STRIP
                )
                return pixels.sources[100 * W + 100] and 0x3FF
            }
            Math.floorMod(sheetXAt(1.5f) - sheetXAt(1f), StormSheet.FAR_STRIP.width) shouldBe 50
        }

        it("moves the front dust through its frames, in steps of 2 px, while its dither stays on its grid of 8 px") {
            val room = room()
            val frames = HashSet<Int>()
            for (i in 0 until 60) {
                layOut(
                    time = gust(1f + i / 60f),
                    room = room
                )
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
            layout.actorGaps.addPlayer(
                x = 150f,
                y = -40f,
                radius = 22f
            )
            for (time in stormTimes()) {
                layOut(
                    time = time,
                    room = room,
                    viewLeft = VIEW_LEFT + 3
                )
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
                layOut(
                    time = time,
                    room = room
                )
                for (layer in moving) {
                    pixels.draw(
                        quads = quads,
                        layer = layer,
                        viewLeft = VIEW_LEFT,
                        wind = wind
                    )
                    for (y in 0 until H) for (x in 0 until W) {
                        val kind = kindAt(
                            map = room.map,
                            x = x,
                            y = y
                        )
                        val isStep = isPocketStep(
                            map = room.map,
                            x = x,
                            y = y
                        )
                        if (kind != StormRoomMap.POCKET || isStep) continue
                        sheltered++
                        val isOn = pixels.isOn(
                            x = x,
                            y = y
                        )
                        if (isOn) withClue("$layer at $x,$y, ${time.frontTime}") { isOn shouldBe false }
                    }
                }
            }
            sheltered shouldBeGreaterThan 10_000
        }

        it("darkens the veil in a shelter and nowhere else in the open") {
            val room = room(rock)
            layOut(
                time = gust(1f),
                room = room
            )
            pixels.draw(
                quads = quads,
                layer = StormSheetLayer.VEIL,
                viewLeft = VIEW_LEFT,
                wind = Facing.LEFT
            )
            var dark = 0
            for (y in 0 until H) for (x in 0 until W) {
                val isStep = isPocketStep(
                    map = room.map,
                    x = x,
                    y = y
                )
                if (isStep) continue
                val isDark = pixels.sheets[y * W + x] == StormSheet.VEIL_DARK
                if (isDark) dark++
                val isPocket = kindAt(
                    map = room.map,
                    x = x,
                    y = y
                ) == StormRoomMap.POCKET
                if (isDark != isPocket) withClue("px $x,$y") { isDark shouldBe isPocket }
            }
            dark shouldBeGreaterThan 1_000
        }

        it("draws no strip over a block, and only the thin block dust inside its outline") {
            val room = room(rock)
            layOut(
                time = gust(1f),
                room = room
            )
            for (layer in moving) {
                pixels.draw(
                    quads = quads,
                    layer = layer,
                    viewLeft = VIEW_LEFT,
                    wind = Facing.LEFT
                )
                for (y in 0 until H) for (x in 0 until W) {
                    val kind = kindAt(
                        map = room.map,
                        x = x,
                        y = y
                    )
                    if (kind != StormRoomMap.BLOCK && kind != StormRoomMap.BLOCK_EDGE) continue
                    val isBlockDust = pixels.sheets[y * W + x] == StormSheet.FRONT_BLOCK
                    val isOn = pixels.isOn(
                        x = x,
                        y = y
                    )
                    if (isOn != isBlockDust || isBlockDust && kind == StormRoomMap.BLOCK_EDGE)
                        withClue("$layer at $x,$y") { pixels.sheets[y * W + x] shouldBe null }
                }
            }
        }

        for (wind in listOf(Facing.LEFT, Facing.RIGHT)) it("ends every moving layer inside the zone, wind $wind") {
            val narrow = GameRectangle(
                x = 6f * PPM,
                y = 0f,
                width = 12f * PPM,
                height = 14f * PPM
            )
            val room = room(area = narrow, wind = wind)
            for (time in stormTimes()) {
                layOut(
                    time = time,
                    room = room
                )
                for (layer in moving) for (q in quads.start(layer) until quads.end(layer)) {
                    val left = StormRoomRects.worldLeft(
                        windLeft = quads.left(q),
                        width = quads.width(q),
                        wind = wind
                    )
                    if (left < 6 * TILE || left + quads.width(q) > 18 * TILE) withClue("$layer, $left") { q shouldBe -1 }
                }
            }
        }

        it("draws no front strip and no front dust in a tornado column, and keeps the back strips there") {
            layout.dustFreeColumns.add(
                left = 150,
                top = -200,
                right = 182,
                bottom = -16
            )
            for (time in stormTimes()) {
                layOut(
                    time = time,
                    room = room()
                )
                for (layer in listOf(StormSheetLayer.FRONT_STRIPS, StormSheetLayer.FRONT)) {
                    pixels.draw(
                        quads = quads,
                        layer = layer,
                        viewLeft = VIEW_LEFT,
                        wind = Facing.LEFT
                    )
                    for (y in 24 until 208) for (x in 86 until 118) {
                        val isOn = pixels.isOn(
                            x = x,
                            y = y
                        )
                        if (isOn) withClue("$layer $x,$y") { isOn shouldBe false }
                    }
                }
            }
            layOut(
                time = gust(1f),
                room = room()
            )
            pixels.draw(
                quads = quads,
                layer = StormSheetLayer.BACK_STRIPS,
                viewLeft = VIEW_LEFT,
                wind = Facing.LEFT
            )
            pixels.isOn(
                x = 100,
                y = 100
            ) shouldBe true
        }

        it("thins the front dust over a player and over a Met, and nowhere twice") {
            layout.actorGaps.addPlayer(
                x = 160f,
                y = -100f,
                radius = 22f
            )
            layout.actorGaps.addMet(
                x = 260f,
                y = -100f,
                radius = 19f
            )
            layOut(
                time = gust(1f),
                room = room()
            )
            pixels.draw(
                quads = quads,
                layer = StormSheetLayer.FRONT,
                viewLeft = VIEW_LEFT,
                wind = Facing.LEFT
            )
            pixels.sheets[(H - 100) * W + 160 - VIEW_LEFT] shouldBe StormSheet.FRONT_THIN
            pixels.sheets[(H - 100) * W + 260 - VIEW_LEFT] shouldBe StormSheet.FRONT_BLOCK
            pixels.sheets[(H - 100) * W + 210 - VIEW_LEFT] shouldBe StormSheet.FRONT_LOOP
            pixels.mostDraws shouldBe 1
        }

        it("keeps the shine off the blocks, and draws no sun in a zone without sunlight") {
            val block = tileRect(
                x = 10f,
                y = 7f,
                width = 2f,
                height = 2f
            )
            layOut(
                time = gust(1f),
                room = room(block)
            )
            pixels.draw(
                quads = quads,
                layer = StormSheetLayer.SHINE,
                viewLeft = VIEW_LEFT,
                wind = Facing.LEFT
            )
            pixels.isOn(
                x = 150,
                y = 100
            ) shouldBe true
            pixels.isOn(
                x = 11 * TILE - VIEW_LEFT,
                y = H - 8 * TILE
            ) shouldBe false

            layOut(
                time = gust(1f),
                room = room(),
                sunlight = false
            )
            quads.isEmpty(StormSheetLayer.SHINE) shouldBe true
            sheetsOf(StormSheetLayer.VEIL).contains(StormSheet.SUN_HALO) shouldNotBe true
        }
    }

    describe("the cost") {

        it("stays under 500 quads in the full gust and under 1000 at the joins") {
            val room = room(rock)
            val times = stormTimes()
            layout.actorGaps.addPlayer(
                x = 150f,
                y = -40f,
                radius = 22f
            )
            layOut(
                time = gust(1.5f),
                room = room
            )
            quads.size shouldBeLessThan 500
            var most = 0
            for (time in times) {
                layOut(
                    time = time,
                    room = room
                )
                most = maxOf(most, quads.size)
            }
            most shouldBeLessThan 1000
        }

        it("makes no new objects in a storm") {
            allocatedBytes(StormFrames::class) shouldBe 0L
        }
    }
})

/** The rectangles follow a curved pocket edge in steps of [StormRoomRects.DUST_CELL] px. */
private fun isPocketStep(map: StormRoomMap, x: Int, y: Int): Boolean {
    val inPocket = map.kinds[(map.top + VIEW_TOP + y) * map.width + VIEW_LEFT + x - map.left] == StormRoomMap.POCKET
    return !allNear(
        map = map,
        x = x,
        y = y
    ) { i -> (map.kinds[i] == StormRoomMap.POCKET) == inPocket }
}

/** True for a px of open air that is farther than one step from each ragged end of the dust. */
private fun isInsideDust(map: StormRoomMap, x: Int, y: Int) =
    allNear(
        map = map,
        x = x,
        y = y
    ) { i -> map.stripClip[i] == StormRoomMap.STRIPS_ON }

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
