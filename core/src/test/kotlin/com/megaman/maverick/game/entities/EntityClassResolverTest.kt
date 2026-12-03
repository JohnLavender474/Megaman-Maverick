package com.megaman.maverick.game.entities

import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.entities.sensors.Gate
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain

class EntityClassResolverTest : DescribeSpec({

    describe("EntityClassResolver") {
        it("resolves a class under the entity package of its type") {
            val resolver = EntityClassResolver()

            resolver.resolve(EntityType.BLOCK, "Block") shouldBe Block::class
            resolver.resolve(EntityType.SENSOR, "Gate") shouldBe Gate::class
        }

        it("throws for a name that has no class, and names the class") {
            val resolver = EntityClassResolver()

            val error = shouldThrow<ClassNotFoundException> { resolver.resolve(EntityType.ENEMY, "NotAnEnemy") }

            error.message!! shouldContain "\"${EntityClassResolver.PACKAGE_ROOT}.enemies.NotAnEnemy\""
        }

        it("throws for a class that is not an entity") {
            val resolver = EntityClassResolver()

            shouldThrow<IllegalStateException> {
                resolver.resolve(EntityType.BLOCK, "InvalidCeilingPolygonException")
            }.message!! shouldContain "is not an entity"
        }
    }
})
