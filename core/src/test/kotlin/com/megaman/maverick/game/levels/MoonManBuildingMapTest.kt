package com.megaman.maverick.game.levels

import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.math.abs
import org.w3c.dom.Element

private const val TILE = 32f
private const val BUILDING_BACKGROUND = "LunarMeteorShower"

private class MapObject(val layer: String, element: Element) {
    val id: String = element.getAttribute("id")
    val name: String = element.getAttribute("name")
    val x = element.getAttribute("x").toFloat() / TILE
    val y = element.getAttribute("y").toFloat() / TILE
    val width = element.getAttribute("width").ifEmpty { "0" }.toFloat() / TILE
    val height = element.getAttribute("height").ifEmpty { "0" }.toFloat() / TILE
    val props = element.properties()

    fun contains(other: MapObject) =
        other.x >= x && other.x < x + width && other.y >= y && other.y < y + height
}

private fun Element.children(tag: String): List<Element> {
    val nodes = childNodes
    return (0 until nodes.length).map { nodes.item(it) }.filterIsInstance<Element>().filter { it.tagName == tag }
}

private fun Element.properties() = children("properties").flatMap { it.children("property") }
    .associate { it.getAttribute("name") to it.getAttribute("value") }

class MoonManBuildingMapTest : DescribeSpec({

    val root = DocumentBuilderFactory.newInstance().newDocumentBuilder()
        .parse(File("../assets/${MaverickLevels.MOON_MAN.source}")).documentElement
    val layers = root.children("objectgroup")
    val objects = layers.flatMap { layer ->
        layer.children("object").map { MapObject(layer = layer.getAttribute("name"), element = it) }
    }
    val rooms = objects.filter { it.layer == "game_rooms" }.associateBy { it.name }
    val building = listOf(
        "entry_lock", "facility_1", "intake_hall", "lift_shaft", "facility_2", "cargo_bay", "view_deck", "facility_3",
        "exit_lock"
    )
    val gates = objects.filter { it.name == "Gate" }
    val switches = objects.filter { it.name == "GravitySwitcharoo" }

    fun gateInto(room: String) = gates.single { it.props["room"] == room }

    describe("the route through the building") {
        it("goes room by room from the entry lock to the boss") {
            val route = building + listOf("room14", "boss_room")
            for (i in 1 until route.size) withClue(route[i]) {
                val from = rooms.getValue(route[i - 1])
                val gate = gateInto(route[i])
                gate.x shouldBe from.x + from.width - 1f
                (gate.y >= from.y && gate.y + gate.height <= from.y + from.height) shouldBe true
                rooms.getValue(route[i]).x shouldBe from.x + from.width
            }
        }

        it("ends each room that turns gravity with an up switch right before its gate") {
            building.zipWithNext().forEach { (room, next) ->
                val inRoom = switches.filter { it.props["spawn_room"] == room }
                if (inRoom.any { it.props["direction"] != "up" }) withClue(room) {
                    val gate = gateInto(next)
                    val last = inRoom.filter { it.y >= gate.y && it.y < gate.y + gate.height }.maxByOrNull { it.x }!!
                    last.props["direction"] shouldBe "up"
                    (gate.x - last.x <= 3f) shouldBe true
                }
            }
        }
    }

    describe("the pan through each gate of the building") {
        it("goes right, by the room centers or by its trans_direction") {
            (building + "room14").zipWithNext().forEach { (room, next) ->
                val from = rooms.getValue(room)
                val to = rooms.getValue(next)
                val offsetX = to.x + to.width / 2f - from.x - from.width / 2f
                val offsetY = to.y + to.height / 2f - from.y - from.height / 2f
                withClue(next) {
                    if (abs(offsetY) >= offsetX) gateInto(next).props["trans_direction"] shouldBe "right"
                }
            }
        }
    }

    describe("the background of the building") {
        val triggers = objects.filter { it.name == "EventTrigger" && it.layer == "specials_backgrounds" }

        fun roomsOf(event: String, background: String) = triggers
            .filter { it.props["event_type"] == event && background in it.props.getValue("backgrounds").split(",") }
            .flatMap { it.props.getValue("spawn_room").split(",") }

        val inside = building - setOf("entry_lock", "exit_lock")
        val outside = rooms.keys - building.toSet()

        it("starts hidden") {
            layers.single { it.getAttribute("name") == "backgrounds" }.properties()["hidden_backgrounds"] shouldBe
                BUILDING_BACKGROUND
        }

        it("shows in the building, and the space backgrounds in every other room") {
            roomsOf("show_backgrounds", BUILDING_BACKGROUND) shouldContainExactlyInAnyOrder inside
            roomsOf("hide_backgrounds", BUILDING_BACKGROUND) shouldContainExactlyInAnyOrder outside
            objects.filter { it.layer == "backgrounds" && it.name != BUILDING_BACKGROUND }.forEach { space ->
                withClue(space.name) {
                    roomsOf("hide_backgrounds", space.name) shouldContainExactlyInAnyOrder inside
                    roomsOf("show_backgrounds", space.name) shouldContainExactlyInAnyOrder outside
                }
            }
        }

        it("is set at a level reset, before the players beam in") {
            triggers.filterNot { it.props["spawn_on_level_reset"] == "true" }.map { it.id }.shouldBeEmpty()
        }

        it("does not change on the way into a lock") {
            triggers.flatMap { it.props.getValue("spawn_room").split(",") }
                .filter { it == "entry_lock" || it == "exit_lock" }.shouldBeEmpty()
        }
    }

    describe("the gauntlets of the building") {
        listOf("facility_1", "facility_2", "facility_3").forEach { room ->
            it("has one enemy less in each wave of $room on normal") {
                val master = objects.single { it.name == "GauntletMaster" && it.props["room"] == room }
                val waves = master.props.filterKeys { it.startsWith("wave_") && it.count { c -> c == '_' } == 2 }
                    .entries.groupBy({ it.key.split("_")[1] }, { entry -> objects.single { it.id == entry.value } })
                waves shouldNotBe emptyMap<String, List<MapObject>>()
                waves.forEach { (wave, enemies) ->
                    withClue("wave $wave") {
                        enemies.count { it.props["hard_mode_only"] == "true" } shouldBe 1
                        enemies.all { rooms.getValue(room).contains(it) && "spawn_blink" in it.props } shouldBe true
                    }
                }
            }
        }

        it("locks the gate behind each gauntlet with its key") {
            listOf("intake_hall", "cargo_bay", "exit_lock")
                .map { gateInto(it).props["gauntlet_key"] } shouldContainExactly listOf("f1", "f2", "f3")
        }
    }

    describe("the lamps of the building") {
        it("spawn with the room they hang in") {
            val lamps = objects.filter { it.name == "FacilityLamp" }
            building.forEach { room -> withClue(room) { lamps.any { it.props["spawn_room"] == room } shouldBe true } }
            lamps.filterNot { lamp ->
                val room = rooms.getValue(lamp.props.getValue("spawn_room"))
                lamp.x >= room.x && lamp.x + lamp.width <= room.x + room.width && room.contains(lamp)
            }.map { it.id }.shouldBeEmpty()
        }
    }
})
