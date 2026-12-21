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

private val HULLS = listOf(8f to LINE_Y, 3.35f to LINE_Y, 12.65f to 8.5f, 4f to 8.5f, 12.4f to 5.25f, 3.6f to 11.25f)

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
            val left = aimed(x, feet, hullX = 9.7f, velocityX = -2f)
            val right = aimed(16f - x, feet, hullX = 6.3f, velocityX = 2f)
            withClue("$x, $feet") {
                right.zone shouldBe left.zone
                right.leftClaw shouldBe !left.leftClaw
                inRoom(right.plant).x shouldBe (16f - inRoom(left.plant).x plusOrMinus 0.001f)
                inRoom(right.plant).y shouldBe (inRoom(left.plant).y plusOrMinus 0.001f)
                inRoom(right.landing).x shouldBe (16f - inRoom(left.landing).x plusOrMinus 0.001f)
                inRoom(right.landing).y shouldBe (inRoom(left.landing).y plusOrMinus 0.001f)
                right.plantDirection.x shouldBe -left.plantDirection.x
            }
        }
    }

    it("plants the sole flat on its surface, 1.25 tiles or more off Mega Man, for any place and hull") {
        for ((hullX, hullY) in HULLS) for (feet in listOf(1f, 2f, 3f, 4f, 5.5f, 7f, 8f, 10f, 11.5f)) {
            var x = 0.75f
            while (x <= 15.25f) {
                val slingshot = aimed(x, feet, hullX, hullY)
                val plant = inRoom(slingshot.plant)
                val direction = slingshot.plantDirection
                withClue("Mega Man $x, $feet, hull $hullX, $hullY: ${slingshot.zone} $plant toward $direction") {
                    when {
                        direction.x != 0f -> abs(plant.x - 8f) shouldBe (6.75f plusOrMinus 0.001f)
                        direction.y > 0f ->
                            (abs(plant.y - 5f) < 0.001f || abs(plant.y - 12f) < 0.001f) shouldBe true
                        slingshot.zone == WilyCapsuleSlingshotZone.PLATFORM -> plant.y shouldBe (8f plusOrMinus 0.001f)
                        else -> plant.y shouldBe (groundTopAt(plant.x, 1f) + 1f plusOrMinus 0.001f)
                    }
                    val gapX = abs(plant.x - x)
                    val gapY = abs(plant.y - feet - 0.75f)
                    maxOf(gapX - 0.5f, gapY - 0.75f) shouldBeGreaterThanOrEqual 0.75f - 0.001f
                }
                x += 0.25f
            }
        }
    }

    describe("floor") {
        it("lands on the low line 1 tile short of Mega Man, the claw 2 tiles short, so that the way past the hull is open") {
            for (x in listOf(3.5f, 4f, 11f, 12.5f)) {
                val slingshot = aimed(x, 1f)
                val side = if (x < 8f) -1f else 1f
                inRoom(slingshot.landing).x shouldBe (x - side plusOrMinus 0.001f)
                inRoom(slingshot.landing).y shouldBe (LINE_Y plusOrMinus 0.001f)
                inRoom(slingshot.plant).x shouldBe (x - 2f * side plusOrMinus 0.001f)
                slingshot.leftClaw shouldBe (x < 8f)
            }
        }

        it("leads Mega Man by 0.2 s of his run, and keeps the claw off the place he is at now") {
            val outward = aimed(5f, 2f, velocityX = -5f)
            inRoom(outward.landing).x shouldBe (5f plusOrMinus 0.001f)
            inRoom(outward.plant).x shouldBe (7f plusOrMinus 0.001f)
            val inward = aimed(3f, 1f, velocityX = 5f)
            inRoom(inward.landing).x shouldBe (5f plusOrMinus 0.001f)
            inRoom(inward.plant).x shouldBe (6f plusOrMinus 0.001f)
        }

        it("stops the core short of the floor beside a wall step, and stays over a ducking Mega Man in the corner") {
            val step = inRoom(aimed(0.75f, 3f).landing)
            step.x shouldBe (4.1f plusOrMinus 0.001f)
            step.y shouldBe (LINE_Y plusOrMinus 0.001f)
            inRoom(aimed(2.5f, 1f).landing).x shouldBe (4.3f plusOrMinus 0.001f)
            val corner = inRoom(aimed(1.5f, 1f).landing)
            corner.x shouldBe (3.35f plusOrMinus 0.001f)
            corner.y shouldBe (4.3f plusOrMinus 0.001f)
        }

        it("comes from the side of the room's center when the hull is right over Mega Man") {
            val slingshot = aimed(3f, 1f, hullX = 3.35f, hullY = 8.5f)
            inRoom(slingshot.landing).x shouldBe (4.3f plusOrMinus 0.001f)
            inRoom(slingshot.plant).x shouldBe (5f plusOrMinus 0.001f)
        }
    }

    describe("wall") {
        it("puts the hull at the wall 1 tile under Mega Man's center, never so low that a barrel reaches him on the step") {
            for (feet in listOf(4f, 5f, 6f, 8f, 10f, 11.5f)) withClue("feet $feet") {
                val landing = inRoom(aimed(0.75f, feet).landing)
                landing.x shouldBe (3.85f plusOrMinus 0.001f)
                landing.y shouldBe (maxOf(5.5f, feet - 0.25f) plusOrMinus 0.001f)
            }
        }

        it("plants in the wall above him, or in the ceiling when there is no room or the arm would cross him") {
            aimed(0.75f, 6f).plantDirection shouldBe Vector2(-1f, 0f)
            inRoom(aimed(0.75f, 6f).plant).y shouldBe (9.25f plusOrMinus 0.001f)
            aimed(0.75f, 9f).plantDirection shouldBe Vector2(0f, 1f)
            aimed(0.75f, 7f, hullX = 4f).plantDirection shouldBe Vector2(0f, 1f)
        }
    }

    describe("platform") {
        it("takes the underside, and flies to over the platform, near Mega Man") {
            for (x in listOf(1.5f, 3f, 4.5f)) withClue("x $x") {
                val slingshot = aimed(x, 7f)
                slingshot.plantDirection shouldBe Vector2(0f, 1f)
                inRoom(slingshot.plant) shouldBe Vector2(3f, 5f)
                val landing = inRoom(slingshot.landing)
                landing.y shouldBe (8.5f plusOrMinus 0.001f)
                abs(landing.x - x) shouldBeLessThan 2f
            }
        }

        it("takes the top from above when Mega Man leaves room for the claw on the far side") {
            aimed(1.5f, 7f, hullX = 12f, hullY = 8.5f).plantDirection shouldBe Vector2(0f, -1f)
            aimed(3f, 7f, hullX = 12f, hullY = 8.5f).plantDirection shouldBe Vector2(0f, 1f)
            aimed(4.5f, 7f, hullX = 12f, hullY = 8.5f).plantDirection shouldBe Vector2(0f, 1f)
        }
    }

    it("keeps the hull inside the room, over the low line, and strains at most 1.4 tiles and not onto Mega Man") {
        for ((hullX, hullY) in HULLS) for (feet in listOf(1f, 3f, 5f, 7f, 11f)) {
            var x = 0.75f
            while (x <= 15.25f) {
                val slingshot = aimed(x, feet, hullX, hullY)
                val center = world(x, feet + 0.75f)
                val hull = world(hullX, hullY)
                slingshot.planStrain(
                    hull = hull,
                    megaman = center,
                    room = ROOM,
                    lineY = (ROOM_Y + LINE_Y) * T
                )
                withClue("Mega Man $x, $feet, hull $hullX, $hullY, strain ${inRoom(slingshot.strain)}") {
                    slingshot.strain.dst(hull) / T shouldBeLessThanOrEqual 1.401f
                    if (hullY == LINE_Y) inRoom(slingshot.strain).y shouldBe (LINE_Y plusOrMinus 0.001f)
                    val before = hull.dst(center) / T
                    if (slingshot.zone == WilyCapsuleSlingshotZone.FLOOR)
                        slingshot.strain.dst(center) / T shouldBeGreaterThanOrEqual minOf(before, 4f) - 0.01f
                    for (i in 0..20) {
                        val point = inRoom(
                            slingshot.snapPoint(
                                ratio = i / 20f,
                                room = ROOM,
                                lineY = (ROOM_Y + LINE_Y) * T,
                                out = Vector2()
                            )
                        )
                        point.x shouldBeGreaterThanOrEqual 3.349f
                        point.x shouldBeLessThanOrEqual 12.651f
                        point.y shouldBeGreaterThanOrEqual LINE_Y - 0.001f
                        point.y shouldBeLessThanOrEqual 11.251f
                    }
                }
                x += 0.5f
            }
        }
    }

    it("snaps with a slow first pull, a fast middle and a small overshoot, with no jump") {
        WilyCapsuleSlingshot.snapProgress(0f) shouldBe 0f
        WilyCapsuleSlingshot.snapProgress(1f) shouldBe (1f plusOrMinus 0.001f)
        WilyCapsuleSlingshot.snapProgress(0.2f) shouldBeLessThan 0.1f
        var highest = 0f
        for (i in 1..100) {
            val step = WilyCapsuleSlingshot.snapProgress(i / 100f) - WilyCapsuleSlingshot.snapProgress((i - 1) / 100f)
            abs(step) shouldBeLessThan 0.025f
            highest = maxOf(highest, WilyCapsuleSlingshot.snapProgress(i / 100f))
        }
        highest shouldBeGreaterThan 1.01f
        highest shouldBeLessThan 1.07f
    }

    it("overshoots a landing in the open, but not one beside the wall, where it would close the open spot") {
        fun farthest(x: Float, feet: Float): Float {
            val slingshot = aimed(x, feet)
            slingshot.planStrain(
                hull = world(8f, LINE_Y),
                megaman = world(x, feet + 0.75f),
                room = ROOM,
                lineY = (ROOM_Y + LINE_Y) * T
            )
            val landing = inRoom(slingshot.landing).x
            return (0..100).maxOf { i ->
                landing - inRoom(
                    slingshot.snapPoint(
                        ratio = i / 100f,
                        room = ROOM,
                        lineY = (ROOM_Y + LINE_Y) * T,
                        out = Vector2()
                    )
                ).x
            }
        }
        farthest(4.5f, 2f) shouldBeGreaterThan 0.1f
        for ((x, feet) in listOf(3f to 1f, 0.75f to 3f, 0.75f to 6f)) withClue("$x, $feet") {
            farthest(x, feet) shouldBeLessThan 0.001f
        }
    }

    describe("fake") {
        it("plants in the ground on the side away from Mega Man, and backs toward him only to 4 tiles") {
            for (x in listOf(1.5f, 4f, 12f, 14f)) {
                val slingshot = WilyCapsuleSlingshot()
                val hull = world(8f, LINE_Y)
                slingshot.aimFake(
                    hull = hull,
                    megamanX = world(x, 0f).x,
                    room = ROOM,
                    grounds = grounds()
                ) shouldBe true
                slingshot.leftClaw shouldBe (x > 8f)
                ((inRoom(slingshot.plant).x - 8f) * (x - 8f)) shouldBeLessThan 0f
                slingshot.planStrain(
                    hull = hull,
                    megaman = world(x, 1.75f),
                    room = ROOM,
                    lineY = (ROOM_Y + LINE_Y) * T
                )
                slingshot.strain.dst(world(x, 1.75f)) / T shouldBeGreaterThanOrEqual 3.99f
            }
        }
    }

    it("locks the landing where Mega Man is as the claw plants, unless he left the zone or crossed the claw") {
        fun lockedX(toX: Float, toFeet: Float): Float {
            val slingshot = aimed(4f, 1f)
            slingshot.lockLanding(
                hull = world(8f, LINE_Y),
                megaman = megaman(toX, toFeet),
                velocity = Vector2(),
                room = ROOM,
                grounds = grounds(),
                lineY = (ROOM_Y + LINE_Y) * T
            )
            return inRoom(slingshot.landing).x
        }
        lockedX(3f, 1f) shouldBe (4.3f plusOrMinus 0.001f)
        lockedX(3f, 7f) shouldBe (5f plusOrMinus 0.001f)
        lockedX(6.5f, 1f) shouldBe (5f plusOrMinus 0.001f)
    }
})
