package com.megaman.maverick.game.entities.enemies

import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.MegaEntityFactory
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain

class MetTypeTest : DescribeSpec({

    lateinit var rig: MetRig

    beforeEach {
        rig = MetRig()
        rig.floor()
    }

    afterEach { rig.dispose() }

    describe("the type of a Met") {
        it("draws a Snow Met with the Snow animations") {
            val met = rig.met(
                x = 0f,
                y = 1f,
                ConstKeys.TYPE to "Snow"
            )
            met.key() shouldBe "SnowLayDown"
        }

        it("throws at spawn for a type with no animations and names the type") {
            val met = MegaEntityFactory.fetch(Met::class)!!
            val props = rig.metProps(
                x = 0f,
                y = 1f,
                ConstKeys.TYPE to "Lava"
            )
            met.spawn(props) shouldBe true
            val error = shouldThrow<IllegalArgumentException> { rig.engine.update(0f) }
            error.message!! shouldContain "type 'Lava'"
        }
    }
})
