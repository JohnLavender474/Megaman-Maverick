package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.random.GameRandom
import com.maverick.game.engine.common.random.SeededRandom
import com.maverick.game.engine.common.shapes.GameRectangle
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.floats.shouldBeLessThanOrEqual
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import kotlin.math.abs

private const val ROOM_X = 3f
private const val ROOM_Y = 5f
private const val MIN_FLIGHT = 6f
private const val PLATFORM_FEET = 7f
private val ROOM = GameRectangle(
    x = ROOM_X * T,
    y = ROOM_Y * T,
    width = 16f * T,
    height = 14f * T
)

private fun world(x: Float, y: Float) = Vector2((ROOM_X + x) * T, (ROOM_Y + y) * T)

private fun inRoom(point: Vector2) = Vector2(point).scl(1f / T).sub(ROOM_X, ROOM_Y)

/** Mega Man's bounds with his center at [x] and his feet at [feet] (tiles in the room). */
private fun megaman(x: Float, feet: Float) =
    GameRectangle(
        x = (ROOM_X + x - 0.5f) * T,
        y = (ROOM_Y + feet) * T,
        width = T,
        height = STAND_HEIGHT * T
    )

/** One aim of the hull at ([hullX], [hullY]); null when no point fits. */
private fun aimed(
    x: Float,
    feet: Float,
    hullX: Float,
    hullY: Float,
    random: GameRandom = SeededRandom(1L),
    bottomBarrel: Boolean = false,
    fake: Boolean = false,
    avoid: WilyCapsuleSlingshotPoint? = null,
    waits: Boolean = true
): WilyCapsuleSlingshot? {
    val slingshot = WilyCapsuleSlingshot()
    val aims = slingshot.aim(
        hullCenter = world(
            x = hullX,
            y = hullY
        ),
        megamanBounds = megaman(
            x = x,
            feet = feet
        ),
        room = ROOM,
        bottomBarrel = bottomBarrel,
        random = random,
        isFakeSnap = fake,
        avoid = avoid,
        hullWaits = waits
    )
    return if (aims) slingshot else null
}

/** Where Mega Man can stand or hang in the left half of the room: center x and feet. */
private val PLACES = (3..16).map {
    it / 2f to floorUnder(
        x = it / 2f,
        feet = 2f
    )
} +
    (6..22).map { 0.75f to it / 2f } + (3..9).map { it / 2f to PLATFORM_FEET }

/** Places of the hull, from the starts and from the ends of a chain of snaps, both sides. */
private fun hulls(bottomBarrel: Boolean): List<Vector2> {
    val out = ArrayList<Vector2>()
    val random = SeededRandom(1L)
    for (chain in 1..12) {
        var hull = if (bottomBarrel) Vector2(11.65f, 5.65f) else Vector2(11.65f, 4.35f)
        for (snap in 0 until 4) {
            out.add(hull)
            val aim = aimed(
                x = PLACES[(chain * 7 + snap * 5) % PLACES.size].first,
                feet = PLACES[(chain * 7 + snap * 5) % PLACES.size].second,
                hullX = hull.x,
                hullY = hull.y,
                random = random,
                bottomBarrel = bottomBarrel,
                waits = false
            )!!
            hull = inRoom(aim.rest)
        }
    }
    return out
}

/** Whether Mega Man is on the hull or right beside it, where any snap touches him at once. */
private fun beside(hull: Vector2, x: Float, feet: Float, bottomBarrel: Boolean) =
    abs(hull.x - x) < 4.2f && feet < hull.y + 3.75f && feet + STAND_HEIGHT > hull.y - (if (bottomBarrel) 3.75f else 2.5f)

class WilyCapsuleSlingshotTest : DescribeSpec({

    for (bottomBarrel in listOf(false, true)) {
        it("plants only at its fixed points, across the room from the hull, and flies 6 tiles or more (barrel=$bottomBarrel)") {
            var checked = 0
            val random = SeededRandom(2L)
            for (hull in hulls(bottomBarrel)) for ((x, feet) in PLACES) for (draw in 1..4) for (fake in listOf(false, true)) {
                val slingshot = aimed(
                    x = x,
                    feet = feet,
                    hullX = hull.x,
                    hullY = hull.y,
                    random = random,
                    bottomBarrel = bottomBarrel,
                    fake = fake
                ) ?: continue
                checked++
                val plant = inRoom(slingshot.plant)
                val right = plant.x > 8f
                val point = slingshot.point
                withClue("Mega Man $x, $feet, hull $hull: $point at $plant") {
                    plant.epsilonEquals(if (right) 16f - point.x else point.x, point.y, 0.001f) shouldBe true
                    slingshot.plantDirection shouldBe
                        Vector2(if (right) -point.directionX else point.directionX, point.directionY)
                    right shouldBe (hull.x < 8f)
                    slingshot.leftClaw shouldBe (right == fake)
                    val flight = slingshot.strain.dst(slingshot.stop) / T
                    if (!fake) flight shouldBeGreaterThanOrEqual MIN_FLIGHT
                }
            }
            checked shouldBeGreaterThan 1000
        }

        it("finds a point for every place of Mega Man that is not at the hull, for a snap and after a fake (barrel=$bottomBarrel)") {
            val faults = LinkedHashSet<String>()
            for (hull in hulls(bottomBarrel)) for ((x, feet) in PLACES) for (mirrored in listOf(false, true)) {
                val placeX = if (mirrored) 16f - x else x
                if (beside(
                    hull = hull,
                    x = placeX,
                    feet = feet,
                    bottomBarrel = bottomBarrel
                )) continue
                for (avoid in listOf(null) + WilyCapsuleSlingshotPoint.entries) if (aimed(
                        x = placeX,
                        feet = feet,
                        hullX = hull.x,
                        hullY = hull.y,
                        bottomBarrel = bottomBarrel,
                        avoid = avoid
                    ) == null
                ) faults.add("$placeX, $feet from $hull, avoid $avoid")
            }
            faults.joinToString("\n") shouldBe ""
        }
    }

    it("strains, flies and bounces on one straight line through the hull's place to the claw, inside the room") {
        var checked = 0
        for (hull in hulls(false)) for ((x, feet) in PLACES) {
            val slingshot = aimed(
                x = x,
                feet = feet,
                hullX = hull.x,
                hullY = hull.y
            ) ?: continue
            checked++
            val plant = inRoom(slingshot.plant)
            val stop = inRoom(slingshot.stop)
            val strain = inRoom(slingshot.strain)
            val rest = inRoom(slingshot.rest)
            val way = Vector2(stop).sub(hull).nor()
            withClue("Mega Man $x, $feet, hull $hull, strain $strain, stop $stop, claw $plant") {
                for (point in listOf(plant, strain, rest)) abs(way.crs(Vector2(point).sub(hull))) shouldBeLessThan 0.02f
                way.dot(Vector2(plant).sub(stop)) shouldBeGreaterThanOrEqual -0.001f
                way.dot(Vector2(strain).sub(hull)) shouldBeLessThanOrEqual 0.001f
                strain.dst(hull) shouldBeLessThanOrEqual 1.401f
                way.dot(Vector2(rest).sub(stop)) shouldBe (-1f plusOrMinus 0.001f)
                for (point in listOf(strain, stop)) {
                    point.x shouldBeGreaterThanOrEqual 3.349f
                    point.x shouldBeLessThanOrEqual 12.651f
                    point.y shouldBeGreaterThanOrEqual 3.749f
                    point.y shouldBeLessThanOrEqual 11.251f
                }
                for (k in 0..20) {
                    val point = inRoom(slingshot.snapPoint(
                        time = k / 40f,
                        duration = 0.5f,
                        out = Vector2()
                    ))
                    abs(way.crs(Vector2(point).sub(hull))) shouldBeLessThan 0.02f
                }
            }
        }
        checked shouldBeGreaterThan 1000
    }

    it("mirrors every place over the room's middle") {
        var checked = 0
        for ((x, feet) in PLACES) for (seed in listOf(1L, 1000L, 100000L)) withClue("$x, $feet") {
            val left = aimed(
                x = x,
                feet = feet,
                hullX = 11.65f,
                hullY = 4.35f,
                random = SeededRandom(seed)
            )
            val right = aimed(
                x = 16f - x,
                feet = feet,
                hullX = 4.35f,
                hullY = 4.35f,
                random = SeededRandom(seed)
            )
            (left == null) shouldBe (right == null)
            if (left == null || right == null) return@withClue
            checked++
            right.point shouldBe left.point
            right.leftClaw shouldBe !left.leftClaw
            for ((a, b) in listOf(left.plant to right.plant, left.strain to right.strain, left.stop to right.stop))
                inRoom(b).epsilonEquals(16f - inRoom(a).x, inRoom(a).y, 0.001f) shouldBe true
        }
        checked shouldBeGreaterThan 2 * PLACES.size
    }

    describe("choice") {
        fun points(x: Float, feet: Float, hullY: Float = 4.35f, bottomBarrel: Boolean = false) =
            SeededRandom(3L).let { random ->
                (1..60).map {
                    aimed(
                        x = x,
                        feet = feet,
                        hullX = 11.65f,
                        hullY = hullY,
                        random = random,
                        bottomBarrel = bottomBarrel
                    )!!.point
                }
            }

        it("takes the line that meets Mega Man most of the time, and another one now and then while he stays") {
            for ((place, point) in listOf(
                (3f to 1f) to WilyCapsuleSlingshotPoint.LOW,
                (1.5f to 1f) to WilyCapsuleSlingshotPoint.LOW,
                (0.75f to 11f) to WilyCapsuleSlingshotPoint.CEILING
            )) withClue("Mega Man at $place") {
                val points = points(
                    x = place.first,
                    feet = place.second
                )
                points.count { it == point } shouldBeGreaterThan points.size / 2
                points.toSet().size shouldBeGreaterThan 1
            }
        }

        it("takes any of the lines that meet him, not always the same one") {
            val points = points(
                x = 4.2f,
                feet = 2f
            )
            for (point in listOf(WilyCapsuleSlingshotPoint.LEDGE, WilyCapsuleSlingshotPoint.MID))
                withClue(point) { points.count { it == point } shouldBeGreaterThan points.size / 4 }
        }

        it("never plants on a Mega Man on the wall, nor under him where he has to drop when the hull comes at him") {
            val high = points(
                x = 0.75f,
                feet = 8f
            )
            for (point in listOf(WilyCapsuleSlingshotPoint.HIGH, WilyCapsuleSlingshotPoint.MID)) high shouldNotContain point
            val rider = points(
                x = 3f,
                feet = 7f
            )
            rider shouldContain WilyCapsuleSlingshotPoint.PLATFORM
            for (point in listOf(WilyCapsuleSlingshotPoint.LOW, WilyCapsuleSlingshotPoint.LEDGE)) rider shouldNotContain point
        }

        it("brings the bottom barrel over Mega Man on the floor only high enough to duck under") {
            points(
                x = 3f,
                feet = 1f,
                hullY = 5.65f,
                bottomBarrel = true
            ) shouldNotContain WilyCapsuleSlingshotPoint.LOW
            points(
                x = 3f,
                feet = 1f,
                hullY = 5.65f,
                bottomBarrel = true
            ) shouldContain WilyCapsuleSlingshotPoint.LEDGE
            points(
                x = 3f,
                feet = 1f,
                hullY = 5.65f
            ) shouldContain WilyCapsuleSlingshotPoint.LOW
        }

        it("takes another point after a fake") {
            val random = SeededRandom(4L)
            val placesWithTwoFairPoints = PLACES.filter { it.second != PLATFORM_FEET }
            var checked = 0
            for ((x, feet) in placesWithTwoFairPoints) for (draw in 1..8) {
                val fake = aimed(
                    x = x,
                    feet = feet,
                    hullX = 11.65f,
                    hullY = 4.35f,
                    random = random,
                    fake = true
                ) ?: continue
                val snap = aimed(
                    x = x,
                    feet = feet,
                    hullX = 11.65f,
                    hullY = 4.35f,
                    random = random,
                    avoid = fake.point
                ) ?: continue
                checked++
                withClue("Mega Man at $x, $feet") { (snap.point == fake.point) shouldBe false }
            }
            checked shouldBeGreaterThan 4 * placesWithTwoFairPoints.size
        }

        it("waits while Mega Man is in the way of every shot, and shoots when it no longer waits") {
            aimed(
                x = 9.5f,
                feet = 1f,
                hullX = 11.65f,
                hullY = 4.35f
            ) shouldBe null
            (aimed(
                x = 9.5f,
                feet = 1f,
                hullX = 11.65f,
                hullY = 4.35f,
                waits = false
            ) == null) shouldBe false
        }
    }

    it("strains no closer than 0.3 tiles to a Mega Man behind the hull") {
        val free = aimed(
            x = 3f,
            feet = 1f,
            hullX = 11.65f,
            hullY = 4.35f,
            waits = false
        )!!
        val blocked = aimed(
            x = 15.25f,
            feet = 3f,
            hullX = 11.65f,
            hullY = 4.35f,
            waits = false
        )!!
        inRoom(free.strain).x shouldBe (12.65f plusOrMinus 0.001f)
        inRoom(blocked.strain).x + 2.45f shouldBeLessThan 14.75f
        inRoom(blocked.strain).x shouldBeLessThan inRoom(free.strain).x
    }

    it("starts beside the wall away from Mega Man, level with the low crossing, or higher with the bottom barrel on") {
        for ((x, startX) in listOf(3f to 11.65f, 7.9f to 11.65f, 8.1f to 4.35f, 15f to 4.35f))
            for ((bottomBarrel, y) in listOf(false to 4.35f, true to 5.65f)) {
                val start = WilyCapsuleSlingshot().startPoint(
                    megamanX = world(
                        x = x,
                        y = 1f
                    ).x,
                    room = ROOM,
                    bottomBarrel = bottomBarrel,
                    out = Vector2()
                )
                inRoom(start).epsilonEquals(startX, y, 0.001f) shouldBe true
            }
    }

    it("holds the top speed between a short speed-up and a short stop") {
        for (topSpeed in listOf(11f, 13f)) for (distance in listOf(3f, 6f, 9f, 12f)) {
            val duration = WilyCapsuleSlingshot.snapDuration(
                distance = distance,
                topSpeed = topSpeed
            )
            fun at(time: Float) = distance * WilyCapsuleSlingshot.snapProgress(
                time = time,
                duration = duration
            )
            withClue("$distance tiles at $topSpeed, $duration s") {
                at(0f) shouldBe 0f
                at(duration) shouldBe (distance plusOrMinus 0.001f)
                val speeds = (1..100).map { (at(duration * it / 100f) - at(duration * (it - 1) / 100f)) * 100f / duration }
                speeds.min() shouldBeGreaterThan 0f
                speeds.max() shouldBe (topSpeed plusOrMinus 0.05f)
                speeds.first() shouldBeLessThan speeds.max() * 0.1f
                speeds.last() shouldBeLessThan speeds.max() * 0.1f
            }
        }
    }
})
