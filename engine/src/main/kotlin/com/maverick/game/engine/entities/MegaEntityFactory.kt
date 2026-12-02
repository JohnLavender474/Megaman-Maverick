package com.megaman.maverick.game.entities

import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.OrderedMap
import com.maverick.game.engine.common.extensions.orderedMapOf
import com.maverick.game.engine.common.interfaces.ArgsInitializable
import com.maverick.game.engine.common.interfaces.Resettable
import com.maverick.game.engine.common.objects.Pool
import com.maverick.game.engine.common.objects.pairTo
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.factories.GameEntityPoolCreator
import com.megaman.maverick.game.entities.projectiles.Bullet
import kotlin.reflect.KClass

object MegaEntityFactory : ArgsInitializable<MegaServices>, Resettable {

    private val pools = OrderedMap<EntityKey<out MegaGameEntity>, Pool<MegaGameEntity>>()

    private lateinit var services: MegaServices
    private var initialized = false

    private val ENTITIES_TO_PRELOAD = orderedMapOf<KClass<out MegaGameEntity>, Int>(
        Bullet::class pairTo 25, Block::class pairTo 25
    )

    override fun init(services: MegaServices) {
        this.services = services
        initialized = true
        ENTITIES_TO_PRELOAD.forEach { entry ->
            val pool = poolOf(ClassKey.of(entry.key))
            (0 until entry.value).forEach {
                val entity = pool.fetch()
                entity.init()
                entity.initialized = true
                pool.free(entity)
            }
        }
    }

    fun <T : MegaGameEntity> fetch(key: EntityKey<T>): T {
        if (!initialized) throw IllegalStateException("Mega entity factory not initialized")
        @Suppress("UNCHECKED_CAST")
        return poolOf(key).fetch() as T
    }

    fun <K : MegaGameEntity> fetch(key: KClass<K>): K? = fetch(ClassKey.of(key))

    fun <K : MegaGameEntity> fetch(amount: Int, out: Array<K>, key: KClass<K>): Array<K> {
        (0 until amount).forEach {
            val entity = fetch(key)!!
            out.add(entity)
        }
        return out
    }

    private fun poolOf(key: EntityKey<out MegaGameEntity>): Pool<MegaGameEntity> {
        val known = pools.get(key)
        if (known != null) return known
        val pool = GameEntityPoolCreator.create { key.create(services) }
        pools.put(key, pool)
        return pool
    }

    override fun reset() = pools.clear()
}
