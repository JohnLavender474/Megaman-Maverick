package com.megaman.maverick.game.entities

import com.megaman.maverick.game.assets.TitleAssets
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.items.Item
import com.megaman.maverick.game.entities.items.ItemDef
import java.io.File
import java.lang.reflect.Modifier
import java.util.zip.ZipFile
import kotlin.reflect.KClass

class EntityClassScan(
    val anchor: Class<*>,
    val packageRoot: String,
    val minClasses: Int,
    val notPooled: Set<String>,
    val itemDefs: List<ItemDef> = emptyList(),
    val titleAssets: TitleAssets = TitleAssets()
) {

    fun entityId(clazz: KClass<*>) = clazz.java.name.removePrefix("$packageRoot.")

    fun itemId(def: ItemDef) = "${EntityType.ITEM.packageSuffix}.${Item::class.simpleName}/${def.name}"

    fun concreteEntityClasses(): List<KClass<out MegaGameEntity>> {
        val loader = anchor.classLoader
        return compiledClassNames()
            .filter { it !in notPooled && it != Item::class.java.name }
            .map { Class.forName(it, false, loader) }
            .filter { MegaGameEntity::class.java.isAssignableFrom(it) }
            .filter { !it.isInterface && !Modifier.isAbstract(it.modifiers) }
            .map {
                @Suppress("UNCHECKED_CAST")
                it.kotlin as KClass<out MegaGameEntity>
            }
    }

    private fun compiledClassNames(): List<String> {
        val root = File(anchor.protectionDomain.codeSource.location.toURI())
        val paths = if (root.isDirectory) {
            root.walkTopDown().filter { it.isFile }.map { it.relativeTo(root).invariantSeparatorsPath }.toList()
        } else {
            ZipFile(root).use { zip -> zip.entries().asSequence().map { it.name }.toList() }
        }
        val prefix = packageRoot.replace('.', '/') + "/"
        return paths
            .filter { it.startsWith(prefix) && it.endsWith(".class") }
            .map { it.removeSuffix(".class").replace('/', '.') }
            .sorted()
    }
}

val CORE_ENTITY_CLASS_SCAN = EntityClassScan(
    anchor = MegaGameEntity::class.java,
    packageRoot = EntityClassResolver.CORE_PACKAGE_ROOT,
    minClasses = 54,
    notPooled = emptySet()
)
