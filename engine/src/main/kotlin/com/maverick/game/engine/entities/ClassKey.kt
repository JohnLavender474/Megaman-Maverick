package com.megaman.maverick.game.entities

import com.badlogic.gdx.utils.ObjectMap
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import kotlin.reflect.KClass
import kotlin.reflect.KFunction
import kotlin.reflect.full.primaryConstructor

class ClassKey<T : MegaGameEntity> private constructor(val type: KClass<T>) : EntityKey<T> {

    companion object {
        private val keys = ObjectMap<KClass<out MegaGameEntity>, ClassKey<out MegaGameEntity>>()

        fun <T : MegaGameEntity> of(type: KClass<T>): ClassKey<T> {
            @Suppress("UNCHECKED_CAST")
            val known = keys.get(type) as ClassKey<T>?
            if (known != null) return known
            val key = ClassKey(type)
            keys.put(type, key)
            return key
        }
    }

    private val constructor: KFunction<T> = type.primaryConstructor
        ?: throw IllegalArgumentException("The entity class ${type.qualifiedName} has no primary constructor")

    override fun create(services: MegaServices) = constructor.call(services)

    override fun toString() = "ClassKey(${type.simpleName})"
}
