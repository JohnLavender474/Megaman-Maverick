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

/**
 * The blown sand that the sky of a sandstorm area always shows, in calm and under the storm: grain clusters and a few
 * clumps, in a band fixed to the view, so that it fills each view of the area. [loadFrames] runs before the first
 * instance is made.
 */
class SandstormCalmDust(random: GameRandom) {

    companion object {
        const val CLUSTER_VARIANTS = 8
        private const val CLUMP_FRAMES = 4
        private const val CLUSTER_CAPACITY = 128
        private const val CLUMP_CAPACITY = 8
        private const val WARM_UP_SECONDS = 1.5f
        private const val CLUSTER_REGION = "Decor/grain_cluster"
        private const val CLUMP_A_REGION = "Debris/CalmClumpA"
        private const val CLUMP_B_REGION = "Debris/CalmClumpB"
        private const val CLUMP_SMALL_REGION = "Debris/CalmClumpSmall"
        val CLUSTER = BlownDustKind(
            width = 12f,
            height = 6f,
            minSpeed = 380f,
            maxSpeed = 520f,
            share = 1f,
            frameTime = 0f
        )
        private val CLUMP_A = BlownDustKind(
            width = 32f,
            height = 32f,
            minSpeed = 260f,
            maxSpeed = 340f,
            share = 0.25f,
            frameTime = 0.1f
        )
        private val CLUMP_B = BlownDustKind(
            width = 32f,
            height = 32f,
            minSpeed = 280f,
            maxSpeed = 360f,
            share = 0.25f,
            frameTime = 0.1f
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
        private val CLUMPS = BlownDustDef(
            minInterval = 0.25f,
            maxInterval = 0.55f,
            minRiseSpeed = -10f,
            maxRiseSpeed = 10f,
            kinds = gdxArrayOf(CLUMP_A, CLUMP_B, CLUMP_SMALL)
        )

        /** One list of one frame per cluster variant, as [BlownDust] takes the frames of a kind. */
        val clusterFrames = Array<Array<TextureRegion>>()
        private val clumpAFrames = Array<TextureRegion>()
        private val clumpBFrames = Array<TextureRegion>()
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
            assets.getTextureRegion(
                atlas = atlas,
                region = CLUMP_A_REGION
            ).splitAndFlatten(
                rows = 1,
                columns = CLUMP_FRAMES,
                out = clumpAFrames
            )
            assets.getTextureRegion(
                atlas = atlas,
                region = CLUMP_B_REGION
            ).splitAndFlatten(
                rows = 1,
                columns = CLUMP_FRAMES,
                out = clumpBFrames
            )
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

    private val clusters = BlownDust(
        random = random,
        capacity = CLUSTER_CAPACITY,
        frames = clusterFrames
    )
    private val clumps = BlownDust(
        random = random,
        capacity = CLUMP_CAPACITY,
        frames = gdxArrayOf(clumpAFrames, clumpBFrames, clumpSmallFrames)
    )
    private val band = GameRectangle()

    fun start(wind: Facing, viewWidth: Float, viewHeight: Float) {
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
        clumps.reset(
            def = CLUMPS,
            wind = wind
        )
        clusters.warmUp(
            seconds = WARM_UP_SECONDS,
            band = band
        )
        clumps.warmUp(
            seconds = WARM_UP_SECONDS,
            band = band
        )
    }

    fun update(delta: Float, viewWidth: Float, viewHeight: Float) {
        band.set(
            x = 0f,
            y = 0f,
            width = viewWidth,
            height = viewHeight
        )
        clusters.update(
            delta = delta,
            band = band
        )
        clumps.update(
            delta = delta,
            band = band
        )
    }

    fun draw(batch: Batch, view: GameRectangle) {
        clusters.draw(
            batch = batch,
            originX = view.getX(),
            originY = view.getY()
        )
        clumps.draw(
            batch = batch,
            originX = view.getX(),
            originY = view.getY()
        )
    }
}
