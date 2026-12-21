package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.body
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.isSensing
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe

private const val ARRIVE_MARGIN = 0.05f * MET_PPM
private const val PARITY_SECONDS = 12f

private fun SuctionRoller.grounded() = body.isSensing(BodySense.FEET_ON_GROUND)

private class ParityCase(
    val name: String,
    val rows: List<String>,
    val end: SuctionRollerReachEnd,
    val ceilingHang: Boolean = false
)

private val PARITY_CASES = listOf(
    ParityCase(
        name = "floor shuttle under a floating 2x2",
        rows = listOf(
            "................",
            "................",
            "......1.........",
            "......##........",
            "......##........",
            "................",
            "..R.............",
            "################"
        ),
        end = SuctionRollerReachEnd.LOOP
    ),
    ParityCase(
        name = "pillar loop",
        rows = listOf(
            "................",
            "................",
            ".......1........",
            "......###.......",
            "................",
            "................",
            "................",
            ".......#........",
            "..R....#........",
            "################"
        ),
        end = SuctionRollerReachEnd.LOOP
    ),
    ParityCase(
        name = "ledge drop that latches onto the side of the player's platform",
        rows = listOf(
            "................",
            "................",
            "................",
            "...R............",
            "####.....1......",
            "####..####......",
            "####..####......",
            "####..####......",
            "####..####......",
            "################"
        ),
        end = SuctionRollerReachEnd.ARRIVE
    ),
    ParityCase(
        name = "wrap in frame DOWN under a platform, round both corners onto its top",
        rows = listOf(
            "................",
            "................",
            "........1.......",
            "..#######.......",
            "...R............",
            "................",
            "................",
            "................",
            "................",
            "################"
        ),
        end = SuctionRollerReachEnd.ARRIVE,
        ceilingHang = true
    ),
    ParityCase(
        name = "pit that falls out of view",
        rows = listOf(
            "................",
            "................",
            "..R..........1..",
            "######....######"
        ),
        end = SuctionRollerReachEnd.LOST
    ),
    ParityCase(
        name = "pit with Death",
        rows = listOf(
            "................",
            "................",
            "..R..........1..",
            "######XXXX######"
        ),
        end = SuctionRollerReachEnd.DIES
    )
)

private class Parity(val rig: MetRig, case: ParityCase) {

    val scene = TurnedScene(
        rig = rig,
        direction = Direction.UP
    )
    val map = RollerMap(
        scene = scene,
        rows = case.rows
    )
    val view: GameRectangle = map.viewPixels()
    val roller: SuctionRoller

    init {
        val (playerX, playerY) = map.find('1')
        rig.standPlayer(
            x = playerX + 0.1f,
            y = playerY.toFloat()
        )
        if (case.ceilingHang) rig.gravity.set(Direction.DOWN)
        val (x, y) = map.find('R')
        roller = scene.roller(
            localCenterX = x + 0.5f,
            localCenterY = y + 0.5f
        )
        rig.ticksUntil(3f) { roller.grounded() }.shouldBeTrue()
        if (case.ceilingHang) {
            rig.gravity.set(Direction.UP)
            rig.tick()
            rig.ticksUntil(2f) { roller.key() != "latch" }.shouldBeTrue()
            roller.direction shouldBe Direction.DOWN
        }
    }

    fun rollout(): SuctionRollerReachEnd {
        val reach = SuctionRollerReach(SuctionRoller(rig.services).also { it.init() })
        reach.ensurePlayerCapacity(1)
        reach.resetPlayers()
        reach.updatePlayer(
            index = 0,
            grounded = true,
            playerBounds = rig.playerBody.getBounds(GameRectangle())
        )
        reach.fill(
            container = rig.container,
            viewBounds = view
        )
        val center = roller.body.getCenter(Vector2())
        return reach.run(
            centerX = center.x,
            centerY = center.y,
            frame = roller.direction,
            climbing = false,
            facing = roller.facing,
            gravity = rig.gravity.direction
        )
    }

    /** Runs the real roller until the first of: touch the player, repeat a node, die, leave the view. */
    fun realEnd(): SuctionRollerReachEnd? {
        val box = rig.playerBody.getBounds(GameRectangle())
        box.set(
            x = box.getX() - ARRIVE_MARGIN,
            y = box.getY() - ARRIVE_MARGIN,
            width = box.getWidth() + 2f * ARRIVE_MARGIN,
            height = box.getHeight() + 2f * ARRIVE_MARGIN
        )
        val seen = HashSet<List<Any>>()
        var last: List<Any>? = null
        val end = rig.time + PARITY_SECONDS
        while (rig.time < end) {
            rig.tick()
            if (!roller.existenceState.liveNow) return SuctionRollerReachEnd.DIES
            if (roller.body.getBounds(GameRectangle()).overlaps(box)) return SuctionRollerReachEnd.ARRIVE
            if (!view.contains(roller.body.getCenter(Vector2()))) return SuctionRollerReachEnd.LOST
            if (!roller.grounded() && !roller.inWallPose()) continue
            val center = roller.tiles()
            val node = listOf(
                MathUtils.floor(center.x),
                MathUtils.floor(center.y),
                roller.direction,
                roller.inWallPose(),
                roller.facing
            )
            if (node == last) continue
            last = node
            if (!seen.add(node)) return SuctionRollerReachEnd.LOOP
        }
        return null
    }
}

/** The ledge of the trajectory case: top at y 3, right edge at x 1; the lower floor's top is y 0. */
private const val LEDGE_TOP = 3f
private const val LEDGE_EDGE = 1f

private fun trajectoryMap(pillar: Int): List<String> {
    val x0 = -4
    val width = 16
    fun row(vararg cells: Pair<Int, Char>): String {
        val chars = CharArray(width) { '.' }
        for ((x, c) in cells) chars[x - x0] = c
        return String(chars)
    }
    return listOf(
        row(),
        row(-4 to '#', -3 to '#', -2 to '#', -1 to '#', 0 to 'R'),
        row(-4 to '#', -3 to '#', -2 to '#', -1 to '#', 0 to '#'),
        row(-4 to '#', -3 to '#', -2 to '#', -1 to '#', 0 to '#'),
        row(-4 to '#', -3 to '#', -2 to '#', -1 to '#', 0 to '#', pillar + 1 to '^', 10 to '1'),
        row(pillar to '#')
    )
}

/** The rollout's end for each pillar column of [trajectoryMap], from the ledge top, facing right, in gravity UP. */
private fun trajectoryRolloutEnds(): Map<Int, SuctionRollerReachEnd> {
    val ends = LinkedHashMap<Int, SuctionRollerReachEnd>()
    for (pillar in 0..5) {
        val rig = MetRig()
        try {
            val map = RollerMap(
                scene = TurnedScene(
                    rig = rig,
                    direction = Direction.UP
                ),
                rows = trajectoryMap(pillar),
                x0 = -4,
                y0 = -1
            )
            rig.placePlayer(
                x = -1000f,
                y = -1000f
            )
            rig.tick()
            val reach = SuctionRollerReach(SuctionRoller(rig.services).also { it.init() })
            reach.ensurePlayerCapacity(1)
            reach.resetPlayers()
            reach.updatePlayer(
                index = 0,
                grounded = true,
                playerBounds = map.playerBoxPixels('1')
            )
            reach.fill(
                container = rig.container,
                viewBounds = map.viewPixels()
            )
            val center = map.rollerCenterPixels()
            ends[pillar] = reach.run(
                centerX = center.x,
                centerY = center.y,
                frame = Direction.UP,
                climbing = false,
                facing = Facing.RIGHT,
                gravity = Direction.UP
            )
        } finally {
            rig.dispose()
        }
    }
    return ends
}

class SuctionRollerParityTest : DescribeSpec({

    describe("parity: the rollout's end from the start state is what the real roller does") {
        for (case in PARITY_CASES) {
            it("${case.name}: ${case.end}") {
                val rig = MetRig()
                try {
                    val parity = Parity(
                        rig = rig,
                        case = case
                    )
                    withClue("rollout") { parity.rollout() shouldBe case.end }
                    withClue("real roller") { parity.realEnd() shouldBe case.end }
                } finally {
                    rig.dispose()
                }
            }
        }
    }

    describe("trajectory: a fall from a 3-tall ledge lands in the column the rollout gives") {
        val rolloutEnds by lazy { trajectoryRolloutEnds() }
        val stuckColumns by lazy { rolloutEnds.filterValues { it == SuctionRollerReachEnd.STUCK }.keys }

        it("the rollout lands on exactly one pillar column") {
            for ((pillar, end) in rolloutEnds) if (end != SuctionRollerReachEnd.STUCK) withClue("pillar $pillar") {
                end shouldBe SuctionRollerReachEnd.LOST
            }
            stuckColumns.size shouldBe 1
        }

        for (step in listOf(1f / 75f, 1f / 225f)) {
            it("the real roller lands in that column at a sim step of 1/${(1f / step).toInt()}") {
                stuckColumns.shouldNotBeEmpty()
                val rig = MetRig(fixedStep = step)
                try {
                    rig.block(
                        x = -10f,
                        y = 0f,
                        width = 10f + LEDGE_EDGE,
                        height = LEDGE_TOP
                    )
                    rig.block(
                        x = -10f,
                        y = -1f,
                        width = 30f,
                        height = 1f
                    )
                    rig.standPlayer(
                        x = 12f,
                        y = 0f
                    )
                    val roller = TurnedScene(
                        rig = rig,
                        direction = Direction.UP
                    ).roller(
                        localCenterX = 0.5f,
                        localCenterY = LEDGE_TOP + 0.5f
                    )
                    rig.ticksUntil(1f) { roller.grounded() }.shouldBeTrue()
                    rig.ticksUntil(3f) { !roller.grounded() }.shouldBeTrue()
                    rig.ticksUntil(3f) { roller.grounded() }.shouldBeTrue()
                    roller.tiles().y shouldBe (0.5f plusOrMinus 0.05f)
                    stuckColumns shouldContain MathUtils.floor(roller.tiles().x)
                } finally {
                    rig.dispose()
                }
            }
        }
    }
})
