package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.world.body.IFixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.DELTA_SEQUENCES
import com.megaman.maverick.game.DeltaSequence
import com.megaman.maverick.game.DeltaSequenceStepper
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.decorations.PunkCityLampPost
import com.megaman.maverick.game.entities.projectiles.BikerGravel
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.isSensing
import com.megaman.maverick.game.utils.extensions.getCenter
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.ints.shouldBeGreaterThanOrEqual
import io.kotest.matchers.shouldBe
import kotlin.math.abs

private const val REV_SECONDS = 0.6f
private const val TURN_SECONDS = 0.3f
private const val CHARGE_TILES = 2.5f
private const val LAMP_TOP = 5f + 4.6875f

class BikerKibboTest : DescribeSpec({

    lateinit var rig: MetRig
    lateinit var stepper: DeltaSequenceStepper

    beforeEach {
        rig = MetRig(cameraTiles = 400f)
        stepper = DeltaSequenceStepper(rig.engine)
    }

    afterEach { rig.dispose() }

    fun centerX(biker: BikerKibbo) = biker.body.getCenter().x / MET_PPM

    fun playerCenterX() = rig.playerBody.getCenter().x / MET_PPM

    fun gravel() = rig.liveOf<BikerGravel>(BikerGravel.TAG)

    fun activeDamagers(biker: BikerKibbo): Array<IFixture> {
        val all = biker.body.getFixtures(Array(), FixtureType.DAMAGER)
        val active = Array<IFixture>()
        for (index in 0 until all.size) if (all[index].isActive()) active.add(all[index])
        return active
    }

    fun bottomY(biker: BikerKibbo) = biker.body.getY() / MET_PPM

    fun onGround(biker: BikerKibbo) = biker.body.isSensing(BodySense.FEET_ON_GROUND)

    fun introRoom2() {
        rig.block(
            x = 43f,
            y = 0f,
            width = 8f,
            height = 7f
        )
        rig.block(
            x = 51f,
            y = 0f,
            width = 1f,
            height = 14f
        )
        rig.block(
            x = 34f,
            y = 0f,
            width = 9f,
            height = 5f
        )
        rig.block(
            x = 18f,
            y = 0f,
            width = 11f,
            height = 4f
        )
        rig.death(
            x = 29f,
            y = -3f,
            width = 5f,
            height = 1f
        )
        MegaEntityFactory.fetch(PunkCityLampPost::class)!!.spawn(
            props(
                ConstKeys.BOUNDS pairTo GameRectangle(
                    x = 38f * MET_PPM,
                    y = 5f * MET_PPM,
                    width = 2f * MET_PPM,
                    height = MET_PPM
                )
            )
        ) shouldBe true
    }

    fun stepUntilOnLamp(sequence: DeltaSequence, biker: BikerKibbo) = withClue("lands on the lamp post") {
        stepper.stepUntil(
            sequence = sequence,
            maxSeconds = 3f
        ) { onGround(biker) && bottomY(biker) > LAMP_TOP - 0.1f } shouldBe true
    }

    describe("BikerKibbo") {
        for (sequence in DELTA_SEQUENCES) {
            it("revs in place, charges faster than it rides, then rides: ${sequence.name}") {
                rig.longFloor()
                rig.placePlayerCenter(
                    x = 60f,
                    y = 0f
                )
                val biker = rig.biker(
                    bottomCenterX = 0f,
                    bottomY = 0f
                )
                biker.facing shouldBe Facing.RIGHT
                biker.shownMove() shouldBe BikerKibboMove.REV
                val startX = centerX(biker)
                stepper.stepUntil(
                    sequence = sequence,
                    maxSeconds = 1f
                ) { biker.shownMove() != BikerKibboMove.REV }
                withClue("rev time") { stepper.time shouldBe (REV_SECONDS plusOrMinus 0.04f) }
                withClue("no x motion in rev") { centerX(biker) shouldBe (startX plusOrMinus 0.001f) }
                biker.key() shouldBe "ride"
                val chargeStartX = centerX(biker)
                stepper.step(sequence)
                withClue("charge speed") {
                    biker.body.physics.velocity.x shouldBe (BIKER_CHARGE_SPEED plusOrMinus 0.01f)
                }
                biker.shownMove() shouldBe BikerKibboMove.CHARGE
                stepper.stepUntil(
                    sequence = sequence,
                    maxSeconds = 1f
                ) { biker.shownMove() != BikerKibboMove.CHARGE }
                biker.shownMove() shouldBe BikerKibboMove.RIDE
                val chargeDistance = centerX(biker) - chargeStartX
                withClue("charge distance $chargeDistance") {
                    chargeDistance shouldBeGreaterThan CHARGE_TILES - 0.001f
                    chargeDistance shouldBeLessThan CHARGE_TILES + 12f / 30f + 0.001f
                }
                withClue("ride speed") { biker.body.physics.velocity.x shouldBe (BIKER_RIDE_SPEED plusOrMinus 0.01f) }
                stepper.step(sequence)
                stepper.step(sequence)
                withClue("ride speed stays at the cap") {
                    biker.body.physics.velocity.x shouldBeLessThan BIKER_RIDE_SPEED + 0.01f
                }
            }

            it("skids at a wall, flips facing only after the turn, then revs: ${sequence.name}") {
                rig.longFloor()
                rig.block(
                    x = 12f,
                    y = 0f,
                    width = 1f,
                    height = 6f
                )
                rig.placePlayerCenter(
                    x = 60f,
                    y = 0f
                )
                val biker = rig.biker(
                    bottomCenterX = 0f,
                    bottomY = 0f
                )
                stepper.stepUntil(
                    sequence = sequence,
                    maxSeconds = 4f
                ) { biker.shownMove() == BikerKibboMove.SKID_TURN } shouldBe true
                val turnStart = stepper.time
                var lastSpeed = abs(biker.body.physics.velocity.x)
                while (biker.shownMove() == BikerKibboMove.SKID_TURN) {
                    withClue("facing during the turn at ${stepper.time - turnStart} s") {
                        biker.facing shouldBe Facing.RIGHT
                    }
                    val speed = abs(biker.body.physics.velocity.x)
                    withClue("speed brakes") { speed shouldBeLessThan lastSpeed + 0.001f }
                    lastSpeed = speed
                    stepper.step(sequence)
                    (stepper.time - turnStart < 1f) shouldBe true
                }
                withClue("turn time") { (stepper.time - turnStart) shouldBe (TURN_SECONDS plusOrMinus 0.04f) }
                biker.shownMove() shouldBe BikerKibboMove.REV
                biker.facing shouldBe Facing.LEFT
                biker.body.physics.velocity.x shouldBe 0f
            }

            it("turns when the player is more than 3 tiles behind, and throws 3 gravel ahead: ${sequence.name}") {
                rig.longFloor()
                rig.placePlayerCenter(
                    x = 60f,
                    y = 0f
                )
                val biker = rig.biker(
                    bottomCenterX = 0f,
                    bottomY = 0f
                )
                stepper.stepUntil(
                    sequence = sequence,
                    maxSeconds = 3f
                ) { biker.shownMove() == BikerKibboMove.RIDE } shouldBe true
                rig.placePlayerCenter(
                    x = centerX(biker) - 3.5f,
                    y = 0f
                )
                stepper.stepUntil(
                    sequence = sequence,
                    maxSeconds = 0.2f
                ) { biker.shownMove() == BikerKibboMove.SKID_TURN } shouldBe true
                biker.facing shouldBe Facing.RIGHT
                stepper.step(sequence)
                val pieces = gravel()
                pieces.size shouldBe 3
                for (piece in pieces) withClue("gravel flies ahead (right) and up") {
                    piece.body.physics.velocity.x shouldBeGreaterThan 0f
                    piece.body.getCenter().x shouldBeGreaterThan biker.body.getCenter().x
                }
                stepper.stepUntil(
                    sequence = sequence,
                    maxSeconds = 1f
                ) { biker.shownMove() == BikerKibboMove.REV } shouldBe true
                biker.facing shouldBe Facing.LEFT
            }

            it("drops from the lamp post to the floor and faces a player under the lamp: ${sequence.name}") {
                introRoom2()
                rig.placePlayerCenter(
                    x = 38.5f,
                    y = 5f
                )
                val biker = rig.biker(
                    bottomCenterX = 47f,
                    bottomY = 7f
                )
                biker.facing shouldBe Facing.LEFT
                stepUntilOnLamp(
                    sequence = sequence,
                    biker = biker
                )
                var bikerRose = false
                withClue("lands on the floor") {
                    stepper.stepUntil(
                        sequence = sequence,
                        maxSeconds = 2f
                    ) {
                        if (!onGround(biker) && biker.body.physics.velocity.y > 0f) bikerRose = true
                        onGround(biker) && bottomY(biker) < 5.1f
                    } shouldBe true
                }
                withClue("no jump after the lamp post") { bikerRose shouldBe false }
                withClue("lands on the floor block") { centerX(biker) shouldBeGreaterThan 34f }
                stepper.stepUntil(
                    sequence = sequence,
                    maxSeconds = 1.5f
                ) { biker.shownMove() == BikerKibboMove.REV } shouldBe true
                withClue("faces the player") { biker.facing shouldBe Facing.RIGHT }
                val end = stepper.time + 3f
                while (stepper.time < end) {
                    stepper.step(sequence)
                    withClue("at ${stepper.time} s") { bottomY(biker) shouldBeGreaterThan 4.95f }
                }
            }

            it("jumps from the platform to the lamp post for a player near the platform foot: ${sequence.name}") {
                introRoom2()
                rig.placePlayerCenter(
                    x = 41f,
                    y = 5f
                )
                val biker = rig.biker(
                    bottomCenterX = 47f,
                    bottomY = 7f
                )
                biker.facing shouldBe Facing.LEFT
                stepper.stepUntil(
                    sequence = sequence,
                    maxSeconds = 0.3f
                ) { onGround(biker) } shouldBe true
                var maxY = bottomY(biker)
                var leftGround = false
                stepper.stepUntil(
                    sequence = sequence,
                    maxSeconds = 3f
                ) {
                    if (bottomY(biker) > maxY) maxY = bottomY(biker)
                    if (!onGround(biker)) leftGround = true
                    leftGround && onGround(biker)
                } shouldBe true
                withClue("jumped off the platform") { maxY shouldBeGreaterThan 7.5f }
                withClue("landed on the lamp post") { bottomY(biker) shouldBe (LAMP_TOP plusOrMinus 0.1f) }
            }

            it("turns and jumps back at the ledge for a player far behind: ${sequence.name}") {
                introRoom2()
                rig.placePlayerCenter(
                    x = 38.5f,
                    y = 5f
                )
                val biker = rig.biker(
                    bottomCenterX = 44.5f,
                    bottomY = 7f
                )
                biker.facing shouldBe Facing.LEFT
                stepper.stepUntil(
                    sequence = sequence,
                    maxSeconds = 0.3f
                ) { onGround(biker) } shouldBe true
                rig.placePlayerCenter(
                    x = 50f,
                    y = 7f
                )
                var minY = bottomY(biker)
                var leftGround = false
                withClue("lands again") {
                    stepper.stepUntil(
                        sequence = sequence,
                        maxSeconds = 3f
                    ) {
                        if (bottomY(biker) < minY) minY = bottomY(biker)
                        if (!onGround(biker)) leftGround = true
                        leftGround && onGround(biker)
                    } shouldBe true
                }
                biker.facing shouldBe Facing.RIGHT
                withClue("back on the platform") { bottomY(biker) shouldBe (7f plusOrMinus 0.1f) }
                withClue("never below the platform") { minY shouldBeGreaterThan 6.5f }
            }

            it("drops from the lamp post when the jump over the pit is not safe: ${sequence.name}") {
                introRoom2()
                rig.placePlayerCenter(
                    x = 20f,
                    y = 4f
                )
                val biker = rig.biker(
                    bottomCenterX = 47f,
                    bottomY = 7f
                )
                stepUntilOnLamp(
                    sequence = sequence,
                    biker = biker
                )
                var bikerRose = false
                var minY = bottomY(biker)
                withClue("lands on the floor") {
                    stepper.stepUntil(
                        sequence = sequence,
                        maxSeconds = 2f
                    ) {
                        if (bottomY(biker) < minY) minY = bottomY(biker)
                        if (!onGround(biker) && biker.body.physics.velocity.y > 0f) bikerRose = true
                        onGround(biker) && bottomY(biker) < 5.1f
                    } shouldBe true
                }
                withClue("no jump after the lamp post") { bikerRose shouldBe false }
                withClue("on the floor block") {
                    centerX(biker) shouldBeGreaterThan 34f
                    centerX(biker) shouldBeLessThan 43f
                    minY shouldBeGreaterThan 4.95f
                }
            }

            it("does not jump at a seam between two blocks of the same height: ${sequence.name}") {
                rig.block(
                    x = -10f,
                    y = -1f,
                    width = 20f,
                    height = 1f
                )
                rig.block(
                    x = 10f,
                    y = -1f,
                    width = 30f,
                    height = 1f
                )
                rig.placePlayerCenter(
                    x = 60f,
                    y = 0f
                )
                val biker = rig.biker(
                    bottomCenterX = 0f,
                    bottomY = 0f
                )
                stepper.stepUntil(
                    sequence = sequence,
                    maxSeconds = 4f
                ) {
                    withClue("at ${stepper.time} s, x ${centerX(biker)}") {
                        bottomY(biker) shouldBeLessThan 0.1f
                        biker.body.physics.velocity.y shouldBeLessThan 0.01f
                    }
                    centerX(biker) > 15f
                } shouldBe true
            }

            it("jumps forward at a ledge for a player more than 3 tiles ahead: ${sequence.name}") {
                rig.block(
                    x = -10f,
                    y = -1f,
                    width = 20f,
                    height = 1f
                )
                rig.block(
                    x = 14f,
                    y = -1f,
                    width = 30f,
                    height = 1f
                )
                rig.death(
                    x = 10f,
                    y = -6f,
                    width = 4f,
                    height = 1f
                )
                rig.placePlayerCenter(
                    x = 30f,
                    y = 0f
                )
                val biker = rig.biker(
                    bottomCenterX = 0f,
                    bottomY = 0f
                )
                stepper.stepUntil(
                    sequence = sequence,
                    maxSeconds = 3f
                ) { biker.shownMove() == BikerKibboMove.RIDE && onGround(biker) } shouldBe true
                var maxY = 0f
                var leftGround = false
                withClue("lands again") {
                    stepper.stepUntil(
                        sequence = sequence,
                        maxSeconds = 4f
                    ) {
                        if (bottomY(biker) > maxY) maxY = bottomY(biker)
                        if (!onGround(biker)) leftGround = true
                        leftGround && onGround(biker)
                    } shouldBe true
                }
                withClue("jumped") { maxY shouldBeGreaterThan 1f }
                withClue("landed past the gap") {
                    centerX(biker) shouldBeGreaterThan 14f
                    bottomY(biker) shouldBe (0f plusOrMinus 0.1f)
                }
                biker.facing shouldBe Facing.RIGHT
            }

            it("does not drop into a pit for a player near the ledge: ${sequence.name}") {
                rig.block(
                    x = -10f,
                    y = -1f,
                    width = 20f,
                    height = 1f
                )
                rig.death(
                    x = 10f,
                    y = -9f,
                    width = 10f,
                    height = 1f
                )
                rig.placePlayerCenter(
                    x = 11.5f,
                    y = 0f
                )
                val biker = rig.biker(
                    bottomCenterX = 0f,
                    bottomY = 0f
                )
                var bikerTurned = false
                val end = stepper.time + 4f
                while (stepper.time < end) {
                    stepper.step(sequence)
                    if (biker.facing == Facing.LEFT) bikerTurned = true
                    withClue("at ${stepper.time} s") { bottomY(biker) shouldBeGreaterThan -0.5f }
                }
                withClue("turned back at the ledge") { bikerTurned shouldBe true }
            }
        }

        it("does not turn for a player who stays 2 tiles behind") {
            rig.longFloor()
            rig.placePlayerCenter(
                x = 60f,
                y = 0f
            )
            val biker = rig.biker(
                bottomCenterX = 0f,
                bottomY = 0f
            )
            val sequence = DELTA_SEQUENCES[1]
            stepper.stepUntil(
                sequence = sequence,
                maxSeconds = 3f
            ) { biker.shownMove() == BikerKibboMove.RIDE } shouldBe true
            val end = stepper.time + 1.5f
            while (stepper.time < end) {
                rig.placePlayerCenter(
                    x = centerX(biker) - 2f,
                    y = 0f
                )
                stepper.step(sequence)
                withClue("at ${stepper.time} s") { biker.shownMove() shouldBe BikerKibboMove.RIDE }
            }
        }

        it("passes a standing player before each turn") {
            rig.longFloor()
            rig.placePlayerCenter(
                x = 20f,
                y = 0f
            )
            val biker = rig.biker(
                bottomCenterX = 0f,
                bottomY = 0f
            )
            val sequence = DELTA_SEQUENCES[1]
            var turns = 0
            var lastSide = 0f
            var passedSinceTurn = true
            var lastMove = biker.shownMove()
            while (stepper.time < 10f) {
                stepper.step(sequence)
                val side = Math.signum(playerCenterX() - centerX(biker))
                if (lastSide != 0f && side != lastSide) passedSinceTurn = true
                lastSide = side
                if (biker.shownMove() == BikerKibboMove.SKID_TURN && lastMove != BikerKibboMove.SKID_TURN) {
                    turns++
                    withClue("turn $turns at ${stepper.time} s: passed the player since the last turn") {
                        passedSinceTurn shouldBe true
                    }
                    withClue("turn $turns at ${stepper.time} s: the player is more than 3 tiles behind") {
                        ((centerX(biker) - playerCenterX()) * biker.facing.value) shouldBeGreaterThan 3f
                    }
                    passedSinceTurn = false
                }
                lastMove = biker.shownMove()
            }
            turns shouldBeGreaterThanOrEqual 2
        }

        it("does not turn again for a player who got behind it without being passed") {
            rig.longFloor()
            rig.placePlayerCenter(
                x = 60f,
                y = 0f
            )
            val biker = rig.biker(
                bottomCenterX = 0f,
                bottomY = 0f
            )
            val sequence = DELTA_SEQUENCES[1]
            stepper.stepUntil(
                sequence = sequence,
                maxSeconds = 3f
            ) { biker.shownMove() == BikerKibboMove.RIDE } shouldBe true
            rig.placePlayerCenter(
                x = centerX(biker) - 4f,
                y = 0f
            )
            stepper.stepUntil(
                sequence = sequence,
                maxSeconds = 1f
            ) { biker.shownMove() == BikerKibboMove.REV } shouldBe true
            biker.facing shouldBe Facing.LEFT
            rig.placePlayerCenter(
                x = centerX(biker) + 4f,
                y = 0f
            )
            val end = stepper.time + 3f
            while (stepper.time < end) {
                stepper.step(sequence)
                withClue("at ${stepper.time} s") { (biker.shownMove() != BikerKibboMove.SKID_TURN) shouldBe true }
            }
            biker.facing shouldBe Facing.LEFT
        }

        it("has an active flame damager behind it only while it revs") {
            rig.longFloor()
            rig.block(
                x = 12f,
                y = 0f,
                width = 1f,
                height = 6f
            )
            rig.placePlayerCenter(
                x = 60f,
                y = 0f
            )
            val biker = rig.biker(
                bottomCenterX = 0f,
                bottomY = 0f
            )
            val sequence = DELTA_SEQUENCES[1]
            val seenMoves = HashSet<BikerKibboMove>()
            while (stepper.time < 4f) {
                val stepMove = biker.shownMove()
                val stepFacing = biker.facing
                stepper.step(sequence)
                val damagers = activeDamagers(biker)
                if (stepMove != null) seenMoves.add(stepMove)
                withClue("$stepMove at ${stepper.time} s") {
                    when (stepMove) {
                        BikerKibboMove.REV -> {
                            damagers.size shouldBe 2
                            val flame = damagers.first {
                                it.getShape().getBoundingRectangle(GameRectangle()).getWidth() < biker.body.getWidth()
                            }
                            val behind = (flame.getShape().getCenter().x - biker.body.getCenter().x) * stepFacing.value
                            behind shouldBeLessThan -biker.body.getWidth() / 2f
                        }
                        else -> damagers.size shouldBe 1
                    }
                }
            }
            seenMoves shouldBe BikerKibboMove.entries.toSet()
        }
    }

    describe("BikerGravel") {
        it("lets a charged shot pass through, and dies on the floor") {
            rig.longFloor()
            rig.placePlayerCenter(
                x = 60f,
                y = 0f
            )
            val piece = MegaEntityFactory.fetch(BikerGravel::class)!!
            piece.spawn(
                props(
                    ConstKeys.POSITION pairTo Vector2(5f * MET_PPM, 3f * MET_PPM),
                    ConstKeys.IMPULSE pairTo Vector2(0f, 3.75f * MET_PPM),
                    ConstKeys.CULL_OUT_OF_BOUNDS pairTo false,
                    ConstKeys.CULL_EVENTS pairTo false
                )
            ) shouldBe true
            val shot = rig.chargedShot(
                full = true,
                x = 3.5f,
                y = 3f,
                direction = 1f
            )
            var shotOverlappedGravel = false
            val sequence = DELTA_SEQUENCES[1]
            while (shot.body.getCenter().x < 7f * MET_PPM && stepper.time < 1f) {
                stepper.step(sequence)
                if (shot.body.getBounds(GameRectangle()).overlaps(piece.body.getBounds(GameRectangle())))
                    shotOverlappedGravel = true
                withClue("gravel alive at ${stepper.time} s") { piece.existenceState.liveNow shouldBe true }
            }
            shotOverlappedGravel shouldBe true
            withClue("the shot keeps going right") { shot.body.physics.velocity.x shouldBeGreaterThan 0f }
            shot.existenceState.liveNow shouldBe true
            stepper.stepUntil(
                sequence = sequence,
                maxSeconds = 2f
            ) { !piece.existenceState.liveNow } shouldBe true
            withClue("the gravel died on the floor") { piece.body.getY() shouldBeLessThan 0.5f * MET_PPM }
        }
    }
})
