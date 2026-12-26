package com.megaman.maverick.game.entities.utils

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.world.body.BodyLabel
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.shouldBe

class JumpPlannerTest : DescribeSpec({

    val ppm = ConstVals.PPM.toFloat()
    val farSideX: (GameRectangle) -> Boolean = { it.getX() > 5f * ppm }

    lateinit var world: GroundTestWorld
    lateinit var plan: JumpPlan
    val landing = GameRectangle()

    fun capturing(goal: (GameRectangle) -> Boolean): (GameRectangle) -> Boolean = {
        val passed = goal(it)
        if (passed) landing.set(it)
        passed
    }

    beforeEach {
        world = GroundTestWorld()
        plan = JumpPlan()
    }

    fun planner(x: Float, y: Float): JumpPlanner {
        val owner = world.owner(x, y)
        val probe = GroundProbe(owner, world.services.levelState)
        return JumpPlanner(
            owner, probe, gravity = 37.5f, maxSpeedForward = 8f, maxSpeedUp = 18f, maxFlightTime = 2f,
            fixedStep = { 1f / 150f },
            wallKick = WallKickDef(
                speedAway = 8f,
                speedUp = 14f,
                clingDuration = 0.15f,
                clingFallSpeed = 1.5f
            )
        )
    }

    fun gapLevel(farFloorX: Float = 6f) {
        world.block(0f, 0f, 3f, 1f)
        world.block(farFloorX, 0f, 6f, 1f)
        world.death(3f, -3f, farFloorX - 3f, 1f)
    }

    describe("plan with gravity down (Direction.UP)") {

        it("passes a clear arc over a 3-tile gap and lands on the far floor") {
            gapLevel()
            val passed =
                planner(2f, 1f).plan(Facing.RIGHT, Direction.UP, gdxArrayOf(Vector2(8f, 10f)), capturing(farSideX), plan)
            passed shouldBe true
            plan.worldVelocity shouldBe Vector2(8f * ppm, 10f * ppm)
            landing.getY() shouldBe 1f * ppm
            landing.getX() shouldBeGreaterThan 5f * ppm
        }

        it("chooses the first candidate that passes") {
            gapLevel()
            val candidates = gdxArrayOf(Vector2(2f, 10f), Vector2(8f, 10f))
            planner(2f, 1f).plan(Facing.RIGHT, Direction.UP, candidates, farSideX, plan) shouldBe true
            plan.worldVelocity shouldBe Vector2(8f * ppm, 10f * ppm)
        }

        it("fails an arc into a low ceiling") {
            gapLevel()
            world.block(2f, 2.5f, 5f, 1f)
            planner(2f, 1f).plan(Facing.RIGHT, Direction.UP, gdxArrayOf(Vector2(8f, 10f)), farSideX, plan) shouldBe false
        }

        it("fails a landing on DEATH") {
            gapLevel()
            world.death(6f, 1f, 6f, 0.5f)
            planner(2f, 1f).plan(Facing.RIGHT, Direction.UP, gdxArrayOf(Vector2(8f, 10f)), farSideX, plan) shouldBe false
        }

        it("fails a gap that is too wide") {
            gapLevel(farFloorX = 9f)
            planner(2f, 1f).plan(Facing.RIGHT, Direction.UP, gdxArrayOf(Vector2(8f, 10f)), farSideX, plan) shouldBe false
        }

        it("fails when the goal rejects the landing") {
            gapLevel()
            planner(2f, 1f).plan(Facing.RIGHT, Direction.UP, gdxArrayOf(Vector2(8f, 10f)), { false }, plan) shouldBe false
        }

        fun planRight(ownerX: Float, candidate: Vector2, goal: (GameRectangle) -> Boolean) =
            planner(
                x = ownerX,
                y = 1f
            ).plan(
                facing = Facing.RIGHT,
                direction = Direction.UP,
                candidates = gdxArrayOf(candidate),
                goal = goal,
                out = plan
            )

        fun pitWall() {
            world.block(
                x = 0f,
                y = 0f,
                width = 3f,
                height = 1f
            )
            world.block(
                x = 3f,
                y = 0f,
                width = 6f,
                height = 3f
            )
        }

        it("slides an arc up a wall face that it clips, and lands on top of the wall") {
            pitWall()
            val onWall: (GameRectangle) -> Boolean = { it.getY() == 3f * ppm }
            planRight(
                ownerX = 1.8f,
                candidate = Vector2(4f, 13f),
                goal = onWall
            ) shouldBe true
        }

        it("slides an arc down a wall face that it hits on the way down, and lands on the floor at the wall") {
            world.block(
                x = 0f,
                y = 0f,
                width = 10f,
                height = 1f
            )
            world.block(
                x = 4f,
                y = 1f,
                width = 1f,
                height = 5f
            )
            val atWall: (GameRectangle) -> Boolean = { it.getY() == 1f * ppm && it.getMaxX() in 3.9f * ppm..4f * ppm }
            planRight(
                ownerX = 1f,
                candidate = Vector2(4f, 10f),
                goal = atWall
            ) shouldBe true
        }

        it("fails an arc that slides up a wall face covered by DEATH") {
            pitWall()
            world.death(
                x = 2.95f,
                y = 1f,
                width = 0.05f,
                height = 1.5f
            )
            planRight(
                ownerX = 1.8f,
                candidate = Vector2(4f, 13f),
                goal = { true }
            ) shouldBe false
        }

        it("lands on a one-way platform after passing up through it") {
            world.block(0f, 0f, 10f, 1f)
            world.block(1f, 2.5f, 4f, 0.25f, label = BodyLabel.COLLIDE_DOWN_ONLY)
            val onPlatform: (GameRectangle) -> Boolean = { it.getY() == 2.75f * ppm }
            planner(2f, 1f).plan(Facing.RIGHT, Direction.UP, gdxArrayOf(Vector2(1f, 12f)), onPlatform, plan) shouldBe true
        }
    }

    describe("plan with turned gravity") {

        it("Direction.RIGHT: gives the velocity in the world frame") {
            world.block(0f, 0f, 1f, 3f)
            world.block(0f, 6f, 1f, 6f)
            world.death(-3f, 3f, 1f, 3f)
            val farSideY: (GameRectangle) -> Boolean = { it.getY() > 5f * ppm }
            val passed =
                planner(1f, 2f).plan(Facing.RIGHT, Direction.RIGHT, gdxArrayOf(Vector2(8f, 10f)), capturing(farSideY), plan)
            passed shouldBe true
            plan.worldVelocity shouldBe Vector2(10f * ppm, 8f * ppm)
            landing.getX() shouldBe 1f * ppm
            landing.getY() shouldBeGreaterThan 5f * ppm
        }
    }

    describe("planWithKicks") {

        val slowClimb = Vector2(2f, 10f)
        val quickClimb = Vector2(4f, 16f)

        /** A ledge at the left whose edge is x 0, and a wall at the right. The floor is y 0. */
        fun shaft(ledgeTop: Float, width: Float = 3f) {
            world.block(
                x = -20f,
                y = -1f,
                width = 60f,
                height = 1f
            )
            world.wall(
                x = -20f,
                y = 0f,
                width = 20f,
                height = ledgeTop
            )
            world.wall(
                x = width,
                y = 0f,
                width = 1f,
                height = 100f
            )
        }

        fun onLedge(ledgeTop: Float): (GameRectangle) -> Boolean =
            { it.getY() == ledgeTop * ppm && it.getX() <= -0.9f * ppm }

        fun planLeft(
            goal: (GameRectangle) -> Boolean,
            candidates: Array<Vector2>,
            touchTarget: GameRectangle? = null
        ) = planner(
            x = 0.1f,
            y = 0f
        ).planWithKicks(
            facing = Facing.LEFT,
            direction = Direction.UP,
            candidates = candidates,
            minLandingY = 0.5f * ppm,
            goal = goal,
            out = plan,
            touchTarget = touchTarget
        )

        it("takes a direct arc before an earlier candidate that climbs") {
            shaft(ledgeTop = 3f)
            val goal = onLedge(3f)
            planLeft(
                goal = goal,
                candidates = gdxArrayOf(slowClimb)
            ) shouldBe true
            planLeft(
                goal = goal,
                candidates = gdxArrayOf(slowClimb, quickClimb)
            ) shouldBe true
            plan.facing shouldBe Facing.LEFT
            plan.worldVelocity shouldBe Vector2(-quickClimb.x * ppm, quickClimb.y * ppm)
        }

        it("takes the quickest climb, in any order of the candidates, also when it starts away from the target") {
            shaft(ledgeTop = 5f)
            val goal = onLedge(5f)
            planLeft(
                goal = goal,
                candidates = gdxArrayOf(slowClimb)
            ) shouldBe true
            listOf(
                gdxArrayOf(slowClimb, quickClimb),
                gdxArrayOf(quickClimb, slowClimb)
            ).forEach { candidates ->
                planLeft(
                    goal = goal,
                    candidates = candidates
                ) shouldBe true
                plan.facing shouldBe Facing.RIGHT
                plan.worldVelocity shouldBe Vector2(quickClimb.x * ppm, quickClimb.y * ppm)
            }
        }

        listOf(36f to true, 48f to false).forEach { (ledgeTop, climbs) ->
            it("stops a climb after 10 s: a ledge $ledgeTop tiles up is in reach: $climbs") {
                shaft(ledgeTop = ledgeTop)
                planLeft(
                    goal = onLedge(ledgeTop),
                    candidates = gdxArrayOf(slowClimb)
                ) shouldBe climbs
            }
        }

        val noLanding: (GameRectangle) -> Boolean = { false }

        fun target(x: Float, y: Float) = GameRectangle(x * ppm, y * ppm, 0.5f * ppm, 0.5f * ppm)

        it("reaches a touch target in the air, with no check of the fall after it") {
            world.block(
                x = -2f,
                y = -1f,
                width = 3f,
                height = 1f
            )
            world.death(
                x = -20f,
                y = -3f,
                width = 40f,
                height = 1f
            )
            val inTheAir = target(
                x = -2f,
                y = 3f
            )
            planLeft(
                goal = noLanding,
                candidates = gdxArrayOf(quickClimb)
            ) shouldBe false
            planLeft(
                goal = noLanding,
                candidates = gdxArrayOf(quickClimb),
                touchTarget = inTheAir
            ) shouldBe true
            plan.worldVelocity shouldBe Vector2(-quickClimb.x * ppm, quickClimb.y * ppm)

            world.death(
                x = -2f,
                y = 2f,
                width = 3f,
                height = 0.2f
            )
            withClue("DEATH before the target") {
                planLeft(
                    goal = noLanding,
                    candidates = gdxArrayOf(quickClimb),
                    touchTarget = inTheAir
                ) shouldBe false
            }
        }

        listOf(6.4f to true, 6.7f to false).forEach { (width, climbs) ->
            it("climbs a shaft $width tiles wide only when each cling is 0.25 tile higher than the last: $climbs") {
                shaft(
                    ledgeTop = 90f,
                    width = width
                )
                planLeft(
                    goal = noLanding,
                    candidates = gdxArrayOf(quickClimb),
                    touchTarget = target(
                        x = -0.2f,
                        y = 5.3f
                    )
                ) shouldBe climbs
            }
        }

        it("reaches a touch target at the end of a chain of kicks") {
            shaft(ledgeTop = 90f)
            val high = target(
                x = 2.5f,
                y = 12f
            )
            planLeft(
                goal = noLanding,
                candidates = gdxArrayOf(slowClimb)
            ) shouldBe false
            planLeft(
                goal = noLanding,
                candidates = gdxArrayOf(slowClimb),
                touchTarget = high
            ) shouldBe true
        }
    }

    describe("planKick") {

        val anyHigherLanding: (GameRectangle) -> Boolean = { it.getY() >= 1f * ppm }

        /** The body falls at the wall face x 3, over a floor at y 0, with a ledge 3 tiles up at the left. */
        fun planKickAt(y: Float, goal: (GameRectangle) -> Boolean = anyHigherLanding) = planner(
            x = 2f,
            y = y
        ).planKick(
            side = Facing.RIGHT,
            direction = Direction.UP,
            localVelocityX = 4f * ppm,
            localVelocityY = -1f * ppm,
            minLandingY = 1f * ppm,
            goal = goal,
            out = plan
        )

        fun room(ledge: Boolean = true) {
            world.block(
                x = -20f,
                y = -1f,
                width = 40f,
                height = 1f
            )
            if (ledge) world.wall(
                x = -20f,
                y = 0f,
                width = 20f,
                height = 3f
            )
            world.wall(
                x = 3f,
                y = 0f,
                width = 1f,
                height = 20f
            )
        }

        it("kicks away from the wall when only the kick reaches the goal") {
            room()
            planKickAt(2f) shouldBe true
            plan.facing shouldBe Facing.LEFT
            plan.worldVelocity shouldBe Vector2(-8f * ppm, 14f * ppm)
        }

        it("gives no kick when no chain reaches the goal") {
            room(ledge = false)
            planKickAt(2f) shouldBe false
        }

        it("gives no kick when the slide down the face still lands on a goal") {
            room()
            world.block(
                x = 2f,
                y = 0f,
                width = 1f,
                height = 1.2f
            )
            planKickAt(2f) shouldBe false
            withClue("the same slide, onto a place that is no goal") {
                planKickAt(
                    y = 2f,
                    goal = { it.getY() == 3f * ppm }
                ) shouldBe true
            }
        }

        listOf(BodyLabel.COLLIDE_DOWN_ONLY, BodyLabel.SLOPE, null).forEach { label ->
            it("gives no kick when the cling would slide onto ground (label=$label)") {
                room()
                world.block(
                    x = 1.5f,
                    y = 0.9f,
                    width = 1.5f,
                    height = 0.5f,
                    label = label
                )
                val ledgeOnly: (GameRectangle) -> Boolean = { it.getY() == 3f * ppm }
                planKickAt(
                    y = 1.6f,
                    goal = ledgeOnly
                ) shouldBe false
                withClue("higher than the slide of the cling") {
                    planKickAt(
                        y = 1.75f,
                        goal = ledgeOnly
                    ) shouldBe true
                }
            }
        }
    }
})
