package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.body
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.decorations.FallingPiece
import com.megaman.maverick.game.entities.hazards.SpikeTooth
import com.megaman.maverick.game.utils.extensions.getCenter
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.shouldBe
import kotlin.math.abs
import kotlin.math.round

private const val GRID = 16f
private const val COPTER_SPEED = 3f * MET_PPM

class SpikeCopterTest : DescribeSpec({

    lateinit var rig: MetRig

    beforeEach { rig = MetRig(cameraTiles = 400f) }

    afterEach { rig.dispose() }

    fun copter(centerX: Float, centerY: Float): SpikeCopter {
        val copter = MegaEntityFactory.fetch(SpikeCopter::class)!!
        copter.spawn(
            props(
                ConstKeys.BOUNDS pairTo GameRectangle(centerX - MET_PPM / 2f, centerY - MET_PPM / 2f, MET_PPM, MET_PPM),
                ConstKeys.CULL_OUT_OF_BOUNDS pairTo false,
                ConstKeys.CULL_EVENTS pairTo false
            )
        ) shouldBe true
        rig.engine.update(0f)
        return copter
    }

    fun teeth() = rig.liveOf<SpikeTooth>(SpikeTooth.TAG)

    fun step(delta: Float) = rig.engine.update(delta)

    fun stepUntilTeeth(delta: Float, maxSeconds: Float, onStep: () -> Unit = {}): Float {
        var time = 0f
        while (teeth().isEmpty() && time < maxSeconds) {
            step(delta)
            time += delta
            onStep()
        }
        return time
    }

    fun isOnGrid(x: Float) = abs(x - round(x / GRID) * GRID) < 0.001f

    fun lowerFloor() {
        rig.block(-30f, -4f, 90f, 1f)
        rig.placePlayer(40f, -3f)
    }

    describe("a SpikeCopter drop") {
        for (delta in floatArrayOf(1f / 30f, 1f / 60f, 1f / 90f)) {
            for (facing in Facing.entries) {
                for (offset in 0 until GRID.toInt()) {
                    it("happens on a 16 px line within 1.5 s: ${round(1f / delta).toInt()} fps, $facing, offset $offset px") {
                        lowerFloor()
                        if (facing == Facing.LEFT) rig.placePlayer(-25f, -3f)
                        val startX = 5f * GRID + offset
                        val copter = copter(startX, 5f * MET_PPM)
                        val xs = Array<Float>()
                        val time = stepUntilTeeth(delta, 1.5f) { xs.add(copter.body.getCenter().x) }
                        withClue("time to drop") { time shouldBeLessThan 1.5f }
                        val centerX = copter.body.getCenter().x
                        withClue("copter center $centerX on a 16 px line") { isOnGrid(centerX) shouldBe true }
                        withClue("the copter flew toward the player") {
                            ((centerX - startX) * facing.value > 0f) shouldBe true
                        }
                        for (index in 0 until xs.size) {
                            withClue("step $index at ${xs[index]}: at most one step past the drop line") {
                                (xs[index] - centerX) * facing.value shouldBeLessThan COPTER_SPEED * delta + 0.001f
                            }
                        }
                        val lefts = Array<Float>()
                        teeth().sortedBy { it.body.getX() }.forEach { lefts.add(it.body.getX()) }
                        lefts.size shouldBe 4
                        for (index in 0 until 4) {
                            lefts[index] shouldBe (centerX - 2f * GRID + index * GRID plusOrMinus 0.001f)
                        }
                    }
                }
            }
        }

        it("snaps without a fly-back when it crosses the line by at most 2 px") {
            lowerFloor()
            val copter = copter(5f * GRID + 1f, 5f * MET_PPM)
            var lastX = copter.body.getCenter().x
            var movedBack = false
            stepUntilTeeth(1f / 60f, 1.5f) {
                val x = copter.body.getCenter().x
                if (teeth().isEmpty() && x < lastX) movedBack = true
                lastX = x
            }
            movedBack shouldBe false
        }

        it("flies back to the line, and never past it twice, when a 30 fps step crosses it by more than 2 px") {
            lowerFloor()
            val copter = copter(5f * GRID + 1f, 5f * MET_PPM)
            val xs = Array<Float>()
            stepUntilTeeth(1f / 30f, 1.5f) { xs.add(copter.body.getCenter().x) }
            val dropX = copter.body.getCenter().x
            isOnGrid(dropX) shouldBe true
            for (index in 0 until xs.size) {
                withClue("step $index at ${xs[index]}") {
                    (xs[index] - dropX) shouldBeLessThan COPTER_SPEED / 30f + 0.001f
                }
            }
        }

        it("drops on a line in the new direction when the player changes side during the wait") {
            lowerFloor()
            val copter = copter(5f * GRID + 8f, 5f * MET_PPM)
            var time = 0f
            while (time < 1.0f) {
                step(1f / 60f)
                time += 1f / 60f
            }
            rig.placePlayer(-25f, -3f)
            val turnX = copter.body.getCenter().x
            stepUntilTeeth(1f / 60f, 1.5f)
            teeth().size shouldBe 4
            val centerX = copter.body.getCenter().x
            isOnGrid(centerX) shouldBe true
            (centerX <= turnX) shouldBe true
        }
    }

    describe("SpikeTooth") {
        it("lands flush: teeth over a ledge rest on its top, the others fall to the floor below") {
            rig.block(-30f, 0f, 30f, 1f)
            rig.block(-30f, -4f, 90f, 1f)
            rig.placePlayer(40f, -3f)
            val copter = copter(-COPTER_SPEED - 8f, 5f * MET_PPM)
            stepUntilTeeth(1f / 60f, 1.5f)
            copter.destroy()
            var time = 0f
            while (time < 3f) {
                rig.tick()
                time += 1f / 60f
            }
            val sorted = teeth().sortedBy { it.body.getX() }
            sorted.size shouldBe 4
            sorted.map { it.body.getX() } shouldBe listOf(-32f, -16f, 0f, 16f)
            sorted[0].body.getY() shouldBe (MET_PPM plusOrMinus 0.001f)
            sorted[1].body.getY() shouldBe (MET_PPM plusOrMinus 0.001f)
            sorted[2].body.getY() shouldBe (-3f * MET_PPM plusOrMinus 0.001f)
            sorted[3].body.getY() shouldBe (-3f * MET_PPM plusOrMinus 0.001f)
        }

        it("lets a charged shot pass through all 4 teeth, and each tooth breaks into 3 shards") {
            rig.block(-30f, 0f, 90f, 1f)
            rig.placePlayer(40f, 1f)
            val copter = copter(5f * GRID, 5f * MET_PPM)
            stepUntilTeeth(1f / 60f, 1.5f)
            copter.destroy()
            rig.ticks(2f)
            teeth().size shouldBe 4
            val shot = rig.chargedShot(full = true, x = -6f, y = 1.51f, direction = 1f)
            rig.ticksUntil(1.5f) { teeth().isEmpty() } shouldBe true
            withClue("the shot keeps going right") { (shot.body.physics.velocity.x > 0f) shouldBe true }
            rig.liveOf<FallingPiece>(FallingPiece.TAG).count { it.key.startsWith(SpikeTooth.TAG) } shouldBe 12
        }
    }
})
