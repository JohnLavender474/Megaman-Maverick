package com.megaman.maverick.game.entities.enemies

import com.maverick.game.engine.entities.body
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.isSensing
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.floats.shouldBeBetween
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs

private const val SHAFT_WIDTH = 5f
private const val HOLD_BEFORE_CLIMB = 0.3f
private const val JUMP_CHECK = 0.1f
private const val TICKS_TOLERANCE = 2.5f * MET_DELTA
private const val HIGH_FEET_Y = 8f

private class HoldCase(
    val name: String,
    val holdLeft: Float,
    val before: () -> Unit
)

class MetPlayerOnWallTest : DescribeSpec({

    lateinit var rig: MetRig
    lateinit var player: MetWallPlayer

    beforeEach {
        rig = MetRig(cameraTiles = 400f)
        rig.block(
            x = -1f,
            y = -1f,
            width = SHAFT_WIDTH + 2f,
            height = 1f
        )
        listOf(-1f, SHAFT_WIDTH).forEach { x ->
            rig.block(
                x = x,
                y = 0f,
                width = 1f,
                height = 30f
            )
        }
        player = MetWallPlayer(rig)
        player.moveTo(
            centerX = SHAFT_WIDTH - player.width / 2f,
            feetY = HIGH_FEET_Y
        )
    }

    afterEach { rig.dispose() }

    fun metInShaft(vararg extra: Pair<String, Any>) = rig.met(
        x = SHAFT_WIDTH / 2f,
        y = 0f,
        *extra
    )

    fun stillHelmetlessMet() = metInShaft(
        Met.HELMET to false,
        ConstKeys.SPEED to 0f
    )

    fun secondsUntilJump(met: Met): Float {
        val start = rig.time
        rig.ticksUntil(0.1f) { met.body.isSensing(BodySense.FEET_ON_GROUND) } shouldBe true
        withClue({ "key ${met.key()} at ${met.tiles()}" }) {
            rig.ticksUntil(1.5f) { !met.body.isSensing(BodySense.FEET_ON_GROUND) } shouldBe true
        }
        return rig.time - start
    }

    fun clingsUntil(met: Met, maxSeconds: Float, done: () -> Boolean): Int {
        var clings = 0
        var clungBefore = false
        rig.ticksUntil(maxSeconds) {
            val clingsNow = met.key().endsWith("WallCling")
            if (clingsNow && !clungBefore) clings++
            clungBefore = clingsNow
            done()
        } shouldBe true
        return clings
    }

    describe("a Met below a player who holds a wall out of reach of a direct jump") {
        listOf(true, false).forEach { helmet ->
            it("climbs by wall kicks to the player and touches it (helmet=$helmet)") {
                val met = metInShaft(Met.HELMET to helmet)
                player.place = PlayerPlace.WALL
                clingsUntil(
                    met = met,
                    maxSeconds = 8f
                ) { player.touches(met) } shouldBeGreaterThan 0
            }
        }

        listOf(
            Met.RUN_ONLY to true,
            Met.RUNNING_ALLOWED to false
        ).forEach { behavior ->
            it("never jumps with ${behavior.first}=${behavior.second}") {
                val met = metInShaft(behavior)
                player.place = PlayerPlace.WALL
                rig.ticks(0.1f)
                rig.ticksUntil(8f) { !met.body.isSensing(BodySense.FEET_ON_GROUND) } shouldBe false
            }
        }
    }

    describe("the time that the player must hold a wall before the climb") {
        fun hold(place: PlayerPlace, seconds: Float) {
            player.place = place
            rig.ticks(seconds)
        }

        listOf(
            HoldCase(
                name = "is 0.3 s",
                holdLeft = HOLD_BEFORE_CLIMB
            ) {},
            HoldCase(
                name = "adds up over a hop of less than 1 s",
                holdLeft = 0.1f
            ) {
                hold(
                    place = PlayerPlace.WALL,
                    seconds = 0.2f
                )
                hold(
                    place = PlayerPlace.AIR,
                    seconds = 0.9f
                )
            },
            HoldCase(
                name = "starts again after more than 1 s off the wall",
                holdLeft = HOLD_BEFORE_CLIMB
            ) {
                hold(
                    place = PlayerPlace.WALL,
                    seconds = 0.2f
                )
                hold(
                    place = PlayerPlace.AIR,
                    seconds = 1.05f
                )
            },
            HoldCase(
                name = "starts again on the ground",
                holdLeft = HOLD_BEFORE_CLIMB
            ) {
                hold(
                    place = PlayerPlace.WALL,
                    seconds = 0.2f
                )
                hold(
                    place = PlayerPlace.GROUND,
                    seconds = 0.05f
                )
            },
            HoldCase(
                name = "starts again on a ladder",
                holdLeft = HOLD_BEFORE_CLIMB
            ) {
                hold(
                    place = PlayerPlace.WALL,
                    seconds = 0.2f
                )
                hold(
                    place = PlayerPlace.LADDER,
                    seconds = 0.05f
                )
            },
            HoldCase(
                name = "starts again for another target player",
                holdLeft = HOLD_BEFORE_CLIMB
            ) {
                hold(
                    place = PlayerPlace.WALL,
                    seconds = 0.2f
                )
                player.replaceWithOtherPlayer()
            }
        ).forEach { case ->
            it(case.name) {
                val met = stillHelmetlessMet()
                rig.ticks(0.2f)
                case.before()
                withClue("no jump yet") { met.body.isSensing(BodySense.FEET_ON_GROUND) shouldBe true }
                player.place = PlayerPlace.WALL
                secondsUntilJump(met).shouldBeBetween(
                    a = case.holdLeft - TICKS_TOLERANCE,
                    b = case.holdLeft + JUMP_CHECK + TICKS_TOLERANCE,
                    tolerance = 0f
                )
            }
        }

        it("starts again when the pool gives the Met out again") {
            val first = stillHelmetlessMet()
            player.place = PlayerPlace.WALL
            rig.ticks(0.3f)
            first.destroy()
            rig.tick()

            val second = stillHelmetlessMet()
            second shouldBeSameInstanceAs first
            secondsUntilJump(second) shouldBeGreaterThan HOLD_BEFORE_CLIMB
        }
    }

    describe("a chain of kicks to a player on a wall") {
        fun metAtFirstCling(): Met {
            val met = stillHelmetlessMet()
            player.place = PlayerPlace.WALL
            rig.ticksUntil(3f) { met.key() == "NoHelmetWallCling" } shouldBe true
            return met
        }

        fun keysUntilGround(met: Met): List<String> {
            val keys = ArrayList<String>()
            withClue({ "keys ${keys.distinct()} at ${met.tiles()}" }) {
                rig.ticksUntil(6f) {
                    keys.add(met.key())
                    met.body.isSensing(BodySense.FEET_ON_GROUND)
                } shouldBe true
            }
            return keys
        }

        it("aims at the present place of the player at each cling") {
            val met = metAtFirstCling()
            player.moveTo(
                centerX = player.width / 2f,
                feetY = 18f
            )
            clingsUntil(
                met = met,
                maxSeconds = 6f
            ) { player.touches(met) || met.body.isSensing(BodySense.FEET_ON_GROUND) } shouldBeGreaterThan 1
            player.touches(met) shouldBe true
        }

        it("ends at the touch: the Met falls to the floor with no more cling") {
            val met = metAtFirstCling()
            rig.ticksUntil(3f) { player.touches(met) } shouldBe true
            keysUntilGround(met) shouldNotContain "NoHelmetWallCling"
        }

        it("ends at a touch during a cling: the Met still kicks, and then falls to the floor") {
            val met = metAtFirstCling()
            val wallX = player.centerX
            player.moveTo(
                centerX = met.tiles().x,
                feetY = met.tiles().y
            )
            rig.tick()
            met.key() shouldBe "NoHelmetWallCling"
            player.moveTo(
                centerX = wallX,
                feetY = 18f
            )
            rig.ticksUntil(1f) { met.key() == "NoHelmetJump" } shouldBe true
            keysUntilGround(met) shouldNotContain "NoHelmetWallCling"
        }

        it("ends when the player leaves the wall: the Met falls to the floor after its present kick") {
            val met = metAtFirstCling()
            player.moveTo(
                centerX = player.centerX,
                feetY = 18f
            )
            rig.ticksUntil(1f) { met.key() == "NoHelmetJump" } shouldBe true
            player.place = PlayerPlace.GROUND
            keysUntilGround(met) shouldNotContain "NoHelmetWallCling"
        }
    }
})
