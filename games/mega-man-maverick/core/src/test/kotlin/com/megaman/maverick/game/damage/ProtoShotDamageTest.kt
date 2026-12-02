package com.megaman.maverick.game.damage

import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.damage.IDamagerEntity
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.contracts.AbstractEnemy
import com.megaman.maverick.game.entities.enemies.HoverGunner
import com.megaman.maverick.game.entities.enemies.Junkroid
import com.megaman.maverick.game.entities.megamanx.MegamanXSabreMoves
import com.megaman.maverick.game.entities.players.PlayerSabreSlash
import com.megaman.maverick.game.entities.protoman.ProtomanSabreMoves
import com.megaman.maverick.game.entities.projectiles.ProtoBuster
import com.megaman.maverick.game.testServices
import com.megaman.maverick.game.titles.MaverickTitle
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.unmockkAll
import kotlin.reflect.KClass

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
        val services = testServices(titleEntityRules = MaverickTitle)

        fun protoBusterDamageOn(enemy: AbstractEnemy): Int {
            val out = ObjectMap<KClass<out IDamagerEntity>, DamageNegotiation?>()
            MaverickTitle.addEnemyDamage(enemy, out)
            return out[ProtoBuster::class]!!.get(ProtoBuster(services))
        }

        it("takes the Maverick ProtoBuster damage on a Junkroid") {
            protoBusterDamageOn(Junkroid(services)) shouldBe 15
        }

        it("takes the Maverick ProtoBuster damage on a HoverGunner") {
            protoBusterDamageOn(HoverGunner(services)) shouldBe 30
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
