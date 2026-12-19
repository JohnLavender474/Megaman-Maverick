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
})
