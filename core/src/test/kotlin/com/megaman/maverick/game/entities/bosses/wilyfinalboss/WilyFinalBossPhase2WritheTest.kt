package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.megaman.maverick.game.entities.hazards.WilyCapsuleTentacle
import com.megaman.maverick.game.entities.hazards.WilyCapsuleTentacleJoint
import com.megaman.maverick.game.entities.megaman.components.getMegamanSpritePriority
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.setBodySense
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.ints.shouldBeLessThan
import io.kotest.matchers.shouldBe

private fun WilyFinalBossRig.standMegamanOnFloor(x: Float) {
    val body = players[0].body
    body.setX(x * T - body.getWidth() / 2f)
    body.setY(T)
    body.setBodySense(BodySense.FEET_ON_GROUND, true)
}

/** The joints of [claw], in chain order from the anchor. */
private fun WilyFinalBossRig.jointsOf(claw: WilyCapsuleTentacle): List<WilyCapsuleTentacleJoint> =
    clawHitParts().filter { it is WilyCapsuleTentacleJoint && it.owner === claw }.map { it as WilyCapsuleTentacleJoint }

/** Runs [joint]'s sprite pre-process and returns its sprites: the joint, then its path shadow ghosts. */
private fun spritesOf(joint: WilyCapsuleTentacleJoint): Pair<GameSprite, List<GameSprite>> {
    val component = joint.getComponent(SpritesComponent::class)!!
    component.preProcess(0f)
    val ghosts = (0 until WilyCapsuleTentacle.PATH_SHADOW_GHOSTS)
        .map { component.sprites["${WilyCapsuleTentacleJoint.PATH_SHADOW_KEY_PREFIX}$it"] }
    return component.sprites[WilyCapsuleTentacleJoint.TAG] to ghosts
}

/** The joint sprite's center minus the joint body's center, in x (game px). */
private fun shiverOf(joint: WilyCapsuleTentacleJoint): Float {
    val sprite = spritesOf(joint).first
    return sprite.x + sprite.width / 2f - joint.body.getCenter(Vector2()).x
}

private fun WilyFinalBossRig.ghostsShown(claw: WilyCapsuleTentacle) =
    jointsOf(claw).sumOf { joint -> spritesOf(joint).second.count { !it.hidden } }

class WilyFinalBossPhase2WritheTest : DescribeSpec({

    lateinit var rig: WilyFinalBossRig

    afterEach { rig.dispose() }

    for (hardMode in listOf(false, true)) {
        it("shivers the claw that a lunge or a pin moves at the start of its tell, then shows its path shadow (hard=$hardMode)") {
            rig = WilyFinalBossRig(hardMode = hardMode)
            rig.toPhase2()
            rig.landPlayers()
            rig.standMegamanOnFloor(x = 3f)
            var clawTells = 0
            var lastState = rig.phase2State
            rig.ticksUntil(90f) {
                val state = rig.phase2State
                if (state == "PREPARE" && lastState != "PREPARE") {
                    rig.tick()
                    val claws = rig.claws()
                    val shivering = claws.filter { claw -> rig.jointsOf(claw).any { shiverOf(it) != 0f } }
                    rig.ticksUntil(2f) { rig.phase2State != "PREPARE" }
                    val attack = rig.phase2State
                    if (attack == "LUNGE" || attack == "PIN") {
                        clawTells++
                        withClue("tell of $attack") {
                            shivering.size shouldBeGreaterThan 0
                            for (claw in shivering) rig.ghostsShown(claw) shouldBeGreaterThan 0
                        }
                    }
                }
                lastState = rig.phase2State
                clawTells >= 3
            } shouldBe true
        }
    }

    it("shows no path shadow while a claw hangs idle, and none on the joint at the anchor") {
        rig = WilyFinalBossRig()
        rig.toPhase2()
        rig.landPlayers()
        rig.standMegamanOnFloor(x = 3f)
        var idleChecks = 0
        var busyGhosts = 0
        rig.ticksUntil(40f) {
            for (claw in rig.claws()) {
                val joints = rig.jointsOf(claw)
                spritesOf(joints[0]).second.count { !it.hidden } shouldBe 0
                if (rig.phase2State == "HOVER" && claw.isIdle()) {
                    idleChecks++
                    rig.ghostsShown(claw) shouldBe 0
                } else if (!claw.isIdle()) busyGhosts += rig.ghostsShown(claw)
            }
            false
        }
        idleChecks shouldBeGreaterThan 60
        busyGhosts shouldBeGreaterThan 0
    }

    it("draws the path shadow under Mega Man") {
        rig = WilyFinalBossRig()
        rig.toPhase2()
        rig.landPlayers()
        rig.tick()
        val joint = rig.jointsOf(rig.claws()[0])[1]
        val ghost = spritesOf(joint).second[0]
        ghost.priority.compareTo(getMegamanSpritePriority(DrawingPriority())) shouldBeLessThan 0
    }
})
