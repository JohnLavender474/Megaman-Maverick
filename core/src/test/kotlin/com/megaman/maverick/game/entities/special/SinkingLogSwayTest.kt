package com.megaman.maverick.game.entities.special

import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.blocks.SinkingLog
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import io.kotest.matchers.floats.shouldBeLessThanOrEqual
import io.kotest.matchers.ints.shouldBeGreaterThanOrEqual
import io.kotest.matchers.shouldBe
import kotlin.math.abs

private const val LOG_TOP = 2f
private const val SWAY_TICKS = 300

class SinkingLogSwayTest : DescribeSpec({

    lateinit var rig: BayouRig
    lateinit var log: SinkingLog

    beforeEach {
        rig = BayouRig()
        log = rig.spawned(
            MegaEntityFactory.fetch(SinkingLog::class)!!,
            props(ConstKeys.BOUNDS pairTo tilesRect(0f, LOG_TOP - 0.5f, 3f, 0.5f))
        )
    }

    afterEach { rig.tearDown() }

    val rest = LOG_TOP * BAYOU_PPM
    val bottom = rest - SinkingLog.DEFAULT_MIN * BAYOU_PPM

    fun land() {
        rig.walker.place(1f, LOG_TOP + 0.05f)
        var guard = 0
        while (log.body.getMaxY() > bottom + 0.5f) {
            rig.tick()
            guard++
            (guard < 400) shouldBe true
        }
    }

    fun sway(): FloatArray = FloatArray(SWAY_TICKS) {
        rig.tick()
        log.body.getMaxY()
    }

    fun peaks(heights: FloatArray): List<Float> =
        (1 until heights.size - 1).filter { heights[it] > heights[it - 1] && heights[it] >= heights[it + 1] }
            .map { heights[it] }

    describe("a sinking log stood on") {
        it("keeps going down after the landing dip until its lowest point") {
            rig.walker.place(1f, LOG_TOP + 0.05f)
            repeat(30) { rig.tick() }
            var last = log.body.getMaxY()
            while (last > bottom + 0.5f) {
                rig.tick()
                val now = log.body.getMaxY()
                now shouldBeLessThanOrEqual last + 0.01f
                last = now
            }
        }

        it("bobs within SWAY_HEIGHT above its lowest point, at uneven heights") {
            land()
            val heights = sway()
            heights.forEach {
                it shouldBeGreaterThanOrEqual bottom - 0.01f
                it shouldBeLessThanOrEqual bottom + SinkingLog.SWAY_HEIGHT + 0.01f
            }
            (heights.max() - heights.min()) shouldBeGreaterThan SinkingLog.SWAY_HEIGHT / 2f
            val tops = peaks(heights)
            tops.size shouldBeGreaterThanOrEqual 2
            (tops.max() - tops.min()) shouldBeGreaterThan 0.3f
        }

        it("does not bob alike after two landings") {
            land()
            val first = sway()
            rig.walker.place(-20f, 5f)
            repeat(180) { rig.tick() }
            log.body.getMaxY() shouldBe (rest plusOrMinus 0.01f)
            land()
            val second = sway()
            first.indices.maxOf { abs(first[it] - second[it]) } shouldBeGreaterThan 0.5f
        }
    }
})
