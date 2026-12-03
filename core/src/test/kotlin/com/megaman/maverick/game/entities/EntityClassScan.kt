package com.megaman.maverick.game.entities

import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import java.io.File
import java.lang.reflect.Modifier
import java.util.zip.ZipFile
import kotlin.reflect.KClass

object EntityClassScan {

    const val MIN_CLASSES = 459

    private const val PACKAGE_ROOT = EntityClassResolver.PACKAGE_ROOT

    private val NOT_POOLED = setOf("$PACKAGE_ROOT.blocks.PushableBlock\$InnerBlock")

    fun entityId(clazz: KClass<*>) = clazz.java.name.removePrefix("$PACKAGE_ROOT.")

    fun concreteEntityClasses(): List<KClass<out MegaGameEntity>> {
        val loader = MegaGameEntity::class.java.classLoader
        return compiledClassNames()
            .filter { it !in NOT_POOLED }
            .map { Class.forName(it, false, loader) }
            .filter { MegaGameEntity::class.java.isAssignableFrom(it) }
            .filter { !it.isInterface && !Modifier.isAbstract(it.modifiers) }
            .map {
                @Suppress("UNCHECKED_CAST")
                it.kotlin as KClass<out MegaGameEntity>
            }
    }

    private fun compiledClassNames(): List<String> {
        val root = File(MegaGameEntity::class.java.protectionDomain.codeSource.location.toURI())
        val paths = if (root.isDirectory) {
            root.walkTopDown().filter { it.isFile }.map { it.relativeTo(root).invariantSeparatorsPath }.toList()
        } else {
            ZipFile(root).use { zip -> zip.entries().asSequence().map { it.name }.toList() }
        }
        val prefix = PACKAGE_ROOT.replace('.', '/') + "/"
        return paths
            .filter { it.startsWith(prefix) && it.endsWith(".class") }
            .map { it.removeSuffix(".class").replace('/', '.') }
            .sorted()
    }
}

