package com.megaman.maverick.game.entities.enemies

import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.decorations.FallingPiece
import com.megaman.maverick.game.entities.hazards.MetHelmet
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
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

        it("draws a Santa Met with the Santa animations") {
            val met = rig.met(
                x = 0f,
                y = 1f,
                ConstKeys.TYPE to "Santa"
            )
            met.key() shouldBe "SantaLayDown"
        }

        listOf("" to "Met", "Snow" to "SnowMet", "Santa" to "SantaMet").forEach { (type, folder) ->
            it("keeps the look of the type '$type' in the helmet that is knocked off and broken in the air") {
                val met = rig.met(
                    x = 0f,
                    y = 1f,
                    ConstKeys.TYPE to type
                )
                rig.shootAt(
                    met = met,
                    full = false
                )
                rig.ticksUntil(0.5f) { rig.helmetOf(met) != null } shouldBe true
                val helmet = rig.helmetOf(met)!!
                repeat(MetHelmet.HITS_TO_BREAK - 1) {
                    rig.ticks(0.1f)
                    rig.hitHelmet(helmet)
                }
                rig.tick()
                val pieces = rig.liveOf<FallingPiece>(FallingPiece.TAG).map { it.key }
                pieces shouldContainExactlyInAnyOrder (1..4).map { "$folder/helmet_piece$it" }
            }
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
