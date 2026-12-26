package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.hazards.WilyMechFist
import com.megaman.maverick.game.entities.hazards.WilyMechFistState
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe

class WilyFinalBossPhase3FistDrawTest : DescribeSpec({

    lateinit var rig: WilyFinalBossRig

    afterEach { rig.dispose() }

    fun WilyFinalBossRig.toPhase3Fight() {
        toPhase3()
        landPlayers()
        tick()
    }

    fun sprites(entity: MegaGameEntity): Map<String, GameSprite> {
        val component = entity.getComponent(SpritesComponent::class)!!
        component.preProcess(0f)
        val out = HashMap<String, GameSprite>()
        for (entry in component.sprites) out[entry.key.toString()] = entry.value
        return out
    }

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
        for ((key, sprite) in own) if (sprite.priority.section != DrawingSection.BACKGROUND)
            faults.add("fist $key in front of the tiles")
        val headParts = listOf(
            WilyFinalBoss.TAG, WilyFinalBoss.HEAD_DAMAGE, WilyFinalBoss.JAW_PLATE, WilyFinalBoss.JAW_SPARK
        )
        val headTop = headParts.maxOf { boss[it]!!.priority.value }
        val fistValue = own[WilyMechFist.TAG]!!.priority.value
        for (key in listOf(WilyMechFist.ROCKET_GLOW, WilyMechFist.FLAME)) {
            val value = own[key]!!.priority.value
            if (value <= headTop) faults.add("${fist.state}: $key ($value) not over the head and plate ($headTop)")
            if (value >= fistValue) faults.add("${fist.state}: $key ($value) not under the fist ($fistValue)")
        }
        if (fistValue <= headTop) faults.add("${fist.state}: fist ($fistValue) not over the head and plate ($headTop)")
        return faults
    }

    describe("a fist over the head (owner, 2026-12-20)") {
        it("draws over the head and the jaw plate at rest and in flight, with its glow and flame under it") {
            rig = WilyFinalBossRig()
            rig.toPhase3Fight()
            val faults = ArrayList<String>()
            for (fist in rig.fists()) faults.addAll(layeringFaults(
                rig = rig,
                fist = fist
            ))
            var flying: WilyMechFist? = null
            rig.ticksUntil(30f) {
                flying = rig.fists().firstOrNull { it.state == WilyMechFistState.FLY }
                flying != null
            } shouldBe true
            faults.addAll(layeringFaults(
                rig = rig,
                fist = flying!!
            ))
            faults.shouldBeEmpty()
        }
    }
})
