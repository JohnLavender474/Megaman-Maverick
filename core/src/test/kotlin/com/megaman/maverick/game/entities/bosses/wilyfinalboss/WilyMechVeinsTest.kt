package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.shouldBe

class WilyMechVeinsTest : DescribeSpec({

    fun joint(i: Int) = WilyMechVeins.JOINTS[2 * i] to WilyMechVeins.JOINTS[2 * i + 1]

    describe("the vein joints") {
        it("start at the head ends of the art's vein paths, on both sides") {
            val joints = (0 until WilyMechVeins.JOINT_COUNT).map { joint(it) }
            for (end in listOf(104 to 86, 104 to 84, 152 to 86, 152 to 84)) joints.contains(end) shouldBe true
        }

        it("are mirrored: the right half is the left half flipped about the body's center") {
            val half = WilyMechVeins.JOINT_COUNT / 2
            for (i in 0 until half) {
                val (lx, ly) = joint(i)
                val (rx, ry) = joint(half + i)
                rx shouldBe WilyMechPose.BODY_CELL_WIDTH - lx
                ry shouldBe ly
            }
        }

        it("are at most one spacing apart along each vein, with no gap a joint cell cannot cover") {
            for (i in 1 until WilyMechVeins.JOINT_COUNT) {
                val (ax, ay) = joint(i - 1)
                val (bx, by) = joint(i)
                val gap = Math.hypot((bx - ax).toDouble(), (by - ay).toDouble()).toFloat()
                if (gap < 2f * WilyMechVeins.JOINT_SPACING) gap shouldBeLessThan WilyMechVeins.JOINT_SPACING + 1.5f
            }
        }
    }

    describe("the ports and the stretch") {
        it("have one port joint per vein, at its last joint") {
            WilyMechVeins.PORT_JOINTS.size shouldBe 4
            WilyMechVeins.PORT_JOINTS[3] shouldBe WilyMechVeins.JOINT_COUNT - 1
            for (i in 0 until WilyMechVeins.PORT_JOINTS.size - 1)
                WilyMechVeins.jointStep(WilyMechVeins.PORT_JOINTS[i] + 1) shouldBe 0
        }

        it("move the head end fully with the head, the port end not at all, and the joints between in order") {
            for (i in 0 until WilyMechVeins.JOINT_COUNT) {
                val weight = WilyMechVeins.stretchWeight(i)
                if (WilyMechVeins.jointStep(i) == 0) weight shouldBe 1f
                if (WilyMechVeins.PORT_JOINTS.contains(i)) weight shouldBe 0f
                if (WilyMechVeins.jointStep(i) > 0)
                    (weight < WilyMechVeins.stretchWeight(i - 1)) shouldBe true
            }
        }
    }

    describe("the pulse") {
        val ticks = (0..60).map { it * WilyMechVeins.PULSE_DUR / 60f }

        it("is dim before and after the tell") {
            for (i in 0 until WilyMechVeins.JOINT_COUNT) {
                WilyMechVeins.pulseFrame(index = i, time = -1f) shouldBe WilyMechVeins.DIM_FRAME
                WilyMechVeins.pulseFrame(index = i, time = WilyMechVeins.PULSE_DUR) shouldBe WilyMechVeins.DIM_FRAME
            }
        }

        it("takes each joint from dim to mid to lit, never back, and lights every joint in the tell") {
            for (i in 0 until WilyMechVeins.JOINT_COUNT) {
                val frames = ticks.dropLast(1).map { WilyMechVeins.pulseFrame(index = i, time = it) }
                frames shouldBe frames.sorted()
                frames.last() shouldBe WilyMechVeins.LIT_FRAME
                frames.contains(WilyMechVeins.MID_FRAME) shouldBe true
            }
        }

        it("runs out from the head: a joint at the head end lights no later than any other joint") {
            fun firstLit(i: Int) = ticks.indexOfFirst {
                WilyMechVeins.pulseFrame(index = i, time = it) == WilyMechVeins.LIT_FRAME
            }
            val headEnd = (0 until WilyMechVeins.JOINT_COUNT).first { joint(it) == (104 to 86) }
            for (i in 0 until WilyMechVeins.JOINT_COUNT) (firstLit(headEnd) <= firstLit(i)) shouldBe true
        }
    }
})
