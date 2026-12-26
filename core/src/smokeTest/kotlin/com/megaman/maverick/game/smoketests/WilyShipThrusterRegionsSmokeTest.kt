package com.megaman.maverick.game.smoketests

import com.badlogic.gdx.files.FileHandle
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyShipFlameStrip
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyShipFlameTier
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyShipThrusters
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import java.io.File

class WilyShipThrusterRegionsSmokeTest : DescribeSpec({

    describe("the Wily final boss atlas") {
        val file = FileHandle(File(TextureAsset.WILY_FINAL_BOSS.source))
        val regions = TextureAtlas.TextureAtlasData(file, file.parent(), false).regions.associateBy { it.name }

        for (strip in WilyShipFlameStrip.entries) for (tier in WilyShipFlameTier.entries) {
            val key = WilyShipThrusters.animKey(
                strip = strip,
                tier = tier
            )
            it("has the flame strip $key: ${WilyShipThrusters.FRAME_COUNT} frames side by side, not rotated") {
                val region = regions[key]!!
                region.width shouldBe WilyShipThrusters.FRAME_COUNT * strip.frameWidth
                region.height shouldBe strip.frameHeight
                region.rotate shouldBe false
            }
        }

        it("has no old thruster puff regions") {
            regions.containsKey("phase_1/hover_lazors") shouldBe false
            regions.containsKey("phase_1/tilt_lazors") shouldBe false
        }
    }
})
