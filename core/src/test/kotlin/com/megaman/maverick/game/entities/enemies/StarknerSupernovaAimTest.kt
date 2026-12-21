package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.math.Intersector
import com.badlogic.gdx.math.Vector2
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.enemies.starkner.starknerSupernovaAim
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe

private const val PPM = ConstVals.PPM.toFloat()

private fun tiles(x: Float, y: Float) = Vector2(x * PPM, y * PPM)

/**
 * The angle of [spot] to [target] in degrees, folded into 0 until 45: 0 when the spot is on a shard line. A diagonal
 * shard line is about 0.011° off 45°, as `MathUtils.cosDeg` and `MathUtils.sinDeg` read a table.
 */
private fun offLine(spot: Vector2, target: Vector2): Float {
    val degrees = Vector2(target).sub(spot).angleDeg()
    val folded = degrees % 45f
    return minOf(folded, 45f - folded)
}

class StarknerSupernovaAimTest : DescribeSpec({

    val anywhere: (Vector2, Vector2) -> Boolean = { _, _ -> true }
    val noBlocks: (Vector2) -> Boolean = { false }

    describe("starknerSupernovaAim") {
        it("moves to a spot on a shard line through the player, at least the min distance off, and hits") {
            val from = tiles(0f, 0f)
            val target = tiles(6f, 2f)
            val out = Vector2()

            val miss = starknerSupernovaAim(
                from = from,
                target = target,
                minDistance = 3f * PPM,
                maxDistance = 7f * PPM,
                canFlyTo = anywhere,
                isShotBlocked = noBlocks,
                out = out
            )

            miss shouldBe 0f
            offLine(out, target) shouldBe (0f plusOrMinus 0.05f)
            (out.dst(target) >= 3f * PPM - 1f) shouldBe true
            (Intersector.distanceSegmentPoint(from, out, target) >= 3f * PPM - 1f) shouldBe true
        }

        it("stays where it is when one of its shards already lines up on the player") {
            val from = tiles(0f, 0f)
            val out = Vector2()

            starknerSupernovaAim(
                from = from,
                target = tiles(4f, 4f),
                minDistance = 3f * PPM,
                maxDistance = 7f * PPM,
                canFlyTo = anywhere,
                isShotBlocked = noBlocks,
                out = out
            ) shouldBe 0f

            out shouldBe from
        }

        it("picks the nearest of the spots that hit") {
            val from = tiles(0f, 1f)
            val target = tiles(5f, 0f)
            val out = Vector2()

            starknerSupernovaAim(
                from = from,
                target = target,
                minDistance = 3f * PPM,
                maxDistance = 7f * PPM,
                canFlyTo = anywhere,
                isShotBlocked = noBlocks,
                out = out
            )

            out.y shouldBe (0f plusOrMinus 0.01f)
            out.x shouldBe (0f plusOrMinus 0.01f)
        }

        it("does not shoot through a wall, and lines up from the open side") {
            val wallMinX = 3f * PPM
            val wallMaxX = 4f * PPM
            val wallTop = 3f * PPM
            val inWall: (Vector2) -> Boolean = { p -> p.x in wallMinX..wallMaxX && p.y <= wallTop }
            val crossesWall: (Vector2, Vector2) -> Boolean = { a, b ->
                (0..20).any { i -> inWall(Vector2(a).lerp(b, i / 20f)) }
            }
            val from = tiles(0f, 1f)
            val target = tiles(7f, 1f)
            val out = Vector2()

            val miss = starknerSupernovaAim(
                from = from,
                target = target,
                minDistance = 3f * PPM,
                maxDistance = 7f * PPM,
                canFlyTo = { a, b -> !crossesWall(a, b) },
                isShotBlocked = inWall,
                out = out
            )

            miss shouldBe 0f
            (out.y > wallTop) shouldBe true
            offLine(out, target) shouldBe (0f plusOrMinus 0.05f)
        }

        it("takes its best shot when no shard can reach the player") {
            val boxed: (Vector2) -> Boolean = { p -> p.dst(tiles(10f, 0f)) in (1.5f * PPM)..(2.5f * PPM) }
            val from = tiles(0f, 0f)
            val out = Vector2()

            val miss = starknerSupernovaAim(
                from = from,
                target = tiles(10f, 0f),
                minDistance = 3f * PPM,
                maxDistance = 7f * PPM,
                canFlyTo = anywhere,
                isShotBlocked = boxed,
                out = out
            )

            (miss > Starkner.SUPERNOVA_AIM_HIT_RADIUS * PPM) shouldBe true
            (miss < 3f * PPM) shouldBe true
        }
    }
})
