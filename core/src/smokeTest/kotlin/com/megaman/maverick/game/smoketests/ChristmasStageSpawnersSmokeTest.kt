package com.megaman.maverick.game.smoketests

import com.badlogic.gdx.files.FileHandle
import com.badlogic.gdx.utils.XmlReader
import com.megaman.maverick.game.entities.EntityClassResolver
import com.megaman.maverick.game.levels.MaverickLevels
import com.megaman.maverick.game.screens.levels.tiled.layers.SpawnersLayerBuilder
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import java.io.File

class ChristmasStageSpawnersSmokeTest : DescribeSpec({

    describe("the spawner layers of the Christmas stage") {

        it("name only entities that the resolver finds for the type of their layer") {
            val map = XmlReader().parse(FileHandle(File(MaverickLevels.CHRISTMAS_STAGE.source)))
            val resolver = EntityClassResolver()
            val unresolved = mutableListOf<String>()
            var resolved = 0

            map.getChildrenByNameRecursively("objectgroup").toList().forEach { layer ->
                val layerName = layer.getAttribute("name", null)
                val entityType = SpawnersLayerBuilder.entityTypeOf(layerName) ?: return@forEach
                layer.getChildrenByName("object").toList().forEach { mapObject ->
                    val name = mapObject.getAttribute("name", null) ?: return@forEach
                    try {
                        resolver.resolve(
                            entityType = entityType,
                            name = name
                        )
                        resolved++
                    } catch (_: ClassNotFoundException) {
                        unresolved.add("$layerName: $name (id=${mapObject.getAttribute("id")})")
                    }
                }
            }

            unresolved shouldBe emptyList()
            resolved shouldBeGreaterThan 0
        }
    }
})
