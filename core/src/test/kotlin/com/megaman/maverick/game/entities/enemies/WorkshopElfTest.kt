package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.math.Vector2
import com.megaman.maverick.game.entities.projectiles.ElfHammer
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.shouldBe
import kotlin.math.abs

class WorkshopElfTest : DescribeSpec({

    lateinit var rig: MetRig

    beforeEach { rig = MetRig() }

    afterEach { rig.dispose() }

    describe("the run of a WorkshopElf") {
        it("holds its distance to the player") {
            rig.floor()
            rig.placePlayer(-10f, 1f)
            val elf = rig.spawnEnemy<WorkshopElf>(
                x = 0f,
                y = 1f
            )
            rig.ticksUntil(6f) { abs(elf.centerX() + 9.5f) < 6f } shouldBe true
            rig.placePlayer(elf.centerX() - 1.5f, 1f)
            val playerX = elf.centerX() - 1f
            rig.ticksUntil(6f) { abs(elf.centerX() - playerX) > 4f } shouldBe true
        }

        listOf(-1f, 1f).forEach { side ->
            it("does not run off a ledge when the player is on side $side") {
                rig.block(
                    x = -3f,
                    y = 0f,
                    width = 6f,
                    height = 1f
                )
                val elf = rig.spawnEnemy<WorkshopElf>(
                    x = 0f,
                    y = 1f
                )
                var lowest = Float.MAX_VALUE
                rig.placePlayer(side * 16f, 1f)
                rig.ticksUntil(6f) {
                    lowest = minOf(lowest, elf.body.getY() / MET_PPM)
                    false
                }
                rig.placePlayer(side * 0.5f, 1.5f)
                rig.ticksUntil(6f) {
                    lowest = minOf(lowest, elf.body.getY() / MET_PPM)
                    false
                }
                lowest shouldBeGreaterThan 0.9f
                abs(elf.centerX()) shouldBeLessThan 3f
            }
        }

        it("does not climb a wall that it runs into away from the player") {
            rig.floor()
            rig.block(
                x = 3f,
                y = 1f,
                width = 1f,
                height = 10f
            )
            rig.block(
                x = -1f,
                y = 6f,
                width = 4f,
                height = 1f
            )
            val elf = rig.spawnEnemy<WorkshopElf>(
                x = 1.5f,
                y = 1f
            )
            rig.placePlayer(0f, 1f)
            var highest = 0f
            rig.ticksUntil(6f) {
                highest = maxOf(highest, elf.body.getY() / MET_PPM)
                false
            }
            elf.centerX() shouldBeGreaterThan 2f
            highest shouldBeLessThan 1.1f
        }

        it("jumps over a pit of 3 tiles to come closer, and lands on the far side") {
            rig.block(
                x = -20f,
                y = 0f,
                width = 20f,
                height = 1f
            )
            rig.block(
                x = 3f,
                y = 0f,
                width = 20f,
                height = 1f
            )
            rig.placePlayer(12f, 1f)
            val elf = rig.spawnEnemy<WorkshopElf>(
                x = -3f,
                y = 1f
            )
            var lowest = Float.MAX_VALUE
            rig.ticksUntil(8f) {
                lowest = minOf(lowest, elf.body.getY() / MET_PPM)
                elf.centerX() > 3.5f && elf.animationKey(WorkshopElf.TAG) == "stand"
            } shouldBe true
            lowest shouldBeGreaterThan 0.9f
        }
    }

    describe("the throw of a WorkshopElf") {
        listOf(-5f to 1f, 5f to 1f, 5f to 4f).forEach { (x, y) ->
            it("sends a hammer to the place of the player at the throw ($x, $y)") {
                rig.floor()
                rig.placePlayer(x, y)
                val target = rig.playerBody.getCenter(Vector2())
                rig.spawnEnemy<WorkshopElf>(
                    x = 0f,
                    y = 1f
                )
                rig.ticksUntil(2f) { !rig.liveOf<ElfHammer>(ElfHammer.TAG).isEmpty() } shouldBe true
                val hammer = rig.liveOf<ElfHammer>(ElfHammer.TAG).first()
                rig.placePlayer(-25f, 1f)
                var nearest = Float.MAX_VALUE
                rig.ticksUntil(1.5f) {
                    if (hammer.existenceState.liveNow) nearest = minOf(
                        nearest,
                        hammer.body.getCenter(Vector2()).dst(target) / MET_PPM
                    )
                    !hammer.existenceState.liveNow
                }
                nearest shouldBeLessThan 0.6f
            }
        }
    }
})
