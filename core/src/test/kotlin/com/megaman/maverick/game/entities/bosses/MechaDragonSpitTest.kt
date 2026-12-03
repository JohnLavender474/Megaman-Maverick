package com.megaman.maverick.game.entities.bosses

import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.world.body.BodyComponent
import com.megaman.maverick.game.entities.projectiles.SpitFireball
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe
import kotlin.math.abs
import kotlin.math.roundToInt

private const val STEP = 11.25f
private const val DIRECTIONS = 32
private const val SPEED_TILES = 10f
private const val MAX_SECONDS = 5f
private const val AIM_LIMIT = 75f
private const val PLAYER_RUN_SPEED = 6f
private const val MIN_GAP_STEPS = 2

class MechaDragonSpitTest : DescribeSpec({

    lateinit var dragon: MechaDragonRig

    beforeEach { dragon = MechaDragonRig() }

    afterEach { dragon.dispose() }

    fun fireballs() = dragon.rig.spawned.filterIsInstance<SpitFireball>()

    fun velocityOf(fireball: SpitFireball) = fireball.getComponent(BodyComponent::class)!!.body.physics.velocity

    fun directionIndex(fireball: SpitFireball) = (velocityOf(fireball).angleDeg() / STEP).roundToInt() % DIRECTIONS

    fun volley(facing: Facing, health: Int, playerX: Float, playerY: Float, playerVelX: Float = 0f): List<SpitFireball> {
        if (facing == Facing.RIGHT) dragon.spawn(DRAGON_LEFT_X)
        else dragon.spawn(DRAGON_RIGHT_X, firstTargetX = DRAGON_RIGHT_X - 0.01f)
        dragon.boss.facing shouldBe facing
        dragon.boss.setHealth(health)
        var time = 0f
        while (fireballs().isEmpty() && time < MAX_SECONDS) {
            dragon.rig.playerBody.setCenter(playerX * BOSS_RIG_PPM, playerY * BOSS_RIG_PPM)
            dragon.rig.playerBody.physics.velocity.set(playerVelX * BOSS_RIG_PPM, 0f)
            dragon.tick()
            time += dragon.rig.step
        }
        dragon.rig.processSpawns()
        return fireballs()
    }

    fun expectValid(facing: Facing, fireballs: List<SpitFireball>, count: Int) {
        fireballs.size shouldBe count
        val sideAngle = if (facing == Facing.RIGHT) 0f else 180f
        fireballs.forEach { fireball ->
            val velocity = velocityOf(fireball)
            val angle = velocity.angleDeg()
            withClue("angle $angle") {
                velocity.len() shouldBe (SPEED_TILES * BOSS_RIG_PPM plusOrMinus 0.01f)
                (angle / STEP) shouldBe ((angle / STEP).roundToInt().toFloat() plusOrMinus 0.001f)
                var fromSide = abs(angle - sideAngle) % 360f
                if (fromSide > 180f) fromSide = 360f - fromSide
                fromSide shouldBeLessThanOrEqual AIM_LIMIT + STEP / 2f
            }
        }
    }

    fun expectSpread(facing: Facing, fireballs: List<SpitFireball>) {
        val sideIndex = if (facing == Facing.RIGHT) 0 else DIRECTIONS / 2
        val fromSide = fireballs
            .map { (directionIndex(it) - sideIndex + DIRECTIONS + DIRECTIONS / 2) % DIRECTIONS - DIRECTIONS / 2 }
            .sorted()
        withClue("steps from the side $fromSide") {
            fromSide.zipWithNext().forEach { (low, high) -> (high - low >= MIN_GAP_STEPS) shouldBe true }
        }
    }

    describe("MechaDragon spitFireballs()") {
        listOf(Facing.RIGHT, Facing.LEFT).forEach { facing ->
            val playerX = DRAGON_ROOM_CENTER_X
            val runVelX = if (facing == Facing.RIGHT) PLAYER_RUN_SPEED else -PLAYER_RUN_SPEED

            it("facing $facing, above half health: 1 fireball in the aim limits") {
                expectValid(facing, volley(facing, 30, playerX, 3f), 1)
            }

            it("facing $facing, at half health: 2 fireballs; at a still player, they are spread apart") {
                val fireballs = volley(facing, 15, playerX, 3f)
                expectValid(facing, fireballs, 2)
                expectSpread(facing, fireballs)
            }

            it("facing $facing, at a quarter health or less: 3 fireballs in the aim limits") {
                val fireballs = volley(facing, 7, playerX, 3f)
                expectValid(facing, fireballs, 3)
                expectSpread(facing, fireballs)
            }

            it("facing $facing, at a running player: 3 fireballs spread apart") {
                val fireballs = volley(facing, 7, playerX, 3f, runVelX)
                expectValid(facing, fireballs, 3)
                expectSpread(facing, fireballs)
            }

            it("facing $facing, with the aim clamped at the limit angle: 3 fireballs in the aim limits") {
                val x = if (facing == Facing.RIGHT) DRAGON_LEFT_X + 3f else DRAGON_RIGHT_X - 3f
                val fireballs = volley(facing, 7, x, 1f)
                expectValid(facing, fireballs, 3)
                expectSpread(facing, fireballs)
            }
        }
    }
})
