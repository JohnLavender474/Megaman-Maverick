package com.megaman.maverick.game.entities

import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.entities.sensors.Gate
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain

class EntityClassResolverTest : DescribeSpec({

    describe("EntityClassResolver") {
        it("resolves a class from the first root that has it") {
            val resolver = EntityClassResolver(
                gdxArrayOf("com.megaman.maverick.game.no_such_root", EntityClassResolver.CORE_PACKAGE_ROOT)
            )

            resolver.resolve(EntityType.BLOCK, "Block") shouldBe Block::class
            resolver.resolve(EntityType.SENSOR, "Gate") shouldBe Gate::class
        }

        it("throws for a name that no root has, and names the class and the roots") {
            val resolver = EntityClassResolver(gdxArrayOf(EntityClassResolver.CORE_PACKAGE_ROOT))

            val error = shouldThrow<ClassNotFoundException> { resolver.resolve(EntityType.ENEMY, "NotAnEnemy") }

            error.message!! shouldContain "\"enemies.NotAnEnemy\""
            error.message!! shouldContain EntityClassResolver.CORE_PACKAGE_ROOT
        }

        it("throws for a class that is not an entity") {
            val resolver = EntityClassResolver(gdxArrayOf(EntityClassResolver.CORE_PACKAGE_ROOT))

            shouldThrow<IllegalStateException> {
                resolver.resolve(EntityType.BLOCK, "InvalidCeilingPolygonException")
            }.message!! shouldContain "is not an entity"
        }

        it("throws for no root") {
            shouldThrow<IllegalArgumentException> { EntityClassResolver(gdxArrayOf()) }
        }
    }
})
