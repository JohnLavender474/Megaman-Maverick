package com.megaman.maverick.game.entities.enemies

import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.entities.body
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.isSensing
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.collections.shouldBeIn
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe

private const val STEP_X = 3f
private const val MET_AT_STEP_X = STEP_X - 0.2f - 0.5f
private const val STEP_TOP = 1.5f
private const val FAR_FLOOR_X = 3.5f
private const val JUMP_CROUCH = 0.2f
private const val BOTH_FEET_OVERHANG = 0.1f
private const val PIT_WIDTH = 3f
private const val PIT_TOO_WIDE_FOR_KICKS = 8f
private const val PIT_RIM = 3f
private const val PIT_FAR_PLAYER_X = 20f

class MetJumpTest : DescribeSpec({

    lateinit var rig: MetRig

    beforeEach { rig = MetRig(cameraTiles = 400f) }

    afterEach { rig.dispose() }

    fun stepLevel() {
        rig.block(-30f, 0f, 60f, 1f)
        rig.block(STEP_X, 1f, 6f, STEP_TOP - 1f)
        rig.placePlayer(7f, STEP_TOP)
    }

    fun gapLevel() {
        rig.block(-30f, 0f, 32f, 1f)
        rig.block(FAR_FLOOR_X, 0f, 20f, 1f)
        rig.death(2f, -3f, FAR_FLOOR_X - 2f, 1f)
        rig.placePlayer(10f, 1f)
    }

    fun firstCrouch(met: Met) {
        val seen = ArrayList<String>()
        withClue({ "keys ${seen.distinct()} at ${met.tiles()}" }) {
            rig.ticksUntil(6f) {
                seen.add(met.key())
                met.key() == "JumpCrouch"
            } shouldBe true
        }
    }

    describe("a helmeted Met at a step") {

        it("crouches 0.2 s in place (JumpCrouch), then jumps (Jump) and lands with both feet on the step") {
            stepLevel()
            val met = rig.met(MET_AT_STEP_X, 1f)
            firstCrouch(met)
            val crouchX = met.tiles().x

            val crouch = rig.ticksWhile(met, "JumpCrouch", 1f)
            withClue("the crouch, from its first frame") { crouch shouldBe (JUMP_CROUCH plusOrMinus 1.5f * MET_DELTA) }
            met.tiles().x shouldBe (crouchX plusOrMinus 0.001f)
            met.key() shouldBe "Jump"

            rig.ticksUntil(2f) { met.body.isSensing(BodySense.FEET_ON_GROUND) && met.key() != "Jump" } shouldBe true
            met.body.getY() / MET_PPM shouldBe (STEP_TOP plusOrMinus 0.05f)
            withClue("both feet on the step: at most ${BOTH_FEET_OVERHANG} tile over its edge") {
                met.body.getX() / MET_PPM shouldBeGreaterThan STEP_X - BOTH_FEET_OVERHANG
            }
        }

        it("keeps its take-off speed through the jump when no push reaches it") {
            stepLevel()
            val met = rig.met(
                x = MET_AT_STEP_X,
                y = 1f
            )
            firstCrouch(met)
            rig.ticksWhile(
                met = met,
                key = "JumpCrouch",
                maxSeconds = 1f
            )
            met.key() shouldBe "Jump"
            val takeOffSpeedX = met.body.physics.velocity.x / MET_PPM
            takeOffSpeedX shouldBeGreaterThan 0f

            val airSpeedsX = ArrayList<Float>()
            rig.ticksUntil(2f) {
                if (met.key() == "Jump") airSpeedsX.add(met.body.physics.velocity.x / MET_PPM)
                met.body.isSensing(BodySense.FEET_ON_GROUND) && met.key() != "Jump"
            } shouldBe true
            airSpeedsX.size shouldBeGreaterThan 5
            airSpeedsX.forEach { it shouldBe (takeOffSpeedX plusOrMinus 0.001f) }
        }

        it("leaves the crouch for SHIELDING when it is frozen") {
            stepLevel()
            val met = rig.met(MET_AT_STEP_X, 1f)
            firstCrouch(met)
            met.frozen = true
            rig.tick()
            met.key() shouldBe "frozen"

            rig.ticksUntil(3f) { met.key() != "frozen" } shouldBe true
            met.key() shouldBe "LayDown"
        }

        it("leaves the crouch for STUNNED on a charged hit") {
            stepLevel()
            val met = rig.met(MET_AT_STEP_X, 1f)
            firstCrouch(met)
            rig.shootAt(met, full = false)

            val keys = ArrayList<String>()
            rig.ticksUntil(0.3f) {
                keys.add(met.key())
                met.key() == "Stunned"
            } shouldBe true
            keys shouldNotContain "Jump"
        }

        it("leaves the crouch for DESPERATE_RUN when a third charged hit breaks its helmet") {
            stepLevel()
            val met = rig.met(-3f, 1f)
            rig.stunAndRecover(met)
            rig.stunAndRecover(met)
            firstCrouch(met)
            rig.shootAt(met, full = false)

            val crouch = rig.ticksWhile(met, "JumpCrouch", 0.3f)
            withClue("the crouch ends at the hit, before its 0.2 s") { crouch shouldBeLessThan 0.15f }
            withClue("a desperate Met plans its step jump at once") {
                met.key() shouldBeIn DESPERATE_KEYS + "NoHelmetJump"
            }
            rig.helmets().size shouldBe 0
        }
    }

    describe("a jump with no crouch") {

        it("over a gap starts at once and lands with both feet on the far floor") {
            gapLevel()
            val met = rig.met(0f, 1f)
            val keys = rig.keysUntil(met, 3f)

            keys shouldContain "Jump"
            keys shouldNotContain "JumpCrouch"
            met.body.getY() / MET_PPM shouldBe (1f plusOrMinus 0.01f)
            withClue("both feet on the far floor: at most ${BOTH_FEET_OVERHANG} tile over its edge") {
                met.body.getX() / MET_PPM shouldBeGreaterThan FAR_FLOOR_X - BOTH_FEET_OVERHANG
            }
        }

        it("up a step by a Met with no helmet starts at once") {
            stepLevel()
            val met = rig.met(-3f, 1f, ConstKeys.RIGHT to true)
            rig.ticks(0.2f)
            rig.stun(met, full = true, fromLeft = false)
            val helmet = rig.helmetOf(met).shouldNotBeNull()
            rig.ticks(0.15f)
            rig.hitHelmet(helmet, fromRight = false)
            rig.ticks(0.1f)
            rig.hitHelmet(helmet, fromRight = false)
            rig.ticksUntil(2f) { met.key() in DESPERATE_KEYS } shouldBe true

            val keys = rig.keysUntil(met, 2f)
            keys shouldContain "NoHelmetJump"
            keys shouldNotContain "JumpCrouch"
            met.facing shouldBe Facing.RIGHT
        }
    }

    describe("a helmetless Met in a pit 2 tiles deep") {

        fun pitWalls(pitWidth: Float) {
            rig.block(
                x = -30f,
                y = 1f,
                width = 30f,
                height = PIT_RIM - 1f
            )
            rig.block(
                x = pitWidth,
                y = 1f,
                width = 27f,
                height = PIT_RIM - 1f
            )
        }

        fun helmetlessMetInPit(pitWidth: Float): Met {
            rig.block(
                x = -30f,
                y = -2f,
                width = 60f,
                height = 3f
            )
            rig.placePlayer(
                x = PIT_FAR_PLAYER_X,
                y = PIT_RIM
            )
            val met = rig.met(
                x = pitWidth / 2f,
                y = 1f,
                Met.RUNNING_ALLOWED to false
            )
            rig.ticks(0.2f)
            rig.stun(
                met = met,
                full = true
            )
            val helmet = rig.helmetOf(met).shouldNotBeNull()
            rig.ticks(0.15f)
            rig.hitHelmet(helmet)
            rig.ticks(0.1f)
            rig.hitHelmet(helmet)
            withClue("the walls rise while the Met is stunned, so no shot hits them") { met.key() shouldBe "Stunned" }
            pitWalls(pitWidth)
            rig.ticksUntil(2f) { met.key() in DESPERATE_KEYS } shouldBe true
            return met
        }

        it("3 tiles wide: jumps out to the player on the rim within 3 s, in NoHelmetJump, and lands on the rim") {
            val met = helmetlessMetInPit(PIT_WIDTH)
            rig.placePlayer(
                x = 4.5f,
                y = PIT_RIM
            )
            val keys = ArrayList<String>()
            withClue({ "keys ${keys.distinct()} at ${met.tiles()}" }) {
                rig.ticksUntil(3f) {
                    keys.add(met.key())
                    met.key() == "NoHelmetJump"
                } shouldBe true
                rig.ticksUntil(2f) { met.body.isSensing(BodySense.FEET_ON_GROUND) && met.key() != "NoHelmetJump" } shouldBe true
                met.body.getY() / MET_PPM shouldBe (PIT_RIM plusOrMinus 0.05f)
            }
        }

        it("8 tiles wide, which no kick leaves: shows no NoHelmetRun frame against the wall, through a pause and the next run, with the player far away") {
            val met = helmetlessMetInPit(PIT_TOO_WIDE_FOR_KICKS)
            rig.ticksUntil(3f) { met.key() == "NoHelmetStand" } shouldBe true
            val keys = rig.keysUntil(
                met = met,
                seconds = 5f
            )
            keys shouldNotContain "NoHelmetRun"
            keys shouldNotContain "NoHelmetJump"
        }
    }

    describe("the jump animations") {

        fun animation(met: Met, key: String): Animation {
            val animator = met.getComponent(AnimationsComponent::class)!!.getAnimator(AnimationsComponent.DEFAULT_KEY)
            return (animator as Animator).animations[key].shouldNotBeNull() as Animation
        }

        listOf("", "Snow").forEach { prefix ->
            it("plays ${prefix}JumpCrouch once in 3 frames of 0.06 s, inside the 0.2 s crouch, and loops ${prefix}Jump in 2 frames of 0.1 s") {
                rig.block(-30f, 0f, 60f, 1f)
                val met = rig.met(0f, 1f)

                val crouch = animation(met, "${prefix}JumpCrouch")
                crouch.size() shouldBe 3
                crouch.getDuration() shouldBe (0.18f plusOrMinus 0.0001f)
                crouch.isLooping() shouldBe false

                val jump = animation(met, "${prefix}Jump")
                jump.size() shouldBe 2
                jump.getDuration() shouldBe (0.2f plusOrMinus 0.0001f)
                jump.isLooping() shouldBe true
            }
        }

        it("loops BlownCry in 2 frames of 0.1 s and Blown in 8 frames of 0.075 s") {
            rig.block(-30f, 0f, 60f, 1f)
            val met = rig.met(0f, 1f)

            val cry = animation(met, "BlownCry")
            cry.size() shouldBe 2
            cry.getDuration() shouldBe (0.2f plusOrMinus 0.0001f)
            cry.isLooping() shouldBe true

            val blown = animation(met, "Blown")
            blown.size() shouldBe 8
            blown.getDuration() shouldBe (0.6f plusOrMinus 0.0001f)
            blown.isLooping() shouldBe true
        }
    }
})
