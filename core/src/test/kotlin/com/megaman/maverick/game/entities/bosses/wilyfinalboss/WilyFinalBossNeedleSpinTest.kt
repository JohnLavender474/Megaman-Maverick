package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.EntityExistenceState
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.players.PlayerSlot
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.entities.hazards.WilyCapsuleBarrel
import com.megaman.maverick.game.entities.hazards.WilyMechFistState
import com.megaman.maverick.game.entities.megaman.Megaman
import com.megaman.maverick.game.entities.projectiles.WilyMechBurstOrb
import com.megaman.maverick.game.entities.projectiles.WilyMechBurstOrbState
import com.megaman.maverick.game.entities.projectiles.WilyMechCube
import com.megaman.maverick.game.entities.projectiles.WilyMechCubeState
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.setEntity
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

/** The health that a touch of the spin takes: off the mech's head and off a barrel. */
private const val HEAD_COST = 2
private const val BARREL_COST = 5

/** The needle spin hurts by touch: its damager is Mega Man himself. */
class WilyFinalBossNeedleSpinTest : DescribeSpec({

    lateinit var rig: WilyFinalBossRig

    afterEach { rig.dispose() }

    /** Phase 3 with a real Mega Man as the second player: what a touch costs an orb goes by his class. */
    fun startPhase3(): Megaman {
        rig = WilyFinalBossRig(
            playerCount = 2,
            stepsCannonOrbs = true
        )
        rig.toPhase3Fight()
        val megaman = Megaman(rig.services)
        megaman.init()
        megaman.existenceState = EntityExistenceState.LIVE
        rig.services.players.unregister(PlayerSlot(1))
        rig.services.players.register(
            slot = PlayerSlot(1),
            entity = megaman
        )
        megaman.body.setCenter(Vector2(3f * T, 2f * T))
        return megaman
    }

    fun <E : IGameEntity> until(find: () -> E?): E {
        rig.ticksUntil(240f) { find() != null } shouldBe true
        return find()!!
    }

    it("breaks a cube at the first touch") {
        val megaman = startPhase3()
        val cube = until {
            rig.spawned.filterIsInstance<WilyMechCube>().firstOrNull {
                it.existenceState.liveNow && it.state == WilyMechCubeState.HOLDING
            }
        }
        cube.canBeDamagedBy(megaman) shouldBe true
        cube.takeDamageFrom(megaman)
        cube.state shouldBe WilyMechCubeState.BREAKING
    }

    it("breaks a lobbed orb at the first touch") {
        val megaman = startPhase3()
        val orb = until {
            rig.spawned.filterIsInstance<WilyMechBurstOrb>().firstOrNull {
                it.existenceState.liveNow && it.state == WilyMechBurstOrbState.FLYING
            }
        }
        orb.canBeDamagedBy(megaman) shouldBe true
        orb.takeDamageFrom(megaman)
        orb.state shouldBe WilyMechBurstOrbState.POPPING
    }

    it("takes one health off the open eye in the palm, and one more after the pause of the hit") {
        val megaman = startPhase3()
        val fist = until { rig.fists().firstOrNull { it.state == WilyMechFistState.PALM && !it.invincible } }
        val before = fist.health
        repeat(2) { hits ->
            fist.canBeDamagedBy(megaman) shouldBe true
            fist.takeDamageFrom(megaman)
            fist.health shouldBe before - 1 - hits
            fist.canBeDamagedBy(megaman) shouldBe false
            rig.ticks(WilyMechPalm.HIT_DUR + 2f * STEP)
        }
    }

    it("takes $HEAD_COST health off the head while the plate leaves it open") {
        val megaman = startPhase3()
        val healthBefore = rig.boss.getCurrentHealth()
        rig.boss.takeDamageFrom(megaman) shouldBe false
        rig.ticksUntil(90f) { rig.jawPlateFrame() == WilyMechJawPlate.OPEN_FRAME } shouldBe true
        rig.boss.canBeDamagedBy(megaman) shouldBe true
        rig.boss.takeDamageFrom(megaman) shouldBe true
        rig.boss.getCurrentHealth() shouldBe healthBefore - HEAD_COST
    }

    it("takes $BARREL_COST health off a barrel that it touches, once per hit pause, and none while it is off") {
        rig = WilyFinalBossRig()
        rig.toPhase2()
        rig.landPlayers()
        val player = rig.players[0]
        val spin = Fixture(
            body = player.body,
            type = FixtureType.DAMAGER,
            rawShape = GameRectangle(player.body)
        )
        spin.setEntity(player)
        player.body.addFixture(spin)
        val barrel = rig.barrel(WilyCapsuleBarrelMount.LEFT)
        val healthBefore = barrel.health
        fun touchFor(seconds: Float) = rig.ticksUntil(seconds) {
            player.body.setCenter(rig.framePoint(barrelPoint(WilyCapsuleBarrelMount.LEFT)))
            false
        }
        spin.setActive(false)
        touchFor(0.1f)
        barrel.health shouldBe healthBefore
        spin.setActive(true)
        touchFor(WilyCapsuleBarrel.HIT_PAUSE_DURATION / 2f)
        barrel.health shouldBe healthBefore - BARREL_COST
        touchFor(WilyCapsuleBarrel.HIT_PAUSE_DURATION)
        barrel.health shouldBe healthBefore - 2 * BARREL_COST
    }
})
