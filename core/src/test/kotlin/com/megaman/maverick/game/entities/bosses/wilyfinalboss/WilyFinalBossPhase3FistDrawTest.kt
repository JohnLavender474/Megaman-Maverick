package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.hazards.WilyMechFist
import com.megaman.maverick.game.entities.hazards.WilyMechFistState
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainAll
import io.kotest.matchers.shouldBe

private const val TETHER_PREFIX = "tether_"

class WilyFinalBossPhase3FistDrawTest : DescribeSpec({

    lateinit var rig: WilyFinalBossRig

    afterEach { rig.dispose() }

    fun WilyFinalBossRig.toPhase3Fight() {
        toPhase3()
        landPlayers()
        tick()
    }

    fun WilyFinalBossRig.fistOn(side: WilyMechSide) = fists().singleOrNull { it.side == side }

    fun sprites(entity: MegaGameEntity): Map<String, GameSprite> {
        val component = entity.getComponent(SpritesComponent::class)!!
        component.preProcess(0f)
        val out = HashMap<String, GameSprite>()
        for (entry in component.sprites) out[entry.key.toString()] = entry.value
        return out
    }

    fun tetherJoints(fist: WilyMechFist) = sprites(fist).filterKeys { it.startsWith(TETHER_PREFIX) }

    /** The faults of the fist's layering against the head and the jaw plate, in the fist's current state. */
    fun layeringFaults(rig: WilyFinalBossRig, fist: WilyMechFist): List<String> {
        val boss = sprites(rig.boss)
        val own = sprites(fist)
        val faults = ArrayList<String>()
        val bossParts = listOf(
            WilyFinalBoss.TAG, WilyFinalBoss.MECH_BODY, WilyFinalBoss.HEAD_DAMAGE, WilyFinalBoss.JAW_PLATE,
            WilyFinalBoss.JAW_SPARK
        )
        for (key in bossParts) if (boss[key]!!.priority.section != DrawingSection.BACKGROUND)
            faults.add("boss $key in front of the tiles")
        for ((key, sprite) in own) if (key != "impact_dust" && sprite.priority.section != DrawingSection.BACKGROUND)
            faults.add("fist $key in front of the tiles")
        val headParts = listOf(
            WilyFinalBoss.TAG, WilyFinalBoss.HEAD_DAMAGE, WilyFinalBoss.JAW_PLATE, WilyFinalBoss.JAW_SPARK
        )
        val headTop = headParts.maxOf { boss[it]!!.priority.value }
        val fistValue = own[WilyMechFist.TAG]!!.priority.value
        val under = mutableListOf(WilyMechFist.ROCKET_GLOW, WilyMechFist.FLAME)
        own.keys.filter { it.startsWith(TETHER_PREFIX) }.forEach { under.add(it) }
        for (key in under) {
            val value = own[key]!!.priority.value
            if (value <= headTop) faults.add("${fist.state}: $key ($value) not over the head and plate ($headTop)")
            if (value >= fistValue) faults.add("${fist.state}: $key ($value) not under the fist ($fistValue)")
        }
        if (fistValue <= headTop) faults.add("${fist.state}: fist ($fistValue) not over the head and plate ($headTop)")
        for (key in WilyMechFist.TOP_PLATE_KEYS) if (own[key]!!.priority.value <= fistValue)
            faults.add("${fist.state}: $key not over the fist")
        return faults
    }

    describe("a fist over the head (owner, 2026-12-20)") {
        it("draws over the head and the jaw plate at rest and in flight, with its glow, flame and tether under it") {
            rig = WilyFinalBossRig()
            rig.toPhase3Fight()
            val faults = ArrayList<String>()
            for (fist in rig.fists()) faults.addAll(layeringFaults(rig, fist))
            var flying: WilyMechFist? = null
            rig.ticksUntil(30f) {
                flying = rig.fists().firstOrNull { it.state == WilyMechFistState.FLY }
                flying != null
            } shouldBe true
            faults.addAll(layeringFaults(rig, flying!!))
            faults.shouldBeEmpty()
        }
    }

    describe("the tether's joints (owner, 2026-12-20)") {
        it("shows every joint, on whole NES px, whenever the tether shows, through every move of the fists") {
            rig = WilyFinalBossRig()
            rig.toPhase3Fight()
            val px = ConstVals.GAME_PX_PER_NES_PX
            val faults = ArrayList<String>()
            val shownIn = HashSet<WilyMechFistState>()
            rig.ticksUntil(40f) {
                for (fist in rig.fists()) {
                    val joints = tetherJoints(fist)
                    val shown = joints.values.filter { !it.hidden }
                    val at = "tick ${rig.tickIndex}, ${fist.side} ${fist.state}"
                    if (fist.state == WilyMechFistState.REST) {
                        if (shown.isNotEmpty()) faults.add("$at: ${shown.size} joints over a resting fist")
                        continue
                    }
                    if (shown.isEmpty()) continue
                    shownIn.add(fist.state)
                    if (shown.size != joints.size) faults.add("$at: ${shown.size} of ${joints.size} joints")
                    for (joint in shown) if (joint.x % px != 0f || joint.y % px != 0f)
                        faults.add("$at: a joint at (${joint.x}, ${joint.y}) off the NES px grid")
                }
                false
            }
            faults.shouldBeEmpty()
            withClue("the fight shows the tether in each move") {
                shownIn shouldContainAll listOf(
                    WilyMechFistState.MOVE_AWAY, WilyMechFistState.AWAY, WilyMechFistState.FLY,
                    WilyMechFistState.STUCK, WilyMechFistState.RETURN
                )
            }
        }

        it("shows every joint on a replacement fist that flies in, until it covers the wrist") {
            rig = WilyFinalBossRig()
            rig.toPhase3Fight()
            val fist = rig.fistOn(WilyMechSide.RIGHT)!!
            rig.ticksUntil(10f) {
                if (fist.existenceState.liveNow) rig.hitFistWithBullet(fist)
                !fist.existenceState.liveNow
            } shouldBe true
            val counts = HashSet<Int>()
            var total = 0
            rig.ticksUntil(40f) {
                val replacement = rig.fistOn(WilyMechSide.RIGHT)
                if (replacement != null && replacement.state == WilyMechFistState.ENTERING) {
                    val joints = tetherJoints(replacement)
                    total = joints.size
                    val shown = joints.values.count { !it.hidden }
                    if (shown > 0) counts.add(shown)
                }
                replacement != null && replacement.state == WilyMechFistState.REST
            } shouldBe true
            withClue("the replacement flew in") { (total > 0) shouldBe true }
            counts shouldBe setOf(total)
        }
    }
})
