package com.megaman.maverick.game.entities.enemies

import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.body
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.world.body.FixtureType
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.ints.shouldBeLessThan
import io.kotest.matchers.shouldBe

private const val REST_TIME = 0.1f
private const val SHOOT_TIME = 1.45f

private const val SMALL_NEAR = 0.225f
private const val SMALL_FAR = 0.475f
private const val LARGE_NEAR = 0.125f
private const val LARGE_FAR = 1.625f

/** The canon spawns in the tile (0, 0): its base is on the tile edge opposite to its direction. */
class PopupCanonDirectionTest : DescribeSpec({

    lateinit var rig: MetRig

    beforeEach { rig = MetRig() }

    afterEach { rig.dispose() }

    fun spawn(direction: Direction, canon: PopupCanon = MegaEntityFactory.fetch(PopupCanon::class)!!): PopupCanon {
        canon.spawn(
            props(
                ConstKeys.BOUNDS pairTo GameRectangle(
                    x = 0f,
                    y = 0f,
                    width = MET_PPM,
                    height = MET_PPM
                ),
                ConstKeys.DIRECTION pairTo direction.name.lowercase(),
                ConstKeys.CULL_OUT_OF_BOUNDS pairTo false,
                ConstKeys.CULL_EVENTS pairTo false
            )
        ) shouldBe true
        rig.engine.update(0f)
        return canon
    }

    fun PopupCanon.checkHitBox(type: FixtureType, near: Float, far: Float, cross: Float) {
        val box = body.fixtures.get(type).first().getShape()
        val minX = box.getX() / MET_PPM
        val maxX = box.getMaxX() / MET_PPM
        val minY = box.getY() / MET_PPM
        val maxY = box.getMaxY() / MET_PPM
        val crossMin = 0.5f - cross / 2f
        val crossMax = 0.5f + cross / 2f
        val expected = when (direction) {
            Direction.UP -> floatArrayOf(crossMin, crossMax, near, far)
            Direction.DOWN -> floatArrayOf(crossMin, crossMax, 1f - far, 1f - near)
            Direction.LEFT -> floatArrayOf(1f - far, 1f - near, crossMin, crossMax)
            Direction.RIGHT -> floatArrayOf(near, far, crossMin, crossMax)
        }
        minX shouldBe (expected[0] plusOrMinus 0.001f)
        maxX shouldBe (expected[1] plusOrMinus 0.001f)
        minY shouldBe (expected[2] plusOrMinus 0.001f)
        maxY shouldBe (expected[3] plusOrMinus 0.001f)
    }

    fun PopupCanon.checkHitBoxes(near: Float, far: Float) {
        checkHitBox(
            type = FixtureType.DAMAGER,
            near = near,
            far = far,
            cross = 1.15f
        )
        checkHitBox(
            type = FixtureType.DAMAGEABLE,
            near = near,
            far = far,
            cross = 1.25f
        )
    }

    describe("the hit boxes of a PopupCanon") {
        Direction.entries.forEach { direction ->
            it("grow from the base of a canon that points $direction") {
                val canon = spawn(direction)
                rig.ticks(REST_TIME)
                canon.checkHitBoxes(SMALL_NEAR, SMALL_FAR)
                rig.ticks(SHOOT_TIME - REST_TIME)
                canon.checkHitBoxes(LARGE_NEAR, LARGE_FAR)
            }
        }

        it("are upright again when a sideways canon spawns a second time pointing up") {
            val canon = spawn(Direction.LEFT)
            rig.ticks(REST_TIME)
            canon.destroy()
            rig.engine.update(0f)
            spawn(
                direction = Direction.UP,
                canon = canon
            )
            rig.ticks(REST_TIME)
            canon.checkHitBoxes(SMALL_NEAR, SMALL_FAR)
        }
    }

    describe("a shot at a lowered PopupCanon on a ceiling") {
        fun shootAtHeight(y: Float): PopupCanon {
            val canon = spawn(Direction.DOWN)
            rig.bullet(x = -2f, y = y)
            rig.ticks(0.4f)
            return canon
        }

        it("damages it at the height of its base") {
            val canon = shootAtHeight(0.65f)
            canon.getCurrentHealth() shouldBeLessThan canon.getMaxHealth()
        }

        it("passes under it") {
            val canon = shootAtHeight(-0.4f)
            canon.getCurrentHealth() shouldBe canon.getMaxHealth()
        }
    }
})
