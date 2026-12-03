package com.megaman.maverick.game.world.contacts

import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.players.isPlayer
import com.maverick.game.engine.world.body.IFixture
import com.maverick.game.engine.world.contacts.IContactFilter
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.Receivers
import com.megaman.maverick.game.world.body.getEntity
import com.megaman.maverick.game.world.body.receiver

class MegaContactFilter : IContactFilter {

    // Always prefer to put the "smaller" fixture as the key: only key fixture types trigger `shouldProceedFiltering`,
    // i.e. only they initiate a broad-phase grid query (over their own bounds) in the world system. A large fixture as
    // a key sweeps many cells every cycle. That is why DEATH (e.g. the camera-spanning rising-lava death fixture) is a
    // VALUE of the small fixtures it contacts (FEET/SIDE/HEAD/BODY/PLAYER) rather than a key -- detection is identical
    // because `filter()` checks membership symmetrically, but the small fixtures do the cheap queries instead.
    private val filters = objectMapOf(
        FixtureType.PLAYER pairTo objectSetOf(
            FixtureType.BODY,
            FixtureType.ITEM,
            FixtureType.DEATH
        ),
        FixtureType.DAMAGEABLE pairTo objectSetOf(
            FixtureType.DAMAGER
        ),
        FixtureType.BODY pairTo objectSetOf(
            FixtureType.BODY,
            FixtureType.FEET,
            FixtureType.SIDE,
            FixtureType.BLOCK,
            FixtureType.FORCE,
            FixtureType.BOUNCER,
            FixtureType.GRAVITY_CHANGE,
            FixtureType.DEATH
        ),
        FixtureType.EXPLOSION pairTo objectSetOf(
            FixtureType.BLOCK,
            FixtureType.BODY
        ),
        FixtureType.WATER_LISTENER pairTo objectSetOf(
            FixtureType.WATER
        ),
        FixtureType.LAVA_LISTENER pairTo objectSetOf(
            FixtureType.LAVA
        ),
        FixtureType.LADDER pairTo objectSetOf(
            FixtureType.HEAD,
            FixtureType.FEET
        ),
        FixtureType.SIDE pairTo objectSetOf(
            FixtureType.SIDE,
            FixtureType.ICE,
            FixtureType.GATE,
            FixtureType.BLOCK,
            FixtureType.BOUNCER,
            FixtureType.DEATH
        ),
        FixtureType.FEET pairTo objectSetOf(
            FixtureType.ICE,
            FixtureType.BLOCK,
            FixtureType.BOUNCER,
            FixtureType.SAND,
            FixtureType.SNOW,
            FixtureType.CART,
            FixtureType.GATE,
            FixtureType.DEATH
        ),
        FixtureType.HEAD pairTo objectSetOf(
            FixtureType.BLOCK,
            FixtureType.BOUNCER,
            FixtureType.FEET,
            FixtureType.GATE,
            FixtureType.DEATH
        ),
        FixtureType.PROJECTILE pairTo objectSetOf(
            FixtureType.BODY,
            FixtureType.BLOCK,
            FixtureType.WATER,
            FixtureType.SHIELD,
            FixtureType.SAND,
            FixtureType.PROJECTILE,
            FixtureType.EXPLOSION
        ),
        FixtureType.LASER pairTo objectSetOf(
            FixtureType.BLOCK,
            FixtureType.BODY,
            FixtureType.SHIELD
        ),
        FixtureType.TELEPORTER pairTo objectSetOf(
            FixtureType.TELEPORTER_LISTENER
        )
    )

    override fun shouldProceedFiltering(fixture: IFixture) =
        filters.containsKey(fixture.getType() as FixtureType) || fixture.getType() == FixtureType.CONSUMER

    override fun filter(fixture1: IFixture, fixture2: IFixture): Boolean {
        if (fixture1 == fixture2) return false

        val entity1 = fixture1.getEntity()
        val entity2 = fixture2.getEntity()

        if (entity1 == entity2) return false
        if (entity1.getType() == EntityType.ENEMY && entity2.getType() == EntityType.ENEMY) return false

        val type1 = fixture1.getType()
        val type2 = fixture2.getType()

        if ((type1 == FixtureType.GATE || type2 == FixtureType.GATE) &&
            !entity1.isPlayer && !entity2.isPlayer
        ) return false

        if ((type1 == FixtureType.CART || type2 == FixtureType.CART) &&
            !entity1.isPlayer && !entity2.isPlayer
        ) return false

        if (type1 == FixtureType.CONSUMER || type2 == FixtureType.CONSUMER) {
            val consumer: IFixture
            val other: IFixture

            if (type1 == FixtureType.CONSUMER) {
                consumer = fixture1
                other = fixture2
            } else {
                consumer = fixture2
                other = fixture1
            }

            try {
                return consumer.receiver(Receivers.FILTER)!!.invoke(other)
            } catch (e: Exception) {
                throw IllegalStateException(
                    "Failed to perform custom filter on fixtures: fixture1=$fixture1, fixture2=$fixture2", e
                )
            }
        }

        if (fixture1.receiver(Receivers.FILTER)?.invoke(fixture2) == false ||
            fixture2.receiver(Receivers.FILTER)?.invoke(fixture1) == false
        ) return false

        return (filters.get(type1 as FixtureType)?.contains(type2) == true ||
            filters.get(type2 as FixtureType)?.contains(type1) == true)
    }
}
