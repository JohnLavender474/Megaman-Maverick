package com.megaman.maverick.game.entities.utils

import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.headFixture
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getContactWater
import com.megaman.maverick.game.world.body.isSensing

fun IBodyEntity.isHeadUnderWater() =
    body.isSensing(BodySense.IN_WATER) &&
        !body.isSensing(BodySense.FORCE_APPLIED) &&
        body.getContactWater().any { water ->
            water.body.getBounds().contains(
                this.headFixture.getShape().getCenter()
            )
        }

/**
 * The first live entity with one of [tags], other than this one, whose body bounds overlap this body's bounds: the tags
 * in order, then each tag's entities in their live order. Walks by index, so a nested walk of the same set cannot throw.
 */
fun IBodyEntity.firstOverlappingEntityOfTags(tags: Array<String>): IBodyEntity? {
    for (t in 0 until tags.size) {
        val entities = MegaGameEntities.getOfTag(tags[t]).orderedItems()
        for (i in 0 until entities.size) {
            val entity = entities[i]
            if (entity == this) continue
            entity as IBodyEntity
            if (body.getBounds().overlaps(entity.body.getBounds())) return entity
        }
    }
    return null
}
