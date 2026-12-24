package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.random.GameRandom
import com.maverick.game.engine.common.random.SeededRandom
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.body
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.blocks.LadderTop
import com.megaman.maverick.game.state.Performance
import com.megaman.maverick.game.testTexture
import com.megaman.maverick.game.weather.STORM_PUSH_SPEED
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.isSensing
import com.megaman.maverick.game.world.push.PushComponent
import com.megaman.maverick.game.world.push.PushKind
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldBeIn
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldNotBeIn
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.ints.shouldBeLessThan
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlin.math.abs

private const val CLING_DURATION = 0.15f
private const val CLING_FALL_SPEED = 1.5f
private const val JUMP_CAP = 2f
private const val SHAFT_WIDTH = 3f
private val FLOOR = floatArrayOf(-20f, -1f, 60f, 1f)
private const val ON_LEDGE_X = -3.5f
private const val NEAR_ON_LEDGE_X = -2f

private class Cling(
    val startsAt: Float,
    val facing: Facing,
    var duration: Float = 0f
)

private class ClingInterruption(
    val name: String,
    val restsAtY: Float = 0f,
    val apply: (MetWallRoom, Met) -> Unit
)

private class KickRoom(
    val ahead: String,
    val solids: List<FloatArray>,
    val ledgeTop: Float,
    val metX: Float,
    val firstMove: String
)

private class AlwaysDodges(private val seeded: GameRandom = SeededRandom(1L)) : GameRandom by seeded {
    override fun nextInt(min: Int, maxInclusive: Int) = min
}

class MetWallJumpTest : DescribeSpec({

    lateinit var room: MetWallRoom

    afterEach { room.dispose() }

    fun shaftSolids(ledgeTop: Float, width: Float = SHAFT_WIDTH) = listOf(
        FLOOR,
        floatArrayOf(-20f, 0f, 20f, ledgeTop),
        floatArrayOf(width, 0f, 5f, 40f)
    )

    /** A ledge at the left whose edge is x 0, and a wall at the right that is higher than any climb. */
    fun shaft(
        ledgeTop: Float,
        width: Float = SHAFT_WIDTH,
        direction: Direction = Direction.UP,
        performance: Performance = Performance.MEDIUM
    ) {
        room = MetWallRoom(
            solids = shaftSolids(
                ledgeTop = ledgeTop,
                width = width
            ),
            player = Vector2(ON_LEDGE_X, ledgeTop),
            direction = direction,
            performance = performance
        )
    }

    fun onGround(met: Met) = met.body.isSensing(BodySense.FEET_ON_GROUND)

    fun standsAt(met: Met, y: Float) = onGround(met) && abs(room.placeOf(met).y - y) < 0.05f

    fun waitFor(met: Met, what: String, maxSeconds: Float, done: () -> Boolean) {
        val keys = ArrayList<String>()
        withClue({ "$what: keys ${keys.distinct()} at ${room.placeOf(met)}" }) {
            room.rig.ticksUntil(maxSeconds) {
                keys.add(met.key())
                done()
            } shouldBe true
        }
    }

    fun waitForCling(met: Met) = waitFor(
        met = met,
        what = "a cling",
        maxSeconds = 4f
    ) { met.key() in CLING_KEYS }

    fun clingsUntil(met: Met, maxSeconds: Float, done: () -> Boolean): List<Cling> {
        val clings = ArrayList<Cling>()
        var lastKey = met.key()
        waitFor(
            met = met,
            what = "the end of the climb",
            maxSeconds = maxSeconds
        ) {
            val key = met.key()
            if (key in CLING_KEYS) {
                if (lastKey !in CLING_KEYS) clings.add(
                    Cling(
                        startsAt = room.rig.time,
                        facing = met.facing
                    )
                )
                clings.last().duration = room.rig.time - clings.last().startsAt + MET_DELTA
            }
            lastKey = key
            done()
        }
        return clings
    }

    fun neverJumps(met: Met, seconds: Float) {
        val keys = room.rig.keysUntil(
            met = met,
            seconds = seconds
        )
        keys.forEach { it shouldNotBeIn JUMP_KEYS + CLING_KEYS }
        room.placeOf(met).y shouldBe (0f plusOrMinus 0.05f)
    }

    describe("a climb by wall kicks") {

        listOf(true, false).forEach { helmet ->
            it("reaches a ledge 4 tiles up, too high for a direct jump, with 1 kick (helmet=$helmet)") {
                shaft(ledgeTop = 4f)
                val met = room.met(
                    x = 0f,
                    extra = arrayOf(Met.HELMET to helmet)
                )
                clingsUntil(
                    met = met,
                    maxSeconds = 4f
                ) {
                    standsAt(
                        met = met,
                        y = 4f
                    )
                }.size shouldBe 1
            }
        }

        Performance.entries.forEach { performance ->
            listOf(9f to setOf(3, 4), 24f to setOf(10)).forEach { (ledgeTop, kicks) ->
                it("comes out of a shaft $ledgeTop tiles deep with ${kicks.joinToString(" or ")} kicks in one go at $performance") {
                    shaft(
                        ledgeTop = ledgeTop,
                        performance = performance
                    )
                    val met = room.met(x = 1f)
                    waitFor(
                        met = met,
                        what = "the jump",
                        maxSeconds = 3f
                    ) { met.key() == "Jump" }
                    val clings = clingsUntil(
                        met = met,
                        maxSeconds = 8f
                    ) { met.key() !in JUMP_KEYS + CLING_KEYS }
                    clings.size shouldBeIn kicks
                    waitFor(
                        met = met,
                        what = "the ledge",
                        maxSeconds = 0.2f
                    ) {
                        standsAt(
                            met = met,
                            y = ledgeTop
                        )
                    }
                }
            }

            it("lands on the ledge of the test room wall_kick with 1 cling at $performance") {
                room = MetWallRoom(
                    solids = listOf(
                        floatArrayOf(0f, 13f, 16f, 2f),
                        floatArrayOf(0f, -3f, 16f, 3f),
                        floatArrayOf(0f, 0f, 1f, 13f),
                        floatArrayOf(15f, 0f, 1f, 13f),
                        floatArrayOf(1f, 0f, 11f, 4f)
                    ),
                    player = Vector2(7f, 4f),
                    performance = performance
                )
                LadderTop(room.rig.services).spawn(
                    props(
                        ConstKeys.BOUNDS pairTo
                            GameRectangle(12f * MET_PPM, 3.75f * MET_PPM, MET_PPM, 0.25f * MET_PPM)
                    )
                ) shouldBe true
                val met = room.met(
                    x = 13f,
                    extra = arrayOf(Met.HELMET to false)
                )
                clingsUntil(
                    met = met,
                    maxSeconds = 3f
                ) {
                    standsAt(
                        met = met,
                        y = 4f
                    )
                }.size shouldBe 1
            }
        }

        it("starts the 2 s jump cap again at each kick") {
            shaft(ledgeTop = 24f)
            val met = room.met(x = 1f)
            waitForCling(met)
            val start = room.rig.time
            waitFor(
                met = met,
                what = "the ledge",
                maxSeconds = 8f
            ) {
                standsAt(
                    met = met,
                    y = 24f
                )
            }
            room.rig.time - start shouldBeGreaterThan 2f * JUMP_CAP
        }

        it("plans a missed kick again in each frame of the slide, and reaches a ledge 1.5 tiles wide in one go") {
            val ledgeTop = 6f
            room = MetWallRoom(
                solids = shaftSolids(ledgeTop) + floatArrayOf(-20f, ledgeTop, 18.5f, 30f),
                player = Vector2(-1.5f, ledgeTop)
            )
            val met = room.met(x = 1f)
            waitFor(
                met = met,
                what = "the jump",
                maxSeconds = 3f
            ) { met.key() == "Jump" }
            var slideFrames = 0
            waitFor(
                met = met,
                what = "the first cling",
                maxSeconds = 1f
            ) {
                val slides = room.velocityOf(met).y < 0f && met.body.isSensing(BodySense.SIDE_TOUCHING_BLOCK_LEFT)
                if (met.key() == "Jump" && slides) slideFrames++
                met.key() in CLING_KEYS
            }
            withClue("the kick from the first contact misses the ledge") { slideFrames shouldBe 3 }
            waitFor(
                met = met,
                what = "the end of the climb",
                maxSeconds = 3f
            ) { met.key() !in JUMP_KEYS + CLING_KEYS }
            room.placeOf(met).y shouldBe (ledgeTop plusOrMinus 0.05f)
        }
    }

    describe("a Met with no use for a kick") {

        val noChain = listOf(
            "a shaft 7 tiles wide" to shaftSolids(
                ledgeTop = 9f,
                width = 7f
            ),
            "no wall across from the ledge" to shaftSolids(4f).take(2),
            "a roof over the shaft" to shaftSolids(9f) + floatArrayOf(0f, 6f, SHAFT_WIDTH, 1f)
        )
        noChain.forEach { (name, solids) ->
            listOf(true, false).forEach { helmet ->
                it("stays on the floor: $name (helmet=$helmet)") {
                    room = MetWallRoom(
                        solids = solids,
                        player = Vector2(ON_LEDGE_X, solids[1][3])
                    )
                    val met = room.met(
                        x = 1f,
                        extra = arrayOf(Met.HELMET to helmet)
                    )
                    neverJumps(
                        met = met,
                        seconds = 5f
                    )
                    met.key() shouldBeIn if (helmet) setOf("LayDown", "PopUp") else setOf("NoHelmetStand")
                }
            }
        }

        it("does not cling when its direct jump slides down a wall face onto its goal") {
            val ledgeTop = 2f
            room = MetWallRoom(
                solids = listOf(
                    FLOOR,
                    floatArrayOf(-8f, 0f, 8f, 40f),
                    floatArrayOf(3f, 0f, 1f, ledgeTop),
                    floatArrayOf(4f, 0f, 20f, 9f)
                ),
                player = Vector2(6f, 9f)
            )
            val met = room.met(x = 1f)
            var slideFrames = 0
            clingsUntil(
                met = met,
                maxSeconds = 4f
            ) {
                val slides = room.velocityOf(met).y < 0f && met.body.isSensing(BodySense.SIDE_TOUCHING_BLOCK_RIGHT)
                if (met.key() == "Jump" && slides) slideFrames++
                standsAt(
                    met = met,
                    y = ledgeTop
                )
            }.size shouldBe 0
            withClue("the jump slides down the face") { (slideFrames > 0) shouldBe true }
        }

        listOf(0f, 1f, 2f).forEach { playerX ->
            listOf(true, false).forEach { helmet ->
                it("does not leave the pit that the player is in, at x $playerX (helmet=$helmet)") {
                    room = MetWallRoom(
                        solids = listOf(
                            FLOOR,
                            floatArrayOf(-20f, 0f, 20f, 5f),
                            floatArrayOf(SHAFT_WIDTH, 0f, 20f, 5f)
                        ),
                        player = Vector2(playerX, 0f)
                    )
                    val met = room.met(
                        x = 1f,
                        extra = arrayOf(Met.HELMET to helmet)
                    )
                    neverJumps(
                        met = met,
                        seconds = 5f
                    )
                }
            }
        }

        listOf(-0.6f to false, -0.3f to true).forEach { (playerX, jumps) ->
            it("${if (jumps) "jumps over a gap to a player more than" else "does not jump over a gap to a player at most"} half a tile ahead") {
                room = MetWallRoom(
                    solids = listOf(
                        floatArrayOf(-20f, -1f, 20f, 1f),
                        floatArrayOf(2.5f, -1f, 20f, 1f)
                    ),
                    player = Vector2(playerX, 0f)
                )
                val met = room.met(x = -1.4f)
                val keys = room.rig.keysUntil(
                    met = met,
                    seconds = 1.7f
                )
                val ahead = (room.rig.playerBody.getCenter(Vector2()).x - met.body.getCenter(Vector2()).x) / MET_PPM
                keys shouldContain "Run"
                if (!jumps) withClue("the player is ahead of the Met at the edge") {
                    ahead shouldBeGreaterThan 0f
                    ahead shouldBeLessThan 0.5f
                }
                room.rig.keysUntil(
                    met = met,
                    seconds = 0.5f,
                    out = keys
                )
                keys.contains("Jump", false) shouldBe jumps
            }
        }
    }

    describe("a cling") {

        Direction.entries.forEach { direction ->
            it("lasts 0.15 s, slides at 1.5 tiles/s and stays flush with the wall behind the Met ($direction)") {
                shaft(
                    ledgeTop = 9f,
                    direction = direction
                )
                val met = room.met(x = 1f)
                val sprites = met.getComponent(SpritesComponent::class).shouldNotBeNull()
                met.defaultSprite.setRegion(testTexture())
                var clingFrames = 0
                val clings = clingsUntil(
                    met = met,
                    maxSeconds = 6f
                ) {
                    clingFrames = if (met.key() in CLING_KEYS) clingFrames + 1 else 0
                    if (clingFrames > 0) {
                        val x = room.placeOf(met).x
                        val clingsLeftWall = x < 1f
                        met.facing shouldBe if (clingsLeftWall) Facing.RIGHT else Facing.LEFT
                        room.velocityOf(met).y shouldBe (-CLING_FALL_SPEED plusOrMinus 0.01f)
                        if (clingFrames > 1) withClue("frame $clingFrames at x $x") {
                            x shouldBe ((if (clingsLeftWall) 0f else SHAFT_WIDTH - 1f) plusOrMinus 0.01f)
                        }

                        sprites.preProcess(MET_DELTA)
                        val sprite = met.defaultSprite
                        val drawnFront =
                            Vector2(if (sprite.isFlipX) -1f else 1f, 0f).rotateDeg(sprite.rotation)
                        val awayFromWall = if (clingsLeftWall) 1f else -1f
                        val expectedFront =
                            if (direction.isVertical()) Vector2(awayFromWall, 0f) else Vector2(0f, awayFromWall)
                        withClue("the sprite looks away from the wall") {
                            drawnFront.epsilonEquals(expectedFront, 0.001f) shouldBe true
                        }
                    }
                    standsAt(
                        met = met,
                        y = 9f
                    )
                }
                clings.map { it.facing }.toSet() shouldBe setOf(Facing.LEFT, Facing.RIGHT)
                clings.forEach { it.duration shouldBe (CLING_DURATION plusOrMinus 1.5f * MET_DELTA) }
            }
        }

        val roofBottom = 12f
        val interruptions = listOf(
            ClingInterruption("its wall goes") { wallRoom, _ -> wallRoom.blocks[2].destroy() },
            ClingInterruption("its wall moves away") { wallRoom, _ ->
                wallRoom.blocks[2].body.physics.velocity.x = 2f * MET_PPM
            },
            ClingInterruption(
                name = "its gravity turns",
                restsAtY = roofBottom - 1f
            ) { _, met -> met.direction = Direction.DOWN },
            ClingInterruption("it freezes") { _, met -> met.frozen = true }
        )
        interruptions.forEach { interruption ->
            listOf(true, false).forEach { helmet ->
                it("ends in a fall straight down when ${interruption.name} (helmet=$helmet)") {
                    room = MetWallRoom(
                        solids = shaftSolids(4f) + floatArrayOf(-20f, roofBottom, 60f, 1f),
                        player = Vector2(ON_LEDGE_X, 4f)
                    )
                    val met = room.met(
                        x = 0f,
                        extra = arrayOf(Met.HELMET to helmet)
                    )
                    waitForCling(met)
                    room.rig.tick()
                    met.key() shouldBeIn CLING_KEYS
                    val clingX = room.placeOf(met).x
                    interruption.apply(room, met)
                    room.rig.ticks(2f * MET_DELTA)
                    met.key() shouldNotBeIn CLING_KEYS
                    val fallKeys = ArrayList<String>()
                    waitFor(
                        met = met,
                        what = "the ground",
                        maxSeconds = 0.8f
                    ) {
                        fallKeys.add(met.key())
                        standsAt(
                            met = met,
                            y = interruption.restsAtY
                        )
                    }
                    room.placeOf(met).x shouldBe (clingX plusOrMinus 0.1f)
                    waitFor(
                        met = met,
                        what = "the thaw",
                        maxSeconds = 4f
                    ) { !met.frozen }
                    room.rig.tick()
                    val keysAfter = if (helmet) setOf("LayDown") else DESPERATE_KEYS + "NoHelmetJump"
                    met.key() shouldBeIn keysAfter
                }
            }
        }

        it("leaves a Met with its helmet exposed: a charged hit damages and stuns it") {
            shaft(ledgeTop = 4f)
            val met = room.met(x = 0f)
            waitForCling(met)
            val health = met.getCurrentHealth()
            room.rig.shootAt(
                met = met,
                full = false
            )
            waitFor(
                met = met,
                what = "the stun",
                maxSeconds = CLING_DURATION
            ) {
                met.key() shouldNotBeIn JUMP_KEYS
                met.key() == "Stunned"
            }
            room.rig.tick()
            room.rig.helmetOf(met).shouldNotBeNull()
            met.getCurrentHealth() shouldBeLessThan health
        }

        listOf(true, false).forEach { full ->
            it("ends in BLOWN_AWAY only at a full storm push (full=$full)") {
                shaft(ledgeTop = 4f)
                val met = room.met(x = 0f)
                waitForCling(met)
                val push = met.getComponent(PushComponent::class).shouldNotBeNull()
                met.body.postProcess.put("storm") {
                    push.record(
                        kind = PushKind.STORM,
                        sourceVelocityX = -STORM_PUSH_SPEED * MET_PPM,
                        full = full,
                        active = true
                    )
                }
                room.rig.ticks(2f * MET_DELTA)
                met.key() shouldBe if (full) "BlownCry" else "WallCling"
            }
        }
    }

    describe("a move that is not a planned jump") {

        listOf(true, false).forEach { right ->
            it("of a run-only Met never clings to the wall that it runs into (right=$right)") {
                shaft(ledgeTop = 4f)
                val met = room.met(
                    x = 1f,
                    extra = arrayOf(
                        Met.RUN_ONLY to true,
                        ConstKeys.RIGHT to right
                    )
                )
                neverJumps(
                    met = met,
                    seconds = 2f
                )
            }
        }

        it("of a dodge hop never clings, also when a chain of kicks from that wall would leave the pit") {
            val wallX = 1.7f
            room = MetWallRoom(
                solids = listOf(
                    floatArrayOf(0.2f, -1f, 20f, 1f),
                    floatArrayOf(-20f, -6f, 18.5f, 40f),
                    floatArrayOf(wallX, 0f, 20f, 4f)
                ),
                player = Vector2(0.8f, 0f),
                random = AlwaysDodges()
            )
            room.rig.hardMode()
            val met = room.met(
                x = 0.3f,
                extra = arrayOf(Met.HELMET to false)
            )
            room.rig.ticks(0.6f)
            withClue("it stands at the wall, with a step jump planned in vain") {
                met.key() shouldBe "NoHelmetStand"
                met.facing shouldBe Facing.RIGHT
            }
            met.body.setX(0f)
            room.rig.bullet(
                x = -1f,
                y = 0.15f
            )
            waitFor(
                met = met,
                what = "the hop",
                maxSeconds = 0.1f
            ) { met.key() == "NoHelmetJump" }
            var touchedWall = false
            clingsUntil(
                met = met,
                maxSeconds = 1f
            ) {
                val falls = room.velocityOf(met).y < 0f
                if (falls && met.body.isSensing(BodySense.SIDE_TOUCHING_BLOCK_RIGHT)) touchedWall = true
                met.key() !in JUMP_KEYS
            }.size shouldBe 0
            withClue("the hop falls along the wall") { touchedWall shouldBe true }
        }
    }

    describe("the side fixtures") {

        it("are active only in JUMPING and WALL_CLING") {
            shaft(ledgeTop = 4f)
            val met = room.met(x = 0f)
            val sides = met.body.fixtures.get(FixtureType.SIDE)
            sides.size shouldBe 2
            var keyBefore = met.key()
            val seen = HashSet<String>()
            waitFor(
                met = met,
                what = "the ledge",
                maxSeconds = 4f
            ) {
                seen.add(keyBefore)
                sides.forEach { side ->
                    withClue(keyBefore) { side.isActive() shouldBe (keyBefore in JUMP_KEYS + CLING_KEYS) }
                }
                keyBefore = met.key()
                standsAt(
                    met = met,
                    y = 4f
                ) && keyBefore == "LayDown"
            }
            seen shouldBe setOf("LayDown", "PopUp", "JumpCrouch", "Jump", "WallCling")
        }

        it("do not carry the Met along with a block that moves beside its jump") {
            val peaks = listOf(0f, 3f).map { wallSpeed ->
                room = MetWallRoom(
                    solids = listOf(FLOOR, floatArrayOf(1f, -10f, 5f, 40f)),
                    player = Vector2(-6f, 0f),
                    random = AlwaysDodges()
                )
                room.rig.hardMode()
                val met = room.met(
                    x = 0f,
                    extra = arrayOf(Met.HELMET to false)
                )
                room.rig.bullet(
                    x = -2f,
                    y = 0.15f
                )
                val wall = room.blocks[1].body
                wall.preProcess.put("move") { it.physics.velocity.y = wallSpeed * MET_PPM }
                val wallY = wall.getY()
                var peak = 0f
                var touchedWall = false
                waitFor(
                    met = met,
                    what = "the hop",
                    maxSeconds = 0.2f
                ) { met.key() == "NoHelmetJump" && room.velocityOf(met).y > 5f }
                waitFor(
                    met = met,
                    what = "the end of the hop",
                    maxSeconds = 1f
                ) {
                    peak = maxOf(peak, room.placeOf(met).y)
                    if (met.body.isSensing(BodySense.SIDE_TOUCHING_BLOCK_RIGHT)) touchedWall = true
                    met.key() !in JUMP_KEYS
                }
                touchedWall shouldBe true
                (wall.getY() - wallY > MET_PPM) shouldBe (wallSpeed > 0f)
                if (wallSpeed == 0f) room.dispose()
                peak
            }
            peaks[1] shouldBe (peaks[0] plusOrMinus 0.01f)
        }
    }

    describe("the take-off of a climb") {

        val kickRooms = listOf(
            KickRoom(
                ahead = "a WALL",
                solids = shaftSolids(4f),
                ledgeTop = 4f,
                metX = 0f,
                firstMove = "JumpCrouch"
            ),
            KickRoom(
                ahead = "a PIT",
                solids = listOf(
                    floatArrayOf(2.5f, -10f, 40f, 10f),
                    floatArrayOf(-20f, -10f, 20f, 15f),
                    floatArrayOf(5f, 0f, 5f, 30f)
                ),
                ledgeTop = 5f,
                metX = 2.5f,
                firstMove = "JumpCrouch"
            ),
            KickRoom(
                ahead = "a SAFE_DROP",
                solids = listOf(
                    floatArrayOf(-20f, -3f, 60f, 1f),
                    floatArrayOf(2.5f, -2f, 40f, 2f),
                    floatArrayOf(-20f, -2f, 20f, 7f),
                    floatArrayOf(5f, 0f, 5f, 30f)
                ),
                ledgeTop = 5f,
                metX = 2.5f,
                firstMove = "Run"
            ),
            KickRoom(
                ahead = "FLOOR",
                solids = shaftSolids(
                    ledgeTop = 4.5f,
                    width = 5f
                ),
                ledgeTop = 4.5f,
                metX = 3f,
                firstMove = "Run"
            )
        )
        kickRooms.forEach { kickRoom ->
            it("with ${kickRoom.ahead} ahead: ${kickRoom.firstMove} comes first") {
                room = MetWallRoom(
                    solids = kickRoom.solids,
                    player = Vector2(NEAR_ON_LEDGE_X, kickRoom.ledgeTop)
                )
                val met = room.met(x = kickRoom.metX)
                waitFor(
                    met = met,
                    what = "the pop-up",
                    maxSeconds = 2f
                ) { met.key() == "PopUp" }
                room.rig.ticksWhile(
                    met = met,
                    key = "PopUp",
                    maxSeconds = 1f
                )
                met.key() shouldBe kickRoom.firstMove
                clingsUntil(
                    met = met,
                    maxSeconds = 6f
                ) {
                    standsAt(
                        met = met,
                        y = kickRoom.ledgeTop
                    )
                }.isEmpty() shouldBe false
            }
        }

        it("away from the player: the Met faces the player through the crouch and turns as it jumps") {
            shaft(ledgeTop = 4f)
            val met = room.met(x = 0f)
            waitFor(
                met = met,
                what = "the crouch",
                maxSeconds = 3f
            ) { met.key() == "JumpCrouch" }
            waitFor(
                met = met,
                what = "the jump",
                maxSeconds = 0.5f
            ) {
                if (met.key() == "JumpCrouch") met.facing shouldBe Facing.LEFT
                met.key() == "Jump"
            }
            met.facing shouldBe Facing.RIGHT
            room.velocityOf(met).x shouldBeGreaterThan 0f
        }

        it("away from the player: a crouch with no plan at its end runs toward the player") {
            shaft(ledgeTop = 4f)
            val met = room.met(x = 0f)
            waitFor(
                met = met,
                what = "the crouch",
                maxSeconds = 3f
            ) { met.key() == "JumpCrouch" }
            room.placePlayer(Vector2(ON_LEDGE_X, 0f))
            room.rig.ticksWhile(
                met = met,
                key = "JumpCrouch",
                maxSeconds = 0.5f
            )
            met.key() shouldBe "Run"
            met.facing shouldBe Facing.LEFT
        }
    }
})
