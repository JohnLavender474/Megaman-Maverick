package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss.Phase2ConstVals
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldBeIn
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlin.math.abs

private val ATTACKS = WilyCapsuleCard.entries.filter { it != WilyCapsuleCard.REST && it != WilyCapsuleCard.COLLAPSE }

private fun pose(card: WilyCapsuleCard, leftClaw: Boolean, attackerLeft: Boolean) = WilyCapsuleTells.pose(
    card = card,
    leftClaw = leftClaw,
    attackerLeft = attackerLeft,
    out = Vector2()
)

/** Half the size of a claw tip's damage box, in tiles. */
private const val TIP_HALF = 0.375f

/** How far the sine drift and the wander can take a drifting claw tip from its pose, in tiles. */
private const val TIP_NOISE = 1.5f

/** The clearance of a tell's path from a platform's space, in tiles: the drawn claw trails the tip's path. */
private const val TELL_PATH_CLEARANCE = 0.6f

/** The anchor of a claw (tiles from the room's bottom left) when the hull is at [station]. */
private fun anchorAt(station: Int, leftClaw: Boolean): Vector2 {
    val hull = WilyCapsuleStations.position(
        station = station,
        room = GameRectangle(
            x = 0f,
            y = 0f,
            width = 16f * T,
            height = 14f * T
        ),
        out = Vector2()
    ).scl(1f / T)
    return Vector2(
        hull.x + (if (leftClaw) -1f else 1f) * Phase2ConstVals.TENTACLE_OFFSET_X,
        hull.y + Phase2ConstVals.TENTACLE_OFFSET_Y
    )
}

/** Whether a charge from [station] is never dealt at a Mega Man on the platform on the side of the claw. */
private fun chargeSparesPlatform(station: Int, leftClaw: Boolean): Boolean {
    val hull = WilyCapsuleStations.position(
        station = station,
        room = GameRectangle(
            x = 0f,
            y = 0f,
            width = 16f * T,
            height = 14f * T
        ),
        out = Vector2()
    ).scl(1f / T)
    val rider = WilyCapsuleStations.platformSpace(
        index = if (leftClaw) 0 else 1,
        margin = 0f,
        out = GameRectangle()
    )
    val places = listOf(rider.getX(), rider.getMaxX())
    return places.all { hull.dst(it, rider.getCenter(Vector2()).y) < Phase2ConstVals.CHARGE_MIN_START_DISTANCE }
}

class WilyCapsuleTellsTest : DescribeSpec({

    val restPose = pose(
        card = WilyCapsuleCard.REST,
        leftClaw = true,
        attackerLeft = true
    )

    describe("face and sound") {
        it("gives each attack an existing phase 2 face and a sound, and the rest card neither") {
            for (card in ATTACKS) withClue(card) {
                WilyCapsuleTells.face(card) shouldBeIn listOf("angry", "laugh")
                WilyCapsuleTells.sound(card).shouldNotBeNull()
            }
            for (card in listOf(WilyCapsuleCard.REST, WilyCapsuleCard.COLLAPSE)) withClue(card) {
                WilyCapsuleTells.face(card).shouldBeNull()
                WilyCapsuleTells.sound(card).shouldBeNull()
            }
        }

        it("gives each attack its own sound") {
            ATTACKS.map { WilyCapsuleTells.sound(it) }.toSet().size shouldBe ATTACKS.size
        }
    }

    describe("pose") {
        it("hangs both claws below their anchors for the rest card") {
            restPose.y shouldBeLessThan 0f
            pose(
                card = WilyCapsuleCard.REST,
                leftClaw = false,
                attackerLeft = true
            ) shouldBe Vector2(-restPose.x, restPose.y)
        }

        it("gives each attack a pose of its own") {
            val poses = ATTACKS.map {
                pose(
                    card = it,
                    leftClaw = true,
                    attackerLeft = true
                )
            }
            poses.toSet().size shouldBe ATTACKS.size
            for (p in poses) p shouldNotBe restPose
        }

        it("mirrors the pose of the right claw") {
            for (card in WilyCapsuleCard.entries) for (attackerLeft in listOf(true, false)) withClue("$card $attackerLeft") {
                val left = pose(
                    card = card,
                    leftClaw = true,
                    attackerLeft = attackerLeft
                )
                val right = pose(
                    card = card,
                    leftClaw = false,
                    attackerLeft = !attackerLeft
                )
                right shouldBe Vector2(-left.x, left.y)
            }
        }

        it("pulls back and up only the attacking claw of a lunge or a pin; the other one hangs") {
            for (card in listOf(WilyCapsuleCard.LUNGE, WilyCapsuleCard.PIN)) withClue(card) {
                val attacker = pose(
                    card = card,
                    leftClaw = true,
                    attackerLeft = true
                )
                attacker.x shouldBeLessThan restPose.x
                attacker.y shouldBeGreaterThan 0f
                pose(
                    card = card,
                    leftClaw = false,
                    attackerLeft = true
                ) shouldBe Vector2(-restPose.x, restPose.y)
            }
        }

        it("reaches both claws down for a walk, lower than the hang") {
            for (leftClaw in listOf(true, false)) withClue(leftClaw) {
                pose(
                    card = WilyCapsuleCard.WALK,
                    leftClaw = leftClaw,
                    attackerLeft = true
                ).y shouldBeLessThan restPose.y - 1f
            }
        }

        it("lets both claws hang limp below their anchors in a collapse") {
            for (leftClaw in listOf(true, false)) withClue(leftClaw) {
                val limp = pose(
                    card = WilyCapsuleCard.COLLAPSE,
                    leftClaw = leftClaw,
                    attackerLeft = true
                )
                limp.y shouldBeLessThan 0f
                limp shouldNotBe pose(
                    card = WilyCapsuleCard.REST,
                    leftClaw = leftClaw,
                    attackerLeft = true
                )
            }
        }

        it("raises both claws above their anchors for a dive") {
            pose(
                card = WilyCapsuleCard.DIVE,
                leftClaw = true,
                attackerLeft = true
            ).y shouldBeGreaterThan 1f
            pose(
                card = WilyCapsuleCard.DIVE,
                leftClaw = false,
                attackerLeft = true
            ).y shouldBeGreaterThan 1f
        }
    }

    describe("rest pose") {
        it("hangs the claws away from the hull, and down and inward where a hanging tip would be over a platform") {
            for (station in 0 until WilyCapsuleStations.COUNT) for (leftClaw in listOf(true, false)) {
                val anchor = anchorAt(
                    station = station,
                    leftClaw = leftClaw
                )
                val rest = WilyCapsuleTells.restPose(
                    leftClaw = leftClaw,
                    anchorX = anchor.x,
                    anchorY = anchor.y,
                    out = Vector2()
                )
                val hang = pose(
                    card = WilyCapsuleCard.REST,
                    leftClaw = leftClaw,
                    attackerLeft = true
                )
                val hangOverPlatform = WilyCapsuleStations.crossesPlatformSpace(
                    fromX = anchor.x + hang.x,
                    fromY = anchor.y + hang.y,
                    toX = anchor.x + hang.x,
                    toY = anchor.y + hang.y,
                    margin = TIP_HALF
                )
                withClue("station $station, left claw $leftClaw, rest $rest") {
                    rest.len() shouldBeGreaterThan 1.75f
                    rest.y shouldBeLessThan -1.5f
                    if (!hangOverPlatform) rest shouldBe hang
                    else {
                        (if (leftClaw) rest.x else -rest.x) shouldBeGreaterThan 1f
                        val tipX = anchor.x + rest.x
                        val tipY = anchor.y + rest.y
                        for (i in 0 until WilyCapsuleStations.PLATFORM_COUNT) {
                            val box = WilyCapsuleStations.platformSpace(
                                index = i,
                                margin = Phase2ConstVals.CLAW_KEEP_OUT_MARGIN,
                                out = GameRectangle()
                            )
                            val drifts = tipX + TIP_NOISE > box.getX() && tipX - TIP_NOISE < box.getMaxX() &&
                                tipY + TIP_NOISE > box.getY() && tipY - TIP_NOISE < box.getMaxY()
                            withClue("drifts into the keep-out box of platform $i") { drifts shouldBe false }
                        }
                    }
                }
            }
            val center = anchorAt(
                station = WilyCapsuleStations.CENTER,
                leftClaw = true
            )
            WilyCapsuleTells.restPose(
                leftClaw = true,
                anchorX = center.x,
                anchorY = center.y,
                out = Vector2()
            ) shouldBe
                restPose
        }

        it("tucks both claws under the hull, mirrored") {
            val left = WilyCapsuleTells.tuckPose(
                leftClaw = true,
                out = Vector2()
            )
            left shouldBe Vector2(1f, -1f)
            WilyCapsuleTells.tuckPose(
                leftClaw = false,
                out = Vector2()
            ) shouldBe Vector2(-left.x, left.y)
        }

        it("folds both claws up beside the hull, mirrored, over a Mega Man who ducks under it") {
            val left = WilyCapsuleTells.foldPose(
                leftClaw = true,
                out = Vector2()
            )
            left.x shouldBeLessThan 0f
            left.y shouldBeGreaterThan 1f
            WilyCapsuleTells.foldPose(
                leftClaw = false,
                out = Vector2()
            ) shouldBe Vector2(-left.x, left.y)
        }

        it("opens the jaws of a charge ahead of the hull, one claw on each side of the aim, and closes them to the aim") {
            for (angle in listOf(180f, 200f, 225f, 260f, 270f, 280f, 315f, 340f, 0f)) withClue("aim at $angle degrees") {
                val aim = Vector2(1f, 0f).setAngleDeg(angle)
                fun open(leftClaw: Boolean) = WilyCapsuleTells.openJaw(
                    leftClaw = leftClaw,
                    directionX = aim.x,
                    directionY = aim.y,
                    out = Vector2()
                )
                fun closed(leftClaw: Boolean) = WilyCapsuleTells.closedJaw(
                    leftClaw = leftClaw,
                    directionX = aim.x,
                    directionY = aim.y,
                    out = Vector2()
                )
                val left = open(leftClaw = true)
                val right = open(leftClaw = false)
                for (tip in listOf(left, right)) aim.dot(tip) shouldBeGreaterThan 2f
                aim.crs(left) * aim.crs(right) shouldBeLessThan 0f
                left.x shouldBeLessThan right.x + 0.001f
                left.dst(right) shouldBeGreaterThan 1.9f
                closed(leftClaw = true).dst(closed(leftClaw = false)) shouldBeLessThan 1f
            }
        }
    }

    describe("tell pose in the room") {
        it("moves the attacking claw of a lunge or a pin to its pose on a path that passes no platform") {
            for (station in 0 until WilyCapsuleStations.COUNT) for (card in listOf(WilyCapsuleCard.LUNGE, WilyCapsuleCard.PIN))
                for (attackerLeft in listOf(true, false)) {
                    val anchor = anchorAt(
                        station = station,
                        leftClaw = attackerLeft
                    )
                    val starts = listOf(
                        WilyCapsuleTells.restPose(
                            leftClaw = attackerLeft,
                            anchorX = anchor.x,
                            anchorY = anchor.y,
                            out = Vector2()
                        )
                    )
                    for (from in starts) {
                        val to = WilyCapsuleTells.tellPose(
                            card = card,
                            leftClaw = attackerLeft,
                            attackerLeft = attackerLeft,
                            anchorX = anchor.x,
                            anchorY = anchor.y,
                            fromX = from.x,
                            fromY = from.y,
                            out = Vector2()
                        )
                        withClue("$card station $station attacker left $attackerLeft from $from to $to") {
                            WilyCapsuleStations.crossesPlatformSpace(
                                fromX = anchor.x + from.x,
                                fromY = anchor.y + from.y,
                                toX = anchor.x + to.x,
                                toY = anchor.y + to.y,
                                margin = TELL_PATH_CLEARANCE
                            ) shouldBe false
                            abs(to.x) shouldBe abs(pose(
                                card = card,
                                leftClaw = attackerLeft,
                                attackerLeft = attackerLeft
                            ).x)
                            to.y shouldBe pose(
                                card = card,
                                leftClaw = attackerLeft,
                                attackerLeft = attackerLeft
                            ).y
                        }
                    }
                }
        }

        it("keeps the other claw of a lunge or a pin in its rest pose, at every station") {
            for (station in 0 until WilyCapsuleStations.COUNT) for (card in listOf(WilyCapsuleCard.LUNGE, WilyCapsuleCard.PIN))
                for (attackerLeft in listOf(true, false)) {
                    val leftClaw = !attackerLeft
                    val anchor = anchorAt(
                        station = station,
                        leftClaw = leftClaw
                    )
                    val rest = WilyCapsuleTells.restPose(
                        leftClaw = leftClaw,
                        anchorX = anchor.x,
                        anchorY = anchor.y,
                        out = Vector2()
                    )
                    withClue("$card station $station attacker left $attackerLeft") {
                        WilyCapsuleTells.tellPose(
                            card = card,
                            leftClaw = leftClaw,
                            attackerLeft = attackerLeft,
                            anchorX = anchor.x,
                            anchorY = anchor.y,
                            fromX = rest.x,
                            fromY = rest.y,
                            out = Vector2()
                        ) shouldBe rest
                    }
                }
        }

        it("holds the slingshot's spread over the platforms at the center station, with room for the drift") {
            for (leftClaw in listOf(true, false)) {
                val anchor = anchorAt(
                    station = WilyCapsuleStations.CENTER,
                    leftClaw = leftClaw
                )
                val from = WilyCapsuleTells.restPose(
                    leftClaw = leftClaw,
                    anchorX = anchor.x,
                    anchorY = anchor.y,
                    out = Vector2()
                )
                val spread = pose(
                    card = WilyCapsuleCard.SLINGSHOT,
                    leftClaw = leftClaw,
                    attackerLeft = true
                )
                val hang = pose(
                    card = WilyCapsuleCard.REST,
                    leftClaw = leftClaw,
                    attackerLeft = true
                )
                withClue("left claw $leftClaw") {
                    WilyCapsuleStations.crossesPlatformSpace(
                        fromX = anchor.x + spread.x,
                        fromY = anchor.y + spread.y,
                        toX = anchor.x + spread.x,
                        toY = anchor.y + spread.y,
                        margin = TIP_HALF + TIP_NOISE
                    ) shouldBe false
                    WilyCapsuleStations.crossesPlatformSpace(
                        fromX = anchor.x + from.x,
                        fromY = anchor.y + from.y,
                        toX = anchor.x + spread.x,
                        toY = anchor.y + spread.y,
                        margin = TIP_HALF
                    ) shouldBe false
                    WilyCapsuleStations.crossesPlatformSpace(
                        fromX = anchor.x + spread.x,
                        fromY = anchor.y + spread.y,
                        toX = anchor.x + hang.x,
                        toY = anchor.y + hang.y,
                        margin = TIP_HALF
                    ) shouldBe false
                }
            }
        }

        it("swings the claws of a charge wide if that path is clear, else up over the hull, and passes only a platform too near for a charge") {
            for (station in 0 until WilyCapsuleStations.COUNT) for (leftClaw in listOf(true, false)) {
                val anchor = anchorAt(
                    station = station,
                    leftClaw = leftClaw
                )
                val inward = if (leftClaw) 1f else -1f
                for (from in listOf(
                    WilyCapsuleTells.restPose(
                        leftClaw = leftClaw,
                        anchorX = anchor.x,
                        anchorY = anchor.y,
                        out = Vector2()
                    ),
                    WilyCapsuleTells.tuckPose(
                        leftClaw = leftClaw,
                        out = Vector2()
                    ),
                    Vector2(-inward, -1f)
                )) {
                    fun crosses(to: Vector2) = WilyCapsuleStations.crossesPlatformSpace(
                        fromX = anchor.x + from.x,
                        fromY = anchor.y + from.y,
                        toX = anchor.x + to.x,
                        toY = anchor.y + to.y,
                        margin = TELL_PATH_CLEARANCE
                    )
                    val to = WilyCapsuleTells.tellPose(
                        card = WilyCapsuleCard.CHARGE,
                        leftClaw = leftClaw,
                        attackerLeft = true,
                        anchorX = anchor.x,
                        anchorY = anchor.y,
                        fromX = from.x,
                        fromY = from.y,
                        out = Vector2()
                    )
                    val wide = pose(
                        card = WilyCapsuleCard.CHARGE,
                        leftClaw = leftClaw,
                        attackerLeft = true
                    )
                    withClue("station $station left claw $leftClaw from $from to $to") {
                        (to == wide) shouldBe !crosses(wide)
                        if (!crosses(from) && crosses(to)) chargeSparesPlatform(
                            station = station,
                            leftClaw = leftClaw
                        ) shouldBe true
                    }
                }
            }
        }

        it("keeps the pose of the tell where its path is already clear, and the pose of the other claw") {
            for (attackerLeft in listOf(true, false)) for (card in WilyCapsuleCard.entries) for (leftClaw in listOf(true, false)) {
                val anchor = anchorAt(
                    station = WilyCapsuleStations.CENTER,
                    leftClaw = leftClaw
                )
                val from = WilyCapsuleTells.restPose(
                    leftClaw = leftClaw,
                    anchorX = anchor.x,
                    anchorY = anchor.y,
                    out = Vector2()
                )
                withClue("$card left claw $leftClaw attacker left $attackerLeft") {
                    WilyCapsuleTells.tellPose(
                        card = card,
                        leftClaw = leftClaw,
                        attackerLeft = attackerLeft,
                        anchorX = anchor.x,
                        anchorY = anchor.y,
                        fromX = from.x,
                        fromY = from.y,
                        out = Vector2()
                    ) shouldBe pose(
                        card = card,
                        leftClaw = leftClaw,
                        attackerLeft = attackerLeft
                    )
                }
            }
        }
    }
})
