package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyType
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.blocks.GroundSlope
import com.megaman.maverick.game.entities.contracts.AbstractEnemy
import com.megaman.maverick.game.entities.utils.GravityFrame
import com.megaman.maverick.game.state.Performance
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.addFeetBlock
import com.megaman.maverick.game.world.body.holdSpeedIntoGround
import com.megaman.maverick.game.world.body.isSensing
import com.megaman.maverick.game.world.body.setBodySense
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.shouldBe
import kotlin.math.abs
import kotlin.math.max
import kotlin.reflect.KClass

class BlockSeamWalkTest : DescribeSpec({

    lateinit var rig: MetRig

    afterEach { rig.dispose() }

    fun start(step: Performance = Performance.MEDIUM) {
        rig = MetRig(
            cameraTiles = 120f,
            fixedStep = step.fixedStep
        )
        rig.services.stubDrillTankRegions()
    }

    fun floorWithSeam() {
        rig.block(
            x = -30f,
            y = 0f,
            width = 30f,
            height = 1f
        )
        rig.block(
            x = 0f,
            y = 0f,
            width = 30f,
            height = 1f
        )
    }

    fun <T : AbstractEnemy> spawnWalker(type: KClass<T>, x: Float, y: Float, walk: Float): T {
        rig.placePlayer(
            x = x + walk * 25f,
            y = y
        )
        val enemy = MegaEntityFactory.fetch(type)!!
        enemy.spawn(
            props(
                ConstKeys.ID pairTo 1000,
                ConstKeys.BOUNDS pairTo GameRectangle(
                    x = (x - 0.5f) * MET_PPM,
                    y = y * MET_PPM,
                    width = MET_PPM,
                    height = MET_PPM
                ),
                ConstKeys.POSITION pairTo Vector2(x * MET_PPM, y * MET_PPM),
                ConstKeys.CULL_OUT_OF_BOUNDS pairTo false
            )
        ) shouldBe true
        rig.engine.update(0f)
        when (type) {
            GreenKoopaShell::class, RedKoopaShell::class -> {
                rig.placePlayer(
                    x = x - walk * 0.6f - 0.3f,
                    y = y
                )
                rig.tick()
                rig.placePlayer(
                    x = x - walk * 25f,
                    y = y + 30f
                )
            }
            DrillTankXT::class -> {
                rig.placePlayer(
                    x = x + walk * 2.5f,
                    y = y
                )
                rig.ticksUntil(4f) { enemy.body.physics.velocity.x != 0f } shouldBe true
                rig.placePlayer(
                    x = x + walk * 25f,
                    y = y
                )
            }
        }
        return enemy
    }

    fun centerX(enemy: AbstractEnemy) = (enemy.body.getX() + enemy.body.getWidth() / 2f) / MET_PPM

    fun crossesTheSeam(type: KClass<out AbstractEnemy>, walk: Float): Boolean {
        floorWithSeam()
        val enemy = spawnWalker(
            type = type,
            x = -walk * 2.5f,
            y = 1f,
            walk = walk
        )
        return rig.ticksUntil(12f) { centerX(enemy) * walk > 2.5f }
    }

    describe("a Goomba on two flush blocks") {
        Performance.entries.forEach { step ->
            listOf("left" to -1f, "right" to 1f).forEach { (side, walk) ->
                it("crosses their seam to the $side at $step") {
                    start(step)
                    crossesTheSeam(
                        type = Goomba::class,
                        walk = walk
                    ) shouldBe true
                }
            }
        }

        it("does not sink into its flat floor while it walks") {
            start()
            rig.floor()
            val goomba = spawnWalker(
                type = Goomba::class,
                x = 0f,
                y = 1f,
                walk = -1f
            )
            rig.ticks(0.5f)
            var fastest = 0f
            rig.ticksUntil(2f) {
                fastest = max(fastest, -goomba.body.physics.velocity.y / MET_PPM)
                false
            }
            fastest shouldBeLessThan 0.1f
        }
    }

    describe("two flush blocks") {
        listOf(
            GreenKoopa::class, RedKoopa::class, GreenKoopaShell::class, RedKoopaShell::class, SpikeBot::class,
            RollingBot::class, DrillTankXT::class
        ).forEach { type ->
            it("let a ${type.simpleName} cross their seam to the left") {
                start()
                crossesTheSeam(
                    type = type,
                    walk = -1f
                ) shouldBe true
            }
        }
    }

    describe("a slope") {
        fun slope(highOnRight: Boolean): GroundSlope {
            rig.block(
                x = -30f,
                y = 0f,
                width = 30f,
                height = if (highOnRight) 1f else 3f
            )
            rig.block(
                x = 0f,
                y = 0f,
                width = 8f,
                height = 1f
            )
            rig.block(
                x = 8f,
                y = 0f,
                width = 30f,
                height = if (highOnRight) 3f else 1f
            )
            val slope = GroundSlope(rig.services)
            slope.spawn(
                props(
                    ConstKeys.BOUNDS pairTo GameRectangle(
                        x = 0f,
                        y = MET_PPM,
                        width = 8f * MET_PPM,
                        height = 2f * MET_PPM
                    ),
                    ConstKeys.SIDE pairTo if (highOnRight) ConstKeys.RIGHT else ConstKeys.LEFT
                )
            ) shouldBe true
            return slope
        }

        listOf("left" to -1f, "right" to 1f).forEach { (side, walk) ->
            it("lets a Goomba walk up to the $side over the seam at its foot") {
                start()
                slope(highOnRight = walk > 0f)
                val goomba = spawnWalker(
                    type = Goomba::class,
                    x = 4f - walk * 6f,
                    y = 1f,
                    walk = walk
                )
                rig.ticks(0.1f)
                var lostGround = false
                rig.ticksUntil(6f) {
                    if (!goomba.body.isSensing(BodySense.FEET_ON_GROUND)) lostGround = true
                    (centerX(goomba) - 4f) * walk > 6f
                } shouldBe true
                lostGround shouldBe false
                goomba.body.getY() / MET_PPM shouldBe (3f plusOrMinus 0.01f)
            }
        }

        it("keeps a RollingBot, whose feet are narrow, on the ground from the flat floor to the end of the way down") {
            start()
            slope(highOnRight = false)
            val rollingBot = spawnWalker(
                type = RollingBot::class,
                x = -2f,
                y = 3f,
                walk = 1f
            )
            rig.ticks(0.1f)
            var lostGround = false
            rig.ticksUntil(16f) {
                if (!rollingBot.body.isSensing(BodySense.FEET_ON_GROUND)) lostGround = true
                centerX(rollingBot) > 10f
            } shouldBe true
            lostGround shouldBe false
            rollingBot.body.getY() / MET_PPM shouldBe (1f plusOrMinus 0.01f)
        }
    }

    describe("a body whose feet sense a block that it does not rest on") {
        it("does not hover over the floor after a landing") {
            start(Performance.HIGH)
            rig.floor()
            val goombas = List(6) { index ->
                spawnWalker(
                    type = Goomba::class,
                    x = index * 3f,
                    y = 1.6f + index * 0.137f,
                    walk = -1f
                )
            }
            rig.ticks(0.6f)
            goombas.forEach { goomba ->
                withClue("x=${centerX(goomba)}") {
                    goomba.body.isSensing(BodySense.FEET_ON_GROUND) shouldBe true
                    goomba.body.getY() / MET_PPM shouldBe (1f plusOrMinus 0.002f)
                }
            }
        }

        it("does not hang on the far side of a gap that it falls into") {
            start()
            rig.block(
                x = -30f,
                y = 0f,
                width = 60f,
                height = 1f
            )
            rig.block(
                x = -10f,
                y = 1f,
                width = 10f,
                height = 3f
            )
            rig.block(
                x = 2f,
                y = 1f,
                width = 10f,
                height = 3f
            )
            val shell = spawnWalker(
                type = GreenKoopaShell::class,
                x = -2f,
                y = 4f,
                walk = 1f
            )
            rig.ticksUntil(4f) { shell.body.getY() / MET_PPM < 1.01f } shouldBe true
        }
    }

    describe("holdSpeedIntoGround()") {
        val speed = 3f * MET_PPM

        Direction.entries.forEach { direction ->
            fun heldSpeedIntoGround(gap: Float): Float {
                start()
                fun toWorld(local: GameRectangle) = GravityFrame.toWorld(
                    direction = direction,
                    local = local,
                    out = GameRectangle()
                )
                val floor = toWorld(
                    GameRectangle(
                        x = -3f * MET_PPM,
                        y = -MET_PPM,
                        width = 6f * MET_PPM,
                        height = MET_PPM
                    )
                )
                val body = Body(BodyType.DYNAMIC)
                body.direction = direction
                body.set(
                    toWorld(
                        GameRectangle(
                            x = 0f,
                            y = gap,
                            width = MET_PPM,
                            height = MET_PPM
                        )
                    )
                )
                body.addFeetBlock(
                    rig.block(
                        x = floor.getX() / MET_PPM,
                        y = floor.getY() / MET_PPM,
                        width = floor.getWidth() / MET_PPM,
                        height = floor.getHeight() / MET_PPM
                    )
                )
                body.setBodySense(BodySense.FEET_ON_GROUND, true)
                GravityFrame.velocityToWorld(
                    direction = direction,
                    localX = speed,
                    localY = -MET_PPM,
                    out = body.physics.velocity
                )
                body.holdSpeedIntoGround()
                val local = GravityFrame.velocityToLocal(
                    direction = direction,
                    world = body.physics.velocity,
                    out = Vector2()
                )
                local.x shouldBe speed
                return abs(local.y)
            }

            it("holds no speed into the floor that the body rests on, with gravity $direction") {
                heldSpeedIntoGround(gap = 0f) shouldBe 0f
            }

            it("holds the lateral speed while the body is just over the floor, with gravity $direction") {
                heldSpeedIntoGround(gap = 1f) shouldBe speed
            }
        }
    }
})
