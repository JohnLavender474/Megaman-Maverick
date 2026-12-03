package com.megaman.maverick.game.entities.bosses.reactormonkey

import com.megaman.maverick.game.entities.state.BossPhase
import com.megaman.maverick.game.events.EventType
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe

class ReactorMonkeyIntroTest : DescribeSpec({

    lateinit var rig: ReactorMonkeyRig

    beforeEach {
        rig = ReactorMonkeyRig()
        rig.spawnBoss()
    }

    afterEach { rig.dispose() }

    it("shows the sprite in ENTRANCE and plays intro_drop, intro_land, intro_roar, then stand") {
        rig.boss.bossComponent.phase shouldBe BossPhase.ENTRANCE
        val keys = mutableListOf<String?>()
        rig.ticksUntil(5f, each = {
            if (keys.lastOrNull() != rig.animKey) keys.add(rig.animKey)
            withClue("visible at ${rig.time}") { rig.sprite().hidden shouldBe false }
        }) { rig.boss.bossComponent.phase == BossPhase.INTRO } shouldBe true
        rig.tick()
        keys.add(rig.animKey)
        keys.filterNotNull().distinct() shouldBe listOf("intro_drop", "intro_land", "intro_roar", "stand")
    }

    it("is ready only when intro_roar ends") {
        rig.ticksUntil(5f) { rig.animKey == "intro_roar" } shouldBe true
        rig.boss.bossComponent.phase shouldBe BossPhase.ENTRANCE
        val roar = rig.secondsWhile(3f) { rig.boss.bossComponent.phase == BossPhase.ENTRANCE }
        roar shouldBe (1.04f plusOrMinus 2f * STEP)
    }

    it("takes no damage in ENTRANCE, and can be damaged after it") {
        rig.boss.canBeDamagedBy(rig.bullet()) shouldBe false
        rig.enterFight()
        rig.ticks(1f)
        rig.boss.canBeDamagedBy(rig.bullet()) shouldBe true
    }

    it("spawns no ball before FIGHT") {
        rig.ticks(5f)
        rig.boss.bossComponent.phase shouldBe BossPhase.INTRO
        rig.ballSpawns().size shouldBe 0
    }

    it("submits SHAKE_CAM once, at the land") {
        rig.ticksUntil(5f) { rig.animKey == "intro_land" } shouldBe true
        rig.eventsOf(EventType.SHAKE_CAM) shouldBe 1
        rig.ticksUntil(5f) { rig.boss.bossComponent.phase == BossPhase.INTRO } shouldBe true
        rig.eventsOf(EventType.SHAKE_CAM) shouldBe 1
    }

    it("starts the drop with the sprite bottom at the view top and ends with the feet on the spawn point") {
        rig.tick()
        withClue("the first frame is near the view top") {
            rig.sprite().y shouldBe (VIEW_TOP plusOrMinus 0.5f * T)
        }
        rig.ticksUntil(5f) { rig.animKey == "intro_land" } shouldBe true
        rig.sprite().y shouldBe (FLOOR plusOrMinus 0.01f)
        rig.bossBody.getY() shouldBe (FLOOR plusOrMinus 0.01f)
    }
})
