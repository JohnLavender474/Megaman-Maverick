package com.megaman.maverick.game.spawns

import com.badlogic.gdx.files.FileHandle
import com.badlogic.gdx.utils.XmlReader
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.megaman.maverick.game.entities.special.EventTrigger
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.screens.levels.spawns.SpawnType
import com.megaman.maverick.game.screens.levels.tiled.layers.SpawnersLayerBuilder.Companion.spawnRoomEvents
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.shouldBe
import java.io.File

private const val MAP = "../assets/tiled_maps/tmx/WilyStage3_v4.tmx"

/** The property of a trigger that lists its own events. */
private const val FIRES_ONLY_AT_ITS_OWN_EVENTS = "events"

class WilyStage3BackgroundTriggersTest : DescribeSpec({

    describe("the background triggers of Wily stage 3") {

        it("fire on the level reset, so a start or a respawn does not wait for ready to show the background") {
            val triggers = XmlReader().parse(FileHandle(File(MAP)))
                .getChildrenByName("objectgroup")
                .single { it.getAttribute("name") == "specials_backgrounds" }
                .getChildrenByName("object")
                .map { obj ->
                    obj.getAttribute("id") to obj.getChildByName("properties").getChildrenByName("property")
                        .associate { it.getAttribute("name") to it.getAttribute("value") }
                }
                .filter { (_, properties) -> FIRES_ONLY_AT_ITS_OWN_EVENTS !in properties }

            triggers.shouldNotBeEmpty()

            val missing = triggers.filterNot { (_, properties) ->
                val onReset = properties[SpawnType.SPAWN_ON_LEVEL_RESET].toBoolean()
                spawnRoomEvents(
                    spawnProps = props(SpawnType.SPAWN_ON_LEVEL_RESET pairTo onReset),
                    clazz = EventTrigger::class
                ).contains(EventType.LEVEL_RESET)
            }.map { it.first }

            missing shouldBe emptyList()
        }
    }
})
