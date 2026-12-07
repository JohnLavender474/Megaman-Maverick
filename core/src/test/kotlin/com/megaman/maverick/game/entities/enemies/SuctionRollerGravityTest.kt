package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.body
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.special.GravityChange
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.isSensing
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import kotlin.math.abs

private const val ORIGIN_X = 0f
private const val ORIGIN_Y = 0f
private const val WALK_SPEED = 2.5f

private class TurnedScene(val rig: MetRig, val direction: Direction) {

    fun toWorld(localX: Float, localY: Float): Vector2 = when (direction) {
        Direction.UP -> Vector2(localX, localY)
        Direction.LEFT -> Vector2(-localY, localX)
        Direction.DOWN -> Vector2(-localX, -localY)
        Direction.RIGHT -> Vector2(localY, -localX)
    }.add(ORIGIN_X, ORIGIN_Y)

    fun toLocal(world: Vector2): Vector2 {
        val x = world.x - ORIGIN_X
        val y = world.y - ORIGIN_Y
        return when (direction) {
            Direction.UP -> Vector2(x, y)
            Direction.LEFT -> Vector2(y, -x)
            Direction.DOWN -> Vector2(-x, -y)
            Direction.RIGHT -> Vector2(-y, x)
        }
    }

    fun worldRect(localX: Float, localY: Float, width: Float, height: Float): GameRectangle {
        val a = toWorld(
            localX = localX,
            localY = localY
        )
        val b = toWorld(
            localX = localX + width,
            localY = localY + height
        )
        return GameRectangle(
            x = minOf(a.x, b.x),
            y = minOf(a.y, b.y),
            width = abs(b.x - a.x),
            height = abs(b.y - a.y)
        )
    }

    fun block(localX: Float, localY: Float, width: Float, height: Float) {
        val rect = worldRect(
            localX = localX,
            localY = localY,
            width = width,
            height = height
        )
        rig.block(
            x = rect.getX(),
            y = rect.getY(),
            width = rect.getWidth(),
            height = rect.getHeight()
        )
    }

    fun gravityZone(localX: Float, localY: Float, width: Float, height: Float) {
        val rect = worldRect(
            localX = localX,
            localY = localY,
            width = width,
            height = height
        )
        val bounds = GameRectangle(
            x = rect.getX() * MET_PPM,
            y = rect.getY() * MET_PPM,
            width = rect.getWidth() * MET_PPM,
            height = rect.getHeight() * MET_PPM
        )
        GravityChange(rig.services).spawn(
            props(
                ConstKeys.BOUNDS pairTo bounds,
                ConstKeys.DIRECTION pairTo direction,
                ConstKeys.CULL pairTo false
            )
        )
    }

    fun player(localX: Float, localY: Float) {
        val world = toWorld(
            localX = localX,
            localY = localY
        )
        rig.placePlayer(
            x = world.x,
            y = world.y
        )
    }

    fun roller(localCenterX: Float, localCenterY: Float): SuctionRoller {
        val center = toWorld(
            localX = localCenterX,
            localY = localCenterY
        ).scl(MET_PPM)
        val bounds = GameRectangle().setSize(MET_PPM).setCenter(center)
        val roller = MegaEntityFactory.fetch(SuctionRoller::class)!!
        roller.spawn(
            props(
                ConstKeys.BOUNDS pairTo bounds,
                ConstKeys.CULL_OUT_OF_BOUNDS pairTo false,
                ConstKeys.CULL_EVENTS pairTo false
            )
        ) shouldBe true
        rig.engine.update(0f)
        return roller
    }

    fun local(roller: SuctionRoller) = toLocal(roller.body.getCenter(Vector2()).scl(1f / MET_PPM))
}

private fun SuctionRoller.sprite(): GameSprite = getComponent(SpritesComponent::class)!!.let {
    it.preProcess(MET_DELTA)
    it.sprites.get(SuctionRoller.TAG)
}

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
