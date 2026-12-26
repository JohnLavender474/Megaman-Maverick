package com.megaman.maverick.game.entities.blocks

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.putIfAbsentAndGet
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.decorations.FallingPiece
import com.megaman.maverick.game.entities.decorations.FallingPieceDef
import com.megaman.maverick.game.entities.state.mapObjectId
import com.megaman.maverick.game.levels.LevelState
import com.megaman.maverick.game.utils.AnimationUtils
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getCenter
import kotlin.math.floor

enum class DrillableBlockCrackKind(val regionKey: String) {
    DRILL(WallCrackArt.DRILL_CRACK_REGION_KEY),
    VIBRATION(WallCrackArt.VIBRATION_CRACK_REGION_KEY)
}

class DrillableBlockDamage {
    var crack: WallCrack? = null
        internal set
    var crackKind = DrillableBlockCrackKind.DRILL
        internal set
    var broken = false
        internal set
}

fun LevelState.drillableBlockDamageOf(drillableBlockId: Int) =
    objectData.putIfAbsentAndGet("${DrillableBlock.TAG}/$drillableBlockId") {
        DrillableBlockDamage()
    } as DrillableBlockDamage

// TODO: the parent grid with merged-rect child Blocks may be more performant; good follow-up (ticket #118)
class DrillableBlock(services: MegaServices) : Block(services), ISpritesEntity {

    companion object {
        const val TAG = "DrillableBlock"

        private const val TILE_SPRITE_PRIORITY_VALUE = -3
        private const val TILE_SPRITE_KEY = "tile"
        private const val CRACK_SPRITE_KEY = "crack"

        private val tileRegionKeys = gdxArrayOf("a", "b")
        private val tileRegions = ObjectMap<String, TextureRegion>()

        // TODO: make this a LibGDX Array when FallingPiece.load and throwDebris take one (tickets #100, #179)
        private val CHUNKS = arrayOf(
            "$TAG/chunk_large", "$TAG/chunk_medium", "$TAG/chunk_small", "$TAG/chunk_small", "$TAG/chunk_pebble",
            "$TAG/chunk_pebble", "$TAG/chunk_grit", "$TAG/chunk_grit"
        )

        private fun idOf(spawnProps: Properties) = mapObjectIdForDamage(
            tag = TAG,
            spawnProps = spawnProps
        )
    }

    private var damage = DrillableBlockDamage()

    val broken: Boolean
        get() = damage.broken
    val crack: WallCrack?
        get() = damage.crack
    val crackKind: DrillableBlockCrackKind
        get() = damage.crackKind

    /** Draw-only jitter of the tile and its crack, set by the driller each frame of a grind; the body stays put. */
    var drawShakeX = 0f

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (tileRegions.isEmpty) AnimationUtils.loadRegions(
            tag = TAG,
            atlas = services.assets.getTextureAtlas(TextureAsset.PLATFORMS_1.source),
            keys = tileRegionKeys,
            regions = tileRegions
        )
        for (kind in DrillableBlockCrackKind.entries) WallCrackArt.load(
            services = services,
            regionKey = kind.regionKey
        )
        FallingPiece.load(
            services = services,
            keys = CHUNKS,
            asset = TextureAsset.PLATFORMS_1
        )
        super.init()
        addComponent(defineSpritesComponent())
    }

    private fun defineSpritesComponent(): SpritesComponent {
        val component = SpritesComponent()
        val tileSprite = GameSprite(
            DrawingPriority(
                section = DrawingSection.PLAYGROUND,
                value = TILE_SPRITE_PRIORITY_VALUE
            )
        )
        component.putSprite(
            key = TILE_SPRITE_KEY,
            sprite = tileSprite
        )
        component.putPreProcess(TILE_SPRITE_KEY) { _, sprite ->
            val bounds = body.getBounds()
            sprite.setBounds(bounds.getX() + drawShakeX, bounds.getY(), bounds.getWidth(), bounds.getHeight())
        }
        component.putSprite(
            key = CRACK_SPRITE_KEY,
            sprite = GameSprite(
                DrawingPriority(
                    section = DrawingSection.PLAYGROUND,
                    value = WallCrackArt.SPRITE_PRIORITY_VALUE
                )
            )
        )
        component.putPreProcess(CRACK_SPRITE_KEY) { _, sprite ->
            val crack = damage.crack
            if (crack == null) sprite.hidden = true
            else WallCrackArt.place(
                sprite = sprite,
                crack = crack,
                regionKey = damage.crackKind.regionKey,
                offsetX = drawShakeX
            )
        }
        return component
    }

    override fun canSpawn(spawnProps: Properties) =
        super.canSpawn(spawnProps) && !services.levelState.drillableBlockDamageOf(idOf(spawnProps)).broken

    override fun onSpawn(spawnProps: Properties) {
        super.onSpawn(spawnProps)
        damage = services.levelState.drillableBlockDamageOf(idOf(spawnProps))
        drawShakeX = 0f
        val cell = floor(body.getX() / ConstVals.PPM).toInt() + floor(body.getY() / ConstVals.PPM).toInt()
        sprites[TILE_SPRITE_KEY]!!.setRegion(tileRegions[tileRegionKeys[Math.floorMod(cell, tileRegionKeys.size)]])
        GameLogger.debug(TAG, "onSpawn(): stage=${damage.crack?.stage}")
    }

    /**
     * Starts one drill bout on this cell and gives its crack to grow; call [endDrillBout] when the bout ends. The first
     * bout sets the [crackKind] for the level.
     */
    fun drill(drilledFromLeft: Boolean, kind: DrillableBlockCrackKind): WallCrack {
        val crack = damage.crack
        if (crack != null) {
            crack.advance()
            return crack
        }
        val faceX = if (drilledFromLeft) body.getX() else body.getMaxX()
        val newCrack = WallCrack(
            faceX = faceX,
            floorY = body.getY(),
            drilledFromLeft = drilledFromLeft
        )
        damage.crack = newCrack
        damage.crackKind = kind
        return newCrack
    }

    // TODO: the stack above could topple instead of breaking; options in blocks/README.md (ticket #118)
    /** Stops the crack growth; after the bout of the last crack stage the cell breaks for the rest of the level. */
    fun endDrillBout() {
        val crack = damage.crack ?: return
        crack.stopGrowing()
        drawShakeX = 0f
        if (crack.stage < WallCracks.MAX_STAGE || damage.broken) return
        damage.broken = true
        GameLogger.debug(TAG, "endDrillBout(): broken, mapObjectId=$mapObjectId")
        if (!existenceState.liveAfterUpdate) return
        destroy()
        FallingPiece.throwDebris(
            keys = CHUNKS,
            position = body.getCenter(),
            random = services.random,
            def = FallingPieceDef.DRILLED_BLOCK_CHUNK
        )
        services.audio.restartSound(SoundAsset.THUMP_SOUND)
    }
}
