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
    val pixels = StormLayerPixels()
    val veil = pixels.veil
    val front = pixels.front
    val backStrips = pixels.backStrips
    val frontStrips = pixels.frontStrips
    val noActors = StormActorCaps(4)
    val noColumns = StormColumns(4)
    val blankArt = stripArt()

    fun roomMapIn(area: GameRectangle, vararg blocks: MapObject): StormRoomMap {
        val field = ShelterField()
        field.load(tiledMap(mapLayer(ConstKeys.BLOCKS, floor, *blocks)), area, Facing.LEFT)
        return StormRoomMap().apply { build(field, area, Facing.LEFT) }
    }

    fun roomMap(vararg blocks: MapObject) = roomMapIn(zone, *blocks)

    val floatingLee = tileRect(6f, 6f, 3f, 2f, name = ShelterField.LEE)

    fun roomMapWithLee(lee: MapObject): StormRoomMap {
        val field = ShelterField()
        field.load(
            map = tiledMap(mapLayer(ConstKeys.BLOCKS, floor), mapLayer(ConstKeys.STORM_SHELTER, lee)),
            zone = zone,
            wind = Facing.LEFT
        )
        return StormRoomMap().apply {
            build(
                field = field,
                zone = zone,
                wind = Facing.LEFT
            )
        }
    }

    fun levelAtWorld(map: StormRoomMap, worldX: Int, worldY: Int) =
        map.shelterLevels[(map.top - 1 - worldY) * map.width + worldX - map.left].toInt() and 0xFF

    fun levelAt(map: StormRoomMap, x: Int, y: Int): Int {
        val row = map.top - VIEW_TOP + y
        val column = VIEW_LEFT + x - map.left
        return map.shelterLevels[row * map.width + column].toInt() and 0xFF
    }

    fun shelteredAt(map: StormRoomMap, x: Int, y: Int): Boolean {
        val row = map.top - VIEW_TOP + y
        val column = VIEW_LEFT + x - map.left
        val level = levelAt(map, x, y) / StormRoomMap.FULL_FACTOR.toFloat()
        return level > BayerThresholds.EIGHT[(row and 7) * 8 + (column and 7)]
    }

    val allArt = stripArt(
        far = FAR_COLOR, mid = MID_COLOR, near = NEAR_COLOR, gust = GUST_COLOR, grit = GRIT_COLOR, sheet = SHEET_COLOR
    )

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
            fill.fill(time, roomMap(), VIEW_LEFT, VIEW_TOP, noActors, noColumns, blankArt, pixels)
            fill.veilVisible.shouldBeFalse()
            fill.frontVisible.shouldBeFalse()
            veil.all { it == 7 }.shouldBeTrue()
            front.all { it == 7 }.shouldBeTrue()
        }

        it("covers the whole view at full gust except part of the capped sun core") {
            fill.fill(gust(1f), roomMap(), VIEW_LEFT, VIEW_TOP, noActors, noColumns, blankArt, pixels)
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

        it("is dark wherever the map shelters it at full gust") {
            val map = roomMap(rock)
            fill.fill(gust(1f), map, VIEW_LEFT, VIEW_TOP, noActors, noColumns, blankArt, pixels)
            var sheltered = 0
            for (y in 0 until H) for (x in 0 until W) {
                if (!shelteredAt(map, x, y)) continue
                sheltered++
                withClue("veil px $x,$y") { veil[y * W + x] shouldBe StormLayerFill.DARK }
            }
            sheltered shouldBeGreaterThan 500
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

        it("shelters a pocket fully at the rock face and on the floor") {
            val map = roomMap(rock)
            val face = 14 * StormRoomMap.NES_PX_PER_TILE
            val floorTop = StormRoomMap.NES_PX_PER_TILE
            map.kindAtWorld(face * 2f, (floorTop + 24) * 2f) shouldBe StormRoomMap.BLOCK_EDGE
            levelAtWorld(map, face - 1, floorTop + 24) shouldBe StormRoomMap.FULL_FACTOR
            levelAtWorld(map, face - 1, floorTop) shouldBe StormRoomMap.FULL_FACTOR
            levelAtWorld(map, face - 20, floorTop) shouldBe StormRoomMap.FULL_FACTOR
        }

        it("ramps the shelter over 4 px each side of an open-air edge of a floating lee") {
            val map = roomMapWithLee(floatingLee)
            val column = 120
            val bottom = 6 * StormRoomMap.NES_PX_PER_TILE
            val levels = (bottom - 5 until bottom + 5).map { levelAtWorld(map, column, it) }
            levels shouldBe listOf(0, 16, 48, 80, 112, 143, 175, 207, 239, 255)
            map.kindAtWorld(column * 2f, bottom * 2f) shouldBe StormRoomMap.POCKET
            map.kindAtWorld(column * 2f, (bottom - 1) * 2f) shouldBe StormRoomMap.OPEN
        }

        it("leaves the far-end ramp of a pocket out of the shelter band") {
            val map = roomMap(rock)
            val farEnd = 11 * StormRoomMap.NES_PX_PER_TILE
            val floorTop = StormRoomMap.NES_PX_PER_TILE
            var ramp = 0
            for (i in 0 until map.width * map.height) {
                val inRamp = map.kinds[i] == StormRoomMap.OPEN &&
                    (map.factors[i].toInt() and 0xFF) < StormRoomMap.FULL_FACTOR
                if (!inRamp) continue
                ramp++
                withClue("ramp cell $i") { (map.shelterLevels[i].toInt() and 0xFF) shouldBe 0 }
            }
            ramp shouldBeGreaterThan 100
            map.kindAtWorld(farEnd * 2f, floorTop * 2f) shouldBe StormRoomMap.POCKET
            levelAtWorld(map, farEnd, floorTop) shouldBe StormRoomMap.FULL_FACTOR
            levelAtWorld(map, farEnd, floorTop + 10) shouldBe StormRoomMap.FULL_FACTOR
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
                fill.fill(time, map, VIEW_LEFT, VIEW_TOP, actors, noColumns, blankArt, pixels)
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

        it("uses the capped density for the shade of surviving dust in the actor's outer ring") {
            val actors = StormActorCaps(1)
            actors.add(
                x = 60f,
                y = 190f,
                innerRadius = 14f,
                outerRadius = 30f,
                cap = 0.25f
            )
            fill.fill(
                time = gust(0.18f),
                map = roomMap(),
                viewLeft = VIEW_LEFT,
                viewTop = VIEW_TOP,
                actors = actors,
                columns = noColumns,
                art = blankArt,
                pixels = pixels
            )
            front[158 * W + 69] shouldBe StormLayerFill.MID
        }

        fun countThroughGust(map: StormRoomMap, label: String, checks: (Int, Int) -> Boolean): Pair<Int, Int> {
            var checked = 0
            var dustInOpen = 0
            for (time in gustTimes()) {
                fill.fill(gust(time), map, VIEW_LEFT, VIEW_TOP, noActors, noColumns, blankArt, pixels)
                for (y in 0 until H) for (x in 0 until W) {
                    val on = front[y * W + x] != StormLayerFill.CLEAR
                    val pixelKind = kindAt(map, x, y)
                    if (pixelKind == StormRoomMap.OPEN && on) dustInOpen++
                    if (!checks(x, y)) continue
                    checked++
                    if (on) withClue("$label px $x,$y at $time") { on.shouldBeFalse() }
                }
            }
            return checked to dustInOpen
        }

        it("leaves the sheltered pocket px clear through the whole gust") {
            val map = roomMap(rock)
            val (pocket, dustInOpen) = countThroughGust(map, "pocket") { x, y ->
                kindAt(map, x, y) == StormRoomMap.POCKET && shelteredAt(map, x, y)
            }
            pocket shouldBeGreaterThan 500
            dustInOpen shouldBeGreaterThan 10_000
        }

        it("leaves the block outlines clear through the whole gust") {
            val map = roomMap(rock)
            val (edges, dustInOpen) = countThroughGust(map, "block edge") { x, y ->
                kindAt(map, x, y) == StormRoomMap.BLOCK_EDGE
            }
            edges shouldBeGreaterThan 500
            dustInOpen shouldBeGreaterThan 10_000
        }
    }

    describe("the strips") {

        fun isBlockOrSheltered(map: StormRoomMap, x: Int, y: Int): Boolean {
            val kind = kindAt(map, x, y)
            return kind == StormRoomMap.BLOCK || kind == StormRoomMap.BLOCK_EDGE || shelteredAt(map, x, y)
        }

        it("draws no strip in a block cell or a sheltered px, and draws them in the open") {
            val map = roomMap(rock)
            fill.fill(gust(1f), map, VIEW_LEFT, VIEW_TOP, noActors, noColumns, allArt, pixels)
            var clipped = 0
            var open = 0
            for (y in 0 until H) for (x in 0 until W) {
                val i = y * W + x
                if (isBlockOrSheltered(map, x, y)) {
                    clipped++
                    withClue("strip px $x,$y") {
                        backStrips[i] shouldBe StormLayerFill.CLEAR
                        frontStrips[i] shouldBe StormLayerFill.CLEAR
                    }
                } else if (backStrips[i] != StormLayerFill.CLEAR && frontStrips[i] != StormLayerFill.CLEAR) open++
            }
            clipped shouldBeGreaterThan 2_000
            open shouldBeGreaterThan 20_000
        }

        it("ends the strips 0, 4 or 8 px past the far end of a pocket, per band of 8 rows, never inside") {
            val map = roomMap(rock)
            val farEnd = 11 * StormRoomMap.NES_PX_PER_TILE - map.left
            val extras = HashSet<Int>()
            var rows = 0
            for (y in 0 until map.height) {
                val row = y * map.width
                if (map.kinds[row + farEnd] != StormRoomMap.POCKET) continue
                if ((map.shelterLevels[row + farEnd].toInt() and 0xFF) < StormRoomMap.FULL_FACTOR) continue
                rows++
                withClue("pocket px $farEnd,$y") { map.stripClip[row + farEnd] shouldBe StormRoomMap.STRIPS_OFF }
                var extra = 0
                while (map.stripClip[row + farEnd - 1 - extra] == StormRoomMap.STRIPS_OFF) extra++
                withClue("row $y") { (extra in setOf(0, 4, 8)).shouldBeTrue() }
                extras.add(extra)
                val bandRow = y + Math.floorMod(map.top - y, StormRoomMap.BAND_ROWS)
                val bandIndex = bandRow * map.width + farEnd
                if (bandRow < map.height && map.kinds[bandIndex] == StormRoomMap.POCKET &&
                    (map.shelterLevels[bandIndex].toInt() and 0xFF) == StormRoomMap.FULL_FACTOR
                ) {
                    var bandExtra = 0
                    while (map.stripClip[bandRow * map.width + farEnd - 1 - bandExtra] == StormRoomMap.STRIPS_OFF)
                        bandExtra++
                    withClue("row $y, band row $bandRow") { extra shouldBe bandExtra }
                }
            }
            rows shouldBeGreaterThan 16
            (extras.size >= 2).shouldBeTrue()
        }

        it("dithers the strips over the band of a floating lee, fixed in the world when the view scrolls") {
            val map = roomMapWithLee(floatingLee)
            fun bandStrips(viewLeft: Int): Map<Pair<Int, Int>, Boolean> {
                fill.fill(gust(1f), map, viewLeft, VIEW_TOP, noActors, noColumns, allArt, pixels)
                val drawn = HashMap<Pair<Int, Int>, Boolean>()
                for (y in 0 until H) for (x in 0 until W) {
                    val worldX = viewLeft + x
                    val level = levelAtWorld(map, worldX, VIEW_TOP - 1 - y)
                    if (level == 0 || level == StormRoomMap.FULL_FACTOR) continue
                    drawn[worldX to y] = frontStrips[y * W + x] != StormLayerFill.CLEAR
                }
                return drawn
            }
            val drawn = bandStrips(VIEW_LEFT)
            drawn.size shouldBeGreaterThan 500
            for ((place, on) in drawn) {
                val (worldX, y) = place
                withClue("band px $worldX,$y") { on shouldBe !shelteredAt(map, worldX - VIEW_LEFT, y) }
            }
            drawn.values.count { it } shouldBeGreaterThan 100
            drawn.values.count { !it } shouldBeGreaterThan 100
            val shifted = bandStrips(VIEW_LEFT + 3)
            var shared = 0
            for ((place, on) in shifted) {
                val old = drawn[place] ?: continue
                shared++
                withClue("band px $place") { on shouldBe old }
            }
            shared shouldBeGreaterThan 400
        }

        it("ends the strips inside the zone edges") {
            val narrow = GameRectangle(6f * PPM, 0f, 12f * PPM, 14f * PPM)
            val map = roomMapIn(narrow)
            fill.fill(gust(1f), map, VIEW_LEFT, VIEW_TOP, noActors, noColumns, allArt, pixels)
            val zoneLeft = 6 * StormRoomMap.NES_PX_PER_TILE + StormRoomMap.ZONE_STRIP_INSET
            val zoneRight = 18 * StormRoomMap.NES_PX_PER_TILE - StormRoomMap.ZONE_STRIP_INSET
            var inside = 0
            for (y in 0 until H) for (x in 0 until W) {
                val i = y * W + x
                val drawn = backStrips[i] != StormLayerFill.CLEAR || frontStrips[i] != StormLayerFill.CLEAR
                val worldX = VIEW_LEFT + x
                if (worldX < zoneLeft || worldX >= zoneRight) withClue("strip px $x,$y") { drawn.shouldBeFalse() }
                else if (drawn) inside++
            }
            inside shouldBeGreaterThan 10_000
        }

        it("draws mid over far behind the actors, and grit over gust over near in front") {
            val map = roomMap()
            fill.fill(gust(1f), map, VIEW_LEFT, VIEW_TOP, noActors, noColumns, allArt, pixels)
            fun share(layer: IntArray, color: Int) = layer.count { it == color }.toDouble() / layer.size
            share(backStrips, MID_COLOR) shouldBeGreaterThan 0.8
            share(frontStrips, GRIT_COLOR) shouldBeGreaterThan 0.8

            val noGrit = stripArt(far = FAR_COLOR, near = NEAR_COLOR, gust = GUST_COLOR)
            fill.fill(gust(1f), map, VIEW_LEFT, VIEW_TOP, noActors, noColumns, noGrit, pixels)
            share(backStrips, FAR_COLOR) shouldBeGreaterThan 0.8
            share(frontStrips, GUST_COLOR) shouldBeGreaterThan 0.8
        }

        it("draws only the near strip in front before the dust front, and every strip with the veil") {
            val map = roomMap()
            val telegraph = StormLookTime().apply { update(StormPhase.TELEGRAPH, 1.2f, 1.5f, 2.5f) }
            fill.fill(telegraph, map, VIEW_LEFT, VIEW_TOP, noActors, noColumns, allArt, pixels)
            fill.frontVisible.shouldBeFalse()
            frontStrips.count { it == NEAR_COLOR } shouldBeGreaterThan 1_000
            frontStrips.all { it == NEAR_COLOR || it == StormLayerFill.CLEAR }.shouldBeTrue()
            backStrips.count { it == MID_COLOR } shouldBeGreaterThan 1_000
        }

        it("scrolls the far strip left by whole NES px at 100 NES px per second") {
            val map = roomMap()
            val line = IntArray(StormStripArt.STRIP_WIDTH * StormStripArt.STRIP_HEIGHT) {
                if (it % StormStripArt.STRIP_WIDTH == 0) FAR_COLOR else StormLayerFill.CLEAR
            }
            val farLine = StormStripArt(
                line, blankArt.mid, blankArt.near, blankArt.gust, blankArt.grit, blankArt.sandSheet
            )
            val row = 40
            fun litColumns(time: Float): List<Int> {
                fill.fill(gust(time), map, VIEW_LEFT, VIEW_TOP, noActors, noColumns, farLine, pixels)
                return (0 until W).filter { backStrips[row * W + it] != StormLayerFill.CLEAR }
            }
            val before = litColumns(0.5f)
            val after = litColumns(0.75f)
            before.size shouldBe 1
            after.size shouldBe 1
            Math.floorMod(before[0] - after[0], StormStripArt.STRIP_WIDTH) shouldBe 25
        }

        it("lays the sand sheet world-fixed on exposed floor tops only, not in the pocket") {
            val map = roomMap(rock)
            val sheetArt = StormStripArt(
                blankArt.far, blankArt.mid, blankArt.near, blankArt.gust, blankArt.grit,
                IntArray(StormStripArt.SHEET_WIDTH * StormStripArt.SHEET_HEIGHT) { (it + 1) shl 8 or 0xFF }
            )
            fun sheetAt(viewLeft: Int): Map<Pair<Int, Int>, Int> {
                fill.fill(gust(1f), map, viewLeft, VIEW_TOP, noActors, noColumns, sheetArt, pixels)
                val drawn = HashMap<Pair<Int, Int>, Int>()
                for (y in 0 until H) for (x in 0 until W) {
                    val pixel = frontStrips[y * W + x]
                    if (pixel != StormLayerFill.CLEAR) drawn[(viewLeft + x) to y] = pixel
                }
                return drawn
            }
            val drawn = sheetAt(VIEW_LEFT)
            val floorTopRow = VIEW_TOP - StormRoomMap.NES_PX_PER_TILE
            drawn.size shouldBeGreaterThan 500
            for ((place, _) in drawn) {
                val (worldX, y) = place
                withClue("sheet px $worldX,$y") {
                    val onFloor = y in floorTopRow - StormStripArt.SHEET_HEIGHT until floorTopRow
                    val onRock = y in floorTopRow - 3 * StormRoomMap.NES_PX_PER_TILE - StormStripArt.SHEET_HEIGHT until
                        floorTopRow - 3 * StormRoomMap.NES_PX_PER_TILE
                    (onFloor || onRock).shouldBeTrue()
                    kindAt(map, worldX - VIEW_LEFT, y) shouldBe StormRoomMap.OPEN
                    (worldX / StormRoomMap.NES_PX_PER_TILE in 11..13 && onFloor).shouldBeFalse()
                }
            }
            val shifted = sheetAt(VIEW_LEFT + 10)
            var shared = 0
            for ((place, pixel) in shifted) {
                val old = drawn[place] ?: continue
                shared++
                withClue("sheet px $place") { pixel shouldBe old }
            }
            shared shouldBeGreaterThan 400
        }
    }

    describe("a tornado column") {

        it("draws no front dust and no front strip inside an active column, and keeps the back strips") {
            val map = roomMap()
            val column = StormColumns(2).apply { add(left = 100, top = 0, right = 132, bottom = 200) }
            fun inColumn(x: Int, y: Int) = x in 100 until 132 && y < 200
            var dustOutside = 0
            var backInside = 0
            for (time in gustTimes()) {
                fill.fill(gust(time), map, VIEW_LEFT, VIEW_TOP, noActors, column, allArt, pixels)
                for (y in 0 until H) for (x in 0 until W) {
                    val i = y * W + x
                    if (inColumn(x, y)) {
                        withClue("column px $x,$y at $time") {
                            front[i] shouldBe StormLayerFill.CLEAR
                            frontStrips[i] shouldBe StormLayerFill.CLEAR
                        }
                        if (backStrips[i] != StormLayerFill.CLEAR) backInside++
                    } else if (front[i] != StormLayerFill.CLEAR) dustOutside++
                }
            }
            dustOutside shouldBeGreaterThan 10_000
            backInside shouldBeGreaterThan 1_000
        }
    }

    describe("a storm that fades out past its zone edges") {

        it("draws its strips and its front dust only inside the zone") {
            val map = roomMapIn(GameRectangle(6f * PPM, 0f, 12f * PPM, 14f * PPM))
            val zoneColumns = 6 * StormRoomMap.NES_PX_PER_TILE until 18 * StormRoomMap.NES_PX_PER_TILE
            val time = StormLookTime().apply { startTail() }
            var stripsInside = 0
            var dustInside = 0
            for (tick in 0 until 12) {
                time.update(
                    phase = StormPhase.CALM,
                    timeInPhase = tick * 0.1f,
                    telegraph = 1.5f,
                    gust = 2.5f
                )
                fill.fill(
                    time = time,
                    map = map,
                    viewLeft = VIEW_LEFT,
                    viewTop = VIEW_TOP,
                    actors = noActors,
                    columns = noColumns,
                    art = allArt,
                    pixels = pixels
                )
                fill.frontVisible.shouldBeTrue()
                for (y in 0 until H) for (x in 0 until W) {
                    val i = y * W + x
                    val strip = backStrips[i] != StormLayerFill.CLEAR || frontStrips[i] != StormLayerFill.CLEAR
                    val dust = front[i] != StormLayerFill.CLEAR
                    if (!strip && !dust) continue
                    if (VIEW_LEFT + x !in zoneColumns) withClue("px $x,$y at tick $tick") {
                        strip.shouldBeFalse()
                        dust.shouldBeFalse()
                    }
                    if (strip) stripsInside++
                    if (dust) dustInside++
                }
            }
            stripsInside shouldBeGreaterThan 10_000
            dustInside shouldBeGreaterThan 1_000
        }
    }

    describe("the veil tail") {

        it("starts past the right view edge and crosses the whole view within the dust tail") {
            val half = StormLayerFill.RAMP / 2f
            (StormLayerFill.veilTailAt(0f) - half >= StormLayerFill.WIDTH) shouldBe true
            (StormLayerFill.veilTailAt(StormLookTime.TAIL_DURATION) - half <= 0f) shouldBe true
            (StormLayerFill.veilTailAt(0.5f) < StormLayerFill.veilTailAt(0.4f)) shouldBe true
        }
    }

    describe("the fill") {

        it("drops an actor mask when the same list is cleared and refilled") {
            val map = roomMap()
            val actors = StormActorCaps(1)
            fun draw() = fill.fill(
                time = gust(1f),
                map = map,
                viewLeft = VIEW_LEFT,
                viewTop = VIEW_TOP,
                actors = actors,
                columns = noColumns,
                art = blankArt,
                pixels = pixels
            )
            draw()
            val uncovered = front.copyOf()
            fun maskAt(x: Float) {
                actors.clear()
                actors.add(
                    x = x,
                    y = 150f,
                    innerRadius = 30f,
                    outerRadius = 40f,
                    cap = 0f
                )
                draw()
            }
            maskAt(60f)
            front.contentEquals(uncovered).shouldBeFalse()
            maskAt(400f)
            front.contentEquals(uncovered).shouldBeTrue()
            maskAt(60f)
            actors.clear()
            draw()
            front.contentEquals(uncovered).shouldBeTrue()
        }

        it("clears skipped spans in reused layers, leaving a hidden front untouched") {
            val map = roomMap()
            val time = StormLookTime()
            fun draw() = fill.fill(
                time = time,
                map = map,
                viewLeft = VIEW_LEFT,
                viewTop = VIEW_TOP,
                actors = noActors,
                columns = noColumns,
                art = allArt,
                pixels = pixels
            )
            time.update(
                phase = StormPhase.GUST,
                timeInPhase = 1f,
                telegraph = 1.5f,
                gust = 2.5f
            )
            draw()
            val previousFront = front.copyOf()
            time.update(
                phase = StormPhase.TELEGRAPH,
                timeInPhase = 0.001f,
                telegraph = 1.5f,
                gust = 2.5f
            )
            draw()
            veil.all { it == StormLayerFill.CLEAR }.shouldBeTrue()
            pixels.shine.all { it == StormLayerFill.CLEAR }.shouldBeTrue()
            backStrips.all { it == StormLayerFill.CLEAR }.shouldBeTrue()
            frontStrips.indices.all { it % W >= W - 10 || frontStrips[it] == StormLayerFill.CLEAR }.shouldBeTrue()
            front.contentEquals(previousFront).shouldBeTrue()
        }

        it("makes no new objects") {
            val threads = ManagementFactory.getThreadMXBean() as com.sun.management.ThreadMXBean
            val map = roomMap(rock)
            val actors = StormActorCaps(4).apply { add(60f, 190f, 14f, 30f, 0.25f) }
            val columns = StormColumns(2).apply { add(left = 100, top = 0, right = 132, bottom = 200) }
            val time = StormLookTime()
            fun run(frames: Int) {
                for (frame in 0 until frames) {
                    time.update(StormPhase.GUST, frame * 0.01f, 1.5f, 2.5f)
                    fill.fill(time, map, VIEW_LEFT, VIEW_TOP, actors, columns, allArt, pixels)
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
