package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.camera.CameraRotation
import com.maverick.game.engine.common.GameLogLevel
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.LogReceiver
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.entities.body
import com.megaman.maverick.game.entities.sensors.Death
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.ints.shouldBeLessThan
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldStartWith

private const val VIEW_WIDTH = 16
private const val VIEW_HEIGHT = 14
private const val EYE_OPEN = 1.4f
private const val EYE_BLINK = 0.15f

private val EMPTY_ROW = ".".repeat(VIEW_WIDTH)

/** A 16x14 view: the rows given are the bottom rows, and empty rows fill the top. */
private fun view(vararg bottomRows: String) = List(VIEW_HEIGHT - bottomRows.size) { EMPTY_ROW } + bottomRows

private val SHUTTLE = view(
    "......1.........",
    "......##........",
    "......##........",
    "................",
    "................",
    "......R.........",
    "################"
)

private val SHUTTLE_FROM_LEFT = view(
    "......1.........",
    "......##........",
    "......##........",
    "................",
    "................",
    "..R.............",
    "################"
)

private val WALL_BEFORE_LEDGE = view(
    "........#.......",
    "........#.......",
    "........#.......",
    "........#.......",
    "........#.......",
    "........#.......",
    "........#.......",
    "........#.1.....",
    "........#####...",
    "........#.......",
    "........#.......",
    "........#.......",
    "..R.....#.......",
    "################"
)

/** The roller presses an AbstractBlock under UP/UP and never moves: its rollouts come only from key changes and the refresh. */
private val PRESSED = view(
    "................",
    ".####...........",
    "................",
    "................",
    "................",
    "..Ra............",
    "################"
)

private const val PRESSED_ABOVE_X = 2.05f
private const val PRESSED_ABOVE_Y = 6f
private const val PRESSED_BESIDE_X = 2.5f
private const val PRESSED_BESIDE_Y = 2.04f

private val DEATH_PIT_RIGHT = view(
    "..R.........1...",
    "######XXXX######"
)

private val DEATH_PIT_LEFT = view(
    "..1.........R...",
    "######XXXX######"
)

private val LEDGE_ON_WALL = view(
    "..............1#",
    "...........#####",
    "...............#",
    "...............#",
    "...............#",
    ".............R.#",
    "################"
)

private val WIDE_PLATFORM = view(
    "....1...........",
    "....########....",
    "................",
    "................",
    "................",
    "....R...........",
    "################"
)

private val DOWN_BELOW = view(
    "#.........R.....",
    "#############...",
    "#############...",
    "................",
    "................",
    "..1.............",
    "#############XXX"
)

private val DOWN_FORWARD_RIGHT = view(
    "....R...........",
    "#######.........",
    "#######.........",
    "................",
    "............1...",
    "............##..",
    "#######XXXXX##XX"
)

private val DOWN_FORWARD_LEFT = DOWN_FORWARD_RIGHT.map { it.reversed() }

/** The player stands on the floating block, centered 0.2 tile right of its own cell, so the spot is at x 3.2. */
private val NODE_ENTRY = view(
    "..1.............",
    "..##............",
    "..##............",
    "................",
    "................",
    "................",
    "################"
)

private class StareScene(val rig: MetRig, rows: List<String>) {

    val scene = TurnedScene(
        rig = rig,
        direction = Direction.UP
    )
    val map = RollerMap(
        scene = scene,
        rows = rows
    )

    init {
        rig.camera.viewportWidth = VIEW_WIDTH * MET_PPM
        rig.camera.viewportHeight = VIEW_HEIGHT * MET_PPM
        rig.lookAt(
            x = VIEW_WIDTH / 2f,
            y = VIEW_HEIGHT / 2f
        )
        if (rows.any { '1' in it }) {
            val (x, y) = map.find('1')
            rig.standPlayer(
                x = x.toFloat(),
                y = y.toFloat()
            )
        } else rig.placePlayer(
            x = -40f,
            y = -40f
        )
    }

    fun roller(): SuctionRoller {
        val (x, y) = map.find('R')
        return scene.roller(
            localCenterX = x + 0.5f,
            localCenterY = y + 0.5f
        )
    }

    /** Destroys [roller] and spawns the same instance again at the 'R' cell, as the entity pool does. */
    fun respawn(roller: SuctionRoller) {
        roller.destroy() shouldBe true
        rig.engine.update(0f)
        val (x, y) = map.find('R')
        scene.spawnRoller(
            roller = roller,
            localCenterX = x + 0.5f,
            localCenterY = y + 0.5f
        )
    }
}

/** The fields of one life of a roller that a respawn must clear, read by reflection, plus the key it asks for. */
private fun SuctionRoller.lifeFields(): Map<String, Any?> {
    val fields = linkedMapOf<String, Any?>()
    for (name in listOf("state", "animKey", "stareLook", "stareEyeClock", "stareLeash", "stareSettled", "plantKey")) {
        val field = SuctionRoller::class.java.getDeclaredField(name)
        field.isAccessible = true
        fields[name] = field.get(this)?.toString()
    }
    fields["key"] = key()
    return fields
}

private fun MetRig.step(roller: SuctionRoller) {
    tick()
    roller.animate()
}

private fun MetRig.stepUntil(roller: SuctionRoller, maxSeconds: Float, done: () -> Boolean): Boolean {
    val end = time + maxSeconds
    while (time < end) {
        if (done()) return true
        step(roller)
    }
    return done()
}

private fun MetRig.steps(roller: SuctionRoller, seconds: Float) {
    val end = time + seconds
    while (time < end) step(roller)
}

private fun MetRig.settle(roller: SuctionRoller, maxSeconds: Float = 4f) =
    stepUntil(
        roller = roller,
        maxSeconds = maxSeconds
    ) { roller.settledInStare() }

private class DriftLog : LogReceiver {

    val messages = Array<String>()

    override fun receive(
        fullMessage: String,
        time: String,
        level: GameLogLevel,
        tag: String,
        message: String,
        throwable: Throwable?
    ) {
        if (tag == SuctionRoller.TAG && message.startsWith("rollout drift")) messages.add(message)
    }
}

class SuctionRollerStareTest : DescribeSpec({

    lateinit var rig: MetRig

    beforeEach { rig = MetRig() }

    afterEach { rig.dispose() }

    fun stare(rows: List<String>) = StareScene(
        rig = rig,
        rows = rows
    )

    fun pressed(): SuctionRoller {
        val stareScene = stare(PRESSED)
        rig.standPlayer(
            x = PRESSED_ABOVE_X,
            y = PRESSED_ABOVE_Y
        )
        return stareScene.roller()
    }

    describe("entry") {
        it("needs two unreachable rollouts 0.3 s apart: the first fresh frame, then the 0.5 s refresh") {
            val roller = pressed()
            val start = rig.time
            rig.settle(roller).shouldBeTrue()
            (rig.time - start) shouldBe (0.5f + MET_DELTA plusOrMinus 2f * MET_DELTA)
            roller.tiles().x shouldBe (2.5f plusOrMinus 0.01f)
        }

        it("a reachable rollout in between clears the first unreachable one") {
            val roller = pressed()
            rig.steps(
                roller = roller,
                seconds = 0.1f
            )
            rig.standPlayer(
                x = PRESSED_BESIDE_X,
                y = PRESSED_BESIDE_Y
            )
            rig.steps(
                roller = roller,
                seconds = 0.3f
            )
            roller.settledInStare().shouldBeFalse()
            rig.standPlayer(
                x = PRESSED_ABOVE_X,
                y = PRESSED_ABOVE_Y
            )
            val back = rig.time
            rig.settle(roller).shouldBeTrue()
            (rig.time - back) shouldBe (0.5f plusOrMinus 2f * MET_DELTA)
        }

        it("stares under the player's grounded center") {
            val roller = stare(SHUTTLE_FROM_LEFT).roller()
            rig.settle(roller).shouldBeTrue()
            withClue("stops within 0.1 tile of the spot") { roller.tiles().x shouldBe (6.5f plusOrMinus 0.12f) }
            val center = roller.tiles()
            rig.steps(
                roller = roller,
                seconds = 2f
            )
            roller.settledInStare().shouldBeTrue()
            roller.tiles().dst(center) shouldBeLessThan 0.001f
            roller.direction shouldBe Direction.UP
        }

        it("the settle walk shows walk, and a settle mid-roll plants the lifted cup before the look") {
            val roller = stare(SHUTTLE_FROM_LEFT).roller()
            val keys = ArrayList<String>()
            rig.stepUntil(
                roller = roller,
                maxSeconds = 4f
            ) {
                keys.add(roller.key())
                roller.key().startsWith("stare_")
            }.shouldBeTrue()
            val stillKeys = keys.filter { STILL_KEYS.contains(it) }
            withClue("only walk before the first still key") {
                keys.takeWhile { !STILL_KEYS.contains(it) }.all { it == "walk" }.shouldBeTrue()
            }
            val plants = stillKeys.takeWhile { it.startsWith("plant_") }
            withClue("at most one plant before the look") { plants.distinct().size shouldBeLessThan 2 }
        }
    }

    describe("the stare walk") {
        it("stops at a wall and never climbs it") {
            val roller = stare(WALL_BEFORE_LEDGE).roller()
            var climbed = false
            rig.stepUntil(
                roller = roller,
                maxSeconds = 5f
            ) {
                if (roller.inWallPose()) climbed = true
                roller.settledInStare()
            }.shouldBeTrue()
            climbed.shouldBeFalse()
            roller.tiles().x shouldBe (7.45f plusOrMinus 0.02f)
            roller.tiles().y shouldBe (1.5f plusOrMinus 0.02f)
            rig.steps(
                roller = roller,
                seconds = 1f
            )
            roller.inWallPose().shouldBeFalse()
            roller.tiles().y shouldBe (1.5f plusOrMinus 0.02f)
        }

        it("stops with its front at a ledge and never falls") {
            val roller = stare(DEATH_PIT_RIGHT).roller()
            rig.stepUntil(
                roller = roller,
                maxSeconds = 5f
            ) {
                roller.tiles().y shouldBe (1.5f plusOrMinus 0.02f)
                roller.settledInStare()
            }.shouldBeTrue()
            roller.tiles().x shouldBe (5.47f plusOrMinus 0.05f)
            rig.steps(
                roller = roller,
                seconds = 1f
            )
            roller.tiles().y shouldBe (1.5f plusOrMinus 0.02f)
            roller.existenceState.liveNow.shouldBeTrue()
        }

        it("on a ceiling: stops with its front at the edge, never wraps, and the watchdog never lets it go") {
            val rows = view(
                "#########.......",
                "#########.......",
                "...R............",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "................",
                "............1...",
                "################"
            )
            val roller = stare(rows).roller()
            roller.direction = Direction.DOWN
            rig.stepUntil(
                roller = roller,
                maxSeconds = 2f
            ) { roller.direction == Direction.DOWN && roller.body.stepSerial > 0 && roller.tiles().y > 11.4f }
                .shouldBeTrue()
            roller.direction = Direction.UP
            rig.step(roller)
            roller.key() shouldBe "latch"
            rig.stepUntil(
                roller = roller,
                maxSeconds = 6f
            ) {
                roller.direction shouldBe Direction.DOWN
                roller.settledInStare()
            }.shouldBeTrue()
            roller.tiles().x shouldBe (8.47f plusOrMinus 0.05f)
            roller.tiles().y shouldBe (11.5f plusOrMinus 0.02f)
            rig.steps(
                roller = roller,
                seconds = 2f
            )
            roller.direction shouldBe Direction.DOWN
            roller.settledInStare().shouldBeTrue()
        }
    }

    describe("exit") {
        it("needs a reachable rollout after an input change and at least 0.5 s in the stare") {
            val roller = pressed()
            rig.settle(roller).shouldBeTrue()
            rig.standPlayer(
                x = 0.9f,
                y = 1f
            )
            val stared = rig.secondsWhile(roller) { roller.settledInStare() }
            withClue("the player stays within the leash, so the stare holds until 0.5 s after entry") {
                stared shouldBe (0.5f plusOrMinus 3f * MET_DELTA)
            }
            roller.key() shouldBe "walk"
            withClue("each roll lifts a cup at once") { roller.animator().currentAnimation!!.getIndex() shouldBe 2 }
            val x = roller.tiles().x
            rig.steps(
                roller = roller,
                seconds = 0.1f
            )
            roller.tiles().x shouldBeLessThan x - 0.1f
        }

        it("no exit while the player stays unreachable") {
            val roller = pressed()
            rig.settle(roller).shouldBeTrue()
            rig.steps(
                roller = roller,
                seconds = 2f
            )
            roller.settledInStare().shouldBeTrue()
        }

        it("a block that makes the player reachable is read on the refresh") {
            val stareScene = stare(DEATH_PIT_RIGHT)
            val roller = stareScene.roller()
            rig.settle(
                roller = roller,
                maxSeconds = 5f
            ).shouldBeTrue()
            rig.steps(
                roller = roller,
                seconds = 1f
            )
            rig.block(
                x = 6f,
                y = 0f,
                width = 4f,
                height = 1f
            )
            rig.liveOf<Death>(Death.TAG).forEach { it.destroy() }
            val stared = rig.secondsWhile(roller) { roller.settledInStare() }
            stared shouldBeLessThan 0.55f
            rig.steps(
                roller = roller,
                seconds = 0.3f
            )
            roller.tiles().x shouldBeGreaterThan 5.6f
        }

        it("a player who paces within the leash moves nothing; a longer move re-settles the stare, never an exit") {
            val roller = stare(WIDE_PLATFORM).roller()
            rig.settle(roller).shouldBeTrue()
            val settled = rig.time
            val spot = roller.tiles()
            spot.x shouldBe (4.5f plusOrMinus 0.12f)
            repeat(3) {
                rig.standPlayer(
                    x = 5f,
                    y = 6f
                )
                rig.steps(
                    roller = roller,
                    seconds = 0.15f
                )
                rig.standPlayer(
                    x = 4f,
                    y = 6f
                )
                rig.steps(
                    roller = roller,
                    seconds = 0.15f
                )
                roller.settledInStare().shouldBeTrue()
                roller.tiles().dst(spot) shouldBeLessThan 0.001f
            }
            rig.standPlayer(
                x = 9f,
                y = 6f
            )
            val clock = rig.time - settled
            rig.stepUntil(
                roller = roller,
                maxSeconds = 0.2f
            ) { !roller.settledInStare() }.shouldBeTrue()
            rig.settle(roller).shouldBeTrue()
            roller.tiles().x shouldBe (9.5f plusOrMinus 0.12f)
            val resettled = rig.time
            rig.stepUntil(
                roller = roller,
                maxSeconds = 2f
            ) { roller.key().startsWith("stare_blink") }.shouldBeTrue()
            withClue("the eye clock runs on through a re-settle: no new stare started") {
                (rig.time - resettled) shouldBe (EYE_OPEN - clock plusOrMinus 0.1f)
            }
        }
    }

    describe("while staring") {
        it("damage keeps the stare") {
            val roller = stare(SHUTTLE).roller()
            rig.settle(roller).shouldBeTrue()
            val center = roller.tiles()
            rig.bullet(
                x = center.x - 2f,
                y = center.y
            )
            rig.stepUntil(
                roller = roller,
                maxSeconds = 0.5f
            ) { roller.getCurrentHealth() < 30 }.shouldBeTrue()
            rig.steps(
                roller = roller,
                seconds = 1f
            )
            roller.settledInStare().shouldBeTrue()
            roller.tiles().dst(center) shouldBeLessThan 0.001f
        }

        it("a gravity change latches, then walks with the verdict reset") {
            val roller = stare(SHUTTLE).roller()
            rig.settle(roller).shouldBeTrue()
            roller.direction = Direction.LEFT
            roller.key() shouldBe "latch"
            rig.stepUntil(
                roller = roller,
                maxSeconds = 1f
            ) { roller.key() != "latch" }.shouldBeTrue()
            roller.key() shouldBe "walk"
            rig.stepUntil(
                roller = roller,
                maxSeconds = 0.29f
            ) { roller.settledInStare() }.shouldBeFalse()
        }
    }

    describe("respawn") {
        it("a pooled roller destroyed in the latch after a stare spawns again with the fields of a fresh roller") {
            val stareScene = stare(SHUTTLE)
            val roller = stareScene.roller()
            val fresh = roller.lifeFields()
            rig.settle(roller).shouldBeTrue()
            rig.stepUntil(
                roller = roller,
                maxSeconds = 1f
            ) { roller.key() == "stare_up" }.shouldBeTrue()
            rig.steps(
                roller = roller,
                seconds = 0.2f
            )
            roller.direction = Direction.LEFT
            rig.step(roller)
            val lastLife = roller.lifeFields()
            withClue("the last life ends in the latch, after a stare: $lastLife") {
                lastLife["state"] shouldBe "LATCH"
                lastLife["animKey"] shouldBe "latch"
                lastLife["stareLook"] shouldBe "0"
                lastLife["stareEyeClock"] shouldNotBe fresh["stareEyeClock"]
                lastLife["stareLeash"] shouldNotBe fresh["stareLeash"]
            }

            stareScene.respawn(roller)

            roller.lifeFields() shouldBe fresh
        }
    }

    describe("the press under a ledge, gravity UP and frame UP") {
        it("with the verdict confirmed it lets go, turns, falls and stares") {
            val roller = stare(LEDGE_ON_WALL).roller()
            rig.stepUntil(
                roller = roller,
                maxSeconds = 3f
            ) { roller.inWallPose() && roller.tiles().y > 4f }.shouldBeTrue()
            rig.stepUntil(
                roller = roller,
                maxSeconds = 1f
            ) { !roller.inWallPose() }.shouldBeTrue()
            roller.facing shouldBe Facing.LEFT
            rig.settle(roller).shouldBeTrue()
            roller.tiles().y shouldBe (1.5f plusOrMinus 0.02f)
            roller.tiles().x shouldBe (14.4f plusOrMinus 0.02f)
            roller.direction shouldBe Direction.UP
        }
    }

    describe("the eyes") {
        it("player above: the flat look and flat blink, always flipped, 1.4 s open and 0.15 s blink, looping") {
            val roller = stare(SHUTTLE).roller()
            rig.settle(roller).shouldBeTrue()
            val settled = rig.time
            rig.stepUntil(
                roller = roller,
                maxSeconds = 1f
            ) { roller.key().startsWith("stare_") }.shouldBeTrue()
            roller.key() shouldBe "stare_up"
            roller.sprite().isFlipX.shouldBeTrue()
            rig.stepUntil(
                roller = roller,
                maxSeconds = 2f
            ) { roller.key() == "stare_blink_flat" }.shouldBeTrue()
            (rig.time - settled) shouldBe (EYE_OPEN plusOrMinus 2f * MET_DELTA)
            roller.sprite().isFlipX.shouldBeTrue()
            val blinkStart = rig.time
            rig.stepUntil(
                roller = roller,
                maxSeconds = 1f
            ) { roller.key() != "stare_blink_flat" }.shouldBeTrue()
            (rig.time - blinkStart) shouldBe (EYE_BLINK plusOrMinus 2f * MET_DELTA)
            roller.key() shouldBe "stare_up"
            rig.stepUntil(
                roller = roller,
                maxSeconds = 2f
            ) { roller.key() == "stare_blink_flat" }.shouldBeTrue()
            (rig.time - blinkStart) shouldBe (EYE_OPEN + EYE_BLINK plusOrMinus 2f * MET_DELTA)
        }

        it("facing right: the plain forward art, flipped") {
            val roller = stare(DEATH_PIT_RIGHT).roller()
            rig.settle(
                roller = roller,
                maxSeconds = 5f
            ).shouldBeTrue()
            rig.stepUntil(
                roller = roller,
                maxSeconds = 1f
            ) { roller.key().startsWith("stare_") }.shouldBeTrue()
            roller.facing shouldBe Facing.RIGHT
            roller.key() shouldBe "stare_forward"
            roller.sprite().isFlipX.shouldBeTrue()
            rig.stepUntil(
                roller = roller,
                maxSeconds = 2f
            ) { roller.key() == "stare_blink" }.shouldBeTrue()
            roller.sprite().isFlipX.shouldBeTrue()
        }

        it("facing left: the left-looking forward art, unflipped") {
            val roller = stare(DEATH_PIT_LEFT).roller()
            rig.settle(
                roller = roller,
                maxSeconds = 5f
            ).shouldBeTrue()
            rig.stepUntil(
                roller = roller,
                maxSeconds = 1f
            ) { roller.key().startsWith("stare_") }.shouldBeTrue()
            roller.facing shouldBe Facing.LEFT
            roller.key() shouldBe "stare_forward_left"
            roller.sprite().isFlipX.shouldBeFalse()
            rig.stepUntil(
                roller = roller,
                maxSeconds = 2f
            ) { roller.key() == "stare_blink_left" }.shouldBeTrue()
            roller.sprite().isFlipX.shouldBeFalse()
        }

        it("player up and forward: the slanted up look") {
            val roller = stare(WALL_BEFORE_LEDGE).roller()
            rig.settle(
                roller = roller,
                maxSeconds = 5f
            ).shouldBeTrue()
            rig.stepUntil(
                roller = roller,
                maxSeconds = 1f
            ) { roller.key().startsWith("stare_") }.shouldBeTrue()
            roller.key() shouldBe "stare_up_forward"
            roller.sprite().isFlipX.shouldBeTrue()
        }
    }

    describe("the eyes looking down") {
        fun lookOf(rows: List<String>): SuctionRoller {
            val roller = stare(rows).roller()
            rig.settle(
                roller = roller,
                maxSeconds = 6f
            ).shouldBeTrue()
            rig.stepUntil(
                roller = roller,
                maxSeconds = 1f
            ) { roller.key().startsWith("stare_") }.shouldBeTrue()
            return roller
        }

        it("player straight below, facing left: the flat down look and flat blink, flipped") {
            val roller = lookOf(DOWN_BELOW)
            roller.facing shouldBe Facing.LEFT
            roller.tiles().y shouldBe (6.5f plusOrMinus 0.02f)
            roller.key() shouldBe "stare_down"
            roller.sprite().isFlipX.shouldBeTrue()
            rig.stepUntil(
                roller = roller,
                maxSeconds = 2f
            ) { roller.key() == "stare_blink_flat" }.shouldBeTrue()
            roller.sprite().isFlipX.shouldBeTrue()
        }

        it("player down and forward, facing right: the plain slanted down look, flipped") {
            val roller = lookOf(DOWN_FORWARD_RIGHT)
            roller.facing shouldBe Facing.RIGHT
            roller.key() shouldBe "stare_down_forward"
            roller.sprite().isFlipX.shouldBeTrue()
        }

        it("player down and forward, facing left: the left-looking slanted down art, unflipped") {
            val roller = lookOf(DOWN_FORWARD_LEFT)
            roller.facing shouldBe Facing.LEFT
            roller.key() shouldBe "stare_down_forward_left"
            roller.sprite().isFlipX.shouldBeFalse()
            rig.stepUntil(
                roller = roller,
                maxSeconds = 2f
            ) { roller.key() == "stare_blink_left" }.shouldBeTrue()
            roller.sprite().isFlipX.shouldBeFalse()
        }
    }

    describe("the cadence") {
        it("no rollout while frozen") {
            val roller = stare(SHUTTLE).roller()
            roller.frozen = true
            rig.steps(
                roller = roller,
                seconds = 1f
            )
            roller.frozen = false
            rig.stepUntil(
                roller = roller,
                maxSeconds = 0.29f
            ) { roller.settledInStare() }.shouldBeFalse()
        }

        it("no rollout in the latch") {
            val roller = stare(SHUTTLE).roller()
            roller.direction = Direction.LEFT
            rig.step(roller)
            roller.key() shouldBe "latch"
            rig.stepUntil(
                roller = roller,
                maxSeconds = 1f
            ) { roller.key() != "latch" }.shouldBeTrue()
            rig.stepUntil(
                roller = roller,
                maxSeconds = 0.29f
            ) { roller.settledInStare() }.shouldBeFalse()
        }

        it("the confirm time counts only stepped frames: none during a camera turn") {
            rig.dispose()
            rig = MetRig(rotation = CameraRotation())
            val roller = pressed()
            rig.step(roller)
            rig.rotation!!.start(
                direction = Direction.DOWN,
                time = 1f
            )
            rig.stepUntil(
                roller = roller,
                maxSeconds = 2f
            ) { !rig.rotation!!.rotating }.shouldBeTrue()
            roller.settledInStare().shouldBeFalse()
            rig.stepUntil(
                roller = roller,
                maxSeconds = 0.28f
            ) { roller.settledInStare() }.shouldBeFalse()
        }
    }

    describe("the cadence before the 0.5 s refresh") {
        it("a real node entry runs a rollout: the confirm comes on entering the next cell") {
            val stareScene = stare(NODE_ENTRY)
            rig.standPlayer(
                x = 2.8f,
                y = 6f
            )
            val roller = stareScene.scene.roller(
                localCenterX = 2.05f,
                localCenterY = 1.5f
            )
            roller.facing shouldBe Facing.RIGHT
            rig.stepUntil(
                roller = roller,
                maxSeconds = 0.48f
            ) { roller.settledInStare() }.shouldBeTrue()
            roller.tiles().x shouldBe (3.2f plusOrMinus 0.12f)
        }

        it("a view cell origin change runs a rollout") {
            val roller = pressed()
            rig.steps(
                roller = roller,
                seconds = 0.35f
            )
            roller.settledInStare().shouldBeFalse()
            rig.lookAt(
                x = VIEW_WIDTH / 2f + 1f,
                y = VIEW_HEIGHT / 2f
            )
            rig.stepUntil(
                roller = roller,
                maxSeconds = 0.1f
            ) { roller.settledInStare() }.shouldBeTrue()
        }
    }

    describe("the drift backstop") {
        lateinit var log: DriftLog

        beforeEach {
            log = DriftLog()
            GameLogger.logReceivers.add(log)
            GameLogger.tagsToLog.add(SuctionRoller.TAG)
            GameLogger.setLogLevel(
                level = GameLogLevel.DEBUG,
                on = true
            )
        }

        afterEach {
            GameLogger.logReceivers.removeValue(log, true)
            GameLogger.tagsToLog.remove(SuctionRoller.TAG)
            GameLogger.setLogLevel(
                level = GameLogLevel.DEBUG,
                on = false
            )
        }

        it("logs a repeated node while the verdict is reachable (start cell out of view: no verdict yet)") {
            val stareScene = stare(SHUTTLE)
            rig.lookAt(
                x = 16f,
                y = 7f
            )
            val roller = stareScene.roller()
            rig.steps(
                roller = roller,
                seconds = 3f
            )
            log.messages.size shouldNotBe 0
            log.messages.first() shouldStartWith "rollout drift"
        }

        it("does not log while the rollout says unreachable") {
            val roller = stare(SHUTTLE).roller()
            rig.settle(roller).shouldBeTrue()
            log.messages.size shouldBe 0
        }

        it("does not log on a path that reaches the player") {
            val stareScene = stare(
                view(
                    "..R..........1..",
                    "################"
                )
            )
            val roller = stareScene.roller()
            rig.steps(
                roller = roller,
                seconds = 1.5f
            )
            log.messages.size shouldBe 0
        }
    }
})

private fun MetRig.secondsWhile(roller: SuctionRoller, maxSeconds: Float = 3f, condition: () -> Boolean): Float {
    val start = time
    stepUntil(
        roller = roller,
        maxSeconds = maxSeconds
    ) { !condition() }
    return time - start
}
