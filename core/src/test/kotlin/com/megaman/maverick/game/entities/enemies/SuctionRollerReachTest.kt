package com.megaman.maverick.game.entities.enemies

import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.shapes.GameRectangle
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

private val FLOOR_SHUTTLE = listOf(
    "................",
    "................",
    "......1.........",
    "......##........",
    "......##........",
    "................",
    "..R.............",
    "################"
)

private val PILLAR_LOOP = listOf(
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
)

private val PILLAR_TOP = listOf(
    "................",
    "................",
    "................",
    ".........1......",
    "........##......",
    "........##......",
    "..R.....##......",
    "################"
)

private val CATWALK = listOf(
    "...............#",
    "...............#",
    "...............#",
    "...............#",
    "..............1#",
    "...#############",
    "...#...........#",
    "...#...........#",
    "...#.....R.....#",
    "################"
)

private val LEDGE_DROP_SIDE_LATCH = listOf(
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
)

private val WALL_TO_TOP_ROW = listOf(
    "................",
    "........#.......",
    "........#.......",
    "........#.......",
    "........#.......",
    "..R.....#....1..",
    "################"
)

private val PIT = listOf(
    "................",
    "................",
    "..R..........1..",
    "######....######"
)

private val DEATH_PIT = listOf(
    "................",
    "................",
    "..R..........1..",
    "######XXXX######"
)

private val LEDGE_ON_WALL = listOf(
    "...............#",
    "...............#",
    "...............#",
    "...............#",
    "............1..#",
    "............####",
    "...............#",
    "...............#",
    "..............R#",
    "################"
)

private val LEDGE_ON_WALL_FROM_CEILING = listOf(
    "################",
    "..............R#",
    "...............#",
    "...............#",
    "............1..#",
    "............####",
    "...............#",
    "...............#",
    "...............#",
    "################"
)

private val COOP = listOf(
    "................",
    "........1.......",
    ".......###......",
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
    ".R............2.",
    "################"
)

private class RolloutCase(
    val name: String,
    val rows: List<String>,
    val end: SuctionRollerReachEnd,
    val frame: Direction = Direction.UP,
    val gravity: Direction = Direction.UP,
    val facing: Facing = Facing.RIGHT,
    val climbing: Boolean = false,
    val turnedEnd: SuctionRollerReachEnd = end
)

private val CASES = listOf(
    RolloutCase(
        name = "floor shuttle under a floating 2x2",
        rows = FLOOR_SHUTTLE,
        end = SuctionRollerReachEnd.LOOP
    ),
    RolloutCase(
        name = "pillar loop",
        rows = PILLAR_LOOP,
        end = SuctionRollerReachEnd.LOOP
    ),
    RolloutCase(
        name = "reachable pillar top",
        rows = PILLAR_TOP,
        end = SuctionRollerReachEnd.ARRIVE
    ),
    RolloutCase(
        name = "catwalk: pressed under it in world UP/UP; elsewhere the ceiling turn loops",
        rows = CATWALK,
        end = SuctionRollerReachEnd.STUCK,
        turnedEnd = SuctionRollerReachEnd.LOOP
    ),
    RolloutCase(
        name = "ledge drop that latches onto the side of the player's platform",
        rows = LEDGE_DROP_SIDE_LATCH,
        end = SuctionRollerReachEnd.ARRIVE
    ),
    RolloutCase(
        name = "wall whose top is in view",
        rows = WALL_TO_TOP_ROW,
        end = SuctionRollerReachEnd.ARRIVE
    ),
    RolloutCase(
        name = "pit that falls out of view",
        rows = PIT,
        end = SuctionRollerReachEnd.LOST
    ),
    RolloutCase(
        name = "pit with Death",
        rows = DEATH_PIT,
        end = SuctionRollerReachEnd.DIES
    ),
    RolloutCase(
        name = "climb into a ledge on the wall: pressed in world UP/UP; elsewhere the ceiling turn arrives",
        rows = LEDGE_ON_WALL,
        end = SuctionRollerReachEnd.STUCK,
        climbing = true,
        turnedEnd = SuctionRollerReachEnd.ARRIVE
    ),
    RolloutCase(
        name = "climb from the ceiling in frame DOWN into the same ledge, by the ceiling turn",
        rows = LEDGE_ON_WALL_FROM_CEILING,
        end = SuctionRollerReachEnd.ARRIVE,
        frame = Direction.DOWN,
        facing = Facing.LEFT,
        climbing = true
    ),
    RolloutCase(
        name = "co-op target switch on the way",
        rows = COOP,
        end = SuctionRollerReachEnd.ARRIVE
    )
)

private class Rollout(val rig: MetRig, direction: Direction, rows: List<String>) {

    val scene = TurnedScene(
        rig = rig,
        direction = direction
    )
    val map = RollerMap(
        scene = scene,
        rows = rows
    )
    val reach = SuctionRollerReach(SuctionRoller(rig.services).also { it.init() })

    init {
        rig.placePlayer(
            x = -1000f,
            y = -1000f
        )
        rig.tick()
        reach.ensurePlayerCapacity(2)
        reach.resetPlayers()
        for ((index, mark) in listOf('1', '2').withIndex()) {
            if (rows.none { mark in it }) continue
            reach.updatePlayer(
                index = index,
                grounded = true,
                playerBounds = map.playerBoxPixels(mark)
            )
        }
    }

    fun run(
        frame: Direction = Direction.UP,
        gravity: Direction = Direction.UP,
        facing: Facing = Facing.RIGHT,
        view: GameRectangle = map.viewPixels(),
        climbing: Boolean = false
    ): SuctionRollerReachEnd {
        reach.fill(
            container = rig.container,
            viewBounds = view
        )
        val center = map.rollerCenterPixels()
        return reach.run(
            centerX = center.x,
            centerY = center.y,
            frame = scene.toWorld(frame),
            climbing = climbing,
            facing = facing,
            gravity = scene.toWorld(gravity)
        )
    }
}

class SuctionRollerReachTest : DescribeSpec({

    lateinit var rig: MetRig

    beforeEach { rig = MetRig() }

    afterEach { rig.dispose() }

    fun rollout(rows: List<String>, direction: Direction = Direction.UP) = Rollout(
        rig = rig,
        direction = direction,
        rows = rows
    )

    fun tilesToPixels(x: Float, y: Float, width: Float, height: Float) = GameRectangle(
        x = x * MET_PPM,
        y = y * MET_PPM,
        width = width * MET_PPM,
        height = height * MET_PPM
    )

    describe("the rollout ends on ASCII maps, in each gravity") {
        for (case in CASES) for (direction in Direction.entries) {
            val end = if (direction == Direction.UP) case.end else case.turnedEnd
            it("${case.name}: $end in $direction") {
                rollout(
                    rows = case.rows,
                    direction = direction
                ).run(
                    frame = case.frame,
                    gravity = case.gravity,
                    facing = case.facing,
                    climbing = case.climbing
                ) shouldBe end
            }
        }
    }

    describe("the view") {
        it("a route up a wall whose top is one row out of view is LOST") {
            val map = rollout(WALL_TO_TOP_ROW)
            map.run(
                view = tilesToPixels(
                    x = 0f,
                    y = 0f,
                    width = 16f,
                    height = 6f
                )
            ) shouldBe SuctionRollerReachEnd.LOST
            map.run(
                view = tilesToPixels(
                    x = 0f,
                    y = 0f,
                    width = 16f,
                    height = 7f
                )
            ) shouldBe SuctionRollerReachEnd.ARRIVE
        }

        it("a start in a cell only partly in view has no start") {
            rollout(FLOOR_SHUTTLE).run(
                view = tilesToPixels(
                    x = 2.5f,
                    y = 0f,
                    width = 13.5f,
                    height = 8f
                )
            ) shouldBe SuctionRollerReachEnd.NO_START
        }

        it("a walk into a cell only partly in view is LOST") {
            rollout(
                listOf(
                    "................",
                    "..R..........1..",
                    "################"
                )
            ).run(
                view = tilesToPixels(
                    x = 0f,
                    y = 0f,
                    width = 12.5f,
                    height = 3f
                )
            ) shouldBe SuctionRollerReachEnd.LOST
        }

        it("reads a Death in the ring of one cell under the view") {
            val rows = listOf(
                "................",
                "..R..........1..",
                "######....######",
                "......XXXX......"
            )
            rollout(rows).run(
                view = tilesToPixels(
                    x = 0f,
                    y = 1f,
                    width = 16f,
                    height = 3f
                )
            ) shouldBe SuctionRollerReachEnd.DIES
        }

        it("does not read a Death two cells under the view") {
            val rows = listOf(
                "................",
                "..R..........1..",
                "######....######",
                "................",
                "......XXXX......"
            )
            rollout(rows).run(
                view = tilesToPixels(
                    x = 0f,
                    y = 2f,
                    width = 16f,
                    height = 3f
                )
            ) shouldBe SuctionRollerReachEnd.LOST
        }

        it("a floor wider than the view is read only in the view") {
            rollout(
                listOf(
                    "........................",
                    "..R...................1.",
                    "########################"
                )
            ).run(
                view = tilesToPixels(
                    x = 0f,
                    y = 0f,
                    width = 16f,
                    height = 3f
                )
            ) shouldBe SuctionRollerReachEnd.LOST
        }
    }

    describe("the cell kinds") {
        it("a CEILING cell blocks frame UP and is not a wall") {
            rollout(
                listOf(
                    "..R.....^....1..",
                    "################"
                )
            ).run() shouldBe SuctionRollerReachEnd.STUCK
        }

        it("a CEILING cell does not block frame DOWN") {
            rollout(
                listOf(
                    "################",
                    "..R.....^....1..",
                    "................"
                )
            ).run(
                frame = Direction.DOWN,
                gravity = Direction.DOWN,
                facing = Facing.LEFT
            ) shouldBe SuctionRollerReachEnd.ARRIVE
        }

        it("a CEILING cell is never a floor") {
            rollout(
                listOf(
                    "................",
                    "..R..........1..",
                    "#####^^^^#######"
                )
            ).run() shouldBe SuctionRollerReachEnd.LOST
        }

        it("a slope does not block frame UP and is a floor") {
            rollout(
                listOf(
                    "..R.....//...1..",
                    "################"
                )
            ).run() shouldBe SuctionRollerReachEnd.ARRIVE
            rollout(
                listOf(
                    "................",
                    "..R..........1..",
                    "#####////#######"
                )
            ).run() shouldBe SuctionRollerReachEnd.ARRIVE
        }

        for (frame in listOf(Direction.LEFT, Direction.DOWN, Direction.RIGHT)) {
            it("a slope blocks frame $frame and is not a wall") {
                rollout(
                    rows = listOf(
                        "..R.....//...1..",
                        "################"
                    ),
                    direction = frame
                ).run() shouldBe SuctionRollerReachEnd.STUCK
            }
        }

        it("an AbstractBlock blocks but is not a wall") {
            rollout(
                listOf(
                    "..R.....a....1..",
                    "################"
                )
            ).run() shouldBe SuctionRollerReachEnd.STUCK
        }

        it("an AbstractBlock is not a floor") {
            rollout(
                listOf(
                    "................",
                    "..R..........1..",
                    "#####aaaa#######"
                )
            ).run() shouldBe SuctionRollerReachEnd.LOST
        }

        it("a COLLIDE_DOWN_ONLY cell is a floor") {
            rollout(
                listOf(
                    "................",
                    "..R..........1..",
                    "#####----#######"
                )
            ).run() shouldBe SuctionRollerReachEnd.ARRIVE
        }

        it("a COLLIDE_DOWN_ONLY cell does not block and is not a wall") {
            rollout(
                listOf(
                    "..R.....-....1..",
                    "################"
                )
            ).run() shouldBe SuctionRollerReachEnd.ARRIVE
        }
    }

    describe("arrive") {
        val stuckRows = listOf(
            "................",
            "..R.....^.......",
            "################"
        )

        it("touches a player box 0.04 tile away and not one 0.06 tile away") {
            val near = rollout(stuckRows)
            near.reach.updatePlayer(
                index = 0,
                grounded = true,
                playerBounds = tilesToPixels(
                    x = 8.04f,
                    y = 1f,
                    width = 0.5f,
                    height = 1f
                )
            )
            near.run() shouldBe SuctionRollerReachEnd.ARRIVE

            near.reach.resetPlayers()
            near.reach.updatePlayer(
                index = 0,
                grounded = true,
                playerBounds = tilesToPixels(
                    x = 8.06f,
                    y = 1f,
                    width = 0.5f,
                    height = 1f
                )
            )
            near.run() shouldBe SuctionRollerReachEnd.STUCK
        }

        it("touches a player box with a fall sample of its body") {
            val pit = rollout(PIT)
            pit.reach.resetPlayers()
            pit.reach.updatePlayer(
                index = 0,
                grounded = true,
                playerBounds = tilesToPixels(
                    x = 7.2f,
                    y = 0.3f,
                    width = 0.4f,
                    height = 0.3f
                )
            )
            pit.run() shouldBe SuctionRollerReachEnd.ARRIVE
        }

        it("keeps the last grounded box through a jump") {
            val pillar = rollout(PILLAR_TOP)
            pillar.run() shouldBe SuctionRollerReachEnd.ARRIVE
            val grounded = pillar.map.playerBoxPixels('1')
            val key = pillar.reach.playersKey()
            pillar.reach.updatePlayer(
                index = 0,
                grounded = false,
                playerBounds = tilesToPixels(
                    x = 2f,
                    y = 6f,
                    width = 0.8f,
                    height = 1f
                )
            )
            pillar.reach.anchorCenterX(0) shouldBe ((grounded.getX() + grounded.getMaxX()) / 2f / MET_PPM plusOrMinus 0.001f)
            pillar.reach.playersKey() shouldBe key
            pillar.run() shouldBe SuctionRollerReachEnd.ARRIVE
        }

        it("takes the first box it sees, grounded or not") {
            val pillar = rollout(PILLAR_TOP)
            pillar.reach.resetPlayers()
            pillar.reach.updatePlayer(
                index = 0,
                grounded = false,
                playerBounds = tilesToPixels(
                    x = 2f,
                    y = 6f,
                    width = 0.8f,
                    height = 1f
                )
            )
            pillar.reach.anchorCenterX(0) shouldBe (2.4f plusOrMinus 0.001f)
            pillar.run() shouldNotBe SuctionRollerReachEnd.ARRIVE
        }

        it("a dropped player is not a target") {
            val pillar = rollout(PILLAR_TOP)
            pillar.reach.dropPlayer(0)
            pillar.run() shouldBe SuctionRollerReachEnd.NO_START
        }

        it("without the second player the co-op map loops under the first") {
            val coop = rollout(COOP)
            coop.reach.dropPlayer(1)
            coop.run() shouldBe SuctionRollerReachEnd.LOOP
        }
    }
})
