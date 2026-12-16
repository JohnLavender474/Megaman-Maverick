package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldBeIn
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

private val ATTACKS = WilyCapsuleCard.entries.filter { it != WilyCapsuleCard.REST && it != WilyCapsuleCard.COLLAPSE }

private fun pose(card: WilyCapsuleCard, leftClaw: Boolean, attackerLeft: Boolean) = WilyCapsuleTells.pose(
    card = card,
    leftClaw = leftClaw,
    attackerLeft = attackerLeft,
    out = Vector2()
)

class WilyCapsuleTellsTest : DescribeSpec({

    val restPose = pose(WilyCapsuleCard.REST, leftClaw = true, attackerLeft = true)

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
            pose(WilyCapsuleCard.REST, leftClaw = false, attackerLeft = true) shouldBe Vector2(-restPose.x, restPose.y)
        }

        it("gives each attack a pose of its own") {
            val poses = ATTACKS.map { pose(it, leftClaw = true, attackerLeft = true) }
            poses.toSet().size shouldBe ATTACKS.size
            for (p in poses) p shouldNotBe restPose
        }

        it("mirrors the pose of the right claw") {
            for (card in WilyCapsuleCard.entries) for (attackerLeft in listOf(true, false)) withClue("$card $attackerLeft") {
                val left = pose(card, leftClaw = true, attackerLeft = attackerLeft)
                val right = pose(card, leftClaw = false, attackerLeft = !attackerLeft)
                right shouldBe Vector2(-left.x, left.y)
            }
        }

        it("pulls back and up only the attacking claw of a lunge or a pin; the other one hangs") {
            for (card in listOf(WilyCapsuleCard.LUNGE, WilyCapsuleCard.PIN)) withClue(card) {
                val attacker = pose(card, leftClaw = true, attackerLeft = true)
                attacker.x shouldBeLessThan restPose.x
                attacker.y shouldBeGreaterThan 0f
                pose(card, leftClaw = false, attackerLeft = true) shouldBe Vector2(-restPose.x, restPose.y)
            }
        }

        it("reaches both claws down for a walk, lower than the hang") {
            for (leftClaw in listOf(true, false)) withClue(leftClaw) {
                pose(WilyCapsuleCard.WALK, leftClaw = leftClaw, attackerLeft = true).y shouldBeLessThan restPose.y - 1f
            }
        }

        it("lets both claws hang limp below their anchors in a collapse") {
            for (leftClaw in listOf(true, false)) withClue(leftClaw) {
                val limp = pose(WilyCapsuleCard.COLLAPSE, leftClaw = leftClaw, attackerLeft = true)
                limp.y shouldBeLessThan 0f
                limp shouldNotBe pose(WilyCapsuleCard.REST, leftClaw = leftClaw, attackerLeft = true)
            }
        }

        it("raises both claws above their anchors for a dive") {
            pose(WilyCapsuleCard.DIVE, leftClaw = true, attackerLeft = true).y shouldBeGreaterThan 1f
            pose(WilyCapsuleCard.DIVE, leftClaw = false, attackerLeft = true).y shouldBeGreaterThan 1f
        }
    }
})
