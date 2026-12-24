package com.megaman.maverick.game.entities.enemies

import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.MegaEntityFactory
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldContainOnly
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeSameInstanceAs

class MetSpawnWithoutHelmetTest : DescribeSpec({

    lateinit var rig: MetRig

    beforeEach {
        rig = MetRig(cameraTiles = 400f)
        rig.floor()
        rig.placePlayer(
            x = 25f,
            y = 1f
        )
    }

    afterEach { rig.dispose() }

    describe("a Met that spawns with helmet=false") {
        listOf("", "Snow").forEach { type ->
            it("runs desperately from its first step, with the no-helmet frames of the type '$type'") {
                val met = rig.met(
                    x = -20f,
                    y = 1f,
                    Met.HELMET to false,
                    ConstKeys.TYPE to type
                )
                rig.tick()
                rig.keysUntil(
                    met = met,
                    seconds = 1.9f
                ).toSet().shouldContainOnly("${type}NoHelmetRun")
                rig.bulletsOf(met) shouldBe 0
                rig.helmets().size shouldBe 0
            }
        }

        it("throws together with run_only and names both props") {
            val met = MegaEntityFactory.fetch(Met::class)!!
            val spawnProps = rig.metProps(
                x = 0f,
                y = 1f,
                Met.HELMET to false,
                Met.RUN_ONLY to true
            )
            met.spawn(spawnProps) shouldBe true
            val error = shouldThrow<IllegalArgumentException> { rig.engine.update(0f) }
            error.message!! shouldContain "${Met.HELMET}=false"
            error.message!! shouldContain "${Met.RUN_ONLY}=true"
        }

        it("wears a helmet that it can lose and get back when the pool gives it out again without the prop") {
            val first = rig.met(
                x = 0f,
                y = 1f,
                Met.HELMET to false
            )
            rig.ticks(0.5f)
            first.destroy()
            rig.tick()

            val second = rig.met(
                x = 0f,
                y = 1f
            )
            second shouldBeSameInstanceAs first
            second.key() shouldBe "LayDown"
            rig.ticks(0.2f)
            rig.stun(second)
            rig.helmetOf(second).shouldNotBeNull()
            rig.ticksUntil(5f) { second.key() == "LayDown" } shouldBe true
        }
    }
})
