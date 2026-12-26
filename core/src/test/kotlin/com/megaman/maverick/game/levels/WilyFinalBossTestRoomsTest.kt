package com.megaman.maverick.game.levels

import com.badlogic.gdx.files.FileHandle
import com.badlogic.gdx.utils.XmlReader
import com.megaman.maverick.game.entities.blocks.WilyArenaPlatform
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import java.io.File

private const val TMX = "../assets/tiled_maps/tmx/"
private const val TILE = 32f

/** The stage's boss names an object that its map does not have, and no code reads the property. */
private val DEAD_REFERENCES = listOf("swoop_explosion_bounds")

private class MapObject(val element: XmlReader.Element) {
    val id: String = element.getAttribute("id")
    val name: String? = element.getAttribute("name", null)
    val x = element.getFloatAttribute("x")
    val y = element.getFloatAttribute("y")
    val width = element.getFloatAttribute("width", 0f)
    val height = element.getFloatAttribute("height", 0f)
    val properties: List<XmlReader.Element> =
        element.getChildByName("properties")?.getChildrenByName("property")?.toList() ?: emptyList()

    fun property(name: String) = properties.singleOrNull { it.getAttribute("name") == name }

    fun contains(other: MapObject) = other.x >= x && other.x + other.width <= x + width &&
        other.y >= y && other.y + other.height <= y + height
}

private class TmxMap(file: String) {
    private val root = XmlReader().parse(FileHandle(File(TMX + file)))
    val objects: Map<String, Pair<String, MapObject>> = root.getChildrenByName("objectgroup").flatMap { group ->
        group.getChildrenByName("object").map { it.getAttribute("id") to (group.getAttribute("name") to MapObject(it)) }
    }.toMap()

    fun layer(name: String) = objects.values.filter { it.first == name }.map { it.second }

    fun room(name: String) = layer("game_rooms").single { it.name == name }

    fun ref(owner: MapObject, property: String) = objects[owner.property(property)!!.getAttribute("value")]?.second
}

class WilyFinalBossTestRoomsTest : DescribeSpec({

    val stage = TmxMap(MaverickLevels.WILY_STAGE_3.tmxMapSource)
    val test = TmxMap(MaverickLevels.REFACTOR_TEST_077.tmxMapSource)
    val stageRoom = stage.room("wily_room")
    val stageBoss = stage.ref(
        owner = stageRoom,
        property = "object"
    )!!

    for (phase in 2..3) describe("the phase $phase test room of REFACTOR_TEST_077") {
        val room = test.room("wily_phase${phase}_boss")
        val boss = test.ref(
            owner = room,
            property = "object"
        )!!

        it("is a boss room whose boss is the final boss with $phase as its start phase") {
            room.property("event")!!.getAttribute("value") shouldBe "boss"
            boss.name shouldBe WilyFinalBoss.TAG
            boss.property(WilyFinalBoss.START_PHASE)!!.getAttribute("type") shouldBe "int"
            boss.property(WilyFinalBoss.START_PHASE)!!.getAttribute("value") shouldBe "$phase"
        }

        it("gives the boss each object of the stage's boss, at the same place in its arena") {
            val dx = room.x - stageRoom.x
            val dy = room.y - stageRoom.y
            val (references, deadReferences) = stageBoss.properties
                .filter { it.getAttribute("type", null) == "object" }
                .partition { stage.objects.containsKey(it.getAttribute("value")) }
            deadReferences.map { it.getAttribute("name") } shouldBe DEAD_REFERENCES
            references.shouldNotBeEmpty()
            references.forEach { property ->
                val name = property.getAttribute("name")
                withClue(name) {
                    val stageChild = stage.ref(
                        owner = stageBoss,
                        property = name
                    )!!
                    val child = test.ref(
                        owner = boss,
                        property = name
                    )
                    child shouldNotBe null
                    child!!.name shouldBe if (stageChild === stageRoom) room.name else stageChild.name
                    child.x shouldBe stageChild.x + dx
                    child.y shouldBe stageChild.y + dy
                }
            }
        }

        it("has an entry room above it with a player spawn") {
            val entry = test.room("wily_phase$phase")
            entry.y + entry.height shouldBe room.y
            test.layer("player").count { entry.contains(it) } shouldBe 1
        }
    }

    for ((map, roomName) in listOf(stage to "wily_room", test to "wily_phase2_boss", test to "wily_phase3_boss")) {
        describe("the arena $roomName") {
            it("has its two mid-air platforms as WilyArenaPlatform blocks, where WilyCapsuleStations keeps them") {
                val room = map.room(roomName)
                val platforms = map.layer("blocks").filter { it.name == WilyArenaPlatform.TAG && room.contains(it) }
                platforms.map { (it.x - room.x) / TILE }.sorted() shouldBe listOf(2f, 12f)
                platforms.forEach {
                    withClue("platform ${it.id}") {
                        (room.y + room.height - it.y) / TILE shouldBe 7f
                        it.width / TILE shouldBe 2f
                        it.height / TILE shouldBe 1f
                    }
                }
            }
        }
    }
})
