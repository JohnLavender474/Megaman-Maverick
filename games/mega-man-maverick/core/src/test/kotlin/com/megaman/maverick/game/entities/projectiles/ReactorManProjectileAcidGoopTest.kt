package com.megaman.maverick.game.entities.projectiles

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.bosses.reactormonkey.ReactorMonkeyRig
import com.megaman.maverick.game.entities.bosses.reactormonkey.T
import com.megaman.maverick.game.entities.hazards.AcidGoop
import com.megaman.maverick.game.world.body.FixtureType
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class ReactorManProjectileAcidGoopTest : DescribeSpec({

    lateinit var rig: ReactorMonkeyRig
    lateinit var shot: ReactorManProjectile
    val trajectory = Vector2(4f * T, 0f)

    beforeEach {
        rig = ReactorMonkeyRig()
        rig.startFight()
        shot = MegaEntityFactory.fetch(ReactorManProjectile::class)!!
        shot.spawn(
            props(
                ConstKeys.OWNER pairTo rig.boss,
                ConstKeys.POSITION pairTo Vector2(4f * T, 6f * T),
                ConstKeys.BIG pairTo false,
                ConstKeys.ACTIVE pairTo true,
                ConstKeys.TRAJECTORY pairTo trajectory.cpy()
            )
        )
        rig.processSpawns()
    }

    afterEach { rig.dispose() }

    it("flies on through an acid drip") {
        val goop = MegaEntityFactory.fetch(AcidGoop::class)!!
        goop.spawn(props(ConstKeys.POSITION pairTo Vector2(4f * T, 6f * T)))
        rig.processSpawns()
        val fixture = goop.body.fixtures[FixtureType.BODY].first()

        shot.hitBody(fixture, fixture.getShape(), fixture.getShape())

        shot.body.physics.velocity shouldBe trajectory
    }

    it("still explodes on the body of another entity") {
        val fixture = rig.playerBody.fixtures[FixtureType.BODY].first()

        shot.hitBody(fixture, fixture.getShape(), fixture.getShape())

        shot.body.physics.velocity shouldBe Vector2.Zero
    }
})
