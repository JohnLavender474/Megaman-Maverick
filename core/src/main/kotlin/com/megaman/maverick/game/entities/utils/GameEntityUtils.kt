package com.megaman.maverick.game.entities.utils

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.camera.ICameraView
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.objects.GamePair
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.shapes.toGameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.cullables.CullableOnEvent
import com.maverick.game.engine.cullables.CullableOnUncontained
import com.maverick.game.engine.entities.GameEntity
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.ICullableEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.groups.GroupsComponent
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.factories.EntityFactories
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.getRotatedBounds
import com.megaman.maverick.game.utils.extensions.toGameRectangle
import com.megaman.maverick.game.utils.extensions.toProps
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getCenter

fun standardCullEvents(): ObjectSet<Any> =
    objectSetOf(EventType.BEGIN_ROOM_TRANS, EventType.GATE_INIT_OPENING, EventType.LEVEL_RESET)

/**
 * Listens through [MegaGameEntity.runnablesOnSpawn], which `super.onSpawn` runs: call it in `init()`. A call later
 * in `onSpawn` gets no events in this life, and leaks the listener in the next one.
 */
fun getStandardEventCullingLogic(
    entity: ICullableEntity,
    cullEvents: ObjectSet<Any> = standardCullEvents(),
    vararg additionalPredicates: (Event) -> Boolean
): CullableOnEvent {
    if (entity !is MegaGameEntity) throw IllegalArgumentException("Must be a MegaGameEntity: $entity")
    val cullableOnEvents = CullableOnEvent(
        { event -> cullEvents.contains(event.key) && additionalPredicates.all { it.invoke(event) } },
        cullEvents
    )
    val eventsMan = entity.services.events
    entity.runnablesOnSpawn.put(ConstKeys.CULL_EVENTS) { eventsMan.addListener(cullableOnEvents) }
    entity.runnablesOnDestroy.put(ConstKeys.CULL_EVENTS) { eventsMan.removeListener(cullableOnEvents) }
    return cullableOnEvents
}

/**
 * Culls [entity] at each level reset, and at a room transition or a room set into a room that [rooms] does not list.
 * The entity can fill [rooms] after this call, for example at each spawn.
 */
fun getRoomListCullingLogic(entity: ICullableEntity, rooms: ObjectSet<String>) = getStandardEventCullingLogic(
    entity = entity,
    cullEvents = objectSetOf(
        EventType.END_ROOM_TRANS,
        EventType.SET_TO_ROOM_NO_TRANS,
        EventType.LEVEL_RESET
    ),
    additionalPredicates = *arrayOf<(Event) -> Boolean>({ event ->
        val room = event.getProperty(ConstKeys.ROOM, RectangleMapObject::class)?.name
        event.key == EventType.LEVEL_RESET || room == null || !rooms.contains(room)
    })
)

fun getGameCameraCullingLogic(entity: IBodyEntity, timeToCull: Float = 1f) =
    getGameCameraCullingLogic((entity as MegaGameEntity).services.gameCamera, { entity.body.getBounds() }, timeToCull)

fun getGameCameraCullingLogic(camera: ICameraView, bounds: () -> GameRectangle, timeToCull: Float = 1f) =
    CullableOnUncontained({ camera.getRotatedBounds() }, { bounds().overlaps(it) }, timeToCull)

fun getUpdateWhenNearCameraPredicate(entity: IBodyEntity, buffer: Float): () -> Boolean {
    val camera = (entity as MegaGameEntity).services.gameCamera
    return predicate@{
        val window = GameObjectPools.fetch(GameRectangle::class)
            .set(camera.getRotatedBounds())
            .translate(-buffer, -buffer)
            .translateSize(2f * buffer, 2f * buffer)
        return@predicate window.overlaps(entity.body.getBounds())
    }
}

fun getUpdateWhenGroupNearCameraPredicate(
    entity: IBodyEntity,
    groups: Array<String>,
    buffer: Float
): () -> Boolean {
    val services = (entity as MegaGameEntity).services
    val camera = services.gameCamera
    val groupsSystem = services.groups
    return predicate@{
        val window = GameObjectPools.fetch(GameRectangle::class)
            .set(camera.getRotatedBounds())
            .translate(-buffer, -buffer)
            .translateSize(2f * buffer, 2f * buffer)
        for (i in 0 until groups.size) {
            val members = groupsSystem.getEntitiesInGroup(groups[i])
            for (member in members)
                if (member is IBodyEntity && window.overlaps(member.body.getBounds()))
                    return@predicate true
        }
        return@predicate false
    }
}

fun getStandardBodyDoUpdatePredicate(entity: IBodyEntity, spawnProps: Properties): () -> Boolean {
    val updateDistance = spawnProps.get("${ConstKeys.UPDATE}_${ConstKeys.DISTANCE}", Float::class)
        ?: return ConstVals.ALWAYS_UPDATE
    val buffer = updateDistance * ConstVals.PPM
    val groups = entity.getComponent(GroupsComponent::class)?.groups
    return when {
        groups != null && groups.notEmpty() -> {
            val names = Array<String>(groups.size)
            groups.forEach { names.add(it) }
            getUpdateWhenGroupNearCameraPredicate(entity, names, buffer)
        }

        else -> getUpdateWhenNearCameraPredicate(entity, buffer)
    }
}

fun convertObjectPropsToEntitySuppliers(props: Properties): Array<GamePair<() -> MegaGameEntity, Properties>> {
    val childEntitySuppliers = Array<GamePair<() -> MegaGameEntity, Properties>>()

    props.forEach { key, value ->
        if (value is RectangleMapObject) {
            val childProps = value.toProps()
            if (childProps.containsKey(ConstKeys.ENTITY_TYPE)) {
                val entityTypeString = childProps.get(ConstKeys.ENTITY_TYPE, String::class)!!
                val entityType = EntityType.valueOf(entityTypeString.uppercase())

                val childEntitySupplier: () -> MegaGameEntity = { EntityFactories.fetch(entityType, value.name)!! }

                GameLogger.debug(
                    "convertObjectPropsToEntities()", "entityType=$entityType,name=${value.name}"
                )

                childProps.put(ConstKeys.CHILD_KEY, key)
                childProps.put(ConstKeys.BOUNDS, value.rectangle.toGameRectangle(GameRectangle()))

                childEntitySuppliers.add(childEntitySupplier pairTo childProps)
            }
        }
    }

    return childEntitySuppliers
}

fun standardOnTeleportStart(entity: GameEntity) {
    GameLogger.debug("standardOnTeleportStart()", "entity=$entity")
    if (entity is IBodyEntity) {
        val body = entity.body
        body.physics.velocity.setZero()
        body.physics.collisionOn = false
        body.physics.gravityOn = false
        body.forEachFixture { fixture -> fixture.setActive(false) }
    }
    if (entity is ISpritesEntity) entity.sprites.forEach { it.value.hidden = true }
}

fun standardOnTeleportEnd(entity: GameEntity) {
    GameLogger.debug("standardOnTeleportEnd()", "entity=$entity")
    if (entity is IBodyEntity) {
        val body = entity.body
        body.physics.velocity.setZero()
        body.physics.collisionOn = true
        body.physics.gravityOn = true
        body.forEachFixture { fixture -> fixture.setActive(true) }
    }
    if (entity is ISpritesEntity) entity.sprites.forEach { it.value.hidden = false }
}

fun IBodyEntity.moveTowards(target: Vector2, speed: Float, lerp: Boolean = false, lerpScalar: Float = 1f) {
    val velocity = GameObjectPools.fetch(Vector2::class)
        .set(target)
        .sub(body.getCenter())
        .nor()
        .scl(speed)

    if (lerp) body.physics.velocity.lerp(velocity, lerpScalar * Gdx.graphics.deltaTime)
    else body.physics.velocity.set(velocity)
}

fun delayNextPossibleSpawn(services: MegaServices, tag: String, mapObjectId: Int, delay: Float) {
    val key = "$tag/$mapObjectId"
    val timer = Timer(delay).setRunOnFinished {
        services.runQueue.addLast {
            services.updatables.remove(key)
        }
    }
    services.updatables.put(key, timer)
}

fun isNextPossibleSpawnDelayed(services: MegaServices, tag: String, mapObjectId: Int): Boolean {
    val key = "$tag/$mapObjectId"
    val timer = services.updatables.get(key) as Timer?
    return timer != null && !timer.isFinished()
}

fun onMaxSpawnedByTag(tag: String, max: Int, onMax: (ObjectSet<MegaGameEntity>) -> Unit): Boolean {
    val setOfAll = MegaGameEntities.getOfTag(tag)
    if (setOfAll.size <= max) return false
    onMax.invoke(setOfAll)
    return true
}
