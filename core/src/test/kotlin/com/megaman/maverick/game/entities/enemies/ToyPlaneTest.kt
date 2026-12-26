package com.megaman.maverick.game.entities.enemies

import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.entities.explosions.Explosion
import com.megaman.maverick.game.entities.projectiles.ToyPlaneBomb
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import kotlin.math.abs

class ToyPlaneTest : DescribeSpec({

    lateinit var rig: MetRig

    beforeEach { rig = MetRig() }

    afterEach { rig.dispose() }

    fun bombs() = rig.liveOf<ToyPlaneBomb>(ToyPlaneBomb.TAG)

    describe("a ToyPlane") {
        listOf(-12f to Facing.RIGHT, 12f to Facing.LEFT).forEach { (x, facing) ->
            it("turns to the player at spawn and flies on past him from x=$x") {
                rig.floor()
                rig.placePlayer(0f, 1f)
                val plane = rig.spawnEnemy<ToyPlane>(
                    x = x,
                    y = 6f
                )
                plane.facing shouldBe facing
                var highestSwing = 0f
                rig.ticksUntil(5f) {
                    highestSwing = maxOf(highestSwing, abs(plane.body.getY() / MET_PPM + 0.375f - 6.5f))
                    false
                }
                plane.facing shouldBe facing
                plane.centerX() * facing.value shouldBeGreaterThan 8f
                highestSwing shouldBe (0.375f plusOrMinus 0.02f)
            }
        }

        it("drops one bomb above the player and no second one when it comes above him again") {
            rig.floor()
            rig.placePlayer(0f, 1f)
            val plane = rig.spawnEnemy<ToyPlane>(
                x = -6f,
                y = 7f
            )
            var spawned = 0
            var live = 0
            var nextMove = 0f
            rig.ticksUntil(4f) {
                val now = bombs().size
                spawned += maxOf(0, now - live)
                live = now
                if (spawned > 0 && rig.time >= nextMove) {
                    rig.placePlayer(plane.centerX() + 1f, 1f)
                    nextMove = rig.time + 0.6f
                }
                false
            }
            spawned shouldBe 1
        }

        it("drops no bomb when the player is above it") {
            rig.floor()
            rig.placePlayer(0f, 10f)
            rig.spawnEnemy<ToyPlane>(
                x = -6f,
                y = 4f
            )
            rig.ticksUntil(3f) { !bombs().isEmpty() } shouldBe false
        }

        it("drops a bomb that blasts at the place of the player") {
            rig.floor()
            rig.placePlayer(0f, 1f)
            rig.spawnEnemy<ToyPlane>(
                x = -5f,
                y = 7f
            )
            rig.ticksUntil(4f) { !rig.liveOf<Explosion>(Explosion.TAG).isEmpty() } shouldBe true
            val blast = rig.liveOf<Explosion>(Explosion.TAG).first()
            blast.body.getBounds(GameRectangle()).overlaps(rig.playerBody.getBounds(GameRectangle())) shouldBe true
        }
    }
})
