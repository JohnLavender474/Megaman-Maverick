package com.megaman.maverick.game.screens.levels.tiled.layers

import com.badlogic.gdx.maps.MapLayer
import com.badlogic.gdx.maps.MapLayers
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.screens.levels.blackhole.BlackHoleOutlet
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeSameInstanceAs
import io.mockk.mockk

private const val OUTLET_ID = 77

class BlackHoleOutletsLayerBuilderTest : DescribeSpec({

    fun mapObject(name: String, x: Float, width: Float = 32f) = RectangleMapObject(x, 0f, width, 64f).also {
        it.name = name
    }

    val firstRoom = mapObject(
        name = "first",
        x = 0f,
        width = 1000f
    )
    val secondRoom = mapObject(
        name = "second",
        x = 1000f,
        width = 1000f
    )
    val spawn = mapObject(
        name = "0",
        x = 96f
    )

    fun build(checkpoint: RectangleMapObject?, x: Float): Array<BlackHoleOutlet> {
        val outlet = mapObject(
            name = "BlackHoleOutlet",
            x = x,
            width = 96f
        )
        outlet.properties.put(ConstKeys.ID, OUTLET_ID)
        outlet.properties.put(ConstKeys.CHECKPOINT, checkpoint)
        val layer = MapLayer().also { it.objects.add(outlet) }
        val result = props(
            ConstKeys.GAME_ROOMS pairTo gdxArrayOf(firstRoom, secondRoom),
            "${ConstKeys.PLAYER}_${ConstKeys.SPAWNS}" pairTo gdxArrayOf(spawn)
        )
        BlackHoleOutletsLayerBuilder().build(
            layer = layer,
            returnProps = result
        )
        @Suppress("UNCHECKED_CAST")
        return result.get(ConstKeys.BLACK_HOLE_OUTLETS) as Array<BlackHoleOutlet>
    }

    fun messageOf(checkpoint: RectangleMapObject?, x: Float) = shouldThrow<InvalidBlackHoleOutletException> {
        build(
            checkpoint = checkpoint,
            x = x
        )
    }.message!!

    it("reads the bounds and the checkpoint object of an outlet") {
        val outlets = build(
            checkpoint = spawn,
            x = 640f
        )

        outlets.size shouldBe 1
        outlets[0].checkpoint shouldBeSameInstanceAs spawn
        outlets[0].bounds shouldBe GameRectangle(
            x = 640f,
            y = 0f,
            width = 96f,
            height = 64f
        )
    }

    it("throws with the object id for an outlet with no checkpoint") {
        val message = messageOf(
            checkpoint = null,
            x = 640f
        )

        message shouldContain "id=$OUTLET_ID"
        message shouldContain "no checkpoint"
    }

    it("throws with the object id for a link to an object that is not a player spawn, also with the name of one") {
        val message = messageOf(
            checkpoint = mapObject(
                name = "0",
                x = 96f
            ),
            x = 640f
        )

        message shouldContain "id=$OUTLET_ID"
        message shouldContain "not a player spawn"
    }

    it("throws with the object id for an outlet in another room than its checkpoint") {
        val message = messageOf(
            checkpoint = spawn,
            x = 1200f
        )

        message shouldContain "id=$OUTLET_ID"
        message shouldContain "in room 'second'"
        message shouldContain "in room 'first'"
    }

    it("reads the rooms and the spawns also when the outlet layer comes before them in the map") {
        fun layerOf(name: String, mapObject: RectangleMapObject) = MapLayer().also {
            it.name = name
            it.objects.add(mapObject)
        }

        val outlet = mapObject(
            name = "BlackHoleOutlet",
            x = 640f,
            width = 96f
        )
        outlet.properties.put(ConstKeys.CHECKPOINT, spawn)
        val layers = MapLayers()
        layers.add(
            layerOf(
                name = ConstKeys.BLACK_HOLE_OUTLETS,
                mapObject = outlet
            )
        )
        layers.add(
            layerOf(
                name = ConstKeys.PLAYER,
                mapObject = spawn
            )
        )
        layers.add(
            layerOf(
                name = ConstKeys.GAME_ROOMS,
                mapObject = firstRoom
            )
        )
        val result = props()
        val builders = MegaMapLayerBuilders(
            MegaMapLayerBuildersParams(
                game = mockk(),
                spawnCameraBounds = GameRectangle()
            )
        )

        builders.build(
            layers = layers,
            returnProps = result
        )

        @Suppress("UNCHECKED_CAST")
        val outlets = result.get(ConstKeys.BLACK_HOLE_OUTLETS) as Array<BlackHoleOutlet>
        outlets.size shouldBe 1
        outlets[0].checkpoint shouldBeSameInstanceAs spawn
    }
})
