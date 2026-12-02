package com.megaman.maverick.game.entities

import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import kotlin.reflect.KClass

class EntityClassResolver(private val packageRoots: Array<String>) {

    companion object {
        const val CORE_PACKAGE_ROOT = "com.megaman.maverick.game.entities"
    }

    private val classes = ObjectMap<String, KClass<out MegaGameEntity>>()

    init {
        if (packageRoots.isEmpty) throw IllegalArgumentException("An entity class resolver needs a package root")
    }

    fun resolve(entityType: EntityType, name: String): KClass<out MegaGameEntity> {
        val key = "${entityType.packageSuffix}.$name"
        val known = classes.get(key)
        if (known != null) return known
        val loader = EntityClassResolver::class.java.classLoader
        for (root in packageRoots) {
            val clazz = try {
                Class.forName("$root.$key", true, loader)
            } catch (_: ClassNotFoundException) {
                continue
            }
            if (!MegaGameEntity::class.java.isAssignableFrom(clazz)) throw IllegalStateException(
                "The class ${clazz.name} is not an entity. Rename the map object \"$name\" to an entity class."
            )
            @Suppress("UNCHECKED_CAST")
            val entityClass = clazz.kotlin as KClass<out MegaGameEntity>
            classes.put(key, entityClass)
            return entityClass
        }
        throw ClassNotFoundException(
            "No entity class \"$key\" in the package roots ${packageRoots.joinToString()}. Check the name of the map " +
                "object and its layer, or add the package root of the class to the game title."
        )
    }
}
