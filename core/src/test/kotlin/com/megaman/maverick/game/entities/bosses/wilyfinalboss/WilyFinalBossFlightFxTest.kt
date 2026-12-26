package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.maverick.game.engine.drawables.sprites.SpritesComponent
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import kotlin.math.abs

class WilyFinalBossFlightFxTest : DescribeSpec({

    lateinit var rig: WilyFinalBossRig

    beforeEach {
        rig = WilyFinalBossRig()
        rig.landPlayers()
        rig.spawnBoss()
    }

    afterEach { rig.dispose() }

    fun shown(key: String): Boolean {
        val sprites = rig.boss.getComponent(SpritesComponent::class)!!
        sprites.preProcess(0f)
        return !sprites.sprites[key].hidden
    }

    fun fastSideFlight() = rig.phase1State == "FLY_BY" && abs(rig.boss.body.physics.velocity.x) > 0f

    describe("flight effects of the ship") {
        it("show the arc, the streaks and an afterimage on a fly-by, and none while he hovers") {
            rig.ticksUntil(240f) { rig.phase1State == "HOVER" } shouldBe true
            rig.ticks(0.5f)
            shown("fx_shock_arc") shouldBe false
            shown("fx_streak_0") shouldBe false

            rig.ticksUntil(240f) { fastSideFlight() && shown("fx_shock_arc") } shouldBe true
            shown("fx_streak_0") shouldBe true
            rig.ticks(0.1f)
            (shown("fx_afterimage_0") || shown("fx_afterimage_1") || shown("fx_afterimage_2")) shouldBe true
        }
    }
})
