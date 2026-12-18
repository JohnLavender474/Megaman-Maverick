package com.megaman.maverick.game.spawns

import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.decorations.FallingLeaves
import com.megaman.maverick.game.entities.decorations.Lantern
import com.megaman.maverick.game.entities.decorations.Snowfall
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.screens.levels.spawns.SpawnType
import com.megaman.maverick.game.screens.levels.tiled.layers.SpawnersLayerBuilder
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class SpawnRoomEventsTest : DescribeSpec({

    val defaults = setOf<Any>(EventType.PLAYER_READY, EventType.BEGIN_ROOM_TRANS, EventType.SET_TO_ROOM_NO_TRANS)

    it("accepts the 3 default events with no spawn_on_level_reset prop") {
        SpawnersLayerBuilder.spawnRoomEvents(Properties(), Lantern::class).toSet() shouldBe defaults
    }

    it("adds LEVEL_RESET when spawn_on_level_reset is true") {
        SpawnersLayerBuilder.spawnRoomEvents(props(SpawnType.SPAWN_ON_LEVEL_RESET pairTo true), Lantern::class).toSet() shouldBe
            defaults + EventType.LEVEL_RESET
    }

    it("does not add LEVEL_RESET when spawn_on_level_reset is false") {
        SpawnersLayerBuilder.spawnRoomEvents(props(SpawnType.SPAWN_ON_LEVEL_RESET pairTo false), Lantern::class).toSet() shouldBe
            defaults
    }

    it("accepts only the listed events when the events prop is set") {
        SpawnersLayerBuilder.spawnRoomEvents(
            props(ConstKeys.EVENTS pairTo "player_ready,end_room_trans", SpawnType.SPAWN_ON_LEVEL_RESET pairTo true),
            Snowfall::class
        ).toSet() shouldBe setOf<Any>(EventType.PLAYER_READY, EventType.END_ROOM_TRANS)
    }

    it("accepts a listed event outside the room events, such as END_BOSS_SPAWN") {
        SpawnersLayerBuilder.spawnRoomEvents(props(ConstKeys.EVENTS pairTo "end_boss_spawn"), Lantern::class).toSet() shouldBe
            setOf<Any>(EventType.END_BOSS_SPAWN)
    }

    it("adds LEVEL_RESET for a room weather emitter, so its weather is in the air at the beam-in") {
        SpawnersLayerBuilder.spawnRoomEvents(Properties(), Snowfall::class).toSet() shouldBe
            defaults + EventType.LEVEL_RESET
        SpawnersLayerBuilder.spawnRoomEvents(Properties(), FallingLeaves::class).toSet() shouldBe
            defaults + EventType.LEVEL_RESET
    }
})
