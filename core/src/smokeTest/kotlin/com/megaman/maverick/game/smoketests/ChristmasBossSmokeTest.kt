package com.megaman.maverick.game.smoketests

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.entities.body
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.LaunchOptions
import com.megaman.maverick.game.controllers.MegaControllerButton
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.bosses.MechaSanta
import com.megaman.maverick.game.entities.bosses.mechasanta.MechaSantaMove
import com.megaman.maverick.game.entities.hazards.MechaReindeer
import com.megaman.maverick.game.entities.projectiles.ChristmasPresent
import com.megaman.maverick.game.entities.state.BossPhase
import com.megaman.maverick.game.levels.MaverickLevels
import com.megaman.maverick.game.screens.menus.ExtrasScreen
import com.megaman.maverick.game.world.body.getCenter
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import io.kotest.matchers.ints.shouldBeLessThan
import io.kotest.matchers.maps.shouldBeEmpty
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import java.util.IdentityHashMap

private const val FLOOR_Y = 48f
private const val GATE_X = 351f
private const val MAX_PRESENT_FRAMES = 240

private fun boss() = MegaGameEntities.getOfType(EntityType.BOSS).orderedItems().firstOrNull { it is MechaSanta } as MechaSanta?

class ChristmasBossSmokeTest : DescribeSpec({

    describe("the boss room of the Christmas stage") {

        it("runs the fight from the gate to the extras screen") {
            val headless = HeadlessGame(
                LaunchOptions(
                    level = MaverickLevels.CHRISTMAS_STAGE.name,
                    room = "rooftop",
                    autoPerf = false,
                    randSeed = "7"
                )
            )
            val presentFrames = IdentityHashMap<ChristmasPresent, Int>()
            val moves = HashSet<MechaSantaMove>()

            fun step() {
                headless.megaman.setHealthToMax()
                boss()?.move?.let { moves.add(it) }
                val presents = MegaGameEntities.getOfType(EntityType.PROJECTILE).orderedItems().filterIsInstance<ChristmasPresent>()
                presentFrames.keys.retainAll(presents.toSet())
                presents.forEach { present ->
                    presentFrames.merge(present, 1, Int::plus)!! shouldBeLessThan MAX_PRESENT_FRAMES
                    present.body.getCenter().y / ConstVals.PPM shouldBeGreaterThanOrEqual FLOOR_Y
                }
            }

            fun runUntil(what: String, seconds: Float, done: () -> Boolean) = withClue("$what within $seconds seconds") {
                headless.until(
                    seconds = seconds,
                    each = ::step,
                    done = done
                ) shouldBe true
            }

            try {
                headless.until(1f) { false }
                headless.megaman.body.setBottomCenterToPoint(Vector2(GATE_X, FLOOR_Y).scl(ConstVals.PPM.toFloat()))
                headless.held.add(MegaControllerButton.RIGHT.defaultKeyboardKey)
                runUntil("the gate", 10f) { boss() != null }
                headless.held.clear()

                runUntil("the start of the fight", 10f) { boss()!!.bossComponent.phase == BossPhase.FIGHT }
                runUntil("the moves of phase 1", 120f) {
                    moves.containsAll(
                        listOf(
                            MechaSantaMove.PRESENT_RUN,
                            MechaSantaMove.LOBBED_PRESENTS,
                            MechaSantaMove.NOSE_SHOTS,
                            MechaSantaMove.LOW_CHARGE
                        )
                    )
                }

                boss()!!.translateHealth(-MechaSanta.PHASE_2_HEALTH)
                runUntil("phase 2", 10f) { boss()!!.inPhase2 }
                runUntil("the moves of phase 2", 120f) { moves.size == MechaSantaMove.entries.size }

                boss()!!.translateHealth(-ConstVals.MAX_HEALTH)
                runUntil("the end of the boss", 10f) { boss() == null }
                MegaGameEntities.getOfType(EntityType.HAZARD).orderedItems().count { it is MechaReindeer } shouldBe 0
                presentFrames.shouldBeEmpty()

                val levelScreen = headless.game.currentScreen
                runUntil("the end of the level", 20f) { headless.game.currentScreen !== levelScreen }
                headless.game.currentScreen.shouldBeInstanceOf<ExtrasScreen>()
            } finally {
                headless.dispose()
            }
        }
    }
})
