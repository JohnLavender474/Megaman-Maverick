package com.megaman.maverick.game.entities.special

import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.maps.MapObject
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.random.SeededRandom
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.testServices
import com.megaman.maverick.game.weather.ShelterField
import com.megaman.maverick.game.weather.StormRoomMap
import com.megaman.maverick.game.weather.mapLayer
import com.megaman.maverick.game.weather.tileRect
import com.megaman.maverick.game.weather.tiledMap
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainAll
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import io.kotest.matchers.floats.shouldBeLessThanOrEqual
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.ints.shouldBeInRange
import io.kotest.matchers.ints.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe
import io.mockk.mockk
import java.util.Random
import kotlin.math.abs

private const val PPM = ConstVals.PPM.toFloat()
private const val DELTA = 1f / 120f
private const val GRID = StormRoomMap.GAME_PX_PER_NES_PX
private const val CLUSTER_WIDTH = 12f
private const val CURL_CAPACITY = 8

private data class CurlDraw(
    val left: Float,
    val bottom: Float,
    val width: Float,
    val height: Float,
    val scaleX: Float,
    val frame: Int
) {
    val right = left + width
    val frameCount = if (width == 32f) 6 else 7
    val slideFrames = if (width == 32f) 2 else 3
    val frameTime = when {
        height == 48f -> 0.09f
        width == 64f -> 0.1f
        else -> 0.07f
    }
    val slideSpeed = when {
        height == 48f -> 180f
        width == 64f -> 200f
        else -> 160f
    }
    val liftSpeed = if (width == 64f && height == 32f) 50f else 40f

    fun continues(last: CurlDraw) =
        width == last.width && height == last.height && bottom == last.bottom && frame >= last.frame &&
            abs(left - last.left) <= 2f * GRID
}

private class RecordingBatch : Batch by mockk(relaxed = true) {

    val curls = mutableListOf<CurlDraw>()
    var clusterCount = 0
    var clusterMinLeft = Float.MAX_VALUE
    var clusterMaxLeft = -Float.MAX_VALUE

    override fun draw(
        region: TextureRegion,
        x: Float,
        y: Float,
        originX: Float,
        originY: Float,
        width: Float,
        height: Float,
        scaleX: Float,
        scaleY: Float,
        rotation: Float
    ) {
        if (width == CLUSTER_WIDTH) {
            clusterCount++
            clusterMinLeft = minOf(clusterMinLeft, x)
            clusterMaxLeft = maxOf(clusterMaxLeft, x)
            return
        }
        curls.add(
            CurlDraw(
                left = x,
                bottom = y,
                width = width,
                height = height,
                scaleX = scaleX,
                frame = region.regionX / region.regionWidth
            )
        )
    }

    fun clear() {
        curls.clear()
        clusterCount = 0
        clusterMinLeft = Float.MAX_VALUE
        clusterMaxLeft = -Float.MAX_VALUE
    }
}

class SandstormCalmDustTest : DescribeSpec({

    val zone = GameRectangle(0f, 0f, 30f * PPM, 14f * PPM)
    val view = GameRectangle(0f, 0f, 16f * PPM, 14f * PPM)
    val batch = RecordingBatch()

    beforeEach {
        val services = testServices()
        stubStormAtlas(services)
        SandstormCalmDust.loadFrames(services.assets)
        batch.clear()
    }

    fun roomMap(wind: Facing, vararg blocks: MapObject): StormRoomMap {
        val field = ShelterField()
        field.load(tiledMap(mapLayer(ConstKeys.BLOCKS, *blocks)), zone, wind)
        return StormRoomMap().apply { build(field, zone, wind) }
    }

    fun calmDust(wind: Facing, at: GameRectangle = view) = SandstormCalmDust(SeededRandom(Random(3L))).apply {
        start(
            wind = wind,
            viewWidth = at.getWidth(),
            viewHeight = at.getHeight()
        )
    }

    fun SandstormCalmDust.run(seconds: Float, map: StormRoomMap, at: GameRectangle = view, onFrame: () -> Unit = {}) =
        repeat(Math.round(seconds / DELTA)) {
            update(
                delta = DELTA,
                view = at,
                map = map
            )
            draw(
                batch = batch,
                view = at
            )
            onFrame()
        }

    fun soloCurls(wind: Facing): List<List<CurlDraw>> {
        val map = roomMap(wind, tileRect(5f, 0f, 6f, 1f))
        val done = mutableListOf<List<CurlDraw>>()
        var current: MutableList<CurlDraw>? = null
        var lastFrameWasEmpty = true
        calmDust(wind).run(
            seconds = 40f,
            map = map
        ) {
            val drawn = batch.curls.toList()
            batch.clear()
            val running = current
            when {
                drawn.isEmpty() -> {
                    if (running != null) done.add(running)
                    current = null
                }
                drawn.size == 1 && running != null && drawn[0].continues(running.last()) -> running.add(drawn[0])
                drawn.size == 1 && running == null && lastFrameWasEmpty -> current = mutableListOf(drawn[0])
                else -> current = null
            }
            lastFrameWasEmpty = drawn.isEmpty()
        }
        return done
    }

    describe("a curl of dust") {

        it("stays on the floor top that it starts on, on the floor and on a ledge") {
            val map = roomMap(Facing.LEFT, tileRect(0f, 0f, 30f, 1f), tileRect(4f, 1f, 6f, 3f))
            calmDust(Facing.LEFT).run(
                seconds = 20f,
                map = map
            )
            batch.curls.shouldNotBeEmpty()
            batch.curls.map { it.bottom }.distinct() shouldContainAll listOf(1f * PPM, 4f * PPM)
            batch.curls.forEach { curl ->
                withClue(curl) {
                    if (curl.bottom == 4f * PPM) {
                        curl.left shouldBeGreaterThanOrEqual 4f * PPM - GRID
                        curl.right shouldBeLessThanOrEqual 10f * PPM + GRID
                    } else {
                        curl.bottom shouldBe 1f * PPM
                        curl.left shouldBeGreaterThanOrEqual -GRID
                        (curl.right <= 4f * PPM + GRID || curl.left >= 10f * PPM - GRID) shouldBe true
                    }
                }
            }
        }

        it("is in the three sizes of the art") {
            val map = roomMap(Facing.LEFT, tileRect(0f, 0f, 30f, 1f))
            calmDust(Facing.LEFT).run(
                seconds = 10f,
                map = map
            )
            batch.curls.map { it.width to it.height }.distinct() shouldContainAll
                listOf(64f to 48f, 64f to 32f, 32f to 32f)
        }

        it("does not show where the view has no floor") {
            val map = roomMap(Facing.LEFT)
            calmDust(Facing.LEFT).run(
                seconds = 5f,
                map = map
            )
            batch.curls.shouldBeEmpty()
            batch.clusterCount shouldBeGreaterThan 0
        }

        it("in wind to the left is drawn as the art and stays over its floor") {
            val map = roomMap(Facing.LEFT, tileRect(5f, 0f, 6f, 1f))
            calmDust(Facing.LEFT).run(
                seconds = 40f,
                map = map
            )
            batch.curls.shouldNotBeEmpty()
            batch.curls.forEach { curl ->
                withClue(curl) {
                    curl.scaleX shouldBe 1f
                    curl.left shouldBeGreaterThanOrEqual 5f * PPM - GRID
                    curl.right shouldBeLessThanOrEqual 11f * PPM + GRID
                }
            }
        }

        it("in wind to the right is flipped and stays over its floor") {
            val map = roomMap(Facing.RIGHT, tileRect(5f, 0f, 6f, 1f))
            calmDust(Facing.RIGHT).run(
                seconds = 40f,
                map = map
            )
            batch.curls.shouldNotBeEmpty()
            batch.curls.forEach { curl ->
                withClue(curl) {
                    curl.scaleX shouldBe -1f
                    curl.left shouldBeGreaterThanOrEqual 5f * PPM - GRID
                    curl.right shouldBeLessThanOrEqual 11f * PPM + GRID
                }
            }
        }

        it("plays each frame once in order for its frame time, and then is gone") {
            val curls = soloCurls(Facing.LEFT)
            curls.shouldNotBeEmpty()
            curls.forEach { draws ->
                val first = draws.first()
                withClue(draws.map { it.frame }) {
                    draws.map { it.frame }.distinct() shouldBe (0 until first.frameCount).toList()
                    val drawsOfCurl = Math.round(first.frameCount * first.frameTime / DELTA)
                    draws.size shouldBeInRange (drawsOfCurl - 2)..(drawsOfCurl + 2)
                    val drawsOfFrame = Math.round(first.frameTime / DELTA)
                    for (frame in 0 until first.frameCount)
                        draws.count { it.frame == frame } shouldBeInRange (drawsOfFrame - 2)..(drawsOfFrame + 2)
                }
            }
        }

        listOf(Facing.LEFT, Facing.RIGHT).forEach { wind ->
            it("in wind to the ${wind.name.lowercase()} slides downwind fast in its first frames, then slowly") {
                val curls = soloCurls(wind)
                curls.shouldNotBeEmpty()
                curls.forEach { draws ->
                    val first = draws.first()
                    val firstLifted = draws.first { it.frame >= first.slideFrames }
                    val slideTime = first.slideFrames * first.frameTime
                    val liftTime = (first.frameCount - first.slideFrames) * first.frameTime
                    withClue(draws.map { it.left }) {
                        val slid = (firstLifted.left - first.left) * wind.value
                        slid shouldBeGreaterThanOrEqual first.slideSpeed * slideTime - 3f * GRID
                        slid shouldBeLessThanOrEqual first.slideSpeed * slideTime + 3f * GRID
                        val drifted = (draws.last().left - firstLifted.left) * wind.value
                        drifted shouldBeGreaterThanOrEqual first.liftSpeed * liftTime - 3f * GRID
                        drifted shouldBeLessThanOrEqual first.liftSpeed * liftTime + 3f * GRID
                    }
                }
            }
        }

        it("starts 0.12 to 0.3 s after the last one, and at most 8 show at once") {
            val map = roomMap(Facing.LEFT, tileRect(0f, 0f, 30f, 1f))
            var starts = 0
            var last = listOf<CurlDraw>()
            calmDust(Facing.LEFT).run(
                seconds = 10f,
                map = map
            ) {
                val drawn = batch.curls.toList()
                batch.clear()
                starts += drawn.count { curl -> curl.frame == 0 && last.none { curl.continues(it) } }
                drawn.size shouldBeLessThanOrEqual CURL_CAPACITY
                last = drawn
            }
            starts shouldBeInRange 20..84
        }

        it("is at a world position in a view away from the origin") {
            val map = roomMap(Facing.LEFT, tileRect(0f, 0f, 30f, 1f))
            val farView = GameRectangle(10f * PPM, 0f, 16f * PPM, 14f * PPM)
            calmDust(
                wind = Facing.LEFT,
                at = farView
            ).run(
                seconds = 5f,
                map = map,
                at = farView
            )
            batch.curls.shouldNotBeEmpty()
            batch.curls.filter { it.frame == 0 }.forEach { curl ->
                withClue(curl) {
                    curl.right shouldBeGreaterThanOrEqual farView.getX() - 2f * GRID - 0.3f * 200f
                    curl.right shouldBeLessThanOrEqual farView.getMaxX()
                }
            }
            batch.curls.map { it.right }.max() shouldBeGreaterThanOrEqual view.getMaxX()
            batch.clusterCount shouldBeGreaterThan 0
            batch.clusterMinLeft shouldBeGreaterThanOrEqual farView.getX() - CLUSTER_WIDTH - GRID
            batch.clusterMaxLeft shouldBeLessThanOrEqual farView.getMaxX()
        }
    }

    describe("start") {

        it("removes the curls of the last run") {
            val map = roomMap(Facing.LEFT, tileRect(0f, 0f, 30f, 1f))
            val dust = calmDust(Facing.LEFT)
            dust.run(
                seconds = 2f,
                map = map
            )
            batch.curls.shouldNotBeEmpty()
            batch.clear()
            dust.start(
                wind = Facing.RIGHT,
                viewWidth = view.getWidth(),
                viewHeight = view.getHeight()
            )
            dust.draw(
                batch = batch,
                view = view
            )
            batch.curls.shouldBeEmpty()
            batch.clusterCount shouldBeGreaterThan 0
        }
    }
})
