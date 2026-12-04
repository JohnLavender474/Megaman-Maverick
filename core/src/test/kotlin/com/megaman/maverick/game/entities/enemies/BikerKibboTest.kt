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

private const val RIDE_SPEED = 8f * MET_PPM
private const val CHARGE_SPEED = 12f * MET_PPM
private const val REV_SECONDS = 0.6f
private const val TURN_SECONDS = 0.3f
private const val CHARGE_TILES = 2.5f
private const val LAMP_TOP = 5f + 4.6875f

private class DeltaSequence(val name: String, val deltas: FloatArray)

private val DELTA_SEQUENCES = arrayOf(
    DeltaSequence("30 fps", floatArrayOf(1f / 30f)),
    DeltaSequence("60 fps", floatArrayOf(1f / 60f)),
    DeltaSequence("90 fps", floatArrayOf(1f / 90f)),
    DeltaSequence("mixed", floatArrayOf(1f / 60f, 1f / 30f, 1f / 90f, 1f / 45f, 1f / 60f))
)

class BikerKibboTest : DescribeSpec({

    lateinit var rig: MetRig
    var time = 0f
    var frame = 0

    beforeEach {
        rig = MetRig(cameraTiles = 400f)
        time = 0f
        frame = 0
    }

    afterEach { rig.dispose() }

    fun biker(bottomCenterX: Float, bottomY: Float): BikerKibbo {
        val biker = MegaEntityFactory.fetch(BikerKibbo::class)!!
        biker.spawn(
            props(
                ConstKeys.ID pairTo 1,
                ConstKeys.BOUNDS pairTo GameRectangle(
                    (bottomCenterX - 1f) * MET_PPM, bottomY * MET_PPM, 2f * MET_PPM, 1.5f * MET_PPM
                ),
                ConstKeys.CULL_OUT_OF_BOUNDS pairTo false,
                ConstKeys.CULL_EVENTS pairTo false
            )
        ) shouldBe true
        rig.engine.update(0f)
        return biker
    }

    fun step(sequence: DeltaSequence) {
        val delta = sequence.deltas[frame % sequence.deltas.size]
        rig.engine.update(delta)
        time += delta
        frame++
    }

    fun stepUntil(sequence: DeltaSequence, maxSeconds: Float, done: () -> Boolean): Boolean {
        val end = time + maxSeconds
        while (time < end) {
            if (done()) return true
            step(sequence)
        }
        return done()
    }

    fun centerX(biker: BikerKibbo) = biker.body.getCenter().x / MET_PPM

    fun placePlayerCenter(x: Float) = rig.placePlayer(x - rig.playerBody.getWidth() / 2f / MET_PPM, 0f)

    fun playerCenterX() = rig.playerBody.getCenter().x / MET_PPM

    fun gravel() = rig.liveOf<BikerGravel>(BikerGravel.TAG)

    fun activeDamagers(biker: BikerKibbo): Array<IFixture> {
        val all = biker.body.getFixtures(Array(), FixtureType.DAMAGER)
        val active = Array<IFixture>()
        for (index in 0 until all.size) if (all[index].isActive()) active.add(all[index])
        return active
    }

    fun longFloor() = rig.block(-100f, -1f, 300f, 1f)

    fun bottomY(biker: BikerKibbo) = biker.body.getY() / MET_PPM

    fun onGround(biker: BikerKibbo) = biker.body.isSensing(BodySense.FEET_ON_GROUND)

    fun placePlayerAt(x: Float, y: Float) = rig.placePlayer(x - rig.playerBody.getWidth() / 2f / MET_PPM, y)

    fun introRoom2() {
        rig.block(43f, 0f, 8f, 7f)
        rig.block(51f, 0f, 1f, 14f)
        rig.block(34f, 0f, 9f, 5f)
        rig.block(18f, 0f, 11f, 4f)
        rig.death(29f, -3f, 5f, 1f)
        MegaEntityFactory.fetch(PunkCityLampPost::class)!!.spawn(
            props(ConstKeys.BOUNDS pairTo GameRectangle(38f * MET_PPM, 5f * MET_PPM, 2f * MET_PPM, MET_PPM))
        ) shouldBe true
    }

    fun stepUntilOnLamp(sequence: DeltaSequence, biker: BikerKibbo) = withClue("lands on the lamp post") {
        stepUntil(sequence, 3f) { onGround(biker) && bottomY(biker) > LAMP_TOP - 0.1f } shouldBe true
    }

    describe("BikerKibbo") {
        for (sequence in DELTA_SEQUENCES) {
            it("revs in place, charges faster than it rides, then rides: ${sequence.name}") {
                longFloor()
                placePlayerCenter(60f)
                val biker = biker(0f, 0f)
                biker.facing shouldBe Facing.RIGHT
                biker.state shouldBe BikerKibboState.REV
                val startX = centerX(biker)
                stepUntil(sequence, 1f) { biker.state != BikerKibboState.REV }
                withClue("rev time") { time shouldBe (REV_SECONDS plusOrMinus 0.04f) }
                withClue("no x motion in rev") { centerX(biker) shouldBe (startX plusOrMinus 0.001f) }
                biker.state shouldBe BikerKibboState.CHARGE
                val chargeStartX = centerX(biker)
                step(sequence)
                withClue("charge speed") { biker.body.physics.velocity.x shouldBe (CHARGE_SPEED plusOrMinus 0.01f) }
                (CHARGE_SPEED > RIDE_SPEED) shouldBe true
                stepUntil(sequence, 1f) { biker.state != BikerKibboState.CHARGE }
                biker.state shouldBe BikerKibboState.RIDE
                val charged = centerX(biker) - chargeStartX
                withClue("charge distance $charged") {
                    charged shouldBeGreaterThan CHARGE_TILES - 0.001f
                    charged shouldBeLessThan CHARGE_TILES + 12f / 30f + 0.001f
                }
                withClue("ride speed") { biker.body.physics.velocity.x shouldBe (RIDE_SPEED plusOrMinus 0.01f) }
                step(sequence)
                step(sequence)
                withClue("ride speed stays at the cap") {
                    biker.body.physics.velocity.x shouldBeLessThan RIDE_SPEED + 0.01f
                }
            }

            it("skids at a wall, flips facing only after the turn, then revs: ${sequence.name}") {
                longFloor()
                rig.block(12f, 0f, 1f, 6f)
                placePlayerCenter(60f)
                val biker = biker(0f, 0f)
                stepUntil(sequence, 4f) { biker.state == BikerKibboState.SKID_TURN } shouldBe true
                val turnStart = time
                var lastSpeed = abs(biker.body.physics.velocity.x)
                while (biker.state == BikerKibboState.SKID_TURN) {
                    withClue("facing during the turn at ${time - turnStart} s") { biker.facing shouldBe Facing.RIGHT }
                    val speed = abs(biker.body.physics.velocity.x)
                    withClue("speed brakes") { speed shouldBeLessThan lastSpeed + 0.001f }
                    lastSpeed = speed
                    step(sequence)
                    (time - turnStart < 1f) shouldBe true
                }
                withClue("turn time") { (time - turnStart) shouldBe (TURN_SECONDS plusOrMinus 0.04f) }
                biker.state shouldBe BikerKibboState.REV
                biker.facing shouldBe Facing.LEFT
                biker.body.physics.velocity.x shouldBe 0f
            }

            it("turns when the player is more than 3 tiles behind, and throws 3 gravel ahead: ${sequence.name}") {
                longFloor()
                placePlayerCenter(60f)
                val biker = biker(0f, 0f)
                stepUntil(sequence, 3f) { biker.state == BikerKibboState.RIDE } shouldBe true
                placePlayerCenter(centerX(biker) - 3.5f)
                stepUntil(sequence, 0.2f) { biker.state == BikerKibboState.SKID_TURN } shouldBe true
                biker.facing shouldBe Facing.RIGHT
                step(sequence)
                val pieces = gravel()
                pieces.size shouldBe 3
                for (piece in pieces) withClue("gravel flies ahead (right) and up") {
                    piece.body.physics.velocity.x shouldBeGreaterThan 0f
                    piece.body.getCenter().x shouldBeGreaterThan biker.body.getCenter().x
                }
                stepUntil(sequence, 1f) { biker.state == BikerKibboState.REV } shouldBe true
                biker.facing shouldBe Facing.LEFT
            }

            it("drops from the lamp post to the floor and faces a player under the lamp: ${sequence.name}") {
                introRoom2()
                placePlayerAt(38.5f, 5f)
                val biker = biker(47f, 7f)
                biker.facing shouldBe Facing.LEFT
                stepUntilOnLamp(sequence, biker)
                var rose = false
                withClue("lands on the floor") {
                    stepUntil(sequence, 2f) {
                        if (!onGround(biker) && biker.body.physics.velocity.y > 0f) rose = true
                        onGround(biker) && bottomY(biker) < 5.1f
                    } shouldBe true
                }
                withClue("no jump after the lamp post") { rose shouldBe false }
                withClue("lands on the floor block") { centerX(biker) shouldBeGreaterThan 34f }
                stepUntil(sequence, 1.5f) { biker.state == BikerKibboState.REV } shouldBe true
                withClue("faces the player") { biker.facing shouldBe Facing.RIGHT }
                val end = time + 3f
                while (time < end) {
                    step(sequence)
                    withClue("at $time s") { bottomY(biker) shouldBeGreaterThan 4.95f }
                }
            }

            it("jumps from the platform to the lamp post for a player near the platform foot: ${sequence.name}") {
                introRoom2()
                placePlayerAt(41f, 5f)
                val biker = biker(47f, 7f)
                biker.facing shouldBe Facing.LEFT
                stepUntil(sequence, 0.3f) { onGround(biker) } shouldBe true
                var maxY = bottomY(biker)
                var leftGround = false
                stepUntil(sequence, 3f) {
                    if (bottomY(biker) > maxY) maxY = bottomY(biker)
                    if (!onGround(biker)) leftGround = true
                    leftGround && onGround(biker)
                } shouldBe true
                withClue("jumped off the platform") { maxY shouldBeGreaterThan 7.5f }
                withClue("landed on the lamp post") { bottomY(biker) shouldBe (LAMP_TOP plusOrMinus 0.1f) }
            }

            it("turns and jumps back at the ledge for a player far behind: ${sequence.name}") {
                introRoom2()
                placePlayerAt(38.5f, 5f)
                val biker = biker(44.5f, 7f)
                biker.facing shouldBe Facing.LEFT
                stepUntil(sequence, 0.3f) { onGround(biker) } shouldBe true
                placePlayerAt(50f, 7f)
                var minY = bottomY(biker)
                var leftGround = false
                withClue("lands again") {
                    stepUntil(sequence, 3f) {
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
                placePlayerAt(20f, 4f)
                val biker = biker(47f, 7f)
                stepUntilOnLamp(sequence, biker)
                var rose = false
                var minY = bottomY(biker)
                withClue("lands on the floor") {
                    stepUntil(sequence, 2f) {
                        if (bottomY(biker) < minY) minY = bottomY(biker)
                        if (!onGround(biker) && biker.body.physics.velocity.y > 0f) rose = true
                        onGround(biker) && bottomY(biker) < 5.1f
                    } shouldBe true
                }
                withClue("no jump after the lamp post") { rose shouldBe false }
                withClue("on the floor block") {
                    centerX(biker) shouldBeGreaterThan 34f
                    centerX(biker) shouldBeLessThan 43f
                    minY shouldBeGreaterThan 4.95f
                }
            }

            it("does not jump at a seam between two blocks of the same height: ${sequence.name}") {
                rig.block(-10f, -1f, 20f, 1f)
                rig.block(10f, -1f, 30f, 1f)
                placePlayerCenter(60f)
                val biker = biker(0f, 0f)
                stepUntil(sequence, 4f) {
                    withClue("at $time s, x ${centerX(biker)}") {
                        bottomY(biker) shouldBeLessThan 0.1f
                        biker.body.physics.velocity.y shouldBeLessThan 0.01f
                    }
                    centerX(biker) > 15f
                } shouldBe true
            }

            it("jumps forward at a ledge for a player more than 3 tiles ahead: ${sequence.name}") {
                rig.block(-10f, -1f, 20f, 1f)
                rig.block(14f, -1f, 30f, 1f)
                rig.death(10f, -6f, 4f, 1f)
                placePlayerCenter(30f)
                val biker = biker(0f, 0f)
                stepUntil(sequence, 3f) { biker.state == BikerKibboState.RIDE && onGround(biker) } shouldBe true
                var maxY = 0f
                var leftGround = false
                withClue("lands again") {
                    stepUntil(sequence, 4f) {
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
                rig.block(-10f, -1f, 20f, 1f)
                rig.death(10f, -9f, 10f, 1f)
                placePlayerCenter(11.5f)
                val biker = biker(0f, 0f)
                var turned = false
                val end = time + 4f
                while (time < end) {
                    step(sequence)
                    if (biker.facing == Facing.LEFT) turned = true
                    withClue("at $time s") { bottomY(biker) shouldBeGreaterThan -0.5f }
                }
                withClue("turned back at the ledge") { turned shouldBe true }
            }
        }

        it("does not turn for a player who stays 2 tiles behind") {
            longFloor()
            placePlayerCenter(60f)
            val biker = biker(0f, 0f)
            val sequence = DELTA_SEQUENCES[1]
            stepUntil(sequence, 3f) { biker.state == BikerKibboState.RIDE } shouldBe true
            val end = time + 1.5f
            while (time < end) {
                placePlayerCenter(centerX(biker) - 2f)
                step(sequence)
                withClue("at $time s") { biker.state shouldBe BikerKibboState.RIDE }
            }
        }

        it("passes a standing player before each turn") {
            longFloor()
            placePlayerCenter(20f)
            val biker = biker(0f, 0f)
            val sequence = DELTA_SEQUENCES[1]
            var turns = 0
            var lastSide = 0f
            var passedSinceTurn = true
            var lastState = biker.state
            while (time < 10f) {
                step(sequence)
                val side = Math.signum(playerCenterX() - centerX(biker))
                if (lastSide != 0f && side != lastSide) passedSinceTurn = true
                lastSide = side
                if (biker.state == BikerKibboState.SKID_TURN && lastState != BikerKibboState.SKID_TURN) {
                    turns++
                    withClue("turn $turns at $time s: passed the player since the last turn") {
                        passedSinceTurn shouldBe true
                    }
                    withClue("turn $turns at $time s: the player is more than 3 tiles behind") {
                        ((centerX(biker) - playerCenterX()) * biker.facing.value) shouldBeGreaterThan 3f
                    }
                    passedSinceTurn = false
                }
                lastState = biker.state
            }
            turns shouldBeGreaterThanOrEqual 2
        }

        it("does not turn again for a player who got behind it without being passed") {
            longFloor()
            placePlayerCenter(60f)
            val biker = biker(0f, 0f)
            val sequence = DELTA_SEQUENCES[1]
            stepUntil(sequence, 3f) { biker.state == BikerKibboState.RIDE } shouldBe true
            placePlayerCenter(centerX(biker) - 4f)
            stepUntil(sequence, 1f) { biker.state == BikerKibboState.REV } shouldBe true
            biker.facing shouldBe Facing.LEFT
            placePlayerCenter(centerX(biker) + 4f)
            val end = time + 3f
            while (time < end) {
                step(sequence)
                withClue("at $time s") { (biker.state != BikerKibboState.SKID_TURN) shouldBe true }
            }
            biker.facing shouldBe Facing.LEFT
        }

        it("has an active flame damager behind it only while it revs") {
            longFloor()
            rig.block(12f, 0f, 1f, 6f)
            placePlayerCenter(60f)
            val biker = biker(0f, 0f)
            val sequence = DELTA_SEQUENCES[1]
            val seen = HashSet<BikerKibboState>()
            while (time < 4f) {
                val stepState = biker.state
                val stepFacing = biker.facing
                step(sequence)
                val damagers = activeDamagers(biker)
                seen.add(stepState)
                withClue("$stepState at $time s") {
                    when (stepState) {
                        BikerKibboState.REV -> {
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
            seen shouldBe BikerKibboState.entries.toSet()
        }
    }

    describe("BikerGravel") {
        it("lets a charged shot pass through, and dies on the floor") {
            longFloor()
            placePlayerCenter(60f)
            val piece = MegaEntityFactory.fetch(BikerGravel::class)!!
            piece.spawn(
                props(
                    ConstKeys.POSITION pairTo Vector2(5f * MET_PPM, 3f * MET_PPM),
                    ConstKeys.IMPULSE pairTo Vector2(0f, 3.75f * MET_PPM),
                    ConstKeys.CULL_OUT_OF_BOUNDS pairTo false,
                    ConstKeys.CULL_EVENTS pairTo false
                )
            ) shouldBe true
            val shot = rig.chargedShot(full = true, x = 3.5f, y = 3f, direction = 1f)
            var overlapped = false
            val sequence = DELTA_SEQUENCES[1]
            while (shot.body.getCenter().x < 7f * MET_PPM && time < 1f) {
                step(sequence)
                if (shot.body.getBounds(GameRectangle()).overlaps(piece.body.getBounds(GameRectangle()))) overlapped = true
                withClue("gravel alive at $time s") { piece.existenceState.liveNow shouldBe true }
            }
            overlapped shouldBe true
            withClue("the shot keeps going right") { shot.body.physics.velocity.x shouldBeGreaterThan 0f }
            shot.existenceState.liveNow shouldBe true
            stepUntil(sequence, 2f) { !piece.existenceState.liveNow } shouldBe true
            withClue("the gravel died on the floor") { piece.body.getY() shouldBeLessThan 0.5f * MET_PPM }
        }
    }
})
