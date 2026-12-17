package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.maps.objects.RectangleMapObject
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

class SnowfallPrewarmTest : DescribeSpec({

    lateinit var world: PrewarmTestWorld

    fun startWorld(roomY: Float, roomHeight: Float) {
        world = PrewarmTestWorld(
            roomName = "room1",
            roomX = 0f,
            roomY = roomY,
            roomWidth = 20f,
            roomHeight = roomHeight,
            playerCenter = Vector2(10f, roomY + 2f),
            withWorld = false
        )
    }

    fun spawnSnowfall(x: Float, minY: Float) {
        val snowfall = MegaEntityFactory.fetch(Snowfall::class)!!
        snowfall.spawn(
            props(
                ConstKeys.BOUNDS pairTo GameRectangle(x * PREWARM_PPM, 18f * PREWARM_PPM, 8f * PREWARM_PPM, PREWARM_PPM),
                SpawnType.SPAWN_ROOM pairTo "room1",
                "${ConstKeys.MIN}_${ConstKeys.Y}" pairTo RectangleMapObject(0f, minY * PREWARM_PPM, PREWARM_PPM, PREWARM_PPM)
            )
        ) shouldBe true
    }

    fun liveSnowCenters() = liveOfTag(Snow.TAG).map { it.spriteCenterInTiles() }

    afterEach { world.reset() }

    describe("a snowfall on its first active frame") {

        it("fills the air from its top down to min y") {
            startWorld(roomY = 0f, roomHeight = 20f)
            spawnSnowfall(x = 6f, minY = 1f)

            world.update(times = 2)

            val centers = liveSnowCenters()
            withClue("flakes=$centers") {
                (centers.size >= 5) shouldBe true
                (centers.size <= Snow.MAX_SPAWNED_ALLOWED) shouldBe true
                centers.all { it.y >= 1f && it.y <= 19f } shouldBe true
                (centers.minOf { it.y } < 8f) shouldBe true
                (centers.maxOf { it.y } > 12f) shouldBe true
            }
        }

        it("drops each flake that is outside the current room") {
            startWorld(roomY = 10f, roomHeight = 10f)
            spawnSnowfall(x = 6f, minY = 1f)

            world.update(times = 2)

            val centers = liveSnowCenters()
            withClue("flakes=$centers") {
                (centers.size >= 1) shouldBe true
                centers.all { it.y >= 10f } shouldBe true
            }
        }

        it("puts no flake at an init point: the prewarm replaced them") {
            startWorld(roomY = 0f, roomHeight = 20f)
            world.services.levelState.currentRoomSupplier = { null }
            val snowfall = MegaEntityFactory.fetch(Snowfall::class)!!
            snowfall.spawn(
                props(
                    ConstKeys.BOUNDS pairTo GameRectangle(6f * PREWARM_PPM, 18f * PREWARM_PPM, 8f * PREWARM_PPM, PREWARM_PPM),
                    SpawnType.SPAWN_ROOM pairTo "room1",
                    "${ConstKeys.MIN}_${ConstKeys.Y}" pairTo RectangleMapObject(0f, PREWARM_PPM, PREWARM_PPM, PREWARM_PPM),
                    "${ConstKeys.INIT}_1" pairTo RectangleMapObject(8f * PREWARM_PPM, 10f * PREWARM_PPM, 16f, 16f)
                )
            ) shouldBe true

            world.update(times = 2)

            liveOfTag(Snow.TAG).size shouldBe 0
        }

        it("keeps two emitters that start together under the cap") {
            startWorld(roomY = -200f, roomHeight = 220f)
            spawnSnowfall(x = 2f, minY = -199f)
            spawnSnowfall(x = 10f, minY = -199f)

            world.update(times = 2)

            val flakes = liveOfTag(Snow.TAG)
            withClue("flakes=${flakes.size}") {
                (flakes.size > 10) shouldBe true
                (flakes.size <= Snow.MAX_SPAWNED_ALLOWED) shouldBe true
                flakes.all { !(it as Snow).isFadingOut() } shouldBe true
            }
        }
    }
})
