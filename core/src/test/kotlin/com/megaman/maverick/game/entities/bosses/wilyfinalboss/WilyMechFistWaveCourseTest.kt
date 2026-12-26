package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import io.kotest.matchers.floats.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe

private const val HALF_LENGTH = WilyMechFistWaveCourse.LENGTH / 2f
private const val HALF_HEIGHT = WilyMechFistWaveCourse.HEIGHT / 2f
private const val LEFT_WALL = WilyMechFistMotion.NEAR_WALL_X
private const val RIGHT_WALL = WilyMechFistMotion.FAR_WALL_X
private const val FLOOR = WilyMechElectricAim.FLOOR_Y
private const val CEILING = WilyMechElectricAim.CEILING_Y

/** How far a side fist that sticks in a wall reaches into the room. */
private const val STUCK_FIST_OUT = WilyMechFistMotion.FIST_LONG - WilyMechFistMotion.STUCK_DEPTH

private class CoursePoint(val center: Vector2, val onWall: Boolean, val hurts: Boolean)

private fun run(fromX: Float, fromY: Float, headingX: Float, headingY: Float, reach: Float): List<CoursePoint> {
    val course = WilyMechFistWaveCourse()
    course.start(
        fromX = fromX,
        fromY = fromY,
        headingX = headingX,
        headingY = headingY,
        reach = reach,
        tilesPerSecond = WilyMechFistWaveCourse.SPEED,
        inHardMode = false
    )
    val points = ArrayList<CoursePoint>()
    var time = 0f
    var atEnd = false
    while (!atEnd) {
        time += STEP
        check(time < 10f) { "the wave does not end" }
        atEnd = course.placeAt(time)
        points.add(CoursePoint(
            center = Vector2(course.center),
            onWall = course.onWall,
            hurts = course.growth(time) >= 1f
        ))
    }
    return points
}

/** The most that a grown wave moves in one tick, with its turn around a corner. */
private const val MAX_STEP = WilyMechFistWaveCourse.LENGTH

class WilyMechFistWaveCourseTest : DescribeSpec({

    it("goes up its wall to the ceiling") {
        val points = run(
            fromX = LEFT_WALL,
            fromY = 120f,
            headingX = 0f,
            headingY = 1f,
            reach = WilyMechFistWaveCourse.REACH
        )
        points.all { it.onWall && it.center.x == LEFT_WALL + HALF_HEIGHT } shouldBe true
        points.last().center.y - HALF_LENGTH shouldBe (CEILING plusOrMinus 0.01f)
        points.last().hurts shouldBe true
    }

    for ((wall, inward) in listOf(LEFT_WALL to 1f, RIGHT_WALL to -1f)) for (reach in listOf(
        WilyMechFistWaveCourse.FLOOR_REACH,
        WilyMechFistWaveCourse.FLOOR_REACH_BESIDE_SLAM,
        WilyMechFistWaveCourse.FLOOR_REACH_BEFORE_SECOND_PUNCH,
        WilyMechFistWaveCourse.FLOOR_REACH_SHORT_OF_FAR_FIST
    )) it("comes down the wall at $wall, turns at the floor, hurts only past the stuck fist, and ends $reach out") {
        val points = run(
            fromX = wall,
            fromY = 150f,
            headingX = 0f,
            headingY = -1f,
            reach = reach
        )
        points.first().onWall shouldBe true
        val turn = points.indexOfFirst { !it.onWall }
        points.drop(turn).none { it.onWall } shouldBe true
        points.drop(turn).all { it.center.y == FLOOR - HALF_HEIGHT } shouldBe true
        points.take(turn).all { it.center.y + HALF_LENGTH <= FLOOR + 0.01f } shouldBe true
        fun distanceOut(point: CoursePoint) = (point.center.x - wall) * inward
        points.filter { it.hurts }.minOf { distanceOut(it) - HALF_LENGTH } shouldBeGreaterThanOrEqual
            STUCK_FIST_OUT - 0.01f
        distanceOut(points.last()) + HALF_LENGTH shouldBe (reach plusOrMinus 0.01f)
        points.zipWithNext { before, after -> before.center.dst(after.center) }.max() shouldBeLessThanOrEqual MAX_STEP
    }

    it("runs along the floor and up the wall ahead with what is left of its reach, but not from close to that wall") {
        val climbing = run(
            fromX = 120f,
            fromY = FLOOR,
            headingX = 1f,
            headingY = 0f,
            reach = WilyMechFistWaveCourse.REACH
        ).last()
        climbing.onWall shouldBe true
        climbing.center.x shouldBe RIGHT_WALL - HALF_HEIGHT
        val floorWay = RIGHT_WALL - 120f
        FLOOR - climbing.center.y + HALF_LENGTH shouldBe
            (WilyMechFistWaveCourse.REACH - floorWay + 2f * WilyMechFistWaveCourse.LENGTH plusOrMinus 0.01f)

        val close = run(
            fromX = RIGHT_WALL - 90f,
            fromY = FLOOR,
            headingX = 1f,
            headingY = 0f,
            reach = WilyMechFistWaveCourse.REACH
        ).last()
        close.onWall shouldBe false
        close.center.x + HALF_LENGTH shouldBe (RIGHT_WALL plusOrMinus 0.01f)

        val short = run(
            fromX = LEFT_WALL + 40f,
            fromY = FLOOR,
            headingX = 1f,
            headingY = 0f,
            reach = WilyMechFistWaveCourse.REACH_BEFORE_CUBES
        ).last()
        short.onWall shouldBe false
        short.center.x + HALF_LENGTH shouldBe
            (LEFT_WALL + 40f + WilyMechFistWaveCourse.REACH_BEFORE_CUBES + WilyMechFistWaveCourse.LENGTH plusOrMinus 0.01f)
    }
})
