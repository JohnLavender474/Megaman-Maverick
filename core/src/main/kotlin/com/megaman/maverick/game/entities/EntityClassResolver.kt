package com.megaman.maverick.game.entities

import com.badlogic.gdx.utils.ObjectMap
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import kotlin.reflect.KClass

class EntityClassResolver {

    companion object {
        const val PACKAGE_ROOT = "com.megaman.maverick.game.entities"
    }

    private val classes = ObjectMap<String, KClass<out MegaGameEntity>>()

    fun resolve(entityType: EntityType, name: String): KClass<out MegaGameEntity> {
        val className = "$PACKAGE_ROOT.${entityType.packageSuffix}.$name"
        val known = classes.get(className)
        if (known != null) return known
        val clazz = try {
            Class.forName(className, true, EntityClassResolver::class.java.classLoader)
        } catch (e: ClassNotFoundException) {
            throw ClassNotFoundException(
                "No entity class \"$className\". Check the name of the map object and its layer.", e
            )
        }
        if (!MegaGameEntity::class.java.isAssignableFrom(clazz)) throw IllegalStateException(
            "The class ${clazz.name} is not an entity. Rename the map object \"$name\" to an entity class."
        )
        @Suppress("UNCHECKED_CAST")
        val entityClass = clazz.kotlin as KClass<out MegaGameEntity>
        classes.put(className, entityClass)
        return entityClass
    }
}
