package com.megaman.maverick.game.entities.enemies

import com.maverick.game.engine.entities.body
import com.megaman.maverick.game.ConstKeys
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.shouldBe

private const val RUN_SPEED = 8f
private const val MAX_RUN_SPEED_DROP_PER_FRAME = 16f * MET_DELTA + 0.001f

private class MetRunFrame(val speed: Float, val x: Float)

class MetHeadwindRunTest : DescribeSpec({

    lateinit var room: EnemyStormRoom

    afterEach { room.dispose() }

    fun runningMet(): Met {
        room.rig.hardMode()
        val met = room.rig.met(10f, 1f)
        room.framesUntil(5f) { met.key() == "Run" }
        return met
    }

    fun Met.runSpeed() = body.physics.velocity.x / MET_PPM

    describe("a Met that runs into the wind") {

        it("loses its run speed smoothly to 0 under a steady full push, is carried downwind, and only then is blown") {
            room = EnemyStormRoom()
            val met = runningMet()
            room.spawnZone(
                offset = STORM_FULL_GUST,
                height = 14f,
                zoneProps = arrayOf(ConstKeys.GUST to 5f)
            )

            val frames = ArrayList<MetRunFrame>()
            room.framesUntil(2f) {
                val blown = met.key() == "BlownCry"
                if (!blown) {
                    withClue("frame ${frames.size}") { met.key() shouldBe "Run" }
                    frames.add(MetRunFrame(met.runSpeed(), met.tiles().x))
                }
                blown
            }

            frames.first().speed shouldBe (RUN_SPEED plusOrMinus 0.5f)
            for (i in 1 until frames.size) withClue("frame $i") {
                val drop = frames[i - 1].speed - frames[i].speed
                drop shouldBeGreaterThan -0.001f
                drop shouldBeLessThan MAX_RUN_SPEED_DROP_PER_FRAME
            }
            withClue("halted on the frame before the blow") { frames.last().speed shouldBe 0f }
            withClue("the halt takes the time of the slowdown") {
                frames.count { it.speed > 0f } * MET_DELTA shouldBeGreaterThan 0.4f
            }
            val farthestUpwind = frames.maxOf { it.x }
            withClue("moves upwind first, then the push carries it downwind before the blow") {
                farthestUpwind shouldBeGreaterThan frames.first().x
                frames.last().x shouldBeLessThan farthestUpwind - 0.3f
            }
        }
    }

    describe("a Met that runs with no push") {

        it("keeps its full run speed for the whole run") {
            room = EnemyStormRoom()
            val met = runningMet()

            var runTime = 0f
            room.framesUntil(2f) {
                val running = met.key() == "Run"
                if (running) {
                    withClue("at ${runTime}s") { met.runSpeed() shouldBe RUN_SPEED }
                    runTime += MET_DELTA
                }
                !running
            }
            runTime shouldBeGreaterThan 0.9f
        }
    }
})
