package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.entities.EntityExistenceState
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.hazards.WilyMechFist
import com.megaman.maverick.game.entities.hazards.WilyMechFistState
import com.megaman.maverick.game.world.body.FixtureType
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe

private const val PLATE_OPEN_FRAME = 4
private const val PLATE_LAST_FRAME = 6
private const val STAGE_3_HEALTH = 10
private const val SORTIE_MIN_DISTANCE = 2f
private const val DOCK_TOLERANCE = 1f
private const val DOCKED_SECONDS = 20f

class WilyFinalBossPhase3DamageTest : DescribeSpec({

    lateinit var rig: WilyFinalBossRig

    afterEach { rig.dispose() }

    fun IBodyEntity.fixtureActive(type: FixtureType): Boolean {
        var active = false
        body.forEachFixture { if (it.getType() == type && it.isActive()) active = true }
        return active
    }

    fun WilyFinalBossRig.headShielded() = boss.fixtureActive(FixtureType.SHIELD)

    fun WilyFinalBossRig.toPhase3Fight() {
        toPhase3()
        landPlayers()
        tick()
    }

    fun WilyFinalBossRig.untilPlateFrame(frame: Int, maxSeconds: Float = 45f) =
        ticksUntil(maxSeconds) { jawPlateFrame() == frame }

    fun WilyFinalBossRig.liveBlockOf(fist: MegaGameEntity) = spawned.any {
        it is Block && it.existenceState.liveNow && it.getProperty(ConstKeys.OWNER) === fist
    }

    fun WilyFinalBossRig.headDistanceFrom(dock: Vector2) = boss.body.getCenter(Vector2()).dst(dock) / T

    describe("the head under the jaw plate") {
        it("takes no damage and is shielded while the plate shows frames 0 to 3") {
            rig = WilyFinalBossRig()
            rig.toPhase3Fight()
            for (frame in 0 until PLATE_OPEN_FRAME) withClue("plate frame $frame") {
                rig.untilPlateFrame(frame) shouldBe true
                rig.headShielded() shouldBe true
                rig.hitWithBullet() shouldBe false
            }
            rig.boss.getCurrentHealth() shouldBe rig.boss.getMaxHealth()
        }

        it("takes damage from plate frame 4 of the drop on, with the shield off") {
            rig = WilyFinalBossRig()
            rig.toPhase3Fight()
            rig.untilPlateFrame(PLATE_OPEN_FRAME) shouldBe true
            rig.headShielded() shouldBe false
            rig.hitWithBullet() shouldBe true
            rig.boss.getCurrentHealth() shouldBe rig.boss.getMaxHealth() - 1
        }

        it("takes no damage once the plate starts to close") {
            rig = WilyFinalBossRig()
            rig.toPhase3Fight()
            rig.untilPlateFrame(PLATE_LAST_FRAME) shouldBe true
            rig.ticksUntil(10f) { rig.jawPlateFrame() != PLATE_LAST_FRAME } shouldBe true
            rig.hitWithBullet() shouldBe false
            rig.boss.getCurrentHealth() shouldBe rig.boss.getMaxHealth()
        }

        it("takes damage away from the dock in the sortie of stage 3") {
            rig = WilyFinalBossRig()
            rig.toPhase3Fight()
            val dock = rig.boss.body.getCenter(Vector2())
            withClue("the head stays docked in stage 1") {
                rig.ticksUntil(DOCKED_SECONDS) { rig.headDistanceFrom(dock) > DOCK_TOLERANCE } shouldBe false
            }
            rig.boss.setHealth(STAGE_3_HEALTH)
            withClue("the head leaves the dock") {
                rig.ticksUntil(90f) { rig.headDistanceFrom(dock) > SORTIE_MIN_DISTANCE } shouldBe true
            }
            rig.hitWithBullet() shouldBe true
        }
    }

    describe("a fist (Q6)") {
        it("hurts on touch at rest and shows its rocket glow; its top is a platform (owner, 2026-12-20)") {
            rig = WilyFinalBossRig()
            rig.toPhase3Fight()
            rig.fists().size shouldBe 2
            for (fist in rig.fists()) withClue("fist $fist") {
                fist.fixtureActive(FixtureType.DAMAGER) shouldBe true
                rig.fistSpriteShown(fist, WilyMechFist.ROCKET_GLOW) shouldBe true
                rig.liveBlockOf(fist) shouldBe true
            }
        }

        it("hurts exactly while its glow or its flame shows, never both, and keeps its top platform throughout") {
            rig = WilyFinalBossRig()
            rig.toPhase3Fight()
            rig.fists().size shouldBe 2
            val faults = ArrayList<String>()
            var stuckTicks = 0
            var flameTicks = 0
            rig.ticksUntil(60f) {
                for (fist in rig.fists()) {
                    val hurts = fist.fixtureActive(FixtureType.DAMAGER)
                    val hittable = fist.fixtureActive(FixtureType.DAMAGEABLE)
                    val glows = rig.fistSpriteShown(fist, WilyMechFist.ROCKET_GLOW)
                    val flames = rig.fistSpriteShown(fist, WilyMechFist.FLAME)
                    val platform = rig.liveBlockOf(fist)
                    if (fist.state == WilyMechFistState.STUCK) stuckTicks++
                    if (flames) flameTicks++
                    val at = "tick ${rig.tickIndex}, ${fist.state}"
                    if ((glows || flames) != hurts) faults.add("$at: glow $glows, flame $flames, damager $hurts")
                    if (hittable != hurts) faults.add("$at: damageable $hittable, damager $hurts")
                    if (glows && flames) faults.add("$at: glow and flame")
                    if (!platform) faults.add("$at: no top platform")
                    if (fist.state == WilyMechFistState.STUCK && hurts) faults.add("$at: a stuck fist hurts")
                }
                false
            }
            faults.shouldBeEmpty()
            withClue("a fist sticks in the minute") { (stuckTicks > 0) shouldBe true }
            withClue("a fist flies in the minute") { (flameTicks > 0) shouldBe true }
        }
    }

    describe("the defeat") {
        it("stops the fists from hurting at once, then spawns DrWily") {
            rig = WilyFinalBossRig()
            rig.toPhase3Fight()
            val fists = rig.fists()
            fists.size shouldBe 2
            rig.killPhase()
            rig.boss.defeated shouldBe true
            rig.tick()
            for (fist in fists) withClue("fist $fist") {
                val hurts = fist.existenceState.liveNow && fist.fixtureActive(FixtureType.DAMAGER)
                hurts shouldBe false
            }
            rig.ticksUntil(4f) { rig.boss.existenceState == EntityExistenceState.UNSPAWNED } shouldBe true
            rig.tick()
            rig.drWilySpawns() shouldBe 1
        }
    }
})
