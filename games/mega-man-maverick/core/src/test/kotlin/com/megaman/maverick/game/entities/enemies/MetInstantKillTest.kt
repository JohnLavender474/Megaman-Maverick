package com.megaman.maverick.game.entities.enemies

import com.megaman.maverick.game.entities.bosses.GutsTankFist
import com.megaman.maverick.game.entities.projectiles.BigAssMaverickRobotOrb
import com.megaman.maverick.game.entities.projectiles.PurpleBlast
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import com.maverick.game.engine.entities.enemies.MetRig
import com.maverick.game.engine.entities.enemies.floor

class MetInstantKillTest : DescribeSpec({

    lateinit var rig: MetRig

    beforeEach {
        rig = MetRig()
        rig.floor()
    }

    afterEach { rig.dispose() }

    describe("a charged shot on the closed helmet") {
        it("the instant-kill damagers still kill the Met") {
            listOf(GutsTankFist(rig.services), BigAssMaverickRobotOrb(rig.services), PurpleBlast(rig.services)).forEach {
                val met = rig.met(0f, 1f)
                rig.ticks(0.1f)
                withClue(it::class.simpleName) {
                    met.canBeDamagedBy(it) shouldBe true
                    met.takeDamageFrom(it)
                    met.isHealthDepleted() shouldBe true
                }
                met.destroy()
                rig.tick()
            }
        }
    }
})
