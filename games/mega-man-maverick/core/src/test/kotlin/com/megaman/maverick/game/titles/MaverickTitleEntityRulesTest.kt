package com.megaman.maverick.game.titles

import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.objects.Properties
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.assets.MusicAsset
import com.megaman.maverick.game.damage.DamageNegotiation
import com.megaman.maverick.game.difficulty.DifficultyMode
import com.megaman.maverick.game.entities.bosses.GutsTank
import com.megaman.maverick.game.entities.hazards.Laser
import com.megaman.maverick.game.entities.items.HealthBulb
import com.megaman.maverick.game.entities.items.Life
import com.megaman.maverick.game.entities.items.WeaponEnergyBulb
import com.megaman.maverick.game.entities.projectiles.Axe
import com.megaman.maverick.game.entities.projectiles.Bullet
import com.megaman.maverick.game.entities.projectiles.MoonScythe
import com.megaman.maverick.game.entities.projectiles.Needle
import com.megaman.maverick.game.fights.FightPlans
import com.megaman.maverick.game.testServices
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.unmockkAll

class MaverickTitleEntityRulesTest : DescribeSpec({

    afterEach { unmockkAll() }

    describe("the size damage table") {
        it("gives the Maverick damagers their damage per target size") {
            val services = testServices(titleEntityRules = MaverickTitle)
            val scythe = MoonScythe(services)
            val axe = Axe(services)
            Size.entries.map { services.sizeDamage.get(it, scythe) } shouldBe listOf(5, 15, ConstVals.MAX_HEALTH)
            Size.entries.map { services.sizeDamage.get(it, axe) } shouldBe
                listOf(10, ConstVals.MAX_HEALTH, ConstVals.MAX_HEALTH)
        }

        it("keeps the core damagers") {
            val services = testServices(titleEntityRules = MaverickTitle)
            Size.entries.map { services.sizeDamage.get(it, Bullet(services)) } shouldBe listOf(3, 5, 15)
        }

        it("gives no damage to a Maverick damager in a title that does not add it") {
            val services = testServices()
            services.sizeDamage.get(Size.MEDIUM, MoonScythe(services)) shouldBe 0
        }
    }

    describe("the player damage entries") {
        it("hold the Maverick damagers") {
            val services = testServices(titleEntityRules = MaverickTitle)
            val out = ObjectMap<String, DamageNegotiation>()
            MaverickTitle.addPlayerDamage(services, { 0 }, out)
            out[Needle.TAG].get(Needle(services)) shouldBe 3
            out[Laser.TAG].get(Laser(services)) shouldBe 8
            services.gameState.setDifficultyMode(DifficultyMode.HARD)
            out[Laser.TAG].get(Laser(services)) shouldBe 15
        }
    }

    describe("the enemy item drops") {
        it("are the life, the health bulb and the weapon energy bulb, in this order") {
            val services = testServices(titleEntityRules = MaverickTitle)
            services.enemyItemDrops.map { it.first } shouldBe
                listOf(Life::class, HealthBulb::class, WeaponEnergyBulb::class)
        }
    }

    describe("the fight music") {
        it("gives Guts Tank the X6 Sigma battle music") {
            val plan = FightPlans.find(
                GutsTank.TAG, Properties(), MaverickTitle.stageBossFightMusic, MaverickTitle.finalBossFightMusic
            )
            plan.music shouldBe MusicAsset.MMX6_SIGMA_2_BATTLE_INTRO_MUSIC
        }
    }
})
