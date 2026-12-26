package com.megaman.maverick.game.entities.projectiles

import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion
import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.body
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.blocks.AbstractBlock
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.entities.blocks.BossArenaWall
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.T
import com.megaman.maverick.game.testTexture
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe

private const val STEP = 1f / 150f
private const val SURFACE_DISTANCE = 4f * T
private const val CUBE_SPEED = 12f * T

class WilyMechCubeTest : DescribeSpec({

    lateinit var world: ProjectileTestWorld

    beforeEach {
        val region = AtlasRegion(testTexture(), 0, 0, 64, 16)
        world = ProjectileTestWorld(
            fixedStep = STEP,
            viewSize = 64f,
            playerX = 20f
        ) { region }
    }

    afterEach { world.dispose() }

    /** A block of 2 tiles thickness whose near face is [SURFACE_DISTANCE] from the origin, to the side [direction]. */
    fun surface(block: Block, direction: Direction) {
        val across = 16f * T
        val depth = 2f * T
        block.spawn(
            props(ConstKeys.BOUNDS pairTo when (direction) {
                Direction.DOWN -> GameRectangle(
                    x = -across / 2f,
                    y = -SURFACE_DISTANCE - depth,
                    width = across,
                    height = depth
                )
                Direction.UP -> GameRectangle(
                    x = -across / 2f,
                    y = SURFACE_DISTANCE,
                    width = across,
                    height = depth
                )
                Direction.LEFT -> GameRectangle(
                    x = -SURFACE_DISTANCE - depth,
                    y = -across / 2f,
                    width = depth,
                    height = across
                )
                Direction.RIGHT -> GameRectangle(
                    x = SURFACE_DISTANCE,
                    y = -across / 2f,
                    width = depth,
                    height = across
                )
            })
        ) shouldBe true
    }

    fun cube(): WilyMechCube {
        val cube = MegaEntityFactory.fetch(WilyMechCube::class)!!
        cube.spawn(
            props(
                ConstKeys.POSITION pairTo Vector2(),
                ConstKeys.ORIGIN pairTo Vector2(),
                ConstKeys.DELAY pairTo 0f,
                ConstKeys.PLAYER pairTo world.player,
                ConstKeys.SPEED pairTo CUBE_SPEED,
                ConstKeys.START pairTo 0f,
                ConstKeys.DURATION pairTo 0f,
                ConstKeys.ROOM pairTo GameRectangle(
                    x = -20f * T,
                    y = -20f * T,
                    width = 40f * T,
                    height = 40f * T
                )
            )
        ) shouldBe true
        return cube
    }

    for ((name, direction, newBlock) in listOf<Triple<String, Direction, () -> Block>>(
        Triple("the floor", Direction.DOWN) { Block(world.services) },
        Triple("the ceiling, which lets shots pass", Direction.UP) { AbstractBlock(world.services) },
        Triple("the left arena wall, which lets shots pass", Direction.LEFT) { BossArenaWall(world.services) },
        Triple("the right arena wall, which lets shots pass", Direction.RIGHT) { BossArenaWall(world.services) }
    )) it("a cube breaks where it touches $name, and hurts nobody from then on") {
        surface(
            block = newBlock(),
            direction = direction
        )
        val away = when (direction) {
            Direction.DOWN -> Vector2(0f, -1f)
            Direction.UP -> Vector2(0f, 1f)
            Direction.LEFT -> Vector2(-1f, 0f)
            Direction.RIGHT -> Vector2(1f, 0f)
        }
        world.player.body.setCenter(Vector2(away).scl(12f * T))
        world.step(2)
        val cube = cube()
        var steps = 0
        while (cube.state != WilyMechCubeState.BREAKING && steps < 300) {
            world.step()
            steps++
        }
        cube.state shouldBe WilyMechCubeState.BREAKING
        val center = cube.body.getCenter(Vector2())
        center.dot(away) shouldBe (SURFACE_DISTANCE - cube.body.getWidth() / 2f plusOrMinus 1f)
        cube.canDamage(world.player) shouldBe false
        world.step()
        cube.body.getCenter(Vector2()) shouldBe center
    }
})
