package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.body
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.contracts.AbstractEnemy
import com.megaman.maverick.game.entities.megaman.components.MEGAMAN_BODY_HEIGHT
import com.megaman.maverick.game.world.body.FixtureType
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.ints.shouldBeLessThan
import io.kotest.matchers.shouldBe
import kotlin.reflect.KClass

class RestingBodySinkTest : DescribeSpec({

    lateinit var rig: MetRig

    beforeEach {
        rig = MetRig()
        rig.floor()
    }

    afterEach { rig.dispose() }

    fun <T : AbstractEnemy> spawnOnFloor(type: KClass<T>): T {
        val enemy = MegaEntityFactory.fetch(type)!!
        enemy.spawn(
            props(
                ConstKeys.BOUNDS pairTo GameRectangle(-0.5f * MET_PPM, 1f * MET_PPM, MET_PPM, MET_PPM),
                ConstKeys.CULL_OUT_OF_BOUNDS pairTo false,
                ConstKeys.CULL_EVENTS pairTo false
            )
        ) shouldBe true
        rig.engine.update(0f)
        return enemy
    }

    fun centerX(enemy: AbstractEnemy) = enemy.body.getCenter(Vector2()).x / MET_PPM

    describe("a BuilderKibbo") {
        it("deflects the shot of a jumping player after it stands on its floor for 45 s") {
            val kibbo = spawnOnFloor(BuilderKibbo::class)
            rig.ticks(45f)
            val shield = kibbo.body.fixtures.get(FixtureType.SHIELD).first()
            rig.ticksUntil(15f) { !shield.isActive() } shouldBe true
            rig.ticksUntil(15f) { shield.isActive() } shouldBe true
            val shot = rig.bullet(
                x = centerX(kibbo) - 2.5f,
                y = 2.7f,
                direction = 1f
            )
            rig.ticksUntil(0.6f) { shot.body.physics.velocity.x < 0f } shouldBe true
            kibbo.getCurrentHealth() shouldBe kibbo.getMaxHealth()
        }
    }

    describe("a SpikeBot") {
        it("takes the shot of a player who stands on its floor after it walks there for 55 s") {
            val spikeBot = spawnOnFloor(SpikeBot::class)
            rig.ticks(55f)
            val before = spikeBot.getCurrentHealth()
            rig.bullet(
                x = centerX(spikeBot) - 2.5f,
                y = 1f + MEGAMAN_BODY_HEIGHT / 2f,
                direction = 1f
            )
            rig.ticks(0.6f)
            spikeBot.getCurrentHealth() shouldBeLessThan before
        }
    }
})
