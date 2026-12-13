package com.megaman.maverick.game.entities.enemies

import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.entities.body
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.isSensing
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe

private const val WALK_SPEED = 2.5f

private fun TurnedScene.build(withWall: Boolean): SuctionRoller {
    block(
        localX = -10f,
        localY = -1f,
        width = 20f,
        height = 1f
    )
    if (withWall) block(
        localX = -5f,
        localY = 0f,
        width = 1f,
        height = 6f
    )
    if (direction != Direction.UP) gravityZone(
        localX = -12f,
        localY = -3f,
        width = 24f,
        height = 13f
    )
    player(
        localX = -15f,
        localY = 0.5f
    )
    return roller(
        localCenterX = 0f,
        localCenterY = 1.5f
    )
}

private fun MetRig.landed(roller: SuctionRoller) = ticksUntil(3f) { roller.body.isSensing(BodySense.FEET_ON_GROUND) }

class SuctionRollerGravityTest : DescribeSpec({

    lateinit var rig: MetRig

    beforeEach { rig = MetRig() }

    afterEach { rig.dispose() }

    describe("a SuctionRoller in a gravity direction") {
        for (direction in Direction.entries) {
            it("falls to its floor, lands and walks along it toward the player: $direction") {
                val scene = TurnedScene(
                    rig = rig,
                    direction = direction
                )
                val roller = scene.build(withWall = false)

                rig.landed(roller).shouldBeTrue()
                roller.direction shouldBe direction
                rig.tick()
                roller.facing shouldBe Facing.LEFT
                val start = scene.local(roller)
                withClue("rests on the floor") { start.y shouldBe (0.5f plusOrMinus 0.05f) }

                rig.ticks(1f)

                val end = scene.local(roller)
                withClue("walks along the floor toward the player") {
                    (end.x - start.x) shouldBe (-WALK_SPEED plusOrMinus 0.2f)
                }
                withClue("stays on the floor") { end.y shouldBe (0.5f plusOrMinus 0.05f) }
                roller.body.isSensing(BodySense.FEET_ON_GROUND).shouldBeTrue()
                withClue("the sprite turns with gravity") { roller.sprite().rotation shouldBe direction.rotation }
            }

            it("climbs a wall away from its floor: $direction") {
                val scene = TurnedScene(
                    rig = rig,
                    direction = direction
                )
                val roller = scene.build(withWall = true)
                rig.landed(roller).shouldBeTrue()

                rig.ticksUntil(5f) { scene.local(roller).y > 3f }.shouldBeTrue()

                val climbing = scene.local(roller)
                withClue("holds on to the wall") { climbing.x shouldBe (-3.5f plusOrMinus 0.1f) }
                roller.direction shouldBe direction
                withClue("the sprite lies on the wall") {
                    roller.sprite().rotation shouldBe direction.rotation - 90f
                }
            }
        }
    }
})
