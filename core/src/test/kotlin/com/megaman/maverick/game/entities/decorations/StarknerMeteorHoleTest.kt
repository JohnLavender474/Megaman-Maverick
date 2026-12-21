package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion
import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.components.require
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.utils.GroundProbe
import com.megaman.maverick.game.entities.utils.GroundTestWorld
import com.megaman.maverick.game.utils.misc.NesPixelGrid
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk

private const val PPM = ConstVals.PPM.toFloat()
private const val CENTER_X = 5f * PPM
private const val LEFT = CENTER_X - StarknerMeteorHole.WIDTH / 2f * NesPixelGrid.PIXEL

class StarknerMeteorHoleTest : DescribeSpec({

    lateinit var world: GroundTestWorld
    lateinit var hole: StarknerMeteorHole

    beforeEach {
        world = GroundTestWorld()
        val texture = mockk<Texture>(relaxed = true)
        every { texture.width } returns 64
        every { texture.height } returns 64
        val atlas = mockk<TextureAtlas>()
        every { atlas.findRegion(any()) } returns AtlasRegion(texture, 0, 0, 64, 64)
        every { world.services.assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
        hole = StarknerMeteorHole(world.services)
        hole.init()
    }

    /** Spawns the crater on a floor top at y 1 tile, and gives its sprite as it is drawn. */
    fun craterSprite(): GameSprite {
        hole.onSpawn(
            props(
                ConstKeys.POSITION pairTo Vector2(CENTER_X, PPM),
                ConstKeys.PROBE pairTo GroundProbe(world.owner(0f, 8f), world.services.levelState)
            )
        )
        val component = hole.require(SpritesComponent::class)
        component.preProcess(0f)
        return component.sprites[StarknerMeteorHole.TAG]
    }

    /** The art's columns from [first] until [end] are drawn, each at the place it has in the whole crater. */
    fun GameSprite.shouldShowColumns(first: Int, end: Int) {
        hidden shouldBe false
        regionX shouldBe first
        regionWidth shouldBe end - first
        regionHeight shouldBe StarknerMeteorHole.HEIGHT
        x shouldBe LEFT + first * NesPixelGrid.PIXEL
        width shouldBe (end - first) * NesPixelGrid.PIXEL
        y shouldBe PPM - StarknerMeteorHole.FLOOR_ROW * NesPixelGrid.PIXEL
        height shouldBe StarknerMeteorHole.HEIGHT * NesPixelGrid.PIXEL
    }

    describe("the crater") {
        it("is whole on a floor wider than it") {
            world.block(0f, 0f, 10f, 1f)
            craterSprite().shouldShowColumns(0, 36)
        }

        it("ends at a ledge on its left") {
            world.block(4.5f, 0f, 5f, 1f)
            craterSprite().shouldShowColumns(10, 36)
        }

        it("ends at a ledge on its right") {
            world.block(0f, 0f, 5.25f, 1f)
            craterSprite().shouldShowColumns(0, 22)
        }

        it("shows its half on the floor when it lands on the ledge itself") {
            world.block(5f, 0f, 5f, 1f)
            craterSprite().shouldShowColumns(18, 36)
        }

        it("is whole across the seams of adjacent blocks with the same top") {
            world.block(0f, 0f, 4.5f, 1f)
            world.block(4.5f, 0f, 0.5f, 1f)
            world.block(5f, 0f, 5f, 1f)
            craterSprite().shouldShowColumns(0, 36)
        }

        it("ends at both ledges of a floor narrower than it") {
            world.block(4.5f, 0f, 1f, 1f)
            craterSprite().shouldShowColumns(10, 26)
        }

        it("does not go on past a gap in the floor") {
            world.block(0f, 0f, 5.25f, 1f)
            world.block(5.5f, 0f, 5f, 1f)
            craterSprite().shouldShowColumns(0, 22)
        }

        it("ends where the floor steps down") {
            world.block(0f, 0f, 5.5f, 1f)
            world.block(5.5f, -0.5f, 5f, 1f)
            craterSprite().shouldShowColumns(0, 26)
        }

        it("ends at the face of a higher block") {
            world.block(0f, 0f, 10f, 1f)
            world.block(5.5f, 1f, 1f, 1f)
            world.block(0f, 0f, 4.5f, 2f)
            craterSprite().shouldShowColumns(10, 26)
        }

        it("is hidden with no floor under it, and whole again on the next spawn on a floor") {
            craterSprite().hidden shouldBe true
            world.block(0f, 0f, 10f, 1f)
            craterSprite().shouldShowColumns(0, 36)
        }
    }
})
