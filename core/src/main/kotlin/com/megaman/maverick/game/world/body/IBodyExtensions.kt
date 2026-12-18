package com.megaman.maverick.game.world.body

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.IBody
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.entities.contracts.IWater
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.players.asPlayer
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.utils.extensions.getRotatedBounds
import com.megaman.maverick.game.world.wrap.seamShiftOf
import com.megaman.maverick.game.world.wrap.wrapRegion

fun IBody.defaultDoUpdate(): Boolean {
    val services = getEntity().services
    if (getEntity().asPlayer == null && services.gameCamera.rotating) return false
    return when (type) {
        // NOTE: an ABSTRACT body that can be spawned OUTSIDE the camera must have its velocity set in
        // `onSpawn`, not only in `body.preProcess`. The `preProcess` function runs only for bodies the
        // world system actually processes, which is exactly what this predicate decides, so a body that
        // starts off-camera at zero velocity can never assign itself one: it stays frozen at its spawn
        // point until it is culled. See `Asteroid.onSpawn` for the fix pattern.
        BodyType.ABSTRACT -> overlapsGameCam() || !physics.velocity.isZero
        else -> true
    }
}

fun IBody.overlapsGameCam(): Boolean {
    val entity = getEntity()
    val services = entity.services
    val view = services.gameCamera.getRotatedBounds()
    val bounds = getBounds()
    if (bounds.overlaps(view)) return true
    val region = services.levelState.wrapRegion(GameObjectPools.fetch(GameRectangle::class))
    val dx = seamShiftOf(entity = entity, body = this, bounds = bounds, region = region)
    return dx != 0f && bounds.translate(dx, 0f).overlaps(view)
}

fun IBody.getBounds() = getBounds(GameObjectPools.fetch(GameRectangle::class))

fun IBody.getPosition() = getPosition(GameObjectPools.fetch(Vector2::class))

fun IBody.getCenter() = getCenter(GameObjectPools.fetch(Vector2::class))

fun IBody.setCenterX(x: Float): IBody {
    val center = getCenter()
    setCenter(x, center.y)
    return this
}

fun IBody.setCenterY(y: Float): IBody {
    val center = getCenter()
    setCenter(center.x, y)
    return this
}

fun IBody.getSize() = getSize(GameObjectPools.fetch(Vector2::class))

fun IBody.getPositionPoint(position: Position) =
    getPositionPoint(position, GameObjectPools.fetch(Vector2::class))

fun IBody.setEntity(entity: IBodyEntity) {
    forEachFixture { it.setEntity(entity) }
    putProperty(ConstKeys.ENTITY, entity)
}

fun IBody.getEntity(): MegaGameEntity = getProperty(ConstKeys.ENTITY) as MegaGameEntity

fun IBody.getPositionDelta(): Vector2 {
    val prior = getProperty(ConstKeys.PRIOR, Vector2::class)!!
    val current = getPosition().cpy()
    return current.sub(prior)
}

fun IBody.hasBlockFilters(): Boolean {
    val filters = getBlockFilters()
    return filters != null && !filters.isEmpty
}

fun IBody.getBlockFilters(): Array<(dynamic: IGameEntity, static: IGameEntity) -> Boolean>? =
    getProperty(ConstKeys.BLOCK_FILTERS) as Array<(IGameEntity, IGameEntity) -> Boolean>?

fun IBody.addBlockFilter(filter: (dynamic: IGameEntity, static: IGameEntity) -> Boolean) {
    if (!hasBlockFilters()) putProperty(
        ConstKeys.BLOCK_FILTERS, Array<(dynamic: IGameEntity, static: IGameEntity) -> Boolean>()
    )
    getBlockFilters()!!.add(filter)
}

fun IBody.clearBlockFilters() = removeProperty(ConstKeys.BLOCK_FILTERS)

fun IBody.getFeetBlocks(): ObjectSet<Block> {
    if (!hasProperty(ConstKeys.FEET_BLOCKS)) setFeetBlocks(ObjectSet<Block>())
    return getProperty(ConstKeys.FEET_BLOCKS) as ObjectSet<Block>
}

fun IBody.setFeetBlocks(set: ObjectSet<Block>) = putProperty(ConstKeys.FEET_BLOCKS, set)

fun IBody.hasFeetBlock(block: Block) = getFeetBlocks().contains(block)

fun IBody.clearFeetBlocks() = getFeetBlocks().clear()

fun IBody.addFeetBlock(block: Block) = getFeetBlocks().add(block)

fun IBody.removeFeetBlock(block: Block) = getFeetBlocks().remove(block)

fun IBody.getFeetBlocksCount() = getFeetBlocks().size

fun IBody.hasAnyFeetBlock() = getFeetBlocksCount() > 0

fun IBody.getContactWater(): ObjectSet<IWater> {
    if (!hasProperty(ConstKeys.CONTACT_WATER)) putProperty(ConstKeys.CONTACT_WATER, ObjectSet<IWater>())
    return getProperty(ConstKeys.CONTACT_WATER) as ObjectSet<IWater>
}

fun IBody.addContactWater(water: IWater) = getContactWater().add(water)

fun IBody.removeContactWater(water: IWater) = getContactWater().remove(water)

fun IBody.clearContactWater() {
    (getProperty(ConstKeys.CONTACT_WATER) as ObjectSet<*>?)?.clear()
}

fun IBody.getWaterContactsCount() = getContactWater().size

fun IBody.hasAnyContactWater() = getWaterContactsCount() > 0
