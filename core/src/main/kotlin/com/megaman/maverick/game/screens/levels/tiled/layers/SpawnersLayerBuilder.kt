package com.megaman.maverick.game.screens.levels.tiled.layers

import com.badlogic.gdx.maps.MapLayer
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.Disposable
import com.badlogic.gdx.utils.ObjectSet
import com.badlogic.gdx.utils.OrderedSet
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.interfaces.UpdatePredicate
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.screens.levels.tiledmap.builders.ITiledMapLayerBuilder
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegamanMaverickGame
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.decorations.FallingLeaves
import com.megaman.maverick.game.entities.decorations.Snowfall
import com.megaman.maverick.game.entities.special.SandstormZone
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.events.readEventTypes
import com.megaman.maverick.game.screens.levels.spawns.SpawnType
import com.megaman.maverick.game.spawns.ISpawner
import com.megaman.maverick.game.spawns.Spawn
import com.megaman.maverick.game.spawns.SpawnerFactory
import com.megaman.maverick.game.spawns.SpawnerShapeFactory
import com.megaman.maverick.game.utils.extensions.convertToProps
import kotlin.reflect.KClass

class SpawnersLayerBuilder(private val params: MegaMapLayerBuildersParams) : ITiledMapLayerBuilder {

    companion object {
        const val TAG = "SpawnersLayerBuilder"

        fun rearmMargin(spawnProps: Properties, name: String): Float {
            val tiles = spawnProps.getOrDefault(ConstKeys.REARM_MARGIN, 0f, Float::class)
            if (tiles < 0f) throw IllegalArgumentException(
                "Map object $name (id=${spawnProps.get(ConstKeys.ID)}) has ${ConstKeys.REARM_MARGIN}=$tiles. " +
                    "Set it to 0 or more tiles, or remove it."
            )
            return tiles * ConstVals.PPM
        }

        /**
         * The events on which a `spawn_room` spawner tests its room. A room weather emitter also spawns on
         * `LEVEL_RESET`: the room bounds set the current room at the reset with no room event, so with only the
         * defaults its weather would wait for `PLAYER_READY`, after the beam-in.
         */
        fun spawnRoomEvents(spawnProps: Properties, clazz: KClass<out MegaGameEntity>): ObjectSet<Any> {
            val events = ObjectSet<Any>()
            val listed = spawnProps.get(ConstKeys.EVENTS, String::class)
            if (listed != null) {
                readEventTypes(listed, "Map object (id=${spawnProps.get(ConstKeys.ID)}, ${ConstKeys.EVENTS})", events)
                return events
            }
            events.addAll(EventType.PLAYER_READY, EventType.BEGIN_ROOM_TRANS, EventType.SET_TO_ROOM_NO_TRANS)
            if (spawnProps.getOrDefault(SpawnType.SPAWN_ON_LEVEL_RESET, false, Boolean::class) ||
                isRoomWeather(clazz)
            ) events.add(EventType.LEVEL_RESET)
            return events
        }

        /**
         * The rooms whose reset in place respawns the entity. A plain block is a wall and never changes, and a map
         * object with its own events list spawns on those events alone.
         */
        fun resetRooms(
            spawnProps: Properties,
            clazz: KClass<out MegaGameEntity>,
            roomNames: Iterable<String>
        ): ObjectSet<String> {
            val rooms = ObjectSet<String>()
            if (clazz != Block::class && !spawnProps.containsKey(ConstKeys.EVENTS)) roomNames.forEach { rooms.add(it) }
            return rooms
        }

        private fun isRoomWeather(clazz: KClass<out MegaGameEntity>) = when (clazz) {
            Snowfall::class, FallingLeaves::class -> true
            else -> false
        }

        private fun predBasedOnRoomTrans(game: MegamanMaverickGame): UpdatePredicate {
            return UpdatePredicate { !game.levelState.roomTransition }
        }
    }

    private val stormWarmUp = Runnable {
        val layers = params.game.services.stormLayers
        layers.warmUp()
        layers.stripArt(params.game.assets)
    }

    private fun loadRunnableOf(clazz: KClass<out MegaGameEntity>): Runnable? = when (clazz) {
        SandstormZone::class -> stormWarmUp
        else -> null
    }

    override fun build(layer: MapLayer, returnProps: Properties) {
        val game = params.game

        if (!returnProps.containsKey(ConstKeys.DISPOSABLES)) returnProps.put(ConstKeys.DISPOSABLES, Array<Disposable>())
        val disposables = returnProps.get(ConstKeys.DISPOSABLES) as Array<Disposable>

        if (!returnProps.containsKey(ConstKeys.SPAWNERS)) returnProps.put(ConstKeys.SPAWNERS, Array<ISpawner>())
        val spawners = returnProps.get(ConstKeys.SPAWNERS) as Array<ISpawner>

        if (!returnProps.containsKey(ConstKeys.LOAD_RUNNABLES))
            returnProps.put(ConstKeys.LOAD_RUNNABLES, OrderedSet<Runnable>())
        val loadRunnables = returnProps.get(ConstKeys.LOAD_RUNNABLES) as OrderedSet<Runnable>

        val entityType = when (MegaMapLayerBuilders.getLayerKey(layer.name)) {
            ConstKeys.DECORATIONS -> EntityType.DECORATION
            ConstKeys.ENEMIES -> EntityType.ENEMY
            ConstKeys.ITEMS -> EntityType.ITEM
            ConstKeys.BLOCKS -> EntityType.BLOCK
            ConstKeys.SPECIALS -> EntityType.SPECIAL
            ConstKeys.HAZARDS -> EntityType.HAZARD
            ConstKeys.PROJECTILES -> EntityType.PROJECTILE
            else -> throw IllegalArgumentException("Unknown spawner type: ${layer.name}")
        }

        GameLogger.debug(TAG, "build(): layerName=${layer.name}, entityType=$entityType")

        val shouldTestSpawnerPredicate: UpdatePredicate = when (entityType) {
            EntityType.BLOCK, EntityType.HAZARD, EntityType.SPECIAL, EntityType.DECORATION -> UpdatePredicate.ALWAYS_TRUE
            else -> predBasedOnRoomTrans(game)
        }

        layer.objects.forEach {
            val spawnProps = it.convertToProps()

            var name = it.name
            if (name == null) name = when (entityType) {
                EntityType.BLOCK -> Block.TAG
                else -> throw IllegalStateException("Name cannot be blank in layer ${layer.name}: spawnProps=$spawnProps")
            }

            val clazz: KClass<out MegaGameEntity>
            try {
                clazz = game.services.entityClassResolver.resolve(entityType, name)
            } catch (e: Exception) {
                GameLogger.error(
                    TAG, "Failed to create spawner for entity: name=${name}, layer.name=${layer.name}", e
                )

                return@forEach
            }

            loadRunnableOf(clazz)?.let { runnable -> loadRunnables.add(runnable) }

            val spawnType = spawnProps.get(ConstKeys.SPAWN_TYPE, String::class)
            if (spawnType == SpawnType.SPAWN_NOW) {
                val entity = MegaEntityFactory.fetch(clazz) ?: throw IllegalStateException(
                    "Entity of type $entityType not found: $name"
                )

                entity.spawn(spawnProps)

                return@forEach
            }

            val spawnSupplier = {
                val entity = MegaEntityFactory.fetch(clazz) ?: throw IllegalStateException(
                    "Entity of type $entityType not found: $name"
                )
                Spawn(entity, spawnProps)
            }

            val respawnable = spawnProps.getOrDefault(ConstKeys.RESPAWNABLE, true, Boolean::class)

            when (spawnType) {
                SpawnType.SPAWN_ROOM -> {
                    val roomNames = it.properties.get(SpawnType.SPAWN_ROOM, String::class.java)!!
                        .split(",").map { s -> s.trim() }.toHashSet()

                    GameLogger.debug(TAG, "build(): adding SPAWN_ROOM spawner: entity=${name}, rooms=$roomNames")

                    val eventsToAccept = spawnRoomEvents(spawnProps, clazz)

                    val spawner = SpawnerFactory.spawnerForOnEvent(
                        predicate = predicate@{ event ->
                            if (!eventsToAccept.contains(event.key)) return@predicate false

                            val currentRoomName = game.levelState.currentRoom?.name
                            val shouldSpawn = roomNames.contains(currentRoomName)

                            GameLogger.debug(
                                TAG,
                                "build(): " +
                                    "entity=$name, " +
                                    "entityRooms=$roomNames, " +
                                    "shouldSpawn=$shouldSpawn, " +
                                    "currentRoom=$currentRoomName"
                            )

                            return@predicate shouldSpawn
                        },
                        eventKeyMask = eventsToAccept,
                        respawnable = respawnable,
                        spawnSupplier = spawnSupplier,
                        shouldTest = shouldTestSpawnerPredicate,
                        resetRooms = resetRooms(
                            spawnProps = spawnProps,
                            clazz = clazz,
                            roomNames = roomNames
                        )
                    )
                    spawners.add(spawner)

                    game.events.addListener(spawner)
                    disposables.add { game.events.removeListener(spawner) }
                }

                SpawnType.SPAWN_EVENT -> {
                    val events = ObjectSet<Any>()

                    readEventTypes(
                        spawnProps.get(ConstKeys.EVENTS, String::class)!!,
                        "$name (id=${spawnProps.get(ConstKeys.ID)}, ${ConstKeys.EVENTS})",
                        events
                    )

                    val spawner = SpawnerFactory.spawnerForWhenEventCalled(
                        events = events,
                        respawnable = respawnable,
                        spawnSupplier = spawnSupplier,
                        shouldTest = shouldTestSpawnerPredicate
                    )
                    spawners.add(spawner)

                    GameLogger.debug(TAG, "build(): adding SPAWN_EVENT spawne: entity=$name")

                    game.events.addListener(spawner)
                    disposables.add { game.events.removeListener(spawner) }
                }

                else -> {
                    val spawner = SpawnerFactory.spawnerForWhenInCamera(
                        cameraBounds = params.spawnCameraBounds,
                        spawnShape = SpawnerShapeFactory.getSpawnShape(entityType, it),
                        respawnable = respawnable,
                        spawnSupplier = spawnSupplier,
                        shouldTest = shouldTestSpawnerPredicate,
                        rearmMargin = rearmMargin(spawnProps, name)
                    )
                    spawners.add(spawner)

                    GameLogger.debug(TAG, "build(): adding GAME_CAM_BOUNDS spawner: entity=${it.name}")
                }
            }
        }
    }
}
