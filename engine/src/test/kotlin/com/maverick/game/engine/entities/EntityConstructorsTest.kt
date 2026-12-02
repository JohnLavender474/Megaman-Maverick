package com.megaman.maverick.game.entities

import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.testServices
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.ints.shouldBeGreaterThanOrEqual
import io.kotest.matchers.shouldBe
import kotlin.reflect.full.primaryConstructor
import kotlin.reflect.jvm.isAccessible

fun entityConstructorsSpec(scan: EntityClassScan): DescribeSpec.() -> Unit = {
    describe("every concrete entity class") {
        it("has a primary constructor with one required MegaServices parameter, and builds with a holder") {
            val classes = scan.concreteEntityClasses()
            classes.size shouldBeGreaterThanOrEqual scan.minClasses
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

        it("includes no item: each item is an item def") {
            scan.concreteEntityClasses().filter { it.java.name.contains(".items.") }.shouldBeEmpty()
        }
    }

    describe("every item def") {
        scan.itemDefs.forEach { def ->
            it("${scan.itemId(def)} builds an item of its def with a holder") {
                (def.create(testServices()).def === def) shouldBe true
            }
        }
    }
}

class EntityConstructorsTest : DescribeSpec(entityConstructorsSpec(CORE_ENTITY_CLASS_SCAN))
