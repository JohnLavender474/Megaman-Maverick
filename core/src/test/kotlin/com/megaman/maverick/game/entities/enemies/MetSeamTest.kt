package com.megaman.maverick.game.entities.enemies

import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.body
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.blocks.GroundSlope
import com.megaman.maverick.game.entities.blocks.LadderTop
import com.megaman.maverick.game.state.Performance
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.isSensing
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe

private const val LADDER_TOP_HEIGHT = 0.25f
private const val SHALLOW_SLOPE_WIDTH = 8f
private const val STEEP_SLOPE_WIDTH = 4f
private const val SLOPE_HEIGHT = 2f
private const val SURFACE_TOLERANCE = 0.07f

class MetSeamTest : DescribeSpec({

    lateinit var rig: MetRig

    afterEach { rig.dispose() }

    fun start(step: Performance) {
        rig = MetRig(
            cameraTiles = 400f,
            fixedStep = step.fixedStep
        )
        rig.services.settings.performance = step
    }

    fun floor(fromX: Float, toX: Float, topY: Float = 0f) {
        rig.block(
            x = fromX,
            y = topY - 3f,
            width = toX - fromX,
            height = 3f
        )
    }

    fun runs(met: Met, toX: Float, surfaceY: (Float) -> Float) {
        val left = toX < met.tiles().x
        rig.ticks(0.1f)
        val arrived = rig.ticksUntil(4f) {
            val x = met.tiles().x
            withClue("at x $x") {
                met.body.isSensing(BodySense.FEET_ON_GROUND) shouldBe true
                met.body.getY() / MET_PPM shouldBe (surfaceY(x) plusOrMinus SURFACE_TOLERANCE)
            }
            if (left) x <= toX else x >= toX
        }
        withClue("stopped at ${met.tiles()}") { arrived shouldBe true }
    }

    val runners = listOf(
        Met.HELMET to false,
        Met.RUN_ONLY to true
    )

    describe("a Met that runs left over a seam") {
        for (step in Performance.entries) for (runner in runners) {
            it("crosses two flush blocks and a LadderTop at $step with ${runner.first}=${runner.second}") {
                start(step)
                floor(
                    fromX = -20f,
                    toX = -4f
                )
                floor(
                    fromX = -4f,
                    toX = 0f
                )
                LadderTop(rig.services).spawn(
                    props(
                        ConstKeys.BOUNDS pairTo GameRectangle(
                            x = 0f,
                            y = -LADDER_TOP_HEIGHT * MET_PPM,
                            width = MET_PPM,
                            height = LADDER_TOP_HEIGHT * MET_PPM
                        )
                    )
                ) shouldBe true
                floor(
                    fromX = 1f,
                    toX = 10f
                )
                rig.placePlayer(
                    x = -30f,
                    y = 0f
                )
                val met = rig.met(
                    x = 5f,
                    y = 0f,
                    runner
                )
                runs(
                    met = met,
                    toX = -7f
                ) { 0f }
            }
        }
    }

    describe("a Met that runs down a slope") {
        val slopeWidths = listOf(SHALLOW_SLOPE_WIDTH, STEEP_SLOPE_WIDTH)
        for (step in Performance.entries) for (slopeWidth in slopeWidths) for (runDirection in listOf(-1f, 1f)) {
            it("keeps its feet on the ground at $step, slope 2 high and $slopeWidth wide, direction $runDirection") {
                start(step)
                val highX = -runDirection * slopeWidth / 2f
                floor(
                    fromX = minOf(highX, -runDirection * 20f),
                    toX = maxOf(highX, -runDirection * 20f),
                    topY = SLOPE_HEIGHT
                )
                floor(
                    fromX = minOf(highX, runDirection * 20f),
                    toX = maxOf(highX, runDirection * 20f)
                )
                val slope = GroundSlope(rig.services)
                slope.spawn(
                    props(
                        ConstKeys.BOUNDS pairTo GameRectangle(
                            x = -slopeWidth / 2f * MET_PPM,
                            y = 0f,
                            width = slopeWidth * MET_PPM,
                            height = SLOPE_HEIGHT * MET_PPM
                        ),
                        ConstKeys.SIDE pairTo if (runDirection < 0f) ConstKeys.RIGHT else ConstKeys.LEFT
                    )
                ) shouldBe true
                rig.placePlayer(
                    x = runDirection * 30f,
                    y = 0f
                )
                val met = rig.met(
                    x = -runDirection * 7f,
                    y = SLOPE_HEIGHT,
                    Met.HELMET to false
                )
                runs(
                    met = met,
                    toX = runDirection * 7f
                ) { x -> (SLOPE_HEIGHT * (0.5f - runDirection * x / slopeWidth)).coerceIn(0f, SLOPE_HEIGHT) }
            }
        }
    }
})
