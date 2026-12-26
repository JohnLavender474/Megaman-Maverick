package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.random.SeededRandom
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss.Phase2ConstVals
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldContainAll
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.floats.shouldBeLessThanOrEqual
import io.kotest.matchers.ints.shouldBeInRange
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import java.util.Random
import kotlin.math.abs

/** Tiles from the room's bottom left: Mega Man's head when he stands on a platform. */
private const val PLATFORM_HEAD_Y = 8.5f

/** Half the size of a claw tip's damage box, in tiles. */
private const val TIP_HALF = 0.375f

private fun stationTiles(station: Int) =
    WilyCapsuleStations.position(
        station = station,
        room = GameRectangle(
            x = 0f,
            y = 0f,
            width = 16f * T,
            height = 14f * T
        ),
        out = Vector2()
    ).scl(1f / T)

/** The high stations come first: left, center and right. */
private val HIGH_STATIONS = 0..2

/** The claw tip of [pose] (tiles from the claw's anchor) for the hull at [hullX], [hullY] (tiles). */
private fun tip(hullX: Float, hullY: Float, leftClaw: Boolean, pose: Vector2) = Vector2(
    hullX + (if (leftClaw) -1f else 1f) * Phase2ConstVals.TENTACLE_OFFSET_X + pose.x,
    hullY + Phase2ConstVals.TENTACLE_OFFSET_Y + pose.y
)

class WilyCapsuleStationsTest : DescribeSpec({

    val room = GameRectangle(
        x = 100f * T,
        y = 50f * T,
        width = 16f * T,
        height = 14f * T
    )

    describe("stations") {
        it("has 4 to 5 stations inside the upper half of the room, the hull clear of the walls and the ceiling") {
            WilyCapsuleStations.COUNT shouldBeInRange 4..5
            for (station in 0 until WilyCapsuleStations.COUNT) {
                val position = WilyCapsuleStations.position(
                    station = station,
                    room = room,
                    out = Vector2()
                )
                withClue("station $station at $position") {
                    (position.x - room.getX() >= 3f * T && room.getMaxX() - position.x >= 3f * T) shouldBe true
                    (position.y - room.getY() >= 7f * T && room.getMaxY() - position.y >= 2f * T) shouldBe true
                }
            }
        }
    }

    describe("platforms") {
        it("parks the high side stations so that the hanging claw tip is at a platform's inner edge, not over it") {
            for (station in HIGH_STATIONS) {
                val hull = stationTiles(station)
                for (leftClaw in listOf(true, false)) {
                    val hang = WilyCapsuleTells.pose(
                        card = WilyCapsuleCard.REST,
                        leftClaw = leftClaw,
                        attackerLeft = true,
                        out = Vector2()
                    )
                    val x = tip(
                        hullX = hull.x,
                        hullY = hull.y,
                        leftClaw = leftClaw,
                        pose = hang
                    ).x
                    withClue("station $station, left claw $leftClaw, tip x $x") {
                        (x <= 2f || x >= 4f) shouldBe true
                        (x <= 12f || x >= 14f) shouldBe true
                    }
                }
            }
        }

        it("gives the space where Mega Man stands on each platform, widened by a margin, as the path check sees it") {
            WilyCapsuleStations.PLATFORM_COUNT shouldBe 2
            val box = GameRectangle()
            WilyCapsuleStations.platformSpace(
                index = 0,
                margin = 0f,
                out = box
            )
            box.getX() shouldBe (1.5f plusOrMinus 0.001f)
            box.getMaxX() shouldBe (4.5f plusOrMinus 0.001f)
            box.getY() shouldBe (7f plusOrMinus 0.001f)
            box.getMaxY() shouldBe (PLATFORM_HEAD_Y plusOrMinus 0.001f)
            for (index in 0 until WilyCapsuleStations.PLATFORM_COUNT) {
                WilyCapsuleStations.platformSpace(
                    index = index,
                    margin = 0.5f,
                    out = box
                )
                for (tenthX in 0..160) for (tenthY in 40..120) {
                    val x = tenthX / 10f
                    val y = tenthY / 10f
                    val inBox = x > box.getX() + 0.01f && x < box.getMaxX() - 0.01f &&
                        y > box.getY() + 0.01f && y < box.getMaxY() - 0.01f
                    if (inBox) withClue("platform $index, point ($x, $y)") {
                        WilyCapsuleStations.crossesPlatformSpace(
                            fromX = x,
                            fromY = y,
                            toX = x,
                            toY = y,
                            margin = 0.5f
                        ) shouldBe true
                    }
                }
            }
        }

        it("finds a path through the space where Mega Man stands on a platform, and none beside it") {
            WilyCapsuleStations.crossesPlatformSpace(
                fromX = 5f,
                fromY = 6f,
                toX = 2f,
                toY = 9.5f,
                margin = TIP_HALF
            ) shouldBe true
            WilyCapsuleStations.crossesPlatformSpace(
                fromX = 11f,
                fromY = 6f,
                toX = 14f,
                toY = 9.5f,
                margin = TIP_HALF
            ) shouldBe true
            WilyCapsuleStations.crossesPlatformSpace(
                fromX = 3f,
                fromY = 12f,
                toX = 3f,
                toY = 10f,
                margin = TIP_HALF
            ) shouldBe false
            WilyCapsuleStations.crossesPlatformSpace(
                fromX = 5.5f,
                fromY = 6f,
                toX = 8f,
                toY = 9.5f,
                margin = TIP_HALF
            ) shouldBe false
            WilyCapsuleStations.crossesPlatformSpace(
                fromX = 8f,
                fromY = 1f,
                toX = 8f,
                toY = 13f,
                margin = TIP_HALF
            ) shouldBe false
        }

        it("tells the feet of a Mega Man on a platform from the feet on the floor, a step or in a floor jump") {
            WilyCapsuleStations.feetBelowPlatforms(7f) shouldBe false
            WilyCapsuleStations.feetBelowPlatforms(8f) shouldBe false
            WilyCapsuleStations.feetBelowPlatforms(1f) shouldBe true
            WilyCapsuleStations.feetBelowPlatforms(3f) shouldBe true
            WilyCapsuleStations.feetBelowPlatforms(4.6f) shouldBe true
        }

        it("pauses the cannon orbs inside the room and never over a platform") {
            for (tenth in -40..200) {
                val x = tenth / 10f
                val pause = WilyCapsuleStations.orbPauseX(x)
                withClue("flyout x $x, pause x $pause") {
                    pause shouldBeGreaterThanOrEqual 1f
                    pause shouldBeLessThanOrEqual 15f
                    (pause <= 2f - 0.5f || pause >= 4f + 0.5f) shouldBe true
                    (pause <= 12f - 0.5f || pause >= 14f + 0.5f) shouldBe true
                }
            }
            WilyCapsuleStations.orbPauseX(8f) shouldBe (8f plusOrMinus 0.001f)
        }
    }

    describe("rest drift") {
        it("starts at the station with no jump, swings inward from a side station and both ways at the center") {
            val period = WilyCapsuleStations.REST_DRIFT_PERIOD
            val amplitude = WilyCapsuleStations.REST_DRIFT_AMPLITUDE
            amplitude shouldBeGreaterThanOrEqual 1f
            amplitude shouldBeLessThanOrEqual 1.5f
            period shouldBeGreaterThanOrEqual 3f
            period shouldBeLessThanOrEqual 4f
            for (station in 0 until WilyCapsuleStations.COUNT) {
                WilyCapsuleStations.restDriftX(
                    station = station,
                    time = 0f
                ) shouldBe (0f plusOrMinus 0.001f)
                val inward = 8f - stationTiles(station).x
                var lowest = 0f
                var highest = 0f
                var last = 0f
                for (step in 1..Math.round(period / STEP)) {
                    val x = WilyCapsuleStations.restDriftX(
                        station = station,
                        time = step * STEP
                    )
                    withClue("station $station at ${step * STEP} s") {
                        abs(x - last) shouldBeLessThanOrEqual amplitude * 2f * Math.PI.toFloat() / period * STEP + 0.001f
                        if (inward > 0f) x shouldBeGreaterThanOrEqual -0.001f
                        if (inward < 0f) x shouldBeLessThanOrEqual 0.001f
                    }
                    lowest = minOf(lowest, x)
                    highest = maxOf(highest, x)
                    last = x
                }
                withClue("station $station") {
                    (highest - lowest) shouldBeGreaterThan amplitude * 0.9f
                    if (inward == 0f) {
                        lowest shouldBeLessThan 0f
                        highest shouldBeGreaterThan 0f
                    }
                }
            }
        }

        it("keeps every damager of the resting hull and its claws off the platforms") {
            for (station in 0 until WilyCapsuleStations.COUNT) {
                val parked = stationTiles(station)
                val poses = listOf(true, false).map { leftClaw ->
                    val anchor = tip(
                        hullX = parked.x,
                        hullY = parked.y,
                        leftClaw = leftClaw,
                        pose = Vector2()
                    )
                    leftClaw to WilyCapsuleTells.restPose(
                        leftClaw = leftClaw,
                        anchorX = anchor.x,
                        anchorY = anchor.y,
                        out = Vector2()
                    )
                }
                for (step in 0..Math.round(WilyCapsuleStations.REST_DRIFT_PERIOD / STEP)) {
                    val hullX = parked.x + WilyCapsuleStations.restDriftX(
                        station = station,
                        time = step * STEP
                    )
                    val hullY = parked.y
                    withClue("station $station, hull x $hullX") {
                        WilyCapsuleStations.crossesPlatformSpace(
                            fromX = hullX - 1.5f,
                            fromY = hullY - 2f,
                            toX = hullX + 1.5f,
                            toY = hullY - 2f,
                            margin = 0f
                        ) shouldBe false
                        WilyCapsuleStations.crossesPlatformSpace(
                            fromX = hullX - 3f,
                            fromY = hullY + 0.5f,
                            toX = hullX + 3f,
                            toY = hullY + 0.5f,
                            margin = 0f
                        ) shouldBe false
                        WilyCapsuleStations.crossesPlatformSpace(
                            fromX = hullX - 2f,
                            fromY = hullY + 0.5f,
                            toX = hullX - 2f,
                            toY = hullY + 0.5f,
                            margin = 1f
                        ) shouldBe false
                        WilyCapsuleStations.crossesPlatformSpace(
                            fromX = hullX + 2f,
                            fromY = hullY + 0.5f,
                            toX = hullX + 2f,
                            toY = hullY + 0.5f,
                            margin = 1f
                        ) shouldBe false
                        for ((leftClaw, pose) in poses) {
                            val tip = tip(
                                hullX = hullX,
                                hullY = hullY,
                                leftClaw = leftClaw,
                                pose = pose
                            )
                            WilyCapsuleStations.crossesPlatformSpace(
                                fromX = tip.x,
                                fromY = tip.y,
                                toX = tip.x,
                                toY = tip.y,
                                margin = TIP_HALF
                            ) shouldBe false
                        }
                    }
                }
            }
        }
    }

    describe("next") {
        it("moves to another station for every card but a dive and a slingshot, and visits every station") {
            val random = SeededRandom(Random(7L))
            val visited = HashSet<Int>()
            var current = 0
            for (card in WilyCapsuleCard.entries) {
                if (card == WilyCapsuleCard.DIVE || card == WilyCapsuleCard.SLINGSHOT) continue
                repeat(40) {
                    val next = WilyCapsuleStations.next(
                        current = current,
                        card = card,
                        megamanX = room.getX() + 3f * T,
                        room = room,
                        random = random
                    )
                    next shouldNotBe current
                    visited.add(next)
                    current = next
                }
            }
            visited shouldContainAll (0 until WilyCapsuleStations.COUNT).toList()
        }

        it("sways low from the center station, from any station") {
            val random = SeededRandom(Random(7L))
            for (current in -1 until WilyCapsuleStations.COUNT) {
                val station = WilyCapsuleStations.next(
                    current = current,
                    card = WilyCapsuleCard.SLINGSHOT,
                    megamanX = room.getX() + 3f * T,
                    room = room,
                    random = random
                )
                station shouldBe WilyCapsuleStations.CENTER
                (WilyCapsuleStations.position(
                    station = station,
                    room = room,
                    out = Vector2()
                ).x - room.getX()) shouldBe (8f * T plusOrMinus 0.01f)
            }
        }

        it("dives from the high station nearest Mega Man") {
            val random = SeededRandom(Random(7L))
            for (megamanTile in 0..16) {
                val megamanX = room.getX() + megamanTile * T
                val station = WilyCapsuleStations.next(
                    current = 0,
                    card = WilyCapsuleCard.DIVE,
                    megamanX = megamanX,
                    room = room,
                    random = random
                )
                (station in HIGH_STATIONS) shouldBe true
                val chosen = abs(WilyCapsuleStations.position(
                    station = station,
                    room = room,
                    out = Vector2()
                ).x - megamanX)
                for (other in HIGH_STATIONS) {
                    val distance = abs(WilyCapsuleStations.position(
                        station = other,
                        room = room,
                        out = Vector2()
                    ).x - megamanX)
                    withClue("Mega Man at tile $megamanTile, station $station vs $other") {
                        (chosen <= distance) shouldBe true
                    }
                }
            }
        }
    }
})
