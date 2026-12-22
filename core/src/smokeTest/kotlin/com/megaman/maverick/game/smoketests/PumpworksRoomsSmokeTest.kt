package com.megaman.maverick.game.smoketests

import com.badlogic.gdx.files.FileHandle
import com.badlogic.gdx.math.Rectangle
import com.badlogic.gdx.utils.XmlReader
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.special.SandstormZone
import com.megaman.maverick.game.levels.MaverickLevels
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.shouldBe
import java.io.File

private fun XmlReader.Element.bounds() = Rectangle(
    getFloatAttribute("x"),
    getFloatAttribute("y"),
    getFloatAttribute("width"),
    getFloatAttribute("height")
)

class PumpworksRoomsSmokeTest : DescribeSpec({

    describe("the rooms inside the pumpworks of Desert Man") {
        val map = XmlReader().parse(FileHandle(File(MaverickLevels.DESERT_MAN.source)))
        val objects = map.getChildrenByNameRecursively("object").toList()
        val zones = objects.filter { it.getAttribute("name", "") == SandstormZone.TAG }

        listOf("storm_pump_house", "storm_cistern", "storm_roofs").forEach { roomName ->
            it("keeps every sandstorm zone out of $roomName") {
                val room = objects.first { it.getAttribute("name", "") == roomName }.bounds()

                zones.shouldNotBeEmpty()
                zones.forEach { zone ->
                    val stormRooms = zone.getChildrenByNameRecursively("property")
                        .first { it.getAttribute("name") == ConstKeys.ROOM }
                        .getAttribute("value")
                        .split(",")
                        .map { it.trim() }
                    withClue("zone ${zone.getAttribute("id")}") {
                        stormRooms shouldNotContain roomName
                        zone.bounds().overlaps(room) shouldBe false
                    }
                }
            }
        }
    }
})
