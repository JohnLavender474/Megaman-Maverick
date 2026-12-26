package com.megaman.maverick.game.entities.enemies

import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.entities.body
import com.megaman.maverick.game.ConstKeys
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldContainOnly
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeBetween
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import kotlin.math.abs

private const val HIGH_FEET_Y = 12f
private const val HOLD_BEFORE_WATCH = 0.3f
private const val WITHOUT_SUCCESS = 2f
private const val PAUSE = 0.3f
private const val ARRIVAL = 0.12f
private const val START_TOLERANCE = 0.05f
private const val EDGE_X = 3f
private const val SLOW_SPEED = 0.8f

private class SuccessCase(
    val name: String,
    val startsAgain: Boolean,
    val playerX: Float = 0f,
    val event: (Met) -> Unit
)

class MetWaitBelowPlayerTest : DescribeSpec({

    lateinit var rig: MetRig
    lateinit var player: MetWallPlayer

    beforeEach {
        rig = MetRig(cameraTiles = 400f)
        player = MetWallPlayer(rig)
        player.moveTo(
            centerX = 0f,
            feetY = HIGH_FEET_Y
        )
    }

    afterEach { rig.dispose() }

    fun floor(fromX: Float, toX: Float, topY: Float = 0f) {
        rig.block(
            x = fromX,
            y = topY - 1f,
            width = toX - fromX,
            height = 1f
        )
    }

    fun room() {
        floor(
            fromX = -8f,
            toX = 8f
        )
        listOf(-9f, 8f).forEach { x ->
            rig.block(
                x = x,
                y = -1f,
                width = 1f,
                height = 8f
            )
        }
    }

    fun helmetlessMet(speed: Float, x: Float = 0f) = rig.met(
        x = x,
        y = 0f,
        Met.HELMET to false,
        ConstKeys.SPEED to speed
    )

    /** The time of the first frame of a stand that lasts longer than a pause of the desperate run. */
    fun waitStart(met: Met, maxSeconds: Float): Float {
        var standsSince = Float.NaN
        withClue({ "key ${met.key()} at ${met.tiles()}" }) {
            rig.ticksUntil(maxSeconds) {
                val stands = met.key() == "NoHelmetStand"
                if (!stands) standsSince = Float.NaN else if (standsSince.isNaN()) standsSince = rig.time
                stands && rig.time - standsSince > PAUSE + 0.1f
            } shouldBe true
        }
        return standsSince
    }

    fun waitingMet(speed: Float): Met {
        val met = helmetlessMet(speed)
        player.place = PlayerPlace.WALL
        waitStart(
            met = met,
            maxSeconds = 8f
        )
        rig.ticksUntil(4f) { abs(met.tiles().x - player.centerX) <= ARRIVAL } shouldBe true
        rig.ticks(0.1f)
        met.key() shouldBe "NoHelmetStand"
        return met
    }

    fun keysFor(met: Met, seconds: Float) = rig.keysUntil(
        met = met,
        seconds = seconds
    ).toSet()

    describe("a helmetless Met below a player that it cannot reach") {
        it("runs on for 2 s, then stands still below the player") {
            room()
            val met = helmetlessMet(
                speed = 8f,
                x = -5f
            )
            player.moveTo(
                centerX = 2f,
                feetY = HIGH_FEET_Y
            )
            player.place = PlayerPlace.WALL
            val holdStart = rig.time
            val start = waitStart(
                met = met,
                maxSeconds = 8f
            )
            (start - holdStart).shouldBeBetween(
                a = HOLD_BEFORE_WATCH + WITHOUT_SUCCESS,
                b = HOLD_BEFORE_WATCH + WITHOUT_SUCCESS + 2f,
                tolerance = 0f
            )
            met.tiles().x shouldBe (2f plusOrMinus ARRIVAL)
            keysFor(
                met = met,
                seconds = 4f
            ).shouldContainOnly("NoHelmetStand")
            met.tiles().x shouldBe (2f plusOrMinus ARRIVAL)
            met.body.physics.velocity.x shouldBe 0f
        }

        it("counts the 2 s from zero when the pool gives a waiting Met out again") {
            room()
            val first = waitingMet(speed = 0f)
            first.destroy()
            rig.tick()

            val second = helmetlessMet(speed = 0f)
            second shouldBeSameInstanceAs first
            val respawn = rig.time
            waitStart(
                met = second,
                maxSeconds = 6f
            ) - respawn shouldBeGreaterThan WITHOUT_SUCCESS - START_TOLERANCE
        }
    }

    describe("the 2 s before the wait") {
        fun ledgeJumpWithNoApproach(met: Met) {
            rig.block(
                x = 1.5f,
                y = 0f,
                width = 6f,
                height = 1.5f
            )
            rig.ticksUntil(0.5f) { met.key() == "NoHelmetJump" } shouldBe true
            rig.ticksUntil(2f) {
                player.moveTo(
                    centerX = met.tiles().x,
                    feetY = met.tiles().y + 20f
                )
                met.key() != "NoHelmetJump"
            } shouldBe true
            withClue("on the ledge") { met.body.getY() / MET_PPM shouldBe (1.5f plusOrMinus 0.05f) }
        }

        listOf(
            SuccessCase(
                name = "start again when the Met touches the player",
                startsAgain = true
            ) { met ->
                player.moveTo(
                    centerX = met.tiles().x,
                    feetY = 0f
                )
                rig.tick()
                player.moveTo(
                    centerX = met.tiles().x,
                    feetY = HIGH_FEET_Y
                )
            },
            SuccessCase(
                name = "start again when the player is 0.6 tile nearer than ever before",
                startsAgain = true
            ) {
                player.moveTo(
                    centerX = 0f,
                    feetY = HIGH_FEET_Y - 0.6f
                )
            },
            SuccessCase(
                name = "run on when the player is only 0.4 tile nearer",
                startsAgain = false
            ) {
                player.moveTo(
                    centerX = 0f,
                    feetY = HIGH_FEET_Y - 0.4f
                )
            },
            SuccessCase(
                name = "run on when the player goes away and comes back to the same distance",
                startsAgain = false
            ) {
                player.moveTo(
                    centerX = 0f,
                    feetY = HIGH_FEET_Y + 3f
                )
                rig.ticks(0.2f)
                player.moveTo(
                    centerX = 0f,
                    feetY = HIGH_FEET_Y
                )
            },
            SuccessCase(
                name = "start again at the end of a jump at the player",
                startsAgain = true
            ) { met ->
                player.moveTo(
                    centerX = 0f,
                    feetY = 3.4f
                )
                rig.ticksUntil(0.5f) { met.key() == "NoHelmetJump" } shouldBe true
                player.moveTo(
                    centerX = 0f,
                    feetY = HIGH_FEET_Y
                )
                rig.ticksUntil(2f) { met.key() != "NoHelmetJump" } shouldBe true
                player.moveTo(
                    centerX = met.tiles().x,
                    feetY = HIGH_FEET_Y
                )
            },
            SuccessCase(
                name = "run on during a jump to a ledge",
                startsAgain = false,
                playerX = 3f
            ) { met -> ledgeJumpWithNoApproach(met) }
        ).forEach { case ->
            it(case.name) {
                floor(
                    fromX = -8f,
                    toX = 8f
                )
                val met = helmetlessMet(speed = 0f)
                player.moveTo(
                    centerX = case.playerX,
                    feetY = HIGH_FEET_Y
                )
                rig.ticks(0.5f)
                player.place = PlayerPlace.WALL
                rig.ticks(HOLD_BEFORE_WATCH)
                val firstCount = rig.time
                rig.ticks(1f)
                case.event(met)
                val countStart = if (case.startsAgain) rig.time else firstCount
                waitStart(
                    met = met,
                    maxSeconds = 6f
                ) - countStart shouldBe (WITHOUT_SUCCESS plusOrMinus START_TOLERANCE)
            }
        }
    }

    describe("a waiting Met") {
        it("stands on while the player slides down out of its reach, and jumps at the player as soon as it can hit") {
            floor(
                fromX = -8f,
                toX = 8f
            )
            val met = waitingMet(speed = 8f)
            val keys = HashSet<String>()
            rig.ticksUntil(4f) {
                if (met.key() == "NoHelmetJump") return@ticksUntil true
                keys.add(met.key())
                player.moveTo(
                    centerX = player.centerX,
                    feetY = player.feetY - 4f * MET_DELTA
                )
                false
            } shouldBe true
            keys.shouldContainOnly("NoHelmetStand")
            withClue("the reach of a direct jump") {
                player.feetY.shouldBeBetween(
                    a = 2.5f,
                    b = 4.5f,
                    tolerance = 0f
                )
            }
            rig.ticksUntil(1f) { player.touches(met) } shouldBe true
        }

        it("runs again after a touch") {
            floor(
                fromX = -8f,
                toX = 8f
            )
            val met = waitingMet(speed = 8f)
            player.moveTo(
                centerX = met.tiles().x,
                feetY = 0f
            )
            rig.ticks(3f * MET_DELTA)
            met.key() shouldBe "NoHelmetRun"
        }

        it("follows the player to another wall only when the player holds it, and only from more than 0.5 tile away") {
            room()
            val met = waitingMet(speed = 8f)
            val firstX = met.tiles().x
            val otherSide = met.facing.opposite()
            val otherWallX = 4f * otherSide.value
            player.moveTo(
                centerX = firstX - 0.4f * otherSide.value,
                feetY = HIGH_FEET_Y
            )
            keysFor(
                met = met,
                seconds = 0.5f
            ).shouldContainOnly("NoHelmetStand")

            player.place = PlayerPlace.AIR
            player.moveTo(
                centerX = otherWallX,
                feetY = HIGH_FEET_Y
            )
            keysFor(
                met = met,
                seconds = 0.5f
            ).shouldContainOnly("NoHelmetStand")
            met.tiles().x shouldBe firstX
            withClue("it looks at the player") { met.facing shouldBe otherSide }

            player.place = PlayerPlace.WALL
            waitStart(
                met = met,
                maxSeconds = 3f
            )
            met.tiles().x shouldBe (otherWallX plusOrMinus ARRIVAL)
        }

        listOf("a pit", "a safe drop", "a wall").forEach { end ->
            it("stops at $end between it and the player, on its present ground, and looks at the player") {
                floor(
                    fromX = -8f,
                    toX = EDGE_X
                )
                when (end) {
                    "a safe drop" -> floor(
                        fromX = EDGE_X,
                        toX = 12f,
                        topY = -2f
                    )
                    "a wall" -> rig.block(
                        x = EDGE_X,
                        y = -1f,
                        width = 1f,
                        height = 8f
                    )
                }
                val met = waitingMet(speed = SLOW_SPEED)
                player.moveTo(
                    centerX = 6f,
                    feetY = HIGH_FEET_Y
                )
                rig.ticks(6f)
                keysFor(
                    met = met,
                    seconds = 1f
                ).shouldContainOnly("NoHelmetStand")
                met.body.getY() / MET_PPM shouldBe (0f plusOrMinus 0.01f)
                (met.body.getMaxX() / MET_PPM).shouldBeBetween(
                    a = EDGE_X - 0.3f,
                    b = EDGE_X + 0.01f,
                    tolerance = 0f
                )
                met.facing shouldBe Facing.RIGHT
            }
        }

        listOf(
            PlayerPlace.GROUND to 0f,
            PlayerPlace.LADDER to 0f,
            PlayerPlace.AIR to 1f
        ).forEach { (place, delay) ->
            it("runs again $delay s after the player leaves the wall for $place") {
                room()
                val met = waitingMet(speed = 8f)
                player.place = place
                rig.ticksWhile(
                    met = met,
                    key = "NoHelmetStand",
                    maxSeconds = 3f
                ) shouldBe (delay plusOrMinus START_TOLERANCE)
                met.key() shouldBe "NoHelmetRun"
            }
        }
    }
})
