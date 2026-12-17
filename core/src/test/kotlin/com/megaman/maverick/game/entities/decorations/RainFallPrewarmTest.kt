package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.blocks.Block
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class RainFallPrewarmTest : DescribeSpec({

    lateinit var world: PrewarmTestWorld

    fun startWorld(roomY: Float, roomHeight: Float) {
        world = PrewarmTestWorld(
            roomName = "room1",
            roomX = 0f,
            roomY = roomY,
            roomWidth = 30f,
            roomHeight = roomHeight,
            playerCenter = Vector2(12f, 5f),
            withWorld = true
        )
    }

    fun spawnRainFall() {
        val rainFall = MegaEntityFactory.fetch(RainFall::class)!!
        rainFall.spawn(
            props(
                ConstKeys.BOUNDS pairTo GameRectangle(0f, 0f, 30f * PREWARM_PPM, 20f * PREWARM_PPM),
                "${ConstKeys.SPAWN}_1" pairTo RectangleMapObject(
                    10f * PREWARM_PPM,
                    19f * PREWARM_PPM,
                    4f * PREWARM_PPM,
                    PREWARM_PPM
                )
            )
        ) shouldBe true
    }

    fun spawnBlock(x: Float, y: Float, width: Float, height: Float) {
        Block(world.services).spawn(
            props(
                ConstKeys.BOUNDS pairTo GameRectangle(
                    x * PREWARM_PPM,
                    y * PREWARM_PPM,
                    width * PREWARM_PPM,
                    height * PREWARM_PPM
                )
            )
        ) shouldBe true
    }

    fun liveDropBodies(): Array<Body> {
        val out = Array<Body>()
        liveOfTag(RainDrop.TAG).forEach { out.add(it.getComponent(BodyComponent::class)!!.body) }
        return out
    }

    fun dropBottomsInTiles() = liveDropBodies().map { it.getY() / PREWARM_PPM }

    afterEach { world.reset() }

    describe("a rain fall on its first frame") {

        it("fills the air from its spawner down to its death y") {
            startWorld(roomY = 0f, roomHeight = 20f)
            spawnRainFall()

            world.update(times = 2)

            val bottoms = dropBottomsInTiles()
            withClue("drops=$bottoms") {
                (bottoms.size >= 5) shouldBe true
                (bottoms.size <= 30) shouldBe true
                (bottoms.minOf { it } < 8f) shouldBe true
                (bottoms.maxOf { it } > 14f) shouldBe true
            }
        }

        it("drops each drop that is outside the current room") {
            startWorld(roomY = 10f, roomHeight = 20f)
            spawnRainFall()

            world.update(times = 2)

            val bottoms = dropBottomsInTiles()
            withClue("drops=$bottoms") {
                (bottoms.size >= 1) shouldBe true
                bottoms.all { it >= 9.4f } shouldBe true
            }
        }

        it("drops each drop whose path crosses a live block, with no splash") {
            startWorld(roomY = 0f, roomHeight = 20f)
            spawnBlock(x = 8f, y = 9f, width = 8f, height = 1f)
            spawnRainFall()

            world.update(times = 2)

            val bottoms = dropBottomsInTiles()
            withClue("drops=$bottoms") {
                (bottoms.size >= 3) shouldBe true
                bottoms.all { it >= 9.9f } shouldBe true
            }
        }

        it("destroys a prewarmed drop that is inside a block spawned after it, with no splash") {
            startWorld(roomY = 0f, roomHeight = 20f)
            spawnRainFall()
            world.update()
            spawnBlock(x = 8f, y = 9f, width = 8f, height = 20f)

            world.update(times = 2)

            val bottoms = dropBottomsInTiles()
            withClue("drops=$bottoms") {
                MegaGameEntities.getOfTag(Splash.TAG).size shouldBe 0
                (bottoms.size >= 1) shouldBe true
                bottoms.all { it < 9f } shouldBe true
            }
        }
    }
})
