package com.megaman.maverick.game.damage

import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.ConstVals
import com.maverick.game.engine.MegaServices
import com.maverick.game.engine.entities.contracts.AbstractHealthEntity
import com.maverick.game.engine.entities.enemies.HoverGunner
import com.maverick.game.engine.entities.enemies.Junkroid
import com.maverick.game.engine.entities.megamanx.MegamanXSabreMoves
import com.maverick.game.engine.entities.players.PlayerSabreSlash
import com.megaman.maverick.game.entities.protoman.ProtomanSabreMoves
import com.megaman.maverick.game.entities.projectiles.ProtoBuster
import com.maverick.game.engine.testServices
import com.megaman.maverick.game.titles.MaverickTitle
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.unmockkAll
import com.maverick.game.engine.damage.SizeDamageTable

class ProtoShotDamageTest : DescribeSpec({

    afterEach { unmockkAll() }

    val table = SizeDamageTable(MaverickTitle)

    fun halfChargeDamage(damager: IDamagerEntity) {
        table.get(Size.LARGE, damager) shouldBe 3
        table.get(Size.MEDIUM, damager) shouldBe 10
        table.get(Size.SMALL, damager) shouldBe 15
    }

    describe("a standard target") {
        it("takes the half-charge damage of its size from a ProtoBuster") {
            halfChargeDamage(ProtoBuster(testServices()))
        }

        it("takes the full sabre damage of its size from a sabre slash that has not placed a move") {
            val slash = PlayerSabreSlash(testServices())
            table.get(Size.LARGE, slash) shouldBe 12
            table.get(Size.MEDIUM, slash) shouldBe 15
            table.get(Size.SMALL, slash) shouldBe ConstVals.MAX_HEALTH
        }
    }

    describe("an X6 enemy with its own damage table") {
        fun protoBusterDamageOn(target: (MegaServices) -> AbstractHealthEntity): Int {
            val services = testServices(titleEntityRules = MaverickTitle)
            val atlas = mockk<TextureAtlas>()
            every { atlas.findRegion(any()) } returns AtlasRegion(mockk<Texture>(relaxed = true), 0, 0, 64, 64)
            every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns atlas

            val enemy = target(services)
            enemy.init()
            enemy.setHealthToMax()
            enemy.takeDamageFrom(ProtoBuster(services)) shouldBe true
            return enemy.getMaxHealth() - enemy.getCurrentHealth()
        }

        it("takes the Maverick ProtoBuster damage on a Junkroid") {
            protoBusterDamageOn { Junkroid(it) } shouldBe 15
        }

        it("takes the Maverick ProtoBuster damage on a HoverGunner") {
            protoBusterDamageOn { HoverGunner(it) } shouldBe 30
        }
    }

    describe("the sabre move strength") {
        it("is full on Proto Man's third floor slash only") {
            ProtomanSabreMoves.ALL.filter { it.fullStrength }.toList() shouldBe listOf(ProtomanSabreMoves.SLASH_3)
        }

        it("is full on every X move") {
            MegamanXSabreMoves.ALL.all { it.fullStrength } shouldBe true
        }
    }
})
