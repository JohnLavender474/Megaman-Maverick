package com.megaman.maverick.game.entities

import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.items.ItemDef
import kotlin.reflect.KClass

class EntityClassResolver(private val packageRoots: Array<String>, itemDefs: Array<ItemDef>) {

    companion object {
        const val CORE_PACKAGE_ROOT = "com.megaman.maverick.game.entities"
    }

    private val classes = ObjectMap<String, KClass<out MegaGameEntity>>()
    private val itemDefs = ObjectMap<String, ItemDef>()

    init {
        if (packageRoots.isEmpty) throw IllegalArgumentException("An entity class resolver needs a package root")
        for (index in 0 until itemDefs.size) {
            val def = itemDefs[index]
            if (this.itemDefs.containsKey(def.name)) throw IllegalArgumentException("Two item defs are named \"${def.name}\"")
            this.itemDefs.put(def.name, def)
        }
    }

    fun resolveKey(entityType: EntityType, name: String): EntityKey<out MegaGameEntity> {
        if (entityType != EntityType.ITEM) return ClassKey.of(resolve(entityType, name))
        return itemDefs.get(name) ?: throw IllegalArgumentException(
            "No item def \"$name\" in the game title. Check the name of the map object, or add an item def with " +
                "this name to the title's itemDefs."
        )
    }

    fun resolve(entityType: EntityType, name: String): KClass<out MegaGameEntity> {
        if (entityType == EntityType.ITEM) throw IllegalArgumentException(
            "An item \"$name\" has no class of its own: resolve it with resolveKey"
        )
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
