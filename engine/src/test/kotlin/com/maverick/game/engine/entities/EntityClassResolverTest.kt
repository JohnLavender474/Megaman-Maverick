package com.maverick.game.engine.entities

import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.entities.blocks.Block
import com.maverick.game.engine.entities.items.TestItems
import com.maverick.game.engine.entities.sensors.Gate
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import io.kotest.matchers.string.shouldContain

class EntityClassResolverTest : DescribeSpec({

    describe("EntityClassResolver") {
        it("resolves a class from the first root that has it") {
            val resolver = EntityClassResolver(
                gdxArrayOf("com.maverick.game.engine.no_such_root", EntityClassResolver.ENGINE_PACKAGE_ROOT),
                gdxArrayOf()
            )

            resolver.resolve(EntityType.BLOCK, "Block") shouldBe Block::class
            resolver.resolve(EntityType.SENSOR, "Gate") shouldBe Gate::class
        }

        it("throws for a name that no root has, and names the class and the roots") {
            val resolver = EntityClassResolver(gdxArrayOf(EntityClassResolver.ENGINE_PACKAGE_ROOT), gdxArrayOf())

            val error = shouldThrow<ClassNotFoundException> { resolver.resolve(EntityType.ENEMY, "NotAnEnemy") }

            error.message!! shouldContain "\"enemies.NotAnEnemy\""
            error.message!! shouldContain EntityClassResolver.ENGINE_PACKAGE_ROOT
        }

        it("throws for a class that is not an entity") {
            val resolver = EntityClassResolver(gdxArrayOf(EntityClassResolver.ENGINE_PACKAGE_ROOT), gdxArrayOf())

            shouldThrow<IllegalStateException> {
                resolver.resolve(EntityType.BLOCK, "InvalidCeilingPolygonException")
            }.message!! shouldContain "is not an entity"
        }

        it("throws for no root") {
            shouldThrow<IllegalArgumentException> { EntityClassResolver(gdxArrayOf(), gdxArrayOf()) }
        }

        it("resolves an item name to the item def of that name, and any other name to a cached class key") {
            val resolver = EntityClassResolver(gdxArrayOf(EntityClassResolver.ENGINE_PACKAGE_ROOT), TestItems.ALL)

            resolver.resolveKey(EntityType.ITEM, "HealthBulb") shouldBe TestItems.HEALTH_BULB
            resolver.resolveKey(EntityType.BLOCK, "Block") shouldBeSameInstanceAs ClassKey.of(Block::class)
        }

        it("throws for an item name with no def, and for an item resolved to a class") {
            val resolver = EntityClassResolver(gdxArrayOf(EntityClassResolver.ENGINE_PACKAGE_ROOT), TestItems.ALL)

            shouldThrow<IllegalArgumentException> {
                resolver.resolveKey(EntityType.ITEM, "Screw")
            }.message!! shouldContain "\"Screw\""
            shouldThrow<IllegalArgumentException> { resolver.resolve(EntityType.ITEM, "HealthBulb") }
        }

        it("throws for two item defs of one name") {
            shouldThrow<IllegalArgumentException> {
                EntityClassResolver(
                    gdxArrayOf(EntityClassResolver.ENGINE_PACKAGE_ROOT),
                    gdxArrayOf(TestItems.HEALTH_BULB, TestItems.HEALTH_BULB)
                )
            }
        }
    }
})
