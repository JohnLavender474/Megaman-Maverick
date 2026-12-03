package com.megaman.maverick.game.weather

import com.badlogic.gdx.maps.MapObject
import com.badlogic.gdx.maps.objects.PolygonMapObject
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue

private const val PPM = ConstVals.PPM.toFloat()

class ShelterFieldTest : DescribeSpec({

    val zone = GameRectangle(0f, 0f, 30f * PPM, 14f * PPM)
    val floor = tileRect(0f, 0f, 30f, 1f)

    fun bodyAt(x: Float, y: Float = 1f) = GameRectangle(x * PPM, y * PPM, PPM, 1.5f * PPM)

    fun field(wind: Facing, vararg blocks: MapObject, shelter: Array<out MapObject> = emptyArray()) = ShelterField().apply {
        load(
            tiledMap(mapLayer(ConstKeys.BLOCKS, floor, *blocks), mapLayer(ConstKeys.STORM_SHELTER, *shelter)),
            zone,
            wind
        )
    }

    describe("the cover rule, wind from the right") {

        it("gives no shelter behind a 1-tile-tall rock") {
            field(Facing.LEFT, tileRect(10f, 1f, 1f, 1f)).isSheltered(bodyAt(8.5f)).shouldBeFalse()
        }

        it("gives shelter behind a 2-tile-tall rock") {
            field(Facing.LEFT, tileRect(10f, 1f, 1f, 2f)).isSheltered(bodyAt(8.5f)).shouldBeTrue()
        }

        it("gives shelter to a body that touches the rock") {
            field(Facing.LEFT, tileRect(10f, 1f, 1f, 2f)).isSheltered(bodyAt(9f)).shouldBeTrue()
        }

        it("gives shelter at a gap just under 3 tiles and none just over 3 tiles") {
            val shelter = field(Facing.LEFT, tileRect(10f, 1f, 1f, 2f))

            shelter.isSheltered(bodyAt(10f - 2.9f - 1f)).shouldBeTrue()
            shelter.isSheltered(bodyAt(10f - 3.1f - 1f)).shouldBeFalse()
        }

        it("gives shelter when the two probes hit different rects") {
            field(Facing.LEFT, tileRect(10f, 1f, 1f, 1f), tileRect(11f, 2f, 1f, 1f))
                .isSheltered(bodyAt(8.5f)).shouldBeTrue()
        }

        it("gives no shelter on the downwind side of the rock") {
            field(Facing.LEFT, tileRect(10f, 1f, 1f, 2f)).isSheltered(bodyAt(11.5f)).shouldBeFalse()
        }

        it("gives no shelter on open floor") {
            field(Facing.LEFT).isSheltered(bodyAt(8.5f)).shouldBeFalse()
        }
    }

    describe("the cover rule, wind from the left") {

        it("gives shelter on the right side of a 2-tile-tall rock") {
            field(Facing.RIGHT, tileRect(10f, 1f, 1f, 2f)).isSheltered(bodyAt(11.5f)).shouldBeTrue()
        }

        it("gives no shelter on the left side of the rock") {
            field(Facing.RIGHT, tileRect(10f, 1f, 1f, 2f)).isSheltered(bodyAt(8.5f)).shouldBeFalse()
        }

        it("gives shelter at a gap just under 3 tiles and none just over 3 tiles") {
            val shelter = field(Facing.RIGHT, tileRect(10f, 1f, 1f, 2f))

            shelter.isSheltered(bodyAt(11f + 2.9f)).shouldBeTrue()
            shelter.isSheltered(bodyAt(11f + 3.1f)).shouldBeFalse()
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

            shelter.isSheltered(bodyAt(8f)).shouldBeFalse()
            shelter.isSheltered(bodyAt(5.5f)).shouldBeTrue()
        }

        it("exposes a body in a StormExposed rect behind a 2-tile-tall rock") {
            field(
                Facing.LEFT,
                tileRect(10f, 1f, 1f, 2f),
                shelter = arrayOf(tileRect(8f, 1f, 2f, 3f, name = ShelterField.EXPOSED))
            ).isSheltered(bodyAt(8.5f)).shouldBeFalse()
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

        it("takes cover from a rock past the zone edge on the upwind side, within the probe reach") {
            field(Facing.LEFT, tileRect(30.5f, 1f, 1f, 2f)).isSheltered(bodyAt(28.5f)).shouldBeTrue()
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
