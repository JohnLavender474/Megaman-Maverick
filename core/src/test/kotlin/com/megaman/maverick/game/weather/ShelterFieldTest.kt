package com.megaman.maverick.game.weather

import com.badlogic.gdx.maps.MapObject
import com.badlogic.gdx.maps.objects.PolygonMapObject
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.megaman.components.GROUNDSLIDE_CROUCH_HEIGHT
import com.megaman.maverick.game.entities.megaman.components.MEGAMAN_BODY_HEIGHT
import com.megaman.maverick.game.entities.megaman.components.MEGAMAN_BODY_WIDTH
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe

private const val PPM = ConstVals.PPM.toFloat()
private const val ONE_THIRD = 1f / 3f
private const val ONE_SIXTH = 1f / 6f

class ShelterFieldTest : DescribeSpec({

    val zone = GameRectangle(0f, 0f, 30f * PPM, 14f * PPM)
    val floor = tileRect(0f, 0f, 30f, 1f)

    fun bodyAt(x: Float, y: Float = 1f, height: Float = MEGAMAN_BODY_HEIGHT) =
        GameRectangle(x * PPM, y * PPM, MEGAMAN_BODY_WIDTH * PPM, height * PPM)

    fun crouchAt(x: Float) = bodyAt(x, height = GROUNDSLIDE_CROUCH_HEIGHT)

    fun field(wind: Facing, vararg blocks: MapObject, shelter: Array<out MapObject> = emptyArray()) = ShelterField().apply {
        load(
            tiledMap(mapLayer(ConstKeys.BLOCKS, floor, *blocks), mapLayer(ConstKeys.STORM_SHELTER, *shelter)),
            zone,
            wind
        )
    }

    fun ShelterField.exposed(bounds: GameRectangle) = exposedFraction(bounds)

    describe("the pockets, wind from the right") {

        it("gives a 2-tile-tall rock a pocket that holds a standing body") {
            field(Facing.LEFT, tileRect(10f, 1f, 1f, 2f)).exposed(bodyAt(9f)) shouldBe 0f
        }

        it("gives a 1-tile-tall rock a 1-tile pocket: a standing body is a third exposed, a crouching body not") {
            val shelter = field(Facing.LEFT, tileRect(10f, 1f, 1f, 1f))

            shelter.exposed(bodyAt(9f)) shouldBe (ONE_THIRD plusOrMinus 0.001f)
            shelter.isSheltered(bodyAt(9f)).shouldBeFalse()
            shelter.exposed(crouchAt(9f)) shouldBe 0f
            shelter.isSheltered(crouchAt(9f)).shouldBeTrue()
        }

        it("ends the pocket 3 tiles from the face") {
            val shelter = field(Facing.LEFT, tileRect(10f, 1f, 1f, 2f))

            shelter.exposed(bodyAt(7f)) shouldBe 0f
            shelter.exposed(bodyAt(6.8f)) shouldBe (0.25f plusOrMinus 0.001f)
            shelter.exposed(bodyAt(6f)) shouldBe 1f
        }

        it("stops the pocket at a block in the bottom row of the face") {
            val shelter = field(Facing.LEFT, tileRect(10f, 1f, 1f, 2f), tileRect(8f, 1f, 1f, 1f))

            shelter.exposed(bodyAt(9f)) shouldBe 0f
            shelter.exposed(bodyAt(8f, y = 2f)) shouldBe 1f
        }

        it("gives no pocket on a rock top") {
            field(Facing.LEFT, tileRect(10f, 1f, 2f, 2f)).exposed(bodyAt(10.5f, y = 3f)) shouldBe 1f
            field(Facing.LEFT, tileRect(10f, 1f, 2f, 1f)).exposed(bodyAt(10.5f, y = 2f)) shouldBe 1f
        }

        it("droops the pocket of a tall face toward its far end") {
            val shelter = field(Facing.LEFT, tileRect(10f, 1f, 2f, 3f))
            fun dot(x: Float, y: Float) = GameRectangle(x * PPM, y * PPM, 0.25f * PPM, 0.25f * PPM)

            shelter.exposed(dot(9.5f, 3.6f)) shouldBe 0f
            shelter.exposed(dot(7f, 3.6f)) shouldBe 1f
            shelter.exposed(bodyAt(7f)) shouldBe 0f
        }

        it("gives no shelter on the downwind side of the rock") {
            field(Facing.LEFT, tileRect(10f, 1f, 1f, 2f)).exposed(bodyAt(11.5f)) shouldBe 1f
        }

        it("gives no shelter on open floor") {
            field(Facing.LEFT).exposed(bodyAt(8.5f)) shouldBe 1f
        }
    }

    describe("the stairs, wind from the right") {

        val stairs = arrayOf(tileRect(10f, 1f, 2f, 1f), tileRect(12f, 1f, 2f, 2f))

        it("adds the pockets of both faces next to the low step") {
            val shelter = field(Facing.LEFT, *stairs)

            shelter.exposed(bodyAt(9f)) shouldBe 0f
            shelter.exposed(bodyAt(8.5f)) shouldBe (ONE_SIXTH plusOrMinus 0.001f)
            shelter.isSheltered(bodyAt(8.5f)).shouldBeTrue()
        }

        it("ends the upper pocket 1 tile past the low step") {
            val shelter = field(Facing.LEFT, *stairs)

            shelter.exposed(bodyAt(7f)) shouldBe (ONE_THIRD plusOrMinus 0.001f)
            shelter.isSheltered(bodyAt(7f)).shouldBeFalse()
        }

        it("holds a crouching body") {
            field(Facing.LEFT, *stairs).exposed(crouchAt(8.5f)) shouldBe 0f
        }
    }

    describe("the pockets, wind from the left") {

        it("gives the pocket on the right side of the rock") {
            val shelter = field(Facing.RIGHT, tileRect(10f, 1f, 1f, 2f))

            shelter.exposed(bodyAt(11f)) shouldBe 0f
            shelter.exposed(bodyAt(8.5f)) shouldBe 1f
        }

        it("gives a 1-tile-tall rock a 1-tile pocket") {
            val shelter = field(Facing.RIGHT, tileRect(10f, 1f, 1f, 1f))

            shelter.exposed(bodyAt(11f)) shouldBe (ONE_THIRD plusOrMinus 0.001f)
            shelter.exposed(crouchAt(11f)) shouldBe 0f
        }

        it("ends the pocket 3 tiles from the face") {
            val shelter = field(Facing.RIGHT, tileRect(10f, 1f, 1f, 2f))

            shelter.exposed(bodyAt(13f)) shouldBe 0f
            shelter.exposed(bodyAt(13.2f)) shouldBe (0.25f plusOrMinus 0.001f)
        }
    }

    describe("the overrides") {

        it("shelters a body in a StormLee rect on open floor") {
            field(Facing.LEFT, shelter = arrayOf(tileRect(5f, 1f, 3f, 3f, name = ShelterField.LEE)))
                .isSheltered(bodyAt(6f)).shouldBeTrue()
        }

        it("exposes a body in a StormExposed rect inside a StormLee rect") {
            val shelter = field(
                Facing.LEFT,
                shelter = arrayOf(
                    tileRect(5f, 1f, 6f, 3f, name = ShelterField.LEE),
                    tileRect(8f, 1f, 1f, 3f, name = ShelterField.EXPOSED)
                )
            )

            shelter.exposed(bodyAt(8f)) shouldBe 1f
            shelter.exposed(bodyAt(5.5f)) shouldBe 0f
        }

        it("exposes a body in a StormExposed rect behind a 2-tile-tall rock") {
            field(
                Facing.LEFT,
                tileRect(10f, 1f, 1f, 2f),
                shelter = arrayOf(tileRect(8f, 1f, 2f, 3f, name = ShelterField.EXPOSED))
            ).exposed(bodyAt(8.5f)) shouldBe 1f
        }

        it("throws for another name in the storm shelter layer") {
            shouldThrow<IllegalArgumentException> {
                field(Facing.LEFT, shelter = arrayOf(tileRect(5f, 1f, 3f, 3f, name = "StormLe")))
            }
        }
    }

    describe("the map loading") {

        it("takes no cover from a plain block with storm_cover=false") {
            field(Facing.LEFT, tileRect(10f, 1f, 1f, 2f, stormCover = false))
                .isSheltered(bodyAt(8.5f)).shouldBeFalse()
        }

        it("takes cover from a block named Block") {
            field(Facing.LEFT, tileRect(10f, 1f, 1f, 2f, name = "Block"))
                .isSheltered(bodyAt(8.5f)).shouldBeTrue()
        }

        it("takes cover from a named block only with storm_cover=true") {
            field(Facing.LEFT, tileRect(10f, 1f, 1f, 2f, name = "CrumblingBlock"))
                .isSheltered(bodyAt(8.5f)).shouldBeFalse()
            field(Facing.LEFT, tileRect(10f, 1f, 1f, 2f, name = "CrumblingBlock", stormCover = true))
                .isSheltered(bodyAt(8.5f)).shouldBeTrue()
        }

        it("reads the blocks_* layers and skips a hidden layer") {
            val rock = tileRect(10f, 1f, 1f, 2f)
            val shown = ShelterField().apply {
                load(tiledMap(mapLayer("${ConstKeys.BLOCKS}_rocks", rock)), zone, Facing.LEFT)
            }
            shown.isSheltered(bodyAt(8.5f)).shouldBeTrue()

            val hidden = ShelterField().apply {
                load(
                    tiledMap(mapLayer("${ConstKeys.BLOCKS}_rocks", rock).apply { isVisible = false }),
                    zone,
                    Facing.LEFT
                )
            }
            hidden.isSheltered(bodyAt(8.5f)).shouldBeFalse()
        }

        it("takes cover from a rock past the zone edge on the upwind side, within the pocket reach") {
            field(Facing.LEFT, tileRect(31f, 1f, 1f, 2f)).isSheltered(bodyAt(29f)).shouldBeTrue()
        }

        it("throws for a non-rectangle object with storm_cover=true") {
            val slope = PolygonMapObject(floatArrayOf(0f, 0f, PPM, 0f, PPM, PPM)).apply {
                properties.put(ConstKeys.STORM_COVER, true)
            }
            shouldThrow<IllegalArgumentException> { field(Facing.LEFT, slope) }
        }

        it("throws for a storm_cover value that is not a bool") {
            val rock = tileRect(10f, 1f, 1f, 2f).apply { properties.put(ConstKeys.STORM_COVER, "false") }
            shouldThrow<IllegalArgumentException> { field(Facing.LEFT, rock) }
        }
    }
})
