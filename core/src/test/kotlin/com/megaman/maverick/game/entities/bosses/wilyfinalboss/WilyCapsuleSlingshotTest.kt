package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.shapes.GameRectangle
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.floats.shouldBeLessThanOrEqual
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import kotlin.math.abs

private const val LINE_Y = 3.7f
private const val ROOM_X = 3f
private const val ROOM_Y = 5f
private val ROOM = GameRectangle(ROOM_X * T, ROOM_Y * T, 16f * T, 14f * T)

/** The grounds of the real room (tiles from its bottom left: left, right, top). */
private val GROUNDS = arrayOf(
    floatArrayOf(0f, 16f, 1f),
    floatArrayOf(4f, 6f, 2f),
    floatArrayOf(10f, 12f, 2f),
    floatArrayOf(0f, 1f, 3f),
    floatArrayOf(15f, 16f, 3f)
)

private fun grounds() = Array<GameRectangle>().also { out ->
    for (ground in GROUNDS)
        out.add(GameRectangle((ROOM_X + ground[0]) * T, ROOM_Y * T, (ground[1] - ground[0]) * T, ground[2] * T))
}

private fun groundTopAt(x: Float, halfWidth: Float) =
    GROUNDS.filter { x + halfWidth > it[0] && x - halfWidth < it[1] }.maxOf { it[2] }

private fun world(x: Float, y: Float) = Vector2((ROOM_X + x) * T, (ROOM_Y + y) * T)

private fun inRoom(point: Vector2) = Vector2(point).scl(1f / T).sub(ROOM_X, ROOM_Y)

/** Mega Man's bounds with his center at [x] and his feet at [feet] (tiles in the room). */
private fun megaman(x: Float, feet: Float) =
    GameRectangle((ROOM_X + x - 0.5f) * T, (ROOM_Y + feet) * T, T, 1.5f * T)

private fun aimed(
    x: Float,
    feet: Float,
    hullX: Float = 8f,
    hullY: Float = LINE_Y,
    velocityX: Float = 0f,
    velocityY: Float = 0f
) = WilyCapsuleSlingshot().also {
    it.aim(
        hull = world(hullX, hullY),
        megaman = megaman(x, feet),
        velocity = Vector2(velocityX * T, velocityY * T),
        room = ROOM,
        grounds = grounds(),
        lineY = (ROOM_Y + LINE_Y) * T
    )
}

/** Places where a snap can leave the hull, for a floor aim. */
private val HULLS = listOf(8f to LINE_Y, 4.3f to LINE_Y, 11f to 6.5f, 5f to 6.5f, 12.15f to 5.25f, 4f to 11.25f)

private fun startOf(x: Float, feet: Float) = inRoom(
    WilyCapsuleSlingshot().startPoint(
        megaman = megaman(x, feet),
        room = ROOM,
        lineY = (ROOM_Y + LINE_Y) * T,
        out = Vector2()
    )
)

private fun startsWell(x: Float, feet: Float, hullX: Float, hullY: Float) = WilyCapsuleSlingshot().startsWell(
    hull = world(hullX, hullY),
    megaman = megaman(x, feet),
    room = ROOM,
    lineY = (ROOM_Y + LINE_Y) * T
)

/** Every place that a snap at Mega Man at ([x], [feet]) can start from: [HULLS] and the start of his zone. */
private fun startsFor(x: Float, feet: Float) =
    (HULLS + startOf(x, feet).let { it.x to it.y }).filter { (hullX, hullY) -> startsWell(x, feet, hullX, hullY) }

private val FEET = listOf(1f, 2f, 3f, 4f, 5.5f, 7f, 8f, 10f, 11.5f)

class WilyCapsuleSlingshotTest : DescribeSpec({

    describe("zone") {
        for ((place, expected) in listOf(
            (6f to 1f) to WilyCapsuleSlingshotZone.FLOOR,
            (5f to 2f) to WilyCapsuleSlingshotZone.FLOOR,
            (0.75f to 3f) to WilyCapsuleSlingshotZone.FLOOR,
            (0.75f to 3.9f) to WilyCapsuleSlingshotZone.FLOOR,
            (8f to 8f) to WilyCapsuleSlingshotZone.FLOOR,
            (0.75f to 4f) to WilyCapsuleSlingshotZone.WALL,
            (0.75f to 11f) to WilyCapsuleSlingshotZone.WALL,
            (1.9f to 5f) to WilyCapsuleSlingshotZone.WALL,
            (1.5f to 7f) to WilyCapsuleSlingshotZone.PLATFORM,
            (4.5f to 7f) to WilyCapsuleSlingshotZone.PLATFORM,
            (3f to 9.5f) to WilyCapsuleSlingshotZone.PLATFORM,
            (3f to 4f) to WilyCapsuleSlingshotZone.FLOOR
        )) for (mirrored in listOf(false, true)) {
            val x = if (mirrored) 16f - place.first else place.first
            it("is $expected with Mega Man's feet at $x, ${place.second}") { aimed(x, place.second).zone shouldBe expected }
        }
    }

    it("mirrors every place over the room's middle") {
        for (feet in listOf(1f, 3f, 5f, 7f, 10f)) for (x in listOf(0.75f, 1.5f, 3f, 4.5f, 7f)) {
            val left = aimed(x, feet, hullX = 9.7f, hullY = startOf(x, feet).y, velocityX = -2f)
            val right = aimed(16f - x, feet, hullX = 6.3f, hullY = startOf(x, feet).y, velocityX = 2f)
            withClue("$x, $feet") {
                right.zone shouldBe left.zone
                right.leftClaw shouldBe !left.leftClaw
                inRoom(right.plant).x shouldBe (16f - inRoom(left.plant).x plusOrMinus 0.001f)
                inRoom(right.plant).y shouldBe (inRoom(left.plant).y plusOrMinus 0.001f)
                inRoom(right.stop).x shouldBe (16f - inRoom(left.stop).x plusOrMinus 0.001f)
                inRoom(right.stop).y shouldBe (inRoom(left.stop).y plusOrMinus 0.001f)
                right.plantDirection.x shouldBe -left.plantDirection.x
            }
        }
    }

    it("plants the sole flat on its surface, clear of Mega Man, for any place and hull") {
        var checked = 0
        for (feet in FEET) for (i in 0..58) {
            val x = 0.75f + 0.25f * i
            for ((hullX, hullY) in startsFor(x, feet)) {
                val slingshot = aimed(x, feet, hullX, hullY)
                val plant = inRoom(slingshot.plant)
                val direction = slingshot.plantDirection
                checked++
                withClue("Mega Man $x, $feet, hull $hullX, $hullY: ${slingshot.zone} $plant toward $direction") {
                    when {
                        slingshot.zone == WilyCapsuleSlingshotZone.PLATFORM -> {
                            abs(plant.x - 8f) shouldBe (3f plusOrMinus 0.001f)
                            plant.y shouldBe (6.2f plusOrMinus 0.001f)
                            direction shouldBe Vector2(if (x < 8f) -1f else 1f, 0f)
                        }

                        direction.x != 0f -> abs(plant.x - 8f) shouldBe (6.75f plusOrMinus 0.001f)
                        direction.y > 0f -> plant.y shouldBe (12f plusOrMinus 0.001f)
                        else -> plant.y shouldBe (groundTopAt(plant.x, 1f) + 1f plusOrMinus 0.001f)
                    }
                    if (slingshot.zone != WilyCapsuleSlingshotZone.PLATFORM) {
                        val gapX = abs(plant.x - x) - 0.5f
                        val gapY = abs(plant.y - feet - 0.75f) - 0.75f
                        maxOf(gapX, gapY) shouldBeGreaterThanOrEqual 0.7f - 0.001f
                    }
                }
            }
        }
        checked shouldBeGreaterThan 1000
    }

    it("puts the claw, the stop, the hull and the strain on one line, inside the room, the strain at most 1.4 tiles back") {
        for (feet in FEET) for (i in 0..58) {
            val x = 0.75f + 0.25f * i
            for ((hullX, hullY) in startsFor(x, feet)) {
                val slingshot = aimed(x, feet, hullX, hullY)
                val hull = Vector2(hullX, hullY)
                val stop = inRoom(slingshot.stop)
                val strain = inRoom(slingshot.strain)
                val plant = inRoom(slingshot.plant)
                val way = Vector2(stop).sub(hull).nor()
                withClue("Mega Man $x, $feet, hull $hull, strain $strain, stop $stop, claw $plant") {
                    if (slingshot.zone == WilyCapsuleSlingshotZone.WALL) {
                        abs(way.crs(Vector2(plant).sub(hull))) shouldBeLessThan 0.01f
                        plant.dst(hull) shouldBeGreaterThan stop.dst(hull)
                    } else plant.x shouldBe (stop.x plusOrMinus 0.001f)
                    abs(way.crs(Vector2(strain).sub(hull))) shouldBeLessThan 0.01f
                    way.dot(Vector2(strain).sub(hull)) shouldBeLessThanOrEqual 0.001f
                    strain.dst(hull) shouldBeLessThanOrEqual 1.401f
                    for (point in listOf(strain, stop)) {
                        point.x shouldBeGreaterThanOrEqual 3.349f
                        point.x shouldBeLessThanOrEqual 12.651f
                        point.y shouldBeGreaterThanOrEqual LINE_Y - 0.251f
                        point.y shouldBeLessThanOrEqual 11.251f
                    }
                    for (k in 0..20) {
                        val point = inRoom(
                            slingshot.snapPoint(
                                time = k / 40f,
                                duration = 0.5f,
                                out = Vector2()
                            )
                        )
                        abs(way.crs(Vector2(point).sub(hull))) shouldBeLessThan 0.01f
                    }
                }
            }
        }
    }

    describe("start") {
        it("is the room's center, on the low line or a little over it for the wall, or beside the platform he is on, level with it") {
            startOf(3f, 1f).epsilonEquals(8f, LINE_Y, 0.001f) shouldBe true
            startOf(0.75f, 6f).epsilonEquals(8f, 4.4f, 0.001f) shouldBe true
            startOf(3f, 7f).epsilonEquals(9f, 6.5f, 0.001f) shouldBe true
            startOf(13f, 7f).epsilonEquals(7f, 6.5f, 0.001f) shouldBe true
        }

        it("is good anywhere for the floor, and only at its own height and away from him for the wall and the platform") {
            for ((hullX, hullY) in HULLS) startsWell(3f, 1f, hullX, hullY) shouldBe true
            startsWell(0.75f, 6f, 8f, 4.4f) shouldBe true
            startsWell(0.75f, 6f, 8f, LINE_Y) shouldBe false
            startsWell(0.75f, 6f, 4.3f, 4.4f) shouldBe false
            startsWell(0.75f, 6f, 8f, 6.5f) shouldBe false
            startsWell(15.25f, 6f, 11.7f, 4.4f) shouldBe false
            startsWell(3f, 7f, 9f, 6.5f) shouldBe true
            startsWell(3f, 7f, 5f, 6.5f) shouldBe false
            startsWell(3f, 7f, 8f, LINE_Y) shouldBe false
        }
    }

    describe("floor") {
        it("plants 2 tiles short of Mega Man and stops over the claw on the low line, so that the way past the hull is open") {
            for (x in listOf(3.5f, 4f, 11f, 12.5f)) withClue("x $x") {
                val slingshot = aimed(x, 1f)
                val side = if (x < 8f) -1f else 1f
                inRoom(slingshot.plant).x shouldBe (x - 2f * side plusOrMinus 0.001f)
                inRoom(slingshot.stop).x shouldBe (x - 2f * side plusOrMinus 0.001f)
                inRoom(slingshot.stop).y shouldBe (LINE_Y plusOrMinus 0.001f)
                slingshot.leftClaw shouldBe (x < 8f)
            }
        }

        it("leads Mega Man by 0.2 s of his run, and keeps the claw off the place he is at now") {
            inRoom(aimed(5f, 2f, velocityX = -5f).plant).x shouldBe (7f plusOrMinus 0.001f)
            inRoom(aimed(3f, 1f, velocityX = 5f).plant).x shouldBe (6f plusOrMinus 0.001f)
        }

        it("stops short of the floor beside a wall step, and higher in the corner, over a ducking Mega Man") {
            for ((x, feet) in listOf(0.75f to 3f, 2.35f to 1f)) {
                val stop = inRoom(aimed(x, feet).stop)
                stop.x shouldBe (4.35f plusOrMinus 0.051f)
                stop.y shouldBe (LINE_Y plusOrMinus 0.001f)
            }
            inRoom(aimed(1.5f, 1f).stop).epsilonEquals(3.6f, 4.4f, 0.001f) shouldBe true
        }

        it("comes from the side of the room's center when the hull is over Mega Man, or has no room on the wall's side") {
            inRoom(aimed(3f, 1f, hullX = 4f, hullY = 8.5f).plant).x shouldBe (5f plusOrMinus 0.001f)
            inRoom(aimed(5f, 2f, hullX = 4f, hullY = 11.25f).plant).x shouldBe (7f plusOrMinus 0.001f)
        }

        it("flies 0.5 tiles or more toward Mega Man from right beside him") {
            inRoom(aimed(6.6f, 1f, hullX = 4.3f).plant).x shouldBe (4.8f plusOrMinus 0.001f)
        }
    }

    describe("wall") {
        it("plants in the wall over him, and stops at the wall with a barrel at his height, never on the step's space") {
            for (feet in listOf(4f, 5f, 6f, 8f, 9f)) withClue("feet $feet") {
                val slingshot = aimed(0.75f, feet, hullY = 4.4f)
                slingshot.plantDirection shouldBe Vector2(-1f, 0f)
                inRoom(slingshot.plant).y shouldBe (feet + 2.75f plusOrMinus 0.001f)
                val stop = inRoom(slingshot.stop)
                stop.x shouldBe (4f plusOrMinus 0.001f)
                val barrelBottom = stop.y - 0.5625f
                barrelBottom shouldBeGreaterThan 5.1f
                barrelBottom shouldBeLessThan feet + 1.5f
                stop.y + 1.25f shouldBeGreaterThan feet
            }
        }

        it("plants in the ceiling when the wall has no room over him") {
            for (feet in listOf(9.5f, 11f, 11.5f)) withClue("feet $feet") {
                val slingshot = aimed(0.75f, feet, hullY = 4.4f)
                slingshot.plantDirection shouldBe Vector2(0f, 1f)
                inRoom(slingshot.stop).epsilonEquals(4f, 11.25f, 0.001f) shouldBe true
            }
        }
    }

    it("grabs the platform's side toward the center, and stops level at the claw wherever he is on the platform") {
        for (x in listOf(1.5f, 3f, 4.5f)) withClue("x $x") {
            val slingshot = aimed(x, 7f, hullX = 9f, hullY = 6.5f)
            slingshot.plantDirection shouldBe Vector2(-1f, 0f)
            inRoom(slingshot.plant).epsilonEquals(5f, 6.2f, 0.001f) shouldBe true
            inRoom(slingshot.stop).epsilonEquals(5f, 6.5f, 0.001f) shouldBe true
            inRoom(slingshot.strain).epsilonEquals(10.4f, 6.5f, 0.001f) shouldBe true
        }
    }

    describe("speed") {
        it("holds the top speed between a short speed-up and a short stop, for a short and a long flight") {
            for (topSpeed in listOf(11f, 13f)) for (distance in listOf(1f, 3f, 5f, 8f, 12f)) {
                val duration = WilyCapsuleSlingshot.snapDuration(distance, topSpeed)
                duration shouldBeGreaterThanOrEqual 0.5f
                fun at(time: Float) = distance * WilyCapsuleSlingshot.snapProgress(time, duration)
                withClue("$distance tiles at $topSpeed, $duration s") {
                    at(0f) shouldBe 0f
                    at(duration) shouldBe (distance plusOrMinus 0.001f)
                    val speeds = (1..100).map { (at(duration * it / 100f) - at(duration * (it - 1) / 100f)) * 100f / duration }
                    speeds.min() shouldBeGreaterThan 0f
                    speeds.max() shouldBeLessThanOrEqual topSpeed + 0.05f
                    if (distance >= 5f) speeds.max() shouldBeGreaterThan topSpeed - 0.05f
                    speeds.first() shouldBeLessThan speeds.max() * 0.1f
                    speeds.last() shouldBeLessThan speeds.max() * 0.1f
                }
            }
        }
    }

    it("plants a fake on the side away from Mega Man, and strains level toward him only to 4 tiles") {
        for (hullY in listOf(LINE_Y, 6.5f)) for (x in listOf(1.5f, 4f, 12f, 14f)) {
            val slingshot = WilyCapsuleSlingshot()
            slingshot.aimFake(
                hull = world(8f, hullY),
                megaman = world(x, 1.75f),
                room = ROOM,
                grounds = grounds(),
                lineY = (ROOM_Y + LINE_Y) * T
            ) shouldBe true
            slingshot.leftClaw shouldBe (x > 8f)
            ((inRoom(slingshot.plant).x - 8f) * (x - 8f)) shouldBeLessThan 0f
            inRoom(slingshot.strain).y shouldBe (hullY plusOrMinus 0.001f)
            slingshot.strain.dst(world(x, 1.75f)) / T shouldBeGreaterThanOrEqual 3.99f
        }
    }
})
