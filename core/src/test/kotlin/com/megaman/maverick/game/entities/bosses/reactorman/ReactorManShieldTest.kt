package com.megaman.maverick.game.entities.bosses.reactorman

import com.megaman.maverick.game.entities.contracts.IProjectileEntity
import com.megaman.maverick.game.entities.projectiles.Axe
import com.megaman.maverick.game.entities.projectiles.SlashWave
import com.megaman.maverick.game.world.body.FixtureLabel
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.Receivers
import com.megaman.maverick.game.world.body.hasFixtureLabel
import com.megaman.maverick.game.world.body.receiver
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import io.mockk.mockk

class ReactorManShieldTest : DescribeSpec({

    lateinit var rig: ReactorManRig

    beforeEach { rig = ReactorManRig() }

    afterEach { rig.dispose() }

    describe("the giga shield") {
        it("lets only the shield piercers through his body while shielded, and every projectile otherwise") {
            rig.random.roll = 0f
            rig.spawnBeamers()
            rig.startFight()
            val bullet = rig.bullet()
            val slashWave = mockk<SlashWave>(relaxed = true)
            val axe = mockk<Axe>(relaxed = true)
            val other = mockk<IProjectileEntity>(relaxed = true)
            val fixture = rig.bossBody.fixtures[FixtureType.BODY].first()
            fixture.hasFixtureLabel(FixtureLabel.NO_PROJECTILE_COLLISION) shouldBe true
            val passes = fixture.receiver(Receivers.NO_PROJECTILE_COLLISION_EXCEPTION)!!

            var shieldedTicks = 0
            var openTicks = 0
            var gigaDone = false
            rig.ticksUntil(40f, each = {
                val shielded = rig.animKey == "giga_stand" || rig.animKey == "giga_rise"
                if (shielded) shieldedTicks++ else openTicks++
                if (shieldedTicks > 0 && !shielded) gigaDone = true
                withClue("key=${rig.animKey}") {
                    passes(bullet, fixture) shouldBe !shielded
                    passes(other, fixture) shouldBe !shielded
                    passes(slashWave, fixture) shouldBe true
                    passes(axe, fixture) shouldBe true
                }
            }) { gigaDone } shouldBe true
            shieldedTicks shouldBeGreaterThan 0
            openTicks shouldBeGreaterThan 0
        }
    }
})
