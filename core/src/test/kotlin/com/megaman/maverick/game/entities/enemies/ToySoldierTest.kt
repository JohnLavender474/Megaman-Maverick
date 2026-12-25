package com.megaman.maverick.game.entities.enemies

import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.blocks.ConveyorBelt
import com.megaman.maverick.game.entities.projectiles.ToyCork
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.shouldBe

class ToySoldierTest : DescribeSpec({

    lateinit var rig: MetRig

    beforeEach { rig = MetRig() }

    afterEach { rig.dispose() }

    fun corks() = rig.liveOf<ToyCork>(ToyCork.TAG)

    describe("the march of a ToySoldier") {
        it("turns at each ledge of its platform and never leaves it") {
            rig.block(
                x = -3f,
                y = 0f,
                width = 6f,
                height = 1f
            )
            rig.placePlayer(20f, 1f)
            val soldier = rig.spawnEnemy<ToySoldier>(
                x = 0f,
                y = 1f
            )
            var turns = 0
            var last = soldier.facing
            var lowest = Float.MAX_VALUE
            rig.ticksUntil(12f) {
                if (soldier.facing != last) turns++
                last = soldier.facing
                lowest = minOf(lowest, soldier.body.getY() / MET_PPM)
                false
            }
            turns shouldBe 4
            lowest shouldBeGreaterThan 0.9f
        }

        it("turns at a wall and at spikes") {
            rig.floor()
            rig.block(
                x = 3f,
                y = 1f,
                width = 1f,
                height = 2f
            )
            rig.death(
                x = -4f,
                y = 1f,
                width = 1f,
                height = 0.5f
            )
            rig.placePlayer(20f, 1f)
            val soldier = rig.spawnEnemy<ToySoldier>(
                x = 0f,
                y = 1f
            )
            rig.ticksUntil(4f) { soldier.facing == Facing.LEFT } shouldBe true
            soldier.centerX() shouldBeLessThan 3f
            rig.ticksUntil(6f) { soldier.facing == Facing.RIGHT } shouldBe true
            soldier.centerX() shouldBeGreaterThan -3f
        }

        it("is not carried off its place by a conveyor belt while it aims and shoots") {
            ConveyorBelt(rig.services).spawn(
                props(
                    ConstKeys.BOUNDS pairTo GameRectangle(-3f * MET_PPM, 0f, 6f * MET_PPM, MET_PPM),
                    ConstKeys.LEFT pairTo true
                )
            ) shouldBe true
            rig.placePlayer(5f, 1f)
            val soldier = rig.spawnEnemy<ToySoldier>(
                x = 0f,
                y = 1f
            )
            rig.ticksUntil(1f) { soldier.animationKey(ToySoldier.TAG) == "aim" } shouldBe true
            val x = soldier.centerX()
            rig.ticks(1f)
            soldier.centerX() shouldBe (x plusOrMinus 0.05f)
        }
    }

    describe("the shot of a ToySoldier") {
        it("stands and aims before the first of 2 corks, then marches on") {
            rig.floor()
            rig.placePlayer(6f, 1f)
            val soldier = rig.spawnEnemy<ToySoldier>(
                x = 0f,
                y = 1f
            )
            rig.ticksUntil(1f) { soldier.animationKey(ToySoldier.TAG) == "aim" } shouldBe true
            val aimStart = rig.time
            rig.ticksUntil(2f) { !corks().isEmpty() } shouldBe true
            rig.time - aimStart shouldBeGreaterThan ToySoldier.AIM_DURATION - 0.02f
            soldier.body.physics.velocity.x shouldBe 0f
            corks().first().body.physics.velocity.x shouldBeGreaterThan 0f
            corks().first().body.physics.velocity.y shouldBe 0f
            val seen = corks().toMutableSet()
            rig.ticksUntil(1.5f) {
                seen.addAll(corks())
                soldier.animationKey(ToySoldier.TAG) == "march"
            } shouldBe true
            seen.size shouldBe 2
        }

        it("does not come for a player behind it, far above it or behind a wall") {
            rig.floor()
            rig.block(
                x = 4f,
                y = 1f,
                width = 1f,
                height = 3f
            )
            listOf(-5f to 1f, 3f to 4f, 6f to 1f).forEach { (x, y) ->
                rig.placePlayer(20f, 1f)
                val soldier = rig.spawnEnemy<ToySoldier>(
                    x = 0f,
                    y = 1f
                )
                rig.placePlayer(x, y)
                rig.ticksUntil(1f) { soldier.animationKey(ToySoldier.TAG) == "aim" } shouldBe false
                soldier.destroy()
                rig.tick()
            }
        }
    }
})
