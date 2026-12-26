package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.entities.EntityExistenceState
import com.megaman.maverick.game.world.body.FixtureType
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe

private const val PLATE_OPEN_FRAME = WilyMechJawPlate.FIRST_OPEN_TO_SHOTS_FRAME
private const val PLATE_LAST_FRAME = 6
private const val STAGE_3_HEALTH = 10
private const val SORTIE_MIN_DISTANCE = 2f
private const val DOCK_TOLERANCE = 1f
private const val DOCKED_SECONDS = 20f

class WilyFinalBossPhase3DamageTest : DescribeSpec({

    lateinit var rig: WilyFinalBossRig

    afterEach { rig.dispose() }

    fun startFight() {
        rig = WilyFinalBossRig()
        rig.toPhase3Fight()
    }

    fun untilPlateFrame(frame: Int) = rig.ticksUntil(90f) { rig.jawPlateFrame() == frame }

    fun headShielded() = fixturesOf(
        entity = rig.boss,
        type = FixtureType.SHIELD
    ).any { shield ->
        fixturesOf(
            entity = rig.boss,
            type = FixtureType.DAMAGEABLE
        ).any { it.getShape().overlaps(shield.getShape()) }
    }

    fun headDistanceFrom(dock: Vector2) = rig.boss.body.getCenter(Vector2()).dst(dock) / T

    describe("the head under the jaw plate") {
        it("takes no damage until the drop shows plate frame $PLATE_OPEN_FRAME, then takes it with no shield over it") {
            startFight()
            for (frame in 0 until PLATE_OPEN_FRAME) withClue("plate frame $frame") {
                untilPlateFrame(frame) shouldBe true
                rig.hitWithBullet() shouldBe false
            }
            rig.boss.getCurrentHealth() shouldBe rig.boss.getMaxHealth()
            untilPlateFrame(PLATE_OPEN_FRAME) shouldBe true
            rig.tick()
            headShielded() shouldBe false
            rig.hitWithBullet() shouldBe true
            rig.boss.getCurrentHealth() shouldBe rig.boss.getMaxHealth() - 1
        }

        it("takes no damage once the closing plate shows frame ${PLATE_OPEN_FRAME - 1}") {
            startFight()
            untilPlateFrame(PLATE_LAST_FRAME) shouldBe true
            rig.ticksUntil(10f) { rig.jawPlateFrame() == PLATE_OPEN_FRAME - 1 } shouldBe true
            rig.hitWithBullet() shouldBe false
            rig.boss.getCurrentHealth() shouldBe rig.boss.getMaxHealth()
        }

        it("takes damage away from the dock in the sortie of stage 3") {
            startFight()
            val dock = rig.boss.body.getCenter(Vector2())
            withClue("the head stays docked in stage 1") {
                rig.ticksUntil(DOCKED_SECONDS) { headDistanceFrom(dock) > DOCK_TOLERANCE } shouldBe false
            }
            rig.boss.setHealth(STAGE_3_HEALTH)
            withClue("the head leaves the dock") {
                rig.ticksUntil(120f) { headDistanceFrom(dock) > SORTIE_MIN_DISTANCE } shouldBe true
            }
            rig.hitWithBullet() shouldBe true
        }
    }

    describe("the defeat") {
        it("turns both fists harmless at once, explodes them one after the other, then spawns DrWily") {
            startFight()
            val fists = rig.fists()
            fists.size shouldBe 2
            rig.killPhase()
            rig.tick()
            rig.boss.defeated shouldBe true
            withClue("the first fist explodes at once") { rig.fists() shouldBe fists.drop(1) }
            val last = fists[1]
            rig.ticksUntil(1f) {
                if (last.existenceState.liveNow) {
                    last.body.preProcess()
                    fixturesOf(
                        entity = last,
                        type = FixtureType.DAMAGER
                    ).shouldBeEmpty()
                }
                rig.fists().isEmpty()
            } shouldBe true
            rig.ticksUntil(6f) { rig.boss.existenceState == EntityExistenceState.UNSPAWNED } shouldBe true
            rig.tick()
            rig.drWilySpawns() shouldBe 1
        }
    }
})
