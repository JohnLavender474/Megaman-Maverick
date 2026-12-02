package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.entities.EntityExistenceState
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.world.body.IFixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.bosses.reactormonkey.ReactorMonkeyRig
import com.megaman.maverick.game.entities.bosses.reactormonkey.T
import com.megaman.maverick.game.entities.decorations.FloatingCanKnockedOff
import com.megaman.maverick.game.entities.projectiles.Bullet
import com.megaman.maverick.game.entities.projectiles.ReactorMonkeyBall
import com.megaman.maverick.game.state.GameMode
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.contacts.rules.ProjectileRule
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class FloatingCanKnockOffTest : DescribeSpec({

    lateinit var rig: ReactorMonkeyRig
    lateinit var can: FloatingCan

    beforeEach {
        rig = ReactorMonkeyRig()
        rig.spawnBoss()
        can = MegaEntityFactory.fetch(FloatingCan::class)!!
        can.spawn(props(ConstKeys.POSITION pairTo Vector2(6f * T, 8f * T)))
        rig.processSpawns()
    }

    afterEach { rig.dispose() }

    fun fixture(entity: IBodyEntity, type: FixtureType): IFixture = entity.body.fixtures[type].first()

    fun ball(x: Float): ReactorMonkeyBall {
        val ball = MegaEntityFactory.fetch(ReactorMonkeyBall::class)!!
        ball.spawn(props(ConstKeys.OWNER pairTo rig.boss, ConstKeys.POSITION pairTo Vector2(x, 8f * T)))
        rig.processSpawns()
        ball.body.physics.velocity.set(3f * T, -2f * T)
        return ball
    }

    fun hit(projectile: IBodyEntity) =
        ProjectileRule(GameMode.SINGLE.rules).onBegin(
            fixture(projectile, FixtureType.PROJECTILE), fixture(can, FixtureType.BODY), 0f
        )

    listOf(false, true).forEach { fromRight ->
        it("a ball from the ${if (fromRight) "right" else "left"} destroys the can and spawns one knocked-off can, " +
            "flipped=$fromRight") {
            val ball = ball(if (fromRight) 7f * T else 5f * T)
            hit(ball)
            can.existenceState shouldBe EntityExistenceState.DESTROY_QUEUED
            val knocked = rig.spawnsOf<FloatingCanKnockedOff>()
            knocked.size shouldBe 1
            knocked.first().props.get(ConstKeys.FLIP, Boolean::class) shouldBe fromRight
            knocked.first().props.get(ConstKeys.POSITION, Vector2::class) shouldBe Vector2(6f * T, 8f * T)
            ball.body.physics.velocity shouldBe Vector2(3f * T, -2f * T)
            ball.existenceState shouldBe EntityExistenceState.LIVE
        }
    }

    it("a second contact in the same frame spawns no second knocked-off can") {
        val ball = ball(5f * T)
        hit(ball)
        hit(ball)
        rig.spawnsOf<FloatingCanKnockedOff>().size shouldBe 1
    }

    it("another projectile does not knock the can off") {
        val bullet = rig.bullet()
        bullet.body.setCenter(5f * T, 8f * T)
        hit(bullet)
        rig.spawnsOf<FloatingCanKnockedOff>().size shouldBe 0
    }
})
