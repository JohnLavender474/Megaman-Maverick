package com.megaman.maverick.game.players

import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.drawables.sprites.SliceAxis
import com.maverick.game.engine.drawables.sprites.SlicedGameSprite
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyType
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.utils.misc.NesPixelGrid
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

private const val FRAME = 1f / 60f
private const val PPM = ConstVals.PPM.toFloat()

class BlackHolePullLookComponentTest : DescribeSpec({

    lateinit var body: Body
    lateinit var look: BlackHolePullLookComponent
    var step = 0

    fun frame(record: Boolean, center: Vector2 = Vector2(), strength: Float = 1f) {
        step++
        body.beginStep(step)
        if (record) look.record(
            center = center,
            strength = strength
        )
        look.update(FRAME)
    }

    fun spriteAt(x: Float, y: Float) = SlicedGameSprite().apply {
        setBounds(x, y, 3f * PPM, 3f * PPM)
        setOriginCenter()
    }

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
        val sprite = spriteAt(0f, 0f)
        look.layOutSlices(sprite)
        sprite.sliceOffsets.size shouldBe 0
    }

    it("slides the rows toward a hole at the side by whole NES pixels, most where they are level with it") {
        repeat(20) { frame(record = true, center = Vector2(10f * PPM, 1.5f * PPM)) }
        val sprite = spriteAt(0f, 0f)
        look.layOutSlices(sprite)
        sprite.sliceAxis shouldBe SliceAxis.ROWS
        sprite.sliceSize shouldBe NesPixelGrid.PIXEL
        sprite.sliceOffsets.size shouldBe (3f * PPM / NesPixelGrid.PIXEL).toInt()
        for (i in 0 until sprite.sliceOffsets.size) {
            val offset = sprite.sliceOffsets[i]
            (offset >= 0f) shouldBe true
            (offset % NesPixelGrid.PIXEL) shouldBe 0f
        }
        val middle = sprite.sliceOffsets[sprite.sliceOffsets.size / 2]
        (middle >= BlackHolePullLookComponent.MAX_SHIFT * NesPixelGrid.PIXEL) shouldBe true
        (sprite.sliceOffsets[0] < middle) shouldBe true
    }

    it("slides the columns down toward a hole below") {
        repeat(20) { frame(record = true, center = Vector2(1.5f * PPM, -10f * PPM)) }
        val sprite = spriteAt(0f, 0f)
        look.layOutSlices(sprite)
        sprite.sliceAxis shouldBe SliceAxis.COLUMNS
        (sprite.sliceOffsets[sprite.sliceOffsets.size / 2] < 0f) shouldBe true
    }

    it("clears the slices once it has eased out") {
        repeat(20) { frame(record = true, center = Vector2(10f * PPM, 1.5f * PPM)) }
        val sprite = spriteAt(0f, 0f)
        look.layOutSlices(sprite)
        (sprite.sliceOffsets.size > 0) shouldBe true
        repeat(30) { frame(record = false) }
        look.layOutSlices(sprite)
        sprite.sliceOffsets.size shouldBe 0
    }
})
