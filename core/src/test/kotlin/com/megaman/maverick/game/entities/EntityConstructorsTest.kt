package com.megaman.maverick.game.entities

import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.testServices
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.ints.shouldBeGreaterThanOrEqual
import kotlin.reflect.full.primaryConstructor
import kotlin.reflect.jvm.isAccessible

class EntityConstructorsTest : DescribeSpec({
    describe("every concrete entity class") {
        it("has a primary constructor with one required MegaServices parameter, and builds with a holder") {
            val classes = EntityClassScan.concreteEntityClasses()
            classes.size shouldBeGreaterThanOrEqual EntityClassScan.MIN_CLASSES
            val services = testServices()
            val failures = mutableListOf<String>()
            for (clazz in classes) {
                val constructor = clazz.primaryConstructor
                if (constructor == null) {
                    failures.add("${clazz.qualifiedName}: no primary constructor")
                    continue
                }
                val required = constructor.parameters.filter { !it.isOptional }
                if (required.size != 1 || required[0].type.classifier != MegaServices::class) {
                    failures.add("${clazz.qualifiedName}: parameters ${constructor.parameters.map { it.type }}")
                    continue
                }
                try {
                    constructor.isAccessible = true
                    constructor.callBy(mapOf(required[0] to services))
                } catch (e: Throwable) {
                    failures.add("${clazz.qualifiedName}: ${e.cause ?: e}")
                }
            }
            withClue(failures.joinToString("\n")) { failures.shouldBeEmpty() }
        }
    }
})
