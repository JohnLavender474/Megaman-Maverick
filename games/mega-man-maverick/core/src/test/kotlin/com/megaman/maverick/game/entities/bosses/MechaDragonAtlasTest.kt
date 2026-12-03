package com.megaman.maverick.game.entities.bosses

import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.decorations.MechaDragonDebris
import com.megaman.maverick.game.entities.decorations.MechaDragonDebrisSpec
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import java.io.File
import javax.imageio.ImageIO

private const val FRAMES_DIR = "../../../assets/sprites/frames/MechaDragon"
private const val FRAMES_DIR_2 = "../../../assets/sprites/frames/MechaDragon2"
private const val ASSETS_DIR = "../../../assets"
private val SPIT_FIREBALL_REGIONS = listOf("000", "011", "022", "033", "045").map { "SpitFireball/$it" }

private class Strip(val rows: Int, val cols: Int, val cellWidth: Int, val cellHeight: Int)

private const val AIR = 144
private const val WIDTH = 128

private val STRIPS = linkedMapOf(
    "init" to Strip(1, 1, WIDTH, AIR),
    "fly" to Strip(3, 2, WIDTH, AIR),
    "fire1" to Strip(2, 5, WIDTH, AIR),
    "fire2" to Strip(3, 2, WIDTH, AIR),
    "turning" to Strip(5, 1, WIDTH, AIR),
    "charging" to Strip(3, 2, WIDTH, AIR),
    "charge_fire" to Strip(3, 2, WIDTH, AIR),
    "charge_roar" to Strip(3, 2, WIDTH, AIR),
    "defeated" to Strip(2, 2, WIDTH, AIR),
    "frozen" to Strip(1, 1, WIDTH, AIR),
    "pant" to Strip(3, 2, WIDTH, AIR)
)

private val UNTINTED = setOf("frozen")

private val HURT_STRIPS = STRIPS.filterKeys { it !in UNTINTED }.mapKeys { "${it.key}_hurt" }

private val PANIC_STRIPS = STRIPS.filterKeys { it !in UNTINTED }.mapKeys { "${it.key}_panic" }

private const val SNORT_REGION = "MechaDragon/snort"
private val SNORT_SIZE = 80 to 16

private val DEBRIS_REGIONS = MechaDragonDebrisSpec.ALL.associate { "${MechaDragonDebris.TAG}/${it.key}" to it.cellSize }

private val PAGE_1_STRIPS = STRIPS + HURT_STRIPS

private val FX_REGIONS = listOf("smoke_a", "smoke_b", "smoke_c", "smoke_d", "fire_burst", "core_blast").map { "MechaDragonFx/$it" }

private fun atlasRegions(asset: TextureAsset = TextureAsset.MECHA_DRAGON): Map<String, Pair<Int, Int>> {
    val lines = File("$ASSETS_DIR/${asset.source}").readLines()
    val regions = LinkedHashMap<String, Pair<Int, Int>>()
    var name: String? = null
    lines.drop(1).forEach { line ->
        when {
            !line.startsWith(" ") && !line.contains(":") -> name = line
            line.trim().startsWith("size:") && name != null -> {
                val (w, h) = line.substringAfter(":").split(",").map { it.trim().toInt() }
                regions[name!!] = w to h
                name = null
            }
        }
    }
    return regions
}

class MechaDragonAtlasTest : DescribeSpec({

    describe("the MechaDragon frames and atlas") {
        it("each frame strip has its cell layout (the airborne strips as MechaDragon cuts them)") {
            PAGE_1_STRIPS.forEach { (key, strip) -> checkStrip(FRAMES_DIR, key, strip) }
            PANIC_STRIPS.forEach { (key, strip) -> checkStrip(FRAMES_DIR_2, key, strip) }
        }

        it("the atlas has a region of the same size for every frame strip") {
            checkRegions(atlasRegions(), PAGE_1_STRIPS)
            checkRegions(atlasRegions(TextureAsset.MECHA_DRAGON_2), PANIC_STRIPS)
        }

        it("the atlas has the 5 SpitFireball drawings, each 2 frames of 32x32, the same size as their frame strips") {
            val regions = atlasRegions()
            SPIT_FIREBALL_REGIONS.forEach { region ->
                val image = ImageIO.read(File("$FRAMES_DIR/$region.png"))
                withClue(region) {
                    (image.width to image.height) shouldBe (32 to 64)
                    regions[region] shouldBe (32 to 64)
                }
            }
        }

        it("the atlas has each MechaDragonFx strip at the size of its frame file") {
            val regions = atlasRegions()
            FX_REGIONS.forEach { region ->
                val image = ImageIO.read(File("$FRAMES_DIR/$region.png"))
                withClue(region) { regions[region] shouldBe (image.width to image.height) }
            }
        }

        it("the atlas has the snort strip of 5 cells of 16x16, the same size as its frame file") {
            val image = ImageIO.read(File("$FRAMES_DIR/$SNORT_REGION.png"))
            (image.width to image.height) shouldBe SNORT_SIZE
            atlasRegions()[SNORT_REGION] shouldBe SNORT_SIZE
        }

        it("the panic atlas has each debris piece as a row of tumble cells, the same size as its frame file") {
            val regions = atlasRegions(TextureAsset.MECHA_DRAGON_2)
            DEBRIS_REGIONS.forEach { (region, cellSize) ->
                val image = ImageIO.read(File("$FRAMES_DIR_2/$region.png"))
                withClue(region) {
                    (image.width to image.height) shouldBe (MechaDragonDebrisSpec.CELLS * cellSize to cellSize)
                    regions[region] shouldBe (image.width to image.height)
                }
            }
        }

        it("the atlases hold nothing else, so a stale region cannot hide a missing frame") {
            atlasRegions().keys shouldBe
                (PAGE_1_STRIPS.keys.map { "${MechaDragon.TAG}/$it" } + SPIT_FIREBALL_REGIONS + FX_REGIONS + SNORT_REGION)
                    .toSet()
            atlasRegions(TextureAsset.MECHA_DRAGON_2).keys shouldBe
                (PANIC_STRIPS.keys.map { "${MechaDragon.TAG}/$it" } + DEBRIS_REGIONS.keys).toSet()
        }
    }
})

private fun checkStrip(dir: String, key: String, strip: Strip) {
    val image = ImageIO.read(File("$dir/${MechaDragon.TAG}/$key.png"))
    withClue(key) {
        image.width shouldBe strip.cols * strip.cellWidth
        image.height shouldBe strip.rows * strip.cellHeight
    }
}

private fun checkRegions(regions: Map<String, Pair<Int, Int>>, strips: Map<String, Strip>) {
    strips.forEach { (key, strip) ->
        withClue(key) { regions["${MechaDragon.TAG}/$key"] shouldBe (strip.cols * strip.cellWidth to strip.rows * strip.cellHeight) }
    }
}
