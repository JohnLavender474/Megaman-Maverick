package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.body
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.decorations.FallingPiece
import com.megaman.maverick.game.entities.hazards.SpikeTooth
import com.megaman.maverick.game.state.Performance
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.isSensing
import com.megaman.maverick.game.utils.extensions.getCenter
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.shouldBe
import kotlin.math.abs
import kotlin.math.round

private const val GRID = 8f
private const val COPTER_SPEED = 3f * MET_PPM
private const val LINE = 32f * GRID
private val FIXED_STEP = Performance.MEDIUM.fixedStep
private val STEP_PX = COPTER_SPEED * FIXED_STEP
private val START_DISTANCE = 8f * STEP_PX

private class FrameScenario(
    val name: String,
    val facing: Facing,
    val steps: IntArray,
    val flyBack: Boolean,
    val maxOvershoot: Float
)

private val FRAME_SCENARIOS = arrayOf(
    FrameScenario("approach", Facing.RIGHT, intArrayOf(4, 4), flyBack = false, maxOvershoot = 0.01f),
    FrameScenario("small overshoot", Facing.RIGHT, intArrayOf(10), flyBack = false, maxOvershoot = 2f),
    FrameScenario("big overshoot", Facing.RIGHT, intArrayOf(20, 4, 4, 4, 4), flyBack = true, maxOvershoot = 9f),
    FrameScenario("overshoot twice", Facing.RIGHT, intArrayOf(20, 20), flyBack = true, maxOvershoot = 9f),
    FrameScenario("big overshoot, facing left", Facing.LEFT, intArrayOf(20, 4, 4, 4, 4), flyBack = true, maxOvershoot = 9f)
)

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
                    it("happens on an 8 px line within 1.5 s: ${round(1f / delta).toInt()} fps, $facing, offset $offset px") {
                        lowerFloor()
                        if (facing == Facing.LEFT) rig.placePlayer(-25f, -3f)
                        val startX = 5f * GRID + offset
                        val copter = copter(startX, 5f * MET_PPM)
                        val xs = Array<Float>()
                        val time = stepUntilTeeth(delta, 1.5f) { xs.add(copter.body.getCenter().x) }
                        withClue("time to drop") { time shouldBeLessThan 1.5f }
                        val centerX = copter.body.getCenter().x
                        withClue("copter center $centerX on an 8 px line") { isOnGrid(centerX) shouldBe true }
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

        for (scenario in FRAME_SCENARIOS) {
            it("frame scenario '${scenario.name}': drops on the line, fly-back ${scenario.flyBack}") {
                lowerFloor()
                if (scenario.facing == Facing.LEFT) rig.placePlayer(-25f, -3f)
                val sign = scenario.facing.value
                val copter = copter(LINE - sign * (GRID / 2f + COPTER_SPEED), 5f * MET_PPM)
                step(0.5f)
                step(0.5f)
                withClue("no drop during the warm-up") { teeth().size shouldBe 0 }
                copter.body.setX(LINE - sign * START_DISTANCE - copter.body.getWidth() / 2f)
                var flewBack = false
                var maxPastLine = 0f
                for (steps in scenario.steps) {
                    if (teeth().isNotEmpty()) break
                    step(steps * FIXED_STEP)
                    val pastLine = (copter.body.getCenter().x - LINE) * sign
                    val headingBack = copter.body.physics.velocity.x * sign < 0f
                    if (pastLine > 2f) withClue("speed after an overshoot of $pastLine px") {
                        headingBack shouldBe true
                    }
                    if (headingBack) flewBack = true
                    maxPastLine = maxOf(maxPastLine, pastLine)
                }
                step(FIXED_STEP)
                withClue("4 teeth dropped") { teeth().size shouldBe 4 }
                copter.body.getCenter().x shouldBe (LINE plusOrMinus 0.001f)
                flewBack shouldBe scenario.flyBack
                withClue("overshoot") { maxPastLine shouldBeLessThan scenario.maxOvershoot }
            }
        }

        it("drops on a line in the new direction when the player changes side during the wait") {
            lowerFloor()
            val copter = copter(10f * GRID + GRID / 2f, 5f * MET_PPM)
            var time = 0f
            while (time < 1.0f) {
                step(1f / 60f)
                time += 1f / 60f
            }
            withClue("no drop before the turn") { teeth().size shouldBe 0 }
            rig.placePlayer(-25f, -3f)
            val turnX = copter.body.getCenter().x
            withClue("turn at $turnX, between two lines") { isOnGrid(turnX) shouldBe false }
            stepUntilTeeth(1f / 60f, 1.5f)
            teeth().size shouldBe 4
            copter.facing shouldBe Facing.LEFT
            copter.body.getCenter().x shouldBe (kotlin.math.floor(turnX / GRID) * GRID plusOrMinus 0.001f)
        }
    }

    describe("SpikeTooth") {
        it("lands flush: teeth over a ledge rest on its top, the others fall to the floor below") {
            rig.block(-30f, 0f, 30f, 1f)
            rig.block(-30f, -4f, 90f, 1f)
            rig.placePlayer(40f, -3f)
            val copter = copter(-COPTER_SPEED - GRID / 2f, 5f * MET_PPM)
            stepUntilTeeth(1f / 60f, 1.5f)
            copter.destroy()
            var time = 0f
            while (time < 3f) {
                rig.tick()
                time += 1f / 60f
            }
            val sorted = teeth().sortedBy { it.body.getX() }
            sorted.size shouldBe 4
            sorted.map { it.body.getX() } shouldBe listOf(-16f, -8f, 0f, 8f)
            sorted[0].body.getY() shouldBe (MET_PPM plusOrMinus 0.001f)
            sorted[1].body.getY() shouldBe (MET_PPM plusOrMinus 0.001f)
            sorted[2].body.getY() shouldBe (-3f * MET_PPM plusOrMinus 0.001f)
            sorted[3].body.getY() shouldBe (-3f * MET_PPM plusOrMinus 0.001f)
        }

        it("rests flush and still for 30 s from the first grounded step, with no sink, slide or hover") {
            rig.block(-30f, 0f, 90f, 1f)
            rig.placePlayer(40f, 1f)
            val copter = copter(5f * GRID + GRID / 2f, 8f * MET_PPM)
            stepUntilTeeth(1f / 60f, 1.5f)
            copter.destroy()
            val lefts = teeth().sortedBy { it.body.getX() }.map { it.body.getX() }
            var time = 0f
            while (time < 30f) {
                rig.tick()
                time += 1f / 60f
                val sorted = teeth().sortedBy { it.body.getX() }
                withClue("at $time s") {
                    sorted.size shouldBe 4
                    for (index in 0 until 4) {
                        val tooth = sorted[index]
                        tooth.body.getX() shouldBe lefts[index]
                        if (tooth.body.isSensing(BodySense.FEET_ON_GROUND))
                            tooth.body.getY() shouldBe (MET_PPM plusOrMinus 0.0001f)
                    }
                }
            }
            teeth().all { it.body.isSensing(BodySense.FEET_ON_GROUND) } shouldBe true
        }

        for (turn in arrayOf(Direction.DOWN, Direction.LEFT, Direction.RIGHT)) {
            it("stays put on the floor when the world gravity turns $turn") {
                rig.block(-30f, 0f, 90f, 1f)
                rig.placePlayer(40f, 1f)
                val copter = copter(5f * GRID, 5f * MET_PPM)
                stepUntilTeeth(1f / 60f, 1.5f)
                copter.destroy()
                rig.ticks(2f)
                val landed = teeth().map { it.body.getX() to it.body.getY() }
                landed.size shouldBe 4
                rig.gravity.set(turn)
                rig.ticks(5f)
                teeth().map { it.body.getX() to it.body.getY() } shouldBe landed
            }
        }

        it("a tooth with sideways speed stays flush on the floor and keeps that speed") {
            val speed = 2f * MET_PPM
            rig.block(-30f, 0f, 90f, 1f)
            rig.placePlayer(40f, 1f)
            val tooth = MegaEntityFactory.fetch(SpikeTooth::class)!!
            tooth.spawn(
                props(
                    ConstKeys.POSITION pairTo Vector2(0f, 3f * MET_PPM),
                    ConstKeys.IMPULSE pairTo Vector2(speed, 0f),
                    ConstKeys.CULL_OUT_OF_BOUNDS pairTo false
                )
            ) shouldBe true
            rig.engine.update(0f)
            rig.ticksUntil(2f) { tooth.body.isSensing(BodySense.FEET_ON_GROUND) } shouldBe true
            var time = 0f
            while (time < 10f) {
                rig.tick()
                time += 1f / 60f
                withClue("at $time s") {
                    tooth.body.isSensing(BodySense.FEET_ON_GROUND) shouldBe true
                    tooth.body.getY() shouldBe (MET_PPM plusOrMinus 0.0001f)
                    tooth.body.physics.velocity.x shouldBe (speed plusOrMinus 0.001f)
                }
            }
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
