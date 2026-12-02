package com.megaman.maverick.game.entities.bosses

import com.megaman.maverick.game.assets.MaverickTextureAsset
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import java.io.File
import javax.imageio.ImageIO

private const val FRAMES_DIR = "../../../assets/sprites/frames/MechaDragon"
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
    "frozen" to Strip(1, 1, WIDTH, AIR)
)

private fun atlasRegions(): Map<String, Pair<Int, Int>> {
    val lines = File("$ASSETS_DIR/${MaverickTextureAsset.MECHA_DRAGON.source}").readLines()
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
            STRIPS.forEach { (key, strip) ->
                val image = ImageIO.read(File("$FRAMES_DIR/${MechaDragon.TAG}/$key.png"))
                withClue(key) {
                    image.width shouldBe strip.cols * strip.cellWidth
                    image.height shouldBe strip.rows * strip.cellHeight
                }
            }
        }

        it("the atlas has a region of the same size for every frame strip") {
            val regions = atlasRegions()
            STRIPS.forEach { (key, strip) ->
                withClue(key) { regions["${MechaDragon.TAG}/$key"] shouldBe (strip.cols * strip.cellWidth to strip.rows * strip.cellHeight) }
            }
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

        it("the atlas holds nothing else, so a stale region cannot hide a missing frame") {
            atlasRegions().keys shouldBe (STRIPS.keys.map { "${MechaDragon.TAG}/$it" } + SPIT_FIREBALL_REGIONS).toSet()
        }
    }
})
