package com.megaman.maverick.game.entities.enemies

import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Facing
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class SuctionRollerRulesTest : DescribeSpec({

    describe("faceOnFloor") {
        for (facing in Facing.entries) {
            it("turns left when the player is wholly on the left: from $facing") {
                SuctionRollerRules.faceOnFloor(
                    facing = facing,
                    playerMin = 1f,
                    playerMax = 1.99f,
                    selfMin = 2f,
                    selfMax = 3f
                ) shouldBe Facing.LEFT
            }

            it("turns right when the player is wholly on the right: from $facing") {
                SuctionRollerRules.faceOnFloor(
                    facing = facing,
                    playerMin = 3.01f,
                    playerMax = 4f,
                    selfMin = 2f,
                    selfMax = 3f
                ) shouldBe Facing.RIGHT
            }

            it("keeps its facing while the player overlaps it along the floor, edges included: $facing") {
                for ((playerMin, playerMax) in listOf(1f to 2f, 2.5f to 2.6f, 3f to 4f, 0f to 9f)) {
                    SuctionRollerRules.faceOnFloor(
                        facing = facing,
                        playerMin = playerMin,
                        playerMax = playerMax,
                        selfMin = 2f,
                        selfMax = 3f
                    ) shouldBe facing
                }
            }
        }
    }

    describe("dropsAtWallTop") {
        it("drops only when the player is wholly behind it") {
            SuctionRollerRules.dropsAtWallTop(
                playerMax = 1.99f,
                selfMin = 2f
            ) shouldBe true
            SuctionRollerRules.dropsAtWallTop(
                playerMax = 2f,
                selfMin = 2f
            ) shouldBe false
            SuctionRollerRules.dropsAtWallTop(
                playerMax = 5f,
                selfMin = 2f
            ) shouldBe false
        }
    }

    describe("atOuterEdge") {
        for (frame in Direction.entries) for (gravity in Direction.entries) {
            val expected = if (frame == gravity) SuctionRollerOuterEdge.FALL else SuctionRollerOuterEdge.WRAP
            it("frame $frame, gravity $gravity: $expected") {
                SuctionRollerRules.atOuterEdge(
                    frame = frame,
                    gravity = gravity
                ) shouldBe expected
            }
        }
    }

    describe("atCeiling") {
        for (frame in Direction.entries) for (gravity in Direction.entries) for (standable in listOf(true, false)) {
            val expected = when {
                frame == Direction.UP && gravity == Direction.UP -> SuctionRollerCeiling.PRESS
                standable -> SuctionRollerCeiling.TURN
                else -> SuctionRollerCeiling.RELEASE
            }
            it("frame $frame, gravity $gravity, standable $standable: $expected") {
                SuctionRollerRules.atCeiling(
                    frame = frame,
                    gravity = gravity,
                    ceilingStandable = standable
                ) shouldBe expected
            }
        }
    }

    describe("facingAfterLetGo") {
        for (frame in Direction.entries) for (gravity in Direction.entries) for (fromClimb in listOf(true, false)) {
            val flips = gravity == frame.getOpposite() && !fromClimb
            it("frame $frame, gravity $gravity, from a climb $fromClimb: flips $flips") {
                for (facing in Facing.entries) {
                    SuctionRollerRules.facingAfterLetGo(
                        facing = facing,
                        frame = frame,
                        gravity = gravity,
                        fromClimb = fromClimb
                    ) shouldBe if (flips) facing.opposite() else facing
                }
            }
        }
    }
})
