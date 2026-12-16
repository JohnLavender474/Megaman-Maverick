package com.megaman.maverick.game.entities.special

import com.badlogic.gdx.assets.AssetManager
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.common.random.GameRandom
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.drawables.sprites.splitAndFlatten
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.weather.BlownDust
import com.megaman.maverick.game.weather.BlownDustDef
import com.megaman.maverick.game.weather.BlownDustKind
import com.megaman.maverick.game.weather.DebrisPieces
import com.megaman.maverick.game.weather.StormRoomMap
import com.megaman.maverick.game.weather.drawDebrisRect
import kotlin.math.min

/**
 * The blown sand that a sandstorm area always shows, in calm and under the storm: grain clusters in a band fixed to
 * the view, so that they fill each view of the area, and a few short curls of dust at world positions on the floor
 * tops in view. [loadFrames] runs before the first instance is made.
 */
class SandstormCalmDust(private val random: GameRandom) {

    companion object {
        const val CLUSTER_VARIANTS = 8
        private const val CLUMP_FRAMES = 4
        private const val CLUSTER_CAPACITY = 128
        private const val CURL_CAPACITY = 8
        private const val CURL_MIN_INTERVAL = 0.12f
        private const val CURL_MAX_INTERVAL = 0.3f
        private const val WARM_UP_SECONDS = 1.5f
        private const val CLUSTER_REGION = "Decor/grain_cluster"
        private const val CLUMP_SMALL_REGION = "Debris/CalmClumpSmall"
        val CLUSTER = BlownDustKind(
            width = 12f,
            height = 6f,
            minSpeed = 380f,
            maxSpeed = 520f,
            share = 1f,
            frameTime = 0f
        )
        val CLUMP_SMALL = BlownDustKind(
            width = 16f,
            height = 16f,
            minSpeed = 320f,
            maxSpeed = 420f,
            share = 0.5f,
            frameTime = 0.08f
        )
        private val CLUSTERS = BlownDustDef(
            minInterval = 0.012f,
            maxInterval = 0.022f,
            minRiseSpeed = -36f,
            maxRiseSpeed = 36f,
            kinds = Array<BlownDustKind>().apply { repeat(CLUSTER_VARIANTS) { add(CLUSTER) } }
        )
        private val CURL_KINDS = gdxArrayOf(
            CalmCurlKind(
                region = "Debris/CalmCurlA",
                frameCount = 6,
                width = 48f,
                height = 48f,
                baseInset = 10f,
                frameTime = 0.1f
            ),
            CalmCurlKind(
                region = "Debris/CalmCurlB",
                frameCount = 6,
                width = 64f,
                height = 32f,
                baseInset = 10f,
                frameTime = 0.12f
            ),
            CalmCurlKind(
                region = "Debris/CalmCurlSmall",
                frameCount = 5,
                width = 32f,
                height = 32f,
                baseInset = 8f,
                frameTime = 0.08f
            )
        )

        /** One list of one frame per cluster variant, as [BlownDust] takes the frames of a kind. */
        val clusterFrames = Array<Array<TextureRegion>>()
        val clumpSmallFrames = Array<TextureRegion>()

        fun loadFrames(assets: AssetManager) {
            if (!clusterFrames.isEmpty) return
            val atlas = TextureAsset.SANDSTORM.source
            val variants = assets.getTextureRegion(
                atlas = atlas,
                region = CLUSTER_REGION
            ).splitAndFlatten(
                rows = 1,
                columns = CLUSTER_VARIANTS,
                out = Array()
            )
            for (i in 0 until variants.size) clusterFrames.add(gdxArrayOf(variants[i]))
            for (i in 0 until CURL_KINDS.size) {
                val kind = CURL_KINDS[i]
                assets.getTextureRegion(
                    atlas = atlas,
                    region = kind.region
                ).splitAndFlatten(
                    rows = 1,
                    columns = kind.frameCount,
                    out = kind.frames
                )
            }
            assets.getTextureRegion(
                atlas = atlas,
                region = CLUMP_SMALL_REGION
            ).splitAndFlatten(
                rows = 1,
                columns = CLUMP_FRAMES,
                out = clumpSmallFrames
            )
        }
    }

    /**
     * @param baseInset the distance in game px from the upwind edge of the frame to the column where the dust leaves
     * the ground. The art is drawn for wind to the left, so that edge is the right edge of the art.
     */
    private class CalmCurlKind(
        val region: String,
        val frameCount: Int,
        val width: Float,
        val height: Float,
        val baseInset: Float,
        val frameTime: Float
    ) {
        val frames = Array<TextureRegion>()
    }

    private val clusters = BlownDust(
        random = random,
        capacity = CLUSTER_CAPACITY,
        frames = clusterFrames
    )
    private val curls = DebrisPieces(CURL_CAPACITY)
    private val band = GameRectangle()
    private var wind = Facing.LEFT
    private var timeToNextCurl = 0f

    fun start(wind: Facing, viewWidth: Float, viewHeight: Float) {
        this.wind = wind
        band.set(
            x = 0f,
            y = 0f,
            width = viewWidth,
            height = viewHeight
        )
        clusters.reset(
            def = CLUSTERS,
            wind = wind
        )
        clusters.warmUp(
            seconds = WARM_UP_SECONDS,
            band = band
        )
        curls.clear()
        timeToNextCurl = 0f
    }

    fun update(delta: Float, view: GameRectangle, map: StormRoomMap) {
        band.set(
            x = 0f,
            y = 0f,
            width = view.getWidth(),
            height = view.getHeight()
        )
        clusters.update(
            delta = delta,
            band = band
        )
        curls.advanceTime(delta)
        var i = 0
        while (i < curls.count) {
            val kind = CURL_KINDS[curls.variant[i].toInt()]
            if (curls.time[i] >= kind.frameCount * kind.frameTime) curls.remove(i) else i++
        }
        timeToNextCurl -= delta
        while (timeToNextCurl <= 0f) {
            spawnCurl(
                view = view,
                map = map
            )
            timeToNextCurl += random.nextFloat(
                min = CURL_MIN_INTERVAL,
                max = CURL_MAX_INTERVAL
            )
        }
    }

    fun draw(batch: Batch, view: GameRectangle) {
        clusters.draw(
            batch = batch,
            originX = view.getX(),
            originY = view.getY()
        )
        val flip = if (wind == Facing.RIGHT) -1f else 1f
        for (i in 0 until curls.count) {
            val kind = CURL_KINDS[curls.variant[i].toInt()]
            val frame = min((curls.time[i] / kind.frameTime).toInt(), kind.frameCount - 1)
            drawDebrisRect(
                batch = batch,
                region = kind.frames[frame],
                left = curls.x[i],
                bottom = curls.y[i],
                width = kind.width,
                height = kind.height,
                scaleX = flip
            )
        }
    }

    private fun spawnCurl(view: GameRectangle, map: StormRoomMap) {
        if (curls.count == curls.capacity) return
        val kindIndex = random.nextInt(
            min = 0,
            maxInclusive = CURL_KINDS.size - 1
        )
        val kind = CURL_KINDS[kindIndex]
        val baseX = random.nextFloat(
            min = view.getX(),
            max = view.getMaxX()
        )
        val fromY = random.nextFloat(
            min = view.getY(),
            max = view.getMaxY()
        )
        val floorTop = map.floorTopBelow(
            worldX = baseX,
            fromWorldY = fromY,
            depth = fromY - view.getY()
        )
        if (floorTop.isNaN()) return
        val left = if (wind == Facing.LEFT) baseX - kind.width + kind.baseInset else baseX - kind.baseInset
        curls.add(
            x = left,
            y = floorTop,
            velocityX = 0f,
            velocityY = 0f,
            variant = kindIndex.toByte()
        )
    }
}
