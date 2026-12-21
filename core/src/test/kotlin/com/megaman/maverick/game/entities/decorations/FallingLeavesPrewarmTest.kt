package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.screens.levels.spawns.SpawnType
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class FallingLeavesPrewarmTest : DescribeSpec({

    lateinit var world: PrewarmTestWorld

    fun startWorld(roomX: Float, roomWidth: Float) {
        world = PrewarmTestWorld(
            roomName = "room1",
            roomX = roomX,
            roomY = 0f,
            roomWidth = roomWidth,
            roomHeight = 20f,
            playerCenter = Vector2(roomX + 2f, 2f),
            withWorld = false
        )
    }

    fun spawnFallingLeaves(x: Float, width: Float) {
        val leaves = MegaEntityFactory.fetch(FallingLeaves::class)!!
        leaves.spawn(
            props(
                ConstKeys.BOUNDS pairTo GameRectangle(x * PREWARM_PPM, 18f * PREWARM_PPM, width * PREWARM_PPM, PREWARM_PPM),
                SpawnType.SPAWN_ROOM pairTo "room1"
            )
        ) shouldBe true
    }

    fun liveLeafCenters() = liveOfTag(FallingLeaf.TAG).map { it.spriteCenterInTiles() }

    afterEach { world.reset() }

    describe("falling leaves on their first active frame") {

        it("put leaves in the air at several heights below the top") {
            startWorld(roomX = 0f, roomWidth = 40f)
            spawnFallingLeaves(x = 16f, width = 16f)

            world.update(times = 2)

            val centers = liveLeafCenters()
            withClue("leaves=$centers") {
                (centers.size >= 2) shouldBe true
                (centers.size <= FallingLeaf.maxAllowedSpawned(world.services)) shouldBe true
                (centers.minOf { it.y } < 18f) shouldBe true
                (centers.maxOf { it.y } - centers.minOf { it.y } > 1f) shouldBe true
            }
        }

        it("drops each leaf that is outside the current room") {
            startWorld(roomX = 10f, roomWidth = 30f)
            spawnFallingLeaves(x = 10f, width = 16f)

            world.update(times = 2)

            val centers = liveLeafCenters()
            withClue("leaves=$centers") {
                (centers.size >= 1) shouldBe true
                centers.all { it.x >= 10f } shouldBe true
            }
        }

        it("keeps many emitters that start together under the cap") {
            startWorld(roomX = 0f, roomWidth = 200f)
            for (index in 0 until 8) spawnFallingLeaves(x = 40f + index * 16f, width = 16f)

            world.update(times = 2)

            val leaves = liveOfTag(FallingLeaf.TAG)
            withClue("leaves=${leaves.size}") {
                (leaves.size >= 8) shouldBe true
                (leaves.size <= FallingLeaf.maxAllowedSpawned(world.services)) shouldBe true
            }
        }
    }
})
