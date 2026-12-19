package com.megaman.maverick.game.assets

import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.booleans.shouldBeTrue
import java.io.File

class SoundAssetFilesTest : DescribeSpec({

    describe("each sound asset") {
        it("has its file under assets/") {
            for (sound in SoundAsset.entries) withClue(sound.name) {
                File("../assets/${sound.source}").isFile.shouldBeTrue()
            }
        }
    }
})
