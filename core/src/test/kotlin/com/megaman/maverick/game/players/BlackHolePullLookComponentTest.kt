package com.megaman.maverick.game.players

import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Rectangle
import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SliceAxis
import com.maverick.game.engine.drawables.sprites.SpriteSliceOffsets
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyType
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.utils.misc.NesPixelGrid
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import kotlin.math.abs

private const val FRAME = 1f / 60f
private const val PPM = ConstVals.PPM.toFloat()

class BlackHolePullLookComponentTest : DescribeSpec({

    lateinit var body: Body
    lateinit var look: BlackHolePullLookComponent
    var step = 0

    fun frame(record: Boolean, center: Vector2 = Vector2(), strength: Float = 1f, tear: Float = 0f) {
        step++
        body.beginStep(step)
        if (record) look.record(
            center = center,
            strength = strength,
            tear = tear
        )
        look.update(FRAME)
    }

    val box = Rectangle(0f, 0f, 3f * PPM, 3f * PPM)

    beforeEach {
        body = Body(BodyType.ABSTRACT)
        look = BlackHolePullLookComponent(body)
        step = 0
    }

    it("eases in while a hole records a pull, and eases out within its time once none does") {
        frame(record = true)
        (look.strength > 0f) shouldBe true
        (look.strength < 1f) shouldBe true
        repeat(20) { frame(record = true) }
        look.strength shouldBe 1f
        frame(record = false)
        (look.strength < 1f) shouldBe true
        repeat(MathUtils.ceil(BlackHolePullLookComponent.EASE_OUT_TIME / FRAME)) { frame(record = false) }
        look.strength shouldBe 0f
    }

    it("keeps the strongest record of a step") {
        step++
        body.beginStep(step)
        look.record(
            center = Vector2(),
            strength = 0.25f
        )
        look.record(
            center = Vector2(),
            strength = 0.5f
        )
        look.record(
            center = Vector2(),
            strength = 0.1f
        )
        repeat(30) {
            look.update(FRAME)
        }
        look.strength shouldBe 0.5f
    }

    it("draws as one quad at strength 0") {
        val slices = SpriteSliceOffsets()
        look.layOutSlices(
            box = box,
            slices = slices
        )
        slices.offsets.size shouldBe 0
    }

    it("slides the rows toward a hole at the side by whole NES pixels, most where they are level with it") {
        repeat(20) { frame(record = true, center = Vector2(10f * PPM, 1.5f * PPM)) }
        val slices = SpriteSliceOffsets()
        look.layOutSlices(
            box = box,
            slices = slices
        )
        slices.axis shouldBe SliceAxis.ROWS
        slices.sliceSize shouldBe NesPixelGrid.PIXEL
        slices.offsets.size shouldBe (3f * PPM / NesPixelGrid.PIXEL).toInt()
        for (i in 0 until slices.offsets.size) {
            val offset = slices.offsets[i]
            (offset >= 0f) shouldBe true
            abs(offset % NesPixelGrid.PIXEL) shouldBe 0f
        }
        val middle = slices.offsets[slices.offsets.size / 2]
        (middle >= BlackHolePullLookComponent.MAX_SHIFT * NesPixelGrid.PIXEL) shouldBe true
        (slices.offsets[0] < middle) shouldBe true
    }

    it("slides the columns down toward a hole below") {
        repeat(20) { frame(record = true, center = Vector2(1.5f * PPM, -10f * PPM)) }
        val slices = SpriteSliceOffsets()
        look.layOutSlices(
            box = box,
            slices = slices
        )
        slices.axis shouldBe SliceAxis.COLUMNS
        (slices.offsets[slices.offsets.size / 2] < 0f) shouldBe true
    }

    it("slides the slices diagonally toward a hole off the axes, along and across, by whole NES pixels") {
        fun layOut(center: Vector2): SpriteSliceOffsets {
            repeat(20) { frame(record = true, center = center) }
            val slices = SpriteSliceOffsets()
            look.layOutSlices(
                box = box,
                slices = slices
            )
            slices.acrossOffsets.size shouldBe slices.offsets.size
            return slices
        }

        fun checkDiagonal(slices: SpriteSliceOffsets, alongSign: Float, acrossSign: Float) {
            var moved = false
            for (i in 0 until slices.offsets.size) {
                val along = slices.offsets[i] * alongSign
                val across = slices.acrossOffsets[i] * acrossSign
                (along >= 0f) shouldBe true
                (across >= 0f) shouldBe true
                abs(along % NesPixelGrid.PIXEL) shouldBe 0f
                abs(across % NesPixelGrid.PIXEL) shouldBe 0f
                // The hole is 3 tiles away along the slices and 2 across them.
                (abs(across - along * 2f / 3f) <= NesPixelGrid.PIXEL) shouldBe true
                moved = moved || (along > 0f && across > 0f)
            }
            moved shouldBe true
        }

        val rows = layOut(Vector2(4.5f * PPM, 3.5f * PPM))
        rows.axis shouldBe SliceAxis.ROWS
        checkDiagonal(rows, alongSign = 1f, acrossSign = 1f)

        val columns = layOut(Vector2(-0.5f * PPM, -1.5f * PPM))
        columns.axis shouldBe SliceAxis.COLUMNS
        checkDiagonal(columns, alongSign = -1f, acrossSign = -1f)
    }

    it("shifts by the square of the strength and tugs by the strength") {
        fun levelPixels(strength: Float): List<Int> {
            look.reset()
            repeat(20) { frame(record = true, center = Vector2(10f * PPM, 1.5f * PPM), strength = strength) }
            val slices = SpriteSliceOffsets()
            look.layOutSlices(
                box = box,
                slices = slices
            )
            // The two rows next to the hole's level are in neighbouring tug bands, so one of them has the tug.
            val middle = slices.offsets.size / 2
            return listOf(slices.offsets[middle - 1], slices.offsets[middle])
                .map { MathUtils.round(it / NesPixelGrid.PIXEL) }
                .sorted()
        }

        val shift = BlackHolePullLookComponent.MAX_SHIFT
        val tug = BlackHolePullLookComponent.MAX_TUG
        levelPixels(1f) shouldBe listOf(shift, shift + tug)
        levelPixels(0.5f) shouldBe listOf(shift / 4, shift / 4 + tug / 2)
    }

    describe("a soul copy") {
        val hole = Vector2(10f * PPM, 1.5f * PPM)
        lateinit var player: GameSprite
        lateinit var copy: GameSprite

        beforeEach {
            player = GameSprite()
            player.setBounds(0f, 0f, 3f * PPM, 3f * PPM)
            player.setOriginCenter()
            copy = GameSprite()
        }

        fun place() = look.placeSoulCopy(
            index = 0,
            player = player,
            copy = copy
        )

        it("is hidden with no pull and with a hidden player") {
            place()
            copy.hidden shouldBe true

            repeat(20) { frame(record = true, center = hole) }
            place()
            copy.hidden shouldBe false

            player.hidden = true
            place()
            copy.hidden shouldBe true
        }

        it("moves toward the hole by whole NES pixels while it shrinks and fades, faster with the strength") {
            fun loopTime(strength: Float): Float {
                look.reset()
                repeat(20) { frame(record = true, center = hole, strength = strength) }
                place()
                var x = copy.x
                var scale = copy.scaleX
                var alpha = copy.color.a
                var sinceStart = 0
                var starts = 0
                while (starts < 2) {
                    frame(record = true, center = hole, strength = strength)
                    place()
                    if (copy.x < x) {
                        (scale < BlackHolePullLookComponent.SOUL_END_SCALE + 0.1f) shouldBe true
                        (alpha < 0.1f) shouldBe true
                        starts++
                        if (starts < 2) sinceStart = 0
                    } else {
                        (copy.scaleX < scale) shouldBe true
                        (copy.color.a <= alpha) shouldBe true
                    }
                    if (starts < 2) sinceStart++
                    (copy.x % NesPixelGrid.PIXEL) shouldBe 0f
                    copy.y shouldBe 0f
                    (copy.x <= 8.5f * PPM * BlackHolePullLookComponent.SOUL_REACH + 1f) shouldBe true
                    x = copy.x
                    scale = copy.scaleX
                    alpha = copy.color.a
                }
                return sinceStart * FRAME
            }

            val slow = BlackHolePullLookComponent.SOUL_SLOW_CYCLE_TIME
            val fast = BlackHolePullLookComponent.SOUL_FAST_CYCLE_TIME
            loopTime(1f) shouldBe (fast plusOrMinus 2f * FRAME)
            loopTime(0.5f) shouldBe ((slow + fast) / 2f plusOrMinus 2f * FRAME)
        }
    }

    it("at full tear, tears the rows back and forth around the body and does not slide them toward a hole below") {
        repeat(20) { frame(record = true, center = Vector2(1.5f * PPM, -0.5f * PPM), tear = 1f) }
        val slices = SpriteSliceOffsets()
        look.layOutSlices(
            box = box,
            slices = slices
        )
        slices.axis shouldBe SliceAxis.ROWS
        (slices.offsets.size > 0) shouldBe true
        for (i in 0 until slices.acrossOffsets.size) slices.acrossOffsets[i] shouldBe 0f
        val limit = BlackHolePullLookComponent.MAX_TEAR * NesPixelGrid.PIXEL
        var left = false
        var right = false
        for (i in 0 until slices.offsets.size) {
            val offset = slices.offsets[i]
            (abs(offset) <= limit) shouldBe true
            abs(offset % NesPixelGrid.PIXEL) shouldBe 0f
            left = left || offset < 0f
            right = right || offset > 0f
        }
        left shouldBe true
        right shouldBe true
    }

    it("tears a sprite that sits right on the hole's center") {
        repeat(20) { frame(record = true, center = Vector2(1.5f * PPM, 1.5f * PPM), tear = 1f) }
        val slices = SpriteSliceOffsets()
        look.layOutSlices(
            box = box,
            slices = slices
        )
        (slices.offsets.size > 0) shouldBe true
    }

    it("clears the slices once it has eased out") {
        repeat(20) { frame(record = true, center = Vector2(10f * PPM, 1.5f * PPM)) }
        val slices = SpriteSliceOffsets()
        look.layOutSlices(
            box = box,
            slices = slices
        )
        (slices.offsets.size > 0) shouldBe true
        repeat(30) { frame(record = false) }
        look.layOutSlices(
            box = box,
            slices = slices
        )
        slices.offsets.size shouldBe 0
    }
})
