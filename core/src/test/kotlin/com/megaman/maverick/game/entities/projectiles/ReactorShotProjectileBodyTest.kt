package com.megaman.maverick.game.entities.projectiles

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.bosses.reactorman.ReactorManRig
import com.megaman.maverick.game.entities.bosses.reactorman.T
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.explosions.ReactorExplosion
import com.megaman.maverick.game.world.body.FixtureType
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class ReactorShotProjectileBodyTest : DescribeSpec({

    lateinit var rig: ReactorManRig
    val trajectory = Vector2(4f * T, 0f)

    beforeEach {
        rig = ReactorManRig()
        rig.spawnBoss()
    }

    afterEach { rig.dispose() }

    fun orb(owner: MegaGameEntity): ReactorShot {
        val shot = MegaEntityFactory.fetch(ReactorShot::class)!!
        shot.spawn(
            props(
                ConstKeys.OWNER pairTo owner,
                ConstKeys.POSITION pairTo Vector2(8f * T, 8f * T),
                ConstKeys.BIG pairTo true,
                ConstKeys.ACTIVE pairTo true,
                ConstKeys.TRAJECTORY pairTo trajectory.cpy()
            )
        )
        rig.processSpawns()
        return shot
    }

    fun ReactorShot.hitBulletBody() {
        val fixture = rig.bullet().body.fixtures[FixtureType.BODY].first()
        hitBody(fixture, fixture.getShape(), fixture.getShape())
        rig.processSpawns()
    }

    fun explosions() = rig.spawned.filterIsInstance<ReactorExplosion>().size

    it("Reactor Man's orb flies on through the body of another projectile") {
        val shot = orb(rig.boss)

        shot.hitBulletBody()

        shot.existenceState.liveAfterUpdate shouldBe true
        shot.body.physics.velocity shouldBe trajectory
        rig.balls().size shouldBe 1
        explosions() shouldBe 0
    }

    it("the player's orb still shatters on the body of another projectile") {
        val shot = orb(rig.player)

        shot.hitBulletBody()

        shot.existenceState.liveAfterUpdate shouldBe false
        rig.balls().count { !it.big } shouldBe 3
        explosions() shouldBe 1
    }
})
