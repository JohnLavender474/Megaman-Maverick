package com.megaman.maverick.game.entities.bosses

import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.world.body.BodyComponent
import com.megaman.maverick.game.entities.projectiles.SpitFireball
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import kotlin.math.roundToInt

private const val STEP = 11.25f
private const val DIRECTIONS = 32
private const val SPEED_TILES = 10f
private const val MAX_SECONDS = 5f

class MechaDragonSpitTest : DescribeSpec({

    lateinit var dragon: MechaDragonRig

    beforeEach { dragon = MechaDragonRig() }

    afterEach { dragon.dispose() }

    fun fireballs() = dragon.rig.spawned.filterIsInstance<SpitFireball>()

    fun directionIndex(fireball: SpitFireball): Int {
        val angle = fireball.getComponent(BodyComponent::class)!!.body.physics.velocity.angleDeg()
        return (angle / STEP).roundToInt() % DIRECTIONS
    }

    fun volley(facing: Facing, health: Int, playerX: Float, playerY: Float): List<SpitFireball> {
        if (facing == Facing.RIGHT) dragon.spawn(DRAGON_LEFT_X)
        else dragon.spawn(DRAGON_RIGHT_X, firstTargetX = DRAGON_RIGHT_X - 0.01f)
        dragon.boss.facing shouldBe facing
        dragon.boss.setHealth(health)
        dragon.rig.playerBody.setCenter(playerX * BOSS_RIG_PPM, playerY * BOSS_RIG_PPM)
        var time = 0f
        while (fireballs().isEmpty() && time < MAX_SECONDS) {
            dragon.tick()
            time += dragon.rig.step
        }
        dragon.rig.processSpawns()
        return fireballs()
    }

    fun expectAdjacent(fireballs: List<SpitFireball>, count: Int) {
        fireballs.size shouldBe count
        val indexes = fireballs.map { directionIndex(it) }
        withClue("direction indexes $indexes") {
            indexes.toSet().size shouldBe count
            val sorted = indexes.sorted()
            (1 until sorted.size).forEach { i -> (sorted[i] - sorted[i - 1]) shouldBe 1 }
        }
        fireballs.forEach { fireball ->
            val velocity = fireball.getComponent(BodyComponent::class)!!.body.physics.velocity
            velocity.len() shouldBe (SPEED_TILES * BOSS_RIG_PPM plusOrMinus 0.01f)
            (velocity.angleDeg() / STEP) shouldBe ((velocity.angleDeg() / STEP).roundToInt().toFloat() plusOrMinus 0.001f)
        }
    }

    describe("MechaDragon spitFireballs()") {
        listOf(Facing.RIGHT, Facing.LEFT).forEach { facing ->
            val playerX = DRAGON_ROOM_CENTER_X
            it("facing $facing, above half health: 1 fireball on a snapped direction") {
                expectAdjacent(volley(facing, 30, playerX, 3f), 1)
            }

            it("facing $facing, at half health: 2 fireballs in snapped directions 1 step apart") {
                expectAdjacent(volley(facing, 15, playerX, 3f), 2)
            }

            it("facing $facing, at a quarter health or less: 3 fireballs in snapped directions 1 step apart") {
                expectAdjacent(volley(facing, 7, playerX, 3f), 3)
            }

            it("facing $facing, with the aim clamped at the limit angle: 3 fireballs 1 step apart") {
                val x = if (facing == Facing.RIGHT) DRAGON_LEFT_X + 3f else DRAGON_RIGHT_X - 3f
                expectAdjacent(volley(facing, 7, x, 1f), 3)
            }
        }
    }
})
