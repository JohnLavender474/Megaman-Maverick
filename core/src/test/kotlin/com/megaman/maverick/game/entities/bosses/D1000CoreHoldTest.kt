package com.megaman.maverick.game.entities.bosses

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.updatables.UpdatablesSystem
import com.maverick.game.engine.world.body.BodyComponent
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.state.BossPhase
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.unmockkAll

class D1000CoreHoldTest : DescribeSpec({

    lateinit var rig: D1000Rig

    afterEach {
        rig.dispose()
        MegaEntityFactory.reset()
        unmockkAll()
    }

    describe("the D1000 eye while the boss fill holds it") {

        it("keeps gliding in its idle drift") {
            rig = D1000Rig(arenaWidth = 18.5f * RIG_PPM)
            rig.placeX(3f, 0f)
            rig.spawnBoss()
            rig.ticks(ENTRY_SECONDS)
            rig.boss.bossComponent.phase shouldBe BossPhase.INTRO
            val core = rig.core()
            val updatables = UpdatablesSystem()
            updatables.add(core)
            updatables.isEntityHeld = { true }
            val centers = HashSet<Vector2>()

            repeat((2f / RIG_DELTA).toInt()) {
                updatables.update(RIG_DELTA)
                centers.add(core.getComponent(BodyComponent::class)!!.body.getCenter(Vector2()))
            }

            (centers.size > 10) shouldBe true
        }
    }
})
