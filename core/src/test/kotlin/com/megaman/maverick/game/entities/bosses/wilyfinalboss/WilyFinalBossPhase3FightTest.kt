package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.entities.hazards.WilyMechFistState
import com.megaman.maverick.game.entities.projectiles.PreciousGem
import com.megaman.maverick.game.entities.projectiles.WilyMechElectricOrb
import com.megaman.maverick.game.entities.projectiles.WilyMechElectricOrbState
import com.megaman.maverick.game.entities.projectiles.WilyMechFistWave
import com.megaman.maverick.game.entities.projectiles.WilyPlasmaPellet
import com.megaman.maverick.game.world.body.FixtureType
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainAll
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.shouldBe

private const val PLATE_OPEN_FRAME = WilyMechJawPlate.FIRST_OPEN_TO_SHOTS_FRAME
private const val PLATE_LAST_FRAME = 6

/** Long enough for more than one round of cards in each stage. */
private const val FIGHT_SECONDS = 150f

/** The head is off its dock for good this far from it, past the shake of its tell. */
private const val OFF_DOCK = T

/** A volley belongs to the electric orb before it when it comes this soon after it. */
private const val ELECTRIC_VOLLEY_WINDOW = 2f

private class ElectricOrbRun(val orb: WilyMechElectricOrb, val spawnTick: Int) {
    var burned = false
    var endTick = -1
}

class WilyFinalBossPhase3FightTest : DescribeSpec({

    lateinit var rig: WilyFinalBossRig

    afterEach { rig.dispose() }

    fun startStage(stage: WilyMechHealthStage, hardMode: Boolean = false) {
        rig = WilyFinalBossRig(
            hardMode = hardMode,
            stepsCannonOrbs = true
        )
        rig.toPhase3Fight()
        if (stage != WilyMechHealthStage.STAGE_1) rig.boss.setHealth(maxOf(1, stage.minHealth))
    }

    for (hardMode in listOf(false, true)) for (stage in WilyMechHealthStage.entries) {
        it("leaves the head open to shots for at least the window of $stage each time that the plate drops (hard=$hardMode)") {
            startStage(
                stage = stage,
                hardMode = hardMode
            )
            val windows = ArrayList<Float>()
            var openTicks = 0
            var plateDropped = false
            rig.ticksUntil(FIGHT_SECONDS) {
                val frame = rig.jawPlateFrame() ?: 0
                if (frame >= PLATE_OPEN_FRAME) {
                    openTicks++
                    if (frame == PLATE_LAST_FRAME) plateDropped = true
                } else {
                    if (plateDropped) windows.add(openTicks * STEP)
                    openTicks = 0
                    plateDropped = false
                }
                rig.releaseShots()
                false
            }
            windows.size shouldBeGreaterThan 5
            windows.min() shouldBeGreaterThanOrEqual if (hardMode) stage.headWindowHard else stage.headWindow
        }

        it("burns each electric pillar out before its pellets are down and before the next orb leaves, in $stage (hard=$hardMode)") {
            startStage(
                stage = stage,
                hardMode = hardMode
            )
            val runs = ArrayList<ElectricOrbRun>()
            var logged = rig.spawnLog.size
            rig.ticksUntil(FIGHT_SECONDS) {
                for (i in logged until rig.spawnLog.size) {
                    val entity = rig.spawnLog[i]
                    if (entity is WilyMechElectricOrb) runs.add(ElectricOrbRun(
                        orb = entity,
                        spawnTick = rig.tickIndex
                    ))
                }
                logged = rig.spawnLog.size
                for (run in runs) if (run.endTick < 0) when (run.orb.state) {
                    WilyMechElectricOrbState.BURNING -> run.burned = true
                    WilyMechElectricOrbState.FADING -> run.endTick = rig.tickIndex
                    else -> {}
                }
                false
            }
            val player = rig.players[0].body.getCenter(Vector2())
            val burned = runs.filter { it.burned && it.endTick >= 0 }
            burned.size shouldBeGreaterThan 1
            var volleys = 0
            for (run in burned) withClue("orb of tick ${run.spawnTick}, burned out at ${run.endTick}") {
                val windowEnd = run.spawnTick + (ELECTRIC_VOLLEY_WINDOW / STEP).toInt()
                val pellet = rig.pelletSpawns.firstOrNull { it.tick >= run.spawnTick && it.tick < windowEnd }
                if (pellet != null) {
                    volleys++
                    val flight = pellet.position.dst(player) / (WilyPlasmaPellet.SPEED * T)
                    pellet.tick * STEP + flight shouldBeGreaterThanOrEqual run.endTick * STEP
                }
                val next = runs.firstOrNull { it.spawnTick > run.spawnTick }
                if (next != null) next.spawnTick shouldBeGreaterThan run.endTick
            }
            volleys shouldBeGreaterThan 1
        }
    }

    it("flies the sortie with burning flames under the head and with no red wave left, and docks with neither") {
        startStage(WilyMechHealthStage.STAGE_3)
        fun flameTouches(center: Vector2) = fixturesOf(
            entity = rig.boss,
            type = FixtureType.DAMAGER
        ).map { it.getShape().getBoundingRectangle(GameRectangle()) }
            .filter { it.getMaxY() < center.y - T && it.getWidth() < T }
        val dock = rig.boss.body.getCenter(Vector2())
        withClue("the head leaves its dock") {
            rig.ticksUntil(120f) { rig.boss.body.getCenter(Vector2()).dst(dock) > OFF_DOCK } shouldBe true
        }
        val withoutFlame = ArrayList<Int>()
        withClue("the head docks") {
            rig.ticksUntil(10f) {
                val center = rig.boss.body.getCenter(Vector2())
                if (flameTouches(center).isEmpty()) withoutFlame.add(rig.tickIndex)
                rig.spawned.filterIsInstance<WilyMechFistWave>().filter {
                    it.existenceState.liveNow && it.canDamage(rig.players[0])
                }.shouldBeEmpty()
                center.dst(dock) < OFF_DOCK
            } shouldBe true
        }
        withoutFlame.shouldBeEmpty()
        rig.ticks(1f)
        rig.boss.body.getCenter(Vector2()) shouldBe dock
        flameTouches(dock).shouldBeEmpty()
    }

    it("brings the block of a fist to the fist in one step of each move, by its velocity, so that it carries a rider") {
        startStage(WilyMechHealthStage.STAGE_2)
        val place = GameRectangle()
        val movedIn = HashSet<WilyMechFistState>()
        rig.ticksUntil(FIGHT_SECONDS) {
            val fists = rig.fists().filter { rig.solidBlockOf(it) != null }
            val before = fists.map { GameRectangle(it.blockBounds(place)) }
            rig.tick()
            for ((index, fist) in fists.withIndex()) {
                val body = (rig.solidBlockOf(fist) ?: continue).body
                withClue("${fist.side} fist, ${fist.state}") {
                    body.getX() shouldBe (before[index].getX() plusOrMinus 0.1f)
                    body.getY() shouldBe (before[index].getY() plusOrMinus 0.1f)
                }
                if (body.physics.velocity.len() > T) movedIn.add(fist.state)
            }
            false
        }
        movedIn shouldContainAll listOf(
            WilyMechFistState.FLY,
            WilyMechFistState.SLAM,
            WilyMechFistState.RAM,
            WilyMechFistState.RETURN
        )
    }

    it("squeezes a Mega Man under a slam for damage, and moves him out from under the fist to a free side") {
        startStage(WilyMechHealthStage.STAGE_1)
        val floor = Block(rig.services)
        floor.spawn(props(ConstKeys.BOUNDS pairTo GameRectangle(
            x = 0f,
            y = 0f,
            width = 16f * T,
            height = T
        )))
        rig.processSpawns()
        rig.services.levelState.worldContainer!!.addBody(floor.body)
        val player = rig.players[0]
        withClue("a fist slams at him") {
            rig.ticksUntil(120f) {
                val slams = rig.fists().any { it.state == WilyMechFistState.SLAM && it.pose == WilyMechFistPose.DOWN }
                if (!slams) player.body.setPosition(8f * T, T)
                slams
            } shouldBe true
        }
        val healthBefore = player.getCurrentHealth()
        withClue("the slam squeezes him") {
            rig.ticksUntil(1f) { player.getCurrentHealth() < healthBefore } shouldBe true
        }
        val fist = rig.fists().single { it.pose == WilyMechFistPose.DOWN }
        rig.ticks(0.3f)
        val bounds = player.body.getBounds(GameRectangle())
        bounds.overlaps(fist.blockBounds(GameRectangle())) shouldBe false
        withClue("he stays on the floor, beside the fist") { bounds.getY() shouldBe (T plusOrMinus 1f) }
    }

    it("hurts a player's precious gem with the blue metal of a fist, and no gem beside it") {
        startStage(WilyMechHealthStage.STAGE_1)
        val fist = rig.fists().first()
        fist.hurts shouldBe false
        fun gemAt(center: Vector2): PreciousGem {
            val gem = MegaEntityFactory.fetch(PreciousGem::class)!!
            gem.spawn(
                props(
                    ConstKeys.OWNER pairTo rig.players[0],
                    ConstKeys.POSITION pairTo center,
                    ConstKeys.COLOR pairTo PreciousGem.PreciousGemColor.PURPLE
                )
            ) shouldBe true
            rig.processSpawns()
            return gem
        }
        val metal = fist.blockBounds(GameRectangle())
        val touching = gemAt(metal.getCenter(Vector2()))
        val beside = gemAt(metal.getCenter(Vector2()).add(0f, -metal.getHeight() / 2f - ConstVals.PPM))
        rig.ticks(0.2f)
        fist.hurts shouldBe false
        (touching.getCurrentHealth() < touching.getMaxHealth()) shouldBe true
        beside.getCurrentHealth() shouldBe beside.getMaxHealth()
    }
})
