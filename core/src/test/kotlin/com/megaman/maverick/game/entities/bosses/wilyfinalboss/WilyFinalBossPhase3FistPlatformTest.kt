package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.world.body.Fixture
import com.maverick.game.engine.world.body.IFixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.megaman.components.MEGAMAN_BODY_HEIGHT
import com.megaman.maverick.game.entities.hazards.WilyMechFist
import com.megaman.maverick.game.entities.hazards.WilyMechFistState
import com.megaman.maverick.game.players.TestHealthPlayer
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getCenter
import com.megaman.maverick.game.world.body.setEntity
import com.megaman.maverick.game.world.contacts.rules.FeetBlockRule
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import io.kotest.matchers.shouldBe
import kotlin.math.abs

private const val RIDER_WIDTH = 32f
private const val RIDER_HEIGHT = 48f
private const val CARRY_DISTANCE = 4f
private const val LANDING_DIP = T / 8f

/** The arena's ceiling row ends 1 tile (16 art px) under the room's top. */
private const val CEILING_BOTTOM_ART_Y = 16f

class WilyFinalBossPhase3FistPlatformTest : DescribeSpec({

    lateinit var rig: WilyFinalBossRig

    afterEach { rig.dispose() }

    fun WilyFinalBossRig.toPhase3Fight() {
        toPhase3()
        landPlayers()
        tick()
    }

    fun WilyFinalBossRig.fistOn(side: WilyMechSide) = fists().singleOrNull { it.side == side }

    fun WilyFinalBossRig.plateOf(fist: MegaGameEntity) = spawned.firstOrNull {
        it is Block && it.existenceState.liveNow && it.getProperty(ConstKeys.OWNER) === fist
    } as Block?

    fun Block.blockFixture(): IFixture {
        var found: IFixture? = null
        body.forEachFixture { if (it.getType() == FixtureType.BLOCK) found = it }
        return found!!
    }

    fun WilyMechFist.activeDamager(): IFixture? {
        var found: IFixture? = null
        body.forEachFixture { if (it.getType() == FixtureType.DAMAGER && it.isActive()) found = it }
        return found
    }

    /**
     * A box of Mega Man's size on the fist's top, centered on it, its feet [LANDING_DIP] into the plate band: the frame of
     * a landing, before the feet contact puts him on the plate.
     */
    fun riderBoxOn(fist: WilyMechFist) = GameRectangle()
        .setSize(RIDER_WIDTH, RIDER_HEIGHT)
        .setBottomCenterToPoint(fist.body.getBounds().getTopCenterPoint(Vector2()).sub(0f, LANDING_DIP))

    /** Gives [player] feet, stands it on [plate] and lets the feet contact begin, as the world does on a landing. */
    fun mount(player: TestHealthPlayer, plate: Block): IFixture {
        val feet = Fixture(player.body, FixtureType.FEET, GameRectangle().setSize(T / 2f, T / 4f))
        feet.setEntity(player)
        player.body.addFixture(feet)
        player.body.setBottomCenterToPoint(plate.body.getBounds().getTopCenterPoint(Vector2()))
        FeetBlockRule.onBegin(feet, plate.blockFixture(), STEP)
        return feet
    }

    fun spriteSection(entity: MegaGameEntity, key: String): DrawingSection {
        val sprites = entity.getComponent(SpritesComponent::class)!!
        sprites.preProcess(0f)
        return sprites.sprites[key].priority.section
    }

    describe("the draw order of the phase 3 mech (owner, 2026-12-20)") {
        it("draws every part of the mech and the fists behind the tiles, the cannons and the dust in front") {
            rig = WilyFinalBossRig()
            rig.toPhase3Fight()
            val faults = ArrayList<String>()
            val behind = mutableListOf(
                WilyFinalBoss.TAG, WilyFinalBoss.MECH_BODY, WilyFinalBoss.MECH_REACTOR_GLOW,
                WilyFinalBoss.MECH_BODY_DAMAGE, WilyFinalBoss.HEAD_DAMAGE, WilyFinalBoss.MECH_SPIKE_LEFT,
                WilyFinalBoss.MECH_SPIKE_RIGHT, WilyFinalBoss.JAW_PLATE, WilyFinalBoss.JAW_SPARK,
                WilyFinalBoss.STAND_UP_FIST_LEFT, WilyFinalBoss.STAND_UP_FIST_RIGHT
            )
            for (i in 0 until WilyMechVeins.JOINT_COUNT) behind.add("mech_vein_$i")
            for (key in behind) if (spriteSection(rig.boss, key) != DrawingSection.BACKGROUND)
                faults.add("boss $key")
            for (key in listOf(WilyFinalBoss.CANNON_LEFT, WilyFinalBoss.CANNON_RIGHT, WilyFinalBoss.CANNON_BOTTOM))
                if (spriteSection(rig.boss, key) != DrawingSection.PLAYGROUND) faults.add("boss $key in front")
            val fist = rig.fists().first()
            val fistBehind = mutableListOf(WilyMechFist.TAG, WilyMechFist.ROCKET_GLOW, WilyMechFist.FLAME)
            WilyMechFist.TOP_PLATE_KEYS.forEach { fistBehind.add(it) }
            for (key in fistBehind) if (spriteSection(fist, key) != DrawingSection.BACKGROUND) faults.add("fist $key")
            faults.shouldBeEmpty()
        }

        it("keeps the jaw plate over the head while the stand-up shows it") {
            rig = WilyFinalBossRig()
            rig.toPhase2()
            rig.killPhase()
            val plateShown = rig.ticksUntil(15f) { rig.jawPlateFrame() != null }
            withClue("the stand-up shows the plate") { plateShown shouldBe true }
            spriteSection(rig.boss, WilyFinalBoss.TAG) shouldBe DrawingSection.BACKGROUND
        }
    }

    describe("the top plate of a fist (owner, 2026-12-20)") {
        it("is safe to stand on in every state, also while the fist glows, punches and slams") {
            rig = WilyFinalBossRig()
            rig.toPhase3Fight()
            val faults = ArrayList<String>()
            val hurtingStates = HashSet<WilyMechFistState>()
            rig.ticksUntil(60f) {
                for (fist in rig.fists()) {
                    if (rig.plateOf(fist) == null) faults.add("tick ${rig.tickIndex}: ${fist.state} has no plate")
                    val damager = fist.activeDamager() ?: continue
                    hurtingStates.add(fist.state)
                    if (damager.getShape().overlaps(riderBoxOn(fist)))
                        faults.add("tick ${rig.tickIndex}: ${fist.state} hurts a rider on its top")
                }
                false
            }
            faults.shouldBeEmpty()
            withClue("the minute has glowing and rocketing fists") {
                hurtingStates.containsAll(
                    listOf(WilyMechFistState.REST, WilyMechFistState.FLY, WilyMechFistState.SLAM)
                ) shouldBe true
            }
        }

        it("moves away with Mega Man's height between its top and the ceiling") {
            val top = WilyMechFistMotion.MOVE_AWAY_Y - WilyMechFistMotion.FIST_SHORT / 2f
            val megamanHeight = MEGAMAN_BODY_HEIGHT * T / ConstVals.GAME_PX_PER_NES_PX
            (top - CEILING_BOTTOM_ART_Y) shouldBeGreaterThanOrEqual megamanHeight
        }

        it("carries a rider wherever the fist moves, and never hurts the rider") {
            rig = WilyFinalBossRig()
            rig.toPhase3Fight()
            var fist: WilyMechFist? = null
            rig.ticksUntil(30f) {
                fist = rig.fists().firstOrNull { it.state == WilyMechFistState.TELL }
                fist != null
            } shouldBe true
            val player = rig.players[0]
            val plate = rig.plateOf(fist!!)!!
            val feet = mount(player, plate)
            fist!!.ridden() shouldBe true
            val startX = player.body.getCenter().x
            val faults = ArrayList<String>()
            var carried = 0f
            rig.ticksUntil(10f) {
                FeetBlockRule.onContinue(feet, plate.blockFixture(), STEP)
                val at = "tick ${rig.tickIndex}, ${fist!!.state}"
                if (abs(player.body.getY() - plate.body.getMaxY()) > 0.01f)
                    faults.add("$at: feet ${player.body.getY()}, plate top ${plate.body.getMaxY()}")
                if (fist!!.canDamage(player)) faults.add("$at: the fist can hurt its rider")
                carried = maxOf(carried, abs(player.body.getCenter().x - startX))
                fist!!.state == WilyMechFistState.STUCK
            } shouldBe true
            faults.shouldBeEmpty()
            withClue("the rider crossed the room with the punch") {
                (carried / T) shouldBeGreaterThanOrEqual CARRY_DISTANCE
            }
        }

        it("goes with a destroyed fist and comes back with its replacement") {
            rig = WilyFinalBossRig()
            rig.toPhase3Fight()
            val fist = rig.fistOn(WilyMechSide.RIGHT)!!
            val plate = rig.plateOf(fist)!!
            rig.ticksUntil(10f) {
                if (fist.existenceState.liveNow) rig.hitFistWithBullet(fist)
                !fist.existenceState.liveNow
            } shouldBe true
            rig.tick()
            withClue("the plate is gone") { plate.existenceState.liveNow shouldBe false }
            withClue("no plate of the dead fist stays") { (rig.plateOf(fist) == null) shouldBe true }
            val replaced = rig.ticksUntil(40f) { rig.fistOn(WilyMechSide.RIGHT) != null }
            withClue("a replacement flies in") { replaced shouldBe true }
            withClue("the replacement has its plate") {
                (rig.plateOf(rig.fistOn(WilyMechSide.RIGHT)!!) != null) shouldBe true
            }
        }
    }

    describe("the ride response (owner, 2026-12-20)") {
        for (hardMode in listOf(false, true)) {
            it("sends the other fist along the top of the ridden fist, after the full tells (hard mode $hardMode)") {
                rig = WilyFinalBossRig(hardMode = hardMode)
                rig.toPhase3Fight()
                val ridden = rig.fistOn(WilyMechSide.LEFT)!!
                val sweeper = rig.fistOn(WilyMechSide.RIGHT)!!
                val player = rig.players[0]
                mount(player, rig.plateOf(ridden)!!)
                val riderBox = GameRectangle(player.body.getBounds())
                val faults = ArrayList<String>()
                var tellTicks = 0
                var hitsRider = false
                val stuck = rig.ticksUntil(20f) {
                    if (ridden.state != WilyMechFistState.REST)
                        faults.add("tick ${rig.tickIndex}: ridden ${ridden.state}")
                    if (sweeper.state == WilyMechFistState.TELL) tellTicks++
                    if (sweeper.state == WilyMechFistState.FLY && sweeper.activeDamager()?.getShape()
                            ?.overlaps(riderBox) == true
                    ) hitsRider = true
                    sweeper.state == WilyMechFistState.STUCK
                }
                withClue("the other fist punches and sticks") { stuck shouldBe true }
                faults.shouldBeEmpty()
                sweeper.lane shouldBe WilyMechFistLane.OVER_RESTING_FIST
                withClue("its bottom skims the ridden fist's top") {
                    sweeper.body.getY() shouldBe (ridden.body.getMaxY() plusOrMinus 0.01f)
                }
                withClue("the punch tell keeps its full length") {
                    (tellTicks * STEP) shouldBeGreaterThanOrEqual WilyMechFist.TELL_DUR - STEP
                }
                withClue("the punch hits a rider who stays") { hitsRider shouldBe true }
            }
        }

        it("opens the plate after 2 sweeps in a row, with the rider still on the fist") {
            rig = WilyFinalBossRig()
            rig.toPhase3Fight()
            val ridden = rig.fistOn(WilyMechSide.LEFT)!!
            val sweeper = rig.fistOn(WilyMechSide.RIGHT)!!
            mount(rig.players[0], rig.plateOf(ridden)!!)
            var sweeps = 0
            var stuck = false
            var riddenAtOpen = false
            val opened = rig.ticksUntil(40f) {
                val nowStuck =
                    sweeper.state == WilyMechFistState.STUCK && sweeper.lane == WilyMechFistLane.OVER_RESTING_FIST
                if (nowStuck && !stuck) sweeps++
                stuck = nowStuck
                val frame = rig.jawPlateFrame()
                val open = frame != null && frame != 0
                if (open) riddenAtOpen = ridden.ridden()
                open
            }
            withClue("the plate opens") { opened shouldBe true }
            withClue("after 2 sweeps") { sweeps shouldBe WilyMechAttackPattern.RIDE_RESPONSES_BEFORE_HEAD_CARD }
            withClue("with the rider still on the fist") { riddenAtOpen shouldBe true }
        }

        it("deals the round's cards again once the rider is off") {
            rig = WilyFinalBossRig()
            rig.toPhase3Fight()
            val ridden = rig.fistOn(WilyMechSide.LEFT)!!
            val sweeper = rig.fistOn(WilyMechSide.RIGHT)!!
            val plate = rig.plateOf(ridden)!!
            val feet = mount(rig.players[0], plate)
            rig.ticksUntil(20f) { sweeper.state == WilyMechFistState.STUCK } shouldBe true
            FeetBlockRule.onEnd(feet, plate.blockFixture(), STEP)
            ridden.ridden() shouldBe false
            rig.ticksUntil(10f) { sweeper.state == WilyMechFistState.REST } shouldBe true
            var next: WilyMechFist? = null
            rig.ticksUntil(30f) {
                next = rig.fists().firstOrNull {
                    it.state == WilyMechFistState.TELL || it.state == WilyMechFistState.RISE_TRACK
                }
                next != null
            } shouldBe true
            withClue("the next card is the round's punch") {
                next!!.state shouldBe WilyMechFistState.TELL
                next!!.lane shouldBe WilyMechFistLane.LOW
            }
        }
    }
})
