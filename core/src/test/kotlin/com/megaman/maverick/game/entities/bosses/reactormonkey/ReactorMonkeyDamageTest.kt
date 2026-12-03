package com.megaman.maverick.game.entities.bosses.reactormonkey

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.damage.IDamagerEntity
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.drawables.ui.BossBitsBar
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.bosses.GlacierMan
import com.megaman.maverick.game.entities.explosions.ChargedShotExplosion
import com.megaman.maverick.game.entities.explosions.IceBombExplosion
import com.megaman.maverick.game.entities.explosions.ReactorExplosion
import com.megaman.maverick.game.entities.hazards.MagmaFlame
import com.megaman.maverick.game.entities.hazards.SmallIceCube
import com.megaman.maverick.game.entities.players.PlayerSabreSlash
import com.megaman.maverick.game.entities.projectiles.Axe
import com.megaman.maverick.game.entities.projectiles.ChargedShot
import com.megaman.maverick.game.entities.projectiles.Fireball
import com.megaman.maverick.game.entities.projectiles.MagmaWave
import com.megaman.maverick.game.entities.projectiles.MoonScythe
import com.megaman.maverick.game.entities.projectiles.Needle
import com.megaman.maverick.game.entities.projectiles.PreciousGem
import com.megaman.maverick.game.entities.projectiles.ProtoBuster
import com.megaman.maverick.game.entities.projectiles.ReactorManProjectile
import com.megaman.maverick.game.entities.projectiles.ReactorMonkeyBall
import com.megaman.maverick.game.entities.projectiles.SlashWave
import com.megaman.maverick.game.players.PlayerDamageNegotiator
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe

class ReactorMonkeyDamageTest : DescribeSpec({

    lateinit var rig: ReactorMonkeyRig

    afterEach { rig.dispose() }

    fun damageOf(damager: IDamagerEntity): Int {
        rig.boss.setHealthToMax()
        rig.boss.takeDamageFrom(damager)
        return 30 - rig.boss.getCurrentHealth()
    }

    fun charged(full: Boolean): ChargedShot {
        val shot = MegaEntityFactory.fetch(ChargedShot::class)!!
        shot.spawn(
            props(
                ConstKeys.OWNER pairTo rig.player,
                ConstKeys.BOOLEAN pairTo full,
                ConstKeys.POSITION pairTo Vector2(),
                ConstKeys.TRAJECTORY pairTo Vector2(1f, 0f)
            )
        )
        rig.processSpawns()
        return shot
    }

    fun explosion(full: Boolean): ChargedShotExplosion {
        val explosion = MegaEntityFactory.fetch(ChargedShotExplosion::class)!!
        explosion.spawn(
            props(ConstKeys.OWNER pairTo rig.player, ConstKeys.BOOLEAN pairTo full, ConstKeys.POSITION pairTo Vector2())
        )
        rig.processSpawns()
        return explosion
    }

    fun ball(owner: Any?): ReactorMonkeyBall {
        val ball = MegaEntityFactory.fetch(ReactorMonkeyBall::class)!!
        val spawn = props(ConstKeys.POSITION pairTo Vector2())
        if (owner != null) spawn.put(ConstKeys.OWNER, owner)
        ball.spawn(spawn)
        rig.processSpawns()
        return ball
    }

    describe("the health phases") {
        beforeEach {
            rig = ReactorMonkeyRig()
            rig.spawnBoss()
        }

        it("has 2 phases, and the second bar region is PHASE_2_BITS") {
            rig.boss.healthPhases shouldBe 2
            rig.boss.healthBarRegions.size shouldBe 2
            rig.boss.healthBarRegions[1] shouldBe BossBitsBar.PHASE_2_BITS
        }

        it("rolls the health over at 0 in phase 1, and is defeated only at 0 in phase 2") {
            repeat(14) { rig.boss.takeDamageFrom(rig.bullet()) }
            rig.boss.healthPhase shouldBe 1
            rig.boss.takeDamageFrom(rig.bullet())
            rig.checkPoints()
            rig.boss.healthPhase shouldBe 2
            rig.boss.getCurrentHealth() shouldBe 30
            rig.boss.defeated shouldBe false
            repeat(14) { rig.boss.takeDamageFrom(rig.bullet()) }
            rig.checkPoints()
            rig.boss.defeated shouldBe false
            rig.boss.takeDamageFrom(rig.bullet())
            rig.checkPoints()
            rig.boss.defeated shouldBe true
        }
    }

    describe("the damage on the monkey: 2 x the master value") {
        beforeEach {
            rig = ReactorMonkeyRig()
            rig.spawnBoss()
        }

        it("the buster does 2, the charged shot 2 and 4, and the charge explosion 2 and 4") {
            damageOf(rig.bullet()) shouldBe 2
            damageOf(charged(full = false)) shouldBe 2
            damageOf(charged(full = true)) shouldBe 4
            damageOf(explosion(full = false)) shouldBe 2
            damageOf(explosion(full = true)) shouldBe 4
        }

        it("a full-strength sabre slash does 4, and the Proto Man buster shot 2") {
            damageOf(PlayerSabreSlash(rig.services)) shouldBe 4
            val shot = MegaEntityFactory.fetch(ProtoBuster::class)!!
            shot.spawn(
                props(
                    ConstKeys.OWNER pairTo rig.player,
                    ConstKeys.POSITION pairTo Vector2(),
                    ConstKeys.TRAJECTORY pairTo Vector2()
                )
            )
            rig.processSpawns()
            damageOf(shot) shouldBe 2
        }

        val services = { rig.services }
        listOf<Triple<String, () -> IDamagerEntity, Int>>(
            Triple("Fireball", { Fireball(services()) }, 8),
            Triple("MagmaWave", { MagmaWave(services()) }, 8),
            Triple("MagmaFlame", { MagmaFlame(services()) }, 8),
            Triple("MoonScythe", { MoonScythe(services()) }, 4),
            Triple("ReactorManProjectile", { ReactorManProjectile(services()) }, 2),
            Triple("SmallIceCube", { SmallIceCube(services()) }, 2),
            Triple("Axe", { Axe(services()) }, 2),
            Triple("Needle", { Needle(services()) }, 2),
            Triple("SlashWave", { SlashWave(services()) }, 2),
            Triple("PreciousGem", { PreciousGem(services()) }, 2),
            Triple("IceBombExplosion", { IceBombExplosion(services()) }, 2),
            Triple("ReactorExplosion", { ReactorExplosion(services()) }, 2)
        ).forEach { (name, damager, expected) ->
            it("$name does $expected") {
                withClue(name) { damageOf(damager()) shouldBe expected }
            }
        }

        it("his own ball that is not returned does 0") {
            damageOf(ball(rig.boss)) shouldBe 0
        }
    }

    describe("the damage on the player") {
        beforeEach {
            rig = ReactorMonkeyRig()
            rig.spawnBoss()
        }

        it("the monkey does 4") {
            PlayerDamageNegotiator(rig.player).get(rig.boss) shouldBe 4
        }

        it("a ball of the monkey does 3") {
            PlayerDamageNegotiator(rig.player).get(ball(rig.boss)) shouldBe 3
        }

        it("a ball of another owner or of no owner keeps the fallback value") {
            val fallback = PlayerDamageNegotiator(rig.player).get(ball(null))
            PlayerDamageNegotiator(rig.player).get(ball(GlacierMan(rig.services))) shouldBe fallback
        }
    }

    describe("the tuning row") {
        it("follows the difficulty and the phase") {
            ReactorMonkeyTuning.of(hardMode = false, phase = 1) shouldBe ReactorMonkeyTuning.NORMAL
            ReactorMonkeyTuning.of(hardMode = false, phase = 2) shouldBe ReactorMonkeyTuning.NORMAL_PHASE_2
            ReactorMonkeyTuning.of(hardMode = true, phase = 1) shouldBe ReactorMonkeyTuning.HARD
            ReactorMonkeyTuning.of(hardMode = true, phase = 2) shouldBe ReactorMonkeyTuning.HARD_PHASE_2
            rig = ReactorMonkeyRig()
        }

        it("has the waits normal 2.0-2.5 / 1.3-1.8 s and hard 1.2-1.5 / 0.8-1.1 s") {
            listOf(
                Triple(ReactorMonkeyTuning.NORMAL, 2f, 2.5f),
                Triple(ReactorMonkeyTuning.NORMAL_PHASE_2, 1.3f, 1.8f),
                Triple(ReactorMonkeyTuning.HARD, 1.2f, 1.5f),
                Triple(ReactorMonkeyTuning.HARD_PHASE_2, 0.8f, 1.1f)
            ).forEach { (row, min, max) ->
                row.throwDelayMin shouldBe min
                row.throwDelayMax shouldBe max
            }
            rig = ReactorMonkeyRig()
        }

        listOf(false, true).forEach { hardMode ->
            it("hard=$hardMode: the wait is longest at full health of the phase, and the shortest near 0") {
                rig = ReactorMonkeyRig(hardMode = hardMode)
                rig.startFight()
                val row = ReactorMonkeyTuning.of(hardMode, 1)
                withClue("the first wait (from the spawn) is the row maximum") {
                    val wait = rig.secondsWhile(4f) { rig.ballSpawns().isEmpty() }
                    wait shouldBe (row.throwDelayMax plusOrMinus 2f * STEP)
                }
                rig.nextThrowStart()
                rig.untilStand()
                val full = rig.secondsWhile(4f) { rig.ballSpawns().size < 2 }
                full shouldBe (row.throwDelayMax plusOrMinus 2f * STEP)
                repeat(14) { rig.boss.takeDamageFrom(rig.bullet()) }
                rig.boss.getCurrentHealth() shouldBe 2
                rig.nextThrowStart()
                rig.untilStand()
                val low = rig.secondsWhile(4f) { rig.ballSpawns().size < 3 }
                low shouldBe ((row.throwDelayMin + (row.throwDelayMax - row.throwDelayMin) * 2f / 30f) plusOrMinus 2f * STEP)
            }
        }
    }
})
