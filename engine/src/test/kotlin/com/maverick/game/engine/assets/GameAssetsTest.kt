package com.megaman.maverick.game.assets

import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.maverick.game.engine.common.extensions.gdxArrayOf
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain

private enum class GameAssetsTestTexture(src: String) : ITextureAsset {
    TITLE_ATLAS("TitleAtlas.txt"),
    COLORS("Colors.txt");

    override val source = TEXTURE_ASSET_PREFIX + src
    override val assClass = TextureAtlas::class.java
}

class GameAssetsTest : DescribeSpec({

    describe("GameAssets") {
        val gameAssets = GameAssets(TitleAssets(textures = gdxArrayOf(GameAssetsTestTexture.TITLE_ATLAS)))

        it("lists the shared assets and then the title's assets") {
            gameAssets.textures.size shouldBe TextureAsset.entries.size + 1
            gameAssets.textures[0] shouldBe TextureAsset.entries[0]
            gameAssets.textures.peek() shouldBe GameAssetsTestTexture.TITLE_ATLAS
        }

        it("finds a shared asset and a title asset by name, in any case") {
            gameAssets.texture("colors") shouldBe TextureAsset.COLORS
            gameAssets.texture("title_atlas") shouldBe GameAssetsTestTexture.TITLE_ATLAS
        }

        it("throws for a name that no list has") {
            shouldThrow<IllegalArgumentException> { gameAssets.music("NO_SUCH_MUSIC") }.message shouldContain
                "NO_SUCH_MUSIC"
        }

        it("throws when a title asset repeats the name of a shared asset") {
            shouldThrow<IllegalArgumentException> {
                GameAssets(TitleAssets(textures = gdxArrayOf(GameAssetsTestTexture.COLORS)))
            }.message shouldContain "COLORS"
        }
    }
})
