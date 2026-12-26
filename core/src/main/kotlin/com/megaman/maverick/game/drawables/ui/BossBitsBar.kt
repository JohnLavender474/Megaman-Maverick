package com.megaman.maverick.game.drawables.ui

import com.badlogic.gdx.assets.AssetManager
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.common.interfaces.Initializable
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.drawables.IDrawable
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.assets.TextureAsset
import kotlin.math.max
import kotlin.math.min

class BossBitRuns {

    var lowRegion = 0
    var lowCount = 0
    var highRegion = NO_REGION
    var highCount = 0

    companion object {
        const val NO_REGION = -1
    }
}

/**
 * @param regionsByGroup every region the bar can draw: init() makes the bit sprites once per distinct region.
 * @param regionsSupplier the regions of the current health phase group, one of [regionsByGroup]; its size is the
 *   phase count, read at each draw.
 */
class BossBitsBar(
    private val assMan: AssetManager,
    private val regionsByGroup: Array<Array<String>>,
    private val x: Float,
    private val y: Float,
    private val regionsSupplier: () -> Array<String>,
    private val phaseSupplier: () -> Int,
    private val countSupplier: () -> Int,
    private val maxSupplier: () -> Int
) : Initializable, IDrawable<Batch> {

    companion object {
        const val PHASE_2_BITS = "boss_phase_2"

        fun runs(phase: Int, phases: Int, count: Int, max: Int, out: BossBitRuns): BossBitRuns {
            val low = max(0, min(count, max))
            out.lowRegion = phase - 1
            out.lowCount = low
            out.highRegion = if (phase < phases) phase else BossBitRuns.NO_REGION
            out.highCount = if (phase < phases) max - low else 0
            return out
        }
    }

    private lateinit var blackBackground: GameSprite
    private val bitSprites = ObjectMap<String, Array<GameSprite>>()
    private val runs = BossBitRuns()

    /** Set before draw(): the alpha of the whole bar. */
    var alpha = 1f

    /** Set before draw(): the bits from the current count up to this exclusive index draw red, as just deducted. */
    var deductedBitsEnd = 0

    /** Set before draw(): false in the off phases of the blink; the deducted bits then draw nothing. */
    var deductedBitsShown = true

    private var initialized = false

    override fun init(vararg params: Any) {
        if (initialized) return

        try {
            for (group in 0 until regionsByGroup.size) {
                val regions = regionsByGroup[group]
                for (index in 0 until regions.size) {
                    val region = regions[index]
                    if (bitSprites.containsKey(region)) continue
                    val sprites = Array<GameSprite>()
                    for (i in 0 until ConstVals.STANDARD_MAX_STAT_BITS) {
                        val bit = GameSprite(assMan.getTextureRegion(
                            atlas = TextureAsset.BITS.source,
                            region = region
                        ))
                        bit.setSize(ConstVals.STAT_BIT_WIDTH * ConstVals.PPM, ConstVals.STAT_BIT_HEIGHT * ConstVals.PPM)
                        bit.setPosition(x, y + i * ConstVals.STAT_BIT_HEIGHT * ConstVals.PPM)
                        sprites.add(bit)
                    }
                    bitSprites.put(region, sprites)
                }
            }

            blackBackground = GameSprite(assMan.getTextureRegion(TextureAsset.COLORS.source, ConstKeys.BLACK))
            blackBackground.setPosition(x, y)

            initialized = true
        } catch (e: Exception) {
            throw Exception("Failed to create boss bits bar for regionsByGroup=$regionsByGroup", e)
        }
    }

    fun getUiBounds(out: GameRectangle): GameRectangle = out.set(
        x = x,
        y = y,
        width = ConstVals.STAT_BIT_WIDTH * ConstVals.PPM,
        height = min(maxSupplier(), ConstVals.STANDARD_MAX_STAT_BITS) * ConstVals.STAT_BIT_HEIGHT * ConstVals.PPM
    )

    override fun draw(drawer: Batch) {
        val max = min(maxSupplier(), ConstVals.STANDARD_MAX_STAT_BITS)
        blackBackground.setSize(
            ConstVals.STAT_BIT_WIDTH * ConstVals.PPM,
            max * ConstVals.STAT_BIT_HEIGHT * ConstVals.PPM
        )
        blackBackground.setAlpha(alpha)
        blackBackground.draw(drawer)

        runs(
            phase = phaseSupplier(),
            phases = regionsSupplier().size,
            count = countSupplier(),
            max = max,
            out = runs
        )
        val low = bitSprites[regionsSupplier()[runs.lowRegion]]!!
        for (i in 0 until runs.lowCount) {
            low[i].setColor(1f, 1f, 1f, alpha)
            low[i].draw(drawer)
        }
        val deductedEnd = min(deductedBitsEnd, max)
        if (deductedBitsShown) for (i in runs.lowCount until deductedEnd) {
            low[i].color = BitsBar.DEDUCTED_BIT_COLOR
            low[i].draw(drawer)
        }
        if (runs.highRegion != BossBitRuns.NO_REGION) {
            val high = bitSprites[regionsSupplier()[runs.highRegion]]!!
            for (i in kotlin.math.max(runs.lowCount, deductedEnd) until runs.lowCount + runs.highCount) {
                high[i].setColor(1f, 1f, 1f, alpha)
                high[i].draw(drawer)
            }
        }
    }
}
